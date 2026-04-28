package com.project.musiqueAndo.screens.ComunitiesActivity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.musiqueAndo.data.PostViewModel
import com.project.musiqueAndo.screens.homeScreens.MusicWall
import com.project.musiqueAndo.ui.theme.*

class ComunitiesActivity : AppCompatActivity() {

    private val postViewModel: PostViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CommunitiesNavigation(postViewModel)
        }
    }
}

@Composable
fun CommunitiesNavigation(viewModel: PostViewModel) {
    var selectedGenre by remember { mutableStateOf<String?>(null) }

    AnimatedContent(targetState = selectedGenre, label = "nav") { genre ->
        if (genre == null) {
            GenreGridScreen(onGenreClick = { 
                selectedGenre = it
                viewModel.filterPostsByGenre(it)
            })
        } else {
            GenreDetailScreen(
                genreName = genre, 
                viewModel = viewModel,
                onBack = { selectedGenre = null }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenreGridScreen(onGenreClick: (String) -> Unit) {
    val genres = listOf("Rock", "Jazz", "Pop", "Hip Hop", "Clásica", "Reggae", "Electrónica", "Blues")
    val colors = listOf(Pink, Pink20, Color(0xFF673AB7), Color(0xFF2196F3), Pink40, Pink80, Color(0xFF4CAF50), Color(0xFF795548))

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Comunidades", fontWeight = FontWeight.ExtraBold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = White)
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .background(White)
                .padding(padding)
                .padding(8.dp),
            contentPadding = PaddingValues(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(genres) { index, genre ->
                GenreCard(genre, colors[index % colors.size]) { onGenreClick(genre) }
            }
        }
    }
}

@Composable
fun GenreCard(name: String, color: Color, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.2f)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "#$name",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenreDetailScreen(genreName: String, viewModel: PostViewModel, onBack: () -> Unit) {
    val posts by viewModel.filteredPosts.observeAsState(initial = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sala #$genreName", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = White)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().background(Color(0xFFF8F9FA))) {
            if (posts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // SOLUCIÓN: Usamos un icono garantizado por defecto
                        Icon(Icons.Default.Search, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Aún no hay recomendaciones de $genreName", color = Color.Gray)
                        Text("¡Sé el primero en compartir!", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            } else {
                MusicWall(postsViewModel = viewModel, customPosts = posts)
            }
        }
    }
}
