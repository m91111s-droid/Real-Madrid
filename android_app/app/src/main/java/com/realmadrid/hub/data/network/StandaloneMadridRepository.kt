package com.realmadrid.hub.data.network

import android.util.Xml
import com.realmadrid.hub.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object StandaloneMadridRepository {
    private const val REAL_MADRID_ID = "86"
    private const val BASE_SITE = "https://site.api.espn.com/apis/site/v2/sports/soccer"
    private const val BASE_V2 = "https://site.api.espn.com/apis/v2/sports/soccer"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val translationCache = ConcurrentHashMap<String, String>()

    private data class LeagueMeta(val key: String, val slug: String, val nameAr: String)
    private val leagues = listOf(
        LeagueMeta("laliga", "esp.1", "الدوري الإسباني"),
        LeagueMeta("ucl", "uefa.champions", "دوري أبطال أوروبا"),
        LeagueMeta("copa", "esp.copa_del_rey", "كأس ملك إسبانيا")
    )

    private data class RssSource(
        val id: String,
        val nameAr: String,
        val url: String,
        val lang: String,
        val filterKeywords: Boolean
    )

    private val rssSources = listOf(
        RssSource("marca", "ماركا الإسبانية", "https://e00-marca.uecdn.es/rss/futbol/real-madrid.xml", "es", false),
        RssSource("as", "آس الإسبانية", "https://as.com/rss/tags/real_madrid.xml", "es", false),
        RssSource("managing_madrid", "مانجينج مدريد", "https://www.managingmadrid.com/rss/index.xml", "en", false),
        RssSource("espn_fc", "إي إس بي إن", "https://www.espn.com/espn/rss/soccer/news", "en", true),
        RssSource("bbc_sport", "بي بي سي سبورت", "https://feeds.bbci.co.uk/sport/football/rss.xml", "en", true),
        RssSource("filgoal", "في الجول", "https://www.filgoal.com/rss", "ar", true),
        RssSource("aljazeera_sport", "الجزيرة الرياضية", "https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/73d0e1b4-532f-45ef-b135-bfdff8b8cab9", "ar", true),
        RssSource("skynews_arabia", "سكاي نيوز عربية", "https://www.skynewsarabia.com/rss/sport", "ar", true)
    )

    private val madridKeywords = listOf(
        "real madrid", "madrid", "bernabeu", "bernabéu", "ancelotti", "xabi alonso",
        "mbappe", "mbappé", "vinicius", "vinícius", "bellingham", "rodrygo",
        "valverde", "courtois", "camavinga", "tchouameni", "rudiger", "carvajal",
        "arda guler", "endrick", "ريال مدريد", "الملكي", "الميرينغي", "البرنابيو",
        "سانتياغو برنابيو", "مبابي", "فينيسيوس", "بيلينجهام", "بيلينغهام",
        "أنشيلوتي", "رودريغو", "فالفيردي", "كورتوا", "مودريتش"
    )

    private val statusMapAr = mapOf(
        "STATUS_SCHEDULED" to "لم تبدأ",
        "STATUS_IN_PROGRESS" to "مباشر الآن",
        "STATUS_FIRST_HALF" to "الشوط الأول",
        "STATUS_HALFTIME" to "استراحة بين الشوطين",
        "STATUS_SECOND_HALF" to "الشوط الثاني",
        "STATUS_OVERTIME" to "شوط إضافي",
        "STATUS_SHOOTOUT" to "ركلات ترجيح",
        "STATUS_FINAL" to "انتهت",
        "STATUS_FULL_TIME" to "انتهت",
        "STATUS_POSTPONED" to "مؤجلة",
        "STATUS_CANCELED" to "ملغاة"
    )

    private val posMapAr = mapOf(
        "Goalkeeper" to "حارس مرمى",
        "Defender" to "مدافع",
        "Midfielder" to "خط وسط",
        "Forward" to "مهاجم"
    )

    private suspend fun httpGet(url: String): String? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Android; RealMadridHub/1.0)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun translateToArabic(text: String, sourceLang: String): Pair<String, Boolean> {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || sourceLang == "ar") return cleaned to false
        val cacheKey = "$sourceLang:$cleaned"
        translationCache[cacheKey]?.let { return it to true }

        val encoded = withContext(Dispatchers.IO) {
            URLEncoder.encode(cleaned.take(1500), "UTF-8")
        }
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$sourceLang&tl=ar&dt=t&q=$encoded"
        val body = httpGet(url) ?: return cleaned to false

        return try {
            val arr = JSONArray(body)
            val sentences = arr.getJSONArray(0)
            val sb = StringBuilder()
            for (i in 0 until sentences.length()) {
                sb.append(sentences.getJSONArray(i).getString(0))
            }
            val result = sb.toString().trim()
            if (result.isNotEmpty()) {
                translationCache[cacheKey] = result
                result to true
            } else {
                cleaned to false
            }
        } catch (_: Exception) {
            cleaned to false
        }
    }

    suspend fun getDashboard(): DashboardData = coroutineScope {
        val scheduleDef = async { getSchedule() }
        val liveDef = async { getLiveMatches() }
        val standingsDef = async { getStandings("laliga") }
        val newsDef = async { getNews(langFilter = "all", limit = 10) }

        val schedule = scheduleDef.await()
        val live = liveDef.await()
        val standings = standingsDef.await()
        val news = newsDef.await()

        DashboardData(
            liveMatches = live,
            nextMatch = schedule.upcoming.firstOrNull(),
            laligaPosition = standings.firstOrNull { it.isRealMadrid },
            breakingNews = news
        )
    }

    suspend fun getLiveMatches(): List<MatchModel> = coroutineScope {
        leagues.map { league ->
            async {
                val body = httpGet("$BASE_SITE/${league.slug}/scoreboard") ?: return@async emptyList()
                val json = JSONObject(body)
                val events = json.optJSONArray("events") ?: return@async emptyList()
                val list = mutableListOf<MatchModel>()
                for (i in 0 until events.length()) {
                    val ev = events.getJSONObject(i)
                    val comp = ev.optJSONArray("competitions")?.optJSONObject(0) ?: continue
                    val competitors = comp.optJSONArray("competitors") ?: continue
                    var hasMadrid = false
                    for (j in 0 until competitors.length()) {
                        val tid = competitors.getJSONObject(j).optJSONObject("team")?.optString("id")
                        if (tid == REAL_MADRID_ID) hasMadrid = true
                    }
                    if (hasMadrid) {
                        val parsed = parseEvent(ev, league)
                        if (parsed.isLive) list.add(parsed)
                    }
                }
                list
            }
        }.awaitAll().flatten()
    }

    suspend fun getSchedule(): ScheduleData = coroutineScope {
        val seen = mutableSetOf<String>()
        val all = leagues.map { league ->
            async {
                val body = httpGet("$BASE_SITE/${league.slug}/teams/$REAL_MADRID_ID/schedule")
                    ?: return@async emptyList()
                val events = JSONObject(body).optJSONArray("events") ?: return@async emptyList()
                (0 until events.length()).map { idx ->
                    parseEvent(events.getJSONObject(idx), league)
                }
            }
        }.awaitAll().flatten().filter { seen.add(it.id) }.sortedBy { it.date }

        ScheduleData(
            live = all.filter { it.isLive },
            upcoming = all.filter { it.isUpcoming }.take(15),
            results = all.filter { it.isFinished }.sortedByDescending { it.date }.take(15)
        )
    }

    suspend fun getMatchDetails(eventId: String, leagueKey: String): MatchDetailResponse {
        val league = leagues.firstOrNull { it.key == leagueKey } ?: leagues.first()
        val body = httpGet("$BASE_SITE/${league.slug}/summary?event=$eventId") ?: return MatchDetailResponse()
        val json = JSONObject(body)

        val comp = json.optJSONObject("header")?.optJSONArray("competitions")?.optJSONObject(0)
        val detailsArr = comp?.optJSONArray("details") ?: JSONArray()
        val events = (0 until detailsArr.length()).map { i ->
            val d = detailsArr.getJSONObject(i)
            val typeText = d.optJSONObject("type")?.optString("text", "") ?: ""
            val clock = d.optJSONObject("clock")?.optString("displayValue", "") ?: ""
            val athletes = d.optJSONArray("athletesInvolved") ?: JSONArray()
            val names = (0 until athletes.length()).map { a -> athletes.getJSONObject(a).optString("displayName", "") }
            MatchEventItem(
                type = typeText,
                clock = clock,
                players = names,
                isGoal = d.optBoolean("scoringPlay", false),
                isCard = typeText.contains("card", ignoreCase = true)
            )
        }

        val teamsArr = json.optJSONObject("boxscore")?.optJSONArray("teams") ?: JSONArray()
        val statsGroups = (0 until teamsArr.length()).map { i ->
            val t = teamsArr.getJSONObject(i)
            val tName = t.optJSONObject("team")?.optString("displayName", "") ?: ""
            val statsArr = t.optJSONArray("statistics") ?: JSONArray()
            val sList = (0 until statsArr.length()).map { j ->
                val s = statsArr.getJSONObject(j)
                TeamStatItem(
                    name = s.optString("label", s.optString("name", "")),
                    value = s.optString("displayValue", "")
                )
            }
            TeamStatsGroup(tName, sList)
        }

        return MatchDetailResponse(events = events, teamStats = statsGroups)
    }

    suspend fun getStandings(leagueKey: String): List<StandingRow> {
        val league = leagues.firstOrNull { it.key == leagueKey } ?: leagues.first()
        val body = httpGet("$BASE_V2/${league.slug}/standings") ?: return emptyList()
        val json = JSONObject(body)
        val entries = json.optJSONArray("children")?.optJSONObject(0)
            ?.optJSONObject("standings")?.optJSONArray("entries")
            ?: json.optJSONObject("standings")?.optJSONArray("entries")
            ?: return emptyList()

        val rows = mutableListOf<StandingRow>()
        for (i in 0 until entries.length()) {
            val entry = entries.getJSONObject(i)
            val team = entry.optJSONObject("team") ?: JSONObject()
            val tid = team.optString("id", "")
            val logo = team.optJSONArray("logos")?.optJSONObject(0)?.optString("href", "") ?: ""
            val statsArr = entry.optJSONArray("stats") ?: JSONArray()
            val stats = mutableMapOf<String, String>()
            for (j in 0 until statsArr.length()) {
                val s = statsArr.getJSONObject(j)
                stats[s.optString("name")] = s.optString("displayValue", s.optString("value", "0"))
            }
            val rankVal = stats["rank"]?.toDoubleOrNull()?.toInt() ?: (i + 1)
            rows.add(
                StandingRow(
                    rank = rankVal,
                    teamId = tid,
                    teamName = team.optString("displayName", team.optString("name", "")),
                    logo = logo,
                    isRealMadrid = tid == REAL_MADRID_ID,
                    played = stats["gamesPlayed"] ?: "0",
                    wins = stats["wins"] ?: "0",
                    draws = stats["ties"] ?: "0",
                    losses = stats["losses"] ?: "0",
                    gd = stats["pointDifferential"] ?: "0",
                    points = stats["points"] ?: "0"
                )
            )
        }
        return rows.sortedBy { it.rank }
    }

    suspend fun getSquad(): List<PlayerModel> {
        val body = httpGet("$BASE_SITE/esp.1/teams/$REAL_MADRID_ID/roster") ?: return emptyList()
        val athletes = JSONObject(body).optJSONArray("athletes") ?: return emptyList()
        return (0 until athletes.length()).map { i ->
            val p = athletes.getJSONObject(i)
            val posEn = p.optJSONObject("position")?.optString("displayName", "") ?: ""
            PlayerModel(
                id = p.optString("id", ""),
                name = p.optString("displayName", p.optString("fullName", "")),
                jersey = p.optString("jersey", "-"),
                positionAr = posMapAr[posEn] ?: posEn,
                age = if (p.has("age")) p.optInt("age") else null,
                nationality = p.optString("citizenship", ""),
                photo = p.optJSONObject("headshot")?.optString("href", "") ?: ""
            )
        }
    }

    suspend fun getNews(langFilter: String = "all", limit: Int = 35): List<NewsArticle> = coroutineScope {
        val selectedSources = when (langFilter) {
            "ar" -> rssSources.filter { it.lang == "ar" }
            "foreign" -> rssSources.filter { it.lang != "ar" }
            else -> rssSources
        }

        val rawArticles = selectedSources.map { src ->
            async { fetchRssSource(src) }
        }.awaitAll().flatten()
            .distinctBy { it.url }
            .sortedByDescending { it.publishedEpochMs }
            .take(limit)

        // Translate foreign news concurrently
        rawArticles.map { article ->
            async {
                if (article.sourceLang == "ar") {
                    article
                } else {
                    val (titleAr, tOk) = translateToArabic(article.originalTitle, article.sourceLang)
                    val (sumAr, sOk) = if (article.originalSummary.isNotEmpty()) {
                        translateToArabic(article.originalSummary, article.sourceLang)
                    } else "" to false
                    article.copy(
                        titleAr = titleAr,
                        summaryAr = sumAr,
                        isTranslated = tOk || sOk
                    )
                }
            }
        }.awaitAll()
    }

    private suspend fun fetchRssSource(src: RssSource): List<NewsArticle> {
        val xml = httpGet(src.url) ?: return emptyList()
        return withContext(Dispatchers.Default) {
            val articles = mutableListOf<NewsArticle>()
            try {
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(StringReader(xml))

                var insideItem = false
                var title = ""
                var link = ""
                var desc = ""
                var pubDate = ""
                var imgUrl: String? = null
                var currentTag = ""

                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT && articles.size < 15) {
                    when (eventType) {
                        XmlPullParser.START_TAG -> {
                            currentTag = parser.name.lowercase()
                            if (currentTag == "item" || currentTag == "entry") {
                                insideItem = true
                                title = ""; link = ""; desc = ""; pubDate = ""; imgUrl = null
                            } else if (insideItem) {
                                if (currentTag == "media:content" || currentTag == "media:thumbnail" || currentTag == "enclosure") {
                                    val attrUrl = parser.getAttributeValue(null, "url")
                                    if (!attrUrl.isNullOrBlank() && imgUrl == null) imgUrl = attrUrl
                                } else if (currentTag == "link" && link.isEmpty()) {
                                    val href = parser.getAttributeValue(null, "href")
                                    if (!href.isNullOrBlank()) link = href
                                }
                            }
                        }
                        XmlPullParser.TEXT -> {
                            if (insideItem) {
                                val text = parser.text ?: ""
                                when (currentTag) {
                                    "title" -> title += text
                                    "link" -> if (link.isEmpty()) link += text
                                    "description", "summary", "content:encoded" -> desc += text
                                    "pubdate", "published", "updated" -> pubDate += text
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            val tag = parser.name.lowercase()
                            if ((tag == "item" || tag == "entry") && insideItem) {
                                insideItem = false
                                val cleanTitle = stripHtml(title)
                                val cleanDesc = stripHtml(desc).take(400)
                                val cleanLink = link.trim()
                                if (cleanTitle.isNotEmpty() && cleanLink.isNotEmpty()) {
                                    val matches = !src.filterKeywords || madridKeywords.any {
                                        cleanTitle.contains(it, true) || cleanDesc.contains(it, true)
                                    }
                                    if (matches) {
                                        if (imgUrl == null) imgUrl = extractImgSrc(desc)
                                        articles.add(
                                            NewsArticle(
                                                id = cleanLink.hashCode().toString(),
                                                titleAr = cleanTitle,
                                                summaryAr = cleanDesc,
                                                originalTitle = cleanTitle,
                                                originalSummary = cleanDesc,
                                                url = cleanLink,
                                                imageUrl = imgUrl,
                                                sourceId = src.id,
                                                sourceNameAr = src.nameAr,
                                                sourceLang = src.lang,
                                                isTranslated = false,
                                                publishedEpochMs = parseRssDate(pubDate.trim())
                                            )
                                        )
                                    }
                                }
                            }
                            currentTag = ""
                        }
                    }
                    eventType = parser.next()
                }
            } catch (_: Exception) {}
            articles
        }
    }

    private fun stripHtml(html: String): String {
        return html.replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun extractImgSrc(html: String): String? {
        val match = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(html)
        return match?.groupValues?.getOrNull(1)
    }

    private fun parseRssDate(raw: String): Long {
        if (raw.isEmpty()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss z",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (fmt in formats) {
            try {
                return SimpleDateFormat(fmt, Locale.ENGLISH).parse(raw)?.time ?: continue
            } catch (_: Exception) {}
        }
        return System.currentTimeMillis()
    }

    private fun parseEvent(ev: JSONObject, league: LeagueMeta): MatchModel {
        val comp = ev.optJSONArray("competitions")?.optJSONObject(0) ?: JSONObject()
        val competitors = comp.optJSONArray("competitors") ?: JSONArray()
        var homeObj = JSONObject()
        var awayObj = JSONObject()
        for (i in 0 until competitors.length()) {
            val c = competitors.getJSONObject(i)
            if (c.optString("homeAway") == "home") homeObj = c else awayObj = c
        }

        val statusObj = comp.optJSONObject("status") ?: ev.optJSONObject("status") ?: JSONObject()
        val statusType = statusObj.optJSONObject("type") ?: JSONObject()
        val statusName = statusType.optString("name", "STATUS_SCHEDULED")
        val state = statusType.optString("state", "pre")
        val clock = statusObj.optString("displayClock", "")
        val venue = comp.optJSONObject("venue")?.optString("fullName", "") ?: ""

        val broadcasts = mutableListOf<String>()
        val bArr = comp.optJSONArray("broadcasts") ?: JSONArray()
        for (i in 0 until bArr.length()) {
            val names = bArr.getJSONObject(i).optJSONArray("names") ?: JSONArray()
            for (j in 0 until names.length()) broadcasts.add(names.getString(j))
        }

        fun parseTeam(c: JSONObject): TeamSide {
            val t = c.optJSONObject("team") ?: JSONObject()
            val scoreObj = c.opt("score")
            val scoreStr = when (scoreObj) {
                is JSONObject -> scoreObj.optString("displayValue", "")
                null -> ""
                else -> scoreObj.toString()
            }
            val logo = t.optString("logo", "").ifEmpty {
                t.optJSONArray("logos")?.optJSONObject(0)?.optString("href", "") ?: ""
            }
            return TeamSide(
                id = t.optString("id", ""),
                name = t.optString("displayName", t.optString("name", "")),
                shortName = t.optString("shortDisplayName", t.optString("abbreviation", "")),
                logo = logo,
                score = scoreStr,
                winner = c.optBoolean("winner", false)
            )
        }

        return MatchModel(
            id = ev.optString("id", ""),
            name = ev.optString("name", ""),
            date = ev.optString("date", ""),
            leagueKey = league.key,
            leagueNameAr = league.nameAr,
            state = state,
            statusAr = statusMapAr[statusName] ?: statusType.optString("shortDetail", ""),
            clock = clock,
            venue = venue,
            broadcasts = broadcasts,
            home = parseTeam(homeObj),
            away = parseTeam(awayObj)
        )
    }
}
