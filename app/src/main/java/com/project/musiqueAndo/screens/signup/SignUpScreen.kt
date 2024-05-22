@file:Suppress("DEPRECATION")

package com.project.musiqueAndo.screens.signup

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignUpScreen(navController: NavController){

    val snackbarHostState = SnackbarHostState()
    val scope = rememberCoroutineScope()
    val auth: FirebaseAuth = FirebaseAuth.getInstance()

    var email by remember {
        mutableStateOf( "")
    }

    var username by remember {
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf( "")
    }

    var confirmPassword by remember {
        mutableStateOf( "")
    }
    var passwordError by remember {
        mutableStateOf(false)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFEFCE9)) )

    Column (
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,


        ) {

        // Configuración de la imagen de login + Texto de Login.

        Image(
            painter = painterResource(id = R.drawable.musiqueando),
            contentDescription = "Login_image",
            modifier = Modifier.size(300.dp)
        )
        Text(
            text = "Welcome to Musique&Do",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFD2075)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = "Login to your account")

        // Configuración del cuadro de texto email address.

        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value = email, onValueChange = {
            email = it
        }, label = {
            Text(
                text = "Email address",
                color = Color(0xFFFD2075)
            )
        })

        // Configuración del cuadro de texto username.
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value = username, onValueChange = {
            username = it
        }, label = {
            Text(
                text = "Username",
                color = Color(0xFFFD2075)
            )
        })
        // Configuración del cuadro de texto Confirmación de Password.

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(text = "Password", color = Color(0xFFFD2075)) },
            visualTransformation = PasswordVisualTransformation()

        )

        // Configuración del cuadro de texto Confirmación de Password.

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                passwordError = password != confirmPassword
            },
            label = { Text(text = "Confirm Password", color = Color(0xFFFD2075)) },
            visualTransformation = PasswordVisualTransformation(),
            isError = passwordError,
            colors = TextFieldDefaults.outlinedTextFieldColors(
                containerColor = if (passwordError) Color.Red else Color.Transparent
            )
        )

        // Botón de Sign Up.

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener { registerTask ->
                        if (registerTask.isSuccessful) {
                            // Registro exitoso, ahora envía el correo electrónico de verificación
                            val currentUser = FirebaseAuth.getInstance().currentUser
                            currentUser?.sendEmailVerification()
                                ?.addOnCompleteListener { verificationTask ->
                                    if (verificationTask.isSuccessful) {
                                        // El correo electrónico de verificación se envió correctamente
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Correo de verificación enviado. Por favor, revisa tu bandeja de entrada.")
                                        }

                                        // Añade el nuevo usuario a Firestore
                                        val db = Firebase.firestore
                                        val user = hashMapOf(
                                            "id" to currentUser.uid,
                                            "email" to email,
                                            "username" to username
                                        )
                                        db.collection("users")
                                            .add(user)
                                            .addOnSuccessListener { documentReference ->
                                                println("DocumentSnapshot added with ID: ${documentReference.id}")

                                                // Navega a la pantalla de inicio de sesión
                                                navController.navigate(Routes.LoginScreen)
                                            }
                                            .addOnFailureListener { e ->
                                                println("Error adding document: ${e.message}")
                                            }
                                    } else {
                                        // Hubo un error al enviar el correo electrónico de verificación
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Error al enviar el correo de verificación: ${verificationTask.exception?.message}")
                                        }
                                    }
                                }
                        } else {
                            // Si el registro falla, muestra un mensaje al usuario.
                            scope.launch {
                                snackbarHostState.showSnackbar("Error al registrarse: ${registerTask.exception?.message}")
                            }
                        }
                    }
            },
            colors = ButtonDefaults.buttonColors(Color(0xFFFD2075))
        ) {
            Text(text = "Sign Up")
        }




        /* Botón de Back

        Button(
            onClick = {
                navController.navigate("LoginScreen")
            },
            colors = ButtonDefaults.buttonColors(Color(0xFFFD2075)),
            modifier = Modifier.align(Alignment.Start)
        ) {
        }
        */

    }
}

