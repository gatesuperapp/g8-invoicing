package com.a4a.g8invoicing.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.a4a.g8invoicing.data.auth.ActivatedModulesRepository
import com.a4a.g8invoicing.data.auth.SubscriptionRepository
import com.a4a.g8invoicing.data.models.TagUpdateOrCreationCase
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.gstore_sales_order_ex_premium_body
import com.a4a.g8invoicing.shared.resources.gstore_sales_order_ex_premium_cta
import com.a4a.g8invoicing.shared.resources.gstore_sales_order_ex_premium_title
import com.a4a.g8invoicing.ui.screens.SalesOrderList
import com.a4a.g8invoicing.ui.shared.PlatformBackHandler
import com.a4a.g8invoicing.ui.shared.currentTimeMillis
import com.a4a.g8invoicing.ui.states.SalesOrderState
import com.a4a.g8invoicing.ui.theme.AppColors
import com.a4a.g8invoicing.ui.theme.textBodyBold
import com.a4a.g8invoicing.ui.theme.textBodySmall
import com.a4a.g8invoicing.ui.viewmodels.SalesOrderListViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

fun NavGraphBuilder.salesOrderList(
    navController: NavController,
    onClickCategory: (Category) -> Unit,
    onClickListItem: (Int) -> Unit,
    onClickNew: () -> Unit,
    onClickBack: () -> Unit,
    onClickViewCreatedInvoice: (Long) -> Unit,
    onClickViewCreatedDeliveryNote: (Long) -> Unit,
    showCategoryButton: Boolean = true,
) {
    composable(route = Screen.SalesOrderList.name) {
        val viewModel: SalesOrderListViewModel = koinViewModel()
        val salesOrdersUiState by viewModel.salesOrdersUiState.collectAsState()
        val activatedModules = koinInject<ActivatedModulesRepository>()
        val subscriptionRepository = koinInject<SubscriptionRepository>()
        val activatedState by activatedModules.state.collectAsState()
        // Reuse the delivery-note tagging module — both doc types share the
        // same BL/Devis masculine tag palette.
        val isTagPickerEnabled =
            ActivatedModulesRepository.MODULE_DELIVERY_NOTE_TAGGING in activatedState

        // #46 — ex-premium (was premium, had MODULE_SALES_ORDER activated,
        // no longer premium). Keeps the category visible on the menu via
        // everActivated; create / duplicate get blocked here with a dialog.
        // Edit + delete still land on the AddEdit screen and the list's
        // own delete action respectively (both fine).
        var showExPremium by remember { mutableStateOf(false) }

        var isCategoriesMenuOpen by remember { mutableStateOf(false) }
        var lastBackPressTime by remember { mutableStateOf(0L) }

        PlatformBackHandler {
            val currentTime = currentTimeMillis()
            if (currentTime - lastBackPressTime < 2000) {
                // Double back - exit (handled by platform)
            } else {
                lastBackPressTime = currentTime
                isCategoriesMenuOpen = true
            }
        }

        SalesOrderList(
            navController = navController,
            documentsUiState = salesOrdersUiState,
            onClickDelete = viewModel::deleteSalesOrders,
            onClickDuplicate = { selected: List<SalesOrderState> ->
                if (subscriptionRepository.isPremium()) {
                    viewModel.duplicateSalesOrders(selected)
                } else {
                    showExPremium = true
                }
            },
            onClickConvertToInvoice = viewModel::convertSalesOrdersToInvoice,
            onClickConvertToDeliveryNote = viewModel::convertSalesOrdersToDeliveryNote,
            onClickNew = {
                if (subscriptionRepository.isPremium()) {
                    onClickNew()
                } else {
                    showExPremium = true
                }
            },
            onClickCategory = onClickCategory,
            onClickListItem = onClickListItem,
            onClickBack = { onClickBack() },
            onClickViewCreatedInvoice = { invoiceId ->
                viewModel.clearCreatedInvoiceId()
                onClickViewCreatedInvoice(invoiceId)
            },
            onDismissInvoiceCreatedDialog = viewModel::clearCreatedInvoiceId,
            onClickViewCreatedDeliveryNote = { deliveryNoteId ->
                viewModel.clearCreatedDeliveryNoteId()
                onClickViewCreatedDeliveryNote(deliveryNoteId)
            },
            onDismissDeliveryNoteCreatedDialog = viewModel::clearCreatedDeliveryNoteId,
            onClickTag = { selected, tag ->
                viewModel.setTag(selected, tag, TagUpdateOrCreationCase.UPDATED_BY_USER)
            },
            isTagPickerEnabled = isTagPickerEnabled,
            isCategoriesMenuOpen = isCategoriesMenuOpen,
            onCategoriesMenuOpenChange = { isCategoriesMenuOpen = it },
            showCategoryButton = showCategoryButton,
        )

        if (showExPremium) {
            SalesOrderExPremiumDialog(onDismiss = { showExPremium = false })
        }
    }
}

// Same shape as QuoteExPremiumDialog — surfaces the info copy to an ex-
// premium user who taps "+ new" or "duplicate" from the list. Edit path
// lands on NavGraphSalesOrderAddEdit which does its own read-only prompt.
@Composable
private fun SalesOrderExPremiumDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .background(AppColors.surface, shape = RoundedCornerShape(14.dp))
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.gstore_sales_order_ex_premium_title),
                style = MaterialTheme.typography.textBodyBold.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.gstore_sales_order_ex_premium_body),
                style = MaterialTheme.typography.textBodySmall.copy(color = AppColors.textSecondary),
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDismiss),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.accent,
                    contentColor = Color.White,
                ),
            ) { Text(stringResource(Res.string.gstore_sales_order_ex_premium_cta)) }
        }
    }
}
