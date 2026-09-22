package com.project.musiqueAndo.screens.login

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.google.firebase.auth.FirebaseAuth
import com.project.musiqueAndo.R
import com.project.musiqueAndo.Routes
import com.project.musiqueAndo.screens.homeScreens.HomeActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(navController: NavController) {
    val auth: FirebaseAuth = FirebaseAuth.getInstance()
    val context = LocalContext.current
    val sharedPref = remember { context.getSharedPreferences("loginPrefs", Context.MODE_PRIVATE) }

    // Estados para los campos (cargamos datos guardados si existen)
    var email by remember { mutableStateOf(sharedPref.getString("savedEmail", "") ?: "") }
    var password by remember { mutableStateOf(sharedPref.getString("savedPassword", "") ?: "") }
    var rememberMe by remember { mutableStateOf(sharedPref.getBoolean("rememberMe", false)) }

    // Estados para errores y carga
    var isLoading by remember { mutableStateOf(false) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFEFCE9))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.musiqueando),
                contentDescription = "Login Logo",
                modifier = Modifier
                    .size(220.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Fit
            )

            Text(
                text = "Musique&Do",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFD2075)
            )

            Text(
                text = "Tu red social musical",
                fontSize = 14.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(32.dp))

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

            Spacer(modifier = Modifier.height(16.dp))

            // Campo Password
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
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

            // Fila de "Recordarme"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = rememberMe,
                    onCheckedChange = { rememberMe = it },
                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFFFD2075))
                )
                Text(
                    text = "Recordar datos",
                    color = Color.Gray,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { rememberMe = !rememberMe }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Botón de Login
            Button(
                onClick = {
                    if (email.isBlank() || password.isBlank()) {
                        errorMessage = "Por favor, rellena todos los campos"
                        showErrorDialog = true
                    } else {
                        isLoading = true
                        auth.signInWithEmailAndPassword(email, password)
                            .addOnCompleteListener { task ->
                                isLoading = false
                                if (task.isSuccessful) {
                                    // Guardar o limpiar datos según el Checkbox
                                    with(sharedPref.edit()) {
                                        if (rememberMe) {
                                            putString("savedEmail", email)
                                            putString("savedPassword", password)
                                            putBoolean("rememberMe", true)
                                        } else {
                                            clear() // Borra todo si no está marcado
                                        }
                                        apply()
                                    }

                                    val intent = Intent(context, HomeActivity::class.java)
                                    context.startActivity(intent)
                                    (context as? Activity)?.finish()
                                } else {
                                    errorMessage = task.exception?.message ?: "Error desconocido"
                                    showErrorDialog = true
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
                    Text("Entrar", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row {
                Text(text = "¿No tienes cuenta? ")
                Text(
                    text = "Regístrate aquí",
                    modifier = Modifier.clickable {
                        navController.navigate(Routes.SignUpScreen)
                    },
                    color = Color(0xFFFD2075),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Pop-up de Error
    if (showErrorDialog) {
        AlertDialog(
            onDismissRequest = { showErrorDialog = false },
            confirmButton = {
                TextButton(onClick = { showErrorDialog = false }) {
                    Text("Aceptar", color = Color(0xFFFD2075))
                }
            },
            title = { Text("Atención") },
            text = { Text(errorMessage) },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White
        )
    }
}