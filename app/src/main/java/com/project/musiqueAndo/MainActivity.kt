package com.project.musiqueAndo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.project.musiqueAndo.screens.login.LoginScreen
import com.project.musiqueAndo.screens.signup.SignUpScreen
import com.project.musiqueAndo.screens.splash.SplashScreen


open class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
              MainNavigator()
            }
        }
    }

// Navegación entre pantallas
@Composable
fun MainNavigator() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.SplashScreen) {
        composable(Routes.SplashScreen) {
            SplashScreen(navController = navController)
        }
        composable(Routes.LoginScreen) {
            LoginScreen(navController = navController)
        }
        composable(Routes.SignUpScreen) {
            SignUpScreen(navController = navController)
        }
    }
}
