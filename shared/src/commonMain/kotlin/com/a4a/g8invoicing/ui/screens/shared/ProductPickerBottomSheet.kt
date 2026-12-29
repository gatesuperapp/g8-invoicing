package com.a4a.g8invoicing.ui.screens.shared

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.a4a.g8invoicing.data.CurrencyManager
import com.a4a.g8invoicing.data.ProductLocalDataSourceInterface
import com.a4a.g8invoicing.data.auth.ActivatedModulesRepository
import com.a4a.g8invoicing.data.auth.SubscriptionRepository
import com.a4a.g8invoicing.shared.resources.product_categories_none
import com.a4a.g8invoicing.ui.states.ProductCategoryState
import androidx.compose.runtime.collectAsState
import com.a4a.g8invoicing.data.formatAmount
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.currency_picker_search
import com.a4a.g8invoicing.shared.resources.document_bottom_sheet_picker_empty_product
import com.a4a.g8invoicing.shared.resources.document_bottom_sheet_picker_recent
import com.a4a.g8invoicing.shared.resources.document_bottom_sheet_picker_title_free_text
import com.a4a.g8invoicing.shared.resources.document_bottom_sheet_picker_title_product
import com.a4a.g8invoicing.ui.states.ProductState
import com.a4a.g8invoicing.ui.shared.PlatformBackHandler
import com.a4a.g8invoicing.ui.shared.drawScrollThumb
import com.a4a.g8invoicing.ui.theme.AppColors
import com.a4a.g8invoicing.ui.theme.textBody
import com.a4a.g8invoicing.ui.theme.textBodySmall
import com.a4a.g8invoicing.ui.theme.textCaption
import com.a4a.g8invoicing.ui.theme.textScreenTitle
import com.a4a.g8invoicing.ui.theme.textSecondary
import com.a4a.g8invoicing.ui.theme.textSection
import com.a4a.g8invoicing.util.normalizeForSearch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private val RowGrey = Color(0xFFF0F0F0)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ProductPickerBottomSheet(
    products: List<ProductState>,
    clientId: Int?,
    onSelect: (ProductState) -> Unit,
    onClickNew: () -> Unit,
    onDismiss: () -> Unit,
    // Hoisted filter state — callers can preserve the user's pick across
    // picker open / close cycles by holding onto these at a higher scope
    // (e.g. the DocumentBottomSheetProducts composable, which outlives the
    // picker). Default = internal rememberSaveable so standalone call sites
    // still work without extra wiring.
    filterCategoryId: Int? = null,
    onFilterCategoryIdChange: ((Int?) -> Unit)? = null,
    // #45 (2.7) — free-text block entry point. Non-null → a "Texte" row is
    // rendered above the "Produits" header with its own "+" affordance. Null
    // (= module off / unsupported doc type) hides the row entirely.
    onClickAddFreeText: (() -> Unit)? = null,
) {
    val currencyManager: CurrencyManager = koinInject()
    val currencyCode = currencyManager.currentCurrency

    var query by remember { mutableStateOf(TextFieldValue("")) }
    var searchExpanded by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    // Full-expand the sheet on search open, then request focus. Simpler and
    // more predictable than trying to keep the sheet at its partial state:
    // when the user opens the search they want maximum viewport for results.
    // Safe with Material3 ≥ 1.5.0-alpha19 — the fixed sheet no longer races
    // its internal imePadding against the IME animation, so no wobble.
    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            sheetState.expand()
            focusRequester.requestFocus()
        }
    }

    val nonNullProducts = remember(products) { products.filter { it.id != null } }

    // Category filter — hidden entirely when the 2.1 module is off. Pulls
    // the available categories from the product list itself (distinct
    // referenced categories) so we don't need a second Koin injection for
    // what is just a derived view.
    val modulesRepo: ActivatedModulesRepository = koinInject()
    val activatedModules by modulesRepo.state.collectAsState()
    // #46 (2.7): hide the category filter entirely for ex-premium (option B).
    val subscriptionRepository: SubscriptionRepository = koinInject()
    val categoriesModuleOn =
        ActivatedModulesRepository.MODULE_PRODUCT_CATEGORIES in activatedModules &&
            subscriptionRepository.isPremium()
    val availableCategories = remember(nonNullProducts) {
        nonNullProducts.mapNotNull { it.category }.distinctBy { it.id }
    }
    // When the caller doesn't hoist the filter, we fall back to internal
    // saveable state so the picker still remembers across dismiss / reopen.
    var internalFilterId by rememberSaveable { mutableStateOf<Int?>(null) }
    val selectedCategoryFilterId: Int? = if (onFilterCategoryIdChange != null) {
        filterCategoryId
    } else {
        internalFilterId
    }
    val setFilterId: (Int?) -> Unit = { newId ->
        if (onFilterCategoryIdChange != null) onFilterCategoryIdChange(newId)
        else internalFilterId = newId
    }
    val selectedCategoryFilter: ProductCategoryState? = remember(
        selectedCategoryFilterId, availableCategories,
    ) {
        selectedCategoryFilterId?.let { id -> availableCategories.firstOrNull { it.id == id } }
    }

    // Aligned with the alphabet-header threshold below (>= 10). Under that
    // count the whole list fits on screen — a "Récents" shortcut on top of
    // it saves no scrolling, just adds noise.
    val showRecentsSection = nonNullProducts.size >= 10

    val productDataSource: ProductLocalDataSourceInterface = koinInject()
    var recentIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    LaunchedEffect(showRecentsSection) {
        recentIds = if (showRecentsSection) productDataSource.fetchLast3RecentProductIds()
        else emptyList()
    }

    val recentEntries = remember(recentIds, nonNullProducts) {
        recentIds.mapNotNull { rid -> nonNullProducts.firstOrNull { it.id?.toLong() == rid } }
    }

    val filteredAlphaSorted = remember(query.text, nonNullProducts, selectedCategoryFilter) {
        val q = query.text.trim()
        val textFiltered = if (q.isEmpty()) nonNullProducts
        else {
            val nq = q.normalizeForSearch()
            nonNullProducts.filter {
                it.name.text.normalizeForSearch().contains(nq) ||
                    (it.description?.text?.normalizeForSearch()?.contains(nq) == true)
            }
        }
        val filterId = selectedCategoryFilter?.id
        val categoryFiltered = if (filterId == null) textFiltered
        else textFiltered.filter { it.category?.id == filterId }
        categoryFiltered.sortedBy { it.name.text.trim().lowercase() }
    }

    val grouped = remember(filteredAlphaSorted) {
        filteredAlphaSorted.groupBy { it.name.text.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "#" }
    }

    // Zero out contentWindowInsets on the sheet + apply .imePadding() on the
    // inner Column. With Material3 ≥ 1.5.0-alpha19 this combo drives the IME
    // handling cleanly: the sheet is fully expanded (see LaunchedEffect above),
    // and the .imePadding() below pushes the TextField above the keyboard
    // without any anchor animation race.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
        // Grey pill handle, matches the outer BottomSheetScaffold (SheetDragHandle).
        dragHandle = {
            androidx.compose.material3.BottomSheetDefaults.DragHandle(
                color = androidx.compose.ui.graphics.Color(0xFFE0E0E0),
            )
        },
    ) {
        // System back collapses the search bar first (clearing the query) before
        // dismissing the whole picker — same pattern as the product list TopBar.
        PlatformBackHandler(enabled = searchExpanded) {
            query = TextFieldValue("")
            searchExpanded = false
        }
        Column(
            modifier = Modifier
                .fillMaxHeight(0.85f)
                .imePadding()
                .navigationBarsPadding()
        ) {
            // #45 — "Texte" row sits above the "Produits" header with the
            // same bold title + "+" affordance. Hidden entirely when the
            // module is off (onClickAddFreeText is null). No divider — the
            // two labels read as a tight stack. The whole row is tappable,
            // not just the icon.
            if (onClickAddFreeText != null && !searchExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClickAddFreeText() }
                        .padding(start = 24.dp, end = 24.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.document_bottom_sheet_picker_title_free_text),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .weight(1f)
                            // 12.dp matches the Produits header's inner label
                            // padding so the two titles share the same x.
                            .padding(start = 12.dp),
                    )
                    // 36.dp box matches the "+" slot in the Produits header
                    // so the two "+" icons line up on the right. No inner
                    // clickable — the row handles the tap.
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = AppColors.iconPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            // Produits header row — shortened by 10.dp so it sits tight
            // against the "Texte libre" row above. The inner height stays
            // 54.dp so the expanded search TextField (52.dp) still fits with
            // 1.dp top/bottom breathing room.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 24.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = searchExpanded,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        if (targetState) {
                            (expandHorizontally(tween(180)) + fadeIn(tween(180))) togetherWith
                                (shrinkHorizontally(tween(180)) + fadeOut(tween(120)))
                        } else {
                            (fadeIn(tween(180))) togetherWith
                                (shrinkHorizontally(tween(180)) + fadeOut(tween(120)))
                        }
                    },
                    label = "search-header",
                ) { expanded ->
                    if (expanded) {
                        TextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .focusRequester(focusRequester),
                            // Same theme-aware recipe as the TopBar search:
                            // typed text + placeholder + cursor all track the
                            // theme, and the filled container reads through
                            // `AppColors.inputSurface` so the field never
                            // renders white-on-white in dark mode.
                            textStyle = MaterialTheme.typography.textBodySmall.copy(
                                color = AppColors.textPrimary,
                            ),
                            placeholder = {
                                Text(
                                    text = stringResource(Res.string.currency_picker_search),
                                    style = MaterialTheme.typography.textBodySmall.copy(color = AppColors.textMuted),
                                )
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable {
                                            searchExpanded = false
                                            query = TextFieldValue("")
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = AppColors.iconSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = AppColors.inputSurface,
                                unfocusedContainerColor = AppColors.inputSurface,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                                cursorColor = AppColors.accent,
                                focusedTextColor = AppColors.textPrimary,
                                unfocusedTextColor = AppColors.textPrimary,
                            ),
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.document_bottom_sheet_picker_title_product),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                            Spacer(Modifier.weight(1f))
                            // Category filter — left of the search glyph when
                            // the 2.1 module is on + at least one product
                            // carries a category.
                            if (categoriesModuleOn && availableCategories.isNotEmpty()) {
                                var menuOpen by remember { mutableStateOf(false) }
                                Box {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clickable { menuOpen = true },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.FilterList,
                                            contentDescription = null,
                                            tint = if (selectedCategoryFilter != null)
                                                AppColors.accent else AppColors.iconPrimary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    // Lifted surface + selected-row wash — same recipe as the
                                    // TopBar filter dropdown so the two filters look identical.
                                    val selectedRowBg = AppColors.accent.copy(alpha = 0.15f)
                                    val filterScrollState = rememberScrollState()
                                    DropdownMenu(
                                        expanded = menuOpen,
                                        onDismissRequest = { menuOpen = false },
                                        modifier = Modifier
                                            .widthIn(min = 200.dp, max = 280.dp)
                                            .heightIn(max = 320.dp)
                                            .drawScrollThumb(filterScrollState),
                                        containerColor = AppColors.surface,
                                        shadowElevation = 8.dp,
                                        scrollState = filterScrollState,
                                    ) {
                                        DropdownMenuItem(
                                            modifier = Modifier.background(
                                                if (selectedCategoryFilter == null) selectedRowBg else Color.Transparent,
                                            ),
                                            text = {
                                                Text(
                                                    text = stringResource(Res.string.product_categories_none),
                                                    color = AppColors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            onClick = {
                                                setFilterId(null)
                                                menuOpen = false
                                            },
                                        )
                                        availableCategories.forEach { category ->
                                            val isSelected = selectedCategoryFilter?.id == category.id
                                            DropdownMenuItem(
                                                modifier = Modifier.background(
                                                    if (isSelected) selectedRowBg else Color.Transparent,
                                                ),
                                                text = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(10.dp)
                                                                .clip(CircleShape)
                                                                .background(resolveCategoryColor(category.color)),
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            text = category.name,
                                                            color = AppColors.textPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    setFilterId(category.id)
                                                    menuOpen = false
                                                },
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(4.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable { searchExpanded = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = AppColors.iconPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clickable {
                            // Collapse the picker back to its partial state so the
                            // new-product form doesn't stack on top of a fully
                            // expanded picker (search-mode leaves it at Expanded).
                            // Fire in parallel with onClickNew so the form opens
                            // immediately and the picker animates down behind it.
                            scope.launch { sheetState.partialExpand() }
                            onClickNew()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = AppColors.iconPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            val showEmpty = filteredAlphaSorted.isEmpty() && recentEntries.isEmpty()
            if (showEmpty) {
                var emptyHelpVisible by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "( ´ཀ` )",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Gray,
                        modifier = Modifier.clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                        ) { emptyHelpVisible = !emptyHelpVisible },
                    )
                    AnimatedVisibility(
                        visible = emptyHelpVisible,
                        enter = fadeIn(tween(500)),
                        exit = fadeOut(tween(100)),
                    ) {
                        Text(
                            text = stringResource(Res.string.document_bottom_sheet_picker_empty_product),
                            style = MaterialTheme.typography.textBodySmall.copy(color = Color.Gray),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                val listState = rememberLazyListState()
                // Recents load asynchronously (see LaunchedEffect above that
                // fills recentIds). If we scrolled at first composition,
                // recents would slot in on top afterwards and push the view
                // down. Trigger on their arrival instead so the header lands
                // at the very top of the viewport.
                LaunchedEffect(recentEntries.size) { listState.scrollToItem(0) }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp),
                    contentPadding = PaddingValues(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val showRecent = query.text.isBlank() &&
                        selectedCategoryFilter == null &&
                        recentEntries.isNotEmpty()
                    if (showRecent) {
                        stickyHeader(key = "header-recent") {
                            RecentProductsHeader(stringResource(Res.string.document_bottom_sheet_picker_recent))
                        }
                        items(recentEntries, key = { "recent-${it.id}" }) { product ->
                            ProductPickerRow(
                                product = product,
                                clientId = clientId,
                                currencyCode = currencyCode,
                                onClick = { onSelect(product) },
                            )
                        }
                        item(key = "recent-divider") {
                            HorizontalDivider(
                                modifier = Modifier.padding(top = 5.dp, bottom = 10.dp),
                                thickness = 0.5.dp,
                                color = AppColors.divider,
                            )
                        }
                    }
                    val showAlphabetHeaders = nonNullProducts.size >= 20
                    grouped.forEach { (letter, entries) ->
                        if (showAlphabetHeaders) {
                            stickyHeader(key = "header-$letter") {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.textCaption.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AppColors.surface)
                                        .padding(top = 4.dp, bottom = 4.dp, start = 12.dp),
                                )
                            }
                        }
                        items(entries, key = { "alpha-${it.id}" }) { product ->
                            ProductPickerRow(
                                product = product,
                                clientId = clientId,
                                currencyCode = currencyCode,
                                onClick = { onSelect(product) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentProductsHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.textSection,
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.surface)
            .padding(top = 12.dp, bottom = 4.dp, start = 12.dp),
    )
}

@Composable
private fun ProductPickerRow(
    product: ProductState,
    clientId: Int?,
    currencyCode: String,
    onClick: () -> Unit,
) {
    val price = if (clientId != null) {
        product.additionalPrices?.firstOrNull { it.clients.any { c -> c.id == clientId } }
            ?.priceWithTax
            ?: product.defaultPriceWithTax
    } else {
        product.defaultPriceWithTax
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = product.name.text,
                style = MaterialTheme.typography.textBody,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            product.description?.text?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    style = MaterialTheme.typography.textCaption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Category chip — same style as ProductListItem so the picker reads
            // like a condensed version of the full list. Shown only when the
            // product has an assigned category.
            product.category?.let { category ->
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(resolveCategoryColor(category.color))
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.textSecondary.copy(
                            color = Color(0xFF1A1A1A),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Text(
            text = price?.let { formatAmount(it, currencyCode) }.orEmpty(),
            style = MaterialTheme.typography.textBody,
        )
    }
}
