package com.aniflix.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.aniflix.app.data.AniFlixRepository
import com.aniflix.app.data.AnimeRecord
import com.aniflix.app.data.EpisodeRecord
import com.aniflix.app.data.NewsRecord
import coil.compose.AsyncImage


private val Ink = Color(0xFF090B12)
private val Panel = Color(0xFF151A27)
private val Violet = Color(0xFF8B5CF6)
private val Cyan = Color(0xFF22D3EE)
private val Muted = Color(0xFF9AA4B2)

data class Anime(
    val title: String,
    val genre: String,
    val year: String,
    val rating: String,
    val description: String,
    val accent: Color,
    val id: String = "",
    val posterUrl: String = ""
)

// Katalog boshida bo‘sh: animelarni faqat admin qo‘shadi.

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AniFlixApp() }
    }
}

@Composable
fun AniFlixApp() {
    var tab by remember { mutableStateOf("Home") }
    var query by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("All") }
    var selectedAnime by remember { mutableStateOf<Anime?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localPrefs = remember(context) { context.getSharedPreferences("aniflix_local", android.content.Context.MODE_PRIVATE) }
    var favorites by remember { mutableStateOf(localPrefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
    var watchHistory by remember { mutableStateOf(localPrefs.getString("history", "")?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()) }
    LaunchedEffect(favorites) {
        localPrefs.edit().putStringSet("favorites", favorites.toSet()).apply()
    }
    LaunchedEffect(watchHistory) {
        localPrefs.edit().putString("history", watchHistory.joinToString("\n")).apply()
    }
    LaunchedEffect(selectedAnime?.title) {
        selectedAnime?.let { viewed ->
            watchHistory = (listOf(viewed.title) + watchHistory.filterNot { it == viewed.title }).take(30)
        }
    }
    var showAdmin by remember { mutableStateOf(AniFlixRepository().currentEmail() == null) }
    var adminCode by remember { mutableStateOf("") }
    var musicEnabled by remember { mutableStateOf(localPrefs.getBoolean("music_enabled", true)) }
    var backgroundMusicUrl by remember { mutableStateOf("") }
    val musicPlayer = remember(context) { ExoPlayer.Builder(context).build() }
    DisposableEffect(musicPlayer) {
        onDispose { musicPlayer.release() }
    }
    LaunchedEffect(musicEnabled) {
        localPrefs.edit().putBoolean("music_enabled", musicEnabled).apply()
    }
    LaunchedEffect(Unit) {
        try { backgroundMusicUrl = AniFlixRepository().loadBackgroundMusic().orEmpty() } catch (_: Exception) { }
    }
    LaunchedEffect(showAdmin) {
        if (!showAdmin) {
            try { backgroundMusicUrl = AniFlixRepository().loadBackgroundMusic().orEmpty() } catch (_: Exception) { }
        }
    }
    LaunchedEffect(backgroundMusicUrl, musicEnabled, selectedAnime) {
        if (backgroundMusicUrl.isBlank()) {
            musicPlayer.pause()
        } else {
            val currentUrl = musicPlayer.currentMediaItem?.localConfiguration?.uri?.toString()
            if (currentUrl != backgroundMusicUrl) {
                musicPlayer.setMediaItem(MediaItem.fromUri(backgroundMusicUrl))
                musicPlayer.repeatMode = Player.REPEAT_MODE_ONE
                musicPlayer.volume = 0.18f
                musicPlayer.prepare()
            }
            if (musicEnabled && selectedAnime == null) musicPlayer.play() else musicPlayer.pause()
        }
    }
    var catalog by remember { mutableStateOf<List<Anime>>(emptyList()) }
    var catalogLoading by remember { mutableStateOf(false) }
    var catalogError by remember { mutableStateOf(false) }
    var newsItems by remember { mutableStateOf<List<NewsRecord>>(emptyList()) }
    suspend fun refreshCatalog() {
        catalogLoading = true
        catalogError = false
        try {
            val remote = AniFlixRepository().loadAnime()
            catalog = remote.sortedWith(compareByDescending<AnimeRecord> { it.featured }.thenBy { it.title.lowercase() })
                .mapIndexed { index, item ->
                    Anime(item.title, item.genres.joinToString(" • "), item.releaseYear.toString(), "—", item.synopsis,
                        listOf(Color(0xFF2563EB), Color(0xFF7C3AED), Color(0xFF0F766E), Color(0xFFB45309))[index % 4], item.id, item.posterUrl)
                }
        } catch (_: Exception) {
            catalogError = true
        } finally {
            catalogLoading = false
        }
    }
    LaunchedEffect(tab) {
        if (tab == "News") {
            try { newsItems = AniFlixRepository().loadNews() } catch (_: Exception) { }
        }
    }
    LaunchedEffect(Unit) { refreshCatalog() }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Violet,
            secondary = Cyan,
            background = Ink,
            surface = Panel,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
            when {
                selectedAnime != null -> AnimeDetails(
                    anime = selectedAnime!!,
                    isFavorite = favorites.contains(selectedAnime!!.title),
                    onBack = { selectedAnime = null },
                    onFavorite = {
                        favorites = if (favorites.contains(selectedAnime!!.title))
                            favorites - selectedAnime!!.title else favorites + selectedAnime!!.title
                    }
                )
                showAdmin -> AdminScreen(onBack = { if (AniFlixRepository().currentEmail() != null) showAdmin = false }, onSignedIn = { admin -> if (!admin) showAdmin = false })
                else -> Scaffold(
                    containerColor = Ink,
                    bottomBar = {
                        NavigationBar(containerColor = Panel, contentColor = Color.White) {
                            listOf(
                                Triple("Home", Icons.Default.Home, "Bosh sahifa"),
                                Triple("Search", Icons.Default.Search, "Qidiruv"),
                                Triple("News", Icons.Default.Article, "Yangiliklar"),
                                Triple("Favorites", Icons.Default.Favorite, "Sevimli"),
                                Triple("Profile", Icons.Default.Person, "Profil")
                            ).forEach { item ->
                                NavigationBarItem(
                                    selected = tab == item.first,
                                    onClick = { tab = item.first },
                                    icon = { Icon(item.second, contentDescription = item.third) },
                                    label = { Text(item.third, fontSize = 10.sp) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Cyan,
                                        selectedTextColor = Cyan,
                                        indicatorColor = Violet.copy(alpha = 0.2f),
                                        unselectedIconColor = Muted,
                                        unselectedTextColor = Muted
                                    )
                                )
                            }
                        }
                    }
                ) { padding ->
                    when (tab) {
                        "Home" -> HomeScreen(
                            padding = padding,
                            onAnime = { selectedAnime = it },
                            musicEnabled = musicEnabled,
                            onMusicToggle = { musicEnabled = it },
                            catalog = catalog,
                            catalogLoading = catalogLoading,
                            catalogError = catalogError,
                            onRefresh = { scope.launch { refreshCatalog() } }
                        )
                        "Search" -> SearchScreen(
                            padding = padding,
                            query = query,
                            onQuery = { query = it },
                            selectedGenre = selectedGenre,
                            onGenre = { selectedGenre = it },
                            onAnime = { selectedAnime = it },
                            catalog = catalog
                        )
                        "News" -> NewsScreen(padding = padding, news = newsItems)
                        "Favorites" -> FavoritesScreen(
                            padding = padding,
                            favorites = favorites,
                            onAnime = { selectedAnime = it },
                            catalog = catalog
                        )
                        else -> ProfileScreen(
                            padding = padding,
                            onAccount = { showAdmin = true },
                            musicEnabled = musicEnabled,
                            onMusicToggle = { musicEnabled = it },
                            history = watchHistory,
                            onClearHistory = { watchHistory = emptyList() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    padding: PaddingValues,
    onAnime: (Anime) -> Unit,
    musicEnabled: Boolean,
    onMusicToggle: (Boolean) -> Unit,
    catalog: List<Anime>,
    catalogLoading: Boolean,
    catalogError: Boolean,
    onRefresh: () -> Unit
) {
    val featured = catalog.firstOrNull()
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier.size(42.dp).background(
                            Brush.linearGradient(listOf(Violet, Color(0xFF312E81), Cyan)),
                            RoundedCornerShape(13.dp)
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(27.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                        Text("ANI", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Text("FLIX", color = Cyan, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    }
                }
                IconButton(onClick = { onMusicToggle(!musicEnabled) }) {
                    Icon(if (musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff, contentDescription = "Musiqa", tint = Cyan)
                }
                IconButton(onClick = onRefresh, enabled = !catalogLoading) {
                    if (catalogLoading) CircularProgressIndicator(modifier = Modifier.size(19.dp), color = Cyan, strokeWidth = 2.dp)
                    else Icon(Icons.Default.Refresh, contentDescription = "Yangilash", tint = Color.White)
                }
            }
        }
        item {
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .height(252.dp).clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF172554), Color(0xFF312E81), Color(0xFF164E63))))
            ) {
                if (featured?.posterUrl?.isNotBlank() == true) {
                    AsyncImage(model = featured.posterUrl, contentDescription = featured.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Box(modifier = Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xF0090B12), Color(0xB3090B12), Color(0x22090B12)))))
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC090B12)))))
                }
                Column(
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(21.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("❄  WINTER SEASON 2026–27", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                        Spacer(Modifier.width(8.dp))
                        Surface(color = Violet.copy(alpha = 0.85f), shape = RoundedCornerShape(6.dp)) {
                            Text("ANIFLIX", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                        }
                    }
                    Text(featured?.title ?: "Yangi anime olamiga xush kelibsiz", fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(featured?.genre ?: "Sevimli animelaringiz bir joyda", color = Color(0xFFD1D5DB), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = { featured?.let(onAnime) }, enabled = featured != null, colors = ButtonDefaults.buttonColors(containerColor = Violet), contentPadding = PaddingValues(horizontal = 17.dp, vertical = 8.dp)) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Tomosha qilish", fontWeight = FontWeight.Bold)
                        }
                        if (featured != null) {
                            OutlinedButton(onClick = { onAnime(featured) }, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White), border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                                Text("Batafsil")
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                listOf("Barchasi" to Icons.Default.GridView, "Action" to Icons.Default.Bolt, "Fantasy" to Icons.Default.AutoAwesome).forEach { chip ->
                    Surface(color = Panel, shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(chip.second, contentDescription = null, tint = Cyan, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(chip.first, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        if (catalogError) {
            item {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).background(Panel, RoundedCornerShape(20.dp)).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CloudOff, contentDescription = null, tint = Cyan, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(9.dp))
                    Text("Katalogni yuklab bo‘lmadi", fontWeight = FontWeight.Bold)
                    Text("Internetni tekshirib, qayta urinib ko‘ring.", color = Muted, fontSize = 12.sp)
                    TextButton(onClick = onRefresh) { Text("Qayta yuklash") }
                }
            }
        } else if (catalog.isEmpty()) {
            item {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).background(Panel, RoundedCornerShape(20.dp)).padding(25.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Movie, contentDescription = null, tint = Cyan, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Anime katalogi", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Hozircha anime qo‘shilmagan. Admin panelidan poster va qismlarni joylang.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        } else {
            item {
                Column {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("TAVSIYA ETILGAN", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                            Text("Mashhur animelar", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text("${catalog.size} ta anime", color = Muted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(11.dp))
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        catalog.take(12).forEach { anime ->
                            Column(modifier = Modifier.width(138.dp).clickable { onAnime(anime) }, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Box(modifier = Modifier.fillMaxWidth().height(184.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(anime.accent, Color(0xFF111827)))), contentAlignment = Alignment.Center) {
                                    if (anime.posterUrl.isNotBlank()) AsyncImage(model = anime.posterUrl, contentDescription = anime.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else Text(anime.title.take(1), color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Black)
                                    Box(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD090B12)))).padding(8.dp)) {
                                        Text(anime.year, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(anime.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(anime.genre, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            item {
                Column {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Barcha animelar", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.Tune, contentDescription = null, tint = Cyan, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.height(5.dp))
                    catalog.forEach { anime -> AnimeRow(anime, onClick = { onAnime(anime) }) }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).background(Color(0xFF111827), RoundedCornerShape(16.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AcUnit, contentDescription = null, tint = Cyan, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Qishki anime kayfiyati", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Yangi mavsum, yangi hikoyalar.", color = Muted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(
    padding: PaddingValues,
    query: String,
    onQuery: (String) -> Unit,
    selectedGenre: String,
    onGenre: (String) -> Unit,
    onAnime: (Anime) -> Unit,
    catalog: List<Anime>
) {
    val genres = listOf("All", "Action", "Fantasy", "Adventure", "Drama")
    val filtered = catalog.filter {
        (it.title.contains(query, ignoreCase = true) || it.genre.contains(query, ignoreCase = true)) &&
            (selectedGenre == "All" || it.genre.contains(selectedGenre, ignoreCase = true))
    }
    Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
        Text("Qidiruv", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 22.dp, bottom = 16.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Anime nomini yozing...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 14.dp)) {
            genres.forEach { genre ->
                FilterChip(
                    selected = selectedGenre == genre,
                    onClick = { onGenre(genre) },
                    label = { Text(if (genre == "All") "Barchasi" else genre) },
                    modifier = Modifier.padding(end = 7.dp)
                )
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (filtered.isEmpty()) {
                item {
                    Text(
                        if (catalog.isEmpty()) "Hozircha anime mavjud emas." else "Qidiruv bo‘yicha anime topilmadi.",
                        color = Muted,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                    )
                }
            } else {
                items(filtered) { anime -> AnimeRow(anime, onClick = { onAnime(anime) }) }
            }
        }
    }
}

@Composable
private fun NewsScreen(padding: PaddingValues, news: List<NewsRecord>) {
    Column(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
        Text("Yangiliklar", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        if (news.isEmpty()) {
            Text("Hozircha yangilik yo‘q.", color = Muted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(news) { item ->
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .background(Panel, RoundedCornerShape(16.dp)).padding(16.dp)
                    ) {
                        Text(item.title, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(item.body, color = Color.LightGray, lineHeight = 20.sp)
                        if (item.publishedAt > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault())
                                    .format(java.util.Date(item.publishedAt)),
                                color = Muted, fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesScreen(padding: PaddingValues, favorites: Set<String>, onAnime: (Anime) -> Unit, catalog: List<Anime>) {
    Column(modifier = Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
        Text("Sevimlilar", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        val saved = catalog.filter { favorites.contains(it.title) }
        if (saved.isEmpty()) {
            Text("Hozircha sevimlilarga anime qo‘shilmagan.", color = Muted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(saved) { AnimeRow(it, onClick = { onAnime(it) }) }
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    padding: PaddingValues,
    onAccount: () -> Unit,
    musicEnabled: Boolean,
    onMusicToggle: (Boolean) -> Unit,
    history: List<String>,
    onClearHistory: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
        Text("Profil", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AccountCircle, contentDescription = null, tint = Violet, modifier = Modifier.size(56.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text("AniFlix foydalanuvchisi", fontWeight = FontWeight.Bold)
                Text("Xush kelibsiz!", color = Muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
        ListItem(
            headlineContent = { Text("Fon musiqasi") },
            supportingContent = { Text("Musiqa boshqaruvi uchun sozlama") },
            leadingContent = { Icon(Icons.Default.MusicNote, contentDescription = null, tint = Cyan) },
            trailingContent = { Switch(checked = musicEnabled, onCheckedChange = onMusicToggle) },
            colors = ListItemDefaults.colors(containerColor = Panel)
        )
        Spacer(Modifier.height(20.dp))
        Text("Ko‘rish tarixi", fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (history.isEmpty()) {
            Text("Hozircha ko‘rilgan anime yo‘q.", color = Muted)
        } else {
            history.take(8).forEach { title ->
                Text("•  $title", color = Color.LightGray, modifier = Modifier.padding(vertical = 3.dp))
            }
            TextButton(onClick = onClearHistory) { Text("Tarixni tozalash") }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedButton(onClick = onAccount, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.AccountCircle, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Hisobga kirish / ro‘yxatdan o‘tish")
        }
        Spacer(Modifier.height(16.dp))
        Text("AniFlix v1.1.0", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun AdminScreen(onBack: () -> Unit, onSignedIn: (Boolean) -> Unit) {
    val repository = remember { lazy { AniFlixRepository() } }
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegister by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var isAdmin by remember { mutableStateOf(false) }
    var isOwner by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var synopsis by remember { mutableStateOf("") }
    var genres by remember { mutableStateOf("Action, Fantasy") }
    var year by remember { mutableStateOf("2026") }
    var animeItems by remember { mutableStateOf<List<AnimeRecord>>(emptyList()) }
    var requests by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var episodeAnimeId by remember { mutableStateOf("") }
    var episodeTitle by remember { mutableStateOf("") }
    var episodeNumber by remember { mutableStateOf("1") }
    var episodeVideoUrl by remember { mutableStateOf("") }
    var posterUrl by remember { mutableStateOf("") }
    var newsTitle by remember { mutableStateOf("") }
    var newsBody by remember { mutableStateOf("") }
    val posterPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try {
                    posterUrl = repository.value.uploadFile("posters", "poster_${System.currentTimeMillis()}.jpg", uri)
                    message = "Poster Firebase Storage’ga yuklandi."
                } catch (e: Exception) {
                    message = e.localizedMessage ?: "Poster yuklanmadi."
                } finally { busy = false }
            }
        }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try {
                    episodeVideoUrl = repository.value.uploadFile("anime", "episode_${System.currentTimeMillis()}.mp4", uri)
                    message = "Video Firebase Storage’ga yuklandi."
                } catch (e: Exception) {
                    message = e.localizedMessage ?: "Video yuklanmadi."
                } finally { busy = false }
            }
        }
    }
    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try {
                    val url = repository.value.uploadFile("music", "background_${System.currentTimeMillis()}.mp3", uri)
                    repository.value.saveBackgroundMusic(url)
                    message = "Fon musiqasi saqlandi. Ilova bosh sahifasida ijro etiladi."
                } catch (e: Exception) {
                    message = e.localizedMessage ?: "Fon musiqasi yuklanmadi."
                } finally { busy = false }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Orqaga") }
            Text(if (isAdmin) "Admin boshqaruvi" else "AniFlix hisobiga kirish", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        if (isAdmin) {
            Text("Katalogni boshqarish", color = Cyan, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Anime nomi") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = synopsis, onValueChange = { synopsis = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Tavsif") }, minLines = 2)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = genres, onValueChange = { genres = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Janrlar (vergul bilan)") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = year, onValueChange = { year = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Yili") }, singleLine = true)
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { posterPicker.launch("image/*") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Image, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (posterUrl.isBlank()) "Poster tanlash va yuklash" else "Poster yuklandi — almashtirish")
            }
            Spacer(Modifier.height(10.dp))
            Button(
                enabled = !busy && title.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            repository.value.saveAnime(
                                AnimeRecord(
                                    title = title.trim(),
                                    synopsis = synopsis.trim(),
                                    genres = genres.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                    posterUrl = posterUrl,
                                    releaseYear = year.toIntOrNull() ?: 0
                                )
                            )
                            animeItems = repository.value.loadAnime()
                            title = ""
                            synopsis = ""
                            posterUrl = ""
                            message = "Anime katalogga saqlandi."
                        } catch (e: Exception) {
                            message = e.localizedMessage ?: "Saqlashda xatolik."
                        } finally { busy = false }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Anime qo‘shish") }
            Spacer(Modifier.height(12.dp))
            Text("Katalog (" + animeItems.size + ")", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            animeItems.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        .background(Panel, RoundedCornerShape(12.dp)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(item.title, fontWeight = FontWeight.Bold)
                        Text(item.genres.joinToString(" • "), color = Muted, fontSize = 12.sp)
                        Text("ID: " + item.id, color = Muted, fontSize = 10.sp)
                        TextButton(onClick = { episodeAnimeId = item.id }) {
                            Text("Shu animega qism qo‘shish")
                        }
                    }
                    IconButton(onClick = {
                        scope.launch {
                            try {
                                repository.value.deleteAnime(item.id)
                                animeItems = repository.value.loadAnime()
                                message = "Anime o‘chirildi."
                            } catch (e: Exception) { message = e.localizedMessage ?: "O‘chirishda xatolik." }
                        }
                    }) { Icon(Icons.Default.Delete, contentDescription = "O‘chirish", tint = Color(0xFFF87171)) }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("Qism qo‘shish", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = episodeAnimeId, onValueChange = { episodeAnimeId = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Anime ID") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = episodeTitle, onValueChange = { episodeTitle = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Qism nomi") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = episodeNumber, onValueChange = { episodeNumber = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Qism raqami") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = episodeVideoUrl, onValueChange = { episodeVideoUrl = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Video URL (HTTPS)") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { videoPicker.launch("video/*") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.VideoLibrary, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Video tanlash va Firebase’ga yuklash")
            }
            Spacer(Modifier.height(8.dp))
            Button(
                enabled = !busy && episodeAnimeId.isNotBlank() && episodeTitle.isNotBlank() && episodeVideoUrl.startsWith("https://"),
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            repository.value.saveEpisode(
                                episodeAnimeId.trim(), "season-1",
                                EpisodeRecord(title = episodeTitle.trim(), number = episodeNumber.toIntOrNull() ?: 1, videoUrl = episodeVideoUrl.trim())
                            )
                            episodeTitle = ""
                            episodeVideoUrl = ""
                            message = "Qism saqlandi."
                        } catch (e: Exception) { message = e.localizedMessage ?: "Qismni saqlashda xatolik." }
                        finally { busy = false }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Qismni saqlash") }
            Text("Video havolasi faqat tarqatish huquqi sizda bo‘lgan kontentga tegishli bo‘lsin.", color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(20.dp))
            Text("Yangilik qo‘shish", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = newsTitle, onValueChange = { newsTitle = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Sarlavha") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = newsBody, onValueChange = { newsBody = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Yangilik matni") }, minLines = 3)
            Spacer(Modifier.height(8.dp))
            Button(
                enabled = !busy && newsTitle.isNotBlank() && newsBody.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            repository.value.publishNews(NewsRecord(title = newsTitle.trim(), body = newsBody.trim()))
                            newsTitle = ""
                            newsBody = ""
                            message = "Yangilik e’lon qilindi."
                        } catch (e: Exception) { message = e.localizedMessage ?: "Yangilikni saqlashda xatolik." }
                        finally { busy = false }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Yangilikni e’lon qilish") }
            Spacer(Modifier.height(20.dp))
            Text("Fon musiqasi", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("MP3 audio fayl tanlang. Video sahifasi ochilganda fon musiqasi pauza qilinadi.", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { musicPicker.launch("audio/*") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.MusicNote, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Fon musiqasini yuklash")
            }
            if (isOwner) {
                Spacer(Modifier.height(20.dp))
                Text("Admin so‘rovlari", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                val pending = requests.filter { it["status"] == "pending" }
                if (pending.isEmpty()) Text("Yangi so‘rov yo‘q.", color = Muted)
                pending.forEach { request ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            .background(Panel, RoundedCornerShape(12.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(request["email"] ?: "Email yo‘q", fontSize = 13.sp)
                            Text("Tasdiqlash kutilmoqda", color = Muted, fontSize = 11.sp)
                        }
                        TextButton(onClick = {
                            scope.launch {
                                try {
                                    repository.value.approveAdmin(request["uid"] ?: "")
                                    requests = repository.value.loadAdminRequests()
                                    message = "Admin ruxsati berildi."
                                } catch (e: Exception) { message = e.localizedMessage ?: "Tasdiqlashda xatolik." }
                            }
                        }) { Text("Tasdiqlash") }
                    }
                }
                Text("Tasdiqlash uchun foydalanuvchi emaili tasdiqlangan bo‘lishi kerak.", color = Muted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = {
                repository.value.signOut()
                isAdmin = false
                isOwner = false
                message = "Hisobdan chiqildi."
            }, modifier = Modifier.fillMaxWidth()) { Text("Hisobdan chiqish") }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().background(
                    Brush.linearGradient(listOf(Color(0xFF29205A), Color(0xFF122536))),
                    RoundedCornerShape(18.dp)
                ).padding(16.dp)
            ) {
                Text("ANIFLIX  ❄  WINTER SEASON", color = Cyan, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(Modifier.height(7.dp))
                Text(
                    "AniFlix’ga xush kelibsiz! Email orqali ro‘yxatdan o‘ting yoki hisobingizga kiring. Maxsus boshqaruv faqat tasdiqlangan egaga ochiladi.",
                    color = Color.White, fontSize = 13.sp, lineHeight = 19.sp
                )
            }
            Spacer(Modifier.height(18.dp))
            if (isRegister) {
                OutlinedTextField(value = name, onValueChange = { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Ismingiz") }, singleLine = true)
                Spacer(Modifier.height(10.dp))
            }
            OutlinedTextField(
                value = email, onValueChange = { email = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Email") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Parol (kamida 8 belgi)") },
                visualTransformation = PasswordVisualTransformation(), singleLine = true
            )
            Spacer(Modifier.height(14.dp))
            Button(
                enabled = !busy && email.isNotBlank() && password.isNotBlank() && (!isRegister || name.isNotBlank()),
                onClick = {
                    busy = true
                    message = ""
                    scope.launch {
                        try {
                            if (isRegister) {
                                repository.value.registerUser(name, email, password)
                                message = "Hisob yaratildi. Emailingizga yuborilgan tasdiqlash havolasini oching, keyin shu email bilan kiring. Oddiy hisob admin huquqini bermaydi."
                            } else {
                                isAdmin = repository.value.signIn(email, password)
                                if (isAdmin) {
                                    isOwner = repository.value.isOwner()
                                    animeItems = repository.value.loadAnime()
                                    if (isOwner) requests = repository.value.loadAdminRequests()
                                    message = "Admin sifatida kirdingiz."
                                    onSignedIn(true)
                                } else {
                                    message = "Hisobga muvaffaqiyatli kirdingiz."
                                    onSignedIn(false)
                                }
                            }
                        } catch (e: Exception) {
                            message = e.localizedMessage ?: "Xatolik yuz berdi."
                        } finally { busy = false }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Kuting..." else if (isRegister) "Ro‘yxatdan o‘tish" else "Kirish") }
            TextButton(onClick = { isRegister = !isRegister; message = "" }, modifier = Modifier.fillMaxWidth()) {
                Text(if (isRegister) "Hisobim bor — kirish" else "Yangi hisob yaratish")
            }
        }
        if (message.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(message, color = if (isAdmin) Cyan else Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun AnimeDetails(anime: Anime, isFavorite: Boolean, onBack: () -> Unit, onFavorite: () -> Unit) {
    val repository = remember { lazy { AniFlixRepository() } }
    var episodes by remember { mutableStateOf<List<EpisodeRecord>>(emptyList()) }
    var selectedEpisode by remember { mutableStateOf<EpisodeRecord?>(null) }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(anime.id) {
        if (anime.id.isNotBlank()) {
            loading = true
            try { episodes = repository.value.loadEpisodes(anime.id) } catch (_: Exception) { }
            loading = false
        }
    }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(
            modifier = Modifier.fillMaxWidth().height(300.dp)
                .background(Brush.linearGradient(listOf(anime.accent, Ink, Violet.copy(alpha = 0.6f))))
        ) {
            if (anime.posterUrl.isNotBlank()) {
                AsyncImage(
                    model = anime.posterUrl,
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.05f), Ink.copy(alpha = 0.95f)))))
            }
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(10.dp)) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Orqaga", tint = Color.White)
            }
            Text(anime.title, modifier = Modifier.align(Alignment.BottomStart).padding(22.dp), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        }
        Column(modifier = Modifier.padding(20.dp)) {
            Text(anime.year + "  •  " + anime.genre, color = Muted)
            Spacer(Modifier.height(8.dp))
            Text(if (anime.rating == "—") "Yangi anime" else "★ " + anime.rating, color = Cyan, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Text(anime.description, color = Color.LightGray, lineHeight = 22.sp)
            Spacer(Modifier.height(20.dp))
            OutlinedButton(onClick = onFavorite, modifier = Modifier.fillMaxWidth()) {
                Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Sevimli")
                Spacer(Modifier.width(8.dp))
                Text(if (isFavorite) "Sevimlilardan olish" else "Sevimlilarga qo‘shish")
            }
            Spacer(Modifier.height(18.dp))
            Text("Qismlar", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            if (loading) {
                Text("Qismlar yuklanmoqda...", color = Muted)
            } else if (episodes.isEmpty()) {
                Text("Hozircha qismlar qo‘shilmagan.", color = Muted, fontSize = 13.sp)
            } else {
                episodes.forEach { episode ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                            .background(Panel, RoundedCornerShape(12.dp))
                            .clickable { selectedEpisode = episode }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PlayCircle, contentDescription = null, tint = Cyan)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(episode.number.toString() + "-qism  " + episode.title, fontWeight = FontWeight.SemiBold)
                            Text("Tomosha qilish", color = Muted, fontSize = 11.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted)
                    }
                }
            }
            if (selectedEpisode != null) {
                Spacer(Modifier.height(18.dp))
                Text(selectedEpisode!!.title, fontWeight = FontWeight.Bold)
                if (selectedEpisode!!.videoUrl.startsWith("https://") || selectedEpisode!!.videoUrl.startsWith("http://")) {
                    AniFlixVideoPlayer(selectedEpisode!!.videoUrl)
                } else {
                    Text("Bu qism uchun video manbasi hali sozlanmagan.", color = Muted)
                }
            }
        }
    }
}

@Composable
private fun AniFlixVideoPlayer(videoUrl: String) {
    val context = LocalContext.current
    val player = remember(videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUrl))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = { viewContext -> PlayerView(viewContext).apply { this.player = player; useController = true } },
        update = { it.player = player },
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
    )
}

@Composable
private fun AnimeRow(anime: Anime, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp)
            .background(Panel, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(width = 76.dp, height = 94.dp)
                .background(Brush.linearGradient(listOf(anime.accent, Color(0xFF111827))), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (anime.posterUrl.isNotBlank()) {
                AsyncImage(
                    model = anime.posterUrl,
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                )
            } else {
                Text(anime.title.take(1), fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(anime.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(5.dp))
            Text(anime.genre, color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Text("${anime.year}   •   ★ ${anime.rating}", color = Cyan, fontSize = 12.sp)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted)
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
}
