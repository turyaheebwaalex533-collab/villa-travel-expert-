package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AgencyInfo
import com.example.ui.theme.VillaDeepBlue
import com.example.ui.theme.VillaEmerald
import com.example.ui.theme.VillaEmeraldContainer
import com.example.ui.theme.VillaHorizonGold
import com.example.ui.theme.VillaNavy
import com.example.ui.theme.VillaSkyContainer
import com.example.ui.theme.VillaWhatsAppGreen
import com.example.util.formatUgx
import com.example.util.openWhatsApp
import kotlin.math.pow
import kotlin.math.roundToLong

data class LoanEstimate(
  val principalUgx: Long,
  val months: Int,
  val monthlyRatePercent: Double,
  val monthlyRepaymentUgx: Long,
  val totalRepaymentUgx: Long,
  val totalInterestUgx: Long,
  val approxMonthlyUsd: Long,
)

fun calculateLoanEstimate(
  principalUgx: Long,
  months: Int,
  monthlyRatePercent: Double,
): LoanEstimate {
  val safePrincipal = principalUgx.coerceIn(AgencyInfo.LOAN_MIN_UGX, AgencyInfo.FULL_INPUT_UGX)
  val safeMonths = months.coerceIn(3, 36)
  val rate = (monthlyRatePercent / 100.0).coerceAtLeast(0.0)

  val rawMonthly = if (rate <= 0.00001) {
    safePrincipal.toDouble() / safeMonths.toDouble()
  } else {
    val factor = (1.0 + rate).pow(safeMonths.toDouble())
    safePrincipal.toDouble() * (rate * factor) / (factor - 1.0)
  }

  val monthlyUgx = rawMonthly.roundToLong()
  val totalUgx = (rawMonthly * safeMonths).roundToLong().coerceAtLeast(safePrincipal)
  val interestUgx = (totalUgx - safePrincipal).coerceAtLeast(0L)
  // Using 4,000 UGX = $1 baseline matching 2M UGX ($500) loan start
  val approxUsd = (monthlyUgx / 4_000.0).roundToLong().coerceAtLeast(1L)

  return LoanEstimate(
    principalUgx = safePrincipal,
    months = safeMonths,
    monthlyRatePercent = monthlyRatePercent,
    monthlyRepaymentUgx = monthlyUgx,
    totalRepaymentUgx = totalUgx,
    totalInterestUgx = interestUgx,
    approxMonthlyUsd = approxUsd,
  )
}

@Composable
fun LoanCalculatorCard(
  onStartLoanDeposit: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("loan_calculator_card"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
  ) {
    LoanCalculatorContent(
      onStartLoanDeposit = onStartLoanDeposit,
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Composable
fun LoanCalculatorDialog(
  onDismiss: () -> Unit,
  onStartLoanDeposit: (Long) -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Calculate,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Visa Loan Calculator", style = MaterialTheme.typography.titleLarge)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
      ) {
        LoanCalculatorContent(
          onStartLoanDeposit = { amount ->
            onDismiss()
            onStartLoanDeposit(amount)
          },
          showHeader = false,
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Close")
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoanCalculatorContent(
  onStartLoanDeposit: (Long) -> Unit,
  modifier: Modifier = Modifier,
  showHeader: Boolean = true,
) {
  val context = LocalContext.current

  var loanAmountUgx by rememberSaveable { mutableLongStateOf(AgencyInfo.LOAN_MIN_UGX) }
  var tenureMonths by rememberSaveable { mutableIntStateOf(12) }
  var monthlyRatePercent by rememberSaveable { mutableDoubleStateOf(2.0) }

  val estimate = remember(loanAmountUgx, tenureMonths, monthlyRatePercent) {
    calculateLoanEstimate(
      principalUgx = loanAmountUgx,
      months = tenureMonths,
      monthlyRatePercent = monthlyRatePercent,
    )
  }

  val amountPresets = remember {
    listOf(
      2_000_000L to "2M Start ($500)",
      4_000_000L to "4M UGX",
      6_500_000L to "6.5M (After 2M)",
      8_500_000L to "8.5M Full ($2K)",
    )
  }
  val termOptions = remember { listOf(3, 6, 9, 12, 18, 24) }
  val rateOptions = remember {
    listOf(
      0.0 to "0% Promo",
      1.5 to "1.5% / mo",
      2.0 to "2.0% / mo",
      3.5 to "3.5% / mo",
    )
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (showHeader) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Calculate,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "Visa Sponsorship Loan Calculator",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "Estimate monthly repayments starting from 2M UGX ($500)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    }

    Text(
      text = "Loan Amount: ${formatUgx(loanAmountUgx)}",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.Bold,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      amountPresets.forEach { (amount, label) ->
        FilterChip(
          selected = loanAmountUgx == amount,
          onClick = { loanAmountUgx = amount },
          label = { Text(label, style = MaterialTheme.typography.labelSmall) },
          modifier = Modifier.testTag("calc_amount_preset_$amount"),
        )
      }
    }

    Slider(
      value = loanAmountUgx.toFloat(),
      onValueChange = { raw ->
        val snapped = ((raw / 500_000f).roundToLong() * 500_000L)
          .coerceIn(AgencyInfo.LOAN_MIN_UGX, AgencyInfo.FULL_INPUT_UGX)
        loanAmountUgx = snapped
      },
      valueRange = AgencyInfo.LOAN_MIN_UGX.toFloat()..AgencyInfo.FULL_INPUT_UGX.toFloat(),
      steps = 12,
      modifier = Modifier.testTag("calc_amount_slider"),
    )

    Text(
      text = "Repayment Period: $tenureMonths Months",
      style = MaterialTheme.typography.titleSmall,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      termOptions.forEach { months ->
        FilterChip(
          selected = tenureMonths == months,
          onClick = { tenureMonths = months },
          label = { Text("$months mo", style = MaterialTheme.typography.labelSmall) },
          modifier = Modifier.testTag("calc_term_${months}m"),
        )
      }
    }

    Text(
      text = "Estimated Monthly Rate: ${"%.1f".format(monthlyRatePercent)}%",
      style = MaterialTheme.typography.titleSmall,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      rateOptions.forEach { (rate, label) ->
        FilterChip(
          selected = monthlyRatePercent == rate,
          onClick = { monthlyRatePercent = rate },
          label = { Text(label, style = MaterialTheme.typography.labelSmall) },
          modifier = Modifier.testTag("calc_rate_${rate}"),
        )
      }
    }

    Surface(
      color = VillaSkyContainer,
      shape = MaterialTheme.shapes.medium,
      border = BorderStroke(1.dp, VillaDeepBlue.copy(alpha = 0.25f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Estimated Monthly Repayment",
          style = MaterialTheme.typography.labelMedium,
          color = VillaNavy.copy(alpha = 0.8f),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Text(
            text = "${formatUgx(estimate.monthlyRepaymentUgx)} / mo",
            style = MaterialTheme.typography.headlineSmall,
            color = VillaNavy,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("calc_monthly_result"),
          )
          Surface(
            color = VillaEmeraldContainer,
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = "~USD $${estimate.approxMonthlyUsd}/mo",
              style = MaterialTheme.typography.labelMedium,
              color = VillaEmerald,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        val principalFraction = (estimate.principalUgx.toFloat() / estimate.totalRepaymentUgx.coerceAtLeast(1L).toFloat())
          .coerceIn(0.1f, 1f)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(VillaHorizonGold.copy(alpha = 0.55f)),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(principalFraction)
              .fillMaxHeight()
              .background(VillaDeepBlue),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text("Principal", style = MaterialTheme.typography.labelSmall, color = VillaNavy.copy(alpha = 0.7f))
            Text(formatUgx(estimate.principalUgx), style = MaterialTheme.typography.labelMedium, color = VillaNavy, fontWeight = FontWeight.SemiBold)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Est. Fee", style = MaterialTheme.typography.labelSmall, color = VillaNavy.copy(alpha = 0.7f))
            Text(formatUgx(estimate.totalInterestUgx), style = MaterialTheme.typography.labelMedium, color = VillaNavy, fontWeight = FontWeight.SemiBold)
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("Total Repay", style = MaterialTheme.typography.labelSmall, color = VillaNavy.copy(alpha = 0.7f))
            Text(formatUgx(estimate.totalRepaymentUgx), style = MaterialTheme.typography.labelMedium, color = VillaDeepBlue, fontWeight = FontWeight.Bold)
          }
        }

        Text(
          text = "60-day visa processing • Repayments begin after deployment. Illustrative estimate only; confirm exact terms with Villa Travel Expert.",
          style = MaterialTheme.typography.labelSmall,
          color = VillaNavy.copy(alpha = 0.78f),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Button(
        onClick = { onStartLoanDeposit(AgencyInfo.LOAN_MIN_UGX) },
        colors = ButtonDefaults.buttonColors(containerColor = VillaEmerald),
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("calc_pay_start_button"),
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(horizontal = 10.dp),
      ) {
        Icon(Icons.Rounded.Payments, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Pay 2M Start", color = Color.White, maxLines = 1, style = MaterialTheme.typography.labelMedium)
      }

      OutlinedButton(
        onClick = {
          openWhatsApp(
            context,
            "Hello Villa Travel Expert, I used the Loan Calculator: Loan ${formatUgx(estimate.principalUgx)} over ${estimate.months} months (${"%.1f".format(estimate.monthlyRatePercent)}%/mo) ≈ ${formatUgx(estimate.monthlyRepaymentUgx)}/month. I'd like to confirm my visa sponsorship loan.",
          )
        },
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("calc_share_whatsapp_button"),
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(horizontal = 10.dp),
        border = BorderStroke(1.dp, VillaWhatsAppGreen),
      ) {
        Text("Ask on WhatsApp", color = VillaWhatsAppGreen, maxLines = 1, style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}
