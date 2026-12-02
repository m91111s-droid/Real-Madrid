package com.realmadrid.hub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.realmadrid.hub.data.model.MatchModel
import com.realmadrid.hub.data.model.ScheduleData
import com.realmadrid.hub.data.network.StandaloneMadridRepository
import com.realmadrid.hub.ui.theme.RoyalGold

@Composable
fun MatchesScreen(refreshSignal: Int) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var schedule by remember { mutableStateOf(ScheduleData()) }
    var selectedMatch by remember { mutableStateOf<MatchModel?>(null) }

    LaunchedEffect(refreshSignal) {
        loading = true
        try {
            schedule = StandaloneMadridRepository.getSchedule()
        } catch (_: Exception) {
        } finally {
            loading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("المباشر والقادم") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("النتائج السابقة") })
        }

        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RoyalGold)
            }
        } else {
            val list = if (selectedTab == 0) schedule.live + schedule.upcoming else schedule.results
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
                items(list) { match ->
                    MatchCard(match = match, onClick = { selectedMatch = match })
                }
            }
        }
    }

    selectedMatch?.let { MatchDetailDialog(match = it, onDismiss = { selectedMatch = null }) }
}
