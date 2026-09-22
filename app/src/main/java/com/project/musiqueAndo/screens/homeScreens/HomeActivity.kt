package com.project.musiqueAndo.screens.homeScreens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.project.musiqueAndo.MainActivity
import androidx.compose.animation.*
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
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Notifications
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.project.musiqueAndo.R
import com.project.musiqueAndo.data.AppNotification
import com.project.musiqueAndo.data.Post
import com.project.musiqueAndo.data.PostViewModel
import com.project.musiqueAndo.data.UserStats
import com.project.musiqueAndo.data.UserSummary
import com.project.musiqueAndo.screens.ComunitiesActivity.ComunitiesActivity
import com.project.musiqueAndo.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val White = Color.White
private val Pink20 = Color(0xFFF06292)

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
        AudioPlayer.release()
    }
}

object AudioPlayer {
    private var mediaPlayer: MediaPlayer? = null
    var playingUrl by mutableStateOf<String?>(null)
    var playingPostId by mutableStateOf<String?>(null)
    var isPreparing by mutableStateOf(false)
    var posMs by mutableIntStateOf(0)

    private val playerScope = CoroutineScope(Dispatchers.Main + Job())
    private var progressJob: Job? = null
    private var audioManager: AudioManager? = null

    private fun getOrCreatePlayer(): MediaPlayer {
        if (mediaPlayer == null) {
            mediaPlayer = MediaPlayer()
        }
        return mediaPlayer!!
    }

    private fun requestAudioFocus(context: Context): Boolean {
        if (audioManager == null) {
            audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        }
        val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
            when (focusChange) {
                AudioManager.AUDIOFOCUS_LOSS -> if (!isPreparing) stop()
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
                AudioManager.AUDIOFOCUS_GAIN -> resume()
            }
        }
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val playbackAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(playbackAttributes)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            audioManager?.requestAudioFocus(focusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager?.requestAudioFocus(focusChangeListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    fun play(url: String, context: Context, postId: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        if (playingPostId == postId && (mediaPlayer?.isPlaying == true || isPreparing)) {
            stop()
            return
        }
        stop()
        playingUrl = cleanUrl
        playingPostId = postId
        isPreparing = true
        posMs = 0
        if (!requestAudioFocus(context)) {
            isPreparing = false
            return
        }
        val mp = getOrCreatePlayer()
        try {
            mp.reset()
            mp.apply {
                setAudioAttributes(AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA).build())
                setDataSource(context, android.net.Uri.parse(cleanUrl))
                setOnPreparedListener { preparedMp ->
                    if (playingPostId == postId) {
                        playerScope.launch {
                            delay(150)
                            if (playingPostId != postId) return@launch
                            isPreparing = false
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                try { preparedMp.playbackParams = PlaybackParams().apply { speed = 1.0f; pitch = 1.0f } } catch (e: Exception) {}
                            }
                            preparedMp.start()
                            startProgressTracker()
                        }
                    } else { preparedMp.reset() }
                }
                setOnCompletionListener { stop() }
                prepareAsync()
            }
        } catch (e: Exception) { stop() }
    }

    private fun pause() { mediaPlayer?.let { if (it.isPlaying) it.pause() } }
    private fun resume() { mediaPlayer?.let { if (!it.isPlaying && playingPostId != null) it.start() } }

    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = playerScope.launch {
            while (playingPostId != null) {
                mediaPlayer?.let { if (it.isPlaying) {
                    posMs = it.currentPosition
                    if (posMs >= 30000) stop()
                } }
                delay(500)
            }
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        playingUrl = null
        playingPostId = null
        isPreparing = false
        posMs = 0
        mediaPlayer?.let { try { if (it.isPlaying) it.stop(); it.reset() } catch (e: Exception) {} }
    }

    fun release() { stop(); mediaPlayer?.release(); mediaPlayer = null }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainPagerScreen(postsViewModel: PostViewModel) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    var showNotifHistory by remember { mutableStateOf(false) }
    
    val unreadNotifs by postsViewModel.unreadNotifications.observeAsState(initial = emptyList())
    val newNotif = unreadNotifs.firstOrNull()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Musique&Do", fontWeight = FontWeight.ExtraBold, color = Pink20, fontSize = 22.sp) },
                actions = {
                    IconButton(onClick = { showNotifHistory = true }) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifs.isNotEmpty()) {
                                    Badge(containerColor = Pink20, contentColor = Color.White) {
                                        Text(unreadNotifs.size.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Notifications, "Notificaciones", tint = Color.Gray)
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = White)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.fillMaxSize().background(White)) {
                TabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = White,
                    contentColor = Pink20,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]), color = Pink20)
                    },
                    divider = {}
                ) {
                    Tab(
                        selected = pagerState.currentPage == 0,
                        onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                        text = { Text("Mi Perfil", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.padding(vertical = 8.dp)) }
                    )
                    Tab(
                        selected = pagerState.currentPage == 1,
                        onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                        text = { Text("Comunidades", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.padding(vertical = 8.dp)) }
                    )
                }
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    when (page) {
                        0 -> MyProfile(postsViewModel)
                        1 -> CommunitiesGridScreen(postsViewModel)
                    }
                }
            }

            // Pop-up rápido
            AnimatedVisibility(
                visible = newNotif != null && !showNotifHistory,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(16.dp).zIndex(99f)
            ) {
                newNotif?.let { notif ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { postsViewModel.markNotificationAsRead(notif.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Pink20),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Bolt, null, tint = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = notif.message, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }

    if (showNotifHistory) {
        NotificationsDialog(
            notifications = unreadNotifs,
            onMarkAsRead = { postsViewModel.markNotificationAsRead(it) },
            onDismiss = { showNotifHistory = false }
        )
    }
}

@Composable
fun NotificationsDialog(
    notifications: List<AppNotification>,
    onMarkAsRead: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.7f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            elevation = CardDefaults.cardElevation(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Interacciones", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Pink20, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, null, tint = Color.Gray) }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                if (notifications.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No tienes avisos nuevos", color = Color.Gray)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(notifications) { notif ->
                            NotificationItem(notif, onMarkAsRead)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationItem(notif: AppNotification, onMarkAsRead: (String) -> Unit) {
    val context = LocalContext.current
    val isPlaying = AudioPlayer.playingPostId == notif.id
    
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onMarkAsRead(notif.id) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DisplayImageFromUrl(url = notif.fromUserProfileImage, isCircle = true, modifier = Modifier.size(40.dp).background(Pink80, CircleShape))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(notif.fromUsername, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(notif.message, fontSize = 13.sp, color = Color.DarkGray)
                }
                Icon(
                    imageVector = when(notif.type) {
                        "like" -> Icons.Default.Favorite
                        "comment" -> Icons.Default.ChatBubble
                        else -> Icons.Default.PersonAdd
                    },
                    contentDescription = null,
                    tint = if (notif.type == "like") Pink20 else Color.Gray,
                    modifier = Modifier.size(18.dp)
                )
            }
            
            // Preview Musical si aplica
            if (notif.previewUrl.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color.White).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = notif.coverUrl,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp).clip(RoundedCornerShape(4.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(notif.trackTitle, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        Text(notif.artistName, fontSize = 10.sp, color = Color.Gray)
                    }
                    IconButton(
                        onClick = { AudioPlayer.play(notif.previewUrl, context, notif.id) },
                        modifier = Modifier.size(32.dp).background(Pink20, CircleShape)
                    ) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun MyProfile(postsViewModel: PostViewModel = viewModel()) {
    var showAddPostDialog by remember { mutableStateOf(false) }
    var expandedSettings by remember { mutableStateOf(false) }
    var showUsersList by remember { mutableStateOf<Pair<String, List<String>>?>(null) }

    val username by postsViewModel.username.observeAsState(initial = "Cargando...")
    val userPosts by postsViewModel.userPosts.observeAsState(initial = emptyList())
    val profileImageUrl by postsViewModel.profileImageUrl.observeAsState()
    val context = LocalContext.current
    val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val stats by postsViewModel.getUserStats(currentUserId).observeAsState(initial = UserStats())

    val profileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri -> CoroutineScope(Dispatchers.IO).launch { postsViewModel.updateProfileImage(context, uri) } }
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddPostDialog = true },
                containerColor = Pink20,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Subir Canción", fontWeight = FontWeight.Bold) }
            )
        },
        containerColor = White
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                IconButton(onClick = { expandedSettings = true }, modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(Icons.Default.Settings, "Ajustes", tint = Color.Gray)
                    DropdownMenu(expanded = expandedSettings, onDismissRequest = { expandedSettings = false }) {
                        DropdownMenuItem(
                            text = { Text("Cerrar Sesión") }, 
                            onClick = { expandedSettings = false; postsViewModel.logout(context) }
                        )
                    }
                }
            }
            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    DisplayImageFromUrl(url = profileImageUrl, isCircle = true, modifier = Modifier.size(80.dp).background(Pink80, CircleShape).border(2.dp, Pink20, CircleShape).clickable {
                        profileLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "image/*" })
                    })
                    Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(24.dp).clip(CircleShape).background(Pink20).border(2.dp, White, CircleShape).padding(4.dp))
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = username, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Pink20, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = "@${username.lowercase().replace(" ", "")}", fontSize = 14.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        StatItem(userPosts.size.toString(), "Posts")
                        StatItem(stats.followers.size.toString(), "Seguidores", onClick = { showUsersList = "Seguidores" to stats.followers })
                        StatItem(stats.following.size.toString(), "Seguidos", onClick = { showUsersList = "Seguidos" to stats.following })
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(top = 16.dp), color = Color.LightGray.copy(alpha = 0.2f))
            MusicWall(postsViewModel, customPosts = userPosts)
        }
    }

    if (showAddPostDialog) {
        AddMusicPostDialog(postsViewModel = postsViewModel, onDismiss = { showAddPostDialog = false }, onPost = { title, artist, link, comment, cover, preview, trackId ->
            CoroutineScope(Dispatchers.IO).launch { postsViewModel.addMusicPost(title, artist, link, comment, cover, preview, trackId) }
            showAddPostDialog = false
        })
    }

    showUsersList?.let { (title, ids) ->
        UsersListDialog(title = title, userIds = ids, postsViewModel = postsViewModel, onDismiss = { showUsersList = null })
    }
}

@Composable
fun MusicWall(postsViewModel: PostViewModel, customPosts: List<Post>? = null) {
    val allPosts by postsViewModel.posts.observeAsState(initial = emptyList())
    val posts = customPosts ?: allPosts
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        items(posts, key = { it.id }) { post -> MusicCard(post = post, postsViewModel = postsViewModel) }
    }
}

@Composable
fun MusicCard(post: Post, postsViewModel: PostViewModel) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showCommentsDialog by remember { mutableStateOf(false) }
    var showUserProfile by remember { mutableStateOf(false) }

    val isPlaying = AudioPlayer.playingPostId == post.id
    val isPreparing = isPlaying && AudioPlayer.isPreparing
    val currentPos = if (isPlaying) AudioPlayer.posMs else 0
    val progress = currentPos.toFloat() / 30000f
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.96f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))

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
                    IconButton(
                        onClick = { scope.launch {
                            val freshUrl = if (post.trackId.isNotEmpty()) postsViewModel.refreshTrackUrl(post.trackId) ?: post.previewUrl else post.previewUrl
                            AudioPlayer.play(freshUrl, context, post.id)
                        } },
                        modifier = Modifier.align(Alignment.Center).size(64.dp).background(Color.Black.copy(alpha = 0.4f), CircleShape)
                    ) {
                        if (isPreparing) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(32.dp))
                        else Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                }

                if (isPlaying || currentPos > 0) {
                    Column(modifier = Modifier.align(Alignment.TopEnd).padding(12.dp), horizontalAlignment = Alignment.End) {
                        Text(text = "0:${(currentPos / 1000).coerceAtMost(30).toString().padStart(2, '0')} / 0:30", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(progress = progress.coerceIn(0f, 1f), modifier = Modifier.width(80.dp).height(4.dp).clip(RoundedCornerShape(2.dp)), color = Pink20, trackColor = Color.White.copy(alpha = 0.3f))
                    }
                }
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(post.trackTitle, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(post.artistName, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = Modifier.weight(1f).clickable { showUserProfile = true }, verticalAlignment = Alignment.CenterVertically) {
                    DisplayImageFromUrl(url = post.userProfileImage, isCircle = true, modifier = Modifier.size(32.dp).background(Pink80, CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(post.username, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        ClickableHashtagText(
                            text = post.userComment,
                            onHashtagClick = { tag ->
                                val intent = Intent(context, ComunitiesActivity::class.java).apply {
                                    putExtra("GENRE_EXTRA", tag)
                                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                                }
                                context.startActivity(intent)
                            }
                        )
                    }
                }

                IconButton(onClick = { showCommentsDialog = true }) {
                    Icon(Icons.Outlined.ChatBubbleOutline, null, tint = Color.Gray, modifier = Modifier.size(22.dp))
                }
                if (post.comments.isNotEmpty()) Text(text = "${post.comments.size}", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(end = 4.dp))

                if (post.userId == com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid) {
                    IconButton(onClick = { showEditDialog = true }) { Icon(Icons.Default.Edit, null, tint = Color.Gray, modifier = Modifier.size(20.dp)) }
                    IconButton(onClick = { postsViewModel.deletePost(post) }) { Icon(Icons.Default.Delete, null, tint = Color.Gray, modifier = Modifier.size(20.dp)) }
                }
                IconButton(onClick = { postsViewModel.toggleLike(post) }) {
                    val isLiked = post.likes.contains(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid)
                    Icon(if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, null, tint = if (isLiked) Pink20 else Color.Gray, modifier = Modifier.size(24.dp))
                }
                if (post.likes.isNotEmpty()) Text(text = "${post.likes.size}", fontWeight = FontWeight.Bold, color = Color.DarkGray)
            }
        }
    }

    if (showUserProfile) {
        UserProfileDialog(userId = post.userId, username = post.username, profileImageUrl = post.userProfileImage, postsViewModel = postsViewModel, onDismiss = { showUserProfile = false })
    }

    if (showCommentsDialog) {
        CommentsDialog(post = post, postsViewModel = postsViewModel, onDismiss = { showCommentsDialog = false })
    }

    if (showEditDialog) {
        var editedText by remember { mutableStateOf(post.userComment) }
        AlertDialog(onDismissRequest = { showEditDialog = false }, title = { Text(text = "Editar Comentario", fontWeight = FontWeight.Bold) },
            text = { OutlinedTextField(value = editedText, onValueChange = { editedText = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) },
            confirmButton = { Button(onClick = { postsViewModel.updatePostComment(post.id, editedText); showEditDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = Pink20)) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun ClickableHashtagText(text: String, onHashtagClick: (String) -> Unit) {
    val annotatedString = buildAnnotatedString {
        val words = text.split(" ")
        words.forEachIndexed { index, word ->
            if (word.startsWith("#") && word.length > 1) {
                pushStringAnnotation(tag = "HASHTAG", annotation = word.substring(1))
                withStyle(style = SpanStyle(color = Pink20, fontWeight = FontWeight.Bold)) {
                    append(word)
                }
                pop()
            } else {
                append(word)
            }
            if (index < words.size - 1) append(" ")
        }
    }

    ClickableText(
        text = annotatedString,
        style = TextStyle(fontSize = 12.sp, color = Color.Gray),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        onClick = { offset ->
            annotatedString.getStringAnnotations(tag = "HASHTAG", start = offset, end = offset)
                .firstOrNull()?.let { annotation ->
                    onHashtagClick(annotation.item)
                }
        }
    )
}

@Composable
fun UserProfileDialog(userId: String, username: String, profileImageUrl: String, postsViewModel: PostViewModel, onDismiss: () -> Unit) {
    val userPosts by postsViewModel.getUserPosts(userId).observeAsState(initial = emptyList())
    val stats by postsViewModel.getUserStats(userId).observeAsState(initial = UserStats())
    val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val isFollowing = stats.followers.contains(currentUserId)
    var showUsersList by remember { mutableStateOf<Pair<String, List<String>>?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = White) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cerrar") }
                    Text(text = "Perfil de $username", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                }
                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    DisplayImageFromUrl(url = profileImageUrl, isCircle = true, modifier = Modifier.size(80.dp).background(Pink80, CircleShape).border(2.dp, Pink20, CircleShape))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = username, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Pink20, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(text = "@${username.lowercase().replace(" ", "")}", fontSize = 14.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            StatItem(userPosts.size.toString(), "Posts")
                            StatItem(stats.followers.size.toString(), "Seguidores", onClick = { showUsersList = "Seguidores de $username" to stats.followers })
                            StatItem(stats.following.size.toString(), "Seguidos", onClick = { showUsersList = "Seguidos por $username" to stats.following })
                        }
                    }
                }
                if (userId != currentUserId) {
                    Button(
                        onClick = { postsViewModel.toggleFollow(userId) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isFollowing) Color.LightGray else Pink20),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = if (isFollowing) "Siguiendo" else "Seguir", fontWeight = FontWeight.Bold, color = if (isFollowing) Color.Black else Color.White)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(top = 16.dp), color = Color.LightGray.copy(alpha = 0.2f))
                Box(modifier = Modifier.weight(1f)) { MusicWall(postsViewModel, customPosts = userPosts) }
            }
        }
    }

    showUsersList?.let { (title, ids) ->
        UsersListDialog(title = title, userIds = ids, postsViewModel = postsViewModel, onDismiss = { showUsersList = null })
    }
}

@Composable
fun UsersListDialog(title: String, userIds: List<String>, postsViewModel: PostViewModel, onDismiss: () -> Unit) {
    val users by postsViewModel.getUsersSummaries(userIds).observeAsState(initial = emptyList())
    var selectedUserSummary by remember { mutableStateOf<UserSummary?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.7f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = title, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Pink20, modifier = Modifier.padding(bottom = 16.dp))
                if (users.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "No hay usuarios todavía", color = Color.Gray)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(users) { user ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { selectedUserSummary = user }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DisplayImageFromUrl(url = user.profileImageUrl, isCircle = true, modifier = Modifier.size(40.dp).background(Pink80, CircleShape))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(text = user.username, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
                        }
                    }
                }
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Pink20)) {
                    Text("Cerrar")
                }
            }
        }
    }

    selectedUserSummary?.let { user ->
        UserProfileDialog(userId = user.userId, username = user.username, profileImageUrl = user.profileImageUrl, postsViewModel = postsViewModel, onDismiss = { selectedUserSummary = null })
    }
}

@Composable
fun CommentsDialog(post: Post, postsViewModel: PostViewModel, onDismiss: () -> Unit) {
    var newComment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Comentarios", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(post.comments) { comment ->
                        val parts = comment.split(": ", limit = 2)
                        val author = parts.getOrNull(0) ?: "Anónimo"
                        val content = parts.getOrNull(1) ?: ""

                        Column(modifier = Modifier.padding(vertical = 4.dp).fillMaxWidth()) {
                            Text(text = author, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Pink20)
                            Text(text = content, fontSize = 14.sp)
                            HorizontalDivider(modifier = Modifier.padding(top = 4.dp), color = Color.LightGray.copy(alpha = 0.2f))
                        }
                    }
                    if (post.comments.isEmpty()) {
                        item { Text(text = "Sin comentarios aún. ¡Sé el primero!", color = Color.Gray, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(16.dp)) }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newComment,
                    onValueChange = { newComment = it },
                    placeholder = { Text(text = "Escribe un comentario...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newComment.isNotBlank()) {
                        postsViewModel.addCommentToPost(post, newComment)
                        newComment = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Pink20)
            ) { Text("Enviar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMusicPostDialog(postsViewModel: PostViewModel, onDismiss: () -> Unit, onPost: (String, String, String, String, String, String, String) -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    val results by postsViewModel.searchResults.observeAsState(initial = emptyList())
    var selectedTrack by remember { mutableStateOf<com.project.musiqueAndo.data.SpotifyTrack?>(null) }
    var comment by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(text = if (selectedTrack == null) "Buscar Canción" else "Tu Recomendación", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (selectedTrack == null) {
                OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it; if (it.length > 2) postsViewModel.searchSpotifyTracks(it) }, label = { Text("¿Qué canción buscas?") }, modifier = Modifier.fillMaxWidth(), leadingIcon = { Icon(Icons.Default.Search, null, tint = Pink20) }, shape = RoundedCornerShape(12.dp), singleLine = true)
                if (searchQuery.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(results) { track ->
                            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { selectedTrack = track }, colors = CardDefaults.cardColors(containerColor = Color.Transparent)) {
                                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(model = track.album.images.firstOrNull()?.url, contentDescription = null, modifier = Modifier.size(50.dp).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) { Text(text = track.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(text = track.artists.firstOrNull()?.name ?: "", color = Color.Gray, fontSize = 12.sp) }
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
                        Spacer(modifier = Modifier.width(12.dp)); Column(modifier = Modifier.weight(1f)) { Text(text = selectedTrack?.name ?: "", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1); Text(text = selectedTrack?.artists?.firstOrNull()?.name ?: "", color = Color.Gray) }
                        IconButton(onClick = { selectedTrack = null }) { Icon(Icons.Default.Refresh, null, tint = Pink20) }
                    }
                }
                OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("¿Por qué la compartes?") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), maxLines = 3)
            }
        } },
        confirmButton = { if (selectedTrack != null) { Button(onClick = { onPost(selectedTrack!!.name, selectedTrack!!.artists.firstOrNull()?.name ?: "", selectedTrack!!.external_urls["spotify"] ?: "", comment, selectedTrack!!.album.images.firstOrNull()?.url ?: "", selectedTrack!!.external_urls["preview"] ?: "", selectedTrack!!.id) }, colors = ButtonDefaults.buttonColors(containerColor = Pink20), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) { Text("Publicar Post", fontWeight = FontWeight.Bold) } } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun CommunitiesGridScreen(viewModel: PostViewModel) {
    val genres by viewModel.availableGenres.observeAsState(emptyList())
    val colors = listOf(Pink, Pink20, Color(0xFF673AB7), Color(0xFF2196F3), Pink40, Pink80, Color(0xFF4CAF50), Color(0xFF795548))
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(White).padding(16.dp)) {
        Text(text = "Explora Estilos", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black, modifier = Modifier.padding(bottom = 16.dp))
        
        if (genres.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "Aún no hay comunidades", color = Color.Gray)
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(genres) { index, genreStat ->
                    Card(modifier = Modifier.fillMaxWidth().aspectRatio(3.5f).clickable {
                        val intent = Intent(context, ComunitiesActivity::class.java).apply {
                            putExtra("GENRE_EXTRA", genreStat.name)
                            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                        }
                        context.startActivity(intent)
                    }, shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = colors[index % colors.size]), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "#${genreStat.name}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(text = "${genreStat.postCount} posts", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                            }
                        }
                    }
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
fun StatItem(count: String, label: String, onClick: (() -> Unit)? = null) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Text(text = count, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color.Black)
        Text(text = label, fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
    }
}
