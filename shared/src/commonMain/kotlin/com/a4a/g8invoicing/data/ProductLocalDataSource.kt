package com.a4a.g8invoicing.data

import androidx.compose.ui.text.input.TextFieldValue
import app.cash.sqldelight.coroutines.asFlow
import com.a4a.g8invoicing.Database
import com.a4a.g8invoicing.data.models.ProductNature
import com.a4a.g8invoicing.data.util.DispatcherProvider
import com.a4a.g8invoicing.data.util.calculatePriceWithTax
import com.a4a.g8invoicing.ui.states.ClientRef
import com.a4a.g8invoicing.ui.states.DocumentProductState
import com.a4a.g8invoicing.ui.states.LinkedDocType
import com.a4a.g8invoicing.ui.states.ProductPrice
import com.a4a.g8invoicing.ui.states.ProductState
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import g8invoicing.DocumentProduct
import g8invoicing.Product
import g8invoicing.ProductCategoryQueries
import g8invoicing.ProductPriceQueries
import g8invoicing.TaxRateQueries
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ProductLocalDataSource(
    db: Database,
    private val currentCompanyRepository: CurrentCompanyRepository,
) : ProductLocalDataSourceInterface {
    private val productQueries = db.productQueries
    private val taxQueries = db.taxRateQueries
    private val categoryQueries = db.productCategoryQueries
    private val documentProductQueries = db.documentProductQueries
    private val productPriceQueries = db.productPriceQueries

    override suspend fun fetchProduct(id: Long): ProductState? {
        return withContext(DispatcherProvider.IO) {
            productQueries.getProduct(id).executeAsOneOrNull()
                ?.transformIntoEditableProduct(taxQueries, productPriceQueries, categoryQueries)
        }
    }

    override suspend fun fetchAllProductsUnscoped(): List<ProductState> {
        return withContext(DispatcherProvider.IO) {
            productQueries.getAllProducts()
                .executeAsList()
                .map { it.transformIntoEditableProduct(taxQueries, productPriceQueries, categoryQueries) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun fetchAllProducts(): Flow<List<ProductState>> {
        // Scoped to the entreprise courante — re-emits when the user switches
        // company. Falls back to the global list when the repository has no
        // hydrated value (pre-migration safety). Combined with the categories
        // Flow so renaming a category (which only updates ProductCategory
        // rows, not Product rows) still refreshes the chips in the list.
        return currentCompanyRepository.state.flatMapLatest { companyId ->
            val productFlow = if (companyId != null) {
                productQueries.getAllProductsForCompany(companyId).asFlow()
            } else {
                productQueries.getAllProducts().asFlow()
            }
            val categoryFlow = categoryQueries.getAllCategories().asFlow()
            combine(productFlow, categoryFlow) { productsQuery, _ ->
                productsQuery.executeAsList()
                    .map { it.transformIntoEditableProduct(taxQueries, productPriceQueries, categoryQueries) }
            }
        }
    }

    override suspend fun saveProduct(product: ProductState): Long? {
        return withContext(DispatcherProvider.IO) {
            try {
                var insertedId: Long? = null
                productQueries.transaction {
                    productQueries.saveProduct(
                        id = null,
                        name = product.name.text,
                        description = product.description?.text,
                        product_tax_id = product.taxRate?.let {
                            taxQueries.getTaxRateId(it.doubleValue(false)).executeAsOneOrNull()
                        },
                        unit = product.unit?.text,
                        unit_code = product.unitCode,
                        type = product.type?.name,
                        company_id = currentCompanyRepository.current,
                        product_category_id = product.category?.id?.toLong(),
                    )

                    val lastInsertedProductId = productQueries.lastInsertRowId().executeAsOne()
                    insertedId = lastInsertedProductId

                    product.defaultPriceWithoutTax?.let { price ->
                        productPriceQueries.saveProductPrice(
                            id = null,
                            product_id = lastInsertedProductId,
                            client_id = null,
                            price_without_tax = price.doubleValue(false)
                        )
                    }

                    product.additionalPrices?.forEach { price ->
                        price.clients.forEach { client ->
                            productPriceQueries.saveProductPrice(
                                id = null,
                                product_id = lastInsertedProductId,
                                client_id = client.id.toLong(),
                                price_without_tax = price.priceWithoutTax?.doubleValue(false)
                            )
                        }
                    }
                }
                insertedId
            } catch (cause: Throwable) {
                println("Error saving product: ${cause.message}")
                null
            }
        }
    }

    override suspend fun duplicateProducts(
        products: List<ProductState>,
        duplicateNameSuffix: String,
    ) {
        return withContext(DispatcherProvider.IO) {
            try {
                products.forEach { productToDuplicate ->
                    val originalProduct =
                        productToDuplicate.id?.let { fetchProduct(it.toLong()) }

                    originalProduct?.let { product ->
                        productQueries.transaction {
                            productQueries.saveProduct(
                                id = null,
                                name = "${product.name.text}$duplicateNameSuffix",
                                description = product.description?.text,
                                product_tax_id = product.taxRate?.let {
                                    taxQueries.getTaxRateId(it.doubleValue(false)).executeAsOneOrNull()
                                },
                                unit = product.unit?.text,
                                unit_code = product.unitCode,
                                type = product.type?.name,
                                company_id = currentCompanyRepository.current,
                                product_category_id = product.category?.id?.toLong(),
                            )

                            val newProductId = productQueries.lastInsertRowId().executeAsOne()

                            product.defaultPriceWithoutTax?.let { price ->
                                productPriceQueries.saveProductPrice(
                                    id = null,
                                    product_id = newProductId,
                                    client_id = null,
                                    price_without_tax = price.doubleValue(false)
                                )
                            }

                            product.additionalPrices?.forEach { price ->
                                price.clients.forEach { client ->
                                    productPriceQueries.saveProductPrice(
                                        id = null,
                                        product_id = newProductId,
                                        client_id = client.id.toLong(),
                                        price_without_tax = price.priceWithoutTax?.doubleValue(false)
                                    )
                                }
                            }
                        }
                    } ?: run {
                        println("Warning: Product with id ${productToDuplicate.id} not found for duplication.")
                    }
                }
            } catch (cause: Throwable) {
                println("Error duplicating products: ${cause.message}")
            }
        }
    }

    override suspend fun updateProduct(product: ProductState) {
        return withContext(DispatcherProvider.IO) {
            val productId = product.id?.toLong() ?: run {
                println("Error: Product ID is null, cannot update.")
                return@withContext
            }

            try {
                productQueries.transaction {
                    productQueries.updateProduct(
                        id = productId,
                        name = product.name.text,
                        description = product.description?.text,
                        product_tax_id = product.taxRate?.let {
                            taxQueries.getTaxRateId(it.doubleValue(false)).executeAsOneOrNull()
                        },
                        unit = product.unit?.text,
                        unit_code = product.unitCode,
                        type = product.type?.name,
                        product_category_id = product.category?.id?.toLong(),
                    )

                    productPriceQueries.deleteAllPricesForProduct(productId)

                    product.defaultPriceWithoutTax?.let { price ->
                        productPriceQueries.saveProductPrice(
                            id = null,
                            product_id = productId,
                            client_id = null,
                            price_without_tax = price.doubleValue(false)
                        )
                    }

                    product.additionalPrices?.forEach { price ->
                        price.clients.forEach { client ->
                            productPriceQueries.saveProductPrice(
                                id = null,
                                product_id = productId,
                                client_id = client.id.toLong(),
                                price_without_tax = price.priceWithoutTax?.doubleValue(false)
                            )
                        }
                    }
                }
            } catch (cause: Throwable) {
                println("Error updating product with id $productId: ${cause.message}")
            }
        }
    }


    override suspend fun updateDocumentProduct(documentProduct: DocumentProductState) {
        return withContext(DispatcherProvider.IO) {
            try {
                documentProduct.id?.toLong()?.let {
                    documentProductQueries.updateDocumentProduct(
                        document_product_id = it,
                        name = documentProduct.name.text,
                        quantity = documentProduct.quantity.doubleValue(false),
                        description = documentProduct.description?.text,
                        unit = documentProduct.unit?.text,
                        unit_code = documentProduct.unitCode,
                        type = documentProduct.type?.name,
                        tax_rate = documentProduct.taxRate?.doubleValue(false),
                        price_without_tax = documentProduct.priceWithoutTax?.doubleValue(false),
                        free_text = documentProduct.freeText?.text,
                        preserve_on_next = if (documentProduct.preserveOnNext) 1L else 0L,
                    )
                }
            } catch (cause: Throwable) {
                println("Error updating documentProduct $documentProduct: ${cause.message}")
            }
        }
    }

    override suspend fun deleteProduct(id: Long) {
        return withContext(DispatcherProvider.IO) {
            try {
                productQueries.transaction {
                    productPriceQueries.deleteAllPricesForProduct(id)
                    productQueries.deleteProduct(id)
                }
            } catch (cause: Throwable) {
                println("Error deleting product with id $id: ${cause.message}")
            }
        }
    }

    override suspend fun deleteAdditionalPrice(productId: Long, priceWithoutTax: BigDecimal) {
        return withContext(DispatcherProvider.IO) {
            try {
                productQueries.transaction {
                    productPriceQueries.deletePriceForClients(productId, priceWithoutTax.doubleValue(false))
                }
            } catch (cause: Throwable) {
                println("Error deleting price with value $priceWithoutTax : ${cause.message}")
            }
        }
    }

    override suspend fun removeClientFromAdditionalPrice(productId: Long, clientId: Long) {
        return withContext(DispatcherProvider.IO) {
            try {
                productQueries.transaction {
                    productPriceQueries.deletePriceForClient(productId, clientId)
                }
            } catch (cause: Throwable) {
                println("Error deleting price for client $clientId : ${cause.message}")
            }
        }
    }


    override suspend fun deleteDocumentProducts(ids: List<Long>) {
        return withContext(DispatcherProvider.IO) {
            ids.forEach {
                documentProductQueries.deleteDocumentProduct(it)
            }
        }
    }

    override suspend fun clearTaxRateFromProducts(taxId: Long) {
        return withContext(DispatcherProvider.IO) {
            try {
                productQueries.clearTaxRateFromProducts(taxId)
            } catch (cause: Throwable) {
                println("Error clearing tax rate $taxId from products: ${cause.message}")
            }
        }
    }

    override suspend fun fetchLast5UnitCodes(): List<String> =
        withContext(DispatcherProvider.IO) {
            productQueries.getLast5DistinctUnitCodes()
                .executeAsList()
                .mapNotNull { it }
        }

    override suspend fun fetchLast3RecentProductIds(): List<Long> =
        withContext(DispatcherProvider.IO) {
            documentProductQueries.getLast3RecentProductIds()
                .executeAsList()
                .mapNotNull { it }
        }

    override suspend fun syncMasterFromDocumentProduct(documentProduct: DocumentProductState) {
        withContext(DispatcherProvider.IO) {
            val masterId = documentProduct.productId?.toLong() ?: return@withContext
            try {
                productQueries.transaction {
                    // Preserve the master's current category — DocumentProductState
                    // doesn't carry the category concept, so we read it back from
                    // the row we're about to update.
                    val existingCategoryId = productQueries.getProduct(masterId)
                        .executeAsOneOrNull()
                        ?.product_category_id
                    productQueries.updateProduct(
                        id = masterId,
                        name = documentProduct.name.text,
                        description = documentProduct.description?.text,
                        product_tax_id = documentProduct.taxRate?.let {
                            taxQueries.getTaxRateId(it.doubleValue(false)).executeAsOneOrNull()
                        },
                        unit = documentProduct.unit?.text,
                        unit_code = documentProduct.unitCode,
                        type = documentProduct.type?.name,
                        product_category_id = existingCategoryId,
                    )
                    // Replace only the default price row (client_id IS NULL) so
                    // per-client "additional prices" on the master survive the sync.
                    productPriceQueries.deleteDefaultPriceForProduct(masterId)
                    documentProduct.priceWithoutTax?.let { price ->
                        productPriceQueries.saveProductPrice(
                            id = null,
                            product_id = masterId,
                            client_id = null,
                            price_without_tax = price.doubleValue(false),
                        )
                    }
                }
            } catch (cause: Throwable) {
                println("Error syncing master product $masterId from document product: ${cause.message}")
            }
        }
    }

    override suspend fun fetchLastUsedProductType(): ProductNature? =
        withContext(DispatcherProvider.IO) {
            productQueries.getLastUsedProductType()
                .executeAsOneOrNull()
                ?.let { ProductNature.fromString(it) }
        }

    override suspend fun fetchLastCreatedProduct(): ProductState? =
        withContext(DispatcherProvider.IO) {
            productQueries.lastInsertRowId().executeAsOneOrNull()
                ?.let { productQueries.getProduct(it).executeAsOneOrNull() }
                ?.transformIntoEditableProduct(taxQueries, productPriceQueries, categoryQueries)
        }

    override suspend fun updateAllProductTypes(newType: ProductNature) {
        withContext(DispatcherProvider.IO) {
            productQueries.updateAllTypes(newType.name)
        }
    }

    override suspend fun bulkAttachToCompany(ids: List<Long>, companyId: Long) {
        if (ids.isEmpty()) return
        withContext(DispatcherProvider.IO) {
            productQueries.transaction {
                ids.forEach { id ->
                    productQueries.updateProductCompanyId(companyId, id)
                }
            }
        }
    }
}

fun Product.transformIntoEditableProduct(
    taxQueries: TaxRateQueries,
    productPriceQueries: ProductPriceQueries,
    categoryQueries: ProductCategoryQueries,
): ProductState {

    val taxRate = this.product_tax_id
        ?.let { taxQueries.getTaxRate(it).executeAsOneOrNull() }
        ?.let { BigDecimal.fromDouble(it) }

    val category = this.product_category_id
        ?.let { categoryQueries.getCategory(it).executeAsOneOrNull() }
        ?.let { row ->
            com.a4a.g8invoicing.ui.states.ProductCategoryState(
                id = row.product_category_id.toInt(),
                name = row.name,
                color = row.color,
                sortOrder = row.sort_order.toInt(),
            )
        }

    val rows = productPriceQueries
        .getAdditionalPricesWithClients(this.id)
        .executeAsList()

    val defaultPriceRow = rows.firstOrNull { it.client_id == null }

    val defaultPriceWithoutTax = defaultPriceRow
        ?.price_without_tax
        ?.let { BigDecimal.fromDouble(it) }
        ?.roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)

    val defaultPriceWithTax = defaultPriceWithoutTax?.let { price ->
        taxRate?.let { tax ->
            calculatePriceWithTax(price, tax)
        } ?: price
    }

    val additionalRows = rows.filter { it.client_id != null }

    val additionalPrices = if (additionalRows.isNotEmpty()) {
        val priceToClients = mutableMapOf<BigDecimal, MutableList<ClientRef>>()

        additionalRows.forEach { row ->
            val price = row.price_without_tax
                ?.let { BigDecimal.fromDouble(it) }
                ?.roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
                ?: return@forEach

            val clientId = row.client_id ?: return@forEach
            val clientName = row.name ?: return@forEach

            val clientRef = ClientRef(
                id = clientId.toInt(),
                firstName = row.first_name?.takeIf { it.isNotBlank() },
                name = clientName
            )

            priceToClients
                .getOrPut(price) { mutableListOf() }
                .add(clientRef)
        }

        priceToClients.map { (price, clients) ->
            ProductPrice(
                priceWithoutTax = price,
                priceWithTax = taxRate?.let {
                    calculatePriceWithTax(price, it)
                } ?: price,
                clients = clients
            )
        }.ifEmpty { null }
    } else {
        null
    }

    return ProductState(
        id = this.id.toInt(),
        name = TextFieldValue(this.name),
        description = this.description?.let { TextFieldValue(it) },
        defaultPriceWithoutTax = defaultPriceWithoutTax,
        defaultPriceWithTax = defaultPriceWithTax,
        taxRate = taxRate,
        unit = this.unit?.let { TextFieldValue(it) } ?: TextFieldValue(""),
        unitCode = this.unit_code,
        type = ProductNature.fromString(this.type),
        additionalPrices = additionalPrices,
        category = category,
    )
}



fun DocumentProduct.transformIntoEditableDocumentProduct(
    linkedDate: String? = null,
    linkedDocNumber: String? = null,
    linkedDocType: LinkedDocType? = null,
    sortOrder: Int?
): DocumentProductState {
    return DocumentProductState(
        id = this.id.toInt(),
        name = TextFieldValue(this.name),
        description = this.description?.let { TextFieldValue(it) },
        priceWithoutTax = this.price_without_tax?.let { BigDecimal.fromDouble(it) },
        priceWithTax = this.price_without_tax?.let { BigDecimal.fromDouble(it) }?.let { priceWithoutTax ->
            this.tax_rate?.let { BigDecimal.fromDouble(it) }?.let { tax ->
                calculatePriceWithTax(priceWithoutTax, tax)
            }
        },
        taxRate = this.tax_rate?.let { BigDecimal.fromDouble(it) },
        quantity = BigDecimal.fromDouble(this.quantity),
        unit = TextFieldValue(this.unit ?: ""),
        unitCode = this.unit_code,
        type = ProductNature.fromString(this.type),
        productId = this.product_id?.toInt(),
        linkedDate = linkedDate,
        linkedDocNumber = linkedDocNumber,
        linkedDocType = linkedDocType,
        sortOrder = sortOrder,
        // #45 — free-text block fields pulled straight from the row; the
        // UI branches on freeText != null to decide product vs note render.
        freeText = this.free_text?.let { TextFieldValue(it) },
        preserveOnNext = this.preserve_on_next != 0L,
    )
}
