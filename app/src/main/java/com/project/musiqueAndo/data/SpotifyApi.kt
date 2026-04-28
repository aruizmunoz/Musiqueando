package com.project.musiqueAndo.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

// Modelos de Deezer adaptados para tu App
data class DeezerSearchResponse(val data: List<DeezerTrack>)
data class DeezerTrack(
    val title: String,
    val artist: DeezerArtist,
    val album: DeezerAlbum,
    val link: String,
    val preview: String // <--- Añadido para que el ViewModel pueda leer el audio
)
data class DeezerArtist(val name: String)
data class DeezerAlbum(val cover_big: String)

// Mantenemos estos nombres para que HomeActivity no falle
data class SpotifyTrack(
    val name: String,
    val artists: List<SpotifyArtist>,
    val album: SpotifyAlbum,
    val external_urls: Map<String, String>
)
data class SpotifyArtist(val name: String)
data class SpotifyAlbum(val images: List<SpotifyImage>)
data class SpotifyImage(val url: String)

interface MusicService {
    @GET("search")
    suspend fun searchTracks(@Query("q") query: String): DeezerSearchResponse
}

object SpotifyRetrofit {
    private const val BASE_URL = "https://api.deezer.com/"
    
    val service: MusicService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MusicService::class.java)
    }
}
