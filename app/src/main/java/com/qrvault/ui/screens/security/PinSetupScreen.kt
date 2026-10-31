package com.qrvault.ui.screens.security

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qrvault.R
import com.qrvault.ui.components.CenteredContent
import com.qrvault.ui.components.PinPad
import com.qrvault.ui.components.QrTopBar
import com.qrvault.ui.screens.security.PinSetupViewModel.Stage
import com.qrvault.ui.theme.LocalReducedMotion
import com.qrvault.ui.theme.Motion
import com.qrvault.ui.theme.extendedColors
import com.qrvault.ui.theme.motionTween
import kotlinx.coroutines.delay

@Composable
fun PinSetupScreen(
    onBack: () -> Unit,
    viewModel: PinSetupViewModel = viewModel(factory = PinSetupViewModel.Factory),
) {
    val reducedMotion = LocalReducedMotion.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val padNonce by viewModel.padNonce.collectAsStateWithLifecycle()

    // Remember whether this flow started by verifying an existing PIN (a "change" flow).
    var hasCurrentStep by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.stage) {
        if (uiState.stage == Stage.CURRENT) hasCurrentStep = true
    }

    // Success is shown in-place for a moment, then we leave (instead of waiting on a snackbar).
    var successRes by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) {
        viewModel.events.collect { res ->
            successRes = res
            delay(1100)
            onBack()
        }
    }

    val transitionMillis = if (reducedMotion) 0 else Motion.Medium

    Scaffold(
        topBar = {
            QrTopBar(
                title = stringResource(if (hasCurrentStep) R.string.change_pin else R.string.set_pin),
                onBack = onBack,
            )
        },
    ) { padding ->
        CenteredContent(modifier = Modifier.padding(padding), maxWidth = 420.dp) {
            AnimatedContent(
                targetState = successRes,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    fadeIn(animationSpec = tween(transitionMillis)) togetherWith
                        fadeOut(animationSpec = tween(transitionMillis / 2))
                },
                label = "pinSetupState",
            ) { success ->
                if (success != null) {
                    SuccessPane(
                        message = stringResource(if (hasCurrentStep) R.string.pin_changed else success),
                    )
                } else {
                    val totalSteps = if (hasCurrentStep) 3 else 2
                    val currentStep = when (uiState.stage) {
                        Stage.CURRENT -> 1
                        Stage.NEW -> if (hasCurrentStep) 2 else 1
                        Stage.CONFIRM -> totalSteps
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        StepIndicator(current = currentStep, total = totalSteps)
                        Spacer(Modifier.height(28.dp))

                        AnimatedContent(
                            targetState = uiState.stage,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(transitionMillis)) togetherWith
                                    fadeOut(animationSpec = tween(transitionMillis / 2))
                            },
                            label = "pinStage",
                        ) { stage ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = when (stage) {
                                        Stage.CURRENT -> stringResource(R.string.pin_enter_current)
                                        Stage.NEW -> stringResource(R.string.pin_enter_new)
                                        Stage.CONFIRM -> stringResource(R.string.pin_repeat_new)
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (stage == Stage.CONFIRM) "" else stringResource(R.string.pin_hint_length),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            contentAlignment = Alignment.Center,
                        ) {
                            val errorRes = uiState.errorRes
                            if (errorRes != null) {
                                Text(
                                    text = stringResource(errorRes),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        PinPad(
                            key = padNonce,
                            errorTrigger = if (uiState.errorRes != null) padNonce.toInt().coerceAtLeast(1) else 0,
                            onPinSubmitted = viewModel::onPinSubmitted,
                        )
                    }
                }
            }
        }
    }
}

/** Segmented progress bar with a "Step x of y" caption. */
@Composable
private fun StepIndicator(
    current: Int,
    total: Int,
) {
    val caption = stringResource(R.string.pin_step_progress, current, total)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = caption },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(total) { index ->
                val reached = index < current
                val color by animateColorAsState(
                    targetValue = if (reached) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    animationSpec = motionTween(),
                    label = "stepColor",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = caption,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SuccessPane(message: String) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.6f,
        animationSpec = motionTween(Motion.Long),
        label = "successScale",
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier
                .size(88.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            shape = CircleShape,
            color = MaterialTheme.extendedColors.successContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.extendedColors.onSuccessContainer,
                    modifier = Modifier.size(44.dp),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.pin_saved_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
