package com.project.musiqueAndo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.firebase.Firebase
import com.google.firebase.initialize
import com.project.musiqueAndo.screens.login.LoginScreen
import com.project.musiqueAndo.screens.signup.SignUpScreen


open class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
              MainNavigator()
                Firebase.initialize(this)
            }
        }
    }
@Composable
@Preview
fun MainNavigator() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.LoginScreen) {
        composable(Routes.LoginScreen) {
            LoginScreen(navController = navController)
        }
        composable(Routes.SignUpScreen) {
            SignUpScreen(navController = navController)
        }
    }
}







