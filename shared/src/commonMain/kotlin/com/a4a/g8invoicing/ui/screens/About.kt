package com.a4a.g8invoicing.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.about_title_about
import com.a4a.g8invoicing.shared.resources.about_title_assistance
import com.a4a.g8invoicing.shared.resources.about_title_community
import com.a4a.g8invoicing.shared.resources.about_title_legal
import com.a4a.g8invoicing.shared.resources.about_title_licenses
import com.a4a.g8invoicing.shared.resources.about_title_version
import com.a4a.g8invoicing.shared.resources.about_title_website
import com.a4a.g8invoicing.shared.resources.about_website_link
import com.a4a.g8invoicing.shared.resources.account_bat_love
import com.a4a.g8invoicing.shared.resources.drawer_g8
import com.a4a.g8invoicing.shared.resources.info_header_description
import com.a4a.g8invoicing.ui.navigation.Category
import com.a4a.g8invoicing.ui.navigation.Screen
import com.a4a.g8invoicing.ui.navigation.TopBar
import com.a4a.g8invoicing.ui.screens.shared.ScaffoldWithDimmedOverlay
import com.a4a.g8invoicing.ui.shared.GeneralBottomBar
import com.a4a.g8invoicing.ui.shared.SettingsGroup
import com.a4a.g8invoicing.ui.shared.SettingsHeaderBlock
import com.a4a.g8invoicing.ui.shared.SettingsRow
import com.a4a.g8invoicing.ui.shared.animations.BatKiss
import com.a4a.g8invoicing.ui.shared.animations.LottieMascotHalo
import com.a4a.g8invoicing.ui.theme.AppColors
import org.jetbrains.compose.resources.stringResource

sealed class ExportResult {
    data class Success(val filePath: String) : ExportResult()
    data class Error(val message: String) : ExportResult()
}

@Composable
fun About(
    navController: NavController,
    onClickCategory: (Category) -> Unit,
    onClickBack: () -> Unit,
    versionName: String = "?",
    isCategoriesMenuOpen: Boolean = false,
    onCategoriesMenuOpenChange: (Boolean) -> Unit = {},
    showCategoryButton: Boolean = true,
) {
    val uriHandler = LocalUriHandler.current
    val isDimActive = remember { mutableStateOf(false) }
    val websiteUrl = stringResource(Res.string.about_website_link)
    val introPrefs: com.a4a.g8invoicing.data.IntroDismissPrefs = org.koin.compose.koinInject()
    var introDismissed by remember {
        mutableStateOf(introPrefs.isDismissed(com.a4a.g8invoicing.data.IntroDismissPrefs.KEY_INFO))
    }

    ScaffoldWithDimmedOverlay(
        isDimmed = isDimActive.value,
        onDismissDim = { isDimActive.value = false },
        containerColor = AppColors.screenGrouped,
        topBar = {
            TopBar(
                title = stringResource(Res.string.drawer_g8),
                navController = navController,
                onClickBackArrow = onClickBack,
                isCancelCtaDisplayed = false,
                appBarAction = if (introDismissed) {
                    com.a4a.g8invoicing.ui.navigation.AppBarAction(
                        icon = androidx.compose.material.icons.Icons.Outlined.Info,
                        description = "",
                        iconSizeDp = 18,
                        iconColor = AppColors.textPale,
                        onClick = {
                            introPrefs.setDismissed(
                                com.a4a.g8invoicing.data.IntroDismissPrefs.KEY_INFO, false
                            )
                            introDismissed = false
                        },
                    )
                } else null,
            )
        },
        bottomBar = {
            GeneralBottomBar(
                isButtonNewDisplayed = false,
                navController = navController,
                onClickCategory = onClickCategory,
                onChangeBackground = {
                    isDimActive.value = !isDimActive.value
                },
                isCategoriesMenuOpen = isCategoriesMenuOpen,
                onCategoriesMenuOpenChange = onCategoriesMenuOpenChange,
                showCategoryButton = showCategoryButton,
            )
        },
    ) { padding ->
        padding
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.screenGrouped),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxSize()
                    .padding(top = 120.dp, bottom = 140.dp, start = 16.dp, end = 16.dp),
            ) {
                if (!introDismissed) {
                    SettingsHeaderBlock(
                        description = stringResource(Res.string.info_header_description),
                        icon = Icons.Outlined.Info,
                        onDismiss = {
                            introPrefs.setDismissed(
                                com.a4a.g8invoicing.data.IntroDismissPrefs.KEY_INFO, true
                            )
                            introDismissed = true
                        },
                    )
                }

                // Block 1 — direct help + website
                SettingsGroup {
                    SettingsRow(
                        label = stringResource(Res.string.about_title_assistance),
                        onClick = { navController.navigate(Screen.InfoAssistance.name) },
                    )
                    SettingsRow(
                        label = stringResource(Res.string.about_title_website),
                        showChevron = false,
                        showDivider = false,
                        onClick = { uriHandler.openUri(websiteUrl) },
                        trailing = {
                            androidx.compose.material3.Text(
                                text = "↗",
                                color = com.a4a.g8invoicing.ui.theme.AppColors.textSecondary,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                            )
                        },
                    )
                }

                // Block 2 — about / news / version
                SettingsGroup {
                    SettingsRow(
                        label = stringResource(Res.string.about_title_about),
                        onClick = { navController.navigate(Screen.InfoAbout.name) },
                    )
                    SettingsRow(
                        label = stringResource(Res.string.about_title_community),
                        onClick = { navController.navigate(Screen.InfoNews.name) },
                    )
                    SettingsRow(
                        label = stringResource(Res.string.about_title_version),
                        value = versionName,
                        showChevron = false,
                        showDivider = false,
                        onClick = { navController.navigate(Screen.InfoVersion.name) },
                    )
                }

                // Block 3 — legal + licenses
                SettingsGroup {
                    SettingsRow(
                        label = stringResource(Res.string.about_title_legal),
                        onClick = { navController.navigate(Screen.InfoLegal.name) },
                    )
                    SettingsRow(
                        label = stringResource(Res.string.about_title_licenses),
                        showDivider = false,
                        onClick = { navController.navigate(Screen.InfoLicenses.name) },
                    )
                }

                // Easter egg BatKiss — tap replays the Lottie halo + heart.
                val numberOfIterations = remember { mutableIntStateOf(2) }

                LottieMascotHalo(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(220.dp)
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                        ) {
                            numberOfIterations.intValue += 1
                        },
                ) {
                    BatKiss(
                        modifier = Modifier
                            .width(250.dp)
                            .height(170.dp),
                        iterations = numberOfIterations.intValue,
                    )
                }
            }
        }
    }
}
