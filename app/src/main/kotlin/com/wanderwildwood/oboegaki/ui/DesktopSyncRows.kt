package com.wanderwildwood.oboegaki.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.wanderwildwood.oboegaki.desktop.DesktopWarning
import com.wanderwildwood.oboegaki.desktop.Keepalive
import com.wanderwildwood.oboegaki.desktop.desktopWarning
import com.wanderwildwood.oboegaki.desktop.PairedBrowsers
import com.wanderwildwood.oboegaki.desktop.Pairing
import com.wanderwildwood.oboegaki.desktop.countdownText
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.switcher.SwitchMMD
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.oboegaki.R
import com.wanderwildwood.oboegaki.desktop.DesktopSync
import com.wanderwildwood.oboegaki.desktop.Network
import com.wanderwildwood.oboegaki.notes.Notes
import com.wanderwildwood.oboegaki.notes.SyncApps
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState

/**
 * Desktop Sync's rows in Settings. Off until the switch is turned; once on it stays on, through
 * reboots and updates, until the switch is turned off. Nothing here counts down or redraws by itself: the code counts down only while its dialog is open,
 * with how long it lasts, so the screen stays still.
 */
fun LazyListScope.desktopSyncRows() {
    item {
        val context = LocalContext.current
        val running by DesktopSync.running.collectAsState()
        var showing by remember { mutableStateOf(false) }
        Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    if (running) {
                        DesktopSync.stop(context)
                    } else {
                        Notes.preferences.desktopFailure = ""
                        DesktopSync.start(context)
                        if (!Keepalive.allowedToRun(context)) Keepalive.askToRun(context)
                    }
                }
                .heightIn(min = 48.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                TextMMD(text = stringResource(R.string.desktop_title), style = MaterialTheme.typography.bodyLarge)
                TextMMD(
                    text = stringResource(if (running) R.string.desktop_what_on else R.string.desktop_what),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Spacer(Modifier.width(16.dp))
            SwitchMMD(checked = running, onCheckedChange = null, modifier = Modifier.semantics { toggleableState = ToggleableState(running) })
        }
        // A failed start is shown once: taking it clears it, so it is gone the next time.
        val failure = remember(running) { if (running) null else Notes.preferences.takeDesktopFailure() }
        val restricted = remember(running) { Keepalive.backgroundRestricted(context) }
        when (desktopWarning(running, failure != null, restricted)) {
            DesktopWarning.RESTRICTED -> {
                // DuraSpeed is MuditaOS's, and so is the Battery Manager in Developer options.
                val mudita = remember { SyncApps.hasDuraSpeed(context) }
                val what = stringResource(R.string.desktop_restricted_what)
                SettingRow(
                    stringResource(R.string.desktop_restricted),
                    if (mudita) what + " " + stringResource(R.string.desktop_restricted_mudita) else what,
                ) {
                    runCatching { context.startActivity(Keepalive.appInfo(context)) }
                }
            }
            DesktopWarning.STOPPED -> SettingRow(stringResource(R.string.desktop_stopped), stringResource(R.string.desktop_stopped_what, failure ?: "")) {
                DesktopSync.start(context)
            }
            DesktopWarning.NONE -> Unit
        }
        if (running) SettingRow(stringResource(R.string.desktop_show), stringResource(R.string.desktop_show_what)) { showing = true }
        }
        if (showing && running) ShowLinkDialog(onDismiss = { showing = false })
    }
    item {
        var only by remember { mutableStateOf(Notes.preferences.desktopVpnOnly) }
        val context = LocalContext.current
        val running by DesktopSync.running.collectAsState()
        // Read when the screen is drawn, which is when the reader looks: no timer polls for it.
        val vpnUp = remember(running, only) { Network.reachable(context).any { it.viaVpn } }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    only = !only
                    Notes.preferences.desktopVpnOnly = only
                }
                .heightIn(min = 48.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                TextMMD(text = stringResource(R.string.desktop_vpn_only), style = MaterialTheme.typography.bodyLarge)
                TextMMD(
                    text = stringResource(if (only) R.string.desktop_vpn_only_on else R.string.desktop_vpn_only_off),
                    style = MaterialTheme.typography.labelSmall,
                )
                if (running && only && !vpnUp) {
                    TextMMD(
                        text = stringResource(R.string.desktop_no_vpn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            SwitchMMD(checked = only, onCheckedChange = null, modifier = Modifier.semantics { toggleableState = ToggleableState(only) })
        }
    }
    item {
        val list by DesktopSync.browsers().list.collectAsState()
        // Drops what has gone 30 days unused as the screen is drawn; nothing polls for it.
        LaunchedEffect(Unit) { DesktopSync.browsers().refresh() }
        Column {
            TextMMD(
                text = stringResource(R.string.desktop_browsers),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            if (list.isEmpty()) {
                TextMMD(
                    text = stringResource(R.string.desktop_browsers_none),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                )
            } else {
                TextMMD(
                    text = stringResource(R.string.desktop_browsers_what, PairedBrowsers.MAX_BROWSERS),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                )
                for (b in list) key(b.id) { BrowserRow(b) }
                Leave(stringResource(R.string.desktop_remove_all), stringResource(R.string.desktop_remove_all_confirm)) {
                    DesktopSync.removeAllBrowsers()
                }
            }
        }
    }
}

/** One paired browser. Tap once and the row asks; tap it again and it is removed. */
@Composable
private fun BrowserRow(b: PairedBrowsers.Browser) {
    val armed = rememberArmed()
    val used = remember(b.lastUsed) { java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(b.lastUsed)) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (armed.value) DesktopSync.browsers().remove(b.id) else armed.value = true }
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        TextMMD(
            text = if (armed.value) stringResource(R.string.desktop_remove_confirm, b.label) else b.label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (armed.value) FontWeight.Bold else null,
        )
        if (!armed.value) TextMMD(text = stringResource(R.string.desktop_browser_used, used), style = MaterialTheme.typography.labelSmall)
    }
}

/** The address, the six-digit code, and the whole link. A new code each time it is opened. */
@Composable
private fun ShowLinkDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    // A new code each time it opens, and a new one whenever it runs out or is used, for as long
    // as the dialog is up. The one-second tick lives only while this is on screen.
    var shown by remember { mutableStateOf<Pairing.Shown?>(DesktopSync.pairing.issue().let { DesktopSync.pairing.show() }) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            shown = DesktopSync.pairing.show()
        }
    }
    val where = remember { Network.reachable(context) }
    val first = where.firstOrNull()
    EInkDialog(onDismiss = onDismiss) {
        TextMMD(text = stringResource(R.string.desktop_show), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(12.dp))
        if (first == null) {
            TextMMD(text = stringResource(R.string.desktop_no_address), style = MaterialTheme.typography.bodyMedium)
        } else {
            TextMMD(text = stringResource(R.string.desktop_open), style = MaterialTheme.typography.bodyMedium)
            for (w in where) {
                TextMMD(
                    text = "${w.label}  ${DesktopSync.address(w.address)}",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 12.dp),
                )
            }
            TextMMD(text = stringResource(R.string.desktop_code), style = MaterialTheme.typography.bodyMedium)
            val now = shown
            if (now == null) {
                TextMMD(text = stringResource(R.string.desktop_code_locked), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
            } else {
                TextMMD(
                    text = now.code.take(3) + " " + now.code.drop(3),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                TextMMD(text = stringResource(R.string.desktop_code_lasts, countdownText(now.leftMs)), style = MaterialTheme.typography.labelSmall)
            }
            TextMMD(text = stringResource(R.string.desktop_code_after), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp))
        }
        TextMMD(
            text = stringResource(R.string.desktop_done),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onDismiss).heightIn(min = 48.dp).padding(vertical = 12.dp),
        )
    }
}
