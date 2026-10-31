package com.qrvault.ui.screens.lock

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qrvault.R
import com.qrvault.data.local.settings.AppSettings
import com.qrvault.security.BiometricSupport
import com.qrvault.ui.LocalAppContainer
import com.qrvault.ui.components.PinPad
import com.qrvault.ui.components.QrOutlineButton
import com.qrvault.ui.components.QrPrimaryButton
import com.qrvault.ui.components.VaultEmblem
import com.qrvault.ui.components.rememberBiometricAuth
import com.qrvault.ui.theme.LocalReducedMotion
import com.qrvault.ui.theme.Motion
import com.qrvault.ui.theme.extendedColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil

private enum class LockMode { LOADING, ACTIONS, PIN }

@Composable
fun LockScreen(
    onUnlocked: () -> Unit,
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val settings by container.settingsRepository.settings
        .collectAsStateWithLifecycle<AppSettings?>(initialValue = null)
    val scope = rememberCoroutineScope()

    val hasBiometric = remember { BiometricSupport.hasBiometric(context) }
    val unlockAuth = rememberBiometricAuth(
        onSuccess = {
            scope.launch { container.pinSecurity.clearFailures() }
            onUnlocked()
        },
    )

    var showPinPad by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<Int?>(null) }
    var padNonce by remember { mutableIntStateOf(0) }
    var errorTick by remember { mutableIntStateOf(0) }
    var lockedUntil by remember { mutableLongStateOf(0L) }
    var secondsLeft by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val remaining = container.pinSecurity.lockoutRemainingMillis()
        if (remaining > 0) {
            lockedUntil = System.currentTimeMillis() + remaining
            pinError = R.string.pin_too_many_attempts
        }
    }

    // Visible lockout countdown. Purely presentational: the lockout itself is enforced by PinSecurity.
    LaunchedEffect(lockedUntil) {
        while (true) {
            val remaining = lockedUntil - System.currentTimeMillis()
            if (remaining <= 0) {
                secondsLeft = 0
                break
            }
            secondsLeft = ceil(remaining / 1000.0).toInt()
            delay(250)
        }
        if (pinError == R.string.pin_too_many_attempts) pinError = null
    }

    val verifyPin: (String) -> Unit = { pin ->
        val now = System.currentTimeMillis()
        if (now < lockedUntil) {
            pinError = R.string.pin_too_many_attempts
            padNonce++
            errorTick++
        } else {
            scope.launch {
                if (container.pinSecurity.verify(pin)) {
                    container.pinSecurity.clearFailures()
                    lockedUntil = 0L
                    pinError = null
                    onUnlocked()
                } else {
                    val remaining = container.pinSecurity.registerFailedAttempt()
                    if (remaining > 0) {
                        lockedUntil = System.currentTimeMillis() + remaining
                        pinError = R.string.pin_too_many_attempts
                    } else {
                        pinError = R.string.pin_incorrect
                    }
                    padNonce++
                    errorTick++
                }
            }
        }
    }

    val unlockAvailable = hasBiometric || BiometricSupport.isDeviceSecure(context)
    val pinSet = settings?.pinSet == true
    val mode = when {
        settings == null -> LockMode.LOADING
        showPinPad || (pinSet && !unlockAvailable) -> LockMode.PIN
        else -> LockMode.ACTIONS
    }
    val transitionMillis = if (reducedMotion) 0 else Motion.Medium
    val isLockedOut = secondsLeft > 0

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                VaultEmblem(size = 88.dp, badge = Icons.Filled.Lock)
                Spacer(Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.app_locked_title),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.app_locked_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(28.dp))

                AnimatedContent(
                    targetState = mode,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(transitionMillis)) togetherWith
                            fadeOut(animationSpec = tween(transitionMillis / 2))
                    },
                    label = "lockMode",
                ) { target ->
                    when (target) {
                        LockMode.LOADING -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 96.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }

                        LockMode.PIN -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PinStatus(
                                pinError = pinError,
                                secondsLeft = secondsLeft,
                            )
                            Spacer(Modifier.height(8.dp))
                            PinPad(
                                key = padNonce,
                                enabled = !isLockedOut,
                                errorTrigger = errorTick,
                                onPinSubmitted = verifyPin,
                            )
                            if (unlockAvailable) {
                                Spacer(Modifier.height(8.dp))
                                TextButton(onClick = { showPinPad = false }) {
                                    Text(stringResource(R.string.use_different_method))
                                }
                            }
                        }

                        LockMode.ACTIONS -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (unlockAvailable) {
                                QrPrimaryButton(
                                    text = stringResource(
                                        if (hasBiometric) {
                                            R.string.unlock_with_biometrics
                                        } else {
                                            R.string.use_device_credential
                                        },
                                    ),
                                    onClick = { unlockAuth() },
                                    icon = if (hasBiometric) Icons.Filled.Fingerprint else Icons.Filled.Lock,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (pinSet) {
                                    QrOutlineButton(
                                        text = stringResource(R.string.unlock_with_pin),
                                        onClick = { showPinPad = true },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.security_not_available),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(32.dp))
                Text(
                    text = stringResource(R.string.lock_privacy_note),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Fixed-height status line (error or lockout countdown) so the keypad never jumps. */
@Composable
private fun PinStatus(
    pinError: Int?,
    secondsLeft: Int,
) {
    val lockedOut = secondsLeft > 0
    val message = when {
        lockedOut -> stringResource(R.string.pin_lockout_countdown, secondsLeft)
        pinError != null -> stringResource(pinError)
        else -> ""
    }
    val color = when {
        lockedOut -> MaterialTheme.extendedColors.warning
        else -> MaterialTheme.colorScheme.error
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}
