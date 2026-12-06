package com.a4a.g8invoicing.ui.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.a4a.g8invoicing.ui.navigation.TopBar
import com.a4a.g8invoicing.ui.theme.AppColors
import com.a4a.g8invoicing.ui.theme.textBody
import com.a4a.g8invoicing.ui.theme.textBodyBold
import com.a4a.g8invoicing.ui.theme.textBodySmall
import com.a4a.g8invoicing.ui.theme.textSection

/**
 * iOS-style grouped settings primitives — the reusable building blocks for
 * Info, Mon compte, and every settings-sub-page the product grows into.
 *
 * Visual recipe matches Apple Settings post-iOS 16:
 *   - Page background = AppColors.divider (grey, subtle)
 *   - Group cards = AppColors.surface (white in light, dark card in dark)
 *     with 16.dp rounded corners
 *   - Rows hold a label + optional right-side value + chevron `›`
 *   - Rows inside a group separated by hair-line AppColors.divider
 *   - Section labels sit UPPERCASE in textSecondary above each group
 *   - A "header-bloc" appears at the top of the page (icon + title +
 *     description) as a single white card
 *   - A small grey hint can sit below a group, outside the card
 *
 * Nothing routes or stores state — these composables are presentation only
 * and the call-site owns navigation, listeners, and data.
 */

/**
 * Page shell: TopBar (back arrow + title) + grey background + scrollable
 * content area with uniform horizontal padding. [content] runs inside a
 * Column that lays groups out top-to-bottom with 24.dp spacing between
 * top-level elements.
 */
@Composable
fun SettingsScaffold(
    title: String,
    navController: NavController,
    onClickBack: () -> Unit,
    onReshowIntro: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        topBar = {
            TopBar(
                title = title,
                navController = navController,
                onClickBackArrow = onClickBack,
                isCancelCtaDisplayed = false,
                forceBackArrow = true,
                appBarAction = onReshowIntro?.let {
                    com.a4a.g8invoicing.ui.navigation.AppBarAction(
                        icon = Icons.Outlined.Info,
                        description = "",
                        iconSizeDp = 18,
                        iconColor = AppColors.textPale,
                        onClick = it,
                    )
                },
            )
        },
    ) { innerPadding ->
        innerPadding
        Column(
            modifier = Modifier
                .background(AppColors.screenGrouped)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 140.dp, bottom = 40.dp, start = 16.dp, end = 16.dp),
        ) {
            content()
        }
    }
}

/**
 * iOS-style top block: coloured icon tile on the left, title and
 * description stacked on the right. Uses the accent as the icon tile fill
 * so every section carries a recognisable product mark instead of a
 * generic grey square.
 */
@Composable
fun ColumnScope.SettingsHeaderBlock(
    title: String? = null,
    description: String,
    icon: ImageVector,
    onDismiss: (() -> Unit)? = null,
) {
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.surface, RoundedCornerShape(16.dp)),
    ) {
        // When the ✕ is present, carve 10dp of extra breathing room
        // below the absolute-positioned glyph before the icon + description
        // row begins so the two don't visually bump into each other.
        val topPadding = if (onDismiss != null) 26.dp else 16.dp
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = topPadding, bottom = 26.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    // Same tinted-accent-over-surface pattern as the gStore
                    // module cards — keeps the header bloc visually tied to
                    // the rest of the page instead of stealing all attention
                    // with a saturated solid-accent tile.
                    .background(AppColors.accent.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppColors.accent,
                )
            }
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f).padding(top = 2.dp, end = 20.dp)) {
                if (!title.isNullOrEmpty()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.textBodyBold.copy(
                            color = AppColors.textPrimary,
                            fontSize = 18.sp,
                        ),
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.textBodySmall.copy(
                        color = AppColors.textSecondary,
                        lineHeight = 18.sp,
                    ),
                )
            }
        }
        if (onDismiss != null) {
            Text(
                text = "✕",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                style = MaterialTheme.typography.textBodySmall.copy(
                    color = AppColors.textPale,
                    fontSize = 14.sp,
                ),
            )
        }
    }
    Spacer(Modifier.height(24.dp))
}

/**
 * Optional UPPERCASE label that sits above a [SettingsGroup] — iOS pattern
 * for "SAUVEGARDE", "PRÉFÉRENCES", etc. Rendered on the grey background,
 * not inside the group card.
 */
@Composable
fun ColumnScope.SettingsGroupLabel(text: String) {
    Text(
        text = text.uppercase(),
        modifier = Modifier.padding(start = 12.dp, bottom = 6.dp, top = 4.dp),
        style = MaterialTheme.typography.textSection,
    )
}

/**
 * White card that wraps a stack of [SettingsRow]s. Callers lay rows inside
 * [content] — the group itself doesn't render dividers automatically, each
 * row knows whether it's the last one and omits its trailing hair-line.
 */
@Composable
fun ColumnScope.SettingsGroup(
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.surface, RoundedCornerShape(16.dp)),
    ) {
        content()
    }
    Spacer(Modifier.height(24.dp))
}

/**
 * Standard row: label on the left, optional [value] on the right, optional
 * trailing chevron `›`. Set [onClick] to make the row tappable (whole row
 * highlights on press via Modifier.clickable's default ripple).
 *
 * [showChevron] defaults to true when [onClick] is non-null; set it to
 * false for info-only rows (e.g. Version). [showDivider] draws a 1.dp
 * hair-line below the row — the last row in a group should pass false.
 *
 * [trailing] overrides [value]+chevron when you need custom widgets like
 * an inline Switch (Mode sombre).
 */
@Composable
fun SettingsRow(
    label: String,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = onClick != null,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val rowModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Column(modifier = Modifier.fillMaxWidth().then(rowModifier)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                // iOS Settings pattern: elide the label when the row gets
                // tight (value + chevron keep their natural size). The
                // trailing padding guarantees at least a sliver of space
                // between label and value even when ellipsis doesn't fire.
                modifier = Modifier.weight(1f).padding(end = 2.dp),
                style = MaterialTheme.typography.textBody.copy(color = AppColors.textPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) {
                trailing()
            } else {
                if (value != null) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.textBody.copy(color = AppColors.textSecondary),
                    )
                }
                if (showChevron) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.textBody.copy(color = AppColors.textSecondary),
                    )
                }
            }
        }
        if (showDivider) {
            // 1.dp hair-line, inset 16.dp so it matches iOS pattern where
            // the separator doesn't touch the card edges.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp)
                    .height(1.dp)
                    .background(AppColors.divider),
            )
        }
    }
}

/**
 * Info block used on leaf pages that are "a paragraph + one or two
 * actions" (iOS "Software Update" pattern): white card, body text,
 * optional slot for CTAs. Not scrollable — the outer [SettingsScaffold]
 * scrolls.
 */
@Composable
fun ColumnScope.SettingsInfoBlock(
    body: String,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.surface, RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Text(
            text = body,
            style = MaterialTheme.typography.textBody.copy(
                color = AppColors.textPrimary,
                lineHeight = 22.sp,
            ),
            textAlign = TextAlign.Start,
        )
        content()
    }
    // 12dp gap below the block so a following SettingsHintText reads
    // as attached to it rather than floating 24dp away.
    Spacer(Modifier.height(12.dp))
}

/**
 * Generic white card used for leaf pages whose content doesn't fit the
 * single-paragraph [SettingsInfoBlock] shape — e.g. legal page with
 * inline links, or a bespoke row stack. Same chrome, free content slot.
 */
@Composable
fun ColumnScope.SettingsCardBlock(
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.surface, RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        content()
    }
    Spacer(Modifier.height(12.dp))
}

/**
 * Small-print note rendered on the grey background below a group or info
 * block — iOS uses this for secondary disclosures like "If you select
 * Update Tonight, iPhone will try to update when the device is locked…".
 * Hangs off ColumnScope so callers just drop it after the group they want
 * to annotate.
 */
@Composable
fun ColumnScope.SettingsHintText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        text = text,
        style = MaterialTheme.typography.textBodySmall.copy(
            color = AppColors.textSecondary,
            lineHeight = 18.sp,
        ),
        textAlign = TextAlign.Start,
    )
    Spacer(Modifier.height(8.dp))
}

/**
 * Primary solid button used on leaf pages inside a [SettingsInfoBlock].
 * Same violet palette as the dialog primary button so the two surfaces
 * read as the same visual language — the old gradient-bordered CTA
 * doesn't belong in this iOS-style world.
 */
@Composable
fun SettingsPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AppColors.buttonActive,
            contentColor = AppColors.textOnAccent,
        ),
    ) {
        // Explicit color override — textBody carries color = textPrimary
        // (black in light mode) so without this the button label would
        // inherit from the style instead of the Button's contentColor,
        // producing black text on violet.
        Text(
            text = text,
            style = MaterialTheme.typography.textBody.copy(
                fontWeight = FontWeight.Medium,
                color = AppColors.textOnAccent,
            ),
            textAlign = TextAlign.Center,
        )
    }
}
