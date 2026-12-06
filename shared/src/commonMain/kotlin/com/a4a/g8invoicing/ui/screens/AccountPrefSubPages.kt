package com.a4a.g8invoicing.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.a4a.g8invoicing.data.AppLanguage
import com.a4a.g8invoicing.data.CurrencyManager
import com.a4a.g8invoicing.data.LocaleManager
import com.a4a.g8invoicing.data.availableCurrencyCodes
import com.a4a.g8invoicing.data.currencyDisplayName
import com.a4a.g8invoicing.data.currencySymbol
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.about_language_english
import com.a4a.g8invoicing.shared.resources.about_language_french
import com.a4a.g8invoicing.shared.resources.about_language_german
import com.a4a.g8invoicing.shared.resources.about_language_spanish
import com.a4a.g8invoicing.shared.resources.about_language_system
import com.a4a.g8invoicing.shared.resources.account_row_currency
import com.a4a.g8invoicing.shared.resources.account_row_language
import com.a4a.g8invoicing.shared.resources.currency_picker_all
import com.a4a.g8invoicing.shared.resources.currency_picker_empty
import com.a4a.g8invoicing.shared.resources.currency_picker_recent
import com.a4a.g8invoicing.shared.resources.currency_picker_search
import com.a4a.g8invoicing.ui.shared.SettingsGroup
import com.a4a.g8invoicing.ui.shared.SettingsGroupLabel
import com.a4a.g8invoicing.ui.shared.SettingsRow
import com.a4a.g8invoicing.ui.shared.SettingsScaffold
import com.a4a.g8invoicing.ui.theme.AppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun AccountCurrencyScreen(
    navController: NavController,
    onClickBack: () -> Unit,
    currencyManager: CurrencyManager = koinInject(),
    localeManager: LocaleManager = koinInject(),
) {
    val currentCode = currencyManager.currentCurrency
    val recent = currencyManager.recentCurrencies
    val uiLanguageCode = when (localeManager.currentLanguage) {
        AppLanguage.SYSTEM -> null
        else -> localeManager.currentLanguage.code
    }

    var entries by remember { mutableStateOf<List<CurrencyRow>>(emptyList()) }
    LaunchedEffect(uiLanguageCode) {
        val built = withContext(Dispatchers.Default) {
            availableCurrencyCodes().map { code ->
                CurrencyRow(
                    code = code,
                    name = currencyDisplayName(code, uiLanguageCode),
                    symbol = currencySymbol(code),
                )
            }.sortedBy { it.code }
        }
        entries = built
    }
    var query by remember { mutableStateOf(TextFieldValue("")) }
    val filtered = remember(query.text, entries) {
        val q = query.text.trim()
        if (q.isEmpty()) entries
        else entries.filter {
            it.code.contains(q, ignoreCase = true) ||
                it.name.contains(q, ignoreCase = true) ||
                it.symbol.contains(q, ignoreCase = true)
        }
    }
    val recentEntries = remember(recent, entries) {
        recent.mapNotNull { code -> entries.firstOrNull { it.code == code } }
    }

    SettingsScaffold(
        title = stringResource(Res.string.account_row_currency),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        androidx.compose.material3.TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                // Pull the bar up 10dp without touching SettingsScaffold's
                // shared top padding — offset shifts the draw position without
                // affecting the layout slot, so rows below stay anchored.
                .offset(y = (-10).dp)
                .padding(bottom = 12.dp),
            placeholder = { Text(stringResource(Res.string.currency_picker_search)) },
            singleLine = true,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            leadingIcon = {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = AppColors.iconSecondary,
                    modifier = Modifier.padding(start = 4.dp),
                )
            },
            colors = androidx.compose.material3.TextFieldDefaults.colors(
                focusedContainerColor = AppColors.inputSurface,
                unfocusedContainerColor = AppColors.inputSurface,
                focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                disabledIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                cursorColor = AppColors.accent,
            ),
        )
        // Only surface the empty-state label when the user has actively
        // filtered down to nothing — showing it while `entries` is still
        // warming up looks like a broken page.
        if (filtered.isEmpty() && entries.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.currency_picker_empty),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        } else if (filtered.isNotEmpty()) {
            val showRecent = query.text.isBlank() && recentEntries.isNotEmpty()
            if (showRecent) {
                SettingsGroupLabel(stringResource(Res.string.currency_picker_recent))
                SettingsGroup {
                    val lastIdx = recentEntries.lastIndex
                    recentEntries.forEachIndexed { index, entry ->
                        SettingsRow(
                            label = "${entry.code} — ${entry.name}",
                            value = if (entry.code == currentCode) "✓" else null,
                            showChevron = false,
                            showDivider = index != lastIdx,
                            onClick = {
                                currencyManager.setCurrency(entry.code)
                                navController.navigateUp()
                            },
                        )
                    }
                }
                SettingsGroupLabel(stringResource(Res.string.currency_picker_all))
            }
            SettingsGroup {
                val lastIdx = filtered.lastIndex
                filtered.forEachIndexed { index, entry ->
                    SettingsRow(
                        label = "${entry.code} — ${entry.name}",
                        value = if (entry.code == currentCode) "✓" else null,
                        showChevron = false,
                        showDivider = index != lastIdx,
                        onClick = {
                            currencyManager.setCurrency(entry.code)
                            navController.navigateUp()
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun AccountLanguageScreen(
    navController: NavController,
    onClickBack: () -> Unit,
    localeManager: LocaleManager = koinInject(),
) {
    val currentLanguage = localeManager.currentLanguage
    val labels = mapOf(
        AppLanguage.SYSTEM to stringResource(Res.string.about_language_system),
        AppLanguage.FRENCH to stringResource(Res.string.about_language_french),
        AppLanguage.ENGLISH to stringResource(Res.string.about_language_english),
        AppLanguage.GERMAN to stringResource(Res.string.about_language_german),
        AppLanguage.SPANISH to stringResource(Res.string.about_language_spanish),
    )
    SettingsScaffold(
        title = stringResource(Res.string.account_row_language),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        SettingsGroup {
            val list = AppLanguage.values().toList()
            val lastIndex = list.lastIndex
            list.forEachIndexed { index, language ->
                SettingsRow(
                    label = labels[language].orEmpty(),
                    value = if (language == currentLanguage) "✓" else null,
                    showChevron = false,
                    showDivider = index != lastIndex,
                    onClick = {
                        localeManager.setLanguage(language)
                        navController.navigateUp()
                    },
                )
            }
        }
    }
}

private data class CurrencyRow(
    val code: String,
    val name: String,
    val symbol: String,
)

@Composable
private fun PickerSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(color = AppColors.textSecondary),
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 4.dp),
    )
}

@Composable
private fun CurrencyLine(
    entry: CurrencyRow,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.padding(end = 8.dp)) {
            Text(
                text = "${entry.code} — ${entry.name}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = AppColors.textPrimary,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                ),
            )
            if (entry.symbol.isNotEmpty() && entry.symbol != entry.code) {
                Text(
                    text = entry.symbol,
                    style = MaterialTheme.typography.bodySmall.copy(color = AppColors.textSecondary),
                )
            }
        }
        if (isCurrent) {
            Text(
                text = "✓",
                color = AppColors.accent,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}
