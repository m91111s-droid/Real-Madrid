package com.realmadrid.hub.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.realmadrid.hub.data.model.MatchDetailResponse
import com.realmadrid.hub.data.model.MatchModel
import com.realmadrid.hub.data.model.NewsArticle
import com.realmadrid.hub.data.model.TeamSide
import com.realmadrid.hub.data.network.StandaloneMadridRepository
import com.realmadrid.hub.ui.theme.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatMatchDate(iso: String): String {
    return try {
        val instant = Instant.parse(iso)
        val local = instant.atZone(ZoneId.systemDefault())
        local.format(DateTimeFormatter.ofPattern("EEE d MMM • HH:mm", Locale("ar")))
    } catch (_: Exception) {
        iso
    }
}

@Composable
fun MatchCard(match: MatchModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = CardNavy),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(RoyalBlue.copy(alpha = 0.35f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(match.leagueNameAr, color = RoyalGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                if (match.isLive) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(LiveRed)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("مباشر ${match.clock}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        text = if (match.isFinished) match.statusAr else formatMatchDate(match.date),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TeamColumn(team = match.home, modifier = Modifier.weight(1f))
                Text(
                    text = if (match.isUpcoming) "VS" else "${match.home.score} - ${match.away.score}",
                    fontSize = if (match.isUpcoming) 18.sp else 22.sp,
                    fontWeight = FontWeight.Black,
                    color = if (match.isLive) LiveRed else if (match.isUpcoming) RoyalGold else TextPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                TeamColumn(team = match.away, modifier = Modifier.weight(1f))
            }

            if (match.venue.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "📍 ${match.venue}",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
private fun TeamColumn(team: TeamSide, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (team.logo.isNotEmpty()) {
            AsyncImage(model = team.logo, contentDescription = team.name, modifier = Modifier.size(40.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = team.shortName.ifEmpty { team.name },
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            fontSize = 13.sp,
            fontWeight = if (team.winner) FontWeight.Bold else FontWeight.SemiBold,
            color = if (team.winner) RoyalGold else TextPrimary
        )
    }
}

@Composable
fun NewsCard(article: NewsArticle, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = CardNavy),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            if (!article.imageUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.titleAr,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(110.dp).background(SurfaceNavy)
                )
            } else {
                Box(
                    modifier = Modifier.size(110.dp).background(SurfaceNavy),
                    contentAlignment = Alignment.Center
                ) {
                    Text("RM", color = RoyalGold, fontWeight = FontWeight.Black, fontSize = 22.sp)
                }
            }

            Column(modifier = Modifier.padding(12.dp).weight(1f)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (article.isTranslated) RoyalGold.copy(alpha = 0.16f) else WinGreen.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (article.isTranslated) "${article.sourceNameAr} • مترجم" else article.sourceNameAr,
                        color = if (article.isTranslated) RoyalGold else WinGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = article.titleAr,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 19.sp
                )
            }
        }
    }
}

@Composable
fun NewsReaderDialog(article: NewsArticle, onDismiss: () -> Unit) {
    var showOriginal by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val title = if (showOriginal) article.originalTitle else article.titleAr
    val summary = if (showOriginal) article.originalSummary else article.summaryAr
    val textDir = if (showOriginal && article.sourceLang != "ar") LayoutDirection.Ltr else LayoutDirection.Rtl

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.85f),
            shape = RoundedCornerShape(22.dp),
            color = CardNavy
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(article.sourceNameAr, color = RoyalGold, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق") }
                }
                LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                    item {
                        if (!article.imageUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = article.imageUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        if (article.isTranslated) {
                            OutlinedButton(onClick = { showOriginal = !showOriginal }, modifier = Modifier.padding(bottom = 10.dp)) {
                                Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (showOriginal) "عرض الترجمة العربية" else "عرض النص الأصلي (${article.sourceLang.uppercase()})")
                            }
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp)
                            if (summary.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(summary, color = TextSecondary, fontSize = 14.5.sp, lineHeight = 23.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.url))) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = RoyalNavy)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("المصدر الأصلي", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "${article.titleAr}\n\n${article.url}")
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "مشاركة الخبر"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة")
                    }
                }
            }
        }
    }
}

@Composable
fun MatchDetailDialog(match: MatchModel, onDismiss: () -> Unit) {
    var detail by remember { mutableStateOf<MatchDetailResponse?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(match.id) {
        try {
            detail = StandaloneMadridRepository.getMatchDetails(match.id, match.leagueKey)
        } catch (_: Exception) {
        } finally {
            loading = false
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.88f),
            shape = RoundedCornerShape(22.dp),
            color = RoyalNavy
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(match.leagueNameAr, color = RoyalGold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق") }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { MatchCard(match = match, onClick = {}) }
                    if (match.broadcasts.isNotEmpty()) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = CardNavy)) {
                                Text("📺 القنوات الناقلة: ${match.broadcasts.joinToString(" • ")}", modifier = Modifier.padding(14.dp), fontSize = 13.sp)
                            }
                        }
                    }
                    if (loading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = RoyalGold)
                            }
                        }
                    } else if (detail != null) {
                        val d = detail!!
                        if (d.events.isNotEmpty()) {
                            item { Text("أحداث المباراة", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                            items(d.events) { ev ->
                                Card(colors = CardDefaults.cardColors(containerColor = CardNavy)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${if (ev.isGoal) "⚽ " else if (ev.isCard) "🟨 " else ""}${ev.players.joinToString(", ").ifEmpty { ev.type }}")
                                        Text(ev.clock, color = RoyalGold, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        if (d.teamStats.size == 2) {
                            item { Text("إحصائيات الفريقين", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                            val hStats = d.teamStats[0].stats
                            val aStats = d.teamStats[1].stats
                            val count = minOf(hStats.size, aStats.size)
                            items(count) { i ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(hStats[i].value, color = RoyalGold, fontWeight = FontWeight.Bold)
                                    Text(hStats[i].name, color = TextSecondary, fontSize = 12.sp)
                                    Text(aStats[i].value, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
