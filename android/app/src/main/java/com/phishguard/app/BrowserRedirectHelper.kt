package com.phishguard.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

sealed interface BrowserRedirectResult {
    data object OpenedInChrome : BrowserRedirectResult
    data class OpenedInFallbackBrowser(val packageName: String) : BrowserRedirectResult
    data object NoBrowserAvailable : BrowserRedirectResult
    data object InvalidUrl : BrowserRedirectResult
}

object BrowserRedirectHelper {

    private const val CHROME_PACKAGE = "com.android.chrome"

    fun openUrl(context: Context, rawUrl: String): BrowserRedirectResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return BrowserRedirectResult.InvalidUrl

        val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
        val uri = Uri.parse(withScheme)
        val scheme = uri.scheme?.lowercase()
        if ((scheme != "http" && scheme != "https") || uri.host.isNullOrBlank()) {
            return BrowserRedirectResult.InvalidUrl
        }

        val chromeIntent = buildViewIntent(context, uri, packageName = CHROME_PACKAGE)
        try {
            context.startActivity(chromeIntent)
            return BrowserRedirectResult.OpenedInChrome
        } catch (_: ActivityNotFoundException) {
            // Fall through to query any other installed browser excluding PhishGuard.
        }

        val candidates = queryExternalBrowsers(context, uri)
        for (pkg in candidates) {
            val fallbackIntent = buildViewIntent(context, uri, packageName = pkg)
            try {
                context.startActivity(fallbackIntent)
                return BrowserRedirectResult.OpenedInFallbackBrowser(pkg)
            } catch (_: ActivityNotFoundException) {
                continue
            }
        }

        return BrowserRedirectResult.NoBrowserAvailable
    }

    private fun buildViewIntent(context: Context, uri: Uri, packageName: String): Intent =
        Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            setPackage(packageName)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

    private fun queryExternalBrowsers(context: Context, uri: Uri): List<String> {
        val pm = context.packageManager
        val selfPackage = context.packageName
        // Query a standard web URL as well in case the target URL matches an app-specific host.
        val targetHandlers = queryHandlers(pm, uri)
        val genericBrowserHandlers = queryHandlers(pm, Uri.parse("https://example.com/"))

        return (targetHandlers + genericBrowserHandlers)
            .filter { it != selfPackage && it != CHROME_PACKAGE }
            .distinct()
    }

    @Suppress("DEPRECATION")
    private fun queryHandlers(pm: PackageManager, uri: Uri): List<String> {
        val probe = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                probe,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
            )
        } else {
            pm.queryIntentActivities(probe, PackageManager.MATCH_ALL)
        }
        return resolveInfos.mapNotNull { it.activityInfo?.packageName }
    }
}
