package com.realmadrid.hub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.realmadrid.hub.data.model.NewsArticle
import com.realmadrid.hub.data.network.StandaloneMadridRepository
import com.realmadrid.hub.ui.theme.RoyalGold
import kotlinx.coroutines.launch

@Composable
fun NewsScreen(refreshSignal: Int) {
    var langFilter by remember { mutableStateOf("all") }
    var loading by remember { mutableStateOf(true) }
    var articles by remember { mutableStateOf<List<NewsArticle>>(emptyList()) }
    var selectedArticle by remember { mutableStateOf<NewsArticle?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun loadNews() {
        loading = true
        try {
            articles = StandaloneMadridRepository.getNews(langFilter = langFilter)
        } catch (_: Exception) {
        } finally {
            loading = false
        }
    }

    LaunchedEffect(langFilter, refreshSignal) {
        loadNews()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = langFilter == "all", onClick = { langFilter = "all" }, label = { Text("الكل") })
            FilterChip(selected = langFilter == "foreign", onClick = { langFilter = "foreign" }, label = { Text("أجنبية مترجمة") })
            FilterChip(selected = langFilter == "ar", onClick = { langFilter = "ar" }, label = { Text("عربية") })
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { scope.launch { loadNews() } }) {
                Icon(Icons.Default.Sync, contentDescription = "تحديث", tint = RoyalGold)
            }
        }

        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RoyalGold)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                items(articles) { article ->
                    NewsCard(article = article, onClick = { selectedArticle = article })
                }
            }
        }
    }

    selectedArticle?.let { NewsReaderDialog(article = it, onDismiss = { selectedArticle = null }) }
}
