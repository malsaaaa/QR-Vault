package com.qrvault.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** 4dp-based spacing scale. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Shared component sizes. */
object Sizes {
    /** Minimum touch target (Material / WCAG guidance). */
    val minTouch = 48.dp
    val buttonHeight = 52.dp
    val iconSmall = 18.dp
    val icon = 24.dp
    val iconLarge = 32.dp

    /** Content is centered and capped on tablets / foldables / landscape. */
    val contentMaxWidth = 640.dp
    val homeMaxWidth = 840.dp
}

/** Elevation is expressed mostly with tonal surfaces + hairlines; shadows are rare. */
object Elevations {
    val none = 0.dp
    val low = 1.dp
    val medium = 3.dp
    val high = 6.dp
}

/** Corner radius scale: small controls 10, cards 14, hero surfaces 20, sheets / dialogs 28. */
val QrVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
