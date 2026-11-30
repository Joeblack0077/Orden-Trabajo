package com.example.ui.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    onLoginSuccess: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var email by remember { mutableStateOf("mecanico@sta.pe") }
    var password by remember { mutableStateOf("sta123") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    var isRegisterMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var documentType by remember { mutableStateOf("DNI") }
    var dni by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("STA") }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1E3A8A), // Navy header
                            Color(0xFF0F172A),
                            Color(0xFFF8FAFC)
                        ),
                        startY = 0f,
                        endY = 700f
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                // STA Header Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.15f))
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "SERVICIO TÉCNICO AUTORIZADO (STA)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "ORDEN DE TRABAJO DIGITAL",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Servicio Técnico Autorizado (STA)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Login Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isRegisterMode) "Registro de Nuevo Usuario" else "Acceso al Sistema STA",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = if (isRegisterMode) "Complete sus datos para registrar su cuenta" else "Ingrese su correo y clave autorizada",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        if (isRegisterMode) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("Nombre") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_name_input"),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            // Document Type Selection (DNI / RUC)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        documentType = "DNI"
                                        if (dni.length > 8) dni = dni.take(8)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("register_doc_type_dni"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (documentType == "DNI") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (documentType == "DNI") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text("DNI", fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = { documentType = "RUC" },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("register_doc_type_ruc"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (documentType == "RUC") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (documentType == "RUC") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text("RUC", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            val maxDocLen = if (documentType == "DNI") 8 else 11
                            OutlinedTextField(
                                value = dni,
                                onValueChange = { input ->
                                    val digitsOnly = input.filter { it.isDigit() }
                                    if (digitsOnly.length <= maxDocLen) {
                                        dni = digitsOnly
                                    }
                                },
                                label = { Text(documentType) },
                                placeholder = { Text(if (documentType == "DNI") "8 dígitos" else "11 dígitos") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_dni_input"),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            // Role Selection
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { role = "STA" },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("register_role_sta"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (role == "STA") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (role == "STA") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text("STA")
                                }
                                Button(
                                    onClick = { role = "SUPERVISOR" },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("register_role_supervisor"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (role == "SUPERVISOR") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (role == "SUPERVISOR") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text("Supervisor")
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // Email
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Correo Electrónico") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("email_input"),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Password
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Contraseña") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (passwordVisible) "Ocultar" else "Mostrar"
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("password_input"),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Main submit button
                        Button(
                            onClick = {
                                if (email.isBlank() || password.isBlank()) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Por favor ingrese su correo y contraseña")
                                    }
                                    return@Button
                                }
                                isLoading = true
                                coroutineScope.launch {
                                    if (isRegisterMode) {
                                        val resolvedName = fullName.trim().ifBlank { "Usuario STA" }
                                        val res = authRepository.register(
                                            email = email,
                                            password = password,
                                            fullName = resolvedName,
                                            dni = dni.ifBlank { if (documentType == "DNI") "40001234" else "20123456789" },
                                            role = role,
                                            staName = resolvedName
                                        )
                                        isLoading = false
                                        res.fold(
                                            onSuccess = { onLoginSuccess() },
                                            onFailure = { err -> snackbarHostState.showSnackbar(err.message ?: "Error al registrar") }
                                        )
                                    } else {
                                        val res = authRepository.login(email, password)
                                        isLoading = false
                                        res.fold(
                                            onSuccess = { onLoginSuccess() },
                                            onFailure = { err -> snackbarHostState.showSnackbar(err.message ?: "Error al iniciar sesión") }
                                        )
                                    }
                                }
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("login_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                            } else {
                                Text(
                                    text = if (isRegisterMode) "Crear Cuenta e Ingresar" else "Ingresar al Aplicativo",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        TextButton(
                            onClick = { isRegisterMode = !isRegisterMode }
                        ) {
                            Text(
                                text = if (isRegisterMode) "¿Ya tiene cuenta? Iniciar Sesión" else "¿Nuevo Usuario? Registrarse aquí",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (!isRegisterMode) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Acceso Rápido de Prueba:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        email = "mecanico@sta.pe"
                                        password = "sta123"
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("fill_mechanic_button")
                                ) {
                                    Text("🔧 Mecánico", fontSize = 12.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        email = "supervisor@sta.pe"
                                        password = "admin123"
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("fill_supervisor_button")
                                ) {
                                    Text("📊 Supervisor", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
