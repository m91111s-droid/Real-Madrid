package com.realmadrid.hub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.realmadrid.hub.ui.screens.*
import com.realmadrid.hub.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MadridHubTheme {
                    MainShell()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell() {
    var selectedIndex by remember { mutableIntStateOf(0) }
    var refreshSignal by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = RoyalNavy,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = RoyalNavy),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = RoyalGold)
                        Spacer(Modifier.width(8.dp))
                        Text("مدريد لايف", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = { refreshSignal++ }) {
                        Icon(Icons.Default.Refresh, contentDescription = "تحديث البيانات", tint = RoyalGold)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = CardNavy) {
                NavigationBarItem(
                    selected = selectedIndex == 0,
                    onClick = { selectedIndex = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("الرئيسية") }
                )
                NavigationBarItem(
                    selected = selectedIndex == 1,
                    onClick = { selectedIndex = 1 },
                    icon = { Icon(Icons.Default.SportsSoccer, contentDescription = null) },
                    label = { Text("المباريات") }
                )
                NavigationBarItem(
                    selected = selectedIndex == 2,
                    onClick = { selectedIndex = 2 },
                    icon = { Icon(Icons.Default.Leaderboard, contentDescription = null) },
                    label = { Text("الترتيب") }
                )
                NavigationBarItem(
                    selected = selectedIndex == 3,
                    onClick = { selectedIndex = 3 },
                    icon = { Icon(Icons.Default.Newspaper, contentDescription = null) },
                    label = { Text("الأخبار") }
                )
                NavigationBarItem(
                    selected = selectedIndex == 4,
                    onClick = { selectedIndex = 4 },
                    icon = { Icon(Icons.Default.Groups, contentDescription = null) },
                    label = { Text("التشكيلة") }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (selectedIndex) {
                0 -> HomeScreen(refreshSignal)
                1 -> MatchesScreen(refreshSignal)
                2 -> StandingsScreen(refreshSignal)
                3 -> NewsScreen(refreshSignal)
                4 -> SquadScreen(refreshSignal)
            }
        }
    }
}
