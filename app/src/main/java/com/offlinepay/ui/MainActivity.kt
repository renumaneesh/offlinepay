package com.offlinepay.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import com.offlinepay.data.local.entity.TransactionEntity
import com.offlinepay.data.local.entity.PayeeType
import com.offlinepay.util.DialerHelper
import com.offlinepay.util.PaymentNotificationHelper
import java.math.BigDecimal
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
import com.offlinepay.util.UssdMmiBuilder
import kotlinx.coroutines.launch

sealed class Screen {
    object Scan : Screen()
    data class Confirm(val target: PaymentTarget) : Screen()
    object Loading : Screen()
    data class PendingUssd(val tx: TransactionEntity) : Screen() {
        val target: PaymentTarget = if (tx.payeeType == PayeeType.UPI_ID)
            PaymentTarget.UpiId(tx.originalIdentifier, tx.payeeName, BigDecimal.valueOf(tx.amount), tx.note)
        else PaymentTarget.MobileNumber(tx.originalIdentifier, tx.payeeName, BigDecimal.valueOf(tx.amount), tx.note)
        val plan = UssdMmiBuilder.buildPlan(target, tx.amount)
    }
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

    private var pendingId: Long = 0

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("pendingId", pendingId)
        super.onSaveInstanceState(outState)
    }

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
                    var currentScreen by remember { mutableStateOf<Screen>(Screen.Loading) }
                    androidx.compose.runtime.SideEffect {
                        if (currentScreen != Screen.Loading) pendingId = (currentScreen as? Screen.PendingUssd)?.tx?.id ?: 0
                    }
                    val coroutineScope = rememberCoroutineScope()

                    var busy by remember { mutableStateOf(false) }
                    var repeatPayment by remember { mutableStateOf<(() -> Unit)?>(null) }
                    val context = this@MainActivity

                    fun runPaymentAction(action: suspend () -> Unit) {
                        if (busy) return
                        busy = true
                        coroutineScope.launch {
                            try {
                                action()
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Toast.makeText(context, "Check payment history before retrying.", Toast.LENGTH_LONG).show()
                            } finally {
                                busy = false
                            }
                        }
                    }

                    LaunchedEffect(Unit) {
                        val id = savedInstanceState?.getLong("pendingId")
                        val tx = if (id == null) repository.latestPending()
                            else repository.getTransactionById(id)?.takeIf { it.pending }
                        currentScreen = if (tx == null) Screen.Scan else Screen.PendingUssd(tx)
                    }

                    fun begin(target: PaymentTarget, trusted: Boolean, risk: RiskAssessment, repeat: Boolean) {
                        runPaymentAction {
                            if (currentScreen !is Screen.Confirm) return@runPaymentAction
                            val tx = repository.beginPayment(target, risk, trusted, repeat)
                            if (tx == null) {
                                repeatPayment = { begin(target, trusted, risk, true) }
                            } else {
                                val pending = Screen.PendingUssd(tx)
                                currentScreen = pending
                                if (!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
                                    return@runPaymentAction
                                }
                                DialerHelper.copyToClipboard(context, "OfflinePay payee", pending.plan.clipboardText)
                                if (DialerHelper.launchUssdCall(context, pending.plan.dialerUri)) {
                                    PaymentNotificationHelper.showPaymentGuide(context, pending.plan,
                                        tx.payeeName ?: tx.originalIdentifier, tx.amount)
                                }
                            }
                        }
                    }

                    repeatPayment?.let { proceed ->
                        AlertDialog(
                            onDismissRequest = { repeatPayment = null },
                            title = { Text("Possible duplicate payment") },
                            text = { Text("You have a pending payment or recorded this amount for this recipient in the last 10 minutes. Check your bank activity before paying again.") },
                            confirmButton = { TextButton(onClick = { repeatPayment = null; proceed() }) { Text("Pay again") } },
                            dismissButton = { TextButton(onClick = { repeatPayment = null; currentScreen = Screen.History }) { Text("Review history") } }
                        )
                    }

                    fun checkLater(id: Long) {
                        runPaymentAction {
                            repository.deferPayment(id)
                            PaymentNotificationHelper.clearNotification(context)
                            currentScreen = Screen.Scan
                        }
                    }

                    BackHandler(currentScreen != Screen.Scan) {
                        val pending = currentScreen as? Screen.PendingUssd
                        if (pending != null) {
                            checkLater(pending.tx.id)
                            return@BackHandler
                        }
                        if (!busy) {
                            PaymentNotificationHelper.clearNotification(context)
                            currentScreen = Screen.Scan
                        }
                    }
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
                            Screen.Loading -> Unit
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
                                    onProceedToPay = { target, trusted, risk ->
                                        begin(target, trusted, risk, false)
                                    },
                                    onCancel = {
                                        currentScreen = Screen.Scan
                                    }
                                )
                            }
                            is Screen.PendingUssd -> {
                                fun finishAttempt(paid: Boolean) {
                                    if (currentScreen != screen) return
                                    runPaymentAction {
                                        val tx = screen.tx
                                        val resolved = repository.resolvePayment(tx.id, paid)
                                        PaymentNotificationHelper.clearNotification(context)
                                        currentScreen = if (resolved && paid) {
                                            Screen.Success(tx.id, screen.target, tx.amount, tx.timestamp)
                                        } else Screen.History
                                    }
                                }
                                UssdPendingScreen(
                                    target = screen.target,
                                    amount = screen.tx.amount,
                                    plan = screen.plan,
                                    onPaymentCompleted = { finishAttempt(true) },
                                    onPaymentCancelled = { finishAttempt(false) },
                                    onCheckLater = { checkLater(screen.tx.id) }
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
                                    onReview = { currentScreen = Screen.PendingUssd(it) },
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
