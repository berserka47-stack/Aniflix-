package com.aniflix.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.aniflix.app.data.AniFlixRepository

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
    val accent: Color
)

private val animeList = listOf(
    Anime("Solo Leveling", "Action • Fantasy", "2024", "9.1", "Oddiy ovchi sifatida tanilgan Sung Jinwoo kutilmagan kuchga ega bo‘ladi.", Color(0xFF2563EB)),
    Anime("Demon Slayer", "Action • Adventure", "2019", "8.7", "Tanjiro oilasini himoya qilish va singlisini qutqarish uchun yo‘lga chiqadi.", Color(0xFFB45309)),
    Anime("Jujutsu Kaisen", "Action • Supernatural", "2020", "8.6", "Yuji Itadori la'natlar bilan bog‘liq xavfli dunyoga kirib qoladi.", Color(0xFF7C3AED)),
    Anime("Frieren", "Adventure • Drama", "2023", "9.3", "Sehrgar Frieren uzoq safardan keyin vaqt va xotiralar qadrini anglaydi.", Color(0xFF0F766E)),
    Anime("Attack on Titan", "Action • Drama", "2013", "9.0", "Insoniyat devorlar ortida sirli titanlardan himoyalanib yashaydi.", Color(0xFF475569))
)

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
    var showAdmin by remember { mutableStateOf(false) }
    var adminCode by remember { mutableStateOf("") }
    var musicEnabled by remember { mutableStateOf(true) }
    var favorites by remember { mutableStateOf(setOf<String>()) }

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
                showAdmin -> AdminScreen(onBack = { showAdmin = false })
                else -> Scaffold(
                    containerColor = Ink,
                    bottomBar = {
                        NavigationBar(containerColor = Panel, contentColor = Color.White) {
                            listOf(
                                Triple("Home", Icons.Default.Home, "Bosh sahifa"),
                                Triple("Search", Icons.Default.Search, "Qidiruv"),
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
                            onAdmin = { showAdmin = true },
                            musicEnabled = musicEnabled,
                            onMusicToggle = { musicEnabled = it }
                        )
                        "Search" -> SearchScreen(
                            padding = padding,
                            query = query,
                            onQuery = { query = it },
                            selectedGenre = selectedGenre,
                            onGenre = { selectedGenre = it },
                            onAnime = { selectedAnime = it }
                        )
                        "Favorites" -> FavoritesScreen(
                            padding = padding,
                            favorites = favorites,
                            onAnime = { selectedAnime = it }
                        )
                        else -> ProfileScreen(
                            padding = padding,
                            onAdmin = { showAdmin = true },
                            musicEnabled = musicEnabled,
                            onMusicToggle = { musicEnabled = it }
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
    onAdmin: () -> Unit,
    musicEnabled: Boolean,
    onMusicToggle: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ANI", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                    Text("FLIX", color = Cyan, fontSize = 27.sp, fontWeight = FontWeight.Black)
                }
                IconButton(onClick = { onMusicToggle(!musicEnabled) }) {
                    Icon(
                        if (musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                        contentDescription = "Musiqa",
                        tint = Cyan
                    )
                }
                IconButton(onClick = onAdmin) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin", tint = Muted)
                }
            }
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF312E81), Color(0xFF111827), Color(0xFF164E63))),
                        RoundedCornerShape(26.dp)
                    ).padding(22.dp)
            ) {
                Text("ANIME OLAMIGA", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Sarguzasht shu yerdan boshlanadi.", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 31.sp)
                Spacer(Modifier.height(8.dp))
                Text("Sevimli animelaringni kashf et.", color = Color.LightGray, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                Button(onClick = { onAnime(animeList.first()) }, colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Text("Tomosha qilish")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        item { SectionTitle("Mashhur animelar") }
        items(animeList) { anime -> AnimeRow(anime, onClick = { onAnime(anime) }) }
        item {
            Spacer(Modifier.height(18.dp))
            Text("Yangi qismlar va relizlar tez orada.", color = Muted, modifier = Modifier.padding(horizontal = 20.dp))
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
    onAnime: (Anime) -> Unit
) {
    val genres = listOf("All", "Action", "Fantasy", "Adventure", "Drama")
    val filtered = animeList.filter {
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
            items(filtered) { anime -> AnimeRow(anime, onClick = { onAnime(anime) }) }
        }
    }
}

@Composable
private fun FavoritesScreen(padding: PaddingValues, favorites: Set<String>, onAnime: (Anime) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
        Text("Sevimlilar", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        val saved = animeList.filter { favorites.contains(it.title) }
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
    onAdmin: () -> Unit,
    musicEnabled: Boolean,
    onMusicToggle: (Boolean) -> Unit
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
        Spacer(Modifier.height(14.dp))
        OutlinedButton(onClick = onAdmin, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Admin paneli")
        }
        Spacer(Modifier.height(16.dp))
        Text("AniFlix v1.0.0", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun AdminScreen(onBack: () -> Unit) {
    val repository = remember { AniFlixRepository() }
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegister by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var isAdmin by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(22.dp),
        verticalArrangement = Arrangement.Center
    ) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Orqaga") }
        Text("AniFlix hisob", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Ro‘yxatdan o‘ting yoki hisobingizga kiring. Admin huquqi server tomonidan tekshiriladi.",
            color = Muted,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(18.dp))
        if (isRegister) {
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Ismingiz") },
                singleLine = true
            )
            Spacer(Modifier.height(10.dp))
        }
        OutlinedTextField(
            value = email, onValueChange = { email = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Parol (kamida 8 belgi)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true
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
                            repository.registerUser(name, email, password)
                            message = "Hisob yaratildi. Endi admin ruxsatini so‘rashingiz mumkin."
                        } else {
                            isAdmin = repository.signIn(email, password)
                            message = if (isAdmin) "Admin sifatida kirdingiz."
                                else "Hisobga kirdingiz, lekin admin huquqi hali berilmagan."
                        }
                    } catch (e: Exception) {
                        message = e.localizedMessage ?: "Xatolik yuz berdi."
                    } finally {
                        busy = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (busy) "Kuting..." else if (isRegister) "Ro‘yxatdan o‘tish" else "Kirish")
        }
        if (!isRegister && !isAdmin) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                enabled = !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            repository.requestAdminAccess()
                            message = "Admin ruxsati so‘rovi yuborildi. Asosiy admin tasdiqlashini kuting."
                        } catch (e: Exception) {
                            message = e.localizedMessage ?: "Avval hisobga kiring."
                        } finally {
                            busy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Admin ruxsatini so‘rash") }
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = {
            isRegister = !isRegister
            message = ""
        }, modifier = Modifier.fillMaxWidth()) {
            Text(if (isRegister) "Hisobim bor — kirish" else "Yangi hisob yaratish")
        }
        if (message.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = if (isAdmin) Cyan else Muted, fontSize = 13.sp)
        }
        if (isAdmin) {
            Spacer(Modifier.height(18.dp))
            Text("Admin panelining boshqaruv bo‘limlari keyingi bosqichda ulanadi.", color = Cyan)
        }
    }
}

@Composable
private fun AnimeDetails(anime: Anime, isFavorite: Boolean, onBack: () -> Unit, onFavorite: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxWidth().height(270.dp)
                .background(Brush.linearGradient(listOf(anime.accent, Ink, Violet.copy(alpha = 0.6f))))
        ) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(10.dp)) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Orqaga")
            }
            Text(
                anime.title,
                modifier = Modifier.align(Alignment.BottomStart).padding(22.dp),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Column(modifier = Modifier.padding(20.dp)) {
            Text("${anime.year}  •  ${anime.genre}", color = Muted)
            Spacer(Modifier.height(8.dp))
            Text("★ ${anime.rating}", color = Cyan, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Text(anime.description, color = Color.LightGray, lineHeight = 22.sp)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Text("Play")
                }
                OutlinedButton(onClick = onFavorite) {
                    Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Sevimli")
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Qismlar", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Video manbasi va rasmiy tarqatish huquqi ulangach, qismlar shu yerda ko‘rinadi.", color = Muted, fontSize = 13.sp)
        }
    }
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
            Text(anime.title.take(1), fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color.White)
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
