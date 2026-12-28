package com.marcvales.noscreen.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.marcvales.noscreen.R
import com.marcvales.noscreen.watch.WatchStatus

@Composable
fun HomeScreen(
    state: HomeState,
    status: WatchStatus,
    actions: HomeActions,
    loadIcon: suspend (String) -> ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { insets ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(insets)
                    .consumeWindowInsets(insets)
                    .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.query.isBlank()) {
                settings(state, status, actions)
            }
            item(key = "search") { AppSearch(state.query, actions.search) }
            if (state.apps?.isEmpty() == true) {
                item { Text(stringResource(R.string.apps_none)) }
            }
            items(state.apps.orEmpty(), key = { it.app.packageName }) { AppRow(it, actions.setSelected, loadIcon) }
        }
    }
}

private fun LazyListScope.settings(
    state: HomeState,
    status: WatchStatus,
    actions: HomeActions,
) {
    item { Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium) }
    if (!status.isWatching) {
        item { WatchCard(actions.openWatchSettings) }
    }
    if (!status.canNotify) {
        item { NotifyCard(actions.allowNotifications) }
    }
    item { WaitSettings(state, actions) }
    item { UnlockSettings(state, actions) }
}

@Composable
private fun WatchCard(onAction: () -> Unit) =
    SetupCard(
        title = stringResource(R.string.setup_watch_title),
        text = stringResource(R.string.setup_watch_text),
        action = stringResource(R.string.setup_watch_action),
        onAction = onAction,
    )

@Composable
private fun NotifyCard(onAction: () -> Unit) =
    SetupCard(
        title = stringResource(R.string.setup_notify_title),
        text = stringResource(R.string.setup_notify_text),
        action = stringResource(R.string.setup_notify_action),
        onAction = onAction,
    )

@Composable
private fun SetupCard(
    title: String,
    text: String,
    action: String,
    onAction: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text)
            Button(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun WaitSettings(
    state: HomeState,
    actions: HomeActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.wait_title), style = MaterialTheme.typography.titleMedium)
        AmountField(state.waitText, stringResource(R.string.wait_label), state.isWaitValid, actions.setWait)
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .toggleable(state.opensAutomatically, role = Role.Switch) { actions.setOpensAutomatically(it) }
                    .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.opens_automatically), modifier = Modifier.weight(1f))
            Switch(checked = state.opensAutomatically, onCheckedChange = null)
        }
    }
}

@Composable
private fun UnlockSettings(
    state: HomeState,
    actions: HomeActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.unlock_title), style = MaterialTheme.typography.titleMedium)
        Choice(stringResource(R.string.unlock_until_leaving), !state.isUnlockTimed) { actions.setUnlockTimed(false) }
        Choice(stringResource(R.string.unlock_timed), state.isUnlockTimed) { actions.setUnlockTimed(true) }
        if (state.isUnlockTimed) {
            AmountField(
                text = state.minutesText,
                label = stringResource(R.string.unlock_minutes_label),
                isValid = state.areMinutesValid,
                onChange = actions.setUnlockMinutes,
            )
        }
    }
}

@Composable
private fun Choice(
    text: String,
    isChosen: Boolean,
    onChoose: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(isChosen, role = Role.RadioButton, onClick = onChoose)
                .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = isChosen, onClick = null)
        Text(text)
    }
}

@Composable
private fun AmountField(
    text: String,
    label: String,
    isValid: Boolean,
    onChange: (String) -> Unit,
) {
    var typed by remember { mutableStateOf(text) }
    OutlinedTextField(
        value = typed,
        onValueChange = {
            typed = it
            onChange(it)
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        supportingText = if (isValid) null else ({ Text(stringResource(R.string.amount_error)) }),
        isError = !isValid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun AppSearch(
    query: String,
    onSearch: (String) -> Unit,
) {
    var typed by remember { mutableStateOf(query) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.apps_title), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = typed,
            onValueChange = {
                typed = it
                onSearch(it)
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.apps_search)) },
            singleLine = true,
        )
    }
}

@Composable
private fun AppRow(
    choice: AppChoice,
    onSelect: (String, Boolean) -> Unit,
    loadIcon: suspend (String) -> ImageBitmap?,
) {
    val packageName = choice.app.packageName
    val icon by produceState<ImageBitmap?>(null, packageName) { value = loadIcon(packageName) }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(choice.isSelected, role = Role.Checkbox) { onSelect(packageName, it) }
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.size(40.dp)) {
            icon?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
        }
        Text(choice.app.label, modifier = Modifier.weight(1f))
        Checkbox(checked = choice.isSelected, onCheckedChange = null)
    }
}
