package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class PaymentMethod(
  val displayLabel: String,
  val shortLabel: String,
  val ussdPrefix: String,
) {
  MTN_MOMO("MTN Mobile Money", "MTN MoMo", "*165*1*1*0776854853"),
  AIRTEL_MONEY("Airtel Money", "Airtel Money", "*185*1*1*0776854853");

  companion object {
    fun fromRaw(raw: String): PaymentMethod =
      enumValues<PaymentMethod>().firstOrNull { it.name == raw } ?: MTN_MOMO
  }
}

enum class PaymentStatus(val displayLabel: String) {
  PENDING_VERIFICATION("Pending Confirmation"),
  VERIFIED("Confirmed"),
  CANCELLED("Cancelled");

  companion object {
    fun fromRaw(raw: String): PaymentStatus =
      enumValues<PaymentStatus>().firstOrNull { it.name == raw } ?: PENDING_VERIFICATION
  }
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val applicationId: String = "",
  val jobTitle: String = "",
  val payerName: String = "",
  val payerPhone: String = "",
  val paymentMethod: String = PaymentMethod.MTN_MOMO.name,
  val amountUgx: Long = AgencyInfo.LOAN_MIN_UGX,
  val recipientPhone: String = AgencyInfo.CONTACT_PHONE,
  val recipientName: String = AgencyInfo.PAYMENT_ACCOUNT_NAME,
  val transactionRef: String = "",
  val status: String = PaymentStatus.PENDING_VERIFICATION.name,
  @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
  @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedMethod: PaymentMethod
    get() = PaymentMethod.fromRaw(paymentMethod)

  val parsedStatus: PaymentStatus
    get() = PaymentStatus.fromRaw(status)

  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "applicationId" to applicationId,
    "jobTitle" to jobTitle,
    "payerName" to payerName,
    "payerPhone" to payerPhone,
    "paymentMethod" to paymentMethod,
    "amountUgx" to amountUgx,
    "recipientPhone" to recipientPhone,
    "recipientName" to recipientName,
    "transactionRef" to transactionRef,
    "status" to status,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}
