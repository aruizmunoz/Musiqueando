package com.project.musiqueAndo.screens.splash

import android.app.Activity
import android.content.Intent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.google.firebase.auth.FirebaseAuth
import com.project.musiqueAndo.R
import com.project.musiqueAndo.Routes
import com.project.musiqueAndo.screens.homeScreens.HomeActivity
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(navController: NavController) {
    val context = LocalContext.current
    val appName = "Musique&Do"
    
    // Animaciones para el logo
    val scale = remember { Animatable(0f) }
    val translateY = remember { Animatable(0f) }

    // Estados para la animación de cada letra
    val visibleLetters = remember { mutableStateListOf<Int>() }

    LaunchedEffect(key1 = true) {
        // 1. Aparece el logo
        scale.animateTo(
            targetValue = 1.1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
        )
        scale.animateTo(1f)

        // 2. Saltitos del logo (Pixar)
        repeat(2) {
            translateY.animateTo(-40f, tween(200, easing = FastOutLinearInEasing))
            translateY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }

        // 3. Aparecen las letras una a una
        appName.forEachIndexed { index, _ ->
            delay(100) // Retraso entre cada letra
            visibleLetters.add(index)
        }
        
        delay(1000)

        // Navegación
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            val intent = Intent(context, HomeActivity::class.java)
            context.startActivity(intent)
            (context as? Activity)?.finish()
        } else {
            navController.navigate(Routes.LoginScreen) {
                popUpTo(Routes.SplashScreen) { inclusive = true }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFEFCE9)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.musiqueando),
                contentDescription = "Logo",
                modifier = Modifier
                    .size(200.dp)
                    .scale(scale.value)
                    .offset(y = translateY.value.dp)
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Fila de letras animadas
            Row {
                appName.forEachIndexed { index, char ->
                    val alpha by animateFloatAsState(
                        targetValue = if (visibleLetters.contains(index)) 1f else 0f,
                        animationSpec = tween(300),
                        label = "letterAlpha"
                    )
                    
                    val letterScale by animateFloatAsState(
                        targetValue = if (visibleLetters.contains(index)) 1f else 0.5f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                        label = "letterScale"
                    )

                    Text(
                        text = char.toString(),
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFD2075),
                        modifier = Modifier
                            .alpha(alpha)
                            .scale(letterScale)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Tu red social musical",
                fontSize = 16.sp,
                color = Color.Gray.copy(alpha = 0.7f),
                modifier = Modifier.alpha(if (visibleLetters.size == appName.length) 1f else 0f)
            )
        }
    }
}
