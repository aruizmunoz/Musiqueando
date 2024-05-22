package com.project.musiqueAndo.screens.homeScreens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.project.musiqueAndo.MainActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.project.musiqueAndo.R
import com.project.musiqueAndo.ui.theme.Pink20
import com.project.musiqueAndo.ui.theme.White
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.musiqueAndo.ui.theme.Pink
import coil.compose.rememberImagePainter
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.system.exitProcess


class HomeActivity : MainActivity() {

    private val postViewModel: PostViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MyProfile()
        }
    }
}

@Composable
fun DisplayImageFromUrl(url: String) {
    Image(
        painter = rememberImagePainter(data = url),
        contentDescription = "My image",
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .size(300.dp)
    )
}

@Preview
@Composable
fun MyProfile (postsViewModel: PostViewModel = viewModel()) {

    var expanded by remember { mutableStateOf(false) }
    var items = listOf("Ajustes", "Mensaje","Cerrar Sesión")
    var selectedItem by remember { mutableStateOf(items.first()) }
    var counter = 0


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
    ) {

    }
    Image(
        painterResource(R.drawable.ic_launcher_foreground),
        "Imagen de Musiqueando",
        modifier = Modifier
            .padding(start = 10.dp, top = 10.dp)
            .clip(CircleShape)
            .size(80.dp)
            .background(Pink20)
            .clickable { // Aquí puedes agregar la lógica para manejar el clic en la imagen
            })

    Row(
        Modifier
            .padding(20.dp)
            .fillMaxWidth()
            .padding(start = 105.dp, end = 20.dp)

    ) {
        Text(
            text = "Seguidores", modifier = Modifier
                .padding(end = 10.dp)
        )
        Text(
            text = "Seguidos", modifier = Modifier
                .padding(start = 5.dp, end = 10.dp)
        )
        Text(
            text = "Post", modifier = Modifier
                .padding(start = 20.dp)
        )
    }
    Row(
        Modifier
            .padding(20.dp, top = 50.dp)
            .fillMaxWidth()
            .padding(start = 105.dp, end = 20.dp)
    ) {
        Text(
            text = counter.toString(),
            modifier = Modifier
                .padding(start = 30.dp, end = 30.dp)
        )
        Text(
            text = counter.toString(),
            modifier = Modifier
                .padding(start = 42.dp, end = 30.dp)
        )
        Text(
            text = counter.toString(),
            modifier = Modifier
                .padding(start = 35.dp, end = 30.dp)
        )

    }

    Row(
        modifier = Modifier
            .size(400.dp, 150.dp)
            .padding(top = 100.dp)

    ) {

        Image(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(10.dp)
                .clickable { expanded = true },
            painter = painterResource(R.drawable.desplegable_perfil),
            contentDescription = "desplegable_perfil"
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    onClick = {
                        selectedItem = item
                        expanded = false
                        if (item == "Cerrar sesión") {
                            // Cierra la sesión del usuario
                            FirebaseAuth.getInstance().signOut()
                            // Cierra la aplicación
                            exitProcess(0)
                        }
                    },
                    text = { Text(item) },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(White),
                    trailingIcon = {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                        ) {
                            when (item) {
                                "Mensaje" -> {
                                    Icon(
                                        painter = painterResource(R.drawable.mensaje_directo),
                                        contentDescription = "",
                                        tint = if (item == selectedItem) Pink20 else Pink,
                                        modifier = Modifier
                                            .padding(end = 5.dp)
                                            .size(20.dp)
                                    )
                                }

                                "Ajustes" -> {
                                    Icon(
                                        painter = painterResource(R.drawable.ajustes_perfil),
                                        contentDescription = "",
                                        tint = if (item == selectedItem) Pink20 else Pink,
                                        modifier = Modifier
                                            .padding(end = 5.dp)
                                            .size(20.dp)
                                    )
                                }
                            }
                        }
                    })
            }
        }
    }
    MyBody(postsViewModel)
}

// @Preview
@Composable
fun MyBody(postsViewModel: PostViewModel) {
    val posts by postsViewModel.posts.observeAsState(initial = emptyList())
    val username by postsViewModel.username.observeAsState(initial = "")

    MyButton(postsViewModel)

    LazyColumn(
        modifier = Modifier
            .border(color = Pink20, width = 2.dp)
            .fillMaxSize()
            .padding(start = 10.dp, top = 180.dp, end = 10.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(posts) { post ->
            PostItem(post = post, onDelete = { postToDelete ->
                CoroutineScope(Dispatchers.IO).launch {
                    postsViewModel.deletePostFromFirestore(postToDelete.id)
                }
            })
        }
    }
}




@Composable
fun MyButton(postsViewModel: PostViewModel) {
    val context = LocalContext.current
    var launchFilePicker by remember { mutableStateOf(false) }

    // Crea el Intent fuera del bloque onClick
    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "*/*"
        putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            // Obtiene el URI del archivo seleccionado
            val uri: Uri? = result.data?.data
            // Añade el URI como una nueva publicación
            uri?.let {
                CoroutineScope(Dispatchers.IO).launch {
                    postsViewModel.addPostToFirestore(uri)
                }
            }

        } else {
            // Maneja el caso en que el usuario cancela la selección del archivo
            println("El usuario canceló la selección del archivo.")
        }
    }

    FloatingActionButton(
        onClick = {
            launchFilePicker = true
            if (launchFilePicker) {
                // Lanza la selección de archivos en una corrutina
                CoroutineScope(Dispatchers.IO).launch {
                    launcher.launch(intent)
                }
                launchFilePicker = false
            }
        },
        content = {
            Image(
                painter = painterResource(R.drawable.post_button),
                contentDescription = "post_button",
                modifier = Modifier
                    .size(50.dp)
                    .background(White)
            )
        },
        modifier = Modifier
            .padding(start = 350.dp, bottom = 10.dp,top = 15.dp, end = 10.dp)
    )
}
@Composable
fun PostItem(post: Post, onDelete: (Post) -> Unit) {
    // Estado para rastrear si el corazón ha sido clicado
    var heartClicked by remember { mutableStateOf(false) }

    Box(modifier = Modifier.padding(16.dp)) {
        DisplayImageFromUrl(url = post.imageUrl)
        IconButton(onClick = { onDelete(post) }, modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(Icons.Default.Delete, contentDescription = "Borrar post")
        }
        // Icono de corazón
        Icon(
            imageVector = if (heartClicked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = "Me gusta",
            tint = if (heartClicked) Color(0xFFFD2075) else Color.Gray, // Usa el color rosa cuando el corazón ha sido clicado
            modifier = Modifier
                .align(Alignment.BottomStart)
                .clickable { heartClicked = !heartClicked } // Cambia el estado de heartClicked cuando se clica en el icono
        )
    }
}



/*
    Image(modifier = Modifier
       .fillMaxSize()
       .widthIn(10.dp),
       painter = painterResource(R.drawable.mensaje_directo),
       contentDescription = "mensaje_directo")


   Image(modifier = Modifier
       .widthIn(10.dp)
       .fillMaxSize(),
       painter = painterResource(R.drawable.ajustes_perfil),
       contentDescription = "ajustes_perfil")
*/

