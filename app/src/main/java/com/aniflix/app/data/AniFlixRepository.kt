package com.aniflix.app.data

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await

data class AnimeRecord(
    val id: String = "",
    val title: String = "",
    val synopsis: String = "",
    val genres: List<String> = emptyList(),
    val posterUrl: String = "",
    val releaseYear: Int = 0,
    val status: String = "ONGOING",
    val featured: Boolean = false
)

data class EpisodeRecord(
    val id: String = "",
    val title: String = "",
    val number: Int = 1,
    val videoUrl: String = "",
    val durationSeconds: Long = 0
)

data class NewsRecord(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val publishedAt: Long = 0
)

/**
 * Firebase-backed data layer.
 * Admin privileges are never stored in the app: the backend assigns custom claims.
 */
class AniFlixRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(),
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance()
) {
    suspend fun registerUser(name: String, email: String, password: String) {
        require(name.isNotBlank()) { "Ismni kiriting" }
        require(password.length >= 8) { "Parol kamida 8 ta belgidan iborat bo‘lsin" }
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Hisob yaratilmadi")
        // Verification email is sent before the profile write so Firestore rules
        // cannot prevent the user from receiving the verification link.
        user.sendEmailVerification().await()
        db.collection("users").document(user.uid).set(
            mapOf(
                "name" to name.trim(),
                "email" to email.trim(),
                "role" to "user",
                "createdAt" to System.currentTimeMillis()
            )
        ).await()
    }

    suspend fun signIn(email: String, password: String): Boolean {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
        val user = auth.currentUser ?: error("Hisob topilmadi")
        if ((user.email ?: "").equals("rdja1717@gmail.com", ignoreCase = true)) {
            user.reload().await()
            if (!user.isEmailVerified) {
                error("Asosiy admin emailini avval tasdiqlang.")
            }
            functions.getHttpsCallable("claimOwner").call().await()
        }
        val token = auth.currentUser?.getIdToken(true)?.await()
        return token?.claims?.get("admin") == true || token?.claims?.get("owner") == true
    }

    suspend fun requestAdminAccess() {
        val user = auth.currentUser ?: error("Avval hisobga kiring")
        user.reload().await()
        if (!user.isEmailVerified) error("Avval emailingizga yuborilgan tasdiqlash havolasini oching.")
        db.collection("adminRequests").document(user.uid).set(
            mapOf(
                "uid" to user.uid,
                "email" to (user.email ?: ""),
                "status" to "pending",
                "requestedAt" to System.currentTimeMillis()
            )
        ).await()
    }

    fun currentEmail(): String? = auth.currentUser?.email

    suspend fun isOwner(): Boolean {
        val token = auth.currentUser?.getIdToken(true)?.await()
        return token?.claims?.get("owner") == true
    }

    fun signOut() = auth.signOut()

    suspend fun loadAnime(): List<AnimeRecord> {
        return db.collection("anime").get().await().documents.mapNotNull { doc ->
            doc.toObject(AnimeRecord::class.java)?.copy(id = doc.id)
        }
    }

    suspend fun saveAnime(anime: AnimeRecord): String {
        val data = hashMapOf(
            "title" to anime.title,
            "synopsis" to anime.synopsis,
            "genres" to anime.genres,
            "posterUrl" to anime.posterUrl,
            "releaseYear" to anime.releaseYear,
            "status" to anime.status,
            "featured" to anime.featured
        )
        val ref = if (anime.id.isBlank()) db.collection("anime").document()
            else db.collection("anime").document(anime.id)
        ref.set(data).await()
        return ref.id
    }

    suspend fun deleteAnime(animeId: String) {
        db.collection("anime").document(animeId).delete().await()
    }

    suspend fun loadEpisodes(animeId: String, seasonId: String = "season-1"): List<EpisodeRecord> {
        return db.collection("anime").document(animeId).collection("seasons").document(seasonId)
            .collection("episodes").orderBy("number").get().await().documents.mapNotNull { doc ->
                doc.toObject(EpisodeRecord::class.java)?.copy(id = doc.id)
            }
    }

    suspend fun saveEpisode(animeId: String, seasonId: String, episode: EpisodeRecord) {
        val data = hashMapOf(
            "title" to episode.title,
            "number" to episode.number,
            "videoUrl" to episode.videoUrl,
            "durationSeconds" to episode.durationSeconds
        )
        val ref = if (episode.id.isBlank())
            db.collection("anime").document(animeId).collection("seasons").document(seasonId)
                .collection("episodes").document()
        else db.collection("anime").document(animeId).collection("seasons").document(seasonId)
            .collection("episodes").document(episode.id)
        ref.set(data).await()
    }

    suspend fun uploadFile(folder: String, fileName: String, uri: Uri): String {
        require(folder in setOf("posters", "anime", "music")) { "Invalid upload folder" }
        val ref = storage.reference.child("$folder/$fileName")
        ref.putFile(uri).await()
        return ref.downloadUrl.await().toString()
    }

    suspend fun loadAdminRequests(): List<Map<String, String>> {
        return db.collection("adminRequests").get().await().documents.map { doc ->
            mapOf(
                "uid" to doc.id,
                "email" to (doc.getString("email") ?: ""),
                "status" to (doc.getString("status") ?: "pending")
            )
        }
    }

    suspend fun approveAdmin(uid: String) {
        functions.getHttpsCallable("approveAdmin").call(mapOf("uid" to uid)).await()
        auth.currentUser?.getIdToken(true)?.await()
    }

    suspend fun revokeAdmin(uid: String) {
        functions.getHttpsCallable("revokeAdmin").call(mapOf("uid" to uid)).await()
        auth.currentUser?.getIdToken(true)?.await()
    }

    suspend fun loadNews(): List<NewsRecord> {
        return db.collection("news")
            .orderBy("publishedAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(20)
            .get().await().documents.mapNotNull { doc ->
                doc.toObject(NewsRecord::class.java)?.copy(id = doc.id)
            }
    }

    suspend fun loadBackgroundMusic(): String? {
        return db.collection("settings").document("backgroundMusic").get().await()
            .getString("url")
    }

    suspend fun saveBackgroundMusic(url: String) {
        require(url.startsWith("https://")) { "Musiqa URL HTTPS bo‘lishi kerak" }
        db.collection("settings").document("backgroundMusic").set(
            mapOf("url" to url, "updatedAt" to System.currentTimeMillis())
        ).await()
    }

    suspend fun publishNews(news: NewsRecord) {
        require(news.title.isNotBlank()) { "Yangilik sarlavhasini kiriting" }
        require(news.body.isNotBlank()) { "Yangilik matnini kiriting" }
        db.collection("news").add(
            mapOf(
                "title" to news.title.trim(),
                "body" to news.body.trim(),
                "publishedAt" to System.currentTimeMillis()
            )
        ).await()
    }
}
