package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class FinancingOption(
  val label: String,
  val summary: String,
  val defaultDepositUgx: Long,
) {
  LOAN(
    label = "Loan Program (From 2M UGX / $500)",
    summary = "Start your 60-day visa process with 2,000,000 UGX (USD $500) deposit; repay balance after deployment.",
    defaultDepositUgx = AgencyInfo.LOAN_MIN_UGX,
  ),
  FULL_INPUT(
    label = "Full Input (8.5M UGX / $2,000)",
    summary = "Complete upfront settlement covering full sponsorship dossier, visa filing, and coordination.",
    defaultDepositUgx = AgencyInfo.FULL_INPUT_UGX,
  );

  companion object {
    fun fromRaw(raw: String): FinancingOption =
      enumValues<FinancingOption>().firstOrNull { it.name == raw } ?: LOAN
  }
}

enum class ApplicationStatus(
  val displayLabel: String,
  val stepIndex: Int,
  val description: String,
) {
  SUBMITTED("Submitted", 1, "Application logged with Kampala & Dubai visa desk"),
  DOCUMENT_REVIEW("Document Review", 2, "Passport, medical & employer offer verification"),
  EMBASSY_PROCESSING("Embassy Processing", 3, "60-day work permit & embassy biometrics window"),
  VISA_APPROVED("Visa Approved", 4, "Visa issued — ready for flight & deployment"),
  WITHDRAWN("Withdrawn", 0, "Application withdrawn by applicant");

  companion object {
    fun fromRaw(raw: String): ApplicationStatus =
      enumValues<ApplicationStatus>().firstOrNull { it.name == raw } ?: SUBMITTED
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val phone: String = "",
  val preferredCountry: String = "",
  val fcmToken: String = "",
  val notificationsEnabled: Boolean = true,
  @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
  @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "displayName" to displayName,
    "email" to email,
    "phone" to phone,
    "preferredCountry" to preferredCountry,
    "fcmToken" to fcmToken,
    "notificationsEnabled" to notificationsEnabled,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class VisaApplication(
  @DocumentId val id: String = "",
  val userId: String = "",
  val jobId: String = "",
  val jobTitle: String = "",
  val companyName: String = "",
  val country: String = "",
  val location: String = "",
  val salaryRange: String = "",
  val applicantName: String = "",
  val applicantPhone: String = "",
  val passportNumber: String = "",
  val financingOption: String = FinancingOption.LOAN.name,
  val depositAmountUgx: Long = AgencyInfo.LOAN_MIN_UGX,
  val status: String = ApplicationStatus.SUBMITTED.name,
  val processingDays: Long = AgencyInfo.PROCESSING_DAYS.toLong(),
  val notes: String = "",
  val fullPhotoBase64: String = "",
  val passportPhotoBase64: String = "",
  val passportDetailsBase64: String = "",
  val interviewSchedule: String = "",
  @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
  @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedStatus: ApplicationStatus
    get() = ApplicationStatus.fromRaw(status)

  val parsedFinancing: FinancingOption
    get() = FinancingOption.fromRaw(financingOption)

  val uploadedDocumentCount: Int
    get() = listOf(fullPhotoBase64, passportPhotoBase64, passportDetailsBase64)
      .count { it.length >= 20 }

  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "jobId" to jobId,
    "jobTitle" to jobTitle,
    "companyName" to companyName,
    "country" to country,
    "location" to location,
    "salaryRange" to salaryRange,
    "applicantName" to applicantName,
    "applicantPhone" to applicantPhone,
    "passportNumber" to passportNumber,
    "financingOption" to financingOption,
    "depositAmountUgx" to depositAmountUgx,
    "status" to status,
    "processingDays" to processingDays,
    "notes" to notes,
    "fullPhotoBase64" to fullPhotoBase64,
    "passportPhotoBase64" to passportPhotoBase64,
    "passportDetailsBase64" to passportDetailsBase64,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}
