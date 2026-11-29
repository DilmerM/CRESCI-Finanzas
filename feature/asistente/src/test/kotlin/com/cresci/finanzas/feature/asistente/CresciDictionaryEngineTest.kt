package com.cresci.finanzas.feature.asistente

import com.cresci.finanzas.core.model.Customer
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.StockMovementType
import com.cresci.finanzas.core.model.TransactionType
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CresciDictionaryEngineTest {

    private val sampleProducts = listOf(
        InventoryProduct(
            id = "1",
            name = "Coca Cola 600ml",
            category = "Bebidas",
            stock = 24,
            minStock = 6,
            unitPrice = Money(18_00L),
            unit = "Unidad",
        ),
        InventoryProduct(
            id = "2",
            name = "Pan de Caja",
            category = "Abarrotes",
            stock = 12,
            minStock = 5,
            unitPrice = Money(35_00L),
            unit = "Paquete",
        ),
    )

    @Test
    fun `parses full natural language create product command`() {
        val action = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Crear producto llamado Café Molido precio 45 stock 10",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )

        assertTrue(action is AutomaticAction.CreateProduct)
        val create = action as AutomaticAction.CreateProduct
        assertEquals("Café Molido", create.name)
        assertEquals(45_00L, create.unitPriceMinor)
        assertEquals(10, create.stock)
        assertEquals("Bebidas", create.category)
    }

    @Test
    fun `parses slash code create product command`() {
        val action = CresciDictionaryEngine.parseSingleCommand(
            rawText = "/crear Jugo Naranja 25 12",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )

        assertTrue(action is AutomaticAction.CreateProduct)
        val create = action as AutomaticAction.CreateProduct
        assertEquals("Jugo Naranja", create.name)
        assertEquals(25_00L, create.unitPriceMinor)
        assertEquals(12, create.stock)
    }

    @Test
    fun `returns guided draft when create product has missing fields`() {
        val action = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Quiero crear un producto",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )

        assertTrue(action is AutomaticAction.CreateProductDraft)
        val draft = action as AutomaticAction.CreateProductDraft
        assertNull(draft.name)
        assertNull(draft.unitPriceMinor)
        assertNull(draft.stock)
    }

    @Test
    fun `parses meter existing product into inventory as stock entry`() {
        val action = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Meter 15 cocas al inventario",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )

        assertTrue(action is AutomaticAction.AdjustStock)
        val stock = action as AutomaticAction.AdjustStock
        assertEquals("Coca Cola 600ml", stock.product.name)
        assertEquals(StockMovementType.ENTRY, stock.movementType)
        assertEquals(15, stock.quantity)
    }

    @Test
    fun `proposes guided creation when trying to meter unknown product into inventory`() {
        val action = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Meter 10 Galletas Maria al inventario",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )

        assertTrue(action is AutomaticAction.CreateProductDraft)
        val draft = action as AutomaticAction.CreateProductDraft
        assertEquals("Galletas Maria", draft.name)
        assertEquals(10, draft.stock)
    }

    @Test
    fun `parses add remove and checkout cart commands`() {
        val add = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Agrega 2 cocas al carrito",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(add is AutomaticAction.AddToCart)
        val addCart = add as AutomaticAction.AddToCart
        assertEquals("Coca Cola 600ml", addCart.product.name)
        assertEquals(2, addCart.quantity)
        assertEquals(36_00L, addCart.totalMinor)

        val remove = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Quita pan del carrito",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(remove is AutomaticAction.RemoveFromCart)
        assertEquals("Pan de Caja", (remove as AutomaticAction.RemoveFromCart).matchedProduct?.name)

        val checkout = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Cobrar carrito",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(checkout is AutomaticAction.CheckoutCart)
    }

    @Test
    fun `conversational helpers detect prices quantities and yes no responses`() {
        assertEquals(24_50L, CresciDictionaryEngine.extractSinglePriceMinor("cuesta 24.50 lempiras"))
        assertEquals(12, CresciDictionaryEngine.extractSingleQuantity("doce unidades"))
        assertTrue(CresciDictionaryEngine.isAffirmative("Sí, confirma"))
        assertFalse(CresciDictionaryEngine.isAffirmative("No gracias"))
        assertTrue(CresciDictionaryEngine.isNegativeOrDone("No, eso es todo"))
        assertTrue(CresciDictionaryEngine.isCancelCommand("cancelar"))
    }

    @Test
    fun `parses spoken fiado charge for new customer and follow-up charge on existing customer`() {
        val existingCustomers = listOf(
            Customer(id = "c1", businessId = "demo-business", name = "Juan Pérez", phone = "50499887766"),
            Customer(id = "c2", businessId = "demo-business", name = "María López", phone = ""),
        )

        val newFiado = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Puedes crear un registro, o anota en fiados que Carlos Mendoza me debe 600 lps",
            products = sampleProducts,
            customers = existingCustomers,
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(newFiado is AutomaticAction.RecordFiado)
        val chargeNew = newFiado as AutomaticAction.RecordFiado
        assertFalse(chargeNew.isPayment)
        assertFalse(chargeNew.isFullSettlement)
        assertEquals("Carlos Mendoza", chargeNew.customerName)
        assertNull(chargeNew.matchedCustomer)
        assertEquals(60_000L, chargeNew.amountMinor)

        val extraDebt = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Otra vez Juan me quedó debiendo 250 más en su misma cuenta",
            products = sampleProducts,
            customers = existingCustomers,
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(extraDebt is AutomaticAction.RecordFiado)
        val chargeExisting = extraDebt as AutomaticAction.RecordFiado
        assertFalse(chargeExisting.isPayment)
        assertEquals("Juan Pérez", chargeExisting.customerName)
        assertEquals("c1", chargeExisting.matchedCustomer?.id)
        assertEquals(25_000L, chargeExisting.amountMinor)
    }

    @Test
    fun `parses full payoff, partial abono, guided fiado draft and history query without breaking expenses`() {
        val existingCustomers = listOf(
            Customer(id = "c1", businessId = "demo-business", name = "Juan Pérez", phone = "50499887766"),
            Customer(id = "c2", businessId = "demo-business", name = "María López", phone = ""),
        )

        val payoff = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Juan ya pagó lo que me debía",
            products = sampleProducts,
            customers = existingCustomers,
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(payoff is AutomaticAction.RecordFiado)
        val settle = payoff as AutomaticAction.RecordFiado
        assertTrue(settle.isPayment)
        assertTrue(settle.isFullSettlement)
        assertEquals("c1", settle.matchedCustomer?.id)

        val abono = CresciDictionaryEngine.parseSingleCommand(
            rawText = "María me abonó 150 de lo que debía",
            products = sampleProducts,
            customers = existingCustomers,
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(abono is AutomaticAction.RecordFiado)
        val partialPay = abono as AutomaticAction.RecordFiado
        assertTrue(partialPay.isPayment)
        assertFalse(partialPay.isFullSettlement)
        assertEquals("c2", partialPay.matchedCustomer?.id)
        assertEquals(15_000L, partialPay.amountMinor)

        val draft = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Crear un registro en fiados",
            products = sampleProducts,
            customers = existingCustomers,
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(draft is AutomaticAction.RecordFiadoDraft)

        val history = CresciDictionaryEngine.parseSingleCommand(
            rawText = "¿Cuándo me pagó Juan?",
            products = sampleProducts,
            customers = existingCustomers,
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(history is AutomaticAction.QueryCustomerFiadoHistory)
        assertEquals("c1", (history as AutomaticAction.QueryCustomerFiadoHistory).matchedCustomer?.id)

        val expense = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Gaste 200 en luz",
            products = sampleProducts,
            customers = existingCustomers,
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(expense is AutomaticAction.RecordCashMovement)
        assertEquals(TransactionType.EXPENSE, (expense as AutomaticAction.RecordCashMovement).type)
    }

    @Test
    fun `parses natural voice questions for sales today, total sales, low stock, product stock, expenses and greetings`() {
        val soldToday = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Dime cuántos productos he vendido el día de hoy",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(soldToday is AutomaticAction.QuerySalesStats)
        assertEquals(SalesQueryScope.TODAY, (soldToday as AutomaticAction.QuerySalesStats).scope)

        val soldAllTime = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Dime tal vez en total cuántos productos he vendido por todo",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(soldAllTime is AutomaticAction.QuerySalesStats)
        assertEquals(SalesQueryScope.ALL_TIME, (soldAllTime as AutomaticAction.QuerySalesStats).scope)

        val topProducts = CresciDictionaryEngine.parseSingleCommand(
            rawText = "¿Cuál es el producto más vendido?",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(topProducts is AutomaticAction.QuerySalesStats)
        assertEquals(SalesQueryScope.TOP_PRODUCTS, (topProducts as AutomaticAction.QuerySalesStats).scope)

        val lowStock = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Dime el stock de productos bajos que tengo",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(lowStock is AutomaticAction.QueryLowStock)

        val productStock = CresciDictionaryEngine.parseSingleCommand(
            rawText = "¿Cuánto stock tengo de Coca Cola?",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(productStock is AutomaticAction.QueryInventorySummary)
        assertEquals("Coca Cola 600ml", (productStock as AutomaticAction.QueryInventorySummary).matchedProduct?.name)

        val expensesToday = CresciDictionaryEngine.parseSingleCommand(
            rawText = "¿Cuánto gasté hoy?",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(expensesToday is AutomaticAction.QueryExpensesAndProfit)
        assertTrue((expensesToday as AutomaticAction.QueryExpensesAndProfit).todayOnly)

        val greeting = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Hola buenas tardes",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(greeting is AutomaticAction.ConversationalReply)
        assertTrue((greeting as AutomaticAction.ConversationalReply).quickSuggestions.isNotEmpty())

        val catalogList = CresciDictionaryEngine.parseSingleCommand(
            rawText = "¿Cuáles son los productos de mi catálogo?",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(catalogList is AutomaticAction.QueryInventorySummary)
        assertNull((catalogList as AutomaticAction.QueryInventorySummary).matchedProduct)

        val productsWithSoap = sampleProducts + InventoryProduct(
            id = "3",
            name = "Jabón de Baño",
            category = "Cuidado Personal",
            stock = 15,
            minStock = 5,
            unitPrice = Money(22_00L),
            unit = "Unidad",
        )
        val sellSoap = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Vender jabones",
            products = productsWithSoap,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(sellSoap is AutomaticAction.RegisterSale)
        assertEquals("Jabón de Baño", (sellSoap as AutomaticAction.RegisterSale).product.name)

        val cocasLeft = CresciDictionaryEngine.parseSingleCommand(
            rawText = "¿Cuántas Coca-Colas quedan?",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(cocasLeft is AutomaticAction.QueryInventorySummary)
        assertEquals("Coca Cola 600ml", (cocasLeft as AutomaticAction.QueryInventorySummary).matchedProduct?.name)

        val checkoutNatural = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Cobra la venta",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(checkoutNatural is AutomaticAction.CheckoutCart)
        assertTrue(CresciDictionaryEngine.isCartCheckoutCommand("Cobra la venta"))
        assertTrue(CresciDictionaryEngine.isAffirmative("Cobra la venta"))

        val navFiados = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Abre fiados",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(navFiados is AutomaticAction.NavigateToScreen)
        assertEquals(AgentScreenDestination.FIADOS, (navFiados as AutomaticAction.NavigateToScreen).destination)

        val totalSalesToday = CresciDictionaryEngine.parseSingleCommand(
            rawText = "Ventas totales de hoy",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(totalSalesToday is AutomaticAction.QuerySalesStats)
        val totalTodayQuery = totalSalesToday as AutomaticAction.QuerySalesStats
        assertEquals(SalesQueryScope.TODAY, totalTodayQuery.scope)
        assertFalse(totalTodayQuery.showProductDetails)

        val dateQuery = CresciDictionaryEngine.parseSingleCommand(
            rawText = "El día 29/11/26 qué vendimos",
            products = sampleProducts,
            customers = emptyList(),
            customRules = emptyList(),
            currencySymbol = "L.",
        )
        assertTrue(dateQuery is AutomaticAction.QuerySalesStats)
        val dateStats = dateQuery as AutomaticAction.QuerySalesStats
        assertEquals(LocalDate(2026, 11, 29), dateStats.targetDate)
        assertTrue(dateStats.showProductDetails)

        assertEquals(
            LocalDate(2026, 11, 15),
            CresciDictionaryEngine.extractQueryDate("Ventas del 15 de noviembre de 2026", LocalDate(2026, 11, 29)),
        )
        assertEquals(
            LocalDate(2026, 11, 28),
            CresciDictionaryEngine.extractQueryDate("¿Qué vendimos ayer?", LocalDate(2026, 11, 29)),
        )
    }
}
