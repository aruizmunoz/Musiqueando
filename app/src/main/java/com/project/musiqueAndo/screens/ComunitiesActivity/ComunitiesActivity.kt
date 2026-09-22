package com.project.musiqueAndo.screens.ComunitiesActivity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.*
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.musiqueAndo.data.GenreStats
import com.project.musiqueAndo.data.PostViewModel
import com.project.musiqueAndo.screens.homeScreens.MusicWall
import com.project.musiqueAndo.ui.theme.*

class ComunitiesActivity : AppCompatActivity() {

    private val postViewModel: PostViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val initialGenre = intent.getStringExtra("GENRE_EXTRA")
        if (initialGenre != null) {
            postViewModel.filterPostsByGenre(initialGenre)
        }

        setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = White) {
                CommunitiesNavigation(postViewModel, initialGenre)
            }
        }
    }
}

@Composable
fun CommunitiesNavigation(viewModel: PostViewModel, initialGenre: String?) {
    var selectedGenre by remember { mutableStateOf(initialGenre) }

    AnimatedContent(
        targetState = selectedGenre,
        label = "nav",
        transitionSpec = {
            fadeIn() togetherWith fadeOut()
        }
    ) { genre ->
        if (genre == null) {
            GenreGridScreen(viewModel = viewModel, onGenreClick = { 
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
fun GenreGridScreen(viewModel: PostViewModel, onGenreClick: (String) -> Unit) {
    val genres by viewModel.availableGenres.observeAsState(emptyList())
    val colors = listOf(Pink, Pink20, Color(0xFF673AB7), Color(0xFF2196F3), Pink40, Pink80, Color(0xFF4CAF50), Color(0xFF795548))

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Comunidades", fontWeight = FontWeight.ExtraBold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = White)
            )
        },
        containerColor = White
    ) { padding ->
        if (genres.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Groups, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Aún no se han creado comunidades", color = Color.Gray)
                    Text("¡Crea un post con un #hashtag para empezar una!", color = Color.Gray, fontSize = 12.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                itemsIndexed(genres) { index, genreStat ->
                    GenreCard(genreStat, colors[index % colors.size]) { onGenreClick(genreStat.name) }
                }
            }
        }
    }
}

@Composable
fun GenreCard(genreStat: GenreStats, color: Color, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2.8f) // Más fina y alargada
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "#${genreStat.name}",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${genreStat.postCount} posts",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenreDetailScreen(genreName: String, viewModel: PostViewModel, onBack: () -> Unit) {
    val posts by viewModel.filteredPosts.observeAsState()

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
        },
        containerColor = White
    ) { padding ->
        Surface(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            color = White
        ) {
            when {
                posts == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Pink20)
                    }
                }
                posts!!.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Search, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Aún no hay recomendaciones de $genreName", color = Color.Gray)
                            Text("¡Sé el primero en compartir usando #$genreName!", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                }
                else -> {
                    MusicWall(postsViewModel = viewModel, customPosts = posts!!)
                }
            }
        }
    }
}
