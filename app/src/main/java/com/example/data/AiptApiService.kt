package com.example.data

import com.example.model.AiptMonthOption
import com.example.model.AiptPublisherFilter
import com.example.model.AiptSolicitItem
import com.example.model.ComicVariantCover
import com.example.model.WorldComicItem
import com.example.model.WorldSource
import com.example.model.parsePriceFromText
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AiptRenderedTextDto(
    val rendered: String = ""
)

data class AiptPostDto(
    val id: Long = 0L,
    val date: String = "",
    val link: String = "",
    val title: AiptRenderedTextDto = AiptRenderedTextDto(),
    val content: AiptRenderedTextDto = AiptRenderedTextDto(),
    val excerpt: AiptRenderedTextDto = AiptRenderedTextDto(),
    @Json(name = "jetpack_featured_media_url") val featuredMediaUrl: String? = null
)

interface AiptApiService {
    @GET("wp-json/wp/v2/posts")
    suspend fun searchSolicitationPosts(
        @Query("search") search: String = "solicitations",
        @Query("per_page") perPage: Int = 18,
        @Query("orderby") orderby: String = "date",
        @Query("order") order: String = "desc",
        @Query("_fields") fields: String = "id,date,link,title,content,excerpt,jetpack_featured_media_url"
    ): List<AiptPostDto>

    companion object {
        private const val BASE_URL = "https://aiptcomics.com/"

        fun create(): AiptApiService {
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "StripDeck-Android-Collector/1.0")
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(request)
                }
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(AiptApiService::class.java)
        }
    }
}

object AiptSolicitationParser {

    private val monthNames = listOf(
        "january" to 1, "jan" to 1,
        "february" to 2, "feb" to 2,
        "march" to 3, "mar" to 3,
        "april" to 4, "apr" to 4,
        "may" to 5,
        "june" to 6, "jun" to 6,
        "july" to 7, "jul" to 7,
        "august" to 8, "aug" to 8,
        "september" to 9, "sep" to 9, "sept" to 9,
        "october" to 10, "oct" to 10,
        "november" to 11, "nov" to 11,
        "december" to 12, "dec" to 12
    ).toMap()

    private val shortMonthLabels = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun buildUpcomingSixMonthWindow(nowMillis: Long = System.currentTimeMillis()): List<AiptMonthOption> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return (0..5).map { offset ->
            val target = (cal.clone() as Calendar).apply { add(Calendar.MONTH, offset) }
            val year = target.get(Calendar.YEAR)
            val month = target.get(Calendar.MONTH) // 0-indexed
            val key = String.format(Locale.US, "%04d-%02d", year, month + 1)
            val label = "${shortMonthLabels[month]} $year"
            AiptMonthOption(key = key, label = label)
        }
    }

    fun detectPublisher(titleOrContent: String): String {
        val lower = titleOrContent.lowercase()
        return when {
            lower.contains("marvel") -> "Marvel"
            lower.contains("dc comics") || Regex("""\bdc\b""").containsMatchIn(lower) -> "DC Comics"
            lower.contains("image comics") || lower.contains("skybound") -> "Image Comics"
            lower.contains("dark horse") -> "Dark Horse"
            lower.contains("idw") -> "IDW"
            lower.contains("boom!") || lower.contains("boom studios") -> "BOOM! Studios"
            lower.contains("dynamite") -> "Dynamite"
            lower.contains("oni press") -> "Oni Press"
            lower.contains("titan comics") -> "Titan Comics"
            lower.contains("vault comics") -> "Vault Comics"
            lower.contains("valiant") || lower.contains("alien books") -> "Valiant"
            lower.contains("ghost machine") -> "Ghost Machine"
            lower.contains("mad cave") -> "Mad Cave"
            lower.contains("dstlry") -> "DSTLRY"
            lower.contains("kodansha") || lower.contains("viz") || lower.contains("yen press") || lower.contains("seven seas") -> "Manga / Global"
            else -> "World & Indie"
        }
    }

    fun matchesPublisherFilter(publisher: String, filter: AiptPublisherFilter): Boolean {
        return when (filter) {
            AiptPublisherFilter.ALL -> true
            AiptPublisherFilter.MARVEL -> publisher == "Marvel"
            AiptPublisherFilter.DC -> publisher == "DC Comics"
            AiptPublisherFilter.IMAGE -> publisher == "Image Comics" || publisher == "Ghost Machine"
            AiptPublisherFilter.DARK_HORSE -> publisher == "Dark Horse"
            AiptPublisherFilter.IDW -> publisher == "IDW"
            AiptPublisherFilter.BOOM -> publisher == "BOOM! Studios"
            AiptPublisherFilter.DYNAMITE -> publisher == "Dynamite"
            AiptPublisherFilter.ONI_PRESS -> publisher == "Oni Press"
            AiptPublisherFilter.WORLD_INDIE -> publisher !in setOf("Marvel", "DC Comics")
        }
    }

    fun extractMonthKeyAndLabel(text: String, fallbackDateIso: String = ""): Pair<String, String> {
        val monthYearRegex = Regex(
            """(?i)\b(january|february|march|april|may|june|july|august|september|october|november|december|jan|feb|mar|apr|jun|jul|aug|sep|sept|oct|nov|dec)\s+(20\d{2})\b"""
        )
        monthYearRegex.find(text)?.let { match ->
            val mNum = monthNames[match.groupValues[1].lowercase()] ?: 1
            val yr = match.groupValues[2].toIntOrNull() ?: 2026
            val key = String.format(Locale.US, "%04d-%02d", yr, mNum)
            val label = "${shortMonthLabels[mNum - 1]} $yr"
            return key to label
        }
        val isoRegex = Regex("""(20\d{2})-(\d{2})""")
        isoRegex.find(fallbackDateIso)?.let { match ->
            val yr = match.groupValues[1].toIntOrNull() ?: 2026
            val mNum = (match.groupValues[2].toIntOrNull() ?: 1).coerceIn(1, 12)
            // Solicitations are typically published ~2-3 months ahead of release month
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, yr)
                set(Calendar.MONTH, mNum - 1)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, 2)
            }
            val adjYr = cal.get(Calendar.YEAR)
            val adjM = cal.get(Calendar.MONTH) + 1
            return String.format(Locale.US, "%04d-%02d", adjYr, adjM) to "${shortMonthLabels[adjM - 1]} $adjYr"
        }
        return "upcoming" to "Upcoming 6M"
    }

    fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&nbsp;", " ")
            .replace("&#8217;", "'")
            .replace("&#8216;", "'")
            .replace("&#8220;", "\"")
            .replace("&#8221;", "\"")
            .replace("&#8211;", "-")
            .replace("&#8212;", "—")
            .replace("&#038;", "&")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("&#(\\d+);")) { m ->
                m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: ""
            }
    }

    private fun stripTags(html: String): String {
        return decodeHtmlEntities(
            html.replace(Regex("""(?i)<br\s*/?>"""), "\n")
                .replace(Regex("""<[^>]*>"""), " ")
        ).replace(Regex("""[ \t]+"""), " ")
            .replace(Regex("""\n\s+"""), "\n")
            .trim()
    }

    private fun extractImageUrl(imgTag: String): String? {
        val attrRegex = Regex("""(?i)(?:data-lazy-src|data-src|src)\s*=\s*["']([^"']+)["']""")
        val url = attrRegex.find(imgTag)?.groupValues?.getOrNull(1)?.trim() ?: return null
        val lower = url.lowercase()
        if (lower.contains("gravatar") || lower.contains("1x1") || lower.contains("emoji") || lower.endsWith(".svg")) {
            return null
        }
        return if (url.startsWith("http")) url else null
    }

    private fun isSolicitationPost(postTitle: String): Boolean {
        val lower = postTitle.lowercase()
        return lower.contains("solicit") || lower.contains("previews") || lower.contains("release")
    }

    fun parsePostToSolicitItems(
        post: AiptPostDto,
        validMonthKeys: Set<String>
    ): List<AiptSolicitItem> {
        val cleanPostTitle = stripTags(post.title.rendered)
        if (!isSolicitationPost(cleanPostTitle)) return emptyList()

        val publisher = detectPublisher(cleanPostTitle)
        val (postMonthKey, postMonthLabel) = extractMonthKeyAndLabel(cleanPostTitle, post.date)

        // Include posts targeting our 6-month window OR unknown/general upcoming roundups
        if (validMonthKeys.isNotEmpty() && postMonthKey != "upcoming") {
            val minKey = validMonthKeys.minOrNull().orEmpty()
            val maxKey = validMonthKeys.maxOrNull().orEmpty()
            if (postMonthKey < minKey || postMonthKey > maxKey) {
                return emptyList()
            }
        }

        val fallbackCover = post.featuredMediaUrl?.takeIf { it.startsWith("http") }
        val rawHtml = post.content.rendered

        // Tokenize HTML into ordered elements: images and text blocks
        val tokenRegex = Regex(
            """(?is)(<img\b[^>]*>)|(<(?:h[1-6]|p|li|blockquote|div)\b[^>]*>.*?</(?:h[1-6]|p|li|blockquote|div)>)"""
        )

        data class SolicitBlock(val imageUrl: String?, val lines: List<String>)
        val tokens = tokenRegex.findAll(rawHtml).mapNotNull { match ->
            val imgTag = match.groupValues[1]
            val blockHtml = match.groupValues[2]
            if (imgTag.isNotBlank()) {
                SolicitBlock(imageUrl = extractImageUrl(imgTag), lines = emptyList())
            } else {
                val imgInside = Regex("""(?is)<img\b[^>]*>""").find(blockHtml)?.value?.let { extractImageUrl(it) }
                val text = stripTags(blockHtml)
                val lines = text.split('\n').map { it.trim() }.filter { it.isNotBlank() }
                if (imgInside != null || lines.isNotEmpty()) {
                    SolicitBlock(imageUrl = imgInside, lines = lines)
                } else null
            }
        }.toList()

        val issueHeaderRegex = Regex("""^([A-Z0-9][A-Za-z0-9:'\-&!.,/\s]{2,72}?\s+#\d+[A-Za-z]?)\b.*$""")
        val volHeaderRegex = Regex("""^([A-Z0-9][A-Za-z0-9:'\-&!.,/\s]{3,65}?\s+(?:VOL\.|VOLUME|TPB|HC|OMNIBUS)\s*\d*)\b.*$""")
        val skipLineRegex = Regex("""(?i)^(share|related|about the author|tag|posted in|continue reading|image|cover|marvel comics|dc comics|full .* solicitations)""")
        val dateRegex = Regex(
            """(?i)(?:on sale|in shops|release date|releases?)[:\s-]*((?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\.?\s+\d{1,2}(?:,?\s+20\d{2})?|\d{1,2}/\d{1,2}/20\d{2}|20\d{2}-\d{2}-\d{2})"""
        )
        val priceRegex = Regex("""(\$\d+\.\d{2})""")
        val issueNumExtractRegex = Regex("""#(\d+[A-Za-z]?)""")

        val results = mutableListOf<AiptSolicitItem>()
        val pendingImgs = mutableListOf<String>()
        var currentTitle: String? = null
        var currentCover: String? = null
        val currentExtraImgs = mutableListOf<String>()
        val currentLines = mutableListOf<String>()

        fun flushCurrent() {
            val titleRaw = currentTitle ?: return
            val issueNumMatch = issueNumExtractRegex.find(titleRaw)
            val issueLabel = issueNumMatch?.let { "Issue #${it.groupValues[1]}" }
                ?: if (titleRaw.contains("TPB", true) || titleRaw.contains("HC", true) || titleRaw.contains("VOL", true)) {
                    "Collected Ed."
                } else "Solicited Issue"

            val joinedBody = currentLines.joinToString("\n")
            val price = priceRegex.find(joinedBody)?.groupValues?.getOrNull(1)
            val priceVal = parsePriceFromText(price)
            val releaseDate = dateRegex.find(joinedBody)?.groupValues?.getOrNull(1)?.trim()
                ?: postMonthLabel
            val (itemMonthKey, itemMonthLabel) = if (releaseDate != postMonthLabel) {
                val parsed = extractMonthKeyAndLabel("$releaseDate ${postMonthLabel.takeLast(4)}", "")
                if (parsed.first != "upcoming" && parsed.first in validMonthKeys) parsed else (postMonthKey to postMonthLabel)
            } else {
                postMonthKey to postMonthLabel
            }

            val variantLines = currentLines.filter { line ->
                line.contains("variant", ignoreCase = true) ||
                    line.contains("cover by", ignoreCase = true) ||
                    line.contains("1:25", ignoreCase = true) ||
                    line.contains("1:50", ignoreCase = true) ||
                    line.contains("foil", ignoreCase = true) ||
                    line.contains("virgin", ignoreCase = true)
            }
            val variants = buildList {
                val mainImg = currentCover ?: fallbackCover
                if (mainImg != null) {
                    val mainArtist = currentLines.firstOrNull { it.startsWith("Cover by", true) }
                        ?.removePrefix("Cover by")?.trim()
                    add(ComicVariantCover(caption = "Main Cover (Cover A)", imageUrl = mainImg, artist = mainArtist))
                }
                currentExtraImgs.distinct().filter { it != mainImg }.forEachIndexed { idx, imgUrl ->
                    val artistHint = variantLines.getOrNull(idx + 1) ?: variantLines.firstOrNull()
                    add(
                        ComicVariantCover(
                            caption = "Variant Cover ${'B' + idx}",
                            imageUrl = imgUrl,
                            artist = artistHint?.take(48)
                        )
                    )
                }
                if (isEmpty() && variantLines.isNotEmpty()) {
                    variantLines.take(4).forEachIndexed { idx, line ->
                        add(
                            ComicVariantCover(
                                caption = "Variant #${idx + 1}",
                                imageUrl = mainImg,
                                artist = line.take(64)
                            )
                        )
                    }
                }
            }

            val creatorLines = currentLines.filter { line ->
                line.startsWith("Written by", true) ||
                    line.startsWith("Art by", true) ||
                    line.startsWith("Cover by", true) ||
                    line.startsWith("Story by", true) ||
                    line.startsWith("(W)", true) ||
                    line.startsWith("(A)", true) ||
                    line.contains("Written by", true)
            }.take(2)

            val creatorText = creatorLines.joinToString(" • ")
                .replace(Regex("""(?i)(on sale|in shops|srp|price).*$"""), "")
                .trim()
                .take(80)
                .ifBlank { publisher }

            val synopsisLines = currentLines.filterNot { line ->
                creatorLines.contains(line) ||
                    line.startsWith("On sale", true) ||
                    line.startsWith("In Shops", true) ||
                    line.startsWith("FOC", true) ||
                    line.startsWith("SRP", true) ||
                    line.matches(Regex("""^\$\d+\.\d{2}$"""))
            }
            val synopsis = synopsisLines.joinToString(" ")
                .ifBlank { "Solicited $publisher release for $itemMonthLabel on AIPT Comics." }
                .take(420)

            val safeIdSlug = titleRaw.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
            val item = WorldComicItem(
                id = "aipt_${post.id}_${results.size}_$safeIdSlug",
                source = WorldSource.AIPT_SOLICITS,
                title = titleRaw,
                creator = creatorText,
                yearOrDate = releaseDate,
                issueLabel = issueLabel,
                genres = listOfNotNull(publisher, itemMonthLabel, price),
                synopsis = synopsis,
                coverUrl = currentCover ?: fallbackCover,
                statsLabel = "AIPT • $publisher • $issueLabel" + (price?.let { " • $it" } ?: ""),
                externalReadUrl = post.link.ifBlank { "https://aiptcomics.com/" },
                priceUsd = priceVal,
                variantCovers = variants
            )
            results.add(
                AiptSolicitItem(
                    item = item,
                    publisher = publisher,
                    monthKey = itemMonthKey,
                    monthLabel = itemMonthLabel,
                    priceLabel = price
                )
            )
            currentTitle = null
            currentCover = null
            currentExtraImgs.clear()
            currentLines.clear()
        }

        for (token in tokens) {
            if (token.imageUrl != null) {
                val hasSeenFooter = currentLines.any {
                    dateRegex.containsMatchIn(it) || priceRegex.containsMatchIn(it)
                }
                when {
                    currentTitle == null -> pendingImgs.add(token.imageUrl)
                    currentCover == null && currentLines.size <= 2 && !hasSeenFooter -> {
                        currentCover = token.imageUrl
                    }
                    currentLines.size <= 1 && !hasSeenFooter -> {
                        currentExtraImgs.add(token.imageUrl)
                    }
                    else -> pendingImgs.add(token.imageUrl)
                }
            }
            for (line in token.lines) {
                if (skipLineRegex.containsMatchIn(line)) continue
                val matchedHeader = issueHeaderRegex.find(line)?.groupValues?.getOrNull(1)?.trim()
                    ?: volHeaderRegex.find(line)?.groupValues?.getOrNull(1)?.trim()
                val looksLikeComicHeader = matchedHeader != null &&
                    !line.startsWith("Written by", true) &&
                    !line.startsWith("Art by", true) &&
                    !line.startsWith("Cover by", true) &&
                    !line.startsWith("On sale", true) &&
                    !line.startsWith("In Shops", true) &&
                    line.length <= 110

                if (looksLikeComicHeader && matchedHeader != null) {
                    flushCurrent()
                    currentTitle = matchedHeader
                    if (pendingImgs.isNotEmpty()) {
                        currentCover = pendingImgs.first()
                        currentExtraImgs.addAll(pendingImgs.drop(1))
                        pendingImgs.clear()
                    }
                } else if (currentTitle != null) {
                    currentLines.add(line)
                    if (currentLines.size >= 10) {
                        flushCurrent()
                    }
                }
            }
        }
        flushCurrent()

        if (results.isEmpty()) {
            val cleanExcerpt = stripTags(post.excerpt.rendered).ifBlank {
                "Full $publisher solicitation lineup for $postMonthLabel published on AIPT Comics."
            }
            val item = WorldComicItem(
                id = "aipt_roundup_${post.id}",
                source = WorldSource.AIPT_SOLICITS,
                title = cleanPostTitle,
                creator = publisher,
                yearOrDate = postMonthLabel,
                issueLabel = "Full Solicits",
                genres = listOf(publisher, postMonthLabel, "AIPT Solicits"),
                synopsis = cleanExcerpt,
                coverUrl = fallbackCover,
                statsLabel = "AIPT • $publisher • $postMonthLabel",
                externalReadUrl = post.link.ifBlank { "https://aiptcomics.com/" }
            )
            return listOf(
                AiptSolicitItem(
                    item = item,
                    publisher = publisher,
                    monthKey = postMonthKey,
                    monthLabel = postMonthLabel
                )
            )
        }

        return results.distinctBy { it.item.title.lowercase() }
    }
}
