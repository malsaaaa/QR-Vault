package com.qrvault.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qrvault.BuildConfig
import com.qrvault.R
import com.qrvault.security.BiometricSupport
import com.qrvault.ui.LocalAppContainer
import com.qrvault.ui.components.CenteredContent
import com.qrvault.ui.components.QrSurface
import com.qrvault.ui.components.QrTopBar
import com.qrvault.ui.components.SectionLabel
import com.qrvault.util.AutoLockOption
import com.qrvault.util.ThemeMode
import com.qrvault.util.ViewMode
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onPinSetup: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val biometricAvailable = remember { BiometricSupport.hasBiometric(context) }
    val deviceSecure = remember { BiometricSupport.isDeviceSecure(context) }

    var privacyDialog by remember { mutableStateOf(false) }
    var licensesDialog by remember { mutableStateOf(false) }
    var autoLockSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { res ->
            snackbarHostState.showSnackbar(context.getString(res))
        }
    }

    Scaffold(
        topBar = {
            QrTopBar(
                title = stringResource(R.string.settings_title),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(modifier = Modifier.padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // ---- Appearance -------------------------------------------------------
                SettingsGroup(title = stringResource(R.string.section_appearance)) {
                    SettingBlock(
                        icon = Icons.Filled.Palette,
                        title = stringResource(R.string.theme_mode),
                        description = stringResource(R.string.theme_mode_desc),
                    ) {
                        SegmentedChoice(
                            options = ThemeMode.entries,
                            selected = settings.themeMode,
                            label = { mode ->
                                if (mode == ThemeMode.SYSTEM) {
                                    stringResource(R.string.theme_system_short)
                                } else {
                                    stringResource(mode.labelRes)
                                }
                            },
                            onSelect = viewModel::setThemeMode,
                        )
                    }
                }

                // ---- Collection -------------------------------------------------------
                SettingsGroup(title = stringResource(R.string.section_collection)) {
                    SettingBlock(
                        icon = Icons.Filled.GridView,
                        title = stringResource(R.string.default_view),
                        description = stringResource(R.string.default_view_desc),
                    ) {
                        SegmentedChoice(
                            options = ViewMode.entries,
                            selected = settings.defaultViewMode,
                            label = { mode -> stringResource(mode.labelRes) },
                            onSelect = viewModel::setDefaultView,
                        )
                    }
                    SettingsDivider()
                    SwitchRow(
                        icon = Icons.Filled.Delete,
                        title = stringResource(R.string.confirm_before_delete),
                        description = stringResource(R.string.confirm_before_delete_desc),
                        checked = settings.confirmDelete,
                        onCheckedChange = viewModel::setConfirmDelete,
                    )
                }

                // ---- Security & privacy ----------------------------------------------
                SettingsGroup(title = stringResource(R.string.section_security_privacy)) {
                    SwitchRow(
                        icon = Icons.Filled.Lock,
                        title = stringResource(R.string.app_lock),
                        description = stringResource(R.string.app_lock_desc),
                        checked = settings.lockEnabled,
                        onCheckedChange = { viewModel.setLockEnabled(it, context) },
                    )
                    if (settings.lockEnabled) {
                        SettingsDivider()
                        NavigationRow(
                            icon = Icons.Filled.Timer,
                            title = stringResource(R.string.auto_lock),
                            value = stringResource(AutoLockOption.fromMillis(settings.autoLockMillis).labelRes),
                            onClick = { autoLockSheet = true },
                        )
                        SettingsDivider()
                        SwitchRow(
                            icon = Icons.Filled.Fingerprint,
                            title = stringResource(R.string.use_biometric),
                            description = stringResource(R.string.use_biometric_desc),
                            checked = settings.biometricEnabled && biometricAvailable,
                            enabled = biometricAvailable,
                            onCheckedChange = viewModel::setBiometricEnabled,
                        )
                        if (!biometricAvailable) {
                            SettingsNote(text = stringResource(R.string.biometric_unavailable))
                        }
                        if (!deviceSecure) {
                            SettingsNote(
                                text = stringResource(R.string.security_not_available),
                                isError = true,
                            )
                        }
                        SettingsDivider()
                        NavigationRow(
                            icon = Icons.Filled.Lock,
                            title = stringResource(R.string.lock_now),
                            description = stringResource(R.string.lock_now_desc),
                            onClick = { container.lockController.lockNow() },
                        )
                    }
                    SettingsDivider()
                    NavigationRow(
                        icon = Icons.Filled.Key,
                        title = stringResource(if (settings.pinSet) R.string.change_pin else R.string.set_pin),
                        description = stringResource(
                            if (settings.pinSet) R.string.change_pin_desc else R.string.set_pin_desc,
                        ),
                        onClick = onPinSetup,
                    )
                }

                // ---- About ------------------------------------------------------------
                SettingsGroup(title = stringResource(R.string.section_about)) {
                    NavigationRow(
                        icon = Icons.Filled.Info,
                        title = stringResource(R.string.version, BuildConfig.VERSION_NAME),
                        description = stringResource(R.string.about_tagline),
                        onClick = null,
                    )
                    SettingsDivider()
                    NavigationRow(
                        icon = Icons.Filled.PrivacyTip,
                        title = stringResource(R.string.privacy),
                        description = stringResource(R.string.privacy_desc),
                        onClick = { privacyDialog = true },
                    )
                    SettingsDivider()
                    NavigationRow(
                        icon = Icons.Filled.Description,
                        title = stringResource(R.string.licenses),
                        description = stringResource(R.string.licenses_desc),
                        onClick = { licensesDialog = true },
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (autoLockSheet) {
        AutoLockSheet(
            selectedMillis = settings.autoLockMillis,
            onSelect = viewModel::setAutoLockMillis,
            onDismiss = { autoLockSheet = false },
        )
    }

    if (privacyDialog) {
        AlertDialog(
            onDismissRequest = { privacyDialog = false },
            icon = { Icon(Icons.Filled.PrivacyTip, contentDescription = null) },
            title = { Text(stringResource(R.string.privacy)) },
            text = { Text(stringResource(R.string.privacy_body)) },
            confirmButton = {
                TextButton(onClick = { privacyDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }

    if (licensesDialog) {
        AlertDialog(
            onDismissRequest = { licensesDialog = false },
            title = { Text(stringResource(R.string.licenses)) },
            text = { Text(licenseText()) },
            confirmButton = {
                TextButton(onClick = { licensesDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}

// ---- Building blocks --------------------------------------------------------------------

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(title)
        QrSurface(modifier = Modifier.fillMaxWidth()) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 64.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun IconTile(icon: ImageVector) {
    Surface(
        modifier = Modifier.size(36.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun RowTexts(
    title: String,
    description: String?,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val alpha = if (enabled) 1f else 0.5f
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
        )
        if (description != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
            )
        }
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    description: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon)
        Spacer(Modifier.width(16.dp))
        RowTexts(
            title = title,
            description = description,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** A tappable row with an optional trailing value and chevron. Non-interactive when [onClick] is null. */
@Composable
private fun NavigationRow(
    icon: ImageVector,
    title: String,
    onClick: (() -> Unit)?,
    description: String? = null,
    value: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon)
        Spacer(Modifier.width(16.dp))
        RowTexts(title = title, description = description, modifier = Modifier.weight(1f))
        if (value != null) {
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A setting whose control sits below its label (e.g. a segmented choice). */
@Composable
private fun SettingBlock(
    icon: ImageVector,
    title: String,
    description: String?,
    control: @Composable () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon)
            Spacer(Modifier.width(16.dp))
            RowTexts(title = title, description = description, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        control()
    }
}

@Composable
private fun SettingsNote(
    text: String,
    isError: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 64.dp, end = 16.dp, bottom = 10.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SegmentedChoice(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(
                    text = label(option),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutoLockSheet(
    selectedMillis: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    val selected = AutoLockOption.fromMillis(selectedMillis)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(modifier = Modifier.padding(bottom = 16.dp)) {
            Text(
                text = stringResource(R.string.auto_lock),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.auto_lock_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(12.dp))
            Column(modifier = Modifier.selectableGroup()) {
                AutoLockOption.ordered.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .selectable(
                                selected = option == selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onSelect(option.millis)
                                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                                        if (!sheetState.isVisible) onDismiss()
                                    }
                                },
                            )
                            .padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = stringResource(option.labelRes),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

private fun licenseText(): String {
    return """
        QR Vault uses the following open-source libraries:

        • Jetpack Compose (Apache License 2.0)
        • Jetpack Compose Material 3 (Apache License 2.0)
        • AndroidX Core / Lifecycle / Navigation / Room / DataStore / Activity (Apache License 2.0)
        • CameraX (Apache License 2.0)
        • Coil (Apache License 2.0)
        • AndroidX Biometric (Apache License 2.0)
        • Kotlin (Apache License 2.0)
    """.trimIndent()
}
