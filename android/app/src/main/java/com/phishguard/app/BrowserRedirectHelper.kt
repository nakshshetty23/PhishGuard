package com.phishguard.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

sealed interface BrowserRedirectResult {
    data object ChooserOpened : BrowserRedirectResult
    data object NoBrowserAvailable : BrowserRedirectResult
    data object InvalidUrl : BrowserRedirectResult
}

object BrowserRedirectHelper {

    fun openUrl(context: Context, rawUrl: String): BrowserRedirectResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return BrowserRedirectResult.InvalidUrl

        val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
        val uri = Uri.parse(withScheme)
        val scheme = uri.scheme?.lowercase()
        if ((scheme != "http" && scheme != "https") || uri.host.isNullOrBlank()) {
            return BrowserRedirectResult.InvalidUrl
        }

        val baseIntent = Intent(Intent.ACTION_VIEW, uri)
        val handlers = queryHandlers(context.packageManager, baseIntent)
        val selfPackage = context.packageName

        val externalHandlers = handlers.filter { it.activityInfo?.packageName != selfPackage }
        if (externalHandlers.isEmpty()) {
            return BrowserRedirectResult.NoBrowserAvailable
        }

        val chooserIntent = Intent.createChooser(baseIntent, "Open link with")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val excludedComponents = handlers
                .mapNotNull { info ->
                    val act = info.activityInfo ?: return@mapNotNull null
                    if (act.packageName == selfPackage) ComponentName(act.packageName, act.name) else null
                }
                .toTypedArray()
            if (excludedComponents.isNotEmpty()) {
                chooserIntent.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, excludedComponents)
            }
        }
        if (context !is Activity) {
            chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(chooserIntent)
            BrowserRedirectResult.ChooserOpened
        } catch (_: ActivityNotFoundException) {
            BrowserRedirectResult.NoBrowserAvailable
        }
    }

    @Suppress("DEPRECATION")
    private fun queryHandlers(pm: PackageManager, intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
}
