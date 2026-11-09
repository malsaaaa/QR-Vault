package com.qrvault.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qrvault.util.BankApp

/**
 * Generic icon tile shown next to a bank / payment app.
 *
 * QR Vault deliberately ships no brand logos: bank and payment-provider logos are trademarks of
 * their owners and are not covered by this project's license. The app's name is always shown next
 * to this icon, so it is purely decorative.
 *
 * [bank] is kept in the signature so a different icon per app can be added later without changing
 * the call sites.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun BankLogo(
    bank: BankApp,
    modifier: Modifier = Modifier,
    height: Dp = 28.dp,
) {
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
