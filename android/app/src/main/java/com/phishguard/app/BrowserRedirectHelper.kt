package com.phishguard.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build

data class BrowserTarget(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Drawable?,
)

sealed interface BrowserRedirectResult {
    data object Launched : BrowserRedirectResult
    data object NoBrowserAvailable : BrowserRedirectResult
    data object InvalidUrl : BrowserRedirectResult
}

object BrowserRedirectHelper {

    internal const val CHROME_PACKAGE = "com.android.chrome"

    /**
     * Pure JVM-testable filter/deduplicator/sorter: excludes PhishGuard itself,
     * deduplicates by package name, and places Chrome first followed by alphabetical labels.
     */
    fun filterExternalTargets(
        targets: List<BrowserTarget>,
        selfPackageName: String,
    ): List<BrowserTarget> = targets
        .asSequence()
        .filter { it.packageName.isNotBlank() && it.activityName.isNotBlank() }
        .filter { it.packageName != selfPackageName }
        .distinctBy { it.packageName }
        .sortedWith(
            compareBy<BrowserTarget>(
                { it.packageName != CHROME_PACKAGE },
                { it.label.lowercase() },
            )
        )
        .toList()

    fun isValidWebUrl(rawUrl: String): Boolean = parseWebUri(rawUrl) != null

    fun getAvailableBrowsers(context: Context, rawUrl: String): List<BrowserTarget> {
        val uri = parseWebUri(rawUrl) ?: return emptyList()
        val pm = context.packageManager
        val probe = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)

        @Suppress("DEPRECATION")
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                probe,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
            )
        } else {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PackageManager.MATCH_ALL
            } else {
                0
            }
            pm.queryIntentActivities(probe, flags)
        }

        val rawTargets = resolveInfos.mapNotNull { info ->
            val act = info.activityInfo ?: return@mapNotNull null
            val label = info.loadLabel(pm)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                ?: act.packageName
            val icon = runCatching { info.loadIcon(pm) }.getOrNull()
            BrowserTarget(
                packageName = act.packageName,
                activityName = act.name,
                label = label,
                icon = icon,
            )
        }

        return filterExternalTargets(rawTargets, context.packageName)
    }

    fun openInSpecificBrowser(
        context: Context,
        rawUrl: String,
        target: BrowserTarget,
    ): BrowserRedirectResult {
        val uri = parseWebUri(rawUrl) ?: return BrowserRedirectResult.InvalidUrl
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            component = ComponentName(target.packageName, target.activityName)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            context.startActivity(intent)
            BrowserRedirectResult.Launched
        } catch (_: ActivityNotFoundException) {
            BrowserRedirectResult.NoBrowserAvailable
        }
    }

    internal fun parseWebUri(rawUrl: String): Uri? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
        val uri = Uri.parse(withScheme)
        val scheme = uri.scheme?.lowercase()
        return if ((scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()) uri else null
    }
}
