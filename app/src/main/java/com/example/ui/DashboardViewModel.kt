package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ApplicationRepository
import com.example.model.FinancingOption
import com.example.model.JobCatalog
import com.example.model.JobListing
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.TargetCountry
import com.example.model.VisaApplication
import com.example.notifications.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

class DashboardViewModel(
  private val repository: ApplicationRepository,
  val currentUserId: String,
  val userDisplayName: String,
  val userEmail: String,
) : ViewModel() {

  val applicationsState: StateFlow<UiState<List<VisaApplication>>> =
    repository.observeApplications(currentUserId)
      .map<List<VisaApplication>, UiState<List<VisaApplication>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing applications", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load visa applications"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private val _selectedCountry = MutableStateFlow<TargetCountry?>(null)
  val selectedCountry: StateFlow<TargetCountry?> = _selectedCountry.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _selectedJob = MutableStateFlow<JobListing?>(null)
  val selectedJob: StateFlow<JobListing?> = _selectedJob.asStateFlow()

  private val _isRefreshing = MutableStateFlow(false)
  val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  val paymentsState: StateFlow<UiState<List<PaymentRecord>>> =
    repository.observePayments(currentUserId)
      .map<List<PaymentRecord>, UiState<List<PaymentRecord>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing payments", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load payments"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private val _lastSyncedLabel = MutableStateFlow("Live sync active")
  val lastSyncedLabel: StateFlow<String> = _lastSyncedLabel.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureUserProfile(userDisplayName, userEmail)
      syncFcmRegistration(showConfirmation = false)
    }
  }

  fun syncPushNotifications(showConfirmation: Boolean = true) {
    viewModelScope.launch {
      repository.ensureUserProfile(userDisplayName, userEmail)
      syncFcmRegistration(showConfirmation = showConfirmation)
    }
  }

  private suspend fun syncFcmRegistration(showConfirmation: Boolean) {
    try {
      val token = Firebase.messaging.token.await()
      Firebase.messaging.subscribeToTopic(NotificationHelper.TOPIC_VISA_UPDATES).await()
      val result = repository.updateFcmToken(token = token, notificationsEnabled = true)
      if (showConfirmation) {
        result.fold(
          onSuccess = {
            _snackbarMessage.value = "Push alerts enabled for visa status & interview updates"
          },
          onFailure = { error ->
            _snackbarMessage.value = error.localizedMessage ?: "Failed to save notification token"
          },
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "FCM registration deferred (check Google Play services / Firebase Console FCM setup)", e)
      if (showConfirmation) {
        _snackbarMessage.value = "Notification permission granted; device push sync requires Google Play services / Firebase Console FCM."
      }
    }
  }

  fun selectCountryFilter(country: TargetCountry?) {
    _selectedCountry.value = country
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun openJobDetails(job: JobListing) {
    _selectedJob.value = job
  }

  fun closeJobDetails() {
    _selectedJob.value = null
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun filteredJobs(query: String, country: TargetCountry?): List<JobListing> {
    val q = query.trim().lowercase()
    return JobCatalog.allJobs.filter { job ->
      val countryMatches = country == null || job.country == country
      val queryMatches = q.isEmpty() ||
        job.title.lowercase().contains(q) ||
        job.companyName.lowercase().contains(q) ||
        job.cityLocation.lowercase().contains(q) ||
        job.country.displayName.lowercase().contains(q) ||
        job.category.label.lowercase().contains(q)
      countryMatches && queryMatches
    }
  }

  fun refreshDashboard() {
    if (_isRefreshing.value) return
    viewModelScope.launch {
      _isRefreshing.value = true
      val result = repository.refreshApplicationsFromServer(currentUserId)
      _isRefreshing.value = false
      result.fold(
        onSuccess = { count ->
          val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
          _lastSyncedLabel.value = "Synced at $time"
          _snackbarMessage.value = "Dashboard refreshed ($count application${if (count == 1) "" else "s"} synced)"
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "Refresh failed. Please check connection."
        },
      )
    }
  }

  fun submitApplication(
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
    onSuccess: () -> Unit,
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.submitApplication(
        job = job,
        applicantName = applicantName,
        applicantPhone = applicantPhone,
        passportNumber = passportNumber,
        financingOption = financingOption,
        depositAmountUgx = depositAmountUgx,
        notes = notes,
        fullPhotoBase64 = fullPhotoBase64,
        passportPhotoBase64 = passportPhotoBase64,
        passportDetailsBase64 = passportDetailsBase64,
      )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Application & 3 photos submitted for ${job.title} (${job.country.displayName})"
          onSuccess()
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "Could not submit application"
        },
      )
    }
  }

  fun updateApplication(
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
    onSuccess: () -> Unit,
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.updateApplicationDetails(
        applicationId = applicationId,
        applicantName = applicantName,
        applicantPhone = applicantPhone,
        passportNumber = passportNumber,
        financingOption = financingOption,
        depositAmountUgx = depositAmountUgx,
        notes = notes,
        fullPhotoBase64 = fullPhotoBase64,
        passportPhotoBase64 = passportPhotoBase64,
        passportDetailsBase64 = passportDetailsBase64,
      )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Application details & photos updated"
          onSuccess()
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "Failed to update application"
        },
      )
    }
  }

  fun withdrawApplication(applicationId: String) {
    viewModelScope.launch {
      val result = repository.withdrawApplication(applicationId)
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Application marked as withdrawn"
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "Unable to withdraw application"
        },
      )
    }
  }

  fun deleteApplication(applicationId: String) {
    viewModelScope.launch {
      val result = repository.deleteApplication(applicationId)
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Application removed from dashboard"
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "Unable to delete application"
        },
      )
    }
  }

  fun submitPayment(
    applicationId: String,
    jobTitle: String,
    payerName: String,
    payerPhone: String,
    paymentMethod: PaymentMethod,
    amountUgx: Long,
    transactionRef: String,
    onSuccess: () -> Unit,
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.submitPayment(
        applicationId = applicationId,
        jobTitle = jobTitle,
        payerName = payerName,
        payerPhone = payerPhone,
        paymentMethod = paymentMethod,
        amountUgx = amountUgx,
        transactionRef = transactionRef,
      )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Transaction ID $transactionRef submitted for confirmation"
          onSuccess()
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "Could not save payment"
        },
      )
    }
  }

  fun updatePaymentConfirmation(
    paymentId: String,
    payerPhone: String,
    paymentMethod: PaymentMethod,
    transactionRef: String,
    onSuccess: () -> Unit,
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.updatePaymentConfirmation(
        paymentId = paymentId,
        payerPhone = payerPhone,
        paymentMethod = paymentMethod,
        transactionRef = transactionRef,
      )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Transaction ID updated to $transactionRef for confirmation"
          onSuccess()
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "Unable to update Transaction ID"
        },
      )
    }
  }

  fun cancelPayment(paymentId: String) {
    viewModelScope.launch {
      val result = repository.cancelPayment(paymentId)
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Payment submission cancelled"
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "Unable to cancel payment"
        },
      )
    }
  }

  fun deletePayment(paymentId: String) {
    viewModelScope.launch {
      val result = repository.deletePayment(paymentId)
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Payment entry removed"
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "Unable to remove payment"
        },
      )
    }
  }

  private companion object {
    const val TAG = "DashboardVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
