package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Portrait
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AgencyInfo
import com.example.model.FinancingOption
import com.example.ui.theme.VillaDeepBlue
import com.example.ui.theme.VillaEmerald
import com.example.ui.theme.VillaEmeraldContainer
import com.example.ui.theme.VillaNavy
import com.example.ui.theme.VillaSkyContainer
import com.example.util.ApplicantDocumentType
import com.example.util.DocumentImageProcessor
import com.example.util.formatUgx
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

@Composable
fun ApplicationFormDialog(
  title: String,
  subtitle: String,
  initialName: String,
  initialPhone: String,
  initialPassport: String,
  initialOption: FinancingOption,
  initialDepositUgx: Long,
  initialNotes: String,
  initialFullPhotoBase64: String = "",
  initialPassportPhotoBase64: String = "",
  initialPassportDetailsBase64: String = "",
  requireAllDocuments: Boolean = true,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (
    applicantName: String,
    applicantPhone: String,
    passportNumber: String,
    financingOption: FinancingOption,
    depositAmountUgx: Long,
    notes: String,
    fullPhotoBase64: String,
    passportPhotoBase64: String,
    passportDetailsBase64: String,
  ) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var name by rememberSaveable { mutableStateOf(initialName) }
  var phone by rememberSaveable { mutableStateOf(initialPhone) }
  var passport by rememberSaveable { mutableStateOf(initialPassport) }
  var option by rememberSaveable { mutableStateOf(initialOption) }
  var depositUgx by rememberSaveable { mutableLongStateOf(initialDepositUgx) }
  var notes by rememberSaveable { mutableStateOf(initialNotes) }

  var fullPhotoBase64 by rememberSaveable { mutableStateOf(initialFullPhotoBase64) }
  var passportPhotoBase64 by rememberSaveable { mutableStateOf(initialPassportPhotoBase64) }
  var passportDetailsBase64 by rememberSaveable { mutableStateOf(initialPassportDetailsBase64) }

  var pendingSlot by remember { mutableStateOf<ApplicantDocumentType?>(null) }
  var processingSlot by remember { mutableStateOf<ApplicantDocumentType?>(null) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri ->
      val targetSlot = pendingSlot
      pendingSlot = null
      if (uri != null && targetSlot != null) {
        processingSlot = targetSlot
        validationError = null
        scope.launch {
          val encoded = DocumentImageProcessor.encodeUriToBoundedBase64(context, uri)
          processingSlot = null
          encoded.fold(
            onSuccess = { b64 ->
              when (targetSlot) {
                ApplicantDocumentType.FULL_PHOTO -> fullPhotoBase64 = b64
                ApplicantDocumentType.PASSPORT_PHOTO -> passportPhotoBase64 = b64
                ApplicantDocumentType.PASSPORT_DETAILS_PAGE -> passportDetailsBase64 = b64
              }
            },
            onFailure = { error ->
              validationError = error.localizedMessage ?: "Could not load selected image."
            },
          )
        }
      }
    },
  )

  val uploadedCount = listOf(fullPhotoBase64, passportPhotoBase64, passportDetailsBase64)
    .count { it.length >= 20 }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting && processingSlot == null) onDismiss() },
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            validationError = null
          },
          label = { Text("Full Legal Name *") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("form_name_input"),
        )

        OutlinedTextField(
          value = phone,
          onValueChange = {
            phone = it
            validationError = null
          },
          label = { Text("Phone / WhatsApp Number *") },
          placeholder = { Text("+2567XXXXXXXX") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("form_phone_input"),
        )

        OutlinedTextField(
          value = passport,
          onValueChange = { passport = it },
          label = { Text("Passport Number (Optional if in process)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("form_passport_input"),
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Required Verification Photos",
            style = MaterialTheme.typography.titleSmall,
          )
          Surface(
            color = if (uploadedCount == 3) VillaEmeraldContainer else VillaSkyContainer,
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = "$uploadedCount/3 Uploaded",
              style = MaterialTheme.typography.labelSmall,
              color = if (uploadedCount == 3) VillaEmerald else VillaNavy,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        DocumentUploadRow(
          type = ApplicantDocumentType.FULL_PHOTO,
          icon = Icons.Rounded.Person,
          base64Data = fullPhotoBase64,
          isProcessing = processingSlot == ApplicantDocumentType.FULL_PHOTO,
          enabled = !isSubmitting && processingSlot == null,
          buttonTestTag = "upload_full_photo_button",
          onPickClick = {
            pendingSlot = ApplicantDocumentType.FULL_PHOTO
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
        )

        DocumentUploadRow(
          type = ApplicantDocumentType.PASSPORT_PHOTO,
          icon = Icons.Rounded.Portrait,
          base64Data = passportPhotoBase64,
          isProcessing = processingSlot == ApplicantDocumentType.PASSPORT_PHOTO,
          enabled = !isSubmitting && processingSlot == null,
          buttonTestTag = "upload_passport_photo_button",
          onPickClick = {
            pendingSlot = ApplicantDocumentType.PASSPORT_PHOTO
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
        )

        DocumentUploadRow(
          type = ApplicantDocumentType.PASSPORT_DETAILS_PAGE,
          icon = Icons.Rounded.Badge,
          base64Data = passportDetailsBase64,
          isProcessing = processingSlot == ApplicantDocumentType.PASSPORT_DETAILS_PAGE,
          enabled = !isSubmitting && processingSlot == null,
          buttonTestTag = "upload_passport_details_button",
          onPickClick = {
            pendingSlot = ApplicantDocumentType.PASSPORT_DETAILS_PAGE
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        Text(
          text = "Select Financing Plan",
          style = MaterialTheme.typography.titleSmall,
        )

        FinancingOption.entries.forEach { item ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(MaterialTheme.shapes.small)
              .clickable {
                option = item
                depositUgx = item.defaultDepositUgx
              }
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = option == item,
              onClick = {
                option = item
                depositUgx = item.defaultDepositUgx
              },
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(item.label, style = MaterialTheme.typography.labelMedium)
              Text(
                item.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (option == FinancingOption.LOAN) {
          Column {
            Text(
              text = "Initial Loan Commitment: ${formatUgx(depositUgx)}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Slider(
              value = depositUgx.toFloat(),
              onValueChange = { raw ->
                val snapped = ((raw / 500_000f).roundToLong() * 500_000L)
                  .coerceIn(AgencyInfo.LOAN_MIN_UGX, AgencyInfo.FULL_INPUT_UGX)
                depositUgx = snapped
              },
              valueRange = AgencyInfo.LOAN_MIN_UGX.toFloat()..AgencyInfo.FULL_INPUT_UGX.toFloat(),
              steps = 12,
            )
          }
        } else {
          Text(
            text = "Full Input Package: ${formatUgx(AgencyInfo.FULL_INPUT_UGX)} (USD $2,000)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it.take(500) },
          label = { Text("Experience / Notes (Optional)") },
          minLines = 2,
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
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
          val trimmedName = name.trim()
          val trimmedPhone = phone.trim()
          val missingDocs = buildList {
            if (fullPhotoBase64.length < 20) add("Full Photo")
            if (passportPhotoBase64.length < 20) add("Passport Photo")
            if (passportDetailsBase64.length < 20) add("Passport Details Page")
          }
          when {
            trimmedName.length < 2 -> validationError = "Please enter your full legal name."
            trimmedPhone.length < 6 -> validationError = "Please enter a valid contact phone number."
            requireAllDocuments && missingDocs.isNotEmpty() -> {
              validationError = "Please upload: ${missingDocs.joinToString(", ")}."
            }
            else -> {
              validationError = null
              onSubmit(
                trimmedName,
                trimmedPhone,
                passport.trim(),
                option,
                if (option == FinancingOption.FULL_INPUT) AgencyInfo.FULL_INPUT_UGX else depositUgx,
                notes.trim(),
                fullPhotoBase64,
                passportPhotoBase64,
                passportDetailsBase64,
              )
            }
          }
        },
        enabled = !isSubmitting && processingSlot == null,
        modifier = Modifier.testTag("form_submit_button"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Submitting...")
        } else {
          Text(if (requireAllDocuments) "Submit Application" else "Save Changes")
        }
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isSubmitting && processingSlot == null,
      ) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun DocumentUploadRow(
  type: ApplicantDocumentType,
  icon: ImageVector,
  base64Data: String,
  isProcessing: Boolean,
  enabled: Boolean,
  buttonTestTag: String,
  onPickClick: () -> Unit,
) {
  val thumbnail = remember(base64Data) {
    DocumentImageProcessor.decodeBase64ToImageBitmap(base64Data)
  }
  val isUploaded = thumbnail != null

  Surface(
    shape = MaterialTheme.shapes.small,
    color = if (isUploaded) VillaEmeraldContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(
      1.dp,
      if (isUploaded) VillaEmerald.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(if (isUploaded) MaterialTheme.colorScheme.surface else VillaSkyContainer),
        contentAlignment = Alignment.Center,
      ) {
        if (isProcessing) {
          CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        } else if (thumbnail != null) {
          Image(
            bitmap = thumbnail,
            contentDescription = "${type.title} preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = VillaDeepBlue,
            modifier = Modifier.size(24.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "${type.title} *",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (isUploaded) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = "Uploaded",
              tint = VillaEmerald,
              modifier = Modifier.size(16.dp),
            )
          }
        }
        Text(
          text = if (isUploaded) "Photo ready for visa filing" else type.requirementHint,
          style = MaterialTheme.typography.bodySmall,
          color = if (isUploaded) VillaEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      OutlinedButton(
        onClick = onPickClick,
        enabled = enabled,
        modifier = Modifier
          .height(48.dp)
          .testTag(buttonTestTag),
        contentPadding = PaddingValues(horizontal = 12.dp),
        shape = MaterialTheme.shapes.small,
      ) {
        Icon(
          imageVector = Icons.Rounded.AddPhotoAlternate,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = if (isUploaded) "Change" else "Upload",
          style = MaterialTheme.typography.labelMedium,
        )
      }
    }
  }
}
