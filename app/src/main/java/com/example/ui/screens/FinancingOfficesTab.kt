package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AgencyInfo
import com.example.ui.theme.VillaDeepBlue
import com.example.ui.theme.VillaEmerald
import com.example.ui.theme.VillaEmeraldContainer
import com.example.ui.theme.VillaGoldContainer
import com.example.ui.theme.VillaNavy
import com.example.ui.theme.VillaOnGoldContainer
import com.example.ui.theme.VillaSkyBlue
import com.example.ui.theme.VillaSkyContainer
import com.example.ui.theme.VillaWhatsAppGreen
import com.example.util.copyToClipboard
import com.example.util.dialApplyNumber
import com.example.util.openWhatsApp

@Composable
fun FinancingOfficesTab(
  onPayNow: (Long) -> Unit,
) {
  val context = LocalContext.current

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(Brush.linearGradient(listOf(VillaNavy, VillaDeepBlue)))
              .padding(18.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.villa_logo),
                contentDescription = "Villa Travel Expert Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(64.dp)
                  .clip(CircleShape)
                  .background(Color.White),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = AgencyInfo.BRAND_NAME,
                  style = MaterialTheme.typography.headlineSmall,
                  color = Color.White,
                )
                Text(
                  text = "60-Day Visa Sponsorship & Loan Financing Desk",
                  style = MaterialTheme.typography.bodySmall,
                  color = VillaSkyBlue,
                )
              }
            }
          }
        }
      }

      item {
        Text(
          text = "Visa Sponsorship Packages",
          style = MaterialTheme.typography.titleLarge,
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PackageCard(
            badge = "Most Popular",
            title = "Loan Program",
            price = "From 2M UGX",
            usdPrice = "USD $500",
            description = "Start your visa & job sponsorship with 2,000,000 UGX ($500) initial commitment. Repay remaining balance comfortably after deployment.",
            containerColor = VillaSkyContainer,
            accentColor = VillaDeepBlue,
            modifier = Modifier.weight(1f),
          )
          PackageCard(
            badge = "Complete",
            title = "Full Input",
            price = "8.5M UGX",
            usdPrice = "USD $2,000",
            description = "One-time full settlement covering job placement, embassy file handling, visa sponsorship, and departure coordination.",
            containerColor = VillaGoldContainer,
            accentColor = VillaOnGoldContainer,
            modifier = Modifier.weight(1f),
          )
        }
      }

      item {
        LoanCalculatorCard(
          onStartLoanDeposit = { depositUgx -> onPayNow(depositUgx) },
        )
      }

      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "60-Day Processing Period",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            MilestoneRow("Days 1–14", "Candidate screening, contract matching & employer offer letter")
            MilestoneRow("Days 15–35", "Loan approval, Interpol/medical clearance & work permit filing")
            MilestoneRow("Days 36–60", "Embassy biometrics, visa stamping & flight dispatch")
          }
        }
      }

      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_details_card"),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.5.dp, VillaEmerald.copy(alpha = 0.55f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(VillaEmeraldContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Payments,
                  contentDescription = null,
                  tint = VillaEmerald,
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Official Payment Details",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "Verify exact account names before sending funds",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            CopyablePaymentRow(
              label = "Payment Number",
              value = AgencyInfo.CONTACT_PHONE,
              onCopy = {
                copyToClipboard(context, "Payment Number", AgencyInfo.CONTACT_PHONE)
              },
            )

            CopyablePaymentRow(
              label = "Registered Names",
              value = AgencyInfo.PAYMENT_ACCOUNT_NAME,
              onCopy = {
                copyToClipboard(context, "Registered Names", AgencyInfo.PAYMENT_ACCOUNT_NAME)
              },
            )

            Surface(
              color = VillaEmeraldContainer.copy(alpha = 0.55f),
              shape = MaterialTheme.shapes.small,
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.VerifiedUser,
                  contentDescription = null,
                  tint = VillaEmerald,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "All official payments are strictly received on ${AgencyInfo.CONTACT_PHONE} in the names of ${AgencyInfo.PAYMENT_ACCOUNT_NAME}.",
                  style = MaterialTheme.typography.bodySmall,
                  color = VillaNavy,
                )
              }
            }

            Button(
              onClick = { onPayNow(AgencyInfo.LOAN_MIN_UGX) },
              colors = ButtonDefaults.buttonColors(containerColor = VillaEmerald),
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("financing_pay_now_button"),
              shape = MaterialTheme.shapes.medium,
            ) {
              Icon(
                imageVector = Icons.Rounded.Payments,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Pay Now Through App",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }

      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("offices_card"),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.LocationCity,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Our Physical Offices",
                style = MaterialTheme.typography.titleMedium,
              )
            }

            OfficeRow(
              title = AgencyInfo.DUBAI_OFFICE_TITLE,
              address = AgencyInfo.DUBAI_OFFICE_ADDRESS,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            OfficeRow(
              title = AgencyInfo.KAMPALA_OFFICE_TITLE,
              address = AgencyInfo.KAMPALA_OFFICE_ADDRESS,
            )
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { dialApplyNumber(context) },
            modifier = Modifier
              .weight(1f)
              .height(52.dp)
              .testTag("financing_apply_now_button"),
            shape = MaterialTheme.shapes.medium,
          ) {
            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Apply Now", maxLines = 1)
          }
          Button(
            onClick = { openWhatsApp(context) },
            colors = ButtonDefaults.buttonColors(containerColor = VillaWhatsAppGreen),
            modifier = Modifier
              .weight(1f)
              .height(52.dp)
              .testTag("financing_whatsapp_button"),
            shape = MaterialTheme.shapes.medium,
          ) {
            Text("WhatsApp", color = Color.White, maxLines = 1)
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun PackageCard(
  badge: String,
  title: String,
  price: String,
  usdPrice: String,
  description: String,
  containerColor: Color,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = containerColor),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        color = Color.White.copy(alpha = 0.72f),
        shape = RoundedCornerShape(50),
      ) {
        Text(
          text = badge,
          style = MaterialTheme.typography.labelSmall,
          color = accentColor,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = VillaNavy,
      )
      Text(
        text = price,
        style = MaterialTheme.typography.headlineSmall,
        color = accentColor,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = usdPrice,
        style = MaterialTheme.typography.labelLarge,
        color = VillaNavy,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = VillaNavy.copy(alpha = 0.86f),
      )
    }
  }
}

@Composable
private fun MilestoneRow(window: String, detail: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
  ) {
    Surface(
      color = VillaSkyContainer,
      shape = RoundedCornerShape(6.dp),
    ) {
      Text(
        text = window,
        style = MaterialTheme.typography.labelMedium,
        color = VillaNavy,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = detail,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun CopyablePaymentRow(
  label: String,
  value: String,
  onCopy: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
      )
    }
    IconButton(onClick = onCopy) {
      Icon(
        imageVector = Icons.Rounded.ContentCopy,
        contentDescription = "Copy $label",
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun OfficeRow(title: String, address: String) {
  Row(verticalAlignment = Alignment.Top) {
    Icon(
      imageVector = Icons.Rounded.AccountBalance,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier
        .padding(top = 2.dp)
        .size(20.dp),
    )
    Spacer(modifier = Modifier.width(10.dp))
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = address,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
