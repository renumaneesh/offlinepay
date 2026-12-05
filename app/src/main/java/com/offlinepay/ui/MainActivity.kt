package com.offlinepay.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.offlinepay.OfflinePayApplication
import com.offlinepay.domain.model.PaymentTarget
import com.offlinepay.domain.model.RiskAssessment
import com.offlinepay.ui.confirm.ConfirmationScreen
import com.offlinepay.ui.confirm.UssdPendingScreen
import com.offlinepay.ui.history.HistoryScreen
import com.offlinepay.ui.scan.ScanScreen
import com.offlinepay.ui.settings.SettingsScreen
import com.offlinepay.ui.success.PaymentSuccessScreen
import com.offlinepay.ui.theme.OfflinePayTheme
import com.offlinepay.util.LocaleHelper
import com.offlinepay.util.UssdExecutionPlan
import com.offlinepay.util.UssdMmiBuilder
import kotlinx.coroutines.launch

sealed class Screen {
    object Scan : Screen()
    data class Confirm(val target: PaymentTarget) : Screen()
    data class PendingUssd(
        val target: PaymentTarget,
        val amount: Double,
        val isTrusted: Boolean,
        val riskAssessment: RiskAssessment,
        val handoffMode: String,
        val plan: UssdExecutionPlan
    ) : Screen()
    object History : Screen()
    object Settings : Screen()
    data class Success(
        val transactionId: Long,
        val target: PaymentTarget,
        val amount: Double,
        val timestamp: Long
    ) : Screen()
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as OfflinePayApplication).container
        val repository = container.paymentRepository
        val preferencesRepository = container.userPreferencesRepository

        lifecycleScope.launch {
            preferencesRepository.userPreferencesFlow.collect { prefs ->
                LocaleHelper.applyLocale(this@MainActivity, prefs.languageCode)
            }
        }

        setContent {
            OfflinePayTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var currentScreen by remember { mutableStateOf<Screen>(Screen.Scan) }
                    val coroutineScope = rememberCoroutineScope()

                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            if (targetState is Screen.Confirm ||
                                targetState is Screen.PendingUssd ||
                                targetState is Screen.Success ||
                                targetState is Screen.History ||
                                targetState is Screen.Settings
                            ) {
                                (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                                    slideOutHorizontally { width -> -width } + fadeOut()
                                )
                            } else {
                                (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                                    slideOutHorizontally { width -> width } + fadeOut()
                                )
                            }
                        },
                        label = "screen_navigation"
                    ) { screen ->
                        when (screen) {
                            is Screen.Scan -> {
                                ScanScreen(
                                    onPaymentTargetResolved = { scanned ->
                                        currentScreen = Screen.Confirm(scanned)
                                    },
                                    onNavigateToHistory = {
                                        currentScreen = Screen.History
                                    },
                                    onNavigateToSettings = {
                                        currentScreen = Screen.Settings
                                    }
                                )
                            }
                            is Screen.Confirm -> {
                                ConfirmationScreen(
                                    target = screen.target,
                                    repository = repository,
                                    onProceedToPay = { confirmedTarget, isTrusted, riskAssessment ->
                                        val amt = confirmedTarget.amount?.toDouble() ?: 0.0
                                        val handoffMode = when (confirmedTarget) {
                                            is PaymentTarget.MobileNumber -> if (confirmedTarget.number.startsWith("99")) {
                                                "USSD Mobile (*99*1*1#)"
                                            } else {
                                                "Direct MMI (*99*1*1#)"
                                            }
                                            is PaymentTarget.UpiId -> "USSD UPI (*99*1*3#)"
                                        }
                                        val plan = UssdMmiBuilder.buildPlan(confirmedTarget, amt, confirmedTarget.note)

                                        currentScreen = Screen.PendingUssd(
                                            target = confirmedTarget,
                                            amount = amt,
                                            isTrusted = isTrusted,
                                            riskAssessment = riskAssessment,
                                            handoffMode = handoffMode,
                                            plan = plan
                                        )
                                    },
                                    onCancel = {
                                        currentScreen = Screen.Scan
                                    }
                                )
                            }
                            is Screen.PendingUssd -> {
                                UssdPendingScreen(
                                    target = screen.target,
                                    amount = screen.amount,
                                    plan = screen.plan,
                                    onPaymentCompleted = {
                                        coroutineScope.launch {
                                            val now = System.currentTimeMillis()
                                            val insertedId = repository.recordTransaction(
                                                target = screen.target,
                                                amount = screen.amount,
                                                riskScore = screen.riskAssessment.riskScore,
                                                riskLevel = screen.riskAssessment.riskLevel,
                                                riskReasons = screen.riskAssessment.reasons,
                                                handoffMode = screen.handoffMode,
                                                userConfirmed = true,
                                                isTrusted = screen.isTrusted,
                                                timestamp = now
                                            )

                                            currentScreen = Screen.Success(
                                                transactionId = insertedId,
                                                target = screen.target,
                                                amount = screen.amount,
                                                timestamp = now
                                            )
                                        }
                                    },
                                    onPaymentCancelled = {
                                        currentScreen = Screen.Confirm(screen.target)
                                    }
                                )
                            }
                            is Screen.Success -> {
                                PaymentSuccessScreen(
                                    transactionId = screen.transactionId,
                                    target = screen.target,
                                    amount = screen.amount,
                                    timestamp = screen.timestamp,
                                    repository = repository,
                                    onDone = {
                                        currentScreen = Screen.Scan
                                    }
                                )
                            }
                            is Screen.History -> {
                                HistoryScreen(
                                    repository = repository,
                                    onNavigateBack = {
                                        currentScreen = Screen.Scan
                                    }
                                )
                            }
                            is Screen.Settings -> {
                                SettingsScreen(
                                    preferencesRepository = preferencesRepository,
                                    paymentRepository = repository,
                                    onNavigateBack = {
                                        currentScreen = Screen.Scan
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
