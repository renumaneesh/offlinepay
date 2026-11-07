package com.offlinepay.ui.settings

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlinepay.R
import com.offlinepay.data.local.SimPreference
import com.offlinepay.data.local.UserPreferences
import com.offlinepay.data.local.UserPreferencesRepository
import com.offlinepay.data.local.entity.TransactionEntity
import com.offlinepay.domain.repository.PaymentRepository
import com.offlinepay.ui.theme.AccentCyan
import com.offlinepay.ui.theme.DarkBackground
import com.offlinepay.ui.theme.DarkSurface
import com.offlinepay.ui.theme.DarkSurfaceBorder
import com.offlinepay.ui.theme.DarkSurfaceElevated
import com.offlinepay.ui.theme.PrimaryBlue
import com.offlinepay.ui.theme.RiskHigh
import com.offlinepay.ui.theme.RiskLow
import com.offlinepay.ui.theme.TextMuted
import com.offlinepay.ui.theme.TextPrimary
import com.offlinepay.ui.theme.TextSecondary
import com.offlinepay.util.AccessibilityUtils
import com.offlinepay.util.LocaleHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    preferencesRepository: UserPreferencesRepository,
    paymentRepository: PaymentRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val preferences by preferencesRepository.userPreferencesFlow.collectAsState(
        initial = UserPreferences()
    )
    val transactions by paymentRepository.getAllTransactions().collectAsState(initial = emptyList())

    var showClearDataDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .size(44.dp)
                    .background(DarkSurface, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = stringResource(id = R.string.settings_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(id = R.string.settings_subtitle),
                    fontSize = 12.sp,
                    color = AccentCyan
                )
            }
        }

        // Scrollable Settings Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // 1. Language Preference Card
            SettingsCard(
                title = stringResource(id = R.string.language_section_title),
                icon = Icons.Default.Language
            ) {
                val languages = listOf(
                    "SYSTEM" to stringResource(id = R.string.language_system),
                    "en" to stringResource(id = R.string.language_en),
                    "hi" to stringResource(id = R.string.language_hi),
                    "te" to stringResource(id = R.string.language_te)
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((code, label) in languages) {
                        val isSelected = preferences.languageCode == code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) AccentCyan.copy(alpha = 0.12f) else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    coroutineScope.launch {
                                        preferencesRepository.setLanguage(code)
                                        LocaleHelper.applyLocale(context, code)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) AccentCyan else TextPrimary
                            )

                            Icon(
                                imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSelected) AccentCyan else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 2. Preferred Bank SIM Card Card
            SettingsCard(
                title = stringResource(id = R.string.sim_section_title),
                icon = Icons.Default.PhoneAndroid
            ) {
                Text(
                    text = stringResource(id = R.string.sim_section_desc),
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                val simOptions = listOf(
                    SimPreference.ALWAYS_ASK to stringResource(id = R.string.sim_always_ask),
                    SimPreference.SIM_1 to stringResource(id = R.string.sim_1),
                    SimPreference.SIM_2 to stringResource(id = R.string.sim_2)
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((sim, label) in simOptions) {
                        val isSelected = preferences.preferredSim == sim
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) AccentCyan.copy(alpha = 0.12f) else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    coroutineScope.launch {
                                        preferencesRepository.setPreferredSim(sim)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) AccentCyan else TextPrimary
                            )

                            Icon(
                                imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSelected) AccentCyan else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 2b. USSD Auto-Fill Assistant Card
            val isAutoFillActive = AccessibilityUtils.isAutoFillServiceEnabled(context)
            SettingsCard(
                title = stringResource(id = R.string.autofill_section_title),
                icon = Icons.Default.Bolt
            ) {
                Text(
                    text = stringResource(id = R.string.autofill_section_desc),
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 16.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Status",
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(if (isAutoFillActive) RiskLow else TextMuted, CircleShape)
                        )
                        Text(
                            text = if (isAutoFillActive) {
                                stringResource(id = R.string.autofill_status_active)
                            } else {
                                stringResource(id = R.string.autofill_status_disabled)
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isAutoFillActive) RiskLow else TextMuted
                        )
                    }
                }

                Button(
                    onClick = { AccessibilityUtils.openAccessibilitySettings(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = DarkBackground
                    )
                ) {
                    Text(
                        text = stringResource(id = R.string.autofill_enable_button),
                        color = DarkBackground,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = DarkBackground.copy(alpha = 0.5f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.autofill_restricted_tip),
                            fontSize = 11.sp,
                            color = TextMuted,
                            lineHeight = 15.sp
                        )
                        Text(
                            text = stringResource(id = R.string.autofill_app_info_button),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBlue,
                            modifier = Modifier.clickable {
                                AccessibilityUtils.openAppDetailsSettings(context)
                            }
                        )
                    }
                }
            }

            // 3. Offline Data & Privacy Card
            SettingsCard(
                title = stringResource(id = R.string.data_section_title),
                icon = Icons.Default.Lock
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(id = R.string.total_transactions_count),
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = "${transactions.size} records",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentCyan
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Export CSV Button
                Button(
                    onClick = {
                        if (transactions.isEmpty()) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.export_history_empty),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            exportTransactionsToCsv(context, transactions)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.export_history_button),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Clear Data Button
                OutlinedButton(
                    onClick = { showClearDataDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RiskHigh),
                    border = androidx.compose.foundation.BorderStroke(1.dp, RiskHigh.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        tint = RiskHigh,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.clear_data_button),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 4. Offline USSD Banking FAQ
            SettingsCard(
                title = stringResource(id = R.string.faq_section_title),
                icon = Icons.AutoMirrored.Filled.HelpOutline
            ) {
                val faqs = listOf(
                    stringResource(id = R.string.faq_q1) to stringResource(id = R.string.faq_a1),
                    stringResource(id = R.string.faq_q2) to stringResource(id = R.string.faq_a2),
                    stringResource(id = R.string.faq_q3) to stringResource(id = R.string.faq_a3),
                    stringResource(id = R.string.faq_q4) to stringResource(id = R.string.faq_a4)
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for ((q, a) in faqs) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "• $q",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentCyan
                            )
                            Text(
                                text = a,
                                fontSize = 12.sp,
                                color = TextSecondary,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // 5. Zero-Internet Security Audit Badge
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = DarkSurface,
                border = androidx.compose.foundation.BorderStroke(1.2.dp, RiskLow.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .background(RiskLow.copy(alpha = 0.1f))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(RiskLow.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = RiskLow,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column {
                            Text(
                                text = stringResource(id = R.string.security_badge_title),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "OfflinePay v1.0 • Standalone Utility",
                                fontSize = 11.sp,
                                color = RiskLow,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Text(
                        text = stringResource(id = R.string.security_badge_desc),
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Clear Data Confirmation Dialog
    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = {
                Text(
                    text = stringResource(id = R.string.clear_history_confirm_title),
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(id = R.string.clear_history_confirm_desc),
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDataDialog = false
                        coroutineScope.launch {
                            paymentRepository.clearHistory()
                            Toast.makeText(context, "All offline records cleared", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RiskHigh)
                ) {
                    Text(text = stringResource(id = R.string.clear_history_confirm_btn))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearDataDialog = false }) {
                    Text(text = stringResource(id = R.string.cancel_payment), color = TextSecondary)
                }
            },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = DarkSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(AccentCyan.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            content()
        }
    }
}

private fun exportTransactionsToCsv(context: Context, transactions: List<TransactionEntity>) {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    val csvBuilder = StringBuilder()
    csvBuilder.appendLine("Transaction ID,Payee Name,Identifier,Payee Type,Amount (INR),Risk Level,Handoff Mode,Date Time,Note")

    for (tx in transactions) {
        val dateStr = sdf.format(Date(tx.timestamp))
        val cleanNote = tx.note?.replace("\"", "\"\"") ?: ""
        val cleanName = (tx.payeeName ?: "Unknown").replace("\"", "\"\"")
        val line = listOf(
            tx.id.toString(),
            "\"$cleanName\"",
            "\"${tx.payeeId}\"",
            tx.payeeType.name,
            tx.amount.toString(),
            tx.riskLevel.name,
            "\"${tx.handoffMode}\"",
            "\"$dateStr\"",
            "\"$cleanNote\""
        ).joinToString(",")
        csvBuilder.appendLine(line)
    }

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "OfflinePay Payment Records Export")
        putExtra(Intent.EXTRA_TEXT, csvBuilder.toString())
    }
    context.startActivity(Intent.createChooser(sendIntent, "Export Payment Records"))
}

