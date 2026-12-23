package com.felix.pabachatroom

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class ChatMessage(
    val id: String? = null,
    val sender: String,
    val message: String,
    val color: String = "#DBEAFE"
)

data class ActiveUser(
    val id: String? = null,
    val username: String
)

data class GalleryItem(
    val id: String? = null,
    val sender: String,
    val url: String
)

object GalleryClient {
    private const val BASE_URL = "https://6b2966d29778255df633dc75.mockapi.io/api/v1/"

    val service: GalleryApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GalleryApiService::class.java)
    }
}

object ChatClient {
    private const val BASE_URL = "https://6b101298c997849d0c515965.mockapi.io/apikelas/v1/"

    val service: ChatApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ChatApiService::class.java)
    }
}

interface GalleryApiService {
    @GET("gallery")
    suspend fun getGallery(): List<GalleryItem>

    @POST("gallery")
    suspend fun addImage(@Body item: GalleryItem): GalleryItem
}

interface ChatApiService {
    @GET("messages")
    suspend fun getMessages(): List<ChatMessage>

    @POST("messages")
    suspend fun sendMessage(@Body chatMessage: ChatMessage): ChatMessage

    @GET("users")
    suspend fun getActiveUsers(): List <ActiveUser>

    @POST("users")
    suspend fun registerUser(@Body user: ActiveUser): ActiveUser

    @DELETE("users/{id}")
    suspend fun removeUser (@Path("id") userId: String)
}
