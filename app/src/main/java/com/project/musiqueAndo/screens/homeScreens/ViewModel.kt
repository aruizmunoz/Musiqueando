package com.project.musiqueAndo.screens.homeScreens

import android.content.ContentValues.TAG
import android.net.Uri
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

data class Post(
    val id: String,
    val imageUrl: String
)

class PostViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()

    private val _snackbarMessage = MutableLiveData<String>()
    val snackbarMessage: LiveData<String> get() = _snackbarMessage

    private val _posts = MutableLiveData<List<Post>>()  // Cambia a List<Post>
    val posts: LiveData<List<Post>> get() = _posts  // Cambia a List<Post>

    private val _username = MutableLiveData<String>()
    val username: LiveData<String> get() = _username

    init {
        _posts.value = listOf()
        _username.value = ""
        CoroutineScope(Dispatchers.IO).launch {
            retrievePostsFromFirestore()
        }
    }

    fun addPost(post: Post) {  // Cambia a Post
        val updatedPosts = _posts.value?.toMutableList() ?: mutableListOf()
        updatedPosts.add(post)
        _posts.value = updatedPosts
    }

    fun updateUsername(newUsername: String) {
        _username.value = newUsername
    }

    suspend fun addPostToFirestore(uri: Uri) {
        val storage = Firebase.storage
        val storageRef = storage.reference
        val postId = UUID.randomUUID().toString()
        val fileRef = storageRef.child("posts/$postId")

        val uploadTask = fileRef.putFile(uri)
        uploadTask.addOnSuccessListener {
            println("Archivo subido con éxito.")
            fileRef.downloadUrl.addOnSuccessListener { downloadUri ->
                println("URL de descarga obtenida con éxito.")
                CoroutineScope(Dispatchers.IO).launch {
                    val db = Firebase.firestore
                    val post = Post(
                        id = postId,
                        imageUrl = downloadUri.toString()
                    )
                    withContext(Dispatchers.IO) {
                        db.collection("posts")
                            .add(post)
                            .addOnSuccessListener { documentReference ->
                                println("DocumentSnapshot added with ID: ${documentReference.id}")
                                // Añade el post a _posts sólo después de que se haya añadido con éxito a Firestore
                                addPost(post)
                            }
                            .addOnFailureListener { e ->
                                println("Error adding document: ${e.message}")
                            }
                    }
                }
            }.addOnFailureListener { exception ->
                println("Error al obtener la URL de descarga: ${exception.message}")
            }
        }.addOnFailureListener { exception ->
            println("Error al subir el archivo: ${exception.message}")
        }
    }

    val PAGE_SIZE = 6
    var lastVisible: DocumentSnapshot? = null

    suspend fun retrievePostsFromFirestore() {
        val db = Firebase.firestore
        var query = db.collection("posts")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(PAGE_SIZE.toLong())

        if (lastVisible != null) {
            query = query.startAfter(lastVisible!!)
        }

        query.get()
            .addOnSuccessListener { documents ->
                for (document in documents) {
                    val uri = document.data["uri"]
                    val post = if (uri != null) {
                        Post(
                            id = document.data["id"] as String,
                            imageUrl = uri as String
                        )
                    } else {
                        null
                    }

                    if (post != null) {
                        addPost(post)
                    }
                }

                if (documents.size() > 0) {
                    // Guarda el último documento visible
                    lastVisible = documents.documents[documents.size() - 1]
                }
            }
            .addOnFailureListener { exception ->
                println("Error getting documents: $exception")
            }
    }

    fun signUpAndSendVerificationEmail(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val currentUser = auth.currentUser
                    currentUser?.sendEmailVerification()
                        ?.addOnCompleteListener { verificationTask ->
                            if (verificationTask.isSuccessful) {
                                _snackbarMessage.value =
                                    "Correo de verificación enviado. Por favor, revisa tu bandeja de entrada."
                            } else {
                                _snackbarMessage.value =
                                    "Error al enviar el correo de verificación: ${verificationTask.exception?.message}"
                            }
                        }
                } else {
                    _snackbarMessage.value = "Error al registrarse: ${task.exception?.message}"
                }
            }
    }

    suspend fun deletePostFromFirestore(postId: String?) {
        val db = Firebase.firestore
        val storage = Firebase.storage

        // Comprueba si postId es null
        if (postId != null) {
            // Borrar el post de Firestore
            db.collection("posts").document(postId)
                .delete()
                .addOnSuccessListener {
                    Log.d(TAG, "DocumentSnapshot successfully deleted!")
                    // Borrar el post de la lista de posts en el ViewModel
                    _posts.value = _posts.value?.filter { it.id != postId }
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Error deleting document", e)
                }

            // Borrar la imagen del almacenamiento de Firebase
            val storageRef = storage.reference.child("posts/$postId")
            storageRef.delete()
                .addOnSuccessListener {
                    Log.d(TAG, "File successfully deleted!")
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Error deleting file", e)
                }
        } else {
            Log.w(TAG, "Error: postId is null")
        }
    }






}
