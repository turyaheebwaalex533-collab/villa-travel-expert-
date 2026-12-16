package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.ApplicationRepository
import com.example.model.AgencyInfo
import com.example.model.FinancingOption
import com.example.model.PaymentRecord
import com.example.model.VisaApplication
import com.example.notifications.NotificationHelper
import com.example.ui.screens.ApplicationFormDialog
import com.example.ui.screens.DashboardTab
import com.example.ui.screens.EditTransactionIdDialog
import com.example.ui.screens.FinancingOfficesTab
import com.example.ui.screens.JobDetailScreen
import com.example.ui.screens.JobsTab
import com.example.ui.screens.LoanCalculatorDialog
import com.example.ui.screens.PayNowDialog
import com.google.firebase.firestore.FirebaseFirestore

private data class PayNowTarget(
  val applicationId: String,
  val jobTitle: String,
  val amountUgx: Long,
  val phone: String,
)

enum class MainTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  DASHBOARD("Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
  JOBS("Jobs", Icons.Filled.Work, Icons.Outlined.WorkOutline),
  FINANCING("Loans & Offices", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(
  currentUserId: String,
  userDisplayName: String,
  userEmail: String,
  onSignedOut: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: DashboardViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        DashboardViewModel(
          repository = ApplicationRepository(db),
          currentUserId = currentUserId,
          userDisplayName = userDisplayName,
          userEmail = userEmail,
        )
      }
    },
  )

  val applicationsState by viewModel.applicationsState.collectAsStateWithLifecycle()
  val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
  val selectedCountry by viewModel.selectedCountry.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val selectedJob by viewModel.selectedJob.collectAsStateWithLifecycle()
  val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
  val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
  val lastSyncedLabel by viewModel.lastSyncedLabel.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  var activeTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
  var showApplyDialogForSelectedJob by remember { mutableStateOf(false) }
  var editingApplication by remember { mutableStateOf<VisaApplication?>(null) }
  var editingPayment by remember { mutableStateOf<PaymentRecord?>(null) }
  var payNowTarget by remember { mutableStateOf<PayNowTarget?>(null) }
  var showLoanCalculator by remember { mutableStateOf(false) }
  var notificationsPermitted by remember {
    mutableStateOf(NotificationHelper.hasNotificationPermission(context))
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    notificationsPermitted = granted || NotificationHelper.hasNotificationPermission(context)
    if (notificationsPermitted) {
      viewModel.syncPushNotifications(showConfirmation = true)
    }
  }

  // Trigger instant local notification if an active application's status or interviewSchedule updates while observing
  var knownSnapshots by remember { mutableStateOf<Map<String, Pair<String, String>>?>(null) }
  LaunchedEffect(applicationsState) {
    val currentApps = (applicationsState as? UiState.Success)?.data ?: return@LaunchedEffect
    val previous = knownSnapshots
    val nextMap = currentApps.associate { it.id to (it.status to it.interviewSchedule) }
    if (previous != null) {
      currentApps.forEach { app ->
        val prev = previous[app.id]
        if (prev != null) {
          val (prevStatus, prevInterview) = prev
          if (app.interviewSchedule.isNotBlank() && app.interviewSchedule != prevInterview) {
            NotificationHelper.showStatusOrInterviewNotification(
              context = context,
              title = "Interview Scheduled: ${app.jobTitle}",
              message = "Your ${app.country} interview is scheduled for ${app.interviewSchedule}.",
              isInterview = true,
              notificationId = ("interview_${app.id}").hashCode(),
            )
          } else if (app.status != prevStatus) {
            NotificationHelper.showStatusOrInterviewNotification(
              context = context,
              title = "Application Status Updated",
              message = "${app.jobTitle} (${app.country}) is now: ${app.parsedStatus.displayLabel}.",
              isInterview = false,
              notificationId = ("status_${app.id}").hashCode(),
            )
          }
        }
      }
    }
    knownSnapshots = nextMap
  }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  val filteredJobs = remember(searchQuery, selectedCountry) {
    viewModel.filteredJobs(searchQuery, selectedCountry)
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = if (selectedJob != null && activeTab == MainTab.JOBS) {
                selectedJob!!.country.displayName
              } else {
                AgencyInfo.BRAND_NAME
              },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          actions = {
            IconButton(
              onClick = { viewModel.refreshDashboard() },
              enabled = !isRefreshing,
              modifier = Modifier.testTag("top_bar_refresh_button"),
            ) {
              if (isRefreshing) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = "Refresh applications and status",
                )
              }
            }
            IconButton(
              onClick = {
                signOutUser(
                  credentialManager = credentialManager,
                  scope = scope,
                  onSignOutComplete = onSignedOut,
                )
              },
              modifier = Modifier.testTag("top_bar_sign_out_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.Logout,
                contentDescription = "Sign out",
              )
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
          ),
        )
      },
      bottomBar = {
        if (!useNavigationRail && selectedJob == null) {
          NavigationBar {
            MainTab.entries.forEach { tab ->
              val selected = activeTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = {
                  activeTab = tab
                  if (tab != MainTab.JOBS) viewModel.closeJobDetails()
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label, maxLines = 1) },
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavigationRail) {
          NavigationRail {
            MainTab.entries.forEach { tab ->
              val selected = activeTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = {
                  activeTab = tab
                  if (tab != MainTab.JOBS) viewModel.closeJobDetails()
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label, maxLines = 1) },
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f)) {
          when (activeTab) {
            MainTab.DASHBOARD -> {
              DashboardTab(
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                lastSyncedLabel = lastSyncedLabel,
                notificationsPermitted = notificationsPermitted,
                applicationsState = applicationsState,
                paymentsState = paymentsState,
                onBrowseJobs = {
                  viewModel.closeJobDetails()
                  activeTab = MainTab.JOBS
                },
                onOpenLoanCalculator = { showLoanCalculator = true },
                onEnablePushNotifications = {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsPermitted) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  } else {
                    viewModel.syncPushNotifications(showConfirmation = true)
                  }
                },
                onOpenPayNow = { appId, jobTitle, amountUgx, phone ->
                  payNowTarget = PayNowTarget(appId, jobTitle, amountUgx, phone)
                },
                onRefresh = { viewModel.refreshDashboard() },
                onEditApplication = { app -> editingApplication = app },
                onWithdrawApplication = { id -> viewModel.withdrawApplication(id) },
                onDeleteApplication = { id -> viewModel.deleteApplication(id) },
                onEditPayment = { payment -> editingPayment = payment },
                onCancelPayment = { id -> viewModel.cancelPayment(id) },
                onDeletePayment = { id -> viewModel.deletePayment(id) },
              )
            }

            MainTab.JOBS -> {
              val detailJob = selectedJob
              if (detailJob != null) {
                JobDetailScreen(
                  job = detailJob,
                  onBack = { viewModel.closeJobDetails() },
                  onOpenApplyForm = { showApplyDialogForSelectedJob = true },
                  onPayNow = {
                    payNowTarget = PayNowTarget(
                      applicationId = "",
                      jobTitle = "${detailJob.title} (${detailJob.country.displayName})",
                      amountUgx = AgencyInfo.LOAN_MIN_UGX,
                      phone = "+256",
                    )
                  },
                )
              } else {
                JobsTab(
                  jobs = filteredJobs,
                  selectedCountry = selectedCountry,
                  searchQuery = searchQuery,
                  onSelectCountry = { viewModel.selectCountryFilter(it) },
                  onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                  onJobClick = { viewModel.openJobDetails(it) },
                )
              }
            }

            MainTab.FINANCING -> {
              FinancingOfficesTab(
                onPayNow = { depositUgx ->
                  payNowTarget = PayNowTarget(
                    applicationId = "",
                    jobTitle = "Visa & Loan Sponsorship Deposit",
                    amountUgx = depositUgx,
                    phone = "+256",
                  )
                },
              )
            }
          }
        }
      }
    }
  }

  val jobToApply = selectedJob
  if (showApplyDialogForSelectedJob && jobToApply != null) {
    ApplicationFormDialog(
      title = "Apply: ${jobToApply.title}",
      subtitle = "${jobToApply.companyName} • ${jobToApply.fullLocation} • 60-Day Processing",
      initialName = userDisplayName,
      initialPhone = "+256",
      initialPassport = "",
      initialOption = FinancingOption.LOAN,
      initialDepositUgx = AgencyInfo.LOAN_MIN_UGX,
      initialNotes = "",
      requireAllDocuments = true,
      isSubmitting = isSubmitting,
      onDismiss = { showApplyDialogForSelectedJob = false },
      onSubmit = { name, phone, passport, option, depositUgx, notes, fullPhoto, passportPhoto, passportDetails ->
        viewModel.submitApplication(
          job = jobToApply,
          applicantName = name,
          applicantPhone = phone,
          passportNumber = passport,
          financingOption = option,
          depositAmountUgx = depositUgx,
          notes = notes,
          fullPhotoBase64 = fullPhoto,
          passportPhotoBase64 = passportPhoto,
          passportDetailsBase64 = passportDetails,
          onSuccess = {
            showApplyDialogForSelectedJob = false
            viewModel.closeJobDetails()
            activeTab = MainTab.DASHBOARD
          },
        )
      },
    )
  }

  val appToEdit = editingApplication
  if (appToEdit != null) {
    ApplicationFormDialog(
      title = "Update Application",
      subtitle = "${appToEdit.jobTitle} • ${appToEdit.location}",
      initialName = appToEdit.applicantName,
      initialPhone = appToEdit.applicantPhone,
      initialPassport = appToEdit.passportNumber,
      initialOption = appToEdit.parsedFinancing,
      initialDepositUgx = appToEdit.depositAmountUgx,
      initialNotes = appToEdit.notes,
      initialFullPhotoBase64 = appToEdit.fullPhotoBase64,
      initialPassportPhotoBase64 = appToEdit.passportPhotoBase64,
      initialPassportDetailsBase64 = appToEdit.passportDetailsBase64,
      requireAllDocuments = false,
      isSubmitting = isSubmitting,
      onDismiss = { editingApplication = null },
      onSubmit = { name, phone, passport, option, depositUgx, notes, fullPhoto, passportPhoto, passportDetails ->
        viewModel.updateApplication(
          applicationId = appToEdit.id,
          applicantName = name,
          applicantPhone = phone,
          passportNumber = passport,
          financingOption = option,
          depositAmountUgx = depositUgx,
          notes = notes,
          fullPhotoBase64 = fullPhoto,
          passportPhotoBase64 = passportPhoto,
          passportDetailsBase64 = passportDetails,
          onSuccess = { editingApplication = null },
        )
      },
    )
  }

  val payTarget = payNowTarget
  if (payTarget != null) {
    PayNowDialog(
      initialApplicationId = payTarget.applicationId,
      initialJobTitle = payTarget.jobTitle,
      initialPayerName = userDisplayName,
      initialPayerPhone = payTarget.phone,
      initialAmountUgx = payTarget.amountUgx,
      isSubmitting = isSubmitting,
      onDismiss = { payNowTarget = null },
      onSubmitPayment = { appId, jobTitle, payerName, payerPhone, method, amountUgx, txRef ->
        viewModel.submitPayment(
          applicationId = appId,
          jobTitle = jobTitle,
          payerName = payerName,
          payerPhone = payerPhone,
          paymentMethod = method,
          amountUgx = amountUgx,
          transactionRef = txRef,
          onSuccess = {
            payNowTarget = null
            activeTab = MainTab.DASHBOARD
          },
        )
      },
    )
  }

  val paymentToEdit = editingPayment
  if (paymentToEdit != null) {
    EditTransactionIdDialog(
      payment = paymentToEdit,
      isSubmitting = isSubmitting,
      onDismiss = { editingPayment = null },
      onSaveConfirmation = { paymentId, payerPhone, method, txRef ->
        viewModel.updatePaymentConfirmation(
          paymentId = paymentId,
          payerPhone = payerPhone,
          paymentMethod = method,
          transactionRef = txRef,
          onSuccess = { editingPayment = null },
        )
      },
    )
  }

  if (showLoanCalculator) {
    LoanCalculatorDialog(
      onDismiss = { showLoanCalculator = false },
      onStartLoanDeposit = { depositUgx ->
        payNowTarget = PayNowTarget(
          applicationId = "",
          jobTitle = "Visa & Loan Sponsorship Deposit",
          amountUgx = depositUgx,
          phone = "+256",
        )
      },
    )
  }
}
