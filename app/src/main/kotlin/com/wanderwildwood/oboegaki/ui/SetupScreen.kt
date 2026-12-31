package com.wanderwildwood.oboegaki.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.oboegaki.R

/**
 * The first screen, before there is anywhere to keep a note: one question, the three
 * ways as rows, and a row to a page that says what each one means.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(onNextcloud: () -> Unit, onWebDav: () -> Unit, onFolder: () -> Unit, onAbout: () -> Unit) {
    var explaining by rememberSaveable { mutableStateOf(false) }
    if (explaining) {
        SetupMeaningScreen(onBack = { explaining = false })
        return
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = stringResource(R.string.app_name)) },
                actions = { BarButton(Icons.Info, stringResource(R.string.cd_about), onAbout) },
            )
        },
    ) { contentPadding ->
        PagedColumn(modifier = Modifier.fillMaxSize().padding(contentPadding), contentPadding = PaddingValues(start = 20.dp, end = 12.dp)) {
            item {
                Spacer(Modifier.height(24.dp))
                TextMMD(
                    text = stringResource(R.string.setup_where),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(12.dp))
            }
            item { SetupRow(stringResource(R.string.setup_nextcloud), stringResource(R.string.setup_nextcloud_short), onNextcloud) }
            item { SetupRow(stringResource(R.string.setup_webdav), stringResource(R.string.setup_webdav_short), onWebDav) }
            item { SetupRow(stringResource(R.string.setup_folder), stringResource(R.string.setup_folder_short), onFolder) }
            item { SetupRow(stringResource(R.string.setup_meaning), null) { explaining = true } }
        }
    }
}

/** A bare row that opens a page: its name, what it is under it, and a chevron. */
@Composable
private fun SetupRow(title: String, value: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            TextMMD(text = title, style = MaterialTheme.typography.bodyMedium)
            if (value != null) TextMMD(text = value, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Chevron, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
    }
}

/** What each of the three ways means, in full, to be read before choosing one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetupMeaningScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = stringResource(R.string.setup_meaning_title)) },
                navigationIcon = { BarButton(Icons.Back, stringResource(R.string.cd_back), onBack) },
            )
        },
    ) { contentPadding ->
        PagedColumn(modifier = Modifier.fillMaxSize().padding(contentPadding), contentPadding = PaddingValues(start = 20.dp, end = 12.dp)) {
            item { Meaning(stringResource(R.string.setup_nextcloud), stringResource(R.string.setup_nextcloud_note)) }
            item { Meaning(stringResource(R.string.setup_webdav), stringResource(R.string.setup_webdav_note)) }
            item { Meaning(stringResource(R.string.setup_folder), stringResource(R.string.setup_folder_note)) }
        }
    }
}

@Composable
private fun Meaning(name: String, note: String) {
    Column {
        Spacer(Modifier.height(20.dp))
        TextMMD(text = name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(4.dp))
        TextMMD(text = note, style = MaterialTheme.typography.bodySmall)
    }
}
