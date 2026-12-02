package com.realmadrid.hub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.realmadrid.hub.data.model.StandingRow
import com.realmadrid.hub.data.network.StandaloneMadridRepository
import com.realmadrid.hub.ui.theme.*

@Composable
fun StandingsScreen(refreshSignal: Int) {
    var league by remember { mutableStateOf("laliga") }
    var loading by remember { mutableStateOf(true) }
    var rows by remember { mutableStateOf<List<StandingRow>>(emptyList()) }

    LaunchedEffect(league, refreshSignal) {
        loading = true
        try {
            rows = StandaloneMadridRepository.getStandings(league)
        } catch (_: Exception) {
        } finally {
            loading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = league == "laliga",
                onClick = { league = "laliga" },
                label = { Text("الدوري الإسباني") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = league == "ucl",
                onClick = { league = "ucl" },
                label = { Text("دوري أبطال أوروبا") },
                modifier = Modifier.weight(1f)
            )
        }

        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RoyalGold)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                        Text("#", Modifier.width(24.dp), color = TextSecondary, fontSize = 12.sp)
                        Text("الفريق", Modifier.weight(1f), color = TextSecondary, fontSize = 12.sp)
                        Text("ل", Modifier.width(28.dp), textAlign = TextAlign.Center, color = TextSecondary, fontSize = 12.sp)
                        Text("ف", Modifier.width(28.dp), textAlign = TextAlign.Center, color = TextSecondary, fontSize = 12.sp)
                        Text("ت", Modifier.width(28.dp), textAlign = TextAlign.Center, color = TextSecondary, fontSize = 12.sp)
                        Text("خ", Modifier.width(28.dp), textAlign = TextAlign.Center, color = TextSecondary, fontSize = 12.sp)
                        Text("ن", Modifier.width(34.dp), textAlign = TextAlign.Center, color = RoyalGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                }

                items(rows) { r ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (r.isRealMadrid) RoyalGold.copy(alpha = 0.16f) else Color.Transparent)
                            .then(
                                if (r.isRealMadrid) Modifier.border(1.dp, RoyalGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                else Modifier
                            )
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${r.rank}", Modifier.width(24.dp), color = if (r.rank <= 4) WinGreen else TextPrimary, fontWeight = FontWeight.Bold)
                        if (r.logo.isNotEmpty()) {
                            AsyncImage(model = r.logo, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            r.teamName,
                            Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 13.sp,
                            fontWeight = if (r.isRealMadrid) FontWeight.Bold else FontWeight.Normal,
                            color = if (r.isRealMadrid) RoyalGold else TextPrimary
                        )
                        Text(r.played, Modifier.width(28.dp), textAlign = TextAlign.Center, fontSize = 12.sp)
                        Text(r.wins, Modifier.width(28.dp), textAlign = TextAlign.Center, fontSize = 12.sp)
                        Text(r.draws, Modifier.width(28.dp), textAlign = TextAlign.Center, fontSize = 12.sp)
                        Text(r.losses, Modifier.width(28.dp), textAlign = TextAlign.Center, fontSize = 12.sp)
                        Text(r.points, Modifier.width(34.dp), textAlign = TextAlign.Center, color = RoyalGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
