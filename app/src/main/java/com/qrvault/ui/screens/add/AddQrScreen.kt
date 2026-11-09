package com.qrvault.ui.screens.add

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.qrvault.R
import com.qrvault.ui.LocalAppContainer
import com.qrvault.ui.components.BankLogo
import com.qrvault.ui.components.CenteredContent
import com.qrvault.ui.components.FormSection
import com.qrvault.ui.components.QrPrimaryButton
import com.qrvault.ui.components.QrSurface
import com.qrvault.ui.components.QrTonalButton
import com.qrvault.ui.components.QrTopBar
import com.qrvault.ui.components.SectionLabel
import com.qrvault.ui.screens.add.AddQrViewModel.AddQrEvent
import com.qrvault.ui.theme.QrPaper
import com.qrvault.ui.theme.Sizes
import com.qrvault.ui.theme.motionTween
import com.qrvault.util.BankApp
import com.qrvault.util.QrFormValidator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddQrScreen(
    itemId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onTakePhoto: () -> Unit,
    viewModel: AddQrViewModel = viewModel(key = "add_$itemId", factory = AddQrViewModel.factory(itemId)),
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.onImageSelected(uri)
    }
    val openGallery = {
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    LaunchedEffect(Unit) {
        container.pendingImage.collect { uri ->
            if (uri != null) {
                viewModel.onImageSelected(uri)
                container.clearPendingImage()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AddQrEvent.Saved -> onSaved()
                is AddQrEvent.Failed -> snackbarHostState.showSnackbar(
                    context.getString(event.messageRes),
                )
            }
        }
    }

    val imageToShow: Any? = uiState.selectedImage ?: uiState.item?.let {
        container.imageStorage.fileFor(it.imagePath)
    }
    val nameError = uiState.errors.contains(QrFormValidator.ValidationError.NAME_REQUIRED)
    val providerError = uiState.errors.contains(QrFormValidator.ValidationError.PROVIDER_REQUIRED)
    val imageError = uiState.errors.contains(QrFormValidator.ValidationError.IMAGE_REQUIRED)

    Scaffold(
        topBar = {
            QrTopBar(
                title = stringResource(
                    if (uiState.isEditing) R.string.edit_qr_title else R.string.add_qr_title,
                ),
                onBack = onBack,
            )
        },
        bottomBar = {
            SaveBar(
                saving = uiState.saving,
                onSave = {
                    focusManager.clearFocus()
                    viewModel.save()
                },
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
                ImageSection(
                    image = imageToShow,
                    showError = imageError,
                    enabled = !uiState.saving,
                    onGallery = { openGallery() },
                    onCamera = onTakePhoto,
                )

                FormSection(title = stringResource(R.string.section_details)) {
                    FormField(
                        value = uiState.name,
                        onValueChange = viewModel::onNameChange,
                        label = stringResource(R.string.field_name),
                        placeholder = stringResource(R.string.field_name_hint),
                        error = if (nameError) stringResource(R.string.error_name_required) else null,
                        enabled = !uiState.saving,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                    )
                    FormField(
                        value = uiState.provider,
                        onValueChange = viewModel::onProviderChange,
                        label = stringResource(R.string.field_provider),
                        placeholder = stringResource(R.string.field_provider_hint),
                        error = if (providerError) stringResource(R.string.error_provider_required) else null,
                        enabled = !uiState.saving,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                    )
                    FormField(
                        value = uiState.description,
                        onValueChange = viewModel::onDescriptionChange,
                        label = stringResource(R.string.field_description),
                        placeholder = stringResource(R.string.field_description_hint),
                        error = null,
                        enabled = !uiState.saving,
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() },
                        ),
                    )
                }

                BankAppSection(
                    selected = uiState.bankApp,
                    enabled = !uiState.saving,
                    onSelected = viewModel::onBankAppChange,
                )
            }
        }
    }
}

@Composable
private fun ImageSection(
    image: Any?,
    showError: Boolean,
    enabled: Boolean,
    onGallery: () -> Unit,
    onCamera: () -> Unit,
) {
    val errorColor = MaterialTheme.colorScheme.error
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(R.string.section_qr_image))
        QrSurface(
            modifier = Modifier.fillMaxWidth(),
            border = if (showError) {
                BorderStroke(1.5.dp, errorColor)
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            },
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Crossfade(
                    targetState = image,
                    modifier = Modifier.fillMaxWidth(),
                    animationSpec = motionTween(),
                    label = "qrPreview",
                ) { shown ->
                    if (shown == null) {
                        EmptyImageZone(onClick = onGallery, enabled = enabled)
                    } else {
                        ImagePreview(model = shown)
                    }
                }

                if (showError) {
                    Row(
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = errorColor,
                            modifier = Modifier.size(Sizes.iconSmall),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.error_image_required),
                            style = MaterialTheme.typography.bodySmall,
                            color = errorColor,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QrTonalButton(
                        text = stringResource(R.string.source_gallery),
                        onClick = onGallery,
                        icon = Icons.Filled.PhotoLibrary,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                    )
                    QrTonalButton(
                        text = stringResource(R.string.source_camera),
                        onClick = onCamera,
                        icon = Icons.Filled.PhotoCamera,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyImageZone(
    onClick: () -> Unit,
    enabled: Boolean,
) {
    val outline = MaterialTheme.colorScheme.outline
    val dashed = remember { PathEffect.dashPathEffect(floatArrayOf(18f, 14f)) }
    val clickLabel = stringResource(R.string.import_from_gallery)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.3f)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                enabled = enabled,
                onClickLabel = clickLabel,
                role = Role.Button,
                onClick = onClick,
            )
            .drawBehind {
                val strokeWidth = 1.5.dp.toPx()
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(width = strokeWidth, pathEffect = dashed),
                )
            }
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.QrCode2,
            contentDescription = stringResource(R.string.content_desc_no_image),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.image_drop_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.image_drop_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ImagePreview(model: Any) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.3f)
            .clip(MaterialTheme.shapes.medium)
            .background(QrPaper),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = model,
            contentDescription = stringResource(R.string.content_desc_image_preview),
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    error: String?,
    enabled: Boolean,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        isError = error != null,
        supportingText = { if (error != null) Text(error) },
        trailingIcon = if (error != null) {
            {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                )
            }
        } else {
            null
        },
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BankAppSection(
    selected: BankApp,
    enabled: Boolean,
    onSelected: (BankApp) -> Unit,
) {
    FormSection(title = stringResource(R.string.section_bank_app)) {
        Text(
            text = stringResource(R.string.bank_app_helper),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BankApp.entries.forEach { bank ->
                val isSelected = bank == selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelected(bank) },
                    enabled = enabled,
                    label = { Text(bank.displayName) },
                    leadingIcon = when {
                        // Every real app shows the generic bank icon (no brand logos are bundled).
                        bank != BankApp.NONE -> {
                            { BankLogo(bank = bank, height = 24.dp) }
                        }
                        isSelected -> {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                                )
                            }
                        }
                        else -> null
                    },
                )
            }
        }
    }
}

@Composable
private fun SaveBar(
    saving: Boolean,
    onSave: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.navigationBarsPadding().imePadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                QrPrimaryButton(
                    text = stringResource(R.string.save_qr),
                    onClick = onSave,
                    loading = saving,
                    modifier = Modifier
                        .widthIn(max = Sizes.contentMaxWidth)
                        .fillMaxWidth()
                        .padding(16.dp),
                )
            }
        }
    }
}
