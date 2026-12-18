package com.offlinepay.di

import android.content.Context
import com.offlinepay.data.local.AppDatabase
import com.offlinepay.data.local.UserPreferencesRepository
import com.offlinepay.data.repository.PaymentRepositoryImpl
import com.offlinepay.domain.repository.PaymentRepository

interface AppContainer {
    val paymentRepository: PaymentRepository
    val userPreferencesRepository: UserPreferencesRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {

    private val database: AppDatabase by lazy {
        AppDatabase.getInstance(context)
    }

    override val paymentRepository: PaymentRepository by lazy {
        PaymentRepositoryImpl(
            database = database,
            transactionDao = database.transactionDao(),
            payeeDao = database.payeeDao()
        )
    }

    override val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(context.applicationContext)
    }
}
