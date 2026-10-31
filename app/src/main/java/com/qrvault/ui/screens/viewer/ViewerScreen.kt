package com.qrvault.ui.screens.viewer

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.qrvault.R
import com.qrvault.ui.LocalAppContainer
import com.qrvault.ui.theme.ImmersiveBlack
import com.qrvault.ui.theme.ImmersiveOnBlack
import com.qrvault.ui.theme.LocalReducedMotion
import com.qrvault.ui.theme.QrPaper
import com.qrvault.ui.theme.motionTween

/**
 * Fullscreen QR viewer. The image is never dimmed, cropped or overlaid: only a thin gradient
 * behind the top controls. While open it (optionally) boosts the window brightness so the code
 * is easy to scan, and always restores the previous brightness on exit.
 */
@Composable
fun ViewerScreen(
    itemId: Long,
    onBack: () -> Unit,
    viewModel: ViewerViewModel = viewModel(factory = ViewerViewModel.factory(itemId)),
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val item by viewModel.item.collectAsStateWithLifecycle()
    var controlsVisible by remember { mutableStateOf(true) }
    var boostBrightness by remember { mutableStateOf(true) }

    val view = LocalView.current
    val window = (view.context as? Activity)?.window

    BackHandler { onBack() }

    LaunchedEffect(controlsVisible) {
        if (window != null) {
            val controller = WindowInsetsControllerCompat(window, view)
            if (controlsVisible) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Light status / navigation icons on the black background; restore everything on exit.
    DisposableEffect(window, view) {
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        val previousStatus = controller?.isAppearanceLightStatusBars
        val previousNav = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            if (controller != null) {
                previousStatus?.let { controller.isAppearanceLightStatusBars = it }
                previousNav?.let { controller.isAppearanceLightNavigationBars = it }
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(window, boostBrightness) {
        // Capture the value now: reading the state inside onDispose would see the *next* value.
        val boost = boostBrightness
        val previous = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (window != null && boost) {
            val params = window.attributes
            params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
            window.attributes = params
        }
        onDispose {
            if (window != null && boost) {
                val params = window.attributes
                params.screenBrightness = previous
                window.attributes = params
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ImmersiveBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = stringResource(R.string.viewer_hint),
            ) { controlsVisible = !controlsVisible },
        contentAlignment = Alignment.Center,
    ) {
        item?.let { current ->
            val imageFile = remember(current.imagePath) {
                container.imageStorage.fileFor(current.imagePath)
            }
            val request = remember(imageFile, reducedMotion) {
                ImageRequest.Builder(context)
                    .data(imageFile)
                    .crossfade(!reducedMotion)
                    .build()
            }
            Surface(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 56.dp),
                shape = MaterialTheme.shapes.large,
                color = QrPaper,
            ) {
                AsyncImage(
                    model = request,
                    contentDescription = stringResource(
                        R.string.content_desc_qr_item,
                        current.provider,
                        current.name,
                    ),
                    modifier = Modifier.padding(12.dp),
                    contentScale = ContentScale.Fit,
                )
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(motionTween()),
            exit = fadeOut(motionTween()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(ImmersiveBlack.copy(alpha = 0.7f), Color.Transparent),
                        ),
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = ImmersiveOnBlack,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    item?.let { current ->
                        Text(
                            text = current.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = ImmersiveOnBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = current.provider,
                            style = MaterialTheme.typography.bodySmall,
                            color = ImmersiveOnBlack.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = { boostBrightness = !boostBrightness }) {
                    Icon(
                        imageVector = if (boostBrightness) {
                            Icons.Filled.BrightnessHigh
                        } else {
                            Icons.Filled.BrightnessLow
                        },
                        contentDescription = stringResource(
                            if (boostBrightness) {
                                R.string.brightness_boost_on
                            } else {
                                R.string.brightness_boost_off
                            },
                        ),
                        tint = if (boostBrightness) ImmersiveOnBlack else ImmersiveOnBlack.copy(alpha = 0.6f),
                    )
                }
            }
        }
    }
}
