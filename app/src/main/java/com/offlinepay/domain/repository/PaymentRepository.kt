package com.offlinepay.domain.repository

import com.offlinepay.data.local.entity.PayeeEntity
import com.offlinepay.data.local.entity.TransactionEntity
import com.offlinepay.domain.model.PaymentTarget
import kotlinx.coroutines.flow.Flow

data class PayeeMetrics(
    val isNewPayee: Boolean,
    val userAverageAmount: Double?,
    val txnsLast1Hour: Int,
    val txnsLast24Hours: Int,
    val payeeTxnCount: Int,
    val isTrusted: Boolean
)

interface PaymentRepository {
    fun getAllTransactions(): Flow<List<TransactionEntity>>
    suspend fun latestPending(): TransactionEntity?
    suspend fun beginPayment(
        target: PaymentTarget,
        risk: com.offlinepay.domain.model.RiskAssessment,
        trusted: Boolean,
        allowDuplicate: Boolean
    ): TransactionEntity?
    suspend fun deferPayment(id: Long)
    suspend fun resolvePayment(id: Long, paid: Boolean): Boolean
    suspend fun updateTransactionRefId(id: Long, refId: String)
    suspend fun getTransactionById(id: Long): TransactionEntity?
    suspend fun getPayeeMetrics(target: PaymentTarget): PayeeMetrics
    suspend fun setPayeeTrusted(target: PaymentTarget, isTrusted: Boolean)
    suspend fun getPayee(payeeId: String): PayeeEntity?
    suspend fun clearHistory()
}
