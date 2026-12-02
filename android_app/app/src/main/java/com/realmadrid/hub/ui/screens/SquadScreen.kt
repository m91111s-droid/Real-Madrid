package com.realmadrid.hub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.realmadrid.hub.data.model.PlayerModel
import com.realmadrid.hub.data.network.StandaloneMadridRepository
import com.realmadrid.hub.ui.theme.*

@Composable
fun SquadScreen(refreshSignal: Int) {
    var loading by remember { mutableStateOf(true) }
    var players by remember { mutableStateOf<List<PlayerModel>>(emptyList()) }
    var posFilter by remember { mutableStateOf("الكل") }
    val positions = listOf("الكل", "حارس مرمى", "مدافع", "خط وسط", "مهاجم")

    LaunchedEffect(refreshSignal) {
        loading = true
        try {
            players = StandaloneMadridRepository.getSquad()
        } catch (_: Exception) {
        } finally {
            loading = false
        }
    }

    val filtered = if (posFilter == "الكل") players else players.filter { it.positionAr == posFilter }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            positions.forEach { pos ->
                FilterChip(selected = posFilter == pos, onClick = { posFilter = pos }, label = { Text(pos) })
            }
        }

        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RoyalGold)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered) { p ->
                    Card(colors = CardDefaults.cardColors(containerColor = CardNavy), shape = RoundedCornerShape(16.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box {
                                AsyncImage(
                                    model = p.photo,
                                    contentDescription = p.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp).clip(CircleShape).background(SurfaceNavy)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(RoyalGold)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(p.jersey, color = RoyalNavy, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                p.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(p.positionAr, color = RoyalGold, fontSize = 12.sp)
                            if (p.nationality.isNotEmpty() || p.age != null) {
                                Text(
                                    "${p.nationality}${if (p.age != null) " • ${p.age} سنة" else ""}",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
