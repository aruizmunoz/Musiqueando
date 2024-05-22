package com.project.musiqueAndo.screens.login


import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.google.firebase.auth.FirebaseAuth
import com.project.musiqueAndo.R
import com.project.musiqueAndo.Routes
import com.project.musiqueAndo.screens.homeScreens.HomeActivity
import com.project.musiqueAndo.screens.homeScreens.ProfileActivity


@Composable
    fun LoginScreen(navController: NavController) {

        val auth: FirebaseAuth = FirebaseAuth.getInstance()
        val context = LocalContext.current

        var email by remember {
            mutableStateOf("")
        }

        var password by remember {
            mutableStateOf("")
        }


        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFEFCE9))
        )

        Column(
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

            // Configuración del cuadro de texto Password.

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(text = "Password", color = Color(0xFFFD2075)) },
                visualTransformation = PasswordVisualTransformation()

            )

            // Botón de Login.

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    auth.signInWithEmailAndPassword(email, password).addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            // Inicio de sesión exitoso, navega a HomeActivity
                            val intent = Intent(context, HomeActivity::class.java)
                            context.startActivity(intent)
                        } else {
                            // Si el inicio de sesión falla, muestra un mensaje al usuario.
                            // Aquí puedes manejar los errores
                            println("Error: ${task.exception?.message}")
                        }
                    }


                },
                colors = ButtonDefaults.buttonColors(Color(0xFFFD2075))

            ) {
                Text(text = "Login")
            }

            // Botón de Forgot Password.

            Spacer(modifier = Modifier.height(20.dp))
            Text(text = "Forgot Password ? ",
                modifier = Modifier.clickable {})
            Text(
                text = "Sign Up",
                modifier = Modifier.clickable {
                    // Navega a SignUpScreen
                    navController.navigate(Routes.SignUpScreen)
                },
                color = Color(0xFFFD2075)
            )

    }
}