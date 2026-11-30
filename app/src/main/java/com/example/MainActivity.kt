package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.example.data.local.AppDatabase
import com.example.data.repository.AuthRepository
import com.example.data.repository.WorkOrderRepository
import com.example.ui.navigation.AppNavigation
import com.example.ui.theme.MyApplicationTheme
import com.example.util.InactivityMonitor
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private lateinit var database: AppDatabase
    private lateinit var authRepository: AuthRepository
    private lateinit var workOrderRepository: WorkOrderRepository

    private var showSessionClosedDialog by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        database = AppDatabase.getInstance(applicationContext)
        authRepository = AuthRepository(database)
        workOrderRepository = WorkOrderRepository(database)

        InactivityMonitor.reset()

        setContent {
            MyApplicationTheme {
                val currentUser by authRepository.currentUser.collectAsState()
                var showInactivityWarning by remember { mutableStateOf(false) }
                var countdownSeconds by remember { mutableIntStateOf(15) }

                LaunchedEffect(currentUser?.id) {
                    if (currentUser == null) {
                        showInactivityWarning = false
                    } else {
                        showSessionClosedDialog = false
                        InactivityMonitor.reset()
                        while (true) {
                            val remMs = InactivityMonitor.remainingMs()
                            if (remMs <= 0L) {
                                showInactivityWarning = false
                                logoutForInactivity()
                                break
                            } else if (remMs <= InactivityMonitor.WARNING_THRESHOLD_MS) {
                                countdownSeconds = ((remMs + 999L) / 1000L).toInt()
                                showInactivityWarning = true
                            } else {
                                showInactivityWarning = false
                            }
                            delay(1000L)
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(
                        authRepository = authRepository,
                        workOrderRepository = workOrderRepository
                    )

                    if (showInactivityWarning && currentUser != null) {
                        AlertDialog(
                            onDismissRequest = {
                                InactivityMonitor.recordInteraction()
                                showInactivityWarning = false
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = "Alerta de inactividad",
                                    tint = Color(0xFFD97706)
                                )
                            },
                            title = {
                                Text("Inactividad detectada")
                            },
                            text = {
                                Text(
                                    "Su sesión se cerrará automáticamente en ${countdownSeconds}s por 3 minutos de inactividad."
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        InactivityMonitor.recordInteraction()
                                        showInactivityWarning = false
                                    },
                                    modifier = Modifier.testTag("inactivity_continue_button")
                                ) {
                                    Text("Continuar usando")
                                }
                            }
                        )
                    }

                    if (showSessionClosedDialog && currentUser == null) {
                        AlertDialog(
                            onDismissRequest = { showSessionClosedDialog = false },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.LockClock,
                                    contentDescription = "Sesión cerrada por inactividad",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            title = {
                                Text("Sesión cerrada por inactividad")
                            },
                            text = {
                                Text(
                                    "Su sesión se cerró automáticamente tras 3 minutos de inactividad. Ingrese nuevamente con su correo y contraseña."
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = { showSessionClosedDialog = false },
                                    modifier = Modifier.testTag("session_closed_accept_button")
                                ) {
                                    Text("Aceptar")
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (::authRepository.isInitialized && authRepository.currentUser.value != null) {
            InactivityMonitor.recordInteraction()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::authRepository.isInitialized && authRepository.currentUser.value != null && InactivityMonitor.isExpired()) {
            logoutForInactivity()
        }
    }

    private fun logoutForInactivity() {
        if (isFinishing || isDestroyed) return
        if (authRepository.currentUser.value == null) return
        authRepository.logout()
        showSessionClosedDialog = true
        Toast.makeText(
            applicationContext,
            "Sesión cerrada por 3 minutos de inactividad. Ingrese con su correo y contraseña.",
            Toast.LENGTH_LONG
        ).show()
    }
}

