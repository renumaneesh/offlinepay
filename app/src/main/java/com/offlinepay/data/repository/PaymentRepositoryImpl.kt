package com.offlinepay.data.repository

import com.offlinepay.data.local.dao.PayeeDao
import com.offlinepay.data.local.dao.TransactionDao
import com.offlinepay.data.local.entity.PayeeEntity
import com.offlinepay.data.local.entity.TransactionEntity
import com.offlinepay.domain.model.PaymentTarget
import com.offlinepay.domain.repository.PayeeMetrics
import com.offlinepay.domain.repository.PaymentRepository
import com.offlinepay.util.PayeeNormalizer
import androidx.room.withTransaction
import com.offlinepay.data.local.AppDatabase
import com.offlinepay.domain.model.RiskAssessment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class PaymentRepositoryImpl(
    private val database: AppDatabase,
    private val transactionDao: TransactionDao,
    private val payeeDao: PayeeDao
) : PaymentRepository {

    override fun getAllTransactions(): Flow<List<TransactionEntity>> {
        return transactionDao.getAllTransactions()
    }

    override suspend fun latestPending() = transactionDao.latestPending()

    override suspend fun beginPayment(
        target: PaymentTarget,
        risk: RiskAssessment,
        trusted: Boolean,
        allowDuplicate: Boolean
    ): TransactionEntity? = database.withTransaction {
        val norm = PayeeNormalizer.normalize(target)
        val amount = requireNotNull(target.amount).toDouble()
        val now = System.currentTimeMillis()
        if (!allowDuplicate && transactionDao.hasDuplicate(norm.payeeId, amount, now - 10 * 60_000L)) {
            return@withTransaction null
        }
        val tx = TransactionEntity(
            payeeId = norm.payeeId, payeeType = norm.payeeType,
            payeeName = norm.displayName, originalIdentifier = norm.originalIdentifier,
            amount = amount, note = target.note, timestamp = now,
            riskScore = risk.riskScore, riskLevel = risk.riskLevel, riskReasons = risk.reasons,
            handoffMode = if (target is PaymentTarget.UpiId) "USSD UPI (*99*1*3#)" else "USSD Mobile (*99*1*1#)",
            userConfirmed = false, pending = true, trustOnConfirmation = trusted
        )
        tx.copy(id = transactionDao.insertTransaction(tx))
    }

    override suspend fun deferPayment(id: Long) = transactionDao.defer(id)

    override suspend fun resolvePayment(id: Long, paid: Boolean): Boolean = database.withTransaction {
        if (transactionDao.resolve(id, paid, if (paid) System.currentTimeMillis() else null) != 1) return@withTransaction false
        if (paid) {
            val tx = requireNotNull(transactionDao.getTransactionById(id))
            payeeDao.recordPayeeInteraction(tx.payeeId, tx.payeeType, tx.payeeName,
                tx.timestamp, tx.trustOnConfirmation)
        }
        true
    }

    override suspend fun getPayeeMetrics(target: PaymentTarget): PayeeMetrics = withContext(Dispatchers.IO) {
        val norm = PayeeNormalizer.normalize(target)
        val now = System.currentTimeMillis()
        val oneHourAgo = now - (60 * 60 * 1000)
        val twentyFourHoursAgo = now - (24 * 60 * 60 * 1000)

        val payee = payeeDao.getPayee(norm.payeeId)
        val isNew = (payee == null || payee.txnCount == 0)
        val isTrusted = payee?.isTrusted ?: false
        val payeeTxnCount = payee?.txnCount ?: 0

        val avgAmount = transactionDao.getAverageAmount()
        val txns1h = transactionDao.getTransactionCountSince(oneHourAgo)
        val txns24h = transactionDao.getTransactionCountSince(twentyFourHoursAgo)

        PayeeMetrics(
            isNewPayee = isNew,
            userAverageAmount = avgAmount,
            txnsLast1Hour = txns1h,
            txnsLast24Hours = txns24h,
            payeeTxnCount = payeeTxnCount,
            isTrusted = isTrusted
        )
    }

    override suspend fun setPayeeTrusted(target: PaymentTarget, isTrusted: Boolean) = withContext(Dispatchers.IO) {
        val norm = PayeeNormalizer.normalize(target)
        payeeDao.setTrusted(norm.payeeId, isTrusted)
    }

    override suspend fun getPayee(payeeId: String): PayeeEntity? = withContext(Dispatchers.IO) {
        payeeDao.getPayee(payeeId)
    }

    override suspend fun updateTransactionRefId(id: Long, refId: String) = withContext(Dispatchers.IO) {
        transactionDao.updateRefId(id, refId)
    }

    override suspend fun getTransactionById(id: Long): TransactionEntity? = withContext(Dispatchers.IO) {
        transactionDao.getTransactionById(id)
    }

    override suspend fun clearHistory() = database.withTransaction {
        transactionDao.clearAll()
        payeeDao.clearAll()
    }
}
