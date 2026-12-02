package com.realmadrid.hub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.realmadrid.hub.data.model.DashboardData
import com.realmadrid.hub.data.model.MatchModel
import com.realmadrid.hub.data.model.NewsArticle
import com.realmadrid.hub.data.network.StandaloneMadridRepository
import com.realmadrid.hub.ui.theme.*
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

@Composable
fun HomeScreen(refreshSignal: Int) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var dashboard by remember { mutableStateOf<DashboardData?>(null) }
    var selectedArticle by remember { mutableStateOf<NewsArticle?>(null) }
    var selectedMatch by remember { mutableStateOf<MatchModel?>(null) }
    var reloadTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshSignal, reloadTrigger) {
        if (dashboard == null) loading = true
        try {
            dashboard = StandaloneMadridRepository.getDashboard()
            error = null
        } catch (_: Exception) {
            if (dashboard == null) error = "تأكد من اتصال الهاتف بالإنترنت ثم أعد المحاولة"
        } finally {
            loading = false
        }
    }

    // Auto-refresh live scores every 30 seconds automatically while app is open
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            try {
                val live = StandaloneMadridRepository.getLiveMatches()
                dashboard = dashboard?.copy(liveMatches = live)
            } catch (_: Exception) {}
        }
    }

    if (loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = RoyalGold)
        }
        return
    }

    if (error != null) {
        Box(modifier = Modifier.fillMaxSize().padding(24), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error!!, color = LiveRed, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { reloadTrigger++ }) { Text("إعادة المحاولة") }
            }
        }
        return
    }

    val data = dashboard ?: return

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (data.liveMatches.isNotEmpty()) {
            item { Text("🔴 مباشر الآن", color = LiveRed, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
            items(data.liveMatches) { m ->
                MatchCard(match = m, onClick = { selectedMatch = m })
            }
        }

        if (data.nextMatch != null) {
            item { Text("المباراة القادمة", fontWeight = FontWeight.Bold, fontSize = 17.sp) }
            item { NextMatchCountdown(isoDate = data.nextMatch.date) }
            item { MatchCard(match = data.nextMatch, onClick = { selectedMatch = data.nextMatch }) }
        }

        if (data.laligaPosition != null) {
            val rank = data.laligaPosition
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = RoyalBlue.copy(alpha = 0.28f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RoyalGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("#${rank.rank}", color = RoyalNavy, fontWeight = FontWeight.Black)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("ترتيب ريال مدريد في الليجا", fontWeight = FontWeight.Bold)
                                Text(
                                    "لعب ${rank.played} • ف ${rank.wins} • ت ${rank.draws} • خ ${rank.losses}",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(rank.points, color = RoyalGold, fontWeight = FontWeight.Black, fontSize = 20.sp)
                            Text("نقطة", fontSize = 10.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("أحدث الأخبار المترجمة لحظياً", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        items(data.breakingNews) { article ->
            NewsCard(article = article, onClick = { selectedArticle = article })
        }
    }

    selectedArticle?.let { NewsReaderDialog(article = it, onDismiss = { selectedArticle = null }) }
    selectedMatch?.let { MatchDetailDialog(match = it, onDismiss = { selectedMatch = null }) }
}

@Composable
private fun NextMatchCountdown(isoDate: String) {
    var remaining by remember { mutableStateOf(Duration.ZERO) }

    LaunchedEffect(isoDate) {
        while (true) {
            try {
                val target = Instant.parse(isoDate)
                val diff = Duration.between(Instant.now(), target)
                remaining = if (diff.isNegative) Duration.ZERO else diff
            } catch (_: Exception) {}
            delay(1000)
        }
    }

    val days = remaining.toDays()
    val hours = remaining.toHours() % 24
    val mins = remaining.toMinutes() % 60
    val secs = remaining.seconds % 60

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(RoyalBlue.copy(alpha = 0.5f), CardNavy)))
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        CountdownBox(days.toString(), "يوم")
        CountdownBox(hours.toString(), "ساعة")
        CountdownBox(mins.toString(), "دقيقة")
        CountdownBox(secs.toString(), "ثانية")
    }
}

@Composable
private fun CountdownBox(value: String, label: String) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceNavy)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value.padStart(2, '0'), color = RoyalGold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(label, color = TextSecondary, fontSize = 10.sp)
    }
}
