package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.AuthScreen
import com.example.data.NetworkMonitor
import com.example.notifications.NotificationHelper
import com.example.ui.MainAppShell
import com.example.ui.OfflineErrorScreen
import com.example.ui.theme.VillaTravelTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    NotificationHelper.ensureChannels(this)
    enableEdgeToEdge()
    setContent {
      VillaTravelTheme {
        VillaTravelRoot()
      }
    }
  }
}

@Composable
fun VillaTravelRoot() {
  val context = LocalContext.current
  val networkMonitor = remember(context) { NetworkMonitor(context) }

  DisposableEffect(networkMonitor) {
    onDispose { networkMonitor.unregister() }
  }

  val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle()

  if (!isOnline) {
    OfflineErrorScreen(
      onRetryConnection = { networkMonitor.recheckNow() },
    )
  } else {
    AuthenticatedAppContent(
      onRefreshConnection = { networkMonitor.recheckNow() },
    )
  }
}

@Composable
fun AuthenticatedAppContent(
  onRefreshConnection: () -> Unit,
) {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = { currentUser = Firebase.auth.currentUser },
      onRefreshConnection = onRefreshConnection,
    )
  } else {
    key(user.uid) {
      MainAppShell(
        currentUserId = user.uid,
        userDisplayName = user.displayName.orEmpty(),
        userEmail = user.email.orEmpty(),
        onSignedOut = { currentUser = null },
      )
    }
  }
}
