package com.rnfverse.rnfmusic.expect

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.rnfverse.media3.di.stopService
import org.koin.mp.KoinPlatform.getKoin

// One <activity-alias> per icon in androidApp's manifest. The class names are fixed forever: renaming one
// strands every install that has it enabled.
private fun AppIconStyle.aliasName(): String =
    when (this) {
        AppIconStyle.LIQUID_GLASS -> "com.rnfverse.rnfmusic.AppIconLiquidGlass"
        AppIconStyle.OLD_SCHOOL -> "com.rnfverse.rnfmusic.AppIconOldSchool"
        AppIconStyle.MINIMALISM_LIGHT -> "com.rnfverse.rnfmusic.AppIconMinimalismLight"
        AppIconStyle.MINIMALISM_DARK -> "com.rnfverse.rnfmusic.AppIconMinimalismDark"
        AppIconStyle.PIXEL -> "com.rnfverse.rnfmusic.AppIconPixel"
    }

actual fun currentAppIcon(): AppIconStyle? {
    val context: Context = getKoin().get()
    val packageManager = context.packageManager
    // An alias never switched is in its manifest state: only MINIMALISM_DARK is enabled there.
    return AppIconStyle.entries.firstOrNull { style ->
        packageManager.getComponentEnabledSetting(ComponentName(context, style.aliasName())) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    } ?: AppIconStyle.MINIMALISM_DARK
}

actual fun setAppIcon(style: AppIconStyle) {
    val context: Context = getKoin().get()
    val packageManager = context.packageManager
    // Enable the new one first, so the app is never left with no launcher entry.
    packageManager.setComponentEnabledSetting(
        ComponentName(context, style.aliasName()),
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        PackageManager.DONT_KILL_APP,
    )
    AppIconStyle.entries.filter { it != style }.forEach {
        packageManager.setComponentEnabledSetting(
            ComponentName(context, it.aliasName()),
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
    // DONT_KILL_APP keeps the process alive until every alias is switched; closing it is the user's
    // confirmed choice, done the way a backup restore does it (stop playback, then exit).
    stopService(context)
    Runtime.getRuntime().exit(0)
}
