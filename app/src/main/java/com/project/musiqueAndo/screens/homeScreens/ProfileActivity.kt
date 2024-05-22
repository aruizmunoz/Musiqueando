package com.project.musiqueAndo.screens.homeScreens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.project.musiqueAndo.R
import com.project.musiqueAndo.ui.theme.MusiqueDoTheme
import com.project.musiqueAndo.ui.theme.White



private val messages: List<MyMessage> = listOf(
    MyMessage("¡Bienvenidos a Musiquea&Do!","Comienza a publicar tus canciones favoritas!! Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua."),
    MyMessage("¡Bienvenidos a Musiquea&Do 1!","Comienza a publicar tus canciones favoritas!! 1 Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua."),
    MyMessage("¡Bienvenidos a Musiquea&Do 2!","Comienza a publicar tus canciones favoritas!! 2 Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua."),
    MyMessage("¡Bienvenidos a Musiquea&Do 3!","Comienza a publicar tus canciones favoritas!! 3 Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua."),
    MyMessage("¡Bienvenidos a Musiquea&Do 4!","Comienza a publicar tus canciones favoritas!! 4 Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.v"),
    MyMessage("¡Bienvenidos a Musiquea&Do 5!","Comienza a publicar tus canciones favoritas!! 5 Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua."),
    MyMessage("¡Bienvenidos a Musiquea&Do 6!","Comienza a publicar tus canciones favoritas!! 6 Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua."),
    MyMessage("¡Bienvenidos a Musiquea&Do 7!","Comienza a publicar tus canciones favoritas!! 7 Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua."),
    MyMessage("¡Bienvenidos a Musiquea&Do 8!","Comienza a publicar tus canciones favoritas!! 8 Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.sed do eiusmod tempor incididunt ut labore et dolore magna aliqua."),
    MyMessage("¡Bienvenidos a Musiquea&Do 9!","Comienza a publicar tus canciones favoritas!! 9 Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua."),
    MyMessage("¡Bienvenidos a Musiquea&Do 10!","Comienza a publicar tus canciones favoritas!! 10 Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim,quis nostrud execitation ullamco ")
)


class ProfileActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
                MyMessages(messages)
            }
        }
    }



data class MyMessage(val title: String, val body: String)


@Composable
fun MyMessages(messages: List<MyMessage>){
    LazyColumn {

        items(messages) { message ->
            MyComponent(message)
        }
    }
}

@Composable
fun MyComponent(message: MyMessage) {
    Row (modifier = Modifier
        .fillMaxWidth()
        .background(color = White)
        .padding(8.dp))
        {
            MyImage()
            MyTexts(message)
    }
}


@Composable
fun MyImage(){
       Image(
        painterResource(R.drawable.musiqueando),
        "Imagen de Musiqueando",
        modifier = Modifier
            .clip(CircleShape)
            .size(64.dp)

    )}

@Composable
fun MyTexts(message: MyMessage) {

    var expanded by remember { mutableStateOf(false)}

    Column(modifier = Modifier
        .padding(start = 8.dp)
        .clickable {
            expanded = !expanded
        }) {
        MyText(
            message.title,
            MaterialTheme.colorScheme.onBackground,
            MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier
            .height (0.5.dp))
        MyText(
            message.body,
            MaterialTheme.colorScheme.onBackground,
            MaterialTheme.typography.titleSmall,
            if (expanded) Int.MAX_VALUE else 1
        )
        }
    }

@Composable
fun MyText(text: String, color : Color, style:TextStyle, lines: Int = Int.MAX_VALUE) {
    Text(text, color = color, style = style, maxLines = lines)
}

@Preview(showSystemUi = true)
@Composable
fun PreviewTexts() {
    MusiqueDoTheme {
        val scrollState = rememberScrollState()

        Column(modifier = Modifier.verticalScroll(scrollState)) {
            MyMessages(messages)
        }
    }

}
