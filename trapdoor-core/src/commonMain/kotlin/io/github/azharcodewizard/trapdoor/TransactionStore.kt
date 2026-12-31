package io.github.azharcodewizard.trapdoor

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update

interface TransactionStore {
    val transactions: StateFlow<List<HttpTransaction>>

    fun allocateTransactionId(): Long
    fun recordTransaction(transaction: HttpTransaction)
    fun findTransaction(id: Long): HttpTransaction?
    fun deleteTransaction(id: Long)
    fun clearTransactions()
}

class DefaultTransactionStore(
    private val maxTransactions: Int
) : TransactionStore {
    private val nextId = MutableStateFlow(1L)

    private val _transactions = MutableStateFlow<List<HttpTransaction>>(emptyList())
    override val transactions: StateFlow<List<HttpTransaction>> = _transactions.asStateFlow()

    override fun allocateTransactionId(): Long = nextId.getAndUpdate { it + 1L }

    override fun recordTransaction(transaction: HttpTransaction) {
        _transactions.update { current ->
            val updated = listOf(transaction) + current
            if (updated.size <= maxTransactions) updated else updated.take(maxTransactions)
        }
    }

    override fun findTransaction(id: Long): HttpTransaction? =
        _transactions.value.firstOrNull { it.id == id }

    override fun deleteTransaction(id: Long) {
        _transactions.update { current -> current.filterNot { it.id == id } }
    }

    override fun clearTransactions() {
        _transactions.value = emptyList()
    }
}
