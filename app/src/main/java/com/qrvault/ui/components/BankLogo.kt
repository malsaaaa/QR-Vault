package com.qrvault.ui.components

import android.annotation.SuppressLint
import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qrvault.ui.theme.QrPaper
import com.qrvault.util.BankApp

/**
 * Central mapping from [BankApp] to its brand logo.
 *
 * Logos are LOCAL drawables named `bank_logo_<name>` (vector XML, or transparent PNG/WebP when no
 * vector exists). Nothing is downloaded at runtime and no network permission is involved. A missing
 * file simply resolves to null and the UI shows the generic fallback icon, so assets can be added
 * one by one without touching code.
 *
 * Files live in `app/src/main/res/drawable/` (only add files obtained from the brand owner's own
 * brand centre / media kit, and follow that owner's usage rules). Current formats: vector XML for
 * Maybank/MAE, RHB and Touch 'n Go (converted 1:1 from supplied SVGs); lossless WebP for the rest:
 *
 * | App                | File name                    |
 * |--------------------|------------------------------|
 * | Maybank / MAE      | bank_logo_maybank            |
 * | CIMB OCTO          | bank_logo_cimb               |
 * | RHB                | bank_logo_rhb                |
 * | Public Bank / MyPB | bank_logo_public_bank        |
 * | Hong Leong         | bank_logo_hong_leong         |
 * | AmBank             | bank_logo_ambank             |
 * | BSN                | bank_logo_bsn                |
 * | Touch 'n Go eWallet| bank_logo_tng_ewallet        |
 * | PayPal             | bank_logo_paypal             |
 *
 * Do not redraw, recolour or crop logos. Keep the original proportions; the slot below uses
 * ContentScale.Fit so nothing is stretched. Logos are shown on a white tile in both themes because
 * several are transparent artwork designed for light backgrounds.
 */
object BankLogos {

    /** Drawable name for [bank], or null when the entry has no brand (NONE / OTHER). */
    fun resourceName(bank: BankApp): String? = when (bank) {
        BankApp.MAYBANK -> "bank_logo_maybank"
        BankApp.CIMB -> "bank_logo_cimb"
        BankApp.RHB -> "bank_logo_rhb"
        BankApp.PUBLIC_BANK -> "bank_logo_public_bank"
        BankApp.HONG_LEONG -> "bank_logo_hong_leong"
        BankApp.AMBANK -> "bank_logo_ambank"
        BankApp.BSN -> "bank_logo_bsn"
        BankApp.TNG_EWALLET -> "bank_logo_tng_ewallet"
        BankApp.PAYPAL -> "bank_logo_paypal"
        BankApp.NONE, BankApp.OTHER -> null
    }

    /** The bundled logo for [bank], or null if it has none or the file has not been added yet. */
    @DrawableRes
    @SuppressLint("DiscouragedApi")
    fun drawableFor(context: Context, bank: BankApp): Int? {
        val name = resourceName(bank) ?: return null
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        return id.takeIf { it != 0 }
    }
}

/**
 * A bank / payment app logo in a fixed-height slot, or the generic fallback icon when no logo is
 * bundled. Logos are scaled to fit (never stretched or cropped) on a neutral white tile so their
 * brand colours stay intact in both light and dark themes.
 *
 * Decorative: the app name is always shown next to it.
 */
@Composable
fun BankLogo(
    bank: BankApp,
    modifier: Modifier = Modifier,
    height: Dp = 28.dp,
) {
    val context = LocalContext.current
    val logo = remember(bank) { BankLogos.drawableFor(context, bank) }

    if (logo != null) {
        val painter = painterResource(logo)
        // The tile follows the logo's own proportions (1:1 up to 2:1) so wide wordmarks stay
        // readable and square marks are not letterboxed. The logo itself is never stretched.
        val intrinsic = painter.intrinsicSize
        val ratio = if (intrinsic.isSpecified && intrinsic.height > 0f) {
            (intrinsic.width / intrinsic.height).coerceIn(1f, 2f)
        } else {
            1f
        }
        Surface(
            modifier = modifier
                .size(width = height * ratio, height = height),
            shape = MaterialTheme.shapes.small,
            color = QrPaper,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(height * 0.1f),
                contentScale = ContentScale.Fit,
            )
        }
    } else {
        Surface(
            modifier = modifier.size(height),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.AccountBalance,
                    contentDescription = null,
                    modifier = Modifier.size(height * 0.6f),
                )
            }
        }
    }
}
