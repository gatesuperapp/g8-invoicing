package com.a4a.g8invoicing.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.a4a.g8invoicing.getAppVersion
import com.a4a.g8invoicing.ui.screens.About
import com.a4a.g8invoicing.ui.screens.InfoAboutScreen
import com.a4a.g8invoicing.ui.screens.InfoAssistanceScreen
import com.a4a.g8invoicing.ui.screens.InfoLegalScreen
import com.a4a.g8invoicing.ui.screens.InfoLicensesScreen
import com.a4a.g8invoicing.ui.screens.InfoNewsScreen
import com.a4a.g8invoicing.ui.screens.InfoVersionScreen
import com.a4a.g8invoicing.ui.shared.PlatformBackHandler
import com.a4a.g8invoicing.ui.shared.currentTimeMillis

/**
 * Info root + its 6 iOS-style leaf sub-pages. The root keeps the drawer
 * bottom bar (GeneralBottomBar) and the "double back = exit" gesture;
 * the sub-pages are plain SettingsScaffold screens that just rely on the
 * NavController's back stack (back button in the TopBar + hardware back
 * both work).
 */
fun NavGraphBuilder.about(
    navController: NavController,
    onClickCategory: (Category) -> Unit,
    onClickBack: () -> Unit,
    onComposeEmail: (String, String, String) -> Unit = { _, _, _ -> },
    showCategoryButton: Boolean = true,
) {
    composable(route = Screen.About.name) {
        var isCategoriesMenuOpen by remember { mutableStateOf(false) }
        var lastBackPressTime by remember { mutableStateOf(0L) }
        val versionName = getAppVersion()

        PlatformBackHandler {
            val currentTime = currentTimeMillis()
            if (currentTime - lastBackPressTime < 2000) {
                // Double back - exit
            } else {
                lastBackPressTime = currentTime
                isCategoriesMenuOpen = true
            }
        }

        About(
            navController = navController,
            onClickCategory = onClickCategory,
            onClickBack = onClickBack,
            versionName = versionName,
            isCategoriesMenuOpen = isCategoriesMenuOpen,
            onCategoriesMenuOpenChange = { isCategoriesMenuOpen = it },
            showCategoryButton = showCategoryButton,
        )
    }

    composable(route = Screen.InfoAssistance.name) {
        InfoAssistanceScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
            onComposeEmail = onComposeEmail,
        )
    }

    composable(route = Screen.InfoAbout.name) {
        InfoAboutScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }

    composable(route = Screen.InfoNews.name) {
        InfoNewsScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }

    composable(route = Screen.InfoVersion.name) {
        InfoVersionScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
            versionName = getAppVersion(),
        )
    }

    composable(route = Screen.InfoLegal.name) {
        InfoLegalScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }

    composable(route = Screen.InfoLicenses.name) {
        InfoLicensesScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }
}
