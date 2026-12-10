package com.a4a.g8invoicing.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.a4a.g8invoicing.ui.screens.Account
import com.a4a.g8invoicing.ui.screens.AccountBackupDataScreen
import com.a4a.g8invoicing.ui.screens.AccountBackupPdfScreen
import com.a4a.g8invoicing.ui.screens.AccountCurrencyScreen
import com.a4a.g8invoicing.ui.screens.AccountLanguageScreen
import com.a4a.g8invoicing.ui.screens.AccountPremiumAdvancedScreen
import com.a4a.g8invoicing.ui.screens.AccountPremiumBenefitsScreen
import com.a4a.g8invoicing.ui.screens.AccountPremiumConnectScreen
import com.a4a.g8invoicing.ui.screens.AccountPremiumInfoScreen
import com.a4a.g8invoicing.ui.screens.AccountPremiumScreen
import com.a4a.g8invoicing.ui.screens.ExportResult
import com.a4a.g8invoicing.ui.shared.PlatformBackHandler
import com.a4a.g8invoicing.ui.shared.currentTimeMillis

fun NavGraphBuilder.account(
    navController: NavController,
    onClickCategory: (Category) -> Unit,
    onClickBack: () -> Unit,
    onShareContent: (String) -> Unit = {},
    onExportDatabase: () -> ExportResult = { ExportResult.Error("Not available on this platform") },
    onSendDatabaseByEmail: (String) -> Unit = {},
    // Sets the pending-email state in MainCompose so DatabaseEmailDialog
    // ("Veux-tu te l'envoyer par mail ?") fires. Distinct from
    // onSendDatabaseByEmail which bypasses the prompt and launches the
    // email intent directly.
    onBackupExportedPromptEmail: (String) -> Unit = {},
    onRestoreDatabase: () -> Unit = {},
    isDarkMode: Boolean = false,
    onSetDarkMode: (Boolean) -> Unit = {},
) {
    composable(
        // Optional ?section=... lets callers force-expand a CollapsibleSection
        // on landing (e.g. Sidebar → Gérer mes entreprises → section=my_companies).
        route = Screen.Account.name + "?section={section}",
        arguments = listOf(
            navArgument("section") { nullable = true },
        ),
    ) { backStackEntry ->
        val section = backStackEntry.arguments?.getString("section")
        var isCategoriesMenuOpen by remember { mutableStateOf(false) }
        var lastBackPressTime by remember { mutableStateOf(0L) }

        // Mirror the list screens: first system-back opens the categories drawer;
        // a second within 2s falls through to the platform exit behaviour. Without
        // this handler, tapping back straight from Mon Compte would just close the
        // app since Account is the root of its own navigation subtree.
        PlatformBackHandler {
            val currentTime = currentTimeMillis()
            if (currentTime - lastBackPressTime < 2000) {
                // Double back — exit
            } else {
                lastBackPressTime = currentTime
                isCategoriesMenuOpen = true
            }
        }

        Account(
            navController = navController,
            onClickCategory = onClickCategory,
            onClickBack = onClickBack,
            onShareContent = onShareContent,
            onExportDatabase = onExportDatabase,
            onSendDatabaseByEmail = onSendDatabaseByEmail,
            onRestoreDatabase = onRestoreDatabase,
            isCategoriesMenuOpen = isCategoriesMenuOpen,
            onCategoriesMenuOpenChange = { isCategoriesMenuOpen = it },
            expandSection = section,
            isDarkMode = isDarkMode,
            onSetDarkMode = onSetDarkMode,
        )
    }

    composable(route = Screen.AccountPremium.name) {
        AccountPremiumScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }
    composable(route = Screen.AccountPremiumBenefits.name) {
        AccountPremiumBenefitsScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }
    composable(route = Screen.AccountPremiumConnect.name) {
        AccountPremiumConnectScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }
    composable(route = Screen.AccountPremiumInfo.name) {
        AccountPremiumInfoScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }
    composable(route = Screen.AccountPremiumAdvanced.name) {
        AccountPremiumAdvancedScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }
    composable(route = Screen.AccountBackupPdf.name) {
        AccountBackupPdfScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }
    composable(route = Screen.AccountBackupData.name) {
        AccountBackupDataScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
            onRestoreDatabase = onRestoreDatabase,
            onExportDatabase = onExportDatabase,
            onExportedForEmail = onBackupExportedPromptEmail,
        )
    }
    composable(route = Screen.AccountCurrency.name) {
        AccountCurrencyScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }
    composable(route = Screen.AccountLanguage.name) {
        AccountLanguageScreen(
            navController = navController,
            onClickBack = { navController.navigateUp() },
        )
    }
}
