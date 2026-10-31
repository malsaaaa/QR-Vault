package com.qrvault.ui.screens.details

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qrvault.R
import com.qrvault.ui.LocalAppContainer
import com.qrvault.ui.components.BankLogo
import com.qrvault.ui.components.CenteredContent
import com.qrvault.ui.components.DeleteQrDialog
import com.qrvault.ui.components.QrPrimaryButton
import com.qrvault.ui.components.QrSurface
import com.qrvault.ui.components.QrThumbnail
import com.qrvault.ui.components.QrTonalButton
import com.qrvault.ui.components.QrTopBar
import com.qrvault.ui.components.SectionLabel
import com.qrvault.ui.screens.details.DetailsViewModel.DetailsEvent
import com.qrvault.ui.theme.ImmersiveBlack
import com.qrvault.ui.theme.ImmersiveOnBlack
import com.qrvault.ui.theme.QrPaper
import com.qrvault.util.BankApp
import com.qrvault.util.BankLaunchStrategies
import com.qrvault.util.DateFormatters
import com.qrvault.util.SmartLaunchResult
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun DetailsScreen(
    itemId: Long,
    onBack: () -> Unit,
    onOpenFullscreen: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    viewModel: DetailsViewModel = viewModel(factory = DetailsViewModel.factory(itemId)),
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val item by viewModel.item.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val paying by viewModel.paying.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                DetailsEvent.Deleted -> onBack()
                DetailsEvent.Failed -> snackbarHostState.showSnackbar(
                    context.getString(R.string.error_generic),
                )
                is DetailsEvent.PayResult -> handlePayResult(
                    context = context,
                    result = event.result,
                    snackbarHostState = snackbarHostState,
                    onRetry = viewModel::onPayClicked,
                )
            }
        }
    }

    Scaffold(
        topBar = {
            QrTopBar(
                title = stringResource(R.string.details_title),
                onBack = onBack,
                actions = {
                    if (item != null) {
                        IconButton(onClick = { item?.let { onEdit(it.id) } }) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.edit),
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val current = item
        if (current == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.not_available),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        val bank = BankApp.fromKey(current.bankApp)
        val imageFile = remember(current.imagePath) {
            container.imageStorage.fileFor(current.imagePath)
        }

        CenteredContent(modifier = Modifier.padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                QrHero(
                    imageFile = imageFile,
                    description = stringResource(
                        R.string.content_desc_qr_item,
                        current.provider,
                        current.name,
                    ),
                    onClick = { onOpenFullscreen(current.id) },
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = current.name,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    ProviderPill(provider = current.provider)
                    if (current.description.isNullOrBlank()) {
                        Text(
                            text = stringResource(R.string.no_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = current.description,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (bank.isLaunchable) {
                        PayAction(
                            bank = bank,
                            paying = paying,
                            onPay = viewModel::onPayClicked,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Pay is the main action when a bank is linked; otherwise the viewer is.
                        if (bank.isLaunchable) {
                            QrTonalButton(
                                text = stringResource(R.string.open_fullscreen),
                                onClick = { onOpenFullscreen(current.id) },
                                icon = Icons.Filled.OpenInFull,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            QrPrimaryButton(
                                text = stringResource(R.string.open_fullscreen),
                                onClick = { onOpenFullscreen(current.id) },
                                icon = Icons.Filled.OpenInFull,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        QrTonalButton(
                            text = stringResource(R.string.share),
                            onClick = {
                                val intent = viewModel.createShareIntent(context)
                                if (intent != null) {
                                    context.startActivity(
                                        Intent.createChooser(
                                            intent,
                                            context.getString(R.string.share_qr),
                                        ),
                                    )
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.share_failed),
                                        )
                                    }
                                }
                            },
                            icon = Icons.Filled.Share,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(stringResource(R.string.section_information))
                    QrSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            InfoRow(
                                icon = Icons.Filled.CalendarToday,
                                label = stringResource(R.string.created),
                                value = DateFormatters.format(current.createdAt),
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            InfoRow(
                                icon = Icons.Filled.Update,
                                label = stringResource(R.string.updated),
                                value = DateFormatters.format(current.updatedAt),
                            )
                        }
                    }
                }

                Spacer(Modifier.size(8.dp))
            }
        }
    }

    if (showDeleteDialog) {
        DeleteQrDialog(
            name = item?.name.orEmpty(),
            onConfirm = {
                showDeleteDialog = false
                viewModel.delete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

/** The QR image, large and centered on a white tile. Tapping opens the fullscreen viewer. */
@Composable
private fun QrHero(
    imageFile: File,
    description: String,
    onClick: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .aspectRatio(1f),
            shape = MaterialTheme.shapes.large,
            color = QrPaper,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
        ) {
            Box {
                QrThumbnail(
                    imageFile = imageFile,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = description,
                    inset = 16.dp,
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    shape = CircleShape,
                    color = ImmersiveBlack.copy(alpha = 0.6f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInFull,
                        contentDescription = null,
                        tint = ImmersiveOnBlack,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderPill(provider: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.AccountBalance,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = provider,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f),
        )
    }
}

/** Primary Pay button plus a one-line hint. Pay only opens the bank app; it never starts a payment. */
@Composable
private fun PayAction(
    bank: BankApp,
    paying: Boolean,
    onPay: () -> Unit,
) {
    val strategy = BankLaunchStrategies.forBank(bank)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        QrPrimaryButton(
            text = stringResource(R.string.pay_with_bank, bank.displayName),
            onClick = onPay,
            icon = Icons.Filled.QrCodeScanner,
            loading = paying,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            BankLogo(bank = bank, height = 32.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = bank.displayName,
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = stringResource(
                        if (strategy.supportsDirectScanner) R.string.pay_hint_direct else strategy.fallbackHintRes,
                        bank.displayName,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Turns a Smart Launch outcome into the lightest feedback that fits (nothing, toast or snackbar). */
private suspend fun handlePayResult(
    context: Context,
    result: SmartLaunchResult,
    snackbarHostState: SnackbarHostState,
    onRetry: () -> Unit,
) {
    when (result) {
        is SmartLaunchResult.ScannerOpened -> Unit

        // The bank app is now in front, so a toast (not a snackbar) is what the user can still see.
        is SmartLaunchResult.Fallback -> Toast.makeText(
            context,
            context.getString(
                BankLaunchStrategies.forBank(result.bank).fallbackToastRes,
                result.bank.displayName,
            ),
            Toast.LENGTH_LONG,
        ).show()

        SmartLaunchResult.NoBankLinked ->
            snackbarHostState.showSnackbar(context.getString(R.string.pay_no_bank))

        is SmartLaunchResult.NotInstalled -> {
            val storeUrl = result.bank.playStoreUrl
            val outcome = snackbarHostState.showSnackbar(
                message = context.getString(R.string.bank_app_not_installed, result.bank.displayName),
                actionLabel = storeUrl?.let { context.getString(R.string.open_play_store) },
            )
            if (outcome == SnackbarResult.ActionPerformed && storeUrl != null) {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(storeUrl)))
                } catch (e: ActivityNotFoundException) {
                    snackbarHostState.showSnackbar(context.getString(R.string.play_store_unavailable))
                }
            }
        }

        is SmartLaunchResult.Unavailable -> {
            val outcome = snackbarHostState.showSnackbar(
                message = context.getString(R.string.bank_app_unavailable, result.bank.displayName),
                actionLabel = context.getString(R.string.bank_app_info),
            )
            val pkg = result.bank.packageName
            if (outcome == SnackbarResult.ActionPerformed && pkg != null) {
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null)),
                    )
                } catch (e: ActivityNotFoundException) {
                    snackbarHostState.showSnackbar(context.getString(R.string.bank_app_launch_failed, result.bank.displayName))
                }
            }
        }

        is SmartLaunchResult.Failed -> {
            val outcome = snackbarHostState.showSnackbar(
                message = context.getString(R.string.bank_app_launch_failed, result.bank.displayName),
                actionLabel = context.getString(R.string.try_again),
            )
            if (outcome == SnackbarResult.ActionPerformed) onRetry()
        }
    }
}
