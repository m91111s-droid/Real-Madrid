package com.realmadrid.hub.data.model

data class TeamSide(
    val id: String = "",
    val name: String = "",
    val shortName: String = "",
    val logo: String = "",
    val score: String = "",
    val winner: Boolean = false
)

data class MatchEventItem(
    val type: String = "",
    val clock: String = "",
    val players: List<String> = emptyList(),
    val teamId: String = "",
    val isGoal: Boolean = false,
    val isCard: Boolean = false
)

data class MatchModel(
    val id: String = "",
    val name: String = "",
    val date: String = "",
    val leagueKey: String = "laliga",
    val leagueNameAr: String = "",
    val state: String = "pre", // pre | in | post
    val statusAr: String = "",
    val clock: String = "",
    val venue: String = "",
    val broadcasts: List<String> = emptyList(),
    val home: TeamSide = TeamSide(),
    val away: TeamSide = TeamSide(),
    val events: List<MatchEventItem> = emptyList()
) {
    val isLive: Boolean get() = state == "in"
    val isFinished: Boolean get() = state == "post"
    val isUpcoming: Boolean get() = state == "pre"
}

data class TeamStatItem(val name: String = "", val value: String = "")
data class TeamStatsGroup(val teamName: String = "", val stats: List<TeamStatItem> = emptyList())

data class MatchDetailResponse(
    val events: List<MatchEventItem> = emptyList(),
    val teamStats: List<TeamStatsGroup> = emptyList()
)

data class NewsArticle(
    val id: String = "",
    val titleAr: String = "",
    val summaryAr: String = "",
    val originalTitle: String = "",
    val originalSummary: String = "",
    val url: String = "",
    val imageUrl: String? = null,
    val sourceId: String = "",
    val sourceNameAr: String = "",
    val sourceLang: String = "ar",
    val isTranslated: Boolean = false,
    val publishedEpochMs: Long = 0L
)

data class StandingRow(
    val rank: Int = 0,
    val teamId: String = "",
    val teamName: String = "",
    val logo: String = "",
    val isRealMadrid: Boolean = false,
    val played: String = "0",
    val wins: String = "0",
    val draws: String = "0",
    val losses: String = "0",
    val gd: String = "0",
    val points: String = "0"
)

data class PlayerModel(
    val id: String = "",
    val name: String = "",
    val jersey: String = "-",
    val positionAr: String = "",
    val age: Int? = null,
    val nationality: String = "",
    val photo: String = ""
)

data class DashboardData(
    val liveMatches: List<MatchModel> = emptyList(),
    val nextMatch: MatchModel? = null,
    val laligaPosition: StandingRow? = null,
    val breakingNews: List<NewsArticle> = emptyList()
)

data class ScheduleData(
    val live: List<MatchModel> = emptyList(),
    val upcoming: List<MatchModel> = emptyList(),
    val results: List<MatchModel> = emptyList()
)
