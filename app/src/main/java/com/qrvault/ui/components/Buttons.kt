package com.qrvault.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qrvault.ui.theme.Sizes
import com.qrvault.ui.theme.pressScale

/*
 * Button hierarchy
 *   QrPrimaryButton  - the one main action on a screen (filled, ink navy)
 *   QrTonalButton    - important secondary action (tonal)
 *   QrOutlineButton  - tertiary / destructive actions (outlined)
 * All share a 52dp minimum height, the medium corner radius and a subtle press scale.
 */

private val ButtonPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)

@Composable
fun QrPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = { if (!loading) onClick() },
        modifier = modifier
            .heightIn(min = Sizes.buttonHeight)
            .pressScale(interaction),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        contentPadding = ButtonPadding,
        interactionSource = interaction,
    ) {
        ButtonLabel(text = text, icon = icon, loading = loading)
    }
}

@Composable
fun QrTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = Sizes.buttonHeight)
            .pressScale(interaction),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        contentPadding = ButtonPadding,
        interactionSource = interaction,
    ) {
        ButtonLabel(text = text, icon = icon, loading = false)
    }
}

@Composable
fun QrOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val accent = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val borderColor = if (destructive) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
    } else {
        MaterialTheme.colorScheme.outline
    }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = Sizes.buttonHeight)
            .pressScale(interaction),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
        border = BorderStroke(1.dp, borderColor),
        contentPadding = ButtonPadding,
        interactionSource = interaction,
    ) {
        ButtonLabel(text = text, icon = icon, loading = false)
    }
}

/** Emits [icon] / spinner + label into the enclosing button row. */
@Composable
private fun ButtonLabel(
    text: String,
    icon: ImageVector?,
    loading: Boolean,
) {
    if (loading) {
        CircularProgressIndicator(
            modifier = Modifier.size(Sizes.iconSmall),
            strokeWidth = 2.dp,
            color = LocalContentColor.current,
        )
        Spacer(Modifier.width(10.dp))
    } else if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(Sizes.iconSmall),
        )
        Spacer(Modifier.width(8.dp))
    }
    Text(text = text, textAlign = TextAlign.Center)
}
