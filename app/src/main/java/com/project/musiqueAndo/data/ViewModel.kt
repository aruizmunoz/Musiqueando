package com.project.musiqueAndo.data

import android.app.Activity
import android.content.ContentValues.TAG
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.project.musiqueAndo.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.util.*

data class Post(
    var id: String = "",
    val userId: String = "",
    val username: String = "",
    val userProfileImage: String = "",
    val trackTitle: String = "",
    val artistName: String = "",
    val coverUrl: String = "",
    val musicLink: String = "",
    val previewUrl: String = "", 
    val trackId: String = "", 
    val userComment: String = "",
    val genre: String = "General",
    val comments: MutableList<String> = mutableListOf(),
    val likes: MutableList<String> = mutableListOf(),
    val createdAt: Long = System.currentTimeMillis()
)

data class UserStats(
    val followers: List<String> = emptyList(),
    val following: List<String> = emptyList()
)

data class UserSummary(
    val userId: String = "",
    val username: String = "",
    val profileImageUrl: String = ""
)

data class AppNotification(
    var id: String = "",
    val toUserId: String = "",
    val fromUserId: String = "",
    val fromUsername: String = "",
    val fromUserProfileImage: String = "",
    val type: String = "", // "like", "comment", "follow"
    val postId: String = "",
    val message: String = "",
    val trackTitle: String = "",
    val artistName: String = "",
    val coverUrl: String = "",
    val previewUrl: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    @get:PropertyName("read") @set:PropertyName("read") var read: Boolean = false
)

data class GenreStats(
    val name: String,
    val postCount: Int
)

class PostViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val db = Firebase.firestore
    private var userPostsListener: ListenerRegistration? = null
    private var notificationListener: ListenerRegistration? = null

    private val _posts = MutableLiveData<List<Post>>()
    val posts: LiveData<List<Post>> get() = _posts

    private val _userPosts = MutableLiveData<List<Post>>()
    val userPosts: LiveData<List<Post>> get() = _userPosts

    private val _filteredPosts = MutableLiveData<List<Post>?>()
    val filteredPosts: LiveData<List<Post>?> get() = _filteredPosts

    private val _username = MutableLiveData<String>()
    val username: LiveData<String> get() = _username

    private val _profileImageUrl = MutableLiveData<String?>()
    val profileImageUrl: LiveData<String?> get() = _profileImageUrl

    private val _searchResults = MutableLiveData<List<SpotifyTrack>>()
    val searchResults: LiveData<List<SpotifyTrack>> get() = _searchResults

    private val _unreadNotifications = MutableLiveData<List<AppNotification>>()
    val unreadNotifications: LiveData<List<AppNotification>> get() = _unreadNotifications

    private val _availableGenres = MutableLiveData<List<GenreStats>>()
    val availableGenres: LiveData<List<GenreStats>> get() = _availableGenres

    init {
        fetchUserData()
        retrievePostsFromFirestore()
        retrieveUserPostsFromFirestore()
        listenForNotifications()
    }

    private fun fetchUserData() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId).addSnapshotListener { document, _ ->
            if (document != null && document.exists()) {
                _username.value = document.getString("username") ?: "Usuario"
                _profileImageUrl.value = document.getString("profileImageUrl")
            }
        }
    }

    private fun listenForNotifications() {
        val userId = auth.currentUser?.uid
        if (userId == null) return

        notificationListener?.remove()
        notificationListener = db.collection("notifications")
            .whereEqualTo("toUserId", userId)
            .whereEqualTo("read", false)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener
                val list = snapshots?.documents?.mapNotNull { doc ->
                    doc.toObject(AppNotification::class.java)?.apply { id = doc.id }
                } ?: emptyList()
                _unreadNotifications.postValue(list)
            }
    }

    fun sendNotification(toUserId: String, type: String, message: String, postId: String = "", postData: Post? = null) {
        val currentUserId = auth.currentUser?.uid ?: return
        if (currentUserId == toUserId) return

        val notif = AppNotification(
            toUserId = toUserId, fromUserId = currentUserId,
            fromUsername = _username.value ?: "Usuario",
            fromUserProfileImage = _profileImageUrl.value ?: "",
            type = type, postId = postId, message = message,
            trackTitle = postData?.trackTitle ?: "",
            artistName = postData?.artistName ?: "",
            coverUrl = postData?.coverUrl ?: "",
            previewUrl = postData?.previewUrl ?: "",
            timestamp = System.currentTimeMillis(), read = false
        )
        db.collection("notifications").add(notif)
    }

    fun markNotificationAsRead(notificationId: String) {
        if (notificationId.isNotEmpty()) {
            db.collection("notifications").document(notificationId).update("read", true)
        }
    }

    fun markAllNotificationsAsRead() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("notifications")
            .whereEqualTo("toUserId", userId)
            .whereEqualTo("read", false)
            .get()
            .addOnSuccessListener { snapshots ->
                val batch = db.batch()
                for (doc in snapshots.documents) {
                    batch.update(doc.reference, "read", true)
                }
                batch.commit()
            }
    }

    fun searchSpotifyTracks(query: String) {
        if (query.length < 3) {
            _searchResults.value = emptyList()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = SpotifyRetrofit.service.searchTracks(query)
                val mappedResults = response.data.map { deezerTrack ->
                    SpotifyTrack(
                        id = deezerTrack.id.toString(),
                        name = deezerTrack.title,
                        artists = listOf(SpotifyArtist(deezerTrack.artist.name)),
                        album = SpotifyAlbum(listOf(SpotifyImage(deezerTrack.album.cover_big))),
                        external_urls = mapOf("spotify" to deezerTrack.link, "preview" to deezerTrack.preview)
                    )
                }
                _searchResults.postValue(mappedResults)
            } catch (e: Exception) {
                Log.e("MusicSearch", "Error: ${e.message}")
                _searchResults.postValue(emptyList())
            }
        }
    }

    suspend fun refreshTrackUrl(trackId: String): String? {
        return try {
            if (trackId.isEmpty()) return null
            SpotifyRetrofit.service.getTrack(trackId).preview
        } catch (e: Exception) { null }
    }

    suspend fun updateProfileImage(context: Context, uri: Uri) {
        try {
            val userId = auth.currentUser?.uid ?: return
            val inputStream = context.contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
            val base64Image = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
            db.collection("users").document(userId).update("profileImageUrl", "data:image/jpeg;base64,$base64Image").await()
        } catch (e: Exception) { Log.e(TAG, "Error updating profile image", e) }
    }

    suspend fun addMusicPost(trackTitle: String, artist: String, link: String, comment: String, cover: String = "", preview: String = "", trackId: String = "") {
        try {
            val userId = auth.currentUser?.uid ?: return
            val user = _username.value ?: auth.currentUser?.displayName ?: "Usuario"
            val userImage = _profileImageUrl.value ?: ""
            val genre = detectGenre(comment) ?: "General"

            val newPost = Post(
                userId = userId, username = user, userProfileImage = userImage,
                trackTitle = trackTitle, artistName = artist, coverUrl = cover,
                musicLink = link, previewUrl = preview, trackId = trackId,
                userComment = comment, genre = genre, createdAt = System.currentTimeMillis()
            )
            db.collection("posts").add(newPost).await()
        } catch (e: Exception) { Log.e(TAG, "Error: ${e.message}") }
    }

    fun retrievePostsFromFirestore() {
        db.collection("posts").orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, _ ->
                val postsList = snapshots?.map { doc -> doc.toObject(Post::class.java).apply { id = doc.id } } ?: emptyList()
                _posts.postValue(postsList)
                val statsMap = postsList.filter { it.genre != "General" && it.genre.isNotEmpty() }
                    .groupBy { it.genre }
                    .map { (genre, list) -> GenreStats(genre, list.size) }
                    .sortedByDescending { it.postCount }
                _availableGenres.postValue(statsMap)
            }
    }

    fun filterPostsByGenre(genre: String) {
        _filteredPosts.value = null
        db.collection("posts")
            .whereEqualTo("genre", genre)
            .get()
            .addOnSuccessListener { snapshots ->
                val list = snapshots?.map { doc -> 
                    doc.toObject(Post::class.java).apply { id = doc.id } 
                } ?: emptyList()
                _filteredPosts.postValue(list.sortedByDescending { it.createdAt })
            }
            .addOnFailureListener {
                _filteredPosts.postValue(emptyList())
            }
    }

    fun retrieveUserPostsFromFirestore() {
        val userId = auth.currentUser?.uid ?: return
        userPostsListener?.remove()
        userPostsListener = db.collection("posts")
            .whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener
                _userPosts.postValue(snapshots?.map { doc -> doc.toObject(Post::class.java).apply { id = doc.id } } ?: emptyList())
            }
    }

    fun getUserPosts(userId: String): LiveData<List<Post>> {
        val liveData = MutableLiveData<List<Post>>()
        db.collection("posts")
            .whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, _ ->
                liveData.postValue(snapshots?.map { doc -> doc.toObject(Post::class.java).apply { id = doc.id } } ?: emptyList())
            }
        return liveData
    }

    fun getUserStats(userId: String): LiveData<UserStats> {
        val stats = MutableLiveData<UserStats>()
        db.collection("users").document(userId).addSnapshotListener { document, _ ->
            if (document != null && document.exists()) {
                val followers = document.get("followers") as? List<String> ?: emptyList()
                val following = document.get("following") as? List<String> ?: emptyList()
                stats.postValue(UserStats(followers, following))
            } else {
                stats.postValue(UserStats())
            }
        }
        return stats
    }

    fun getUsersSummaries(userIds: List<String>): LiveData<List<UserSummary>> {
        val users = MutableLiveData<List<UserSummary>>()
        if (userIds.isEmpty()) {
            users.postValue(emptyList())
            return users
        }
        db.collection("users").whereIn(FieldPath.documentId(), userIds.take(10)).get().addOnSuccessListener { snapshots ->
            users.postValue(snapshots.map { doc ->
                UserSummary(
                    userId = doc.id,
                    username = doc.getString("username") ?: "Usuario",
                    profileImageUrl = doc.getString("profileImageUrl") ?: ""
                )
            })
        }
        return users
    }

    fun toggleFollow(targetUserId: String) {
        val currentUserId = auth.currentUser?.uid ?: return
        if (currentUserId == targetUserId) return
        val targetUserRef = db.collection("users").document(targetUserId)
        val currentUserRef = db.collection("users").document(currentUserId)

        db.runTransaction { transaction ->
            val targetDoc = transaction.get(targetUserRef)
            val followers = targetDoc.get("followers") as? List<String> ?: emptyList()
            val isFollowing = followers.contains(currentUserId)
            if (isFollowing) {
                transaction.update(targetUserRef, "followers", FieldValue.arrayRemove(currentUserId))
                transaction.update(currentUserRef, "following", FieldValue.arrayRemove(targetUserId))
                false
            } else {
                transaction.update(targetUserRef, "followers", FieldValue.arrayUnion(currentUserId))
                transaction.update(currentUserRef, "following", FieldValue.arrayUnion(targetUserId))
                true
            }
        }.addOnSuccessListener { shouldNotify ->
            if (shouldNotify) {
                sendNotification(targetUserId, "follow", "${_username.value ?: "Alguien"} ha empezado a seguirte")
            }
        }
    }

    fun toggleLike(post: Post) {
        val userId = auth.currentUser?.uid ?: return
        val newLikes = post.likes.toMutableList()
        val isAdding = !newLikes.contains(userId)
        if (isAdding) newLikes.add(userId) else newLikes.remove(userId)
        db.collection("posts").document(post.id).update("likes", newLikes).addOnSuccessListener {
            if (isAdding) sendNotification(post.userId, "like", "${_username.value ?: "Alguien"} le dio a me gusta a tu post", post.id, post)
        }
    }

    fun addCommentToPost(post: Post, text: String) {
        val currentUserId = auth.currentUser?.uid ?: return
        val newComments = post.comments.toMutableList()
        newComments.add("${_username.value}: $text")
        val updates = mutableMapOf<String, Any>("comments" to newComments)
        detectGenre(text)?.let { updates["genre"] = it }
        db.collection("posts").document(post.id).update(updates).addOnSuccessListener {
            sendNotification(post.userId, "comment", "${_username.value ?: "Alguien"} comentó en tu post", post.id, post)
        }
    }

    private fun detectGenre(text: String): String? {
        val regex = Regex("#(\\w+)")
        val match = regex.find(text)
        return match?.groupValues?.get(1)?.lowercase()?.replaceFirstChar { it.uppercase() }
    }

    fun updatePostComment(postId: String, newComment: String) {
        if (postId.isEmpty()) return
        val genre = detectGenre(newComment) ?: "General"
        db.collection("posts").document(postId).update(mapOf("userComment" to newComment, "genre" to genre))
    }

    fun deletePost(post: Post) {
        if (post.userId == auth.currentUser?.uid) db.collection("posts").document(post.id).delete()
    }

    fun logout(context: Context) {
        auth.signOut()
        val intent = Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK }
        context.startActivity(intent)
        (context as? Activity)?.finish()
    }
}
