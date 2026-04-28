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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.project.musiqueAndo.MainActivity
import com.project.musiqueAndo.Routes.LoginScreen
import kotlinx.coroutines.CoroutineScope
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
    val previewUrl: String = "", // URL del audio de 30 segundos
    val userComment: String = "",
    val genre: String = "",
    val comments: MutableList<String> = mutableListOf(),
    val likes: MutableList<String> = mutableListOf(),
    val createdAt: Long = System.currentTimeMillis()
)

class PostViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val db = Firebase.firestore

    private val _posts = MutableLiveData<List<Post>>()
    val posts: LiveData<List<Post>> get() = _posts

    private val _filteredPosts = MutableLiveData<List<Post>>()
    val filteredPosts: LiveData<List<Post>> get() = _filteredPosts

    private val _username = MutableLiveData<String>()
    val username: LiveData<String> get() = _username

    private val _profileImageUrl = MutableLiveData<String?>()
    val profileImageUrl: LiveData<String?> get() = _profileImageUrl

    private val _searchResults = MutableLiveData<List<SpotifyTrack>>()
    val searchResults: LiveData<List<SpotifyTrack>> get() = _searchResults

    init {
        fetchUserData()
        retrievePostsFromFirestore()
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

    fun searchSpotifyTracks(query: String) {
        if (query.length < 3) {
            _searchResults.value = emptyList()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = SpotifyRetrofit.service.searchTracks(query)
                val mappedResults = response.data.map { deezerTrack ->
                    SpotifyTrack(
                        name = deezerTrack.title,
                        artists = listOf(SpotifyArtist(deezerTrack.artist.name)),
                        album = SpotifyAlbum(listOf(SpotifyImage(deezerTrack.album.cover_big))),
                        external_urls = mapOf(
                            "spotify" to deezerTrack.link,
                            "preview" to deezerTrack.preview 
                        )
                    )
                }
                _searchResults.postValue(mappedResults)
            } catch (e: Exception) {
                Log.e("MusicSearch", "Error en la búsqueda con Deezer: ${e.message}")
            }
        }
    }

    suspend fun updateProfileImage(context: Context, uri: Uri) {
        try {
            val userId = auth.currentUser?.uid ?: return
            val inputStream = context.contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
            val byteArray = outputStream.toByteArray()
            val base64Image = Base64.encodeToString(byteArray, Base64.NO_WRAP)
            val imageString = "data:image/jpeg;base64,$base64Image"

            db.collection("users").document(userId).update("profileImageUrl", imageString).await()
        } catch (e: Exception) {
            Log.e(TAG, "Error updating profile image", e)
        }
    }

    suspend fun addMusicPost(trackTitle: String, artist: String, link: String, comment: String, cover: String = "", preview: String = "") {
        try {
            val userId = auth.currentUser?.uid ?: return
            val user = _username.value ?: "Usuario"
            val userImage = _profileImageUrl.value ?: ""
            val detectedGenre = comment.split(" ").find { it.startsWith("#") }?.removePrefix("#") ?: "General"

            val newPost = Post(
                userId = userId,
                username = user,
                userProfileImage = userImage,
                trackTitle = trackTitle,
                artistName = artist,
                coverUrl = cover,
                musicLink = link,
                previewUrl = preview,
                userComment = comment,
                genre = detectedGenre
            )
            db.collection("posts").add(newPost).await()
        } catch (e: Exception) {
            Log.e(TAG, "Error al subir post musical: ${e.message}")
        }
    }

    fun retrievePostsFromFirestore() {
        db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, _ ->
                val postsList = snapshots?.map { doc ->
                    val post = doc.toObject(Post::class.java)
                    post.id = doc.id
                    post
                } ?: emptyList()
                _posts.postValue(postsList)
            }
    }

    fun filterPostsByGenre(genreName: String) {
        db.collection("posts")
            .whereEqualTo("genre", genreName)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, _ ->
                val postsList = snapshots?.map { doc ->
                    val post = doc.toObject(Post::class.java)
                    post.id = doc.id
                    post
                } ?: emptyList()
                _filteredPosts.postValue(postsList)
            }
    }

    fun toggleLike(post: Post) {
        val userId = auth.currentUser?.uid ?: return
        val newLikes = post.likes.toMutableList()
        if (newLikes.contains(userId)) newLikes.remove(userId) else newLikes.add(userId)
        db.collection("posts").document(post.id).update("likes", newLikes)
    }

    fun addCommentToPost(post: Post, text: String) {
        val newComments = post.comments.toMutableList()
        newComments.add("${_username.value}: $text")
        db.collection("posts").document(post.id).update("comments", newComments)
    }

    fun updatePostComment(postId: String, newComment: String) {
        if (postId.isEmpty()) return
        db.collection("posts").document(postId).update("userComment", newComment)
            .addOnSuccessListener { Log.d(TAG, "Comentario actualizado") }
            .addOnFailureListener { e -> Log.e(TAG, "Error al actualizar comentario", e) }
    }

    fun deletePost(post: Post) {
        val currentUser = auth.currentUser?.uid
        if (post.userId == currentUser) {
            db.collection("posts").document(post.id).delete()
                .addOnSuccessListener { Log.d(TAG, "Post eliminado") }
                .addOnFailureListener { e -> Log.e(TAG, "Error al borrar post", e) }
        }
    }

    fun logout(context: Context) {
        auth.signOut()
        val intent = Intent(context, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        context.startActivity(intent)
        (context as? Activity)?.finish()
    }
}
