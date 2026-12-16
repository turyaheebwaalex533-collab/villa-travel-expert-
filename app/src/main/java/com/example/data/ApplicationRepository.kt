package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AgencyInfo
import com.example.model.ApplicationStatus
import com.example.model.FinancingOption
import com.example.model.JobListing
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.PaymentStatus
import com.example.model.UserProfile
import com.example.model.VisaApplication
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ApplicationRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun observeApplications(userId: String): Flow<List<VisaApplication>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch" }
    val path = "users/$uid/applications"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("applications")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(VisaApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun ensureUserProfile(
    displayName: String,
    email: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val existing = docRef.get().await()
      if (!existing.exists()) {
        val cleanName = displayName.trim().ifBlank { "Villa Applicant" }.take(100)
        val cleanEmail = email.trim().ifBlank { "applicant@villatravel.local" }.take(150)
        val profile = UserProfile(
          userId = uid,
          displayName = cleanName,
          email = cleanEmail,
          phone = "",
          preferredCountry = "",
        )
        docRef.set(profile.toCreateMap()).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateFcmToken(
    token: String,
    notificationsEnabled: Boolean? = null,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val cleanToken = token.trim().take(512)
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val updates = mutableMapOf<String, Any>(
        "fcmToken" to cleanToken,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (notificationsEnabled != null) {
        updates["notificationsEnabled"] = notificationsEnabled
      }
      docRef.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun refreshApplicationsFromServer(userId: String): Result<Int> {
    val path = "users/$userId/applications"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch" }
      val snap = db.collection("users")
        .document(uid)
        .collection("applications")
        .get(Source.SERVER)
        .await()
      Result.success(snap.size())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      Result.failure(e)
    }
  }

  suspend fun submitApplication(
    job: JobListing,
    applicantName: String,
    applicantPhone: String,
    passportNumber: String,
    financingOption: FinancingOption,
    depositAmountUgx: Long,
    notes: String,
    fullPhotoBase64: String,
    passportPhotoBase64: String,
    passportDetailsBase64: String,
  ): Result<String> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/applications"
    return try {
      val uid = requireUserId()
      val cleanName = applicantName.trim()
      val cleanPhone = applicantPhone.trim()
      val cleanPassport = passportNumber.trim().take(30)
      val cleanNotes = notes.trim().take(500)
      require(cleanName.length in 2..100) { "Full name must be between 2 and 100 characters" }
      require(cleanPhone.length in 6..30) { "Phone number must be between 6 and 30 characters" }
      require(depositAmountUgx in AgencyInfo.LOAN_MIN_UGX..AgencyInfo.FULL_INPUT_UGX) {
        "Deposit must be between 2,000,000 UGX and 8,500,000 UGX"
      }
      require(fullPhotoBase64.length in 20..220_000) { "Please upload your Full Photo" }
      require(passportPhotoBase64.length in 20..220_000) { "Please upload your Passport Photo" }
      require(passportDetailsBase64.length in 20..220_000) { "Please upload your Passport Details Page" }

      val docRef = db.collection("users")
        .document(uid)
        .collection("applications")
        .document()
      docPath = docRef.path

      val application = VisaApplication(
        userId = uid,
        jobId = job.id.take(64),
        jobTitle = job.title.take(120),
        companyName = job.companyName.take(120),
        country = job.country.displayName.take(60),
        location = job.fullLocation.take(120),
        salaryRange = job.salaryRange.take(80),
        applicantName = cleanName,
        applicantPhone = cleanPhone,
        passportNumber = cleanPassport,
        financingOption = financingOption.name,
        depositAmountUgx = depositAmountUgx,
        status = ApplicationStatus.SUBMITTED.name,
        processingDays = AgencyInfo.PROCESSING_DAYS.toLong(),
        notes = cleanNotes,
        fullPhotoBase64 = fullPhotoBase64,
        passportPhotoBase64 = passportPhotoBase64,
        passportDetailsBase64 = passportDetailsBase64,
      )
      docRef.set(application.toCreateMap()).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateApplicationDetails(
    applicationId: String,
    applicantName: String,
    applicantPhone: String,
    passportNumber: String,
    financingOption: FinancingOption,
    depositAmountUgx: Long,
    notes: String,
    fullPhotoBase64: String,
    passportPhotoBase64: String,
    passportDetailsBase64: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/applications/$applicationId"
    return try {
      val uid = requireUserId()
      require(applicationId.isNotBlank()) { "Application ID must not be blank" }
      val cleanName = applicantName.trim()
      val cleanPhone = applicantPhone.trim()
      val cleanPassport = passportNumber.trim().take(30)
      val cleanNotes = notes.trim().take(500)
      require(cleanName.length in 2..100) { "Full name must be between 2 and 100 characters" }
      require(cleanPhone.length in 6..30) { "Phone number must be between 6 and 30 characters" }
      require(depositAmountUgx in AgencyInfo.LOAN_MIN_UGX..AgencyInfo.FULL_INPUT_UGX) {
        "Deposit must be between 2,000,000 UGX and 8,500,000 UGX"
      }
      require(fullPhotoBase64.length <= 220_000) { "Full Photo exceeds allowed upload size" }
      require(passportPhotoBase64.length <= 220_000) { "Passport Photo exceeds allowed upload size" }
      require(passportDetailsBase64.length <= 220_000) { "Passport Details Page exceeds allowed upload size" }

      val docRef = db.collection("users")
        .document(uid)
        .collection("applications")
        .document(applicationId)
      docPath = docRef.path

      docRef.update(
        mapOf(
          "applicantName" to cleanName,
          "applicantPhone" to cleanPhone,
          "passportNumber" to cleanPassport,
          "financingOption" to financingOption.name,
          "depositAmountUgx" to depositAmountUgx,
          "notes" to cleanNotes,
          "fullPhotoBase64" to fullPhotoBase64,
          "passportPhotoBase64" to passportPhotoBase64,
          "passportDetailsBase64" to passportDetailsBase64,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun withdrawApplication(
    applicationId: String,
    reason: String = "Withdrawn by applicant",
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/applications/$applicationId"
    return try {
      val uid = requireUserId()
      require(applicationId.isNotBlank()) { "Application ID must not be blank" }
      val docRef = db.collection("users")
        .document(uid)
        .collection("applications")
        .document(applicationId)
      docPath = docRef.path
      docRef.update(
        mapOf(
          "status" to ApplicationStatus.WITHDRAWN.name,
          "notes" to reason.trim().take(500),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteApplication(applicationId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/applications/$applicationId"
    return try {
      val uid = requireUserId()
      require(applicationId.isNotBlank()) { "Application ID must not be blank" }
      val docRef = db.collection("users")
        .document(uid)
        .collection("applications")
        .document(applicationId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  fun observePayments(userId: String): Flow<List<PaymentRecord>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch" }
    val path = "users/$uid/payments"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("payments")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun submitPayment(
    applicationId: String,
    jobTitle: String,
    payerName: String,
    payerPhone: String,
    paymentMethod: PaymentMethod,
    amountUgx: Long,
    transactionRef: String,
  ): Result<String> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments"
    return try {
      val uid = requireUserId()
      val cleanAppId = applicationId.trim().take(128)
      val cleanJobTitle = jobTitle.trim().ifBlank { "Visa Sponsorship Deposit" }.take(120)
      val cleanName = payerName.trim()
      val cleanPhone = payerPhone.trim()
      val cleanRef = transactionRef.trim()
      require(cleanName.length in 2..100) { "Payer name must be between 2 and 100 characters" }
      require(cleanPhone.length in 6..30) { "Mobile Money phone number must be between 6 and 30 characters" }
      require(cleanRef.length in 4..64) { "Transaction Reference ID must be between 4 and 64 characters" }
      require(amountUgx in 500_000L..AgencyInfo.FULL_INPUT_UGX) {
        "Payment amount must be between 500,000 UGX and 8,500,000 UGX"
      }

      val docRef = db.collection("users")
        .document(uid)
        .collection("payments")
        .document()
      docPath = docRef.path

      val payment = PaymentRecord(
        userId = uid,
        applicationId = cleanAppId,
        jobTitle = cleanJobTitle,
        payerName = cleanName,
        payerPhone = cleanPhone,
        paymentMethod = paymentMethod.name,
        amountUgx = amountUgx,
        recipientPhone = AgencyInfo.CONTACT_PHONE,
        recipientName = AgencyInfo.PAYMENT_ACCOUNT_NAME,
        transactionRef = cleanRef,
        status = PaymentStatus.PENDING_VERIFICATION.name,
      )
      docRef.set(payment.toCreateMap()).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updatePaymentConfirmation(
    paymentId: String,
    payerPhone: String,
    paymentMethod: PaymentMethod,
    transactionRef: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments/$paymentId"
    return try {
      val uid = requireUserId()
      require(paymentId.isNotBlank()) { "Payment ID must not be blank" }
      val cleanPhone = payerPhone.trim()
      val cleanRef = transactionRef.trim()
      require(cleanPhone.length in 6..30) { "Mobile Money phone number must be between 6 and 30 characters" }
      require(cleanRef.length in 4..64) { "Transaction ID must be between 4 and 64 characters" }

      val docRef = db.collection("users")
        .document(uid)
        .collection("payments")
        .document(paymentId)
      docPath = docRef.path
      docRef.update(
        mapOf(
          "payerPhone" to cleanPhone,
          "paymentMethod" to paymentMethod.name,
          "transactionRef" to cleanRef,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun cancelPayment(paymentId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments/$paymentId"
    return try {
      val uid = requireUserId()
      require(paymentId.isNotBlank()) { "Payment ID must not be blank" }
      val docRef = db.collection("users")
        .document(uid)
        .collection("payments")
        .document(paymentId)
      docPath = docRef.path
      docRef.update(
        mapOf(
          "status" to PaymentStatus.CANCELLED.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deletePayment(paymentId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments/$paymentId"
    return try {
      val uid = requireUserId()
      require(paymentId.isNotBlank()) { "Payment ID must not be blank" }
      val docRef = db.collection("users")
        .document(uid)
        .collection("payments")
        .document(paymentId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }
}
