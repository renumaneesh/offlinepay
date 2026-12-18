package com.offlinepay.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlinepay.R
import com.offlinepay.ui.theme.DarkSurface
import com.offlinepay.ui.theme.RiskHigh
import com.offlinepay.ui.theme.RiskHighContainer
import com.offlinepay.ui.theme.RiskLow
import com.offlinepay.ui.theme.RiskLowContainer
import com.offlinepay.ui.theme.RiskMedium
import com.offlinepay.ui.theme.RiskMediumContainer
import com.offlinepay.ui.theme.TextSecondary

enum class DisplayRiskLevel {
    LOW,
    MEDIUM,
    HIGH
}

@Composable
fun RiskBanner(
    riskLevel: DisplayRiskLevel = DisplayRiskLevel.LOW,
    reasons: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    val (statusColor, containerColor, labelRes, icon) = when (riskLevel) {
        DisplayRiskLevel.LOW -> Quad(
            RiskLow,
            RiskLowContainer,
            R.string.risk_level_low,
            Icons.Default.Shield
        )
        DisplayRiskLevel.MEDIUM -> Quad(
            RiskMedium,
            RiskMediumContainer,
            R.string.risk_level_medium,
            Icons.Default.Warning
        )
        DisplayRiskLevel.HIGH -> Quad(
            RiskHigh,
            RiskHighContainer,
            R.string.risk_level_high,
            Icons.Default.Warning
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = DarkSurface
    ) {
        Column(
            modifier = Modifier
                .background(containerColor.copy(alpha = 0.25f))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, null, tint = statusColor, modifier = Modifier.size(20.dp))
                Text(stringResource(labelRes), color = statusColor, fontWeight = FontWeight.SemiBold)
            }

            // Explanatory Reason or Safe Status
            if (reasons.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (reason in reasons) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (riskLevel == DisplayRiskLevel.LOW) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(top = 2.dp)
                            )
                            Text(
                                text = reason,
                                color = TextSecondary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(id = R.string.risk_banner_safe_desc),
                        color = TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
