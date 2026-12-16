package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AgencyInfo
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.ui.theme.VillaEmerald
import com.example.ui.theme.VillaEmeraldContainer
import com.example.ui.theme.VillaNavy
import com.example.ui.theme.VillaSkyContainer
import com.example.util.formatUgx
import com.example.util.launchMobileMoneyUssd
import kotlin.math.roundToLong

private enum class PayNowStep {
  CHOOSE_AND_PAY,
  ENTER_TRANSACTION_ID,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PayNowDialog(
  initialApplicationId: String,
  initialJobTitle: String,
  initialPayerName: String,
  initialPayerPhone: String,
  initialAmountUgx: Long,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSubmitPayment: (
    applicationId: String,
    jobTitle: String,
    payerName: String,
    payerPhone: String,
    method: PaymentMethod,
    amountUgx: Long,
    transactionRef: String,
  ) -> Unit,
) {
  val context = LocalContext.current

  var currentStep by rememberSaveable { mutableStateOf(PayNowStep.CHOOSE_AND_PAY) }
  var payerName by rememberSaveable { mutableStateOf(initialPayerName) }
  var payerPhone by rememberSaveable { mutableStateOf(initialPayerPhone.ifBlank { "+256" }) }
  var selectedMethod by rememberSaveable { mutableStateOf(PaymentMethod.MTN_MOMO) }
  var amountUgx by rememberSaveable {
    mutableLongStateOf(initialAmountUgx.coerceIn(500_000L, AgencyInfo.FULL_INPUT_UGX))
  }
  var transactionRef by rememberSaveable { mutableStateOf("") }
  var ussdLaunched by rememberSaveable { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val presetAmounts = remember {
    listOf(
      500_000L to "500K UGX",
      2_000_000L to "2M UGX ($500 Loan)",
      5_000_000L to "5M UGX",
      8_500_000L to "8.5M UGX (Full)",
    )
  }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = if (currentStep == PayNowStep.CHOOSE_AND_PAY) {
              Icons.Rounded.Payments
            } else {
              Icons.Rounded.ConfirmationNumber
            },
            contentDescription = null,
            tint = VillaEmerald,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (currentStep == PayNowStep.CHOOSE_AND_PAY) {
              "Direct Mobile Money Pay"
            } else {
              "Enter Transaction ID"
            },
            style = MaterialTheme.typography.titleLarge,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          StepPill(
            label = "1. Pay",
            active = currentStep == PayNowStep.CHOOSE_AND_PAY,
          )
          StepPill(
            label = "2. Confirm Tx ID",
            active = currentStep == PayNowStep.ENTER_TRANSACTION_ID,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (currentStep == PayNowStep.CHOOSE_AND_PAY) {
          Surface(
            color = VillaEmeraldContainer,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, VillaEmerald.copy(alpha = 0.4f)),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.VerifiedUser,
                  contentDescription = null,
                  tint = VillaEmerald,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Verified Payee: ${AgencyInfo.PAYMENT_ACCOUNT_NAME}",
                  style = MaterialTheme.typography.labelLarge,
                  color = VillaNavy,
                )
              }
              Text(
                text = "Official Account: ${AgencyInfo.CONTACT_PHONE} • For: $initialJobTitle",
                style = MaterialTheme.typography.bodySmall,
                color = VillaNavy.copy(alpha = 0.85f),
              )
            }
          }

          Text(
            text = "Choose Amount (UGX)",
            style = MaterialTheme.typography.titleSmall,
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            presetAmounts.forEach { (value, label) ->
              FilterChip(
                selected = amountUgx == value,
                onClick = { amountUgx = value },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("pay_preset_$value"),
              )
            }
          }

          Text(
            text = "Selected Amount: ${formatUgx(amountUgx)}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )

          Slider(
            value = amountUgx.toFloat(),
            onValueChange = { raw ->
              val snapped = ((raw / 500_000f).roundToLong() * 500_000L)
                .coerceIn(500_000L, AgencyInfo.FULL_INPUT_UGX)
              amountUgx = snapped
            },
            valueRange = 500_000f..AgencyInfo.FULL_INPUT_UGX.toFloat(),
            steps = 15,
          )

          Text(
            text = "Select Mobile Money Network",
            style = MaterialTheme.typography.titleSmall,
          )

          PaymentMethod.entries.forEach { method ->
            Surface(
              shape = MaterialTheme.shapes.small,
              color = if (selectedMethod == method) {
                VillaSkyContainer.copy(alpha = 0.55f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant
              },
              modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable { selectedMethod = method },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RadioButton(
                  selected = selectedMethod == method,
                  onClick = { selectedMethod = method },
                )
                Column {
                  Text(method.displayLabel, style = MaterialTheme.typography.labelLarge)
                  Text(
                    text = "Sends directly to ${AgencyInfo.CONTACT_PHONE} (${AgencyInfo.PAYMENT_ACCOUNT_NAME})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          Button(
            onClick = {
              launchMobileMoneyUssd(
                context = context,
                method = selectedMethod,
                amountUgx = amountUgx,
              )
              ussdLaunched = true
              validationError = null
              currentStep = PayNowStep.ENTER_TRANSACTION_ID
            },
            colors = ButtonDefaults.buttonColors(containerColor = VillaEmerald),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("pay_launch_ussd_button"),
            shape = MaterialTheme.shapes.medium,
          ) {
            Icon(
              imageVector = Icons.Rounded.PhoneAndroid,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Pay ${formatUgx(amountUgx)} via ${selectedMethod.shortLabel}",
              color = Color.White,
              style = MaterialTheme.typography.labelLarge,
            )
          }

          OutlinedButton(
            onClick = {
              validationError = null
              currentStep = PayNowStep.ENTER_TRANSACTION_ID
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("pay_already_paid_button"),
            shape = MaterialTheme.shapes.medium,
          ) {
            Icon(
              imageVector = Icons.Rounded.ConfirmationNumber,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Already Paid? Enter Transaction ID")
          }
        } else {
          Surface(
            color = VillaEmeraldContainer,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, VillaEmerald.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = VillaEmerald,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (ussdLaunched) {
                  "Complete the Mobile Money PIN prompt on your phone, then enter the SMS Transaction ID below for confirmation."
                } else {
                  "Enter the Transaction ID from your MTN MoMo or Airtel Money SMS receipt below for agency confirmation."
                },
                style = MaterialTheme.typography.bodySmall,
                color = VillaNavy,
              )
            }
          }

          Surface(
            color = VillaSkyContainer.copy(alpha = 0.65f),
            shape = MaterialTheme.shapes.small,
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${formatUgx(amountUgx)} • ${selectedMethod.shortLabel}",
                  style = MaterialTheme.typography.labelLarge,
                  color = VillaNavy,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "To ${AgencyInfo.PAYMENT_ACCOUNT_NAME} (${AgencyInfo.CONTACT_PHONE})",
                  style = MaterialTheme.typography.bodySmall,
                  color = VillaNavy.copy(alpha = 0.85f),
                )
              }
              TextButton(
                onClick = {
                  validationError = null
                  currentStep = PayNowStep.CHOOSE_AND_PAY
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("pay_change_amount_button"),
              ) {
                Text("Change")
              }
            }
          }

          OutlinedTextField(
            value = transactionRef,
            onValueChange = {
              transactionRef = it.uppercase().take(64)
              validationError = null
            },
            label = { Text("Transaction ID for Confirmation *") },
            placeholder = { Text("e.g. MP261216.1234.A12345 or 1948273610") },
            supportingText = {
              Text("Copy the Transaction ID / Financial Transaction ID from your SMS confirmation.")
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              capitalization = KeyboardCapitalization.Characters,
              imeAction = ImeAction.Next,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("pay_tx_ref_input"),
          )

          OutlinedTextField(
            value = payerPhone,
            onValueChange = {
              payerPhone = it.take(30)
              validationError = null
            },
            label = { Text("Phone Number Used to Pay *") },
            placeholder = { Text("+2567XXXXXXXX") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Phone,
              imeAction = ImeAction.Next,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("pay_phone_input"),
          )

          OutlinedTextField(
            value = payerName,
            onValueChange = {
              payerName = it.take(100)
              validationError = null
            },
            label = { Text("Your Full Name *") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              capitalization = KeyboardCapitalization.Words,
              imeAction = ImeAction.Done,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("pay_name_input"),
          )

          if (validationError != null) {
            Text(
              text = validationError!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    },
    confirmButton = {
      if (currentStep == PayNowStep.ENTER_TRANSACTION_ID) {
        Button(
          onClick = {
            val cleanName = payerName.trim()
            val cleanPhone = payerPhone.trim()
            val cleanRef = transactionRef.trim()
            when {
              cleanRef.length < 4 -> {
                validationError = "Enter the Transaction ID from your payment SMS (at least 4 characters)."
              }
              cleanPhone.length < 6 -> {
                validationError = "Enter the phone number used to send the payment."
              }
              cleanName.length < 2 -> {
                validationError = "Enter your full name."
              }
              else -> {
                validationError = null
                onSubmitPayment(
                  initialApplicationId,
                  initialJobTitle,
                  cleanName,
                  cleanPhone,
                  selectedMethod,
                  amountUgx,
                  cleanRef,
                )
              }
            }
          },
          enabled = !isSubmitting,
          colors = ButtonDefaults.buttonColors(containerColor = VillaEmerald),
          modifier = Modifier.testTag("pay_confirm_receipt_button"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              color = Color.White,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Confirming...", color = Color.White)
          } else {
            Text("Confirm Transaction ID", color = Color.White)
          }
        }
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (currentStep == PayNowStep.ENTER_TRANSACTION_ID) {
          TextButton(
            onClick = {
              launchMobileMoneyUssd(
                context = context,
                method = selectedMethod,
                amountUgx = amountUgx,
              )
              ussdLaunched = true
            },
            enabled = !isSubmitting,
            modifier = Modifier.testTag("pay_redial_button"),
          ) {
            Text("Re-dial USSD")
          }
        }
        TextButton(
          onClick = onDismiss,
          enabled = !isSubmitting,
        ) {
          Text("Close")
        }
      }
    },
  )
}

@Composable
fun EditTransactionIdDialog(
  payment: PaymentRecord,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSaveConfirmation: (
    paymentId: String,
    payerPhone: String,
    method: PaymentMethod,
    transactionRef: String,
  ) -> Unit,
) {
  var transactionRef by rememberSaveable(payment.id) { mutableStateOf(payment.transactionRef) }
  var payerPhone by rememberSaveable(payment.id) { mutableStateOf(payment.payerPhone) }
  var selectedMethod by rememberSaveable(payment.id) { mutableStateOf(payment.parsedMethod) }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.ConfirmationNumber,
          contentDescription = null,
          tint = VillaEmerald,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Update Transaction ID", style = MaterialTheme.typography.titleLarge)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Amount: ${formatUgx(payment.amountUgx)} • ${payment.jobTitle}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        PaymentMethod.entries.forEach { method ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(MaterialTheme.shapes.small)
              .clickable { selectedMethod = method }
              .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = selectedMethod == method,
              onClick = { selectedMethod = method },
            )
            Text(method.displayLabel, style = MaterialTheme.typography.bodyMedium)
          }
        }

        OutlinedTextField(
          value = transactionRef,
          onValueChange = {
            transactionRef = it.uppercase().take(64)
            validationError = null
          },
          label = { Text("Transaction ID for Confirmation *") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Next,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_tx_ref_input"),
        )

        OutlinedTextField(
          value = payerPhone,
          onValueChange = {
            payerPhone = it.take(30)
            validationError = null
          },
          label = { Text("Phone Number Used to Pay *") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Done,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_tx_phone_input"),
        )

        if (validationError != null) {
          Text(
            text = validationError!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cleanRef = transactionRef.trim()
          val cleanPhone = payerPhone.trim()
          when {
            cleanRef.length < 4 -> {
              validationError = "Enter a valid Transaction ID (at least 4 characters)."
            }
            cleanPhone.length < 6 -> {
              validationError = "Enter the phone number used for payment."
            }
            else -> {
              validationError = null
              onSaveConfirmation(payment.id, cleanPhone, selectedMethod, cleanRef)
            }
          }
        },
        enabled = !isSubmitting,
        colors = ButtonDefaults.buttonColors(containerColor = VillaEmerald),
        modifier = Modifier.testTag("save_edited_tx_button"),
      ) {
        Text(if (isSubmitting) "Updating..." else "Update & Confirm", color = Color.White)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSubmitting) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun StepPill(
  label: String,
  active: Boolean,
) {
  Surface(
    color = if (active) VillaEmeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(50),
    border = if (active) BorderStroke(1.dp, VillaEmerald.copy(alpha = 0.5f)) else null,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (active) VillaNavy else MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}
