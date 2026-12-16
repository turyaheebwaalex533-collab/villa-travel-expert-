package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AgencyInfo
import com.example.model.ApplicationStatus
import com.example.model.PaymentRecord
import com.example.model.PaymentStatus
import com.example.model.VisaApplication
import com.example.ui.UiState
import com.example.ui.theme.VillaCoral
import com.example.ui.theme.VillaCoralContainer
import com.example.ui.theme.VillaDeepBlue
import com.example.ui.theme.VillaEmerald
import com.example.ui.theme.VillaEmeraldContainer
import com.example.ui.theme.VillaGoldContainer
import com.example.ui.theme.VillaNavy
import com.example.ui.theme.VillaOnGoldContainer
import com.example.ui.theme.VillaSkyBlue
import com.example.ui.theme.VillaSkyContainer
import com.example.ui.theme.VillaWhatsAppGreen
import com.example.util.DocumentImageProcessor
import com.example.util.dialApplyNumber
import com.example.util.formatUgx
import com.example.util.openWhatsApp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DashboardTab(
  userDisplayName: String,
  userEmail: String,
  lastSyncedLabel: String,
  notificationsPermitted: Boolean,
  applicationsState: UiState<List<VisaApplication>>,
  paymentsState: UiState<List<PaymentRecord>>,
  onBrowseJobs: () -> Unit,
  onOpenLoanCalculator: () -> Unit,
  onEnablePushNotifications: () -> Unit,
  onOpenPayNow: (applicationId: String, jobTitle: String, amountUgx: Long, phone: String) -> Unit,
  onRefresh: () -> Unit,
  onEditApplication: (VisaApplication) -> Unit,
  onWithdrawApplication: (String) -> Unit,
  onDeleteApplication: (String) -> Unit,
  onEditPayment: (PaymentRecord) -> Unit,
  onCancelPayment: (String) -> Unit,
  onDeletePayment: (String) -> Unit,
) {
  val context = LocalContext.current
  var withdrawTarget by remember { mutableStateOf<VisaApplication?>(null) }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        DashboardHeroCard(
          userDisplayName = userDisplayName,
          userEmail = userEmail,
          lastSyncedLabel = lastSyncedLabel,
          onBrowseJobs = onBrowseJobs,
          onOpenLoanCalculator = onOpenLoanCalculator,
          onPayNow = {
            onOpenPayNow("", "Visa & Loan Deposit", AgencyInfo.LOAN_MIN_UGX, "+256")
          },
        )
      }

      item {
        PushAlertsStatusBanner(
          notificationsPermitted = notificationsPermitted,
          onEnableOrSync = onEnablePushNotifications,
        )
      }

      when (applicationsState) {
        is UiState.Loading -> {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = "Loading your visa & loan applications...",
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
          }
        }

        is UiState.Error -> {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "Unable to sync applications",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                  text = applicationsState.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Button(onClick = onRefresh) {
                  Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Retry Sync")
                }
              }
            }
          }
        }

        is UiState.Success -> {
          val apps = applicationsState.data
          val activeCount = apps.count { it.parsedStatus != ApplicationStatus.WITHDRAWN }
          val loanCount = apps.count { it.financingOption == "LOAN" && it.parsedStatus != ApplicationStatus.WITHDRAWN }
          val approvedCount = apps.count { it.parsedStatus == ApplicationStatus.VISA_APPROVED }

          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              DashboardStatTile(
                label = "Active",
                value = "$activeCount",
                subtitle = "In progress",
                modifier = Modifier.weight(1f),
              )
              DashboardStatTile(
                label = "Loan Desk",
                value = "$loanCount",
                subtitle = "From 2M UGX",
                modifier = Modifier.weight(1f),
              )
              DashboardStatTile(
                label = "Approved",
                value = "$approvedCount",
                subtitle = "60-day goal",
                modifier = Modifier.weight(1f),
              )
            }
          }

          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Your Application Statuses",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = "${apps.size} total",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          if (apps.isEmpty()) {
            item {
              EmptyApplicationsCard(onBrowseJobs = onBrowseJobs)
            }
          } else {
            items(apps, key = { it.id }) { app ->
              ApplicationStatusCard(
                application = app,
                onEdit = { onEditApplication(app) },
                onPayNow = {
                  onOpenPayNow(app.id, app.jobTitle, app.depositAmountUgx, app.applicantPhone)
                },
                onRequestWithdraw = { withdrawTarget = app },
                onDelete = { onDeleteApplication(app.id) },
                onWhatsApp = {
                  openWhatsApp(
                    context,
                    "Hello Villa Travel Expert, checking status on my ${app.jobTitle} (${app.country}) application. Name: ${app.applicantName}, Phone: ${app.applicantPhone}.",
                  )
                },
                onCall = { dialApplyNumber(context) },
              )
            }
          }
        }
      }

      if (paymentsState is UiState.Success && paymentsState.data.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Payment Receipts",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "${paymentsState.data.size} recorded",
              style = MaterialTheme.typography.labelMedium,
              color = VillaEmerald,
            )
          }
        }
        items(paymentsState.data, key = { "pay_${it.id}" }) { payment ->
          PaymentReceiptCard(
            payment = payment,
            onEditTxId = { onEditPayment(payment) },
            onCancel = { onCancelPayment(payment.id) },
            onDelete = { onDeletePayment(payment.id) },
            onShareWhatsApp = {
              openWhatsApp(
                context,
                "Hello Villa Travel Expert, please confirm my ${payment.parsedMethod.shortLabel} payment of ${formatUgx(payment.amountUgx)} for ${payment.jobTitle}. Transaction ID: ${payment.transactionRef}. Payer: ${payment.payerName} (${payment.payerPhone}).",
              )
            },
          )
        }
      }

      item {
        QuickSupportFooterCard(
          onPayNow = {
            onOpenPayNow("", "Visa & Loan Deposit", AgencyInfo.LOAN_MIN_UGX, "+256")
          },
          onCall = { dialApplyNumber(context) },
          onWhatsApp = { openWhatsApp(context) },
        )
      }
    }
  }

  val target = withdrawTarget
  if (target != null) {
    AlertDialog(
      onDismissRequest = { withdrawTarget = null },
      title = { Text("Withdraw Application?") },
      text = {
        Text(
          "Withdraw your application for ${target.jobTitle} at ${target.companyName} (${target.country})? You can re-apply later from the Jobs tab."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onWithdrawApplication(target.id)
            withdrawTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = VillaCoral),
        ) {
          Text("Withdraw")
        }
      },
      dismissButton = {
        TextButton(onClick = { withdrawTarget = null }) {
          Text("Keep Active")
        }
      },
    )
  }
}

@Composable
private fun DashboardHeroCard(
  userDisplayName: String,
  userEmail: String,
  lastSyncedLabel: String,
  onBrowseJobs: () -> Unit,
  onOpenLoanCalculator: () -> Unit,
  onPayNow: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(VillaNavy, VillaDeepBlue),
          )
        )
        .padding(18.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = Color.White.copy(alpha = 0.16f),
            shape = RoundedCornerShape(50),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = VillaSkyBlue,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${AgencyInfo.PROCESSING_DAYS}-Day Visa Processing",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }

          Text(
            text = lastSyncedLabel,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
          )
        }

        Text(
          text = "Welcome, ${userDisplayName.ifBlank { "Applicant" }}",
          style = MaterialTheme.typography.headlineSmall,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        if (userEmail.isNotBlank()) {
          Text(
            text = userEmail,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
          )
        }

        Text(
          text = "Full Input: 8.5M UGX (USD $2,000)  •  Loans from 2M UGX (USD $500)",
          style = MaterialTheme.typography.labelMedium,
          color = VillaGoldContainer,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onBrowseJobs,
            colors = ButtonDefaults.buttonColors(
              containerColor = VillaSkyBlue,
              contentColor = VillaNavy,
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("dashboard_browse_jobs_button"),
          ) {
            Icon(Icons.Rounded.FlightTakeoff, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Explore Jobs", maxLines = 1, style = MaterialTheme.typography.labelLarge)
          }

          Button(
            onClick = onPayNow,
            colors = ButtonDefaults.buttonColors(
              containerColor = VillaEmerald,
              contentColor = Color.White,
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("dashboard_pay_now_button"),
          ) {
            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Pay Now", maxLines = 1, style = MaterialTheme.typography.labelLarge)
          }
        }

        OutlinedButton(
          onClick = onOpenLoanCalculator,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
          shape = MaterialTheme.shapes.small,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("dashboard_loan_calculator_button"),
        ) {
          Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Loan Repayment Calculator (From 2M UGX)", maxLines = 1, style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
private fun DashboardStatTile(
  label: String,
  value: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun EmptyApplicationsCard(onBrowseJobs: () -> Unit) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("empty_applications_card"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(VillaSkyContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.AssignmentTurnedIn,
          contentDescription = null,
          tint = VillaDeepBlue,
          modifier = Modifier.size(32.dp),
        )
      }
      Text(
        text = "No Applications Submitted Yet",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "Choose a verified visa-sponsored role in Netherlands, Luxembourg, Norway, Germany, Australia, Canada, Sweden, or Poland and apply on loan or full input.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Button(
        onClick = onBrowseJobs,
        modifier = Modifier
          .height(48.dp)
          .testTag("empty_browse_jobs_button"),
      ) {
        Icon(Icons.Rounded.WorkOutline, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Browse Open Jobs")
      }
    }
  }
}

@Composable
private fun ApplicationStatusCard(
  application: VisaApplication,
  onEdit: () -> Unit,
  onPayNow: () -> Unit,
  onRequestWithdraw: () -> Unit,
  onDelete: () -> Unit,
  onWhatsApp: () -> Unit,
  onCall: () -> Unit,
) {
  val status = application.parsedStatus
  val (badgeBg, badgeText) = when (status) {
    ApplicationStatus.SUBMITTED -> VillaSkyContainer to VillaNavy
    ApplicationStatus.DOCUMENT_REVIEW -> VillaGoldContainer to VillaOnGoldContainer
    ApplicationStatus.EMBASSY_PROCESSING -> VillaGoldContainer to VillaOnGoldContainer
    ApplicationStatus.VISA_APPROVED -> VillaEmeraldContainer to VillaEmerald
    ApplicationStatus.WITHDRAWN -> VillaCoralContainer to VillaCoral
  }

  val formattedDate = remember(application.createdAt) {
    application.createdAt?.toDate()?.let {
      SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(it)
    } ?: "Just now"
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("application_card_${application.id}"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = application.jobTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${application.companyName} • ${application.location}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
          Text(
            text = status.displayLabel,
            style = MaterialTheme.typography.labelMedium,
            color = badgeText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      if (status != ApplicationStatus.WITHDRAWN) {
        val progress = status.stepIndex / 4f
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp)
              .clip(RoundedCornerShape(50)),
            color = if (status == ApplicationStatus.VISA_APPROVED) VillaEmerald else MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Step ${status.stepIndex}/4: ${status.description}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "${application.processingDays}d window",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Plan: ${application.parsedFinancing.label}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Commitment: ${formatUgx(application.depositAmountUgx)} • Filed $formattedDate",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (application.interviewSchedule.isNotBlank()) {
        Surface(
          color = VillaEmeraldContainer,
          shape = MaterialTheme.shapes.small,
          border = BorderStroke(1.dp, VillaEmerald.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.EventAvailable,
              contentDescription = null,
              tint = VillaEmerald,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Interview Schedule: ${application.interviewSchedule}",
              style = MaterialTheme.typography.labelMedium,
              color = VillaNavy,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      if (application.notes.isNotBlank()) {
        Text(
          text = "Note: ${application.notes}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      UploadedDocumentsRow(
        fullPhotoBase64 = application.fullPhotoBase64,
        passportPhotoBase64 = application.passportPhotoBase64,
        passportDetailsBase64 = application.passportDetailsBase64,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (status != ApplicationStatus.WITHDRAWN && status != ApplicationStatus.VISA_APPROVED) {
          Button(
            onClick = onPayNow,
            colors = ButtonDefaults.buttonColors(containerColor = VillaEmerald),
            modifier = Modifier
              .height(48.dp)
              .testTag("app_pay_now_${application.id}"),
            shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(horizontal = 12.dp),
          ) {
            Icon(Icons.Rounded.Payments, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Pay Now", color = Color.White, style = MaterialTheme.typography.labelMedium)
          }
        }

        OutlinedButton(
          onClick = onCall,
          modifier = Modifier.height(48.dp),
          shape = MaterialTheme.shapes.small,
          contentPadding = PaddingValues(horizontal = 10.dp),
        ) {
          Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Call", style = MaterialTheme.typography.labelMedium)
        }

        Button(
          onClick = onWhatsApp,
          colors = ButtonDefaults.buttonColors(containerColor = VillaWhatsAppGreen),
          modifier = Modifier.height(48.dp),
          shape = MaterialTheme.shapes.small,
          contentPadding = PaddingValues(horizontal = 10.dp),
        ) {
          Text("WhatsApp", color = Color.White, style = MaterialTheme.typography.labelMedium)
        }

        Spacer(modifier = Modifier.weight(1f))

        if (status != ApplicationStatus.WITHDRAWN && status != ApplicationStatus.VISA_APPROVED) {
          IconButton(onClick = onEdit) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = "Edit application details",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(onClick = onRequestWithdraw) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Withdraw application",
              tint = VillaCoral,
            )
          }
        } else if (status == ApplicationStatus.WITHDRAWN) {
          IconButton(onClick = onDelete) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Remove withdrawn application",
              tint = VillaCoral,
            )
          }
        } else {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Visa approved",
            tint = VillaEmerald,
          )
        }
      }
    }
  }
}

@Composable
private fun UploadedDocumentsRow(
  fullPhotoBase64: String,
  passportPhotoBase64: String,
  passportDetailsBase64: String,
) {
  var previewPair by remember { mutableStateOf<Pair<String, ImageBitmap>?>(null) }

  val docEntries = listOf(
    "Full Photo" to fullPhotoBase64,
    "Passport Photo" to passportPhotoBase64,
    "Passport Bio" to passportDetailsBase64,
  )
  val uploadedCount = docEntries.count { it.second.length >= 20 }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = "Verification Photos ($uploadedCount/3 Uploaded)",
      style = MaterialTheme.typography.labelMedium,
      color = if (uploadedCount == 3) VillaEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      docEntries.forEach { (label, b64) ->
        val bmp = remember(b64) { DocumentImageProcessor.decodeBase64ToImageBitmap(b64) }
        Surface(
          shape = MaterialTheme.shapes.small,
          color = if (bmp != null) VillaEmeraldContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(
            1.dp,
            if (bmp != null) VillaEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
          ),
          modifier = Modifier
            .weight(1f)
            .height(64.dp)
            .clip(MaterialTheme.shapes.small)
            .let { mod ->
              if (bmp != null) mod.clickable { previewPair = label to bmp } else mod
            },
        ) {
          if (bmp != null) {
            Box(modifier = Modifier.fillMaxSize()) {
              Image(
                bitmap = bmp,
                contentDescription = "$label uploaded",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Surface(
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .fillMaxWidth(),
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
              }
            }
          } else {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }

  val preview = previewPair
  if (preview != null) {
    AlertDialog(
      onDismissRequest = { previewPair = null },
      title = { Text(preview.first) },
      text = {
        Image(
          bitmap = preview.second,
          contentDescription = preview.first,
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .clip(MaterialTheme.shapes.medium),
        )
      },
      confirmButton = {
        TextButton(onClick = { previewPair = null }) {
          Text("Close")
        }
      },
    )
  }
}

@Composable
private fun PaymentReceiptCard(
  payment: PaymentRecord,
  onEditTxId: () -> Unit,
  onCancel: () -> Unit,
  onDelete: () -> Unit,
  onShareWhatsApp: () -> Unit,
) {
  val status = payment.parsedStatus
  val (badgeBg, badgeText) = when (status) {
    PaymentStatus.PENDING_VERIFICATION -> VillaGoldContainer to VillaOnGoldContainer
    PaymentStatus.VERIFIED -> VillaEmeraldContainer to VillaEmerald
    PaymentStatus.CANCELLED -> VillaCoralContainer to VillaCoral
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("payment_card_${payment.id}"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = formatUgx(payment.amountUgx),
            style = MaterialTheme.typography.titleMedium,
            color = VillaEmerald,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${payment.jobTitle} • ${payment.parsedMethod.shortLabel}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
          Text(
            text = status.displayLabel,
            style = MaterialTheme.typography.labelSmall,
            color = badgeText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = "Transaction ID: ${payment.transactionRef} • From: ${payment.payerPhone}",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "To: ${payment.recipientName} (${payment.recipientPhone})",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onShareWhatsApp,
          colors = ButtonDefaults.buttonColors(containerColor = VillaWhatsAppGreen),
          modifier = Modifier.height(48.dp),
          shape = MaterialTheme.shapes.small,
          contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
          Text("WhatsApp Receipt", color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(modifier = Modifier.weight(1f))
        if (status == PaymentStatus.PENDING_VERIFICATION) {
          IconButton(onClick = onEditTxId) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = "Edit Transaction ID",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          TextButton(onClick = onCancel) {
            Text("Cancel", color = VillaCoral)
          }
        } else {
          IconButton(onClick = onDelete) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Remove payment record",
              tint = VillaCoral,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun QuickSupportFooterCard(
  onPayNow: () -> Unit,
  onCall: () -> Unit,
  onWhatsApp: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Payments,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Official Payment & Application Desk",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text = "Payee: ${AgencyInfo.PAYMENT_ACCOUNT_NAME} (${AgencyInfo.CONTACT_PHONE})\nOffices: Vision Tower (Dubai) • Bible House (Kampala, UG)",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Button(
        onClick = onPayNow,
        colors = ButtonDefaults.buttonColors(containerColor = VillaEmerald),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("footer_pay_now_button"),
        shape = MaterialTheme.shapes.small,
      ) {
        Icon(Icons.Rounded.Payments, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Pay Directly Through App", color = Color.White, style = MaterialTheme.typography.labelLarge)
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onCall,
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
          shape = MaterialTheme.shapes.small,
        ) {
          Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Apply Now", maxLines = 1)
        }
        Button(
          onClick = onWhatsApp,
          colors = ButtonDefaults.buttonColors(containerColor = VillaWhatsAppGreen),
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
          shape = MaterialTheme.shapes.small,
        ) {
          Text("WhatsApp", color = Color.White, maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun PushAlertsStatusBanner(
  notificationsPermitted: Boolean,
  onEnableOrSync: () -> Unit,
) {
  Surface(
    color = if (notificationsPermitted) VillaEmeraldContainer.copy(alpha = 0.65f) else VillaGoldContainer,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(
      1.dp,
      if (notificationsPermitted) VillaEmerald.copy(alpha = 0.4f) else VillaOnGoldContainer.copy(alpha = 0.35f),
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = if (notificationsPermitted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
        contentDescription = null,
        tint = if (notificationsPermitted) VillaEmerald else VillaOnGoldContainer,
        modifier = Modifier.size(22.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (notificationsPermitted) {
            "Push Alerts Active"
          } else {
            "Enable Visa & Interview Alerts"
          },
          style = MaterialTheme.typography.labelLarge,
          color = VillaNavy,
        )
        Text(
          text = if (notificationsPermitted) {
            "You'll receive instant alerts on status changes & interview dates."
          } else {
            "Allow notifications so you never miss an embassy interview or visa approval."
          },
          style = MaterialTheme.typography.bodySmall,
          color = VillaNavy.copy(alpha = 0.8f),
        )
      }
      if (notificationsPermitted) {
        IconButton(
          onClick = onEnableOrSync,
          modifier = Modifier.testTag("sync_push_token_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Refresh push notification registration",
            tint = VillaEmerald,
          )
        }
      } else {
        Button(
          onClick = onEnableOrSync,
          modifier = Modifier
            .height(48.dp)
            .testTag("enable_push_alerts_button"),
          shape = MaterialTheme.shapes.small,
        ) {
          Text("Enable", style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}
