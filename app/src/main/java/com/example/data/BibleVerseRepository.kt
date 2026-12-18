package com.example.data

import android.content.Context
import androidx.core.content.edit
import androidx.core.text.HtmlCompat
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageManager
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

sealed interface BibleVerseFetchResult {
    data class Success(
        val reference: String,
        val text: String,
        val translationLabel: String,
        val sourceUrl: String = ""
    ) : BibleVerseFetchResult

    data class Error(
        val reference: String,
        val message: String
    ) : BibleVerseFetchResult
}

enum class BibleTranslation(
    val versionId: Int,
    val code: String,
    val displayName: String,
    val languageLabel: String,
    val aiDescription: String,
    val acceptLanguageHeader: String
) {
    BM(
        versionId = 402,
        code = "BM",
        displayName = "Alkitab Berita Baik",
        languageLabel = "Bahasa Melayu",
        aiDescription = "Alkitab Berita Baik (BM — Bahasa Melayu)",
        acceptLanguageHeader = "ms-MY,ms;q=0.9,en-US;q=0.8,en;q=0.7"
    ),
    TB(
        versionId = 306,
        code = "TB",
        displayName = "Alkitab Terjemahan Baru",
        languageLabel = "Bahasa Indonesia",
        aiDescription = "Alkitab Terjemahan Baru (TB — Bahasa Indonesia, LAI)",
        acceptLanguageHeader = "id-ID,id;q=0.9,ms-MY;q=0.8,en-US;q=0.7"
    ),
    BDK(
        versionId = 172,
        code = "BDK",
        displayName = "Buuk Do Kinorohingan",
        languageLabel = "Boros Dusun",
        aiDescription = "Buuk Do Kinorohingan (BDK — Boros Dusun / Kadazandusun, bible.com version 172)",
        acceptLanguageHeader = "ms-MY,ms;q=0.9,en-US;q=0.8,en;q=0.7"
    ),
    NIV(
        versionId = 111,
        code = "NIV",
        displayName = "New International Version",
        languageLabel = "English",
        aiDescription = "New International Version (NIV — English)",
        acceptLanguageHeader = "en-US,en;q=0.9"
    ),
    NLT(
        versionId = 116,
        code = "NLT",
        displayName = "New Living Translation",
        languageLabel = "English",
        aiDescription = "New Living Translation (NLT — English)",
        acceptLanguageHeader = "en-US,en;q=0.9"
    ),
    NKJV(
        versionId = 114,
        code = "NKJV",
        displayName = "New King James Version",
        languageLabel = "English",
        aiDescription = "New King James Version (NKJV — English)",
        acceptLanguageHeader = "en-US,en;q=0.9"
    );

    val baseUrl: String
        get() = "https://www.bible.com/bible/$versionId"

    val bibleComLabel: String
        get() = "$displayName ($code) • bible.com/$versionId"

    val fallbackLabel: String
        get() = "$displayName ($code)"

    companion object {
        val DEFAULT: BibleTranslation = BM

        fun fromCode(code: String?): BibleTranslation {
            val clean = code?.trim().orEmpty()
            return entries.firstOrNull { it.code.equals(clean, ignoreCase = true) } ?: DEFAULT
        }
    }
}

object BibleVerseRepository {

    const val BIBLE_COM_VERSION_ID = 402
    const val BIBLE_COM_BASE_URL = "https://www.bible.com/bible/$BIBLE_COM_VERSION_ID"

    private const val PREFS_NAME = "bible_verse_cache_v5"
    private const val PREFS_SETTINGS_NAME = "bible_verse_settings_v1"
    private const val KEY_SELECTED_TRANSLATION = "selected_translation_code"
    private const val KEY_VERSES_MAP = "verses_by_key_json"
    private const val MAX_CACHED_VERSES = 160
    private const val MAX_CACHED_CHAPTERS = 32
    private const val MAX_VERSES_PER_LOOKUP = 40
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val AI_TIMEOUT_MS = 15_000L

    private val lock = Any()
    private val memoryCache = LinkedHashMap<String, BibleVerseFetchResult.Success>(64, 0.75f, true)
    private val chapterMemoryCache = LinkedHashMap<String, Map<Int, String>>(24, 0.75f, true)

    @Volatile
    private var translationLoaded = false
    private val _selectedTranslation = MutableStateFlow(BibleTranslation.DEFAULT)
    val selectedTranslation: StateFlow<BibleTranslation> = _selectedTranslation.asStateFlow()

    fun ensureTranslationLoaded(context: Context): BibleTranslation {
        if (translationLoaded) return _selectedTranslation.value
        synchronized(lock) {
            if (!translationLoaded) {
                val prefs = (context.applicationContext ?: context)
                    .getSharedPreferences(PREFS_SETTINGS_NAME, Context.MODE_PRIVATE)
                val saved = BibleTranslation.fromCode(prefs.getString(KEY_SELECTED_TRANSLATION, null))
                _selectedTranslation.value = saved
                translationLoaded = true
            }
            return _selectedTranslation.value
        }
    }

    fun setSelectedTranslation(context: Context, translation: BibleTranslation) {
        synchronized(lock) {
            translationLoaded = true
            _selectedTranslation.value = translation
            val prefs = (context.applicationContext ?: context)
                .getSharedPreferences(PREFS_SETTINGS_NAME, Context.MODE_PRIVATE)
            prefs.edit {
                putString(KEY_SELECTED_TRANSLATION, translation.code)
            }
        }
    }

    private val NEXT_DATA_REGEX = Regex(
        """<script\b[^>]*\bid\s*=\s*["']__NEXT_DATA__["'][^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    private val DATA_USFM_TAG_REGEX = Regex(
        """<([a-zA-Z0-9]+)\b([^>]*\bdata-usfm\s*=\s*["']([^"']+)["'][^>]*)>""",
        RegexOption.IGNORE_CASE
    )

    private val EXCLUDED_INNER_TAG_REGEX = Regex(
        """<([a-zA-Z0-9]+)\b([^>]*\bclass\s*=\s*["']([^"']*)["'][^>]*)>""",
        RegexOption.IGNORE_CASE
    )

    private val EXCLUDED_CLASS_TOKEN_REGEX = Regex(
        """(?:^|[\s_])(label|note|footnote|crossref|rq|f|fr|ft|fq|fv|x|xo|xt)(?:$|[\s_])""",
        RegexOption.IGNORE_CASE
    )

    private val aiSystemInstruction by lazy {
        content {
            text(
                """
                You are a precise Scripture lookup service.
                When given a Bible verse reference and a target translation:
                - Output ONLY the exact passage text from the exact target translation requested by the user. Do NOT substitute a different translation or language.
                - If multiple verses are requested, prefix each verse number in brackets like [9] ... [11] ...
                - Do NOT include commentary, greetings, devotionals, markdown fences, or follow-up questions.
                - If a reference is invalid (book/chapter/verse does not exist in Scripture), output exactly: INVALID_REFERENCE
                """.trimIndent()
            )
        }
    }

    private fun createAiModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = aiSystemInstruction
    )

    private val primaryAiModel by lazy {
        createAiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val fallbackAiModel by lazy {
        createAiModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    fun bibleComUrlForMatch(
        match: DetectedBibleVerseMatch,
        translation: BibleTranslation = _selectedTranslation.value
    ): String {
        if (match.usfmBook.isBlank() || match.chapter <= 0) return translation.baseUrl
        val firstVerse = expandVerseNumbers(match.verseSpec).firstOrNull()
        return if (firstVerse != null) {
            "${translation.baseUrl}/${match.usfmBook}.${match.chapter}.$firstVerse.${translation.code}"
        } else {
            "${translation.baseUrl}/${match.usfmBook}.${match.chapter}.${translation.code}"
        }
    }

    fun getCached(
        context: Context,
        match: DetectedBibleVerseMatch,
        lang: AppLanguage,
        translation: BibleTranslation = ensureTranslationLoaded(context)
    ): BibleVerseFetchResult.Success? {
        val normalizedKey = cacheKey(match.canonicalEnglishRef, translation)
        val legacyLangKey = legacyCacheKey(match.canonicalEnglishRef, lang, translation)
        val resolvedRef = match.referenceForTranslation(translation)
        synchronized(lock) {
            (memoryCache[normalizedKey] ?: memoryCache[legacyLangKey])?.let {
                return it.copy(reference = resolvedRef)
            }
            val prefs = (context.applicationContext ?: context)
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_VERSES_MAP, null) ?: return null
            val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
            val item = root.optJSONObject(normalizedKey)
                ?: root.optJSONObject(legacyLangKey)
                ?: AppLanguage.entries.firstNotNullOfOrNull { candidateLang ->
                    root.optJSONObject(legacyCacheKey(match.canonicalEnglishRef, candidateLang, translation))
                }
                ?: return null
            val text = item.optString("text").trim()
            val trans = item.optString("translation").trim()
            val srcUrl = item.optString("sourceUrl").trim()
            if (text.isBlank()) return null
            val entry = BibleVerseFetchResult.Success(
                reference = resolvedRef,
                text = text,
                translationLabel = trans.ifBlank { translation.bibleComLabel },
                sourceUrl = srcUrl.ifBlank { bibleComUrlForMatch(match, translation) }
            )
            memoryCache[normalizedKey] = entry
            return entry
        }
    }

    suspend fun fetchVerse(
        context: Context,
        match: DetectedBibleVerseMatch,
        lang: AppLanguage,
        translation: BibleTranslation = ensureTranslationLoaded(context)
    ): BibleVerseFetchResult = withContext(Dispatchers.IO) {
        getCached(context, match, lang, translation)?.let { return@withContext it }

        val displayRef = match.referenceForTranslation(translation)
        val resolved = fetchFromBibleCom(match, displayRef, translation)
            ?: fetchTranslationFromGemini(match, displayRef, translation)

        if (resolved != null) {
            saveToCache(context, cacheKey(match.canonicalEnglishRef, translation), resolved)
            resolved
        } else {
            BibleVerseFetchResult.Error(
                reference = displayRef,
                message = AppLanguageManager.tr(
                    "Tidak dapat memuatkan ayat ${translation.displayName} (${translation.code}) daripada bible.com/${translation.versionId} buat masa ini. Sila semak sambungan internet anda.",
                    "Could not load this ${translation.displayName} (${translation.code}) verse from bible.com/${translation.versionId} right now. Please check your internet connection."
                )
            )
        }
    }

    private fun fetchFromBibleCom(
        match: DetectedBibleVerseMatch,
        displayRef: String,
        translation: BibleTranslation
    ): BibleVerseFetchResult.Success? {
        val usfmBook = match.usfmBook.trim()
        val chapter = match.chapter
        if (usfmBook.isBlank() || chapter <= 0) return null

        val requestedVerses = expandVerseNumbers(match.verseSpec)
        if (requestedVerses.isEmpty()) return null

        val baseUrl = translation.baseUrl
        val chapterKey = "${translation.versionId}|$usfmBook.$chapter"
        val chapterVerses = getChapterFromMemory(chapterKey) ?: run {
            val urlsToTry = listOf(
                "$baseUrl/$usfmBook.$chapter.${translation.code}",
                "$baseUrl/$usfmBook.$chapter",
                "$baseUrl/$usfmBook.$chapter.${requestedVerses.first()}"
            )
            var parsed: Map<Int, String> = emptyMap()
            for (url in urlsToTry) {
                val html = fetchHtmlWithRedirects(url, translation.acceptLanguageHeader) ?: continue
                parsed = parseBibleComChapterHtml(html, usfmBook, chapter)
                if (parsed.isNotEmpty()) break
            }
            if (parsed.isNotEmpty()) {
                saveChapterToMemory(chapterKey, parsed)
            }
            parsed
        }

        if (chapterVerses.isEmpty()) return null

        val sourceUrl = bibleComUrlForMatch(match, translation)
        if (requestedVerses.size == 1) {
            val verseNum = requestedVerses.first()
            val text = chapterVerses[verseNum]?.trim().orEmpty()
            if (text.isBlank()) return null
            return BibleVerseFetchResult.Success(
                reference = displayRef,
                text = text,
                translationLabel = translation.bibleComLabel,
                sourceUrl = sourceUrl
            )
        }

        val collectedParts = mutableListOf<String>()
        val seenTexts = HashSet<String>()
        for (verseNum in requestedVerses) {
            val verseText = chapterVerses[verseNum]?.trim().orEmpty()
            if (verseText.isNotBlank() && seenTexts.add(verseText)) {
                collectedParts.add("[$verseNum] $verseText")
            }
        }
        if (collectedParts.isEmpty()) return null

        return BibleVerseFetchResult.Success(
            reference = displayRef,
            text = collectedParts.joinToString(" "),
            translationLabel = translation.bibleComLabel,
            sourceUrl = sourceUrl
        )
    }

    private fun fetchHtmlWithRedirects(initialUrl: String, acceptLanguage: String): String? {
        var currentUrl = initialUrl
        for (hop in 0 until 5) {
            val conn = (URL(currentUrl).openConnection() as? HttpURLConnection) ?: return null
            try {
                conn.instanceFollowRedirects = false
                conn.connectTimeout = CONNECT_TIMEOUT_MS
                conn.readTimeout = READ_TIMEOUT_MS
                conn.requestMethod = "GET"
                conn.setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                conn.setRequestProperty(
                    "Accept",
                    "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8"
                )
                conn.setRequestProperty("Accept-Language", acceptLanguage)

                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    if (location.isBlank()) return null
                    currentUrl = URL(URL(currentUrl), location).toString()
                    continue
                }
                if (code !in 200..299) return null
                return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } catch (_: Throwable) {
                return null
            } finally {
                conn.disconnect()
            }
        }
        return null
    }

    private fun parseBibleComChapterHtml(
        html: String,
        usfmBook: String,
        chapter: Int
    ): Map<Int, String> {
        if (html.isBlank()) return emptyMap()

        // 1. Prefer __NEXT_DATA__ embedded JSON (cleanest SSR payload on bible.com)
        val nextDataMatch = NEXT_DATA_REGEX.find(html)
        if (nextDataMatch != null) {
            val jsonText = nextDataMatch.groupValues[1].trim()
            val parsedFromNextData = runCatching {
                val root = JSONObject(jsonText)
                val pageProps = root.optJSONObject("props")?.optJSONObject("pageProps")
                val chapterInfo = pageProps?.optJSONObject("chapterInfo")

                val contentHtml = chapterInfo?.optString("content").orEmpty()
                val fromContentHtml = if (contentHtml.isNotBlank()) {
                    extractVersesFromUsfmHtml(contentHtml, usfmBook, chapter)
                } else {
                    emptyMap()
                }
                if (fromContentHtml.isNotEmpty()) {
                    return@runCatching fromContentHtml
                }

                val versesArray = chapterInfo?.optJSONArray("verses") ?: pageProps?.optJSONArray("verses")
                extractVersesFromJsonArray(versesArray, usfmBook, chapter)
            }.getOrNull().orEmpty()

            if (parsedFromNextData.isNotEmpty()) {
                return parsedFromNextData
            }
        }

        // 2. Fallback: parse rendered HTML ChapterContent elements directly
        return extractVersesFromUsfmHtml(html, usfmBook, chapter)
    }

    private fun extractVersesFromJsonArray(
        versesArray: JSONArray?,
        usfmBook: String,
        chapter: Int
    ): Map<Int, String> {
        if (versesArray == null || versesArray.length() == 0) return emptyMap()
        val result = linkedMapOf<Int, String>()
        val usfmPrefix = "${usfmBook.uppercase(Locale.ROOT)}.$chapter."

        for (i in 0 until versesArray.length()) {
            val obj = versesArray.optJSONObject(i) ?: continue
            val usfm = obj.optString("usfm").trim().uppercase(Locale.ROOT)
            val verseNum = obj.optInt("verseNumber", obj.optInt("number", 0)).takeIf { it > 0 }
                ?: usfm.removePrefix(usfmPrefix).takeWhile { it.isDigit() }.toIntOrNull()
                ?: continue

            val rawContent = obj.optString("content").ifBlank { obj.optString("text") }.trim()
            if (rawContent.isBlank()) continue
            val cleaned = cleanHtmlVerseFragment(rawContent, verseNum)
            if (cleaned.isNotBlank()) {
                val existing = result[verseNum]
                result[verseNum] = if (existing.isNullOrBlank()) cleaned else "$existing $cleaned"
            }
        }
        return result
    }

    private fun extractVersesFromUsfmHtml(
        html: String,
        usfmBook: String,
        chapter: Int
    ): Map<Int, String> {
        if (html.isBlank()) return emptyMap()
        val verses = linkedMapOf<Int, StringBuilder>()
        val verseRefPattern = Regex(
            """^${Regex.escape(usfmBook)}\.${chapter}\.(\d+)(?:[a-z])?$""",
            RegexOption.IGNORE_CASE
        )

        var cursor = 0
        while (cursor < html.length) {
            val match = DATA_USFM_TAG_REGEX.find(html, cursor) ?: break
            val tagName = match.groupValues[1]
            val fullTag = match.value
            val usfmAttr = match.groupValues[3]
            val contentStart = match.range.last + 1

            // Skip self-closing tags
            if (fullTag.endsWith("/>")) {
                cursor = contentStart
                continue
            }

            val verseNumbers = usfmAttr.split('+')
                .mapNotNull { token ->
                    verseRefPattern.matchEntire(token.trim())?.groupValues?.get(1)?.toIntOrNull()
                }
                .distinct()

            if (verseNumbers.isEmpty()) {
                // Chapter/book wrapper tag; continue scanning inside it
                cursor = contentStart
                continue
            }

            val balanced = extractBalancedInnerHtml(html, tagName, contentStart)
            if (balanced == null) {
                cursor = contentStart
                continue
            }

            val (innerHtml, nextCursor) = balanced
            val primaryVerse = verseNumbers.first()
            val cleaned = cleanHtmlVerseFragment(innerHtml, primaryVerse)
            if (cleaned.isNotBlank()) {
                for (vNum in verseNumbers) {
                    val sb = verses.getOrPut(vNum) { StringBuilder() }
                    if (sb.isNotEmpty()) sb.append(' ')
                    sb.append(cleaned)
                }
            }
            cursor = nextCursor
        }

        return verses.mapValues { (_, sb) ->
            sb.toString().replace(Regex("""\s+"""), " ").trim()
        }.filterValues { it.isNotBlank() }
    }

    private fun cleanHtmlVerseFragment(rawHtml: String, verseNum: Int): String {
        val withoutNotesAndLabels = stripExcludedClassElements(rawHtml)
        val normalizedBreaks = withoutNotesAndLabels
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""</(?:p|div)>""", RegexOption.IGNORE_CASE), " ")
        val decoded = HtmlCompat.fromHtml(normalizedBreaks, HtmlCompat.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace('\u00A0', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
        return decoded.replace(Regex("""^$verseNum(?:\s+|(?=[^\d\s]))"""), "").trim()
    }

    private fun stripExcludedClassElements(html: String): String {
        val out = StringBuilder(html.length)
        var cursor = 0
        while (cursor < html.length) {
            val match = EXCLUDED_INNER_TAG_REGEX.find(html, cursor) ?: break
            val tagName = match.groupValues[1]
            val fullTag = match.value
            val classAttr = match.groupValues[3]

            val shouldStrip = EXCLUDED_CLASS_TOKEN_REGEX.containsMatchIn(classAttr)
            if (!shouldStrip) {
                out.append(html, cursor, match.range.last + 1)
                cursor = match.range.last + 1
                continue
            }

            out.append(html, cursor, match.range.first)
            val contentStart = match.range.last + 1
            if (fullTag.endsWith("/>")) {
                cursor = contentStart
                continue
            }

            val balanced = extractBalancedInnerHtml(html, tagName, contentStart)
            cursor = balanced?.second ?: contentStart
        }
        if (cursor < html.length) {
            out.append(html, cursor, html.length)
        }
        return out.toString()
    }

    private fun extractBalancedInnerHtml(
        html: String,
        tagName: String,
        contentStartIndex: Int
    ): Pair<String, Int>? {
        var depth = 1
        var idx = contentStartIndex
        val lowerTag = tagName.lowercase(Locale.ROOT)

        while (idx < html.length) {
            val lt = html.indexOf('<', idx)
            if (lt < 0) return null

            if (html.startsWith("<!--", lt)) {
                val commentEnd = html.indexOf("-->", lt + 4)
                idx = if (commentEnd < 0) html.length else commentEnd + 3
                continue
            }

            val gt = html.indexOf('>', lt + 1)
            if (gt < 0) return null

            val inside = html.substring(lt + 1, gt).trim()
            if (inside.startsWith("/")) {
                val closeName = inside.drop(1).trim().takeWhile { !it.isWhitespace() && it != '>' }
                if (closeName.equals(lowerTag, ignoreCase = true)) {
                    depth--
                    if (depth == 0) {
                        return html.substring(contentStartIndex, lt) to (gt + 1)
                    }
                }
            } else if (!inside.endsWith("/")) {
                val openName = inside.takeWhile { !it.isWhitespace() && it != '>' }
                if (openName.equals(lowerTag, ignoreCase = true)) {
                    depth++
                }
            }
            idx = gt + 1
        }
        return null
    }

    private fun expandVerseNumbers(verseSpec: String): List<Int> {
        if (verseSpec.isBlank()) return emptyList()
        val numbers = linkedSetOf<Int>()
        val normalized = verseSpec
            .replace('–', '-')
            .replace('—', '-')
            .replace(" ", "")

        for (part in normalized.split(',')) {
            if (part.isBlank()) continue
            if ('-' in part) {
                val bounds = part.split('-', limit = 2)
                val start = bounds.getOrNull(0)?.toIntOrNull() ?: continue
                val end = bounds.getOrNull(1)?.toIntOrNull() ?: continue
                val lo = minOf(start, end)
                val hi = maxOf(start, end).coerceAtMost(lo + MAX_VERSES_PER_LOOKUP - 1)
                for (v in lo..hi) {
                    if (numbers.size >= MAX_VERSES_PER_LOOKUP) break
                    numbers.add(v)
                }
            } else {
                part.toIntOrNull()?.let { v ->
                    if (numbers.size < MAX_VERSES_PER_LOOKUP) numbers.add(v)
                }
            }
        }
        return numbers.toList()
    }

    private suspend fun fetchTranslationFromGemini(
        match: DetectedBibleVerseMatch,
        displayRef: String,
        translation: BibleTranslation
    ): BibleVerseFetchResult.Success? {
        val prompt =
            "Provide ONLY the exact passage text from ${translation.aiDescription} (bible.com version ${translation.versionId}) for reference: $displayRef (English canonical: ${match.canonicalEnglishRef})."

        val models = listOf(primaryAiModel, fallbackAiModel)
        for (model in models) {
            try {
                val response = withTimeout(AI_TIMEOUT_MS) {
                    model.generateContent(prompt)
                }
                val raw = response.text?.trim().orEmpty()
                if (raw.isNotBlank() && !raw.contains("INVALID_REFERENCE", ignoreCase = true)) {
                    val cleaned = raw
                        .removeSurrounding("\"")
                        .replace(Regex("""^```[^\n]*\n?"""), "")
                        .replace(Regex("""```$"""), "")
                        .trim()
                    if (cleaned.isNotBlank()) {
                        return BibleVerseFetchResult.Success(
                            reference = displayRef,
                            text = cleaned,
                            translationLabel = translation.fallbackLabel,
                            sourceUrl = bibleComUrlForMatch(match, translation)
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Try next model
            }
        }
        return null
    }

    private fun getChapterFromMemory(chapterKey: String): Map<Int, String>? =
        synchronized(lock) { chapterMemoryCache[chapterKey] }

    private fun saveChapterToMemory(chapterKey: String, verses: Map<Int, String>) {
        synchronized(lock) {
            chapterMemoryCache[chapterKey] = verses
            while (chapterMemoryCache.size > MAX_CACHED_CHAPTERS) {
                val oldestKey = chapterMemoryCache.keys.firstOrNull() ?: break
                chapterMemoryCache.remove(oldestKey)
            }
        }
    }

    private fun saveToCache(
        context: Context,
        key: String,
        value: BibleVerseFetchResult.Success
    ) {
        synchronized(lock) {
            memoryCache[key] = value
            val prefs = (context.applicationContext ?: context)
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val root = runCatching {
                val raw = prefs.getString(KEY_VERSES_MAP, null)
                if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw)
            }.getOrElse { JSONObject() }

            val item = JSONObject().apply {
                put("reference", value.reference)
                put("text", value.text)
                put("translation", value.translationLabel)
                put("sourceUrl", value.sourceUrl)
                put("cachedAt", System.currentTimeMillis())
            }
            root.put(key, item)

            while (root.length() > MAX_CACHED_VERSES) {
                val firstKey = root.keys().asSequence().firstOrNull() ?: break
                root.remove(firstKey)
            }

            prefs.edit {
                putString(KEY_VERSES_MAP, root.toString())
            }
        }
    }

    private fun cacheKey(
        canonicalEnglishRef: String,
        translation: BibleTranslation
    ): String = "${translation.versionId}|${canonicalEnglishRef.trim().lowercase(Locale.ROOT)}"

    private fun legacyCacheKey(
        canonicalEnglishRef: String,
        lang: AppLanguage,
        translation: BibleTranslation
    ): String = "${translation.versionId}|${canonicalEnglishRef.trim().lowercase(Locale.ROOT)}|${lang.code}"
}
