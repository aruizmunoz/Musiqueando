package com.project.musiqueAndo.screens.signup

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.firestore
import com.project.musiqueAndo.R
import com.project.musiqueAndo.Routes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignUpScreen(navController: NavController) {

    val auth: FirebaseAuth = FirebaseAuth.getInstance()

    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Estados de UI
    var isLoading by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var dialogMessage by remember { mutableStateOf("") }
    var isSuccess by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFEFCE9))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()), // Por si el teclado tapa algo
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Logo
            Image(
                painter = painterResource(id = R.drawable.musiqueando),
                contentDescription = "Sign Up Logo",
                modifier = Modifier
                    .size(180.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Fit
            )

            Text(
                text = "Crear Cuenta",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFD2075)
            )

            Text(
                text = "Únete a Musique&Do hoy mismo",
                fontSize = 14.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Campo Email
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFFFD2075)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFFD2075),
                    focusedLabelColor = Color(0xFFFD2075)
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Campo Username
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Nombre de usuario") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFFFD2075)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFFD2075),
                    focusedLabelColor = Color(0xFFFD2075)
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Campo Password
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Contraseña") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFFD2075)) },
                visualTransformation = PasswordVisualTransformation(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFFD2075),
                    focusedLabelColor = Color(0xFFFD2075)
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Campo Confirmar Password
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text("Confirmar Contraseña") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFFFD2075)) },
                visualTransformation = PasswordVisualTransformation(),
                isError = confirmPassword.isNotEmpty() && password != confirmPassword,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFFD2075),
                    focusedLabelColor = Color(0xFFFD2075)
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Botón Sign Up
            Button(
                onClick = {
                    if (email.isBlank() || username.isBlank() || password.isBlank()) {
                        dialogMessage = "Por favor, rellena todos los campos"
                        isSuccess = false
                        showDialog = true
                    } else if (password != confirmPassword) {
                        dialogMessage = "Las contraseñas no coinciden"
                        isSuccess = false
                        showDialog = true
                    } else {
                        isLoading = true
                        auth.createUserWithEmailAndPassword(email, password)
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    val currentUser = auth.currentUser
                                    currentUser?.sendEmailVerification()

                                    // Guardar en Firestore
                                    val db = Firebase.firestore
                                    val user = hashMapOf(
                                        "id" to (currentUser?.uid ?: ""),
                                        "email" to email,
                                        "username" to username
                                    )

                                    db.collection("users").document(currentUser?.uid ?: "")
                                        .set(user)
                                        .addOnSuccessListener {
                                            isLoading = false // Detenemos la carga aquí
                                            dialogMessage = "¡Cuenta creada con éxito! Por favor, verifica tu correo."
                                            isSuccess = true
                                            showDialog = true
                                        }
                                        .addOnFailureListener { e ->
                                            isLoading = false // Detenemos la carga si falla Firestore
                                            dialogMessage = "Error al guardar perfil: ${e.message}"
                                            isSuccess = false
                                            showDialog = true
                                        }
                                } else {
                                    isLoading = false // Detenemos la carga si falla Auth
                                    dialogMessage = task.exception?.message ?: "Error al registrarse"
                                    isSuccess = false
                                    showDialog = true
                                }
                            }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFD2075)),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Registrarme", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Volver al Login
            Row {
                Text(text = "¿Ya tienes cuenta? ")
                Text(
                    text = "Inicia sesión",
                    modifier = Modifier.clickable {
                        navController.popBackStack() // Mejor que navigate para no acumular pantallas
                    },
                    color = Color(0xFFFD2075),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Dialog de Información (Error o Éxito)
    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                showDialog = false
                if (isSuccess) navController.navigate(Routes.LoginScreen)
            },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    if (isSuccess) navController.navigate(Routes.LoginScreen)
                }) {
                    Text("Entendido", color = Color(0xFFFD2075))
                }
            },
            icon = {
                if (isSuccess) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF4CAF50), // Color verde para el éxito
                        modifier = Modifier.size(48.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color.Red,
                        modifier = Modifier.size(48.dp)
                    )
                }
            },
            title = {
                Text(
                    text = if (isSuccess) "¡Registro Completado!" else "Atención",
                    fontWeight = FontWeight.Bold
                )
            },
            text = { Text(dialogMessage) },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White
        )
    }
}