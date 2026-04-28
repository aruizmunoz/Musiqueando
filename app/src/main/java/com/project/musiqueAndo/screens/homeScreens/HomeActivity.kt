package com.project.musiqueAndo.screens.homeScreens

import android.app.Activity
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.project.musiqueAndo.MainActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.project.musiqueAndo.R
import com.project.musiqueAndo.data.Post
import com.project.musiqueAndo.data.PostViewModel
import com.project.musiqueAndo.screens.ComunitiesActivity.ComunitiesActivity
import com.project.musiqueAndo.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material3.Text as Text1

class HomeActivity : MainActivity() {
    private val postViewModel: PostViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MainPagerScreen(postViewModel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        AudioPlayer.stop()
    }
}

// GESTOR DE AUDIO ROBUSTO (Sin conflictos de .value)
object AudioPlayer {
    private var mediaPlayer: MediaPlayer? = null
    var playingUrl by mutableStateOf<String?>(null)
    var currentPosMs by mutableStateOf(0)

    fun play(url: String) {
        try {
            if (playingUrl == url) {
                pause()
                return
            }
            
            stop()
            Log.d("AudioPlayer", "Iniciando descarga de: $url")
            
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { 
                    start()
                    playingUrl = url
                    Log.d("AudioPlayer", "Reproduciendo ahora")
                }
                setOnErrorListener { _, what, extra ->
                    Log.e("AudioPlayer", "Error MediaPlayer: $what, $extra")
                    stop()
                    true
                }
                setOnCompletionListener { 
                    stop()
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Fallo al reproducir: ${e.message}")
        }
    }

    fun pause() {
        mediaPlayer?.let {
            if (it.isPlaying) it.pause()
        }
        playingUrl = null
    }

    fun stop() {
        mediaPlayer?.let {
            try {
                it.stop()
                it.reset()
                it.release()
            } catch (e: Exception) { }
        }
        mediaPlayer = null
        playingUrl = null
        currentPosMs = 0
    }
    
    fun updateProgress() {
        mediaPlayer?.let {
            if (it.isPlaying) currentPosMs = it.currentPosition
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainPagerScreen(postsViewModel: PostViewModel) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().background(White)) {
        TabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = White,
            contentColor = Color(0xFFFD2075),
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]), color = Color(0xFFFD2075))
            },
            divider = {}
        ) {
            Tab(selected = pagerState.currentPage == 0, onClick = { scope.launch { pagerState.animateScrollToPage(0) } }, text = { Text1("Mi Perfil", fontWeight = FontWeight.Bold, fontSize = 14.sp) })
            Tab(selected = pagerState.currentPage == 1, onClick = { scope.launch { pagerState.animateScrollToPage(1) } }, text = { Text1("Comunidades", fontWeight = FontWeight.Bold, fontSize = 14.sp) })
        }
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            when (page) {
                0 -> MyProfile(postsViewModel)
                1 -> CommunitiesGridScreen()
            }
        }
    }
}

@Composable
fun MyProfile(postsViewModel: PostViewModel = viewModel()) {
    var showAddPostDialog by remember { mutableStateOf(false) }
    var expandedSettings by remember { mutableStateOf(false) }
    val username by postsViewModel.username.observeAsState(initial = "Cargando...")
    val posts by postsViewModel.posts.observeAsState(initial = emptyList())
    val profileImageUrl by postsViewModel.profileImageUrl.observeAsState()
    val context = LocalContext.current

    val profileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri -> CoroutineScope(Dispatchers.IO).launch { postsViewModel.updateProfileImage(context, uri) } }
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddPostDialog = true },
                containerColor = Color(0xFFFD2075),
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text1("Subir Canción", fontWeight = FontWeight.Bold) }
            )
        }
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().background(White).padding(paddingValues)) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                IconButton(onClick = { expandedSettings = true }, modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(Icons.Default.Settings, "Ajustes", tint = Color.Gray)
                    DropdownMenu(expanded = expandedSettings, onDismissRequest = { expandedSettings = false }) {
                        DropdownMenuItem(text = { Text1("Cerrar Sesión") }, onClick = { expandedSettings = false; postsViewModel.logout(context) })
                    }
                }
            }
            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    DisplayImageFromUrl(url = profileImageUrl, isCircle = true, modifier = Modifier.size(80.dp).background(Pink20, CircleShape).border(2.dp, Color(0xFFFD2075), CircleShape).clickable {
                        profileLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "image/*" })
                    })
                    Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(24.dp).clip(CircleShape).background(Color(0xFFFD2075)).border(2.dp, White, CircleShape).padding(4.dp))
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text1(text = username, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFD2075), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text1(text = "@${username.lowercase().replace(" ", "")}", fontSize = 13.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        StatItem(posts.size.toString(), "Posts"); StatItem("0", "Seguidores"); StatItem("0", "Seguidos")
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(top = 16.dp), color = Color.LightGray.copy(alpha = 0.2f))
            MusicWall(postsViewModel)
        }
    }

    if (showAddPostDialog) {
        AddMusicPostDialog(postsViewModel = postsViewModel, onDismiss = { showAddPostDialog = false }, onPost = { title, artist, link, comment, cover, preview ->
            CoroutineScope(Dispatchers.IO).launch { postsViewModel.addMusicPost(title, artist, link, comment, cover, preview) }
            showAddPostDialog = false
        })
    }
}

@Composable
fun MusicWall(postsViewModel: PostViewModel, customPosts: List<Post>? = null) {
    val allPosts by postsViewModel.posts.observeAsState(initial = emptyList())
    val posts = customPosts ?: allPosts
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        items(posts) { post -> MusicCard(post = post, postsViewModel = postsViewModel) }
    }
}

@Composable
fun MusicCard(post: Post, postsViewModel: PostViewModel) {
    var showEditDialog by remember { mutableStateOf(false) }
    val isPlaying = AudioPlayer.playingUrl == post.previewUrl
    val currentPos = if (isPlaying) AudioPlayer.currentPosMs else 0
    val progress = currentPos.toFloat() / 30000f
    
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.96f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            AudioPlayer.updateProgress()
            delay(500)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().scale(scale).clickable(interactionSource = interactionSource, indication = null) { },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isPressed) 2.dp else 6.dp)
    ) {
        Column {
            Box(modifier = Modifier.height(240.dp).fillMaxWidth()) {
                AsyncImage(model = post.coverUrl.ifEmpty { R.drawable.musiqueando }, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)), startY = 300f)))
                
                if (post.previewUrl.isNotEmpty()) {
                    IconButton(onClick = { AudioPlayer.play(post.previewUrl) }, modifier = Modifier.align(Alignment.Center).size(64.dp).background(Color.Black.copy(alpha = 0.4f), CircleShape)) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = White, modifier = Modifier.size(40.dp))
                    }
                }

                if (isPlaying || currentPos > 0) {
                    Column(modifier = Modifier.align(Alignment.TopEnd).padding(12.dp), horizontalAlignment = Alignment.End) {
                        Text1(text = "0:${(currentPos / 1000).toString().padStart(2, '0')} / 0:30", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(progress = progress, modifier = Modifier.width(80.dp).height(4.dp).clip(RoundedCornerShape(2.dp)), color = Color(0xFFFD2075), trackColor = White.copy(alpha = 0.3f))
                    }
                }

                Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text1(post.trackTitle, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text1(post.artistName, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                DisplayImageFromUrl(url = post.userProfileImage, isCircle = true, modifier = Modifier.size(32.dp).background(Pink20, CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text1(post.username, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text1(post.userComment, fontSize = 12.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                
                if (post.userId == com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid) {
                    IconButton(onClick = { showEditDialog = true }) { Icon(Icons.Default.Edit, null, tint = Color.Gray, modifier = Modifier.size(20.dp)) }
                    IconButton(onClick = { postsViewModel.deletePost(post) }) { Icon(Icons.Default.Delete, null, tint = Color.Gray, modifier = Modifier.size(20.dp)) }
                }

                IconButton(onClick = { postsViewModel.toggleLike(post) }) {
                    val isLiked = post.likes.contains(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid)
                    Icon(if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, null, tint = if (isLiked) Color(0xFFFD2075) else Color.Gray, modifier = Modifier.size(24.dp))
                }
                if (post.likes.isNotEmpty()) Text1("${post.likes.size}", fontWeight = FontWeight.Bold, color = Color.DarkGray)
            }
        }
    }

    if (showEditDialog) {
        var editedText by remember { mutableStateOf(post.userComment) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text1("Editar Comentario", fontWeight = FontWeight.Bold) },
            text = { OutlinedTextField(value = editedText, onValueChange = { editedText = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) },
            confirmButton = { Button(onClick = { postsViewModel.updatePostComment(post.id, editedText); showEditDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFD2075))) { Text1("Guardar") } },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text1("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMusicPostDialog(postsViewModel: PostViewModel, onDismiss: () -> Unit, onPost: (String, String, String, String, String, String) -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    val results by postsViewModel.searchResults.observeAsState(initial = emptyList())
    var selectedTrack by remember { mutableStateOf<com.project.musiqueAndo.data.SpotifyTrack?>(null) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text1(if (selectedTrack == null) "Buscar Canción" else "Tu Recomendación", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (selectedTrack == null) {
                    OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it; if (it.length > 2) postsViewModel.searchSpotifyTracks(it) }, label = { Text1("¿Qué canción buscas?") }, modifier = Modifier.fillMaxWidth(), leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFFFD2075)) }, shape = RoundedCornerShape(12.dp), singleLine = true)
                    if (searchQuery.isNotEmpty()) {
                        LazyColumn(modifier = Modifier.height(300.dp)) {
                            items(results) { track ->
                                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { selectedTrack = track }, colors = CardDefaults.cardColors(containerColor = Color.Transparent)) {
                                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        AsyncImage(model = track.album.images.firstOrNull()?.url, contentDescription = null, modifier = Modifier.size(50.dp).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text1(track.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text1(track.artists.firstOrNull()?.name ?: "", color = Color.Gray, fontSize = 12.sp)
                                        }
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.LightGray)
                                    }
                                }
                                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
                            }
                        }
                    }
                } else {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(model = selectedTrack?.album?.images?.firstOrNull()?.url, contentDescription = null, modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                            Spacer(modifier = Modifier.width(12.dp)); Column(modifier = Modifier.weight(1f)) { Text1(selectedTrack?.name ?: "", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1); Text1(selectedTrack?.artists?.firstOrNull()?.name ?: "", color = Color.Gray) }
                            IconButton(onClick = { selectedTrack = null }) { Icon(Icons.Default.Refresh, null, tint = Color(0xFFFD2075)) }
                        }
                    }
                    OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text1("¿Por qué la compartes?") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), maxLines = 3)
                }
            }
        },
        confirmButton = { if (selectedTrack != null) { Button(onClick = { onPost(selectedTrack!!.name, selectedTrack!!.artists.firstOrNull()?.name ?: "", selectedTrack!!.external_urls["spotify"] ?: "", comment, selectedTrack!!.album.images.firstOrNull()?.url ?: "", selectedTrack!!.external_urls["preview"] ?: "") }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFD2075)), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) { Text1("Publicar Post", fontWeight = FontWeight.Bold) } } },
        dismissButton = { TextButton(onClick = onDismiss) { Text1("Cancelar") } }
    )
}

@Composable
fun CommunitiesGridScreen() {
    val genres = listOf("Rock", "Jazz", "Pop", "Hip Hop", "Clásica", "Reggae", "Electrónica", "Blues")
    val colors = listOf(Pink, Pink20, Color(0xFF673AB7), Color(0xFF2196F3), Pink40, Pink80, Color(0xFF4CAF50), Color(0xFF795548))
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(White).padding(16.dp)) {
        Text1(text = "Explora Estilos", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black, modifier = Modifier.padding(bottom = 16.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(genres) { index, genre ->
                Card(modifier = Modifier.fillMaxWidth().aspectRatio(1.3f).clickable { context.startActivity(Intent(context, ComunitiesActivity::class.java)) }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors[index % colors.size]), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text1(text = "#$genre", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun DisplayImageFromUrl(url: String?, modifier: Modifier = Modifier, isCircle: Boolean = false, contentScale: ContentScale = ContentScale.Crop) {
    val imageModel = remember(url) {
        if (url != null && url.startsWith("data:image")) {
            val base64String = url.substringAfter("base64,")
            try { android.util.Base64.decode(base64String, android.util.Base64.DEFAULT) } catch (e: Exception) { null }
        } else { if (url.isNullOrEmpty()) null else url }
    }
    AsyncImage(model = imageModel, contentDescription = null, modifier = modifier.then(if (isCircle) Modifier.clip(CircleShape) else Modifier), contentScale = contentScale, placeholder = painterResource(R.drawable.cargando), error = painterResource(R.drawable.ic_launcher_foreground) )
}

@Composable
fun StatItem(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text1(text = count, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color.Black)
        Text1(text = label, fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
    }
}
