package com.cresci.finanzas.feature.asistente

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cresci.finanzas.core.domain.repository.CustomerRepository
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.domain.repository.ReceivableRepository
import com.cresci.finanzas.core.domain.repository.StockMovementRepository
import com.cresci.finanzas.core.domain.repository.SupplierRepository
import com.cresci.finanzas.core.domain.repository.TransactionRepository
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.model.Customer
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.ReceivableEntry
import com.cresci.finanzas.core.model.ReceivableType
import com.cresci.finanzas.core.model.StockMovement
import com.cresci.finanzas.core.model.StockMovementType
import com.cresci.finanzas.core.model.Supplier
import com.cresci.finanzas.core.model.Transaction
import com.cresci.finanzas.core.model.TransactionType
import com.cresci.finanzas.core.model.UuidV7
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class ActionExecutionStatus {
    NONE,
    PENDING,
    EXECUTED,
    CANCELLED,
    ERROR,
}

data class AgentTraceStep(
    val toolName: String,
    val detail: String,
)

data class AgentCartItem(
    val product: InventoryProduct,
    val quantity: Int,
    val unitPriceMinor: Long,
) {
    val lineTotalMinor: Long get() = unitPriceMinor * quantity.toLong()
}

sealed interface PendingConversation {
    data class CreatingProduct(
        val name: String? = null,
        val unitPriceMinor: Long? = null,
        val stock: Int? = null,
        val unit: String = "Unidad",
        val category: String = "General",
        val costPriceMinor: Long = 0L,
    ) : PendingConversation

    data class ConfirmingAction(
        val messageId: String,
    ) : PendingConversation

    data object CartActive : PendingConversation

    data class PostActionFollowUp(
        val kind: String,
    ) : PendingConversation

    data class RecordingFiado(
        val customerName: String? = null,
        val matchedCustomer: Customer? = null,
        val isPayment: Boolean = false,
        val amountMinor: Long? = null,
        val note: String = "",
    ) : PendingConversation

    data class SalesProductsFollowUp(
        val date: LocalDate,
    ) : PendingConversation
}

data class AutomaticChatMessage(
    val id: String = UuidV7.generate(),
    val isUser: Boolean,
    val text: String,
    val mode: AutomaticMode,
    val codeSnippet: String? = null,
    val action: AutomaticAction? = null,
    val executionStatus: ActionExecutionStatus = ActionExecutionStatus.NONE,
    val executionFeedback: String? = null,
    val agentSteps: List<AgentTraceStep> = emptyList(),
    val spokenText: String? = null,
    val actionChipLabel: String? = null,
    val quickSuggestions: List<String> = emptyList(),
)

data class BusinessSnapshot(
    val productCount: Int = 0,
    val lowStockCount: Int = 0,
    val balanceFormatted: String = "L. 0.00",
    val customerCount: Int = 0,
)

class AsistenteViewModel(
    application: Application,
    private val transactionRepository: TransactionRepository,
    private val productRepository: ProductRepository,
    private val stockMovementRepository: StockMovementRepository,
    private val customerRepository: CustomerRepository,
    private val receivableRepository: ReceivableRepository,
    private val supplierRepository: SupplierRepository,
) : AndroidViewModel(application) {

    private val businessId = "demo-business"

    private val productsFlow = productRepository.observeAll(businessId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val transactionsFlow = transactionRepository.observeAll(businessId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val totalsFlow = transactionRepository.observeTotals(businessId)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            com.cresci.finanzas.core.domain.repository.TransactionTotals(Money(0L), Money(0L)),
        )

    private val customersFlow = customerRepository.observeAll(businessId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val suppliersFlow = supplierRepository.observeAll(businessId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val products: StateFlow<List<InventoryProduct>> = productsFlow

    val businessSnapshot: StateFlow<BusinessSnapshot> = combine(
        productsFlow,
        totalsFlow,
        customersFlow,
        CurrencyConfig.currentCurrencyFlow,
    ) { prods, totals, custs, currency ->
        val active = prods.filter { !it.isArchived }
        val low = active.count { it.stock <= it.minStock.coerceAtLeast(5) }
        val bal = formatMoney(totals.balance.amountMinor, currency.symbol)
        BusinessSnapshot(
            productCount = active.size,
            lowStockCount = low,
            balanceFormatted = bal,
            customerCount = custs.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BusinessSnapshot())

    private val speechEngine = CresciSpeechEngine(application)

    private val _mode = MutableStateFlow(AutomaticMode.AGENTIC)
    val mode: StateFlow<AutomaticMode> = _mode.asStateFlow()

    private val _autoExecute = MutableStateFlow(false)
    val autoExecute: StateFlow<Boolean> = _autoExecute.asStateFlow()

    private val _isTtsEnabled = MutableStateFlow(true)
    val isTtsEnabled: StateFlow<Boolean> = _isTtsEnabled.asStateFlow()

    val isSpeaking: StateFlow<Boolean> = speechEngine.isSpeaking

    private val _isAudioFirstMode = MutableStateFlow(true)
    val isAudioFirstMode: StateFlow<Boolean> = _isAudioFirstMode.asStateFlow()

    private val _autoListenAfterSpeech = MutableStateFlow(true)
    val autoListenAfterSpeech: StateFlow<Boolean> = _autoListenAfterSpeech.asStateFlow()

    private val _voiceFollowUpTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val voiceFollowUpTrigger: SharedFlow<Unit> = _voiceFollowUpTrigger.asSharedFlow()

    private val _navigationEvents = MutableSharedFlow<AgentScreenDestination>(extraBufferCapacity = 1)
    val navigationEvents: SharedFlow<AgentScreenDestination> = _navigationEvents.asSharedFlow()

    private val _agentCart = MutableStateFlow<List<AgentCartItem>>(emptyList())
    val agentCart: StateFlow<List<AgentCartItem>> = _agentCart.asStateFlow()

    private val _pendingConversation = MutableStateFlow<PendingConversation?>(null)
    val pendingConversation: StateFlow<PendingConversation?> = _pendingConversation.asStateFlow()

    private val _customRules = MutableStateFlow(CresciDictionaryEngine.loadCustomRules(application))
    val customRules: StateFlow<List<DictionaryCustomRule>> = _customRules.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            AutomaticChatMessage(
                isUser = false,
                mode = AutomaticMode.AGENTIC,
                text = "¡Hola! Soy Cresci Automatic. En Modo Agéntico puedo crear productos nuevos, meter stock al inventario, armar tu carrito por voz y responderte hablando activamente.",
                codeSnippet = "Crear producto Café precio 45 stock 10  |  Agrega 2 cocas al carrito",
                actionChipLabel = "Agente de voz activo",
            )
        )
    )
    val messages: StateFlow<List<AutomaticChatMessage>> = _messages.asStateFlow()

    private val _activeVoiceSpokenText = MutableStateFlow<String?>(null)
    val activeVoiceSpokenText: StateFlow<String?> = _activeVoiceSpokenText.asStateFlow()

    private val _activeVoiceMessageId = MutableStateFlow<String?>(null)
    val activeVoiceMessage: StateFlow<AutomaticChatMessage?> = combine(
        _messages,
        _activeVoiceMessageId,
    ) { list, targetId ->
        targetId?.let { id -> list.firstOrNull { it.id == id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    override fun onCleared() {
        speechEngine.shutdown()
        super.onCleared()
    }

    fun setMode(newMode: AutomaticMode) {
        if (_mode.value == newMode) return
        _mode.value = newMode
        _pendingConversation.value = null
        val introText = if (newMode == AutomaticMode.DICTIONARY) {
            "Cambiado a Diccionario de Datos. Escribe una instrucción o comando de código (ej. \"Vendi 2 cocas\" o \"/crear Café 45 10\") para traducirla a acción."
        } else {
            "Cambiado a Modo Agéntico. Puedo crear productos guiándote por voz, meter inventario, armar tu carrito y hablarte activamente."
        }
        appendMessage(
            AutomaticChatMessage(
                isUser = false,
                mode = newMode,
                text = introText,
                spokenText = introText,
                actionChipLabel = newMode.label,
            )
        )
    }

    fun toggleAutoExecute(enabled: Boolean) {
        _autoExecute.value = enabled
    }

    fun toggleTtsEnabled() {
        val next = !_isTtsEnabled.value
        _isTtsEnabled.value = next
        if (!next) {
            speechEngine.stop()
        }
    }

    fun toggleAudioFirstMode() {
        _isAudioFirstMode.value = !_isAudioFirstMode.value
    }

    fun toggleAutoListenAfterSpeech() {
        _autoListenAfterSpeech.value = !_autoListenAfterSpeech.value
    }

    fun stopSpeaking() {
        speechEngine.stop()
    }

    fun speakMessage(text: String) {
        if (!_isTtsEnabled.value || text.isBlank()) return
        speechEngine.speak(text, expectsReply = false)
    }

    fun replayActiveVoiceMessage() {
        val msg = activeVoiceMessage.value ?: return
        val toSpeak = msg.spokenText ?: msg.text
        speechEngine.speak(toSpeak, expectsReply = false)
    }

    fun addCustomRule(keyword: String, type: DictionaryRuleType, target: String) {
        val updated = CresciDictionaryEngine.saveCustomRule(
            getApplication(),
            DictionaryCustomRule(keyword = keyword, type = type, target = target),
        )
        _customRules.value = updated
    }

    fun removeCustomRule(rule: DictionaryCustomRule) {
        val updated = CresciDictionaryEngine.deleteCustomRule(getApplication(), rule)
        _customRules.value = updated
    }

    fun clearChat() {
        speechEngine.stop()
        _pendingConversation.value = null
        val currentMode = _mode.value
        _messages.value = listOf(
            AutomaticChatMessage(
                isUser = false,
                mode = currentMode,
                text = if (currentMode == AutomaticMode.DICTIONARY) {
                    "Historial limpiado. Escribe una venta, gasto, producto nuevo, stock o consulta."
                } else {
                    "Historial limpiado. Dime qué producto crear, meter al inventario o agregar al carrito."
                },
            )
        )
    }

    fun submitCommand(rawInput: String) {
        processUserInput(rawInput, fromVoice = false)
    }

    fun runAgenticAudit() {
        submitCommand("Ejecuta auditoría 360° de caja, stock crítico, fiados y abastecimiento")
    }

    fun submitVoiceCommand(spokenText: String) {
        processUserInput(spokenText, fromVoice = true)
    }

    private fun processUserInput(rawInput: String, fromVoice: Boolean) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return
        if (!fromVoice && _isProcessing.value) return

        speechEngine.stop()
        if (fromVoice) {
            _activeVoiceSpokenText.value = trimmed
            _activeVoiceMessageId.value = null
        }

        val currentMode = _mode.value
        appendMessage(
            AutomaticChatMessage(
                isUser = true,
                text = trimmed,
                mode = currentMode,
            )
        )

        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val prods = productRepository.observeAll(businessId).first()
                val custs = customerRepository.observeAll(businessId).first()
                val currency = CurrencyConfig.currentCurrency
                val rules = _customRules.value

                val handledByConversation = handlePendingConversationIfApplicable(
                    rawInput = trimmed,
                    products = prods,
                    customers = custs,
                    rules = rules,
                    currencySymbol = currency.symbol,
                    fromVoice = fromVoice,
                )

                if (!handledByConversation) {
                    if (currentMode == AutomaticMode.DICTIONARY) {
                        handleDictionaryCommand(trimmed, prods, custs, rules, currency.symbol, fromVoice)
                    } else {
                        handleAgenticCommand(trimmed, prods, custs, rules, currency.symbol, fromVoice)
                    }
                }

                if (fromVoice) {
                    val lastAssistant = _messages.value.lastOrNull { !it.isUser }
                    _activeVoiceMessageId.value = lastAssistant?.id
                }
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun dismissVoiceOverlay() {
        speechEngine.stop()
        _activeVoiceSpokenText.value = null
        _activeVoiceMessageId.value = null
    }

    fun dismissVoiceOverlayUiOnly() {
        _activeVoiceSpokenText.value = null
        _activeVoiceMessageId.value = null
    }

    fun confirmAction(messageId: String) {
        val target = _messages.value.firstOrNull { it.id == messageId } ?: return
        val action = target.action ?: return
        if (target.executionStatus != ActionExecutionStatus.PENDING) return

        viewModelScope.launch {
            val result = executeWriteAction(action)
            val feedback = result.getOrElse { it.message ?: "No se pudo ejecutar" }
            _messages.update { list ->
                list.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(
                            executionStatus = if (result.isSuccess) ActionExecutionStatus.EXECUTED else ActionExecutionStatus.ERROR,
                            executionFeedback = feedback,
                        )
                    } else msg
                }
            }
            if (result.isSuccess) {
                val spokenFollowUp = buildPostWriteSpokenMessage(action, feedback)
                _pendingConversation.value = PendingConversation.PostActionFollowUp(postActionKind(action))
                speakIfEnabled(spokenFollowUp, expectsReply = _activeVoiceSpokenText.value != null && _autoListenAfterSpeech.value)
            } else {
                speakIfEnabled("No pude completar la acción. $feedback", expectsReply = false)
            }
        }
    }

    fun cancelAction(messageId: String) {
        _messages.update { list ->
            list.map { msg ->
                if (msg.id == messageId && msg.executionStatus == ActionExecutionStatus.PENDING) {
                    msg.copy(
                        executionStatus = ActionExecutionStatus.CANCELLED,
                        executionFeedback = "Acción cancelada por el usuario",
                    )
                } else msg
            }
        }
        if ((_pendingConversation.value as? PendingConversation.ConfirmingAction)?.messageId == messageId) {
            _pendingConversation.value = null
        }
        speakIfEnabled("Acción cancelada.", expectsReply = false)
    }

    fun removeFromAgentCart(productId: String) {
        val current = _agentCart.value
        val item = current.firstOrNull { it.product.id == productId } ?: return
        val updated = current.filterNot { it.product.id == productId }
        _agentCart.value = updated
        val symbol = CurrencyConfig.currentCurrency.symbol
        val total = updated.sumOf { it.lineTotalMinor }
        val spoken = if (updated.isEmpty()) {
            _pendingConversation.value = null
            "Eliminé ${item.product.name} y el carrito quedó vacío. ¿Deseas agregar algún producto o hacer algo más?"
        } else {
            _pendingConversation.value = PendingConversation.CartActive
            "Listo, quité ${item.product.name} del carrito. Llevas ${updated.size} producto${if (updated.size == 1) "" else "s"} por ${formatMoney(total, symbol)}. ¿Deseas agregar otro producto, eliminar alguno o cobrar la venta?"
        }
        appendMessage(
            AutomaticChatMessage(
                isUser = false,
                mode = _mode.value,
                text = "Carrito actualizado (${updated.size} artículo${if (updated.size == 1) "" else "s"} • ${formatMoney(total, symbol)})",
                codeSnippet = "cresci.carrito.quitar(producto=\"${item.product.name}\")",
                spokenText = spoken,
                actionChipLabel = "Carrito: ${updated.size}",
            )
        )
        speakIfEnabled(spoken, expectsReply = _activeVoiceSpokenText.value != null)
    }

    fun clearAgentCart() {
        if (_agentCart.value.isEmpty()) return
        _agentCart.value = emptyList()
        _pendingConversation.value = null
        val spoken = "Vacié el carrito de venta. ¿En qué más te ayudo?"
        appendMessage(
            AutomaticChatMessage(
                isUser = false,
                mode = _mode.value,
                text = "Carrito vaciado.",
                codeSnippet = "cresci.carrito.vaciar()",
                spokenText = spoken,
                actionChipLabel = "Carrito vacío",
            )
        )
        speakIfEnabled(spoken, expectsReply = false)
    }

    fun checkoutAgentCart() {
        val cart = _agentCart.value
        if (cart.isEmpty()) {
            val pendingWrite = _messages.value.lastOrNull { it.executionStatus == ActionExecutionStatus.PENDING && it.action != null }
            if (pendingWrite != null) {
                _pendingConversation.value = null
                confirmAction(pendingWrite.id)
                return
            }
            val msg = "Tu carrito está vacío en este momento. Dime qué producto quieres vender o agregar al carrito."
            appendMessage(
                AutomaticChatMessage(
                    isUser = false,
                    mode = _mode.value,
                    text = msg,
                    spokenText = msg,
                    actionChipLabel = "Carrito vacío",
                    quickSuggestions = listOf("Agrega 2 cocas al carrito", "¿Cuáles son los productos de mi catálogo?"),
                )
            )
            speakIfEnabled(msg, expectsReply = _activeVoiceSpokenText.value != null && _autoListenAfterSpeech.value)
            return
        }
        viewModelScope.launch {
            val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            val symbol = CurrencyConfig.currentCurrency.symbol
            val latestProducts = productRepository.observeAll(businessId).first()

            val result = runCatching {
                var totalMinor = 0L
                val summaryParts = mutableListOf<String>()
                for (item in cart) {
                    val latest = latestProducts.firstOrNull { it.id == item.product.id } ?: item.product
                    require(latest.stock >= item.quantity) {
                        "Stock insuficiente de ${latest.name} (disponible: ${latest.stock} ${latest.unit})"
                    }
                }
                for (item in cart) {
                    val latest = latestProducts.firstOrNull { it.id == item.product.id } ?: item.product
                    productRepository.decrementStock(latest.id, item.quantity)
                    stockMovementRepository.recordMovement(
                        StockMovement(
                            id = UuidV7.generate(),
                            businessId = businessId,
                            productId = latest.id,
                            productName = latest.name,
                            type = StockMovementType.SALE,
                            quantityDelta = -item.quantity,
                            unitCostMinor = latest.costPrice.amountMinor,
                            unitPriceMinor = item.unitPriceMinor,
                            reason = "Venta Carrito vía Cresci Automatic",
                        )
                    )
                    totalMinor += item.lineTotalMinor
                    summaryParts += "${item.quantity}x ${latest.name}"
                }
                transactionRepository.save(
                    Transaction(
                        id = UuidV7.generate(),
                        businessId = businessId,
                        type = TransactionType.INCOME,
                        amount = Money(totalMinor),
                        date = today,
                        note = "Venta Carrito IA: ${summaryParts.joinToString(", ")}",
                    )
                )
                totalMinor to summaryParts.joinToString(", ")
            }

            result.onSuccess { (totalMinor, desc) ->
                _agentCart.value = emptyList()
                _pendingConversation.value = PendingConversation.PostActionFollowUp("sale_done")
                val moneyStr = formatMoney(totalMinor, symbol)
                val spoken = "Venta del carrito registrada por $moneyStr. Se actualizó tu caja y tu inventario. ¿Deseas registrar otra venta o agregar productos?"
                appendMessage(
                    AutomaticChatMessage(
                        isUser = false,
                        mode = _mode.value,
                        text = "Venta de carrito completada: $desc",
                        codeSnippet = "cresci.carrito.cobrar(total=\"$moneyStr\")",
                        executionStatus = ActionExecutionStatus.EXECUTED,
                        executionFeedback = "Cobrado $moneyStr (${cart.size} artículos)",
                        spokenText = spoken,
                        actionChipLabel = "Venta $moneyStr",
                    )
                )
                if (_activeVoiceSpokenText.value != null) {
                    _activeVoiceMessageId.value = _messages.value.lastOrNull { !it.isUser }?.id
                }
                speakIfEnabled(spoken, expectsReply = _activeVoiceSpokenText.value != null)
            }.onFailure { err ->
                val msg = err.message ?: "No se pudo cobrar el carrito"
                appendMessage(
                    AutomaticChatMessage(
                        isUser = false,
                        mode = _mode.value,
                        text = "Error al cobrar carrito",
                        executionStatus = ActionExecutionStatus.ERROR,
                        executionFeedback = msg,
                        spokenText = msg,
                    )
                )
                speakIfEnabled(msg, expectsReply = false)
            }
        }
    }

    private suspend fun handlePendingConversationIfApplicable(
        rawInput: String,
        products: List<InventoryProduct>,
        customers: List<Customer>,
        rules: List<DictionaryCustomRule>,
        currencySymbol: String,
        fromVoice: Boolean,
    ): Boolean {
        val pending = _pendingConversation.value ?: return false
        val norm = CresciDictionaryEngine.normalize(rawInput)

        // Cancelación global en cualquier conversación
        if (CresciDictionaryEngine.isCancelCommand(rawInput)) {
            if (pending is PendingConversation.ConfirmingAction) {
                cancelAction(pending.messageId)
            } else {
                _pendingConversation.value = null
                val spoken = "Entendido, cancelado."
                appendMessage(
                    AutomaticChatMessage(
                        isUser = false,
                        mode = _mode.value,
                        text = "Flujo cancelado.",
                        spokenText = spoken,
                        actionChipLabel = "Cancelado",
                    )
                )
                speakIfEnabled(spoken, expectsReply = false)
            }
            return true
        }

        when (pending) {
            is PendingConversation.CreatingProduct -> {
                handleProductDraftStep(pending, rawInput, currencySymbol, fromVoice)
                return true
            }

            is PendingConversation.RecordingFiado -> {
                handleFiadoDraftStep(pending, rawInput, customers, currencySymbol, fromVoice)
                return true
            }

            is PendingConversation.ConfirmingAction -> {
                if (CresciDictionaryEngine.isAffirmative(rawInput)) {
                    _pendingConversation.value = null
                    confirmAction(pending.messageId)
                    return true
                }
                if (CresciDictionaryEngine.isNegativeOrDone(rawInput)) {
                    _pendingConversation.value = null
                    cancelAction(pending.messageId)
                    return true
                }
                // Si dijo otro comando distinto, limpiamos el estado pendiente y dejamos que se procese normal
                _pendingConversation.value = null
                return false
            }

            is PendingConversation.CartActive -> {
                if (_agentCart.value.isEmpty()) {
                    _pendingConversation.value = null
                    return false
                }
                // Si dijo "no", "eso es todo", "cobrar", "cobra la venta", etc. -> cobrar carrito
                if (CresciDictionaryEngine.isNegativeOrDone(rawInput) ||
                    CresciDictionaryEngine.isCartCheckoutCommand(rawInput)
                ) {
                    checkoutAgentCart()
                    return true
                }
                // Si dijo "quitar", "eliminar", etc. sin mencionar "carrito" explícitamente
                val hasRemoveVerb = listOf("quita", "quitar", "elimina", "eliminar", "saca", "sacar", "borra", "borrar")
                    .any { norm.contains(it) }
                if (hasRemoveVerb) {
                    val qty = CresciDictionaryEngine.extractSingleQuantity(rawInput)
                    val matched = CresciDictionaryEngine.findBestProduct(norm, products, rules)?.first
                    val remAction = AutomaticAction.RemoveFromCart(
                        productQuery = matched?.name ?: rawInput,
                        matchedProduct = matched,
                        quantity = qty,
                        codeSnippet = "cresci.carrito.quitar(producto=\"${matched?.name ?: rawInput}\")",
                        summaryTitle = "Quitar del Carrito",
                        summaryDetail = matched?.name ?: rawInput,
                    )
                    executeCartAction(remAction, currencySymbol, fromVoice)
                    return true
                }
                // Si mencionó un producto existente (ej. "2 leches", "agrega pan", "otro producto arroz")
                val productMatch = CresciDictionaryEngine.findBestProduct(norm, products, rules)
                if (productMatch != null) {
                    val qty = CresciDictionaryEngine.extractSingleQuantity(rawInput) ?: 1
                    val prod = productMatch.first
                    val addAction = AutomaticAction.AddToCart(
                        product = prod,
                        quantity = qty,
                        unitPriceMinor = prod.unitPrice.amountMinor,
                        totalMinor = prod.unitPrice.amountMinor * qty.toLong(),
                        matchedVia = productMatch.second,
                        codeSnippet = "cresci.carrito.agregar(producto=\"${prod.name}\", cant=$qty)",
                        summaryTitle = "Agregar al Carrito",
                        summaryDetail = "${qty}x ${prod.name}",
                    )
                    executeCartAction(addAction, currencySymbol, fromVoice)
                    return true
                }
                // Si dijo "sí" o "agregar otro" sin decir cuál producto
                if (CresciDictionaryEngine.isAffirmative(rawInput) || norm.contains("agregar otro") || norm.contains("otro producto")) {
                    val spoken = "Claro, ¿qué otro producto y cuántas unidades deseas agregar al carrito?"
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = _mode.value,
                            text = "Esperando siguiente producto para el carrito",
                            spokenText = spoken,
                            actionChipLabel = "Carrito: ${_agentCart.value.size}",
                        )
                    )
                    speakIfEnabled(spoken, expectsReply = fromVoice)
                    return true
                }
                return false
            }

            is PendingConversation.PostActionFollowUp -> {
                if (CresciDictionaryEngine.isNegativeOrDone(rawInput)) {
                    _pendingConversation.value = null
                    val spoken = "Perfecto, cualquier otra cosa aquí estoy para ayudarte."
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = _mode.value,
                            text = "Listo.",
                            spokenText = spoken,
                            actionChipLabel = "Completado",
                        )
                    )
                    speakIfEnabled(spoken, expectsReply = false)
                    return true
                }
                if (CresciDictionaryEngine.isAffirmative(rawInput)) {
                    _pendingConversation.value = null
                    val prompt = when (pending.kind) {
                        "product_created" -> "¿Cómo se llama el siguiente producto o qué deseas agregar al inventario?"
                        "stock_added" -> "Dime qué producto y cuántas unidades deseas meter al inventario."
                        "fiado_recorded" -> "Dime qué otro movimiento en fiados deseas anotar."
                        else -> "Dime qué producto o movimiento deseas registrar."
                    }
                    if (pending.kind == "product_created") {
                        _pendingConversation.value = PendingConversation.CreatingProduct()
                    }
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = _mode.value,
                            text = "Listo para continuar.",
                            spokenText = prompt,
                            actionChipLabel = "Continuar",
                        )
                    )
                    speakIfEnabled(prompt, expectsReply = fromVoice)
                    return true
                }
                _pendingConversation.value = null
                return false
            }

            is PendingConversation.SalesProductsFollowUp -> {
                if (CresciDictionaryEngine.isNegativeOrDone(rawInput)) {
                    _pendingConversation.value = null
                    val spoken = "Entendido. Si necesitas revisar otra fecha o hacer un registro, aquí estoy."
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = _mode.value,
                            text = "Listo.",
                            spokenText = spoken,
                            actionChipLabel = "Completado",
                        )
                    )
                    speakIfEnabled(spoken, expectsReply = false)
                    return true
                }
                val asksProducts = CresciDictionaryEngine.isAffirmative(rawInput) ||
                    norm.contains("product") || norm.contains("cuales") || norm.contains("dime") || norm.contains("detalle")
                if (asksProducts) {
                    _pendingConversation.value = null
                    val res = executeRichReadOnlyAction(
                        AutomaticAction.QuerySalesStats(
                            scope = SalesQueryScope.BY_DATE,
                            targetDate = pending.date,
                            showProductDetails = true,
                        ),
                        currencySymbol,
                    )
                    val keepListening = fromVoice && _autoListenAfterSpeech.value
                    val spoken = if (keepListening && !res.spokenText.trimEnd().endsWith("?")) {
                        "${res.spokenText}. ¿Deseas consultar otra fecha o hacer algo más?"
                    } else {
                        res.spokenText
                    }
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = _mode.value,
                            text = res.text,
                            codeSnippet = "cresci.ventas.detalle(\"${pending.date}\")",
                            spokenText = spoken,
                            actionChipLabel = "Detalle del ${formatDateDisplay(pending.date)}",
                            quickSuggestions = res.quickSuggestions,
                        )
                    )
                    speakIfEnabled(spoken, expectsReply = keepListening)
                    return true
                }
                _pendingConversation.value = null
                return false
            }
        }
    }

    private suspend fun handleProductDraftStep(
        draft: PendingConversation.CreatingProduct,
        rawInput: String,
        currencySymbol: String,
        fromVoice: Boolean,
    ) {
        val nextDraft = when {
            draft.name.isNullOrBlank() -> {
                val cleanName = rawInput
                    .replace(Regex("""^\s*(?:se llama|llamado|llamada|nombre|es)\s+""", RegexOption.IGNORE_CASE), "")
                    .trim()
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                draft.copy(name = cleanName.ifBlank { null })
            }
            draft.unitPriceMinor == null -> {
                val priceMinor = CresciDictionaryEngine.extractSinglePriceMinor(rawInput)
                if (priceMinor == null) {
                    val spoken = "No logré captar el precio. Dime solo el precio en $currencySymbol, por ejemplo 25."
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = _mode.value,
                            text = "Esperando precio de ${draft.name}",
                            spokenText = spoken,
                            actionChipLabel = "Precio pendiente",
                        )
                    )
                    speakIfEnabled(spoken, expectsReply = fromVoice)
                    return
                }
                draft.copy(unitPriceMinor = priceMinor)
            }
            draft.stock == null -> {
                val qty = CresciDictionaryEngine.extractSingleQuantity(rawInput)
                if (qty == null) {
                    val spoken = "No logré captar la cantidad inicial. ¿Cuántas unidades vas a meter al inventario?"
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = _mode.value,
                            text = "Esperando cantidad de ${draft.name}",
                            spokenText = spoken,
                            actionChipLabel = "Stock pendiente",
                        )
                    )
                    speakIfEnabled(spoken, expectsReply = fromVoice)
                    return
                }
                draft.copy(stock = qty)
            }
            else -> draft
        }

        if (nextDraft.name.isNullOrBlank()) {
            _pendingConversation.value = nextDraft
            val spoken = "¿Cómo se llama el producto que deseas crear?"
            appendMessage(
                AutomaticChatMessage(
                    isUser = false,
                    mode = _mode.value,
                    text = "Paso 1: Nombre del producto",
                    spokenText = spoken,
                    actionChipLabel = "Nuevo Producto",
                )
            )
            speakIfEnabled(spoken, expectsReply = fromVoice)
            return
        }
        if (nextDraft.unitPriceMinor == null) {
            _pendingConversation.value = nextDraft
            val spoken = "Perfecto, ${nextDraft.name}. ¿Cuál será su precio de venta?"
            appendMessage(
                AutomaticChatMessage(
                    isUser = false,
                    mode = _mode.value,
                    text = "Producto: ${nextDraft.name} • Paso 2: Precio",
                    spokenText = spoken,
                    actionChipLabel = nextDraft.name,
                )
            )
            speakIfEnabled(spoken, expectsReply = fromVoice)
            return
        }
        if (nextDraft.stock == null) {
            _pendingConversation.value = nextDraft
            val priceStr = formatMoney(nextDraft.unitPriceMinor, currencySymbol)
            val spoken = "Entendido, $priceStr. ¿Cuántas unidades iniciales vas a meter al inventario?"
            appendMessage(
                AutomaticChatMessage(
                    isUser = false,
                    mode = _mode.value,
                    text = "${nextDraft.name} • $priceStr • Paso 3: Stock",
                    spokenText = spoken,
                    actionChipLabel = "${nextDraft.name} • $priceStr",
                )
            )
            speakIfEnabled(spoken, expectsReply = fromVoice)
            return
        }

        // Todos los datos completos -> crear acción CreateProduct
        _pendingConversation.value = null
        val priceStr = formatMoney(nextDraft.unitPriceMinor, currencySymbol)
        val createAction = AutomaticAction.CreateProduct(
            name = nextDraft.name,
            unitPriceMinor = nextDraft.unitPriceMinor,
            stock = nextDraft.stock,
            unit = nextDraft.unit,
            category = nextDraft.category,
            costPriceMinor = nextDraft.costPriceMinor,
            codeSnippet = "cresci.inventario.crear(nombre=\"${nextDraft.name}\", precio=$priceStr, stock=${nextDraft.stock})",
            summaryTitle = "Crear Producto en Inventario",
            summaryDetail = "${nextDraft.name} • $priceStr • ${nextDraft.stock} ${nextDraft.unit}",
        )
        emitWriteActionMessage(createAction, _mode.value, currencySymbol, fromVoice, agentSteps = emptyList())
    }

    private suspend fun handleDictionaryCommand(
        rawInput: String,
        products: List<InventoryProduct>,
        customers: List<Customer>,
        rules: List<DictionaryCustomRule>,
        currencySymbol: String,
        fromVoice: Boolean,
    ) {
        val actions = CresciDictionaryEngine.parseCompoundCommands(
            rawText = rawInput,
            products = products,
            customers = customers,
            customRules = rules,
            currencySymbol = currencySymbol,
        )

        for (action in actions) {
            when (action) {
                is AutomaticAction.AddToCart,
                is AutomaticAction.RemoveFromCart,
                is AutomaticAction.CheckoutCart,
                is AutomaticAction.ClearCart -> {
                    executeCartAction(action, currencySymbol, fromVoice)
                }
                is AutomaticAction.CreateProductDraft -> {
                    startGuidedProductCreation(action, currencySymbol, fromVoice)
                }
                is AutomaticAction.RecordFiadoDraft -> {
                    startGuidedFiadoRecording(action, currencySymbol, fromVoice)
                }
                is AutomaticAction.RecordFiado -> {
                    val resolved = resolveRecordFiadoIfNeeded(action, customers, currencySymbol)
                    resolved.onSuccess { readyAction ->
                        emitWriteActionMessage(readyAction, AutomaticMode.DICTIONARY, currencySymbol, fromVoice, emptyList())
                    }.onFailure { err ->
                        val msg = err.message ?: "No se pudo preparar el movimiento de fiados"
                        appendMessage(
                            AutomaticChatMessage(
                                isUser = false,
                                mode = AutomaticMode.DICTIONARY,
                                text = msg,
                                codeSnippet = action.codeSnippet,
                                executionStatus = ActionExecutionStatus.ERROR,
                                executionFeedback = msg,
                                spokenText = msg,
                                actionChipLabel = "Fiados",
                            )
                        )
                        speakIfEnabled(msg, expectsReply = false)
                    }
                }
                is AutomaticAction.NavigateToScreen -> {
                    val spoken = "Abriendo ${action.destination.label}."
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = AutomaticMode.DICTIONARY,
                            text = action.summaryDetail,
                            codeSnippet = action.codeSnippet,
                            action = action,
                            spokenText = spoken,
                            actionChipLabel = action.summaryTitle,
                        )
                    )
                    speakIfEnabled(spoken, expectsReply = false)
                    _navigationEvents.tryEmit(action.destination)
                }
                else -> if (!action.requiresConfirmation) {
                    val res = executeRichReadOnlyAction(action, currencySymbol)
                    res.followUpState?.let { _pendingConversation.value = it }
                    val suggestions = res.quickSuggestions.ifEmpty {
                        when (action) {
                            is AutomaticAction.ConversationalReply -> action.quickSuggestions
                            is AutomaticAction.Unrecognized -> action.quickSuggestions
                            else -> emptyList()
                        }
                    }
                    val spoken = (action as? AutomaticAction.ConversationalReply)?.spokenText ?: res.spokenText
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = AutomaticMode.DICTIONARY,
                            text = res.text,
                            codeSnippet = action.codeSnippet,
                            action = action,
                            executionStatus = ActionExecutionStatus.NONE,
                            spokenText = spoken,
                            actionChipLabel = action.summaryTitle,
                            quickSuggestions = suggestions,
                        )
                    )
                    val expectsFollowUp = action is AutomaticAction.ConversationalReply || res.followUpState != null
                    speakIfEnabled(spoken, expectsReply = expectsFollowUp && fromVoice && _autoListenAfterSpeech.value)
                } else {
                    emitWriteActionMessage(action, AutomaticMode.DICTIONARY, currencySymbol, fromVoice, emptyList())
                }
            }
        }
    }

    private suspend fun handleAgenticCommand(
        rawInput: String,
        products: List<InventoryProduct>,
        customers: List<Customer>,
        rules: List<DictionaryCustomRule>,
        currencySymbol: String,
        fromVoice: Boolean,
    ) {
        delay(200)
        val norm = CresciDictionaryEngine.normalize(rawInput)
        val rawActions = CresciDictionaryEngine.parseCompoundCommands(
            rawText = rawInput,
            products = products,
            customers = customers,
            customRules = rules,
            currencySymbol = currencySymbol,
        )

        // En Modo Agéntico, si dice "quiero vender ..." o el carrito ya tiene artículos, convertir RegisterSale a AddToCart interactivo
        val cleanNorm = CresciDictionaryEngine.stripPolitePrefixes(norm)
        val preferCart = cleanNorm.startsWith("quiero ") || cleanNorm.startsWith("pon ") || cleanNorm.startsWith("agrega ") || _agentCart.value.isNotEmpty()
        val actions = rawActions.map { act ->
            if (act is AutomaticAction.RegisterSale && preferCart) {
                AutomaticAction.AddToCart(
                    product = act.product,
                    quantity = act.quantity,
                    unitPriceMinor = act.unitPriceMinor,
                    totalMinor = act.totalMinor,
                    matchedVia = act.matchedVia,
                    codeSnippet = "cresci.carrito.agregar(producto=\"${act.product.name}\", cant=${act.quantity})",
                    summaryTitle = "Agregar al Carrito",
                    summaryDetail = "${act.quantity}x ${act.product.name} • ${formatMoney(act.totalMinor, currencySymbol)}",
                )
            } else {
                act
            }
        }

        val steps = mutableListOf<AgentTraceStep>()
        steps += AgentTraceStep("planner.analizar()", "Descompuse la orden en ${actions.size} tarea(s) ejecutables.")

        val unrecognizedAction = actions.firstOrNull { it is AutomaticAction.Unrecognized } as? AutomaticAction.Unrecognized
        val hasUnrecognized = actions.all { it is AutomaticAction.Unrecognized }
        if (hasUnrecognized && unrecognizedAction != null) {
            steps += AgentTraceStep("tool.asistencia_contextual()", "Generando sugerencias inteligentes con el pulso actual del negocio.")
            val totals = transactionRepository.observeTotals(businessId).first()
            val criticalCount = products.count { !it.isArchived && it.stock <= it.minStock.coerceAtLeast(5) }
            val pulseLine = "Pulso rápido: Caja en ${formatMoney(totals.balance.amountMinor, currencySymbol)} · ${products.count { !it.isArchived }} productos ($criticalCount en stock bajo)."
            val fullText = "${unrecognizedAction.suggestedHint}\n\n$pulseLine"
            val spoken = "${unrecognizedAction.suggestedHint} Tu caja actual es de ${formatMoney(totals.balance.amountMinor, currencySymbol)}."
            appendMessage(
                AutomaticChatMessage(
                    isUser = false,
                    mode = AutomaticMode.AGENTIC,
                    text = fullText,
                    codeSnippet = "cresci.agent.sugerir(contexto=\"negocio\")",
                    agentSteps = steps,
                    spokenText = spoken,
                    actionChipLabel = "Asistencia Inteligente",
                    quickSuggestions = unrecognizedAction.quickSuggestions,
                )
            )
            speakIfEnabled(spoken, expectsReply = fromVoice && _autoListenAfterSpeech.value)
            return
        }

        if (actions.size == 1 && actions.first() is AutomaticAction.ConversationalReply) {
            val conv = actions.first() as AutomaticAction.ConversationalReply
            steps += AgentTraceStep("tool.conversacion()", "Respuesta natural con accesos rápidos")
            appendMessage(
                AutomaticChatMessage(
                    isUser = false,
                    mode = AutomaticMode.AGENTIC,
                    text = conv.replyText,
                    codeSnippet = conv.codeSnippet,
                    action = conv,
                    agentSteps = steps,
                    spokenText = conv.spokenText,
                    actionChipLabel = conv.summaryTitle,
                    quickSuggestions = conv.quickSuggestions,
                )
            )
            speakIfEnabled(conv.spokenText, expectsReply = conv.expectsFollowUp && fromVoice && _autoListenAfterSpeech.value)
            return
        }

        if (actions.size == 1 && actions.first() is AutomaticAction.NavigateToScreen) {
            val nav = actions.first() as AutomaticAction.NavigateToScreen
            steps += AgentTraceStep(nav.codeSnippet, "Abriendo interfaz solicitada automáticamente")
            val spoken = "Abriendo ${nav.destination.label}."
            appendMessage(
                AutomaticChatMessage(
                    isUser = false,
                    mode = AutomaticMode.AGENTIC,
                    text = nav.summaryDetail,
                    codeSnippet = nav.codeSnippet,
                    action = nav,
                    agentSteps = steps,
                    spokenText = spoken,
                    actionChipLabel = nav.summaryTitle,
                )
            )
            speakIfEnabled(spoken, expectsReply = false)
            _navigationEvents.tryEmit(nav.destination)
            return
        }

        // Manejar acciones de carrito o creación guiada primero si están presentes
        if (actions.size == 1) {
            when (val single = actions.first()) {
                is AutomaticAction.AddToCart,
                is AutomaticAction.RemoveFromCart,
                is AutomaticAction.CheckoutCart,
                is AutomaticAction.ClearCart -> {
                    executeCartAction(single, currencySymbol, fromVoice, steps)
                    return
                }
                is AutomaticAction.CreateProductDraft -> {
                    startGuidedProductCreation(single, currencySymbol, fromVoice, steps)
                    return
                }
                is AutomaticAction.RecordFiadoDraft -> {
                    startGuidedFiadoRecording(single, currencySymbol, fromVoice, steps)
                    return
                }
                else -> Unit
            }
        }

        val combinedNotes = mutableListOf<String>()
        val combinedSpokenNotes = mutableListOf<String>()
        val combinedSuggestions = mutableListOf<String>()
        var pendingFollowUp: PendingConversation? = null
        var lastWriteAction: AutomaticAction? = null

        for (rawAction in actions) {
            val action = if (rawAction is AutomaticAction.RecordFiado) {
                val resolved = resolveRecordFiadoIfNeeded(rawAction, customers, currencySymbol)
                if (resolved.isFailure) {
                    val errText = resolved.exceptionOrNull()?.message ?: "No se pudo resolver el cliente en Fiados"
                    steps += AgentTraceStep(rawAction.codeSnippet, errText)
                    combinedNotes += "• ${rawAction.summaryTitle}: $errText"
                    continue
                }
                resolved.getOrThrow()
            } else {
                rawAction
            }
            when {
                action is AutomaticAction.AddToCart ||
                    action is AutomaticAction.RemoveFromCart ||
                    action is AutomaticAction.CheckoutCart ||
                    action is AutomaticAction.ClearCart -> {
                    steps += AgentTraceStep(action.codeSnippet, "Actualizando carrito conversacional")
                    executeCartAction(action, currencySymbol, fromVoice = false, traceSteps = steps)
                }
                action is AutomaticAction.CreateProductDraft -> {
                    startGuidedProductCreation(action, currencySymbol, fromVoice, steps)
                    return
                }
                action is AutomaticAction.RecordFiadoDraft -> {
                    startGuidedFiadoRecording(action, currencySymbol, fromVoice, steps)
                    return
                }
                !action.requiresConfirmation -> {
                    steps += AgentTraceStep(action.codeSnippet, "Ejecutado en modo lectura")
                    val richRes = executeRichReadOnlyAction(action, currencySymbol)
                    combinedNotes += richRes.text
                    combinedSpokenNotes += richRes.spokenText
                    combinedSuggestions += richRes.quickSuggestions
                    if (richRes.followUpState != null) {
                        pendingFollowUp = richRes.followUpState
                    }
                }
                _autoExecute.value -> {
                    val res = executeWriteAction(action)
                    val okText = res.getOrElse { "Error: ${it.message}" }
                    steps += AgentTraceStep(action.codeSnippet, okText)
                    combinedNotes += "• ${action.summaryTitle}: $okText"
                    combinedSpokenNotes += okText
                }
                else -> {
                    steps += AgentTraceStep(action.codeSnippet, "Esperando aprobación para escribir en base local")
                    lastWriteAction = action
                }
            }
        }

        if (lastWriteAction == null && combinedNotes.isEmpty()) return

        val spokenText = if (lastWriteAction != null) {
            buildPendingSpokenPrompt(lastWriteAction)
        } else {
            combinedSpokenNotes.joinToString(". ")
        }

        val msg = AutomaticChatMessage(
            isUser = false,
            mode = AutomaticMode.AGENTIC,
            text = if (lastWriteAction != null) {
                val prefix = if (combinedNotes.isNotEmpty()) combinedNotes.joinToString("\n\n") + "\n\n" else ""
                "${prefix}${lastWriteAction.summaryTitle} — ${lastWriteAction.summaryDetail}"
            } else {
                combinedNotes.joinToString("\n\n").ifBlank { "Flujo agéntico completado." }
            },
            codeSnippet = actions.joinToString("\n") { it.codeSnippet },
            action = lastWriteAction,
            executionStatus = if (lastWriteAction != null) ActionExecutionStatus.PENDING else ActionExecutionStatus.NONE,
            agentSteps = steps,
            spokenText = spokenText,
            actionChipLabel = lastWriteAction?.summaryTitle ?: "Modo Agéntico",
            quickSuggestions = combinedSuggestions.distinct(),
        )
        appendMessage(msg)

        if (lastWriteAction != null) {
            _pendingConversation.value = PendingConversation.ConfirmingAction(msg.id)
            speakIfEnabled(spokenText, expectsReply = fromVoice && _autoListenAfterSpeech.value)
        } else {
            if (pendingFollowUp != null) {
                _pendingConversation.value = pendingFollowUp
            }
            val firstWrite = actions.firstOrNull { it.requiresConfirmation }
            val keepListening = fromVoice && _autoListenAfterSpeech.value
            val finalSpoken = if (_autoExecute.value && firstWrite != null) {
                buildPostWriteSpokenMessage(firstWrite, combinedNotes.joinToString(". "))
            } else if (keepListening && spokenText.isNotBlank() && !spokenText.trimEnd().endsWith("?")) {
                "$spokenText. ¿En qué más te puedo ayudar?"
            } else {
                spokenText
            }
            speakIfEnabled(finalSpoken, expectsReply = keepListening)
        }

        // Si hubo múltiples escrituras pendientes sin autoExecute, emitir las restantes como tarjetas confirmables
        if (!_autoExecute.value) {
            val extraWrites = actions.filter { it.requiresConfirmation && it != lastWriteAction }
            extraWrites.forEach { extra ->
                appendMessage(
                    AutomaticChatMessage(
                        isUser = false,
                        mode = AutomaticMode.AGENTIC,
                        text = "Siguiente acción encadenada:\n${extra.summaryTitle} — ${extra.summaryDetail}",
                        codeSnippet = extra.codeSnippet,
                        action = extra,
                        executionStatus = ActionExecutionStatus.PENDING,
                        actionChipLabel = extra.summaryTitle,
                    )
                )
            }
        }
    }

    private suspend fun emitWriteActionMessage(
        action: AutomaticAction,
        mode: AutomaticMode,
        currencySymbol: String,
        fromVoice: Boolean,
        agentSteps: List<AgentTraceStep>,
    ) {
        if (_autoExecute.value) {
            val execResult = executeWriteAction(action)
            val status = if (execResult.isSuccess) ActionExecutionStatus.EXECUTED else ActionExecutionStatus.ERROR
            val feedback = execResult.getOrElse { it.message ?: "Error al ejecutar" }
            val spoken = if (execResult.isSuccess) {
                _pendingConversation.value = PendingConversation.PostActionFollowUp(postActionKind(action))
                buildPostWriteSpokenMessage(action, feedback)
            } else {
                "No pude ejecutar la acción. $feedback"
            }
            appendMessage(
                AutomaticChatMessage(
                    isUser = false,
                    mode = mode,
                    text = "${action.summaryTitle}: ${action.summaryDetail}",
                    codeSnippet = action.codeSnippet,
                    action = action,
                    executionStatus = status,
                    executionFeedback = feedback,
                    agentSteps = agentSteps,
                    spokenText = spoken,
                    actionChipLabel = action.summaryTitle,
                )
            )
            speakIfEnabled(spoken, expectsReply = execResult.isSuccess && fromVoice)
        } else {
            val spokenPrompt = buildPendingSpokenPrompt(action)
            val msg = AutomaticChatMessage(
                isUser = false,
                mode = mode,
                text = "${action.summaryTitle} — ${action.summaryDetail}",
                codeSnippet = action.codeSnippet,
                action = action,
                executionStatus = ActionExecutionStatus.PENDING,
                agentSteps = agentSteps,
                spokenText = spokenPrompt,
                actionChipLabel = action.summaryTitle,
            )
            appendMessage(msg)
            _pendingConversation.value = PendingConversation.ConfirmingAction(msg.id)
            speakIfEnabled(spokenPrompt, expectsReply = fromVoice)
        }
    }

    private fun startGuidedProductCreation(
        draft: AutomaticAction.CreateProductDraft,
        currencySymbol: String,
        fromVoice: Boolean,
        steps: List<AgentTraceStep> = emptyList(),
    ) {
        val pending = PendingConversation.CreatingProduct(
            name = draft.name,
            unitPriceMinor = draft.unitPriceMinor,
            stock = draft.stock,
            unit = draft.unit,
            category = draft.category,
            costPriceMinor = draft.costPriceMinor,
        )
        _pendingConversation.value = pending

        val (visualStep, spokenQuestion) = when {
            draft.name.isNullOrBlank() ->
                "Nuevo producto • Paso 1: Nombre" to "Con gusto, crearemos un nuevo producto en tu inventario. ¿Cómo se llama el producto?"
            draft.unitPriceMinor == null ->
                "Producto: ${draft.name} • Paso 2: Precio" to "Anotado, ${draft.name}. ¿Qué precio de venta tendrá?"
            else -> {
                val priceStr = formatMoney(draft.unitPriceMinor, currencySymbol)
                "${draft.name} ($priceStr) • Paso 3: Stock" to "Perfecto, ${draft.name} a $priceStr. ¿Cuántas unidades iniciales vas a meter al inventario?"
            }
        }

        appendMessage(
            AutomaticChatMessage(
                isUser = false,
                mode = _mode.value,
                text = visualStep,
                codeSnippet = draft.codeSnippet,
                agentSteps = steps,
                spokenText = spokenQuestion,
                actionChipLabel = "Crear Producto",
            )
        )
        speakIfEnabled(spokenQuestion, expectsReply = fromVoice)
    }

    private suspend fun startGuidedFiadoRecording(
        draft: AutomaticAction.RecordFiadoDraft,
        currencySymbol: String,
        fromVoice: Boolean,
        steps: List<AgentTraceStep> = emptyList(),
    ) {
        val pending = PendingConversation.RecordingFiado(
            customerName = draft.customerName,
            matchedCustomer = draft.matchedCustomer,
            isPayment = draft.isPayment,
            amountMinor = draft.amountMinor,
            note = draft.note,
        )
        _pendingConversation.value = pending

        val matchedBalStr = draft.matchedCustomer?.let { cust ->
            val bal = receivableRepository.observeBalance(cust.id).first()
            if (bal.amountMinor > 0L) formatMoney(bal.amountMinor, currencySymbol) else null
        }

        val (visualStep, spokenQuestion) = when {
            draft.customerName.isNullOrBlank() -> {
                val tipoLabel = if (draft.isPayment) "un abono o pago" else "un registro en Fiados"
                "Fiados • Paso 1: Cliente" to "Con gusto, anotemos $tipoLabel. ¿Cómo se llama el cliente?"
            }
            draft.amountMinor == null -> {
                if (draft.isPayment && matchedBalStr != null) {
                    "Abono de ${draft.customerName} (Debe $matchedBalStr)" to
                        "${draft.customerName} tiene un saldo pendiente de $matchedBalStr. ¿Cuánto abonó o ya pagó toda su cuenta?"
                } else if (draft.isPayment) {
                    "Abono de ${draft.customerName} • Paso 2: Monto" to
                        "Anotado para ${draft.customerName}. ¿Qué monto abonó en $currencySymbol?"
                } else {
                    "Fiado a ${draft.customerName} • Paso 2: Monto" to
                        "Anotado para ${draft.customerName}. ¿Cuánto te quedó debiendo en $currencySymbol?"
                }
            }
            else -> {
                val moneyStr = formatMoney(draft.amountMinor, currencySymbol)
                "${draft.customerName} • $moneyStr" to "Listo para anotar $moneyStr para ${draft.customerName}."
            }
        }

        appendMessage(
            AutomaticChatMessage(
                isUser = false,
                mode = _mode.value,
                text = visualStep,
                codeSnippet = draft.codeSnippet,
                agentSteps = steps,
                spokenText = spokenQuestion,
                actionChipLabel = "Fiados",
            )
        )
        speakIfEnabled(spokenQuestion, expectsReply = fromVoice)
    }

    private suspend fun handleFiadoDraftStep(
        draft: PendingConversation.RecordingFiado,
        rawInput: String,
        customers: List<Customer>,
        currencySymbol: String,
        fromVoice: Boolean,
    ) {
        val norm = CresciDictionaryEngine.normalize(rawInput)
        val nextDraft = when {
            draft.customerName.isNullOrBlank() -> {
                val matched = CresciDictionaryEngine.findBestCustomer(norm, customers)
                val extracted = if (matched == null) {
                    CresciDictionaryEngine.extractFiadoCustomerName(rawInput).ifBlank {
                        rawInput
                            .replace(Regex("""^\s*(?:se\s+llama|es|a|de|para|cliente)\s+""", RegexOption.IGNORE_CASE), "")
                            .replace(Regex("""[,;:.!?"]+"""), " ")
                            .trim()
                            .split(Regex("""\s+"""))
                            .filter { it.isNotBlank() }
                            .take(3)
                            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                    }
                } else ""
                val resolvedName = matched?.name ?: extracted
                val maybeAmount = CresciDictionaryEngine.extractSinglePriceMinor(rawInput)
                draft.copy(
                    customerName = resolvedName.ifBlank { null },
                    matchedCustomer = matched ?: draft.matchedCustomer,
                    amountMinor = draft.amountMinor ?: maybeAmount,
                )
            }
            draft.amountMinor == null -> {
                if (draft.isPayment && CresciDictionaryEngine.isFullSettlementPhrase(norm)) {
                    val cust = draft.matchedCustomer ?: CresciDictionaryEngine.findBestCustomer(
                        CresciDictionaryEngine.normalize(draft.customerName),
                        customers,
                    )
                    val pendingBal = cust?.let { receivableRepository.observeBalance(it.id).first() }
                    if (cust == null || pendingBal == null || pendingBal.amountMinor <= 0L) {
                        _pendingConversation.value = null
                        val spoken = if (cust == null) {
                            "No encontré a ${draft.customerName} con saldo pendiente en Fiados."
                        } else {
                            "${cust.name} no tiene saldo pendiente por liquidar."
                        }
                        appendMessage(
                            AutomaticChatMessage(
                                isUser = false,
                                mode = _mode.value,
                                text = spoken,
                                spokenText = spoken,
                                actionChipLabel = "Fiados",
                            )
                        )
                        speakIfEnabled(spoken, expectsReply = false)
                        return
                    }
                    draft.copy(
                        matchedCustomer = cust,
                        customerName = cust.name,
                        amountMinor = pendingBal.amountMinor,
                        note = "Liquidación total de deuda (Cresci Automatic)",
                    )
                } else {
                    val amountMinor = CresciDictionaryEngine.extractSinglePriceMinor(rawInput)
                    if (amountMinor == null || amountMinor <= 0L) {
                        val spoken = "No logré captar el monto. Dime el monto en $currencySymbol, por ejemplo 600."
                        appendMessage(
                            AutomaticChatMessage(
                                isUser = false,
                                mode = _mode.value,
                                text = "Esperando monto de ${draft.customerName}",
                                spokenText = spoken,
                                actionChipLabel = "Monto pendiente",
                            )
                        )
                        speakIfEnabled(spoken, expectsReply = fromVoice)
                        return
                    }
                    draft.copy(amountMinor = amountMinor)
                }
            }
            else -> draft
        }

        if (nextDraft.customerName.isNullOrBlank()) {
            _pendingConversation.value = nextDraft
            val spoken = "¿A qué cliente le registramos este movimiento en Fiados?"
            appendMessage(
                AutomaticChatMessage(
                    isUser = false,
                    mode = _mode.value,
                    text = "Fiados • Paso 1: Nombre del cliente",
                    spokenText = spoken,
                    actionChipLabel = "Fiados",
                )
            )
            speakIfEnabled(spoken, expectsReply = fromVoice)
            return
        }

        if (nextDraft.amountMinor == null) {
            _pendingConversation.value = nextDraft
            val matchedBal = nextDraft.matchedCustomer?.let {
                receivableRepository.observeBalance(it.id).first()
            }?.takeIf { it.amountMinor > 0L }
            val spoken = if (nextDraft.isPayment && matchedBal != null) {
                "${nextDraft.customerName} debe ${formatMoney(matchedBal.amountMinor, currencySymbol)}. ¿Cuánto abonó o pagó todo?"
            } else if (nextDraft.isPayment) {
                "Anotado para ${nextDraft.customerName}. ¿Cuánto abonó?"
            } else {
                "Anotado para ${nextDraft.customerName}. ¿Cuánto te quedó debiendo en $currencySymbol?"
            }
            appendMessage(
                AutomaticChatMessage(
                    isUser = false,
                    mode = _mode.value,
                    text = "${nextDraft.customerName} • Paso 2: Monto",
                    spokenText = spoken,
                    actionChipLabel = nextDraft.customerName,
                )
            )
            speakIfEnabled(spoken, expectsReply = fromVoice)
            return
        }

        _pendingConversation.value = null
        val moneyStr = formatMoney(nextDraft.amountMinor, currencySymbol)
        val fn = if (nextDraft.isPayment) "abonar" else "cargar"
        val readyAction = AutomaticAction.RecordFiado(
            customerName = nextDraft.customerName,
            matchedCustomer = nextDraft.matchedCustomer,
            isPayment = nextDraft.isPayment,
            isFullSettlement = false,
            amountMinor = nextDraft.amountMinor,
            note = nextDraft.note.ifBlank {
                if (nextDraft.isPayment) "Abono vía Cresci Automatic" else "Fiado vía Cresci Automatic"
            },
            codeSnippet = "cresci.fiados.$fn(cliente=\"${nextDraft.customerName}\", monto=$moneyStr)",
            summaryTitle = if (nextDraft.isPayment) "Registrar Abono de Fiado" else "Registrar Fiado a Cliente",
            summaryDetail = "${nextDraft.customerName} • $moneyStr",
        )
        emitWriteActionMessage(readyAction, _mode.value, currencySymbol, fromVoice, emptyList())
    }

    private suspend fun resolveRecordFiadoIfNeeded(
        action: AutomaticAction.RecordFiado,
        customers: List<Customer>,
        currencySymbol: String,
    ): Result<AutomaticAction.RecordFiado> = runCatching {
        val normTarget = CresciDictionaryEngine.normalize(action.customerName)
        val resolvedCustomer = action.matchedCustomer
            ?: customers.firstOrNull { CresciDictionaryEngine.normalize(it.name) == normTarget }
            ?: CresciDictionaryEngine.findBestCustomer(normTarget, customers)

        if (!action.isFullSettlement) {
            if (resolvedCustomer != null && resolvedCustomer != action.matchedCustomer) {
                return@runCatching action.copy(
                    matchedCustomer = resolvedCustomer,
                    customerName = resolvedCustomer.name,
                )
            }
            return@runCatching action
        }

        require(resolvedCustomer != null) {
            "No encontré a \"${action.customerName}\" en tu lista de Fiados para liquidar su cuenta."
        }
        val currentBalance = receivableRepository.observeBalance(resolvedCustomer.id).first()
        require(currentBalance.amountMinor > 0L) {
            "${resolvedCustomer.name} ya se encuentra al día (saldo ${formatMoney(0L, currencySymbol)})."
        }
        val formattedBal = formatMoney(currentBalance.amountMinor, currencySymbol)
        action.copy(
            matchedCustomer = resolvedCustomer,
            customerName = resolvedCustomer.name,
            amountMinor = currentBalance.amountMinor,
            codeSnippet = "cresci.fiados.liquidar(cliente=\"${resolvedCustomer.name}\", monto=$formattedBal)",
            summaryTitle = "Liquidar Cuenta de Fiado",
            summaryDetail = "${resolvedCustomer.name} • Liquidación total ($formattedBal)",
        )
    }

    private suspend fun executeCartAction(
        action: AutomaticAction,
        currencySymbol: String,
        fromVoice: Boolean,
        traceSteps: List<AgentTraceStep> = emptyList(),
    ) {
        when (action) {
            is AutomaticAction.AddToCart -> {
                val latest = productRepository.observeAll(businessId).first()
                    .firstOrNull { it.id == action.product.id } ?: action.product
                val existingQty = _agentCart.value.firstOrNull { it.product.id == latest.id }?.quantity ?: 0
                val newQty = existingQty + action.quantity
                if (latest.stock < newQty) {
                    val err = "Solo quedan ${latest.stock} ${latest.unit} de ${latest.name} en inventario."
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = _mode.value,
                            text = err,
                            executionStatus = ActionExecutionStatus.ERROR,
                            executionFeedback = err,
                            spokenText = err,
                            actionChipLabel = "Stock insuficiente",
                        )
                    )
                    speakIfEnabled(err, expectsReply = fromVoice)
                    return
                }
                val updated = _agentCart.value.toMutableList()
                val idx = updated.indexOfFirst { it.product.id == latest.id }
                if (idx >= 0) {
                    updated[idx] = updated[idx].copy(quantity = newQty, unitPriceMinor = action.unitPriceMinor)
                } else {
                    updated += AgentCartItem(product = latest, quantity = action.quantity, unitPriceMinor = action.unitPriceMinor)
                }
                _agentCart.value = updated
                _pendingConversation.value = PendingConversation.CartActive

                val totalMinor = updated.sumOf { it.lineTotalMinor }
                val totalStr = formatMoney(totalMinor, currencySymbol)
                val spoken = "Ya he agregado ${action.quantity} ${latest.name} al carrito. Llevas ${updated.size} producto${if (updated.size == 1) "" else "s"} por $totalStr. ¿Deseas agregar otro producto al carrito, eliminar alguno o cobrar la venta?"

                appendMessage(
                    AutomaticChatMessage(
                        isUser = false,
                        mode = _mode.value,
                        text = "${action.quantity}x ${latest.name} al carrito • Total $totalStr",
                        codeSnippet = action.codeSnippet,
                        agentSteps = traceSteps,
                        spokenText = spoken,
                        actionChipLabel = "Carrito: ${updated.size} ($totalStr)",
                    )
                )
                speakIfEnabled(spoken, expectsReply = fromVoice)
            }

            is AutomaticAction.RemoveFromCart -> {
                val current = _agentCart.value
                if (current.isEmpty()) {
                    val spoken = "Tu carrito está vacío en este momento. ¿Qué producto deseas agregar?"
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = _mode.value,
                            text = "Carrito vacío.",
                            spokenText = spoken,
                            actionChipLabel = "Carrito vacío",
                        )
                    )
                    speakIfEnabled(spoken, expectsReply = fromVoice)
                    return
                }
                val target = when {
                    action.matchedProduct != null -> current.firstOrNull { it.product.id == action.matchedProduct.id }
                    action.productQuery.contains("ultimo") || action.productQuery.isBlank() -> current.lastOrNull()
                    else -> {
                        val q = CresciDictionaryEngine.normalize(action.productQuery)
                        current.firstOrNull { CresciDictionaryEngine.normalize(it.product.name).contains(q) } ?: current.lastOrNull()
                    }
                }
                if (target == null) {
                    val spoken = "No encontré ese producto en tu carrito. ¿Cuál producto deseas quitar?"
                    appendMessage(
                        AutomaticChatMessage(
                            isUser = false,
                            mode = _mode.value,
                            text = "Producto no está en el carrito.",
                            spokenText = spoken,
                        )
                    )
                    speakIfEnabled(spoken, expectsReply = fromVoice)
                    return
                }
                val removeQty = action.quantity
                val updated = if (removeQty != null && removeQty < target.quantity) {
                    current.map {
                        if (it.product.id == target.product.id) it.copy(quantity = it.quantity - removeQty) else it
                    }
                } else {
                    current.filterNot { it.product.id == target.product.id }
                }
                _agentCart.value = updated
                val totalMinor = updated.sumOf { it.lineTotalMinor }
                val totalStr = formatMoney(totalMinor, currencySymbol)
                val spoken = if (updated.isEmpty()) {
                    _pendingConversation.value = null
                    "Eliminé ${target.product.name} del carrito y quedó vacío. ¿Deseas agregar otro producto?"
                } else {
                    _pendingConversation.value = PendingConversation.CartActive
                    "Listo, quité ${target.product.name} del carrito. Te quedan ${updated.size} producto${if (updated.size == 1) "" else "s"} por $totalStr. ¿Deseas agregar otro o cobrar la venta?"
                }
                appendMessage(
                    AutomaticChatMessage(
                        isUser = false,
                        mode = _mode.value,
                        text = "Actualizado carrito (${updated.size} • $totalStr)",
                        codeSnippet = action.codeSnippet,
                        agentSteps = traceSteps,
                        spokenText = spoken,
                        actionChipLabel = "Carrito: ${updated.size}",
                    )
                )
                speakIfEnabled(spoken, expectsReply = fromVoice)
            }

            is AutomaticAction.CheckoutCart -> checkoutAgentCart()
            is AutomaticAction.ClearCart -> clearAgentCart()
            else -> Unit
        }
    }

    private fun buildPendingSpokenPrompt(action: AutomaticAction): String = when (action) {
        is AutomaticAction.CreateProduct ->
            "Tengo listo el producto nuevo ${action.summaryDetail}. ¿Confirmas que lo cree en tu inventario?"
        is AutomaticAction.AdjustStock ->
            if (action.movementType == StockMovementType.ENTRY) {
                "Listo para meter ${action.quantity} ${action.product.unit} de ${action.product.name} al inventario. ¿Confirmas el ingreso?"
            } else {
                "Listo para registrar merma de ${action.quantity} ${action.product.unit} en ${action.product.name}. ¿Confirmas?"
            }
        is AutomaticAction.RegisterSale ->
            "Preparé la venta de ${action.quantity} ${action.product.name}. ¿Confirmas el registro en caja?"
        is AutomaticAction.RecordCashMovement ->
            "Listo para guardar ${action.summaryDetail} en tu caja. ¿Confirmas?"
        is AutomaticAction.RecordFiado ->
            if (action.isPayment) {
                "Listo para registrar el abono de ${action.summaryDetail} con fecha de hoy. ¿Confirmas que lo aplique a su cuenta?"
            } else {
                val accountTag = if (action.matchedCustomer != null) "en su misma cuenta de Fiados" else "creando su cuenta en Fiados"
                "Listo para anotar ${action.summaryDetail} $accountTag con fecha de hoy. ¿Confirmas?"
            }
        else -> "${action.summaryTitle}. ¿Confirmas?"
    }

    private fun buildPostWriteSpokenMessage(action: AutomaticAction, feedback: String): String = when (action) {
        is AutomaticAction.CreateProduct ->
            "¡Listo! $feedback. ¿Deseas crear otro producto o meter más inventario?"
        is AutomaticAction.AdjustStock ->
            "¡Hecho! $feedback. ¿Deseas meter otro producto al inventario?"
        is AutomaticAction.RegisterSale ->
            "Venta completada. $feedback. ¿Deseas registrar otra venta o consultar la caja?"
        is AutomaticAction.RecordFiado ->
            "$feedback. ¿Deseas anotar otro movimiento en fiados?"
        else -> "$feedback. ¿Necesitas hacer algo más?"
    }

    private fun postActionKind(action: AutomaticAction): String = when (action) {
        is AutomaticAction.CreateProduct -> "product_created"
        is AutomaticAction.AdjustStock -> "stock_added"
        is AutomaticAction.RegisterSale -> "sale_done"
        is AutomaticAction.RecordFiado -> "fiado_recorded"
        else -> "general"
    }

    private fun speakIfEnabled(text: String, expectsReply: Boolean) {
        if (!_isTtsEnabled.value || text.isBlank()) return
        speechEngine.speak(text, expectsReply = expectsReply) { shouldListenNext ->
            if (shouldListenNext && _autoListenAfterSpeech.value && _activeVoiceSpokenText.value != null) {
                _voiceFollowUpTrigger.tryEmit(Unit)
            }
        }
    }

    private suspend fun executeReadOnlyAction(
        action: AutomaticAction,
        currencySymbol: String,
    ): String {
        return when (action) {
            is AutomaticAction.QueryCashSummary -> {
                val totals = transactionRepository.observeTotals(businessId).first()
                val txs = transactionRepository.observeAll(businessId).first()
                val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
                val todayTxs = txs.filter { it.date == today }
                val todayIncome = todayTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount.amountMinor }
                val todayExpense = todayTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount.amountMinor }
                buildString {
                    appendLine("Resumen de Caja:")
                    appendLine("• Hoy: +${formatMoney(todayIncome, currencySymbol)} ingresos | -${formatMoney(todayExpense, currencySymbol)} gastos (${todayTxs.size} mov.)")
                    appendLine("• Saldo total en caja: ${formatMoney(totals.balance.amountMinor, currencySymbol)}")
                    append("• Acumulado: ${formatMoney(totals.totalIncome.amountMinor, currencySymbol)} entradas / ${formatMoney(totals.totalExpense.amountMinor, currencySymbol)} salidas")
                }
            }
            is AutomaticAction.QueryLowStock -> {
                val active = productRepository.observeAll(businessId).first().filter { !it.isArchived }
                val critical = active.filter { it.stock <= it.minStock.coerceAtLeast(5) }.sortedBy { it.stock }
                if (critical.isEmpty()) {
                    "Tu inventario está saludable: todos los ${active.size} productos tienen stock suficiente."
                } else {
                    buildString {
                        appendLine("Productos con stock crítico (${critical.size}):")
                        critical.take(6).forEach { p ->
                            appendLine("• ${p.name}: quedan ${p.stock} ${p.unit} (mín. ${p.minStock.coerceAtLeast(5)})")
                        }
                        if (critical.size > 6) append("...y ${critical.size - 6} productos más.")
                    }.trim()
                }
            }
            is AutomaticAction.QueryReceivables -> {
                val customers = customerRepository.observeAll(businessId).first()
                if (customers.isEmpty()) {
                    "No tienes clientes registrados en Fiados todavía."
                } else {
                    val balances = customers.mapNotNull { c ->
                        val bal = receivableRepository.observeBalance(c.id).first()
                        if (bal.amountMinor > 0L) c to bal else null
                    }.sortedByDescending { it.second.amountMinor }

                    if (balances.isEmpty()) {
                        "¡Excelente! Ningún cliente tiene saldos pendientes por cobrar."
                    } else {
                        val totalPending = balances.sumOf { it.second.amountMinor }
                        buildString {
                            appendLine("Fiados pendientes (${balances.size} clientes • Total ${formatMoney(totalPending, currencySymbol)}):")
                            balances.take(6).forEach { (cust, bal) ->
                                appendLine("• ${cust.name}: ${formatMoney(bal.amountMinor, currencySymbol)}")
                            }
                        }.trim()
                    }
                }
            }
            is AutomaticAction.QueryCustomerFiadoHistory -> {
                val customers = customerRepository.observeAll(businessId).first()
                val normTarget = CresciDictionaryEngine.normalize(action.customerName)
                val customer = action.matchedCustomer
                    ?: customers.firstOrNull { CresciDictionaryEngine.normalize(it.name) == normTarget }
                    ?: CresciDictionaryEngine.findBestCustomer(normTarget, customers)

                if (customer == null) {
                    "No encontré a \"${action.customerName}\" en tu directorio de Fiados."
                } else {
                    val entries = receivableRepository.observeEntries(customer.id).first()
                    val balance = receivableRepository.observeBalance(customer.id).first()
                    val lastPayment = entries.firstOrNull { it.type == ReceivableType.PAYMENT }
                    val lastCharge = entries.firstOrNull { it.type == ReceivableType.CHARGE }

                    buildString {
                        if (balance.amountMinor > 0L) {
                            appendLine("Estado de ${customer.name}: debe ${formatMoney(balance.amountMinor, currencySymbol)}.")
                        } else {
                            appendLine("Estado de ${customer.name}: cuenta al día (${formatMoney(0L, currencySymbol)}).")
                        }
                        lastPayment?.let {
                            appendLine("• Último pago/abono: ${formatMoney(it.amount.amountMinor, currencySymbol)} el ${formatDateDisplay(it.date)}")
                        }
                        lastCharge?.let {
                            appendLine("• Último fiado: ${formatMoney(it.amount.amountMinor, currencySymbol)} el ${formatDateDisplay(it.date)}")
                        }
                        if (entries.isNotEmpty()) {
                            appendLine("Movimientos recientes:")
                            entries.take(5).forEach { e ->
                                val tag = if (e.type == ReceivableType.PAYMENT) "Abono -" else "Cargo +"
                                val notePart = if (e.note.isNotBlank()) " (${e.note})" else ""
                                appendLine("• ${formatDateDisplay(e.date)} • $tag ${formatMoney(e.amount.amountMinor, currencySymbol)}$notePart")
                            }
                        } else {
                            append("Sin movimientos registrados aún.")
                        }
                    }.trim()
                }
            }
            is AutomaticAction.QuerySuppliers -> {
                val suppliers: List<Supplier> = supplierRepository.observeAll(businessId).first()
                if (suppliers.isEmpty()) {
                    "No hay proveedores registrados aún. Puedes agregarlos desde Servicios → Proveedores."
                } else {
                    val withOrders = suppliers.filter { it.pendingOrderAmountMinor > 0L }
                    val pendingTotal = withOrders.sumOf { it.pendingOrderAmountMinor }
                    buildString {
                        appendLine("Proveedores registrados: ${suppliers.size}")
                        if (withOrders.isNotEmpty()) {
                            appendLine("Pedidos por pagar/recibir (${withOrders.size} • ${formatMoney(pendingTotal, currencySymbol)}):")
                            withOrders.take(5).forEach { s ->
                                appendLine("• ${s.name}: ${formatMoney(s.pendingOrderAmountMinor, currencySymbol)} (${s.pendingOrderNote.ifBlank { "Pedido" }})")
                            }
                        } else {
                            append("Sin pedidos pendientes por liquidar.")
                        }
                    }.trim()
                }
            }
            is AutomaticAction.QueryForecastAndAudit -> buildAuditReport(currencySymbol)
            is AutomaticAction.QuerySalesStats -> buildSalesStatsReport(action, currencySymbol)
            is AutomaticAction.QueryInventorySummary -> buildInventorySummaryReport(action, currencySymbol)
            is AutomaticAction.QueryExpensesAndProfit -> buildExpensesAndProfitReport(action.todayOnly, currencySymbol)
            is AutomaticAction.ConversationalReply -> action.replyText
            is AutomaticAction.DictionaryHelp -> buildString {
                appendLine("Ejemplos compatibles con Cresci Automatic:")
                appendLine("• Ventas e inventario: \"¿Cuántos productos he vendido hoy?\", \"Total de productos vendidos por todo\", \"Stock bajo\"")
                appendLine("• Crear producto: \"Crear producto Café precio 45 stock 10\"  o  \"/crear Café 45 10\"")
                appendLine("• Meter inventario: \"Meter 12 panes al inventario\"  o  \"Entraron 12 panes\"")
                appendLine("• Carrito por voz: \"Agrega 2 cocas al carrito\", \"Quita coca\", \"Cobrar\"")
                appendLine("• Ventas rápidas: \"Vendi 3 cocas\"  o  \"/venta coca 3\"")
                appendLine("• Gastos / Ingresos: \"Gaste 200 en luz\", \"¿Cuánto gasté hoy?\", \"¿Cuánto gané?\"")
                append("• Fiados y auditoría: \"Fiado 150 a Juan\", \"¿Quién me debe?\", \"Auditoría 360°\"")
            }
            is AutomaticAction.Unrecognized -> action.suggestedHint
            else -> ""
        }
    }

    private data class ReadOnlyQueryResult(
        val text: String,
        val spokenText: String = text,
        val quickSuggestions: List<String> = emptyList(),
        val followUpState: PendingConversation? = null,
    )

    private data class SalesDayBreakdown(
        val totalMoneyMinor: Long,
        val totalUnits: Int,
        val productCounts: Map<String, Int>,
        val directIncomeNotes: List<Pair<String, Long>>,
    )

    private suspend fun executeRichReadOnlyAction(
        action: AutomaticAction,
        currencySymbol: String,
    ): ReadOnlyQueryResult = when (action) {
        is AutomaticAction.QuerySalesStats -> buildSalesStatsRichReport(action, currencySymbol)
        else -> {
            val plain = executeReadOnlyAction(action, currencySymbol)
            ReadOnlyQueryResult(text = plain)
        }
    }

    private fun computeSalesDayBreakdown(
        targetDate: LocalDate,
        saleMovements: List<StockMovement>,
        txs: List<Transaction>,
        tz: TimeZone,
    ): SalesDayBreakdown {
        fun movementDate(m: StockMovement): LocalDate =
            Instant.fromEpochMilliseconds(m.createdAtEpochMs).toLocalDateTime(tz).date

        val dayMoves = saleMovements.filter { movementDate(it) == targetDate }
        val dayIncomes = txs.filter { it.date == targetDate && it.type == TransactionType.INCOME }

        val productCounts = linkedMapOf<String, Int>()
        dayMoves.forEach { mov ->
            val qty = abs(mov.quantityDelta)
            if (qty > 0) {
                productCounts[mov.productName] = (productCounts[mov.productName] ?: 0) + qty
            }
        }

        // Extraer productos vendidos desde VentaProductosScreen ("Venta: Producto (x2), ...")
        val itemPattern = Regex("""([^,:]+?)\s*\(x(\d+)\)""")
        val directNotes = mutableListOf<Pair<String, Long>>()

        dayIncomes.forEach { tx ->
            val note = tx.note.trim()
            val isAiDuplicate = note.startsWith("Venta IA:", ignoreCase = true) ||
                note.startsWith("Venta Carrito IA:", ignoreCase = true)
            if (!isAiDuplicate) {
                val isItemizedVenta = note.startsWith("Venta:", ignoreCase = true) ||
                    note.startsWith("Factura ", ignoreCase = true)
                val body = note.substringAfter(":", "").trim()
                val parsedItems = if (isItemizedVenta && body.isNotBlank()) {
                    itemPattern.findAll(body).toList()
                } else {
                    emptyList()
                }
                if (parsedItems.isNotEmpty()) {
                    parsedItems.forEach { m ->
                        val name = m.groupValues[1].trim()
                        val qty = m.groupValues[2].toIntOrNull() ?: 0
                        if (name.isNotBlank() && qty > 0) {
                            productCounts[name] = (productCounts[name] ?: 0) + qty
                        }
                    }
                } else if (tx.amount.amountMinor > 0L) {
                    directNotes += note.ifBlank { "Venta / cobro en Caja" } to tx.amount.amountMinor
                }
            }
        }

        val cajaIncomeMinor = dayIncomes.sumOf { it.amount.amountMinor }
        val nonAiMovsMinor = dayMoves
            .filterNot { it.reason.contains("Cresci Automatic", ignoreCase = true) }
            .sumOf { abs(it.quantityDelta).toLong() * it.unitPriceMinor }
        val totalMoneyMinor = cajaIncomeMinor + nonAiMovsMinor
        val totalUnits = productCounts.values.sum()

        return SalesDayBreakdown(
            totalMoneyMinor = totalMoneyMinor,
            totalUnits = totalUnits,
            productCounts = productCounts,
            directIncomeNotes = directNotes,
        )
    }

    private suspend fun buildSalesStatsRichReport(
        query: AutomaticAction.QuerySalesStats,
        currencySymbol: String,
    ): ReadOnlyQueryResult {
        val tz = TimeZone.currentSystemDefault()
        val today = Clock.System.now().toLocalDateTime(tz).date
        val movements = stockMovementRepository.observeAll(businessId).first()
        val saleMovements = movements.filter { it.type == StockMovementType.SALE }
        val txs = transactionRepository.observeAll(businessId).first()

        fun movementDate(m: StockMovement): LocalDate =
            Instant.fromEpochMilliseconds(m.createdAtEpochMs).toLocalDateTime(tz).date

        return when (query.scope) {
            SalesQueryScope.TODAY,
            SalesQueryScope.BY_DATE -> {
                val targetDate = query.targetDate ?: today
                val isToday = targetDate == today
                val dateLabel = if (isToday) "hoy (${formatDateDisplay(targetDate)})" else "el ${formatDateDisplay(targetDate)}"
                val breakdown = computeSalesDayBreakdown(targetDate, saleMovements, txs, tz)

                if (breakdown.totalMoneyMinor == 0L && breakdown.totalUnits == 0) {
                    val emptyMsg = if (isToday) {
                        "Hoy (${formatDateDisplay(targetDate)}) aún no registras ventas (${formatMoney(0L, currencySymbol)})."
                    } else {
                        "El día ${formatDateDisplay(targetDate)} no tiene ventas registradas (${formatMoney(0L, currencySymbol)})."
                    }
                    return ReadOnlyQueryResult(
                        text = emptyMsg,
                        spokenText = emptyMsg,
                        quickSuggestions = listOf("Total histórico", "Resumen de caja", "Agrega 2 cocas al carrito"),
                    )
                }

                val totalMoneyStr = formatMoney(breakdown.totalMoneyMinor, currencySymbol)
                if (!query.showProductDetails) {
                    // Pregunta de monto total ("ventas totales de hoy", "cuánto vendimos hoy / el 29/11/26")
                    val text = buildString {
                        append("Total vendido $dateLabel: $totalMoneyStr")
                        if (breakdown.totalUnits > 0) {
                            append(" (${breakdown.totalUnits} producto${if (breakdown.totalUnits == 1) "" else "s"}).")
                        } else {
                            append(".")
                        }
                        if (breakdown.productCounts.isNotEmpty() || breakdown.directIncomeNotes.isNotEmpty()) {
                            append("\n\n¿Quieres saber qué productos fueron los que vendimos ${if (isToday) "hoy" else "ese día"}?")
                        }
                    }
                    val spoken = buildString {
                        append(if (isToday) "Hoy vendimos un total de $totalMoneyStr." else "El ${formatDateDisplay(targetDate)} vendimos un total de $totalMoneyStr.")
                        if (breakdown.productCounts.isNotEmpty() || breakdown.directIncomeNotes.isNotEmpty()) {
                            append(" ¿Quieres saber qué productos fueron los que vendimos ${if (isToday) "hoy" else "ese día"}?")
                        }
                    }
                    val hasDetails = breakdown.productCounts.isNotEmpty() || breakdown.directIncomeNotes.isNotEmpty()
                    return ReadOnlyQueryResult(
                        text = text,
                        spokenText = spoken,
                        quickSuggestions = if (hasDetails) {
                            listOf("Sí, qué productos vendimos", "Total histórico", "Resumen de caja")
                        } else {
                            listOf("Total histórico", "Resumen de caja")
                        },
                        followUpState = if (hasDetails) PendingConversation.SalesProductsFollowUp(targetDate) else null,
                    )
                } else {
                    // Pregunta con detalle de productos ("el día 29/11/26 qué vendimos", "qué productos vendimos hoy")
                    val ranked = breakdown.productCounts.entries.sortedByDescending { it.value }
                    val text = buildString {
                        appendLine("Ventas $dateLabel • Total $totalMoneyStr (${breakdown.totalUnits} uds):")
                        ranked.take(10).forEach { (name, qty) ->
                            appendLine("• $name: $qty unidad${if (qty == 1) "" else "es"}")
                        }
                        if (ranked.size > 10) {
                            appendLine("...y ${ranked.size - 10} productos más.")
                        }
                        breakdown.directIncomeNotes.take(4).forEach { (note, amt) ->
                            appendLine("• $note: ${formatMoney(amt, currencySymbol)}")
                        }
                    }.trim()
                    val spokenItems = ranked.take(5).joinToString(", ") { "${it.value} ${it.key}" }
                    val spoken = if (spokenItems.isNotBlank()) {
                        "${if (isToday) "Hoy" else "El ${formatDateDisplay(targetDate)}"} vendimos un total de $totalMoneyStr: $spokenItems."
                    } else {
                        "${if (isToday) "Hoy" else "El ${formatDateDisplay(targetDate)}"} registramos $totalMoneyStr en caja."
                    }
                    return ReadOnlyQueryResult(
                        text = text,
                        spokenText = spoken,
                        quickSuggestions = listOf("Total histórico", "Producto más vendido", "Stock bajo"),
                    )
                }
            }

            SalesQueryScope.ALL_TIME -> {
                val allIncomeTxs = txs.filter { it.type == TransactionType.INCOME }
                val totalCajaIncomeMinor = allIncomeTxs.sumOf { it.amount.amountMinor }
                val nonAiMovsMinor = saleMovements
                    .filterNot { it.reason.contains("Cresci Automatic", ignoreCase = true) }
                    .sumOf { abs(it.quantityDelta).toLong() * it.unitPriceMinor }
                val totalMoneyMinor = totalCajaIncomeMinor + nonAiMovsMinor
                val allTimeUnits = saleMovements.sumOf { abs(it.quantityDelta) }
                val todayBreakdown = computeSalesDayBreakdown(today, saleMovements, txs, tz)

                val text = if (totalMoneyMinor == 0L && allTimeUnits == 0) {
                    "Aún no hay ventas registradas en tu historial."
                } else {
                    val byProduct = saleMovements
                        .groupBy { it.productName }
                        .mapValues { (_, list) -> list.sumOf { abs(it.quantityDelta) } }
                        .entries
                        .sortedByDescending { it.value }
                    buildString {
                        appendLine("Total acumulado vendido por todo: ${formatMoney(totalMoneyMinor, currencySymbol)} ($allTimeUnits unidades en inventario).")
                        appendLine("• Hoy (${formatDateDisplay(today)}): ${formatMoney(todayBreakdown.totalMoneyMinor, currencySymbol)} (${todayBreakdown.totalUnits} uds)")
                        if (byProduct.isNotEmpty()) {
                            appendLine("Top productos vendidos:")
                            byProduct.take(5).forEach { (name, qty) ->
                                appendLine("• $name: $qty uds")
                            }
                        }
                    }.trim()
                }
                return ReadOnlyQueryResult(
                    text = text,
                    spokenText = "En total por todo llevas ${formatMoney(totalMoneyMinor, currencySymbol)} vendidos, con $allTimeUnits unidades registradas.",
                    quickSuggestions = listOf("Ventas totales de hoy", "¿Qué productos vendimos hoy?", "Producto más vendido"),
                )
            }

            SalesQueryScope.TOP_PRODUCTS -> {
                val text = if (saleMovements.isEmpty()) {
                    "Aún no tengo suficientes ventas registradas para calcular los productos más vendidos."
                } else {
                    val ranked = saleMovements
                        .groupBy { it.productName }
                        .map { (name, list) ->
                            val qty = list.sumOf { abs(it.quantityDelta) }
                            val rev = list.sumOf { abs(it.quantityDelta).toLong() * it.unitPriceMinor }
                            Triple(name, qty, rev)
                        }
                        .sortedByDescending { it.second }
                    buildString {
                        appendLine("Productos más vendidos (${ranked.size} en catálogo con salida):")
                        ranked.take(5).forEachIndexed { idx, (name, qty, rev) ->
                            appendLine("${idx + 1}. $name: $qty uds (${formatMoney(rev, currencySymbol)})")
                        }
                    }.trim()
                }
                return ReadOnlyQueryResult(text = text)
            }

            SalesQueryScope.BY_PRODUCT -> {
                val prod = query.matchedProduct
                val text = if (prod == null) {
                    "No encontré ese producto en tu inventario."
                } else {
                    val prodSales = saleMovements.filter {
                        it.productId == prod.id || it.productName.equals(prod.name, ignoreCase = true)
                    }
                    val prodToday = prodSales.filter { movementDate(it) == today }.sumOf { abs(it.quantityDelta) }
                    val prodTotal = prodSales.sumOf { abs(it.quantityDelta) }
                    val prodRev = prodSales.sumOf { abs(it.quantityDelta).toLong() * it.unitPriceMinor }
                    "De ${prod.name} has vendido $prodToday hoy y $prodTotal unidades en total (${formatMoney(prodRev, currencySymbol)}). Actualmente quedan ${prod.stock} ${prod.unit} en inventario."
                }
                return ReadOnlyQueryResult(text = text)
            }
        }
    }

    private suspend fun buildSalesStatsReport(
        query: AutomaticAction.QuerySalesStats,
        currencySymbol: String,
    ): String = buildSalesStatsRichReport(query, currencySymbol).text

    private suspend fun buildInventorySummaryReport(
        query: AutomaticAction.QueryInventorySummary,
        currencySymbol: String,
    ): String {
        val active = productRepository.observeAll(businessId).first().filter { !it.isArchived }
        val prod = query.matchedProduct
        if (prod != null) {
            val latest = active.firstOrNull { it.id == prod.id } ?: prod
            val isLow = latest.stock <= latest.minStock.coerceAtLeast(5)
            val statusTag = if (latest.stock <= 0) "AGOTADO" else if (isLow) "Stock bajo" else "Stock saludable"
            return buildString {
                appendLine("${latest.name} (${latest.category}):")
                appendLine("• Existencias actuales: ${latest.stock} ${latest.unit} ($statusTag)")
                appendLine("• Precio de venta: ${formatMoney(latest.unitPrice.amountMinor, currencySymbol)}")
                if (latest.costPrice.amountMinor > 0L) {
                    append("• Costo registrado: ${formatMoney(latest.costPrice.amountMinor, currencySymbol)}")
                }
            }.trim()
        }

        if (active.isEmpty()) {
            return "Tu inventario está vacío todavía. Puedes decirme \"Quiero crear un producto\" para registrar el primero."
        }
        val totalUnits = active.sumOf { it.stock.coerceAtLeast(0) }
        val totalRetailValue = active.sumOf { it.stock.coerceAtLeast(0).toLong() * it.unitPrice.amountMinor }
        val sortedProducts = active.sortedBy { it.name.lowercase() }
        val lowStock = sortedProducts.filter { it.stock <= it.minStock.coerceAtLeast(5) }

        return buildString {
            appendLine("Tienes ${active.size} productos activos en tu catálogo ($totalUnits unidades • valor ${formatMoney(totalRetailValue, currencySymbol)}):")
            sortedProducts.take(12).forEach { p ->
                val lowTag = when {
                    p.stock <= 0 -> " • AGOTADO"
                    p.stock <= p.minStock.coerceAtLeast(5) -> " • stock bajo"
                    else -> ""
                }
                appendLine("• ${p.name}: ${p.stock} ${p.unit} (${formatMoney(p.unitPrice.amountMinor, currencySymbol)})$lowTag")
            }
            if (sortedProducts.size > 12) {
                appendLine("...y ${sortedProducts.size - 12} productos más en tu catálogo.")
            }
            if (lowStock.isNotEmpty()) {
                append("Con stock bajo (${lowStock.size}): ${lowStock.take(4).joinToString(", ") { it.name }}.")
            } else {
                append("Todos tienen stock saludable.")
            }
        }.trim()
    }

    private suspend fun buildExpensesAndProfitReport(
        todayOnly: Boolean,
        currencySymbol: String,
    ): String {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val txs = transactionRepository.observeAll(businessId).first()
        val totals = transactionRepository.observeTotals(businessId).first()

        val todayTxs = txs.filter { it.date == today }
        val todayIn = todayTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount.amountMinor }
        val todayOut = todayTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount.amountMinor }
        val todayNet = todayIn - todayOut

        return if (todayOnly) {
            buildString {
                appendLine("Balance de hoy:")
                appendLine("• Ingresos de hoy: ${formatMoney(todayIn, currencySymbol)}")
                appendLine("• Gastos de hoy: ${formatMoney(todayOut, currencySymbol)}")
                append("• Ganancia neta del día: ${formatMoney(todayNet, currencySymbol)}")
            }.trim()
        } else {
            buildString {
                appendLine("Gastos y Ganancias:")
                appendLine("• Hoy: +${formatMoney(todayIn, currencySymbol)} ingresos | -${formatMoney(todayOut, currencySymbol)} gastos (neto ${formatMoney(todayNet, currencySymbol)})")
                append("• Acumulado total: +${formatMoney(totals.totalIncome.amountMinor, currencySymbol)} ingresos | -${formatMoney(totals.totalExpense.amountMinor, currencySymbol)} gastos | Saldo ${formatMoney(totals.balance.amountMinor, currencySymbol)}")
            }.trim()
        }
    }

    private suspend fun buildAuditReport(currencySymbol: String): String {
        val totals = transactionRepository.observeTotals(businessId).first()
        val txs = transactionRepository.observeAll(businessId).first()
        val products = productRepository.observeAll(businessId).first().filter { !it.isArchived }
        val critical = products.filter { it.stock <= it.minStock.coerceAtLeast(5) }.sortedBy { it.stock }
        val customers = customerRepository.observeAll(businessId).first()
        val pendingFiados = customers.sumOf { receivableRepository.observeBalance(it.id).first().amountMinor }
        val suppliers = supplierRepository.observeAll(businessId).first()
        val pendingOrders = suppliers.sumOf { it.pendingOrderAmountMinor }

        val incomeTxs = txs.filter { it.type == TransactionType.INCOME }
        val avgTicketMinor = if (incomeTxs.isNotEmpty()) {
            incomeTxs.sumOf { it.amount.amountMinor } / incomeTxs.size
        } else 0L
        val projectedWeeklyMinor = avgTicketMinor * 12L

        return buildString {
            appendLine("Diagnóstico Operativo Cresci Automatic:")
            appendLine("• Saldo en Caja: ${formatMoney(totals.balance.amountMinor, currencySymbol)} (${txs.size} movimientos)")
            appendLine("• Proyección semanal estimada: ${formatMoney(projectedWeeklyMinor, currencySymbol)} (ticket prom. ${formatMoney(avgTicketMinor, currencySymbol)})")
            appendLine("• Inventario: ${products.size} activos | ${critical.size} en stock crítico")
            if (critical.isNotEmpty()) {
                val topRestock = critical.take(3).joinToString(", ") { "${it.name} (${it.stock} ${it.unit})" }
                appendLine("• Prioridad de abastecimiento: $topRestock")
            }
            appendLine("• Fiados por cobrar: ${formatMoney(pendingFiados, currencySymbol)}")
            append("• Pedidos a proveedores: ${formatMoney(pendingOrders, currencySymbol)}")
        }.trim()
    }

    private suspend fun executeWriteAction(action: AutomaticAction): Result<String> = runCatching {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val symbol = CurrencyConfig.currentCurrency.symbol

        when (action) {
            is AutomaticAction.RegisterSale -> {
                val latest = productRepository.observeAll(businessId).first()
                    .firstOrNull { it.id == action.product.id } ?: action.product
                require(latest.stock >= action.quantity) {
                    "Stock insuficiente de ${latest.name} (disponible: ${latest.stock} ${latest.unit})"
                }
                productRepository.decrementStock(latest.id, action.quantity)
                stockMovementRepository.recordMovement(
                    StockMovement(
                        id = UuidV7.generate(),
                        businessId = businessId,
                        productId = latest.id,
                        productName = latest.name,
                        type = StockMovementType.SALE,
                        quantityDelta = -action.quantity,
                        unitCostMinor = latest.costPrice.amountMinor,
                        unitPriceMinor = action.unitPriceMinor,
                        reason = "Venta vía Cresci Automatic",
                    )
                )
                transactionRepository.save(
                    Transaction(
                        id = UuidV7.generate(),
                        businessId = businessId,
                        type = TransactionType.INCOME,
                        amount = Money(action.totalMinor),
                        date = today,
                        note = "Venta IA: ${latest.name} (x${action.quantity})",
                    )
                )
                "Venta registrada en Caja e Inventario (${action.quantity}x ${latest.name} • ${formatMoney(action.totalMinor, symbol)})"
            }

            is AutomaticAction.RecordCashMovement -> {
                require(action.amountMinor > 0L) { "El monto debe ser mayor a cero" }
                transactionRepository.save(
                    Transaction(
                        id = UuidV7.generate(),
                        businessId = businessId,
                        type = action.type,
                        amount = Money(action.amountMinor),
                        date = today,
                        note = action.note,
                    )
                )
                val tipo = if (action.type == TransactionType.INCOME) "Ingreso" else "Gasto"
                "$tipo guardado en Caja (${formatMoney(action.amountMinor, symbol)})"
            }

            is AutomaticAction.AdjustStock -> {
                val delta = if (action.movementType == StockMovementType.ADJUSTMENT) {
                    -action.quantity
                } else {
                    action.quantity
                }
                val latest = productRepository.observeAll(businessId).first()
                    .firstOrNull { it.id == action.product.id } ?: action.product
                if (delta < 0) {
                    require(latest.stock + delta >= 0) {
                        "No puedes restar ${action.quantity} porque solo hay ${latest.stock} en stock"
                    }
                }
                productRepository.adjustStock(latest.id, delta)
                stockMovementRepository.recordMovement(
                    StockMovement(
                        id = UuidV7.generate(),
                        businessId = businessId,
                        productId = latest.id,
                        productName = latest.name,
                        type = action.movementType,
                        quantityDelta = delta,
                        unitCostMinor = latest.costPrice.amountMinor,
                        unitPriceMinor = latest.unitPrice.amountMinor,
                        reason = action.reason,
                    )
                )
                "Stock actualizado: ${latest.name} ahora tiene ${latest.stock + delta} ${latest.unit}"
            }

            is AutomaticAction.CreateProduct -> {
                require(action.name.isNotBlank()) { "El nombre del producto es obligatorio" }
                require(action.unitPriceMinor > 0L) { "El precio debe ser mayor a cero" }
                val newProduct = InventoryProduct(
                    id = UuidV7.generate(),
                    businessId = businessId,
                    name = action.name,
                    category = action.category,
                    stock = action.stock.coerceAtLeast(0),
                    minStock = 5,
                    costPrice = Money(action.costPriceMinor),
                    unitPrice = Money(action.unitPriceMinor),
                    unit = action.unit,
                    createdAtEpochMs = System.currentTimeMillis(),
                )
                productRepository.saveProduct(newProduct)
                if (action.stock > 0) {
                    stockMovementRepository.recordMovement(
                        StockMovement(
                            id = UuidV7.generate(),
                            businessId = businessId,
                            productId = newProduct.id,
                            productName = newProduct.name,
                            type = StockMovementType.ENTRY,
                            quantityDelta = action.stock,
                            unitCostMinor = action.costPriceMinor,
                            unitPriceMinor = action.unitPriceMinor,
                            reason = "Producto nuevo vía Cresci Automatic",
                        )
                    )
                }
                "Producto \"${action.name}\" creado en inventario con ${action.stock} ${action.unit} a ${formatMoney(action.unitPriceMinor, symbol)}"
            }

            is AutomaticAction.RecordFiado -> {
                val resolvedAction = resolveRecordFiadoIfNeeded(
                    action = action,
                    customers = customerRepository.observeAll(businessId).first(),
                    currencySymbol = symbol,
                ).getOrThrow()

                require(resolvedAction.amountMinor > 0L) { "El monto debe ser mayor a cero" }

                val latestCustomers = customerRepository.observeAll(businessId).first()
                val normTarget = CresciDictionaryEngine.normalize(resolvedAction.customerName)
                var customer = resolvedAction.matchedCustomer
                    ?: latestCustomers.firstOrNull { CresciDictionaryEngine.normalize(it.name) == normTarget }
                    ?: CresciDictionaryEngine.findBestCustomer(normTarget, latestCustomers)
                val wasExistingAccount = customer != null

                if (customer == null) {
                    require(!resolvedAction.isPayment) {
                        "No encontré al cliente \"${resolvedAction.customerName}\" en Fiados para registrar un abono."
                    }
                    val newCustomer = Customer(
                        id = UuidV7.generate(),
                        businessId = businessId,
                        name = resolvedAction.customerName,
                        phone = "",
                    )
                    customerRepository.save(newCustomer)
                    customer = newCustomer
                }

                receivableRepository.save(
                    ReceivableEntry(
                        id = UuidV7.generate(),
                        customerId = customer.id,
                        type = if (resolvedAction.isPayment) ReceivableType.PAYMENT else ReceivableType.CHARGE,
                        amount = Money(resolvedAction.amountMinor),
                        date = today,
                        note = resolvedAction.note.ifBlank {
                            if (resolvedAction.isPayment) "Abono vía Cresci Automatic" else "Fiado vía Cresci Automatic"
                        },
                    )
                )

                val newBalance = receivableRepository.observeBalance(customer.id).first()
                val dateLabel = formatDateDisplay(today)
                val amountLabel = formatMoney(resolvedAction.amountMinor, symbol)
                val balanceLabel = formatMoney(newBalance.amountMinor, symbol)

                when {
                    resolvedAction.isPayment && newBalance.amountMinor <= 0L ->
                        "Abono de $amountLabel registrado para ${customer.name} el $dateLabel. ¡Su cuenta quedó al día ($balanceLabel)!"
                    resolvedAction.isPayment ->
                        "Abono de $amountLabel registrado en la cuenta de ${customer.name} el $dateLabel. Saldo restante: $balanceLabel"
                    wasExistingAccount ->
                        "Nuevo cargo de $amountLabel sumado a la misma cuenta de ${customer.name} el $dateLabel. Saldo total pendiente: $balanceLabel"
                    else ->
                        "Cliente ${customer.name} creado en Fiados con cargo de $amountLabel el $dateLabel"
                }
            }

            else -> "Acción completada"
        }
    }

    private fun appendMessage(message: AutomaticChatMessage) {
        _messages.update { it + message }
    }

    private fun formatDateDisplay(date: LocalDate): String {
        val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("es-HN"))
        return java.time.LocalDate.of(date.year, date.monthNumber, date.dayOfMonth).format(formatter)
    }

    private fun formatMoney(minor: Long, symbol: String): String =
        "$symbol ${String.format(Locale.US, "%,.2f", minor / 100.0)}"
}
