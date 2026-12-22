package com.wanderwildwood.oboegaki

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Memo's Note in the menu over selected text in other apps. Android lists whatever is enabled in the
 * manifest, so the switch is the manifest entry itself (the alias .SelectedText): Android keeps it
 * through updates and restarts, and there is no second copy of the choice to disagree with it.
 */
object SelectionEntry {
    private fun name(context: Context) = ComponentName(context.packageName, "com.wanderwildwood.oboegaki.SelectedText")

    /** On unless it was switched off: the entry is enabled in the manifest. */
    fun shown(context: Context): Boolean =
        context.packageManager.getComponentEnabledSetting(name(context)) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED

    fun show(context: Context, on: Boolean) = context.packageManager.setComponentEnabledSetting(
        name(context),
        if (on) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.DONT_KILL_APP,
    )
}
