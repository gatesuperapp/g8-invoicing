package com.a4a.g8invoicing.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.a4a.g8invoicing.ui.states.ClientOrIssuerState
import com.a4a.g8invoicing.ui.theme.AppColors
import com.a4a.g8invoicing.ui.shared.ButtonAddOrChoose
import com.a4a.g8invoicing.ui.shared.CheckboxFace

@Composable
fun ClientOrIssuerListContent(
    clientsOrIssuers: List<ClientOrIssuerState>,
    // ids currently in the parent's selection list — single source of
    // truth so a row keeps its checkmark on scroll (see #55).
    selectedIds: Set<Int> = emptySet(),
    onItemClick: (ClientOrIssuerState) -> Unit = {},
    addToSelectedList: (ClientOrIssuerState) -> Unit = {},
    removeFromSelectedList: (ClientOrIssuerState) -> Unit = {},
    isCheckboxDisplayed: Boolean = true,
    currentClientOrIssuerId: Int? = null,
) {
    // Same visual pattern as DocumentListContent / ProductListContent:
    // screen-coloured container shows through a 1dp gap between rows
    // (via spacedBy) so items read as discrete cards rather than a
    // continuous slab with hard divider lines.
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.screen),
        verticalArrangement = Arrangement.spacedBy(1.dp),
        contentPadding = PaddingValues(bottom = 150.dp)
    ) {
        items(
            // Skip transient clients that haven't been persisted yet (id == null)
            // so the `key` lambda below never crashes on `!!`.
            items = clientsOrIssuers.filter { it.id != null },
            key = { client ->
                client.id!!
            }
        ) { client ->
            // TODO: Allow swipe only if no item selected?
            /* val dismissDirections = setOf(DismissDirection.EndToStart)

             val dismissState = rememberSwipeToDismissBoxState(
                 confirmValueChange = {
                     if (it == SwipeToDismissBoxValue.StartToEnd) {
                     }
                     true
                 }
             )

             // After swiping, restore item to original state (don't remove it as in a delete swipe)
             if (dismissState.dismissDirection(DismissDirection.EndToStart)) {
                 if (dismissState.currentValue != SwipeToDismissBoxValue.) {
                     ResetItem(dismissState)
                 }
             }*/

            // If a client has already been selected for a document, it must be highlighted in the list
            val highlightInList = client.id == currentClientOrIssuerId

            ClientOrIssuerListItem(
                clientOrIssuer = client,
                isSelected = client.id in selectedIds,
                onItemClick = {
                    onItemClick(client)
                },
                onItemCheckboxClick = { isChecked ->
                    if (isChecked) {
                        addToSelectedList(client)
                    } else {
                        removeFromSelectedList(client)
                    }
                },
                isCheckboxDisplayed = isCheckboxDisplayed,
            )
        }
    }
}
