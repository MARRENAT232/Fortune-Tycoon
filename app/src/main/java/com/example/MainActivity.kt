package com.example

import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CloudSaveRepository
import com.example.ui.GameViewModel
import com.example.ui.authStateFlow
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainScreenContainer
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private const val AUTH_PREFS_NAME = "OligarchPromoPrefs"
private const val KEY_GUEST_MODE = "is_guest_mode"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FortuneTycoonAppRoot()
        }
    }
}

@Composable
private fun FortuneTycoonAppRoot() {
    val appContext = LocalContext.current.applicationContext as Application
    val prefs = remember(appContext) {
        appContext.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE)
    }
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsState(initial = auth.currentUser)
    var allowAutoSignIn by remember { mutableStateOf(true) }
    var isGuestMode by remember { mutableStateOf(prefs.getBoolean(KEY_GUEST_MODE, false)) }

    LaunchedEffect(currentUser) {
        if (currentUser != null && isGuestMode) {
            isGuestMode = false
            prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
        }
    }

    val user = currentUser
    when {
        user != null -> {
            val cloudSaveRepository = remember(user.uid) { CloudSaveRepository(appContext) }
            key(user.uid) {
                val gameViewModel: GameViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            GameViewModel(
                                application = appContext,
                                cloudSaveRepository = cloudSaveRepository,
                                currentUserId = user.uid,
                                currentUserEmail = user.email
                            )
                        }
                    }
                )
                MainScreenContainer(
                    viewModel = gameViewModel,
                    onBeforeSignOut = {
                        allowAutoSignIn = false
                        isGuestMode = false
                        prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
                        gameViewModel.prepareForSignOut()
                    }
                )
            }
        }

        isGuestMode -> {
            key("guest_local") {
                val guestViewModel: GameViewModel = viewModel(
                    key = "guest_local",
                    factory = viewModelFactory {
                        initializer {
                            GameViewModel(
                                application = appContext,
                                cloudSaveRepository = null,
                                currentUserId = null,
                                currentUserEmail = null
                            )
                        }
                    }
                )
                MainScreenContainer(
                    viewModel = guestViewModel,
                    onBeforeSignOut = {
                        allowAutoSignIn = false
                        isGuestMode = false
                        prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
                    }
                )
            }
        }

        else -> {
            AuthScreen(
                allowAutoSignIn = allowAutoSignIn,
                onAuthSuccess = {
                    allowAutoSignIn = true
                    isGuestMode = false
                    prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
                },
                onGuestModeConfirmed = {
                    isGuestMode = true
                    prefs.edit().putBoolean(KEY_GUEST_MODE, true).apply()
                }
            )
        }
    }
}
