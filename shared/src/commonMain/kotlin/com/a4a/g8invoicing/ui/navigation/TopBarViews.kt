package com.a4a.g8invoicing.ui.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.a4a.g8invoicing.ui.theme.textCta
import com.a4a.g8invoicing.ui.theme.textCtaDisabled

@Composable
fun TopBarActionView(
    appBarAction: AppBarAction?,
    iconSize: Dp,
) {
    appBarAction?.let {
        if (appBarAction.icon != null) {
            val perActionSize = appBarAction.iconSizeDp.dp
            // Per-action override wins when it diverges from the global
            // default (24dp) — settings-page "ⓘ" / reopen-intro action
            // wants a smaller, discreet glyph than the main bar actions.
            val renderedSize = if (appBarAction.iconSizeDp != 24) perActionSize else iconSize
            val tint = appBarAction.iconColor ?: MaterialTheme.colorScheme.onBackground
            IconButton(
                onClick = appBarAction.onClick,
            ) {
                Icon(
                    appBarAction.icon,
                    modifier = Modifier.size(renderedSize),
                    tint = tint,
                    contentDescription = appBarAction.description
                )
            }
        }
    }
}

@Composable
fun TopBarCtaView(
    onClick: () -> Unit,
    ctaText: String?,
    ctaTextDisabled: Boolean? = true,
) {
    val requiredFieldsAreFilled: Boolean = ctaTextDisabled ?: false

    var customModifier = Modifier
        .padding(end = 20.dp)
    customModifier = if (requiredFieldsAreFilled)
        customModifier.then(
            Modifier
                .clickable { onClick() }
        ) else customModifier

    Text(
        style = if (requiredFieldsAreFilled) MaterialTheme.typography.textCta
        else MaterialTheme.typography.textCtaDisabled,
        modifier = customModifier,
        text = ctaText ?: ""
    )
}
