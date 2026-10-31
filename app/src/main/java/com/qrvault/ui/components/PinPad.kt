package com.qrvault.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.qrvault.R
import com.qrvault.ui.theme.LocalReducedMotion
import com.qrvault.ui.theme.Motion
import com.qrvault.ui.theme.motionTween
import com.qrvault.ui.theme.pressScale
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val MIN_PIN_LENGTH = 4
private const val MAX_PIN_LENGTH = 6

private val KeyGap = 16.dp
private val MinKeySize = 56.dp
private val MaxKeySize = 76.dp
private val SHAKE_TARGETS = listOf(-14f, 14f, -9f, 9f, -4f, 0f)
private val DIGIT_ROWS = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
)

/**
 * Numeric PIN entry: indicator dots + a 3x4 keypad.
 *
 * Behaviour is unchanged from the original pad: 4–6 digits, explicit confirm key, and the
 * entered digits reset whenever [key] changes. New: [enabled] (used during lockout) and
 * [errorTrigger] — change it to any non-zero value to play the shake / haptic error feedback.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PinPad(
    modifier: Modifier = Modifier,
    key: Any? = null,
    enabled: Boolean = true,
    errorTrigger: Int = 0,
    onPinSubmitted: (String) -> Unit,
) {
    var pin by remember(key) { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current

    LaunchedEffect(errorTrigger) {
        if (errorTrigger != 0) {
            showError = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (!reducedMotion) {
                for (target in SHAKE_TARGETS) {
                    shake.animateTo(target, tween(durationMillis = 55))
                }
            }
            delay(450)
            showError = false
        }
    }

    val canSubmit = enabled && pin.length >= MIN_PIN_LENGTH

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val keySize = ((maxWidth - KeyGap * 2 - 64.dp) / 3).coerceIn(MinKeySize, MaxKeySize)

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PinDots(
                filled = pin.length,
                total = MAX_PIN_LENGTH,
                isError = showError,
                modifier = Modifier.offset { IntOffset(shake.value.roundToInt(), 0) },
            )
            Spacer(Modifier.height(32.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(KeyGap),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DIGIT_ROWS.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(KeyGap)) {
                        row.forEach { digit ->
                            PinKey(label = digit, size = keySize, enabled = enabled) {
                                if (pin.length < MAX_PIN_LENGTH) {
                                    pin += digit
                                    showError = false
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(KeyGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconKey(
                        icon = Icons.AutoMirrored.Filled.Backspace,
                        description = stringResource(R.string.pin_delete),
                        size = keySize,
                        enabled = enabled && pin.isNotEmpty(),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { pin = pin.dropLast(1) },
                        onLongClick = { pin = "" },
                        onLongClickLabel = stringResource(R.string.pin_clear_all),
                    )
                    PinKey(label = "0", size = keySize, enabled = enabled) {
                        if (pin.length < MAX_PIN_LENGTH) {
                            pin += "0"
                            showError = false
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                    val confirmContainer by animateColorAsState(
                        targetValue = if (canSubmit) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        animationSpec = motionTween(),
                        label = "confirmKey",
                    )
                    IconKey(
                        icon = Icons.Filled.Check,
                        description = stringResource(R.string.pin_confirm),
                        size = keySize,
                        enabled = canSubmit,
                        tint = if (canSubmit) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        container = confirmContainer,
                        onClick = { onPinSubmitted(pin) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PinDots(
    filled: Int,
    total: Int,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.pin_digits_entered, filled)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { index ->
            val isFilled = index < filled
            val color by animateColorAsState(
                targetValue = when {
                    isError -> MaterialTheme.colorScheme.error
                    isFilled -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                animationSpec = motionTween(Motion.Short),
                label = "pinDotColor",
            )
            val scale by animateFloatAsState(
                targetValue = if (isFilled) 1f else 0.8f,
                animationSpec = motionTween(Motion.Short),
                label = "pinDotScale",
            )
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .background(color, CircleShape),
            )
        }
    }
}

@Composable
private fun PinKey(
    label: String,
    size: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(size)
            .pressScale(interaction, pressedScale = 0.94f),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        interactionSource = interaction,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.alpha(if (enabled) 1f else 0.4f),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IconKey(
    icon: ImageVector,
    description: String,
    size: Dp,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = Color.Transparent,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(container)
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) tint else tint.copy(alpha = 0.4f),
            modifier = Modifier.size(26.dp),
        )
    }
}
