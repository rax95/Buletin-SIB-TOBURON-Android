package com.example.data

import java.util.Locale

data class BibleBookEntry(
    val englishName: String,
    val malayName: String,
    val usfmCode: String,
    val aliases: List<String>
)

data class DetectedBibleVerseMatch(
    val start: Int,
    val endExclusive: Int,
    val displayText: String,
    val canonicalEnglishRef: String,
    val canonicalMalayRef: String,
    val usfmBook: String = "",
    val chapter: Int = 0,
    val verseSpec: String = ""
)

object BibleVerseDetector {

    private val BIBLE_BOOKS: List<BibleBookEntry> = listOf(
        // Old Testament
        BibleBookEntry("Genesis", "Kejadian", "GEN", listOf("Genesis", "Gen", "Kejadian", "Kej")),
        BibleBookEntry("Exodus", "Keluaran", "EXO", listOf("Exodus", "Exod", "Keluaran", "Kel")),
        BibleBookEntry("Leviticus", "Imamat", "LEV", listOf("Leviticus", "Lev", "Imamat", "Im")),
        BibleBookEntry("Numbers", "Bilangan", "NUM", listOf("Numbers", "Num", "Bilangan", "Bil")),
        BibleBookEntry("Deuteronomy", "Ulangan", "DEU", listOf("Deuteronomy", "Deut", "Ulangan", "Ul")),
        BibleBookEntry("Joshua", "Yosua", "JOS", listOf("Joshua", "Josh", "Yosua", "Yos")),
        BibleBookEntry("Judges", "Hakim-hakim", "JDG", listOf("Judges", "Judg", "Hakim-hakim", "Hakim-Hakim", "Hakim", "Hak")),
        BibleBookEntry("Ruth", "Rut", "RUT", listOf("Ruth", "Rut")),
        BibleBookEntry("1 Samuel", "1 Samuel", "1SA", listOf("1 Samuel", "1 Sam", "I Samuel", "1Sam")),
        BibleBookEntry("2 Samuel", "2 Samuel", "2SA", listOf("2 Samuel", "2 Sam", "II Samuel", "2Sam")),
        BibleBookEntry("1 Kings", "1 Raja-raja", "1KI", listOf("1 Kings", "1 Kgs", "1 Raja-raja", "1 Raja-Raja", "1 Raj")),
        BibleBookEntry("2 Kings", "2 Raja-raja", "2KI", listOf("2 Kings", "2 Kgs", "2 Raja-raja", "2 Raja-Raja", "2 Raj")),
        BibleBookEntry("1 Chronicles", "1 Tawarikh", "1CH", listOf("1 Chronicles", "1 Chron", "1 Chr", "1 Tawarikh", "1 Taw")),
        BibleBookEntry("2 Chronicles", "2 Tawarikh", "2CH", listOf("2 Chronicles", "2 Chron", "2 Chr", "2 Tawarikh", "2 Taw")),
        BibleBookEntry("Ezra", "Ezra", "EZR", listOf("Ezra", "Ezr")),
        BibleBookEntry("Nehemiah", "Nehemia", "NEH", listOf("Nehemiah", "Neh", "Nehemia")),
        BibleBookEntry("Esther", "Ester", "EST", listOf("Esther", "Est", "Ester")),
        BibleBookEntry("Job", "Ayub", "JOB", listOf("Job", "Ayub", "Ayb")),
        BibleBookEntry("Psalms", "Mazmur", "PSA", listOf("Psalms", "Psalm", "Psa", "Ps", "Mazmur", "Mzm")),
        BibleBookEntry("Proverbs", "Amsal", "PRO", listOf("Proverbs", "Prov", "Pro", "Amsal", "Ams")),
        BibleBookEntry("Ecclesiastes", "Pengkhotbah", "ECC", listOf("Ecclesiastes", "Eccl", "Ecc", "Pengkhotbah", "Pengkhutbah", "Pkh")),
        BibleBookEntry("Song of Solomon", "Kidung Agung", "SNG", listOf("Song of Solomon", "Song of Songs", "Song", "Kidung Agung", "Kid")),
        BibleBookEntry("Isaiah", "Yesaya", "ISA", listOf("Isaiah", "Isa", "Yesaya", "Yes")),
        BibleBookEntry("Jeremiah", "Yeremia", "JER", listOf("Jeremiah", "Jer", "Yeremia", "Yer")),
        BibleBookEntry("Lamentations", "Ratapan", "LAM", listOf("Lamentations", "Lam", "Ratapan", "Rat")),
        BibleBookEntry("Ezekiel", "Yehezkiel", "EZK", listOf("Ezekiel", "Ezek", "Yehezkiel", "Yeh")),
        BibleBookEntry("Daniel", "Daniel", "DAN", listOf("Daniel", "Dan")),
        BibleBookEntry("Hosea", "Hosea", "HOS", listOf("Hosea", "Hos")),
        BibleBookEntry("Joel", "Yoel", "JOL", listOf("Joel", "Yoel", "Yl")),
        BibleBookEntry("Amos", "Amos", "AMO", listOf("Amos")),
        BibleBookEntry("Obadiah", "Obaja", "OBA", listOf("Obadiah", "Obad", "Obaja")),
        BibleBookEntry("Jonah", "Yunus", "JON", listOf("Jonah", "Jon", "Yunus", "Yun")),
        BibleBookEntry("Micah", "Mikha", "MIC", listOf("Micah", "Mic", "Mikha")),
        BibleBookEntry("Nahum", "Nahum", "NAM", listOf("Nahum", "Nah")),
        BibleBookEntry("Habakkuk", "Habakuk", "HAB", listOf("Habakkuk", "Hab", "Habakuk")),
        BibleBookEntry("Zephaniah", "Zefanya", "ZEP", listOf("Zephaniah", "Zeph", "Zefanya", "Zef")),
        BibleBookEntry("Haggai", "Hagai", "HAG", listOf("Haggai", "Hag", "Hagai")),
        BibleBookEntry("Zechariah", "Zakharia", "ZEC", listOf("Zechariah", "Zech", "Zakharia", "Zak")),
        BibleBookEntry("Malachi", "Maleakhi", "MAL", listOf("Malachi", "Mal", "Maleakhi")),

        // New Testament
        BibleBookEntry("Matthew", "Matius", "MAT", listOf("Matthew", "Matt", "Matius", "Mat")),
        BibleBookEntry("Mark", "Markus", "MRK", listOf("Mark", "Markus", "Mrk")),
        BibleBookEntry("Luke", "Lukas", "LUK", listOf("Luke", "Luk", "Lukas")),
        BibleBookEntry("John", "Yohanes", "JHN", listOf("John", "Yohanes", "Yoh")),
        BibleBookEntry("Acts", "Kisah Para Rasul", "ACT", listOf("Acts", "Kisah Para Rasul", "Kisah Rasul-rasul", "Kisah Rasul", "Kis")),
        BibleBookEntry("Romans", "Roma", "ROM", listOf("Romans", "Rom", "Roma", "Rm")),
        BibleBookEntry("1 Corinthians", "1 Korintus", "1CO", listOf("1 Corinthians", "1 Cor", "1 Korintus", "1 Kor", "1Kor")),
        BibleBookEntry("2 Corinthians", "2 Korintus", "2CO", listOf("2 Corinthians", "2 Cor", "2 Korintus", "2 Kor", "2Kor")),
        BibleBookEntry("Galatians", "Galatia", "GAL", listOf("Galatians", "Gal", "Galatia")),
        BibleBookEntry("Ephesians", "Efesus", "EPH", listOf("Ephesians", "Eph", "Efesus", "Ef")),
        BibleBookEntry("Philippians", "Filipi", "PHP", listOf("Philippians", "Phil", "Filipi", "Flp")),
        BibleBookEntry("Colossians", "Kolose", "COL", listOf("Colossians", "Col", "Kolose", "Kol")),
        BibleBookEntry("1 Thessalonians", "1 Tesalonika", "1TH", listOf("1 Thessalonians", "1 Thess", "1 Thes", "1 Tesalonika", "1 Tes")),
        BibleBookEntry("2 Thessalonians", "2 Tesalonika", "2TH", listOf("2 Thessalonians", "2 Thess", "2 Thes", "2 Tesalonika", "2 Tes")),
        BibleBookEntry("1 Timothy", "1 Timotius", "1TI", listOf("1 Timothy", "1 Tim", "1 Timotius")),
        BibleBookEntry("2 Timothy", "2 Timotius", "2TI", listOf("2 Timothy", "2 Tim", "2 Timotius")),
        BibleBookEntry("Titus", "Titus", "TIT", listOf("Titus", "Tit")),
        BibleBookEntry("Philemon", "Filemon", "PHM", listOf("Philemon", "Phlm", "Filemon", "Flm")),
        BibleBookEntry("Hebrews", "Ibrani", "HEB", listOf("Hebrews", "Heb", "Ibrani", "Ibr")),
        BibleBookEntry("James", "Yakobus", "JAS", listOf("James", "Jas", "Yakobus", "Yak")),
        BibleBookEntry("1 Peter", "1 Petrus", "1PE", listOf("1 Peter", "1 Pet", "1 Petrus", "1 Ptr")),
        BibleBookEntry("2 Peter", "2 Petrus", "2PE", listOf("2 Peter", "2 Pet", "2 Petrus", "2 Ptr")),
        BibleBookEntry("1 John", "1 Yohanes", "1JN", listOf("1 John", "1 Jn", "1 Yohanes", "1 Yoh")),
        BibleBookEntry("2 John", "2 Yohanes", "2JN", listOf("2 John", "2 Jn", "2 Yohanes", "2 Yoh")),
        BibleBookEntry("3 John", "3 Yohanes", "3JN", listOf("3 John", "3 Jn", "3 Yohanes", "3 Yoh")),
        BibleBookEntry("Jude", "Yudas", "JUD", listOf("Jude", "Yudas", "Yud")),
        BibleBookEntry("Revelation", "Wahyu", "REV", listOf("Revelation", "Revelations", "Rev", "Wahyu", "Why"))
    )

    private val ALIAS_TO_BOOK: Map<String, BibleBookEntry> = buildMap {
        BIBLE_BOOKS.forEach { entry ->
            entry.aliases.forEach { alias ->
                put(alias.lowercase(Locale.ROOT), entry)
            }
        }
    }

    private val BOOK_ALTERNATION: String = ALIAS_TO_BOOK.keys
        .sortedByDescending { it.length }
        .joinToString("|") { Regex.escape(it) }

    // Verse list pattern like "16", "16-18", "1–2, 33–37", "1, 6, 13"
    // Prevents comma items from swallowing the chapter number of a subsequent "ch:verse" (e.g. "8:12, 10:17").
    private const val VERSE_SPAN_PATTERN =
        """\d{1,3}(?!\d)(?:\s*[-–—]\s*\d{1,3}(?!\d)(?!\s*:\s*\d))?(?:\s*,\s*\d{1,3}(?!\d)(?!\s*:\s*\d)(?:\s*[-–—]\s*\d{1,3}(?!\d)(?!\s*:\s*\d))?)*"""

    // Full Book Chapter:Verse (e.g., "Imamat 19:34", "1 Samuel 1:13", "John 3:16-18")
    private val EXPLICIT_VERSE_REGEX = Regex(
        """(?<![A-Za-z0-9])($BOOK_ALTERNATION)\.?\s+(\d{1,3})\s*:\s*($VERSE_SPAN_PATTERN)(?!\d)(?!\s*(?:AM|PM|PG|PTG|MLM|GMT|WIB|WITA|WIT)\b)""",
        RegexOption.IGNORE_CASE
    )

    // Book + Chapter context (e.g., "Dalam Keluaran 17, kuasa Tuhan...", "Yohanes fasal 14")
    private val BOOK_CHAPTER_CONTEXT_REGEX = Regex(
        """(?<![A-Za-z0-9])($BOOK_ALTERNATION)\.?\s+(?:(?:pasal|fasal|chapter|ch\.?)\s+)?(\d{1,3})(?!\d)(?!\s*:\s*\d)""",
        RegexOption.IGNORE_CASE
    )

    // Book immediately preceding a parenthesized/bracketed chapter:verse group (e.g., "Yeremia (8:12; baca 10:17)")
    private val BOOK_BEFORE_PAREN_REGEX = Regex(
        """(?<![A-Za-z0-9])($BOOK_ALTERNATION)\.?\s*(?=[\(\[]\s*(?:(?:baca|lihat|bnd\.?|bandingkan|read|see|cf\.?|pasal|fasal|chapter|ch\.?|juga|also)\s+)*\d{1,3}\s*:\s*\d)""",
        RegexOption.IGNORE_CASE
    )

    // Explicit Scripture book phrase (e.g., "kitab Yeremia", "surat Ibrani", "book of Jeremiah")
    private val TITLE_BOOK_CONTEXT_REGEX = Regex(
        """(?<![A-Za-z0-9])(?:kitab|buku|surat|injil|book\s+of)\s+($BOOK_ALTERNATION)\b""",
        RegexOption.IGNORE_CASE
    )

    // Parenthesized/bracketed scripture citation container (e.g., "(14:21)", "[14:21]", "(8:12; baca 10:17)", "(baca 8:1, 6, 13)")
    private val PAREN_GROUP_REGEX = Regex(
        """[\(\[]([^()\[\]\n]{3,160})[\)\]]"""
    )

    // Allowed prose connectors inside parenthesized scripture groups
    private val ALLOWED_PAREN_PREFIX_REGEX = Regex(
        """^(?:[\s;,.:]|(?:baca|lihat|bnd\.?|bandingkan|read|see|cf\.?|dan|and|atau|or|pasal|fasal|chapter|ch\.?|juga|also)\b|(?:ayat|verses?)\s+$VERSE_SPAN_PATTERN)*$""",
        RegexOption.IGNORE_CASE
    )

    // Chapter:Verse entry inside a parenthesized/bracketed group
    private val CHAPTER_VERSE_IN_GROUP_REGEX = Regex(
        """(?<![A-Za-z0-9:])(\d{1,3})\s*:\s*($VERSE_SPAN_PATTERN)(?!\d)(?!\s*(?:AM|PM|PG|PTG|MLM|GMT|WIB|WITA|WIT|pagi|petang|malam|tengah\s+hari|a\.m\.|p\.m\.)\b)""",
        RegexOption.IGNORE_CASE
    )

    // Contextual "ayat 9, 11" / "ayat 26" / "verse 9-11" when preceded by Book + Chapter context
    private val CONTEXT_AYAT_REGEX = Regex(
        """(?<![A-Za-z0-9])(?:ayat|verses?)\s+($VERSE_SPAN_PATTERN)(?!\d)\b""",
        RegexOption.IGNORE_CASE
    )

    fun extractDetectedBibleVerses(
        text: String,
        bibleContextHint: String? = null,
        excludedRanges: List<IntRange> = emptyList()
    ): List<DetectedBibleVerseMatch> {
        if (text.isBlank()) return emptyList()

        val matches = mutableListOf<DetectedBibleVerseMatch>()
        val usedRanges = excludedRanges.toMutableList()

        fun overlapsExcluded(start: Int, endExclusive: Int): Boolean {
            val candidateRange = start until endExclusive
            return usedRanges.any { existing ->
                candidateRange.first <= existing.last && existing.first <= candidateRange.last
            }
        }

        // Seed initial book/chapter context from preceding paragraphs if supplied
        var contextBook: BibleBookEntry? = null
        var contextChapter: Int? = null
        if (!bibleContextHint.isNullOrBlank()) {
            val seeded = resolveLatestBookAndChapter(bibleContextHint)
            contextBook = seeded.first
            contextChapter = seeded.second
        }

        // 1. Collect explicit Book Chapter:Verse matches
        EXPLICIT_VERSE_REGEX.findAll(text).forEach { m ->
            val start = m.range.first
            val endExclusive = m.range.last + 1
            if (overlapsExcluded(start, endExclusive)) return@forEach

            val rawBook = m.groupValues[1].lowercase(Locale.ROOT)
            val book = ALIAS_TO_BOOK[rawBook] ?: return@forEach
            val chapter = m.groupValues[2].toIntOrNull()?.takeIf { it in 1..150 } ?: return@forEach
            val rawVerseSpec = normalizeVerseSpec(m.groupValues[3])
            val displayText = text.substring(start, endExclusive).trim()

            matches.add(
                DetectedBibleVerseMatch(
                    start = start,
                    endExclusive = endExclusive,
                    displayText = displayText,
                    canonicalEnglishRef = "${book.englishName} $chapter:${rawVerseSpec.englishSpec}",
                    canonicalMalayRef = "${book.malayName} $chapter:${rawVerseSpec.displaySpec}",
                    usfmBook = book.usfmCode,
                    chapter = chapter,
                    verseSpec = rawVerseSpec.englishSpec
                )
            )
            usedRanges.add(start until endExclusive)
        }

        // 2. Scan book/chapter context transitions in `text` to resolve "(14:21)", "(8:12; baca 10:17)", and "ayat 9, 11"
        val explicitContextRanges = mutableListOf<IntRange>()
        val explicitEvents = buildList {
            EXPLICIT_VERSE_REGEX.findAll(text).forEach { m ->
                val book = ALIAS_TO_BOOK[m.groupValues[1].lowercase(Locale.ROOT)]
                val ch = m.groupValues[2].toIntOrNull()?.takeIf { it in 1..150 }
                if (book != null && ch != null) {
                    explicitContextRanges.add(m.range)
                    add(ContextEvent(m.range.first, book, ch))
                }
            }
        }
        val contextEvents = buildList {
            addAll(explicitEvents)
            BOOK_CHAPTER_CONTEXT_REGEX.findAll(text).forEach { m ->
                val overlapsExplicit = explicitContextRanges.any { existing ->
                    m.range.first <= existing.last && existing.first <= m.range.last
                }
                if (overlapsExplicit) return@forEach
                val book = ALIAS_TO_BOOK[m.groupValues[1].lowercase(Locale.ROOT)]
                val ch = m.groupValues[2].toIntOrNull()?.takeIf { it in 1..150 }
                if (book != null && ch != null) {
                    add(ContextEvent(m.range.first, book, ch))
                }
            }
            BOOK_BEFORE_PAREN_REGEX.findAll(text).forEach { m ->
                val overlapsExplicit = explicitContextRanges.any { existing ->
                    m.range.first <= existing.last && existing.first <= m.range.last
                }
                if (overlapsExplicit) return@forEach
                val book = ALIAS_TO_BOOK[m.groupValues[1].lowercase(Locale.ROOT)]
                if (book != null) {
                    add(ContextEvent(m.range.first, book, null))
                }
            }
            TITLE_BOOK_CONTEXT_REGEX.findAll(text).forEach { m ->
                val overlapsExplicit = explicitContextRanges.any { existing ->
                    m.range.first <= existing.last && existing.first <= m.range.last
                }
                if (overlapsExplicit) return@forEach
                val book = ALIAS_TO_BOOK[m.groupValues[1].lowercase(Locale.ROOT)]
                if (book != null) {
                    add(ContextEvent(m.range.first, book, null))
                }
            }
        }.sortedBy { it.offset }

        // Gather contextual (ch:verse) and "ayat X" candidates and evaluate in positional order
        data class ContextualCandidate(
            val start: Int,
            val endExclusive: Int,
            val isChapterVerse: Boolean,
            val chapter: Int?,
            val verseSpecRaw: String
        )

        val candidates = mutableListOf<ContextualCandidate>()
        extractParenthesizedChapterVerseMatches(text, explicitContextRanges).forEach { item ->
            if (!overlapsExcluded(item.start, item.endExclusive)) {
                candidates.add(
                    ContextualCandidate(
                        start = item.start,
                        endExclusive = item.endExclusive,
                        isChapterVerse = true,
                        chapter = item.chapter,
                        verseSpecRaw = item.verseSpecRaw
                    )
                )
            }
        }
        CONTEXT_AYAT_REGEX.findAll(text).forEach { m ->
            val start = m.range.first
            val endExclusive = m.range.last + 1
            if (!overlapsExcluded(start, endExclusive)) {
                candidates.add(
                    ContextualCandidate(
                        start = start,
                        endExclusive = endExclusive,
                        isChapterVerse = false,
                        chapter = null,
                        verseSpecRaw = m.groupValues[1]
                    )
                )
            }
        }
        candidates.sortBy { it.start }

        var eventCursor = 0
        for (candidate in candidates) {
            while (eventCursor < contextEvents.size && contextEvents[eventCursor].offset < candidate.start) {
                val ev = contextEvents[eventCursor]
                if (ev.chapter != null) {
                    contextBook = ev.book
                    contextChapter = ev.chapter
                } else {
                    if (contextBook != ev.book) {
                        contextChapter = null
                    }
                    contextBook = ev.book
                }
                eventCursor++
            }
            val activeBook = contextBook ?: continue
            val resolvedChapter = if (candidate.isChapterVerse) {
                candidate.chapter?.also { contextChapter = it } ?: continue
            } else {
                contextChapter ?: continue
            }

            if (overlapsExcluded(candidate.start, candidate.endExclusive)) continue
            val verseSpec = normalizeVerseSpec(candidate.verseSpecRaw)
            val displayText = text.substring(candidate.start, candidate.endExclusive).trim()
            matches.add(
                DetectedBibleVerseMatch(
                    start = candidate.start,
                    endExclusive = candidate.endExclusive,
                    displayText = displayText,
                    canonicalEnglishRef = "${activeBook.englishName} $resolvedChapter:${verseSpec.englishSpec}",
                    canonicalMalayRef = "${activeBook.malayName} $resolvedChapter:${verseSpec.displaySpec}",
                    usfmBook = activeBook.usfmCode,
                    chapter = resolvedChapter,
                    verseSpec = verseSpec.englishSpec
                )
            )
            usedRanges.add(candidate.start until candidate.endExclusive)
        }

        return matches.sortedBy { it.start }
    }

    private data class ParenChapterVerseMatch(
        val start: Int,
        val endExclusive: Int,
        val chapter: Int,
        val verseSpecRaw: String
    )

    private fun extractParenthesizedChapterVerseMatches(
        text: String,
        explicitRanges: List<IntRange> = emptyList()
    ): List<ParenChapterVerseMatch> {
        val result = mutableListOf<ParenChapterVerseMatch>()
        PAREN_GROUP_REGEX.findAll(text).forEach { groupMatch ->
            val innerGroup = groupMatch.groups[1] ?: return@forEach
            val innerText = innerGroup.value
            val innerStart = innerGroup.range.first
            var prevLocalEnd = 0
            for (cvMatch in CHAPTER_VERSE_IN_GROUP_REGEX.findAll(innerText)) {
                val globalStart = innerStart + cvMatch.range.first
                val globalEnd = innerStart + cvMatch.range.last + 1
                val overlappingExplicit = explicitRanges.firstOrNull { existing ->
                    globalStart <= existing.last && existing.first <= globalEnd - 1
                }
                if (overlappingExplicit != null) {
                    val explicitLocalEnd = (overlappingExplicit.last + 1 - innerStart)
                        .coerceIn(prevLocalEnd, innerText.length)
                    prevLocalEnd = maxOf(prevLocalEnd, explicitLocalEnd)
                    continue
                }
                val prefix = innerText.substring(prevLocalEnd, cvMatch.range.first)
                if (!ALLOWED_PAREN_PREFIX_REGEX.matches(prefix)) {
                    break
                }
                val ch = cvMatch.groupValues[1].toIntOrNull()?.takeIf { it in 1..150 } ?: break
                result.add(
                    ParenChapterVerseMatch(
                        start = globalStart,
                        endExclusive = globalEnd,
                        chapter = ch,
                        verseSpecRaw = cvMatch.groupValues[2]
                    )
                )
                prevLocalEnd = cvMatch.range.last + 1
            }
        }
        return result
    }

    private data class ContextEvent(
        val offset: Int,
        val book: BibleBookEntry,
        val chapter: Int?
    )

    private fun resolveLatestBookAndChapter(text: String): Pair<BibleBookEntry?, Int?> {
        val explicitRanges = mutableListOf<IntRange>()
        val events = mutableListOf<ContextEvent>()

        EXPLICIT_VERSE_REGEX.findAll(text).forEach { m ->
            val book = ALIAS_TO_BOOK[m.groupValues[1].lowercase(Locale.ROOT)] ?: return@forEach
            val ch = m.groupValues[2].toIntOrNull()?.takeIf { it in 1..150 } ?: return@forEach
            explicitRanges.add(m.range)
            events.add(ContextEvent(m.range.first, book, ch))
        }
        BOOK_CHAPTER_CONTEXT_REGEX.findAll(text).forEach { m ->
            val overlapsExplicit = explicitRanges.any { existing ->
                m.range.first <= existing.last && existing.first <= m.range.last
            }
            if (overlapsExplicit) return@forEach
            val book = ALIAS_TO_BOOK[m.groupValues[1].lowercase(Locale.ROOT)] ?: return@forEach
            val ch = m.groupValues[2].toIntOrNull()?.takeIf { it in 1..150 } ?: return@forEach
            events.add(ContextEvent(m.range.first, book, ch))
        }
        BOOK_BEFORE_PAREN_REGEX.findAll(text).forEach { m ->
            val overlapsExplicit = explicitRanges.any { existing ->
                m.range.first <= existing.last && existing.first <= m.range.last
            }
            if (overlapsExplicit) return@forEach
            val book = ALIAS_TO_BOOK[m.groupValues[1].lowercase(Locale.ROOT)] ?: return@forEach
            events.add(ContextEvent(m.range.first, book, null))
        }
        TITLE_BOOK_CONTEXT_REGEX.findAll(text).forEach { m ->
            val overlapsExplicit = explicitRanges.any { existing ->
                m.range.first <= existing.last && existing.first <= m.range.last
            }
            if (overlapsExplicit) return@forEach
            val book = ALIAS_TO_BOOK[m.groupValues[1].lowercase(Locale.ROOT)] ?: return@forEach
            events.add(ContextEvent(m.range.first, book, null))
        }
        events.sortBy { it.offset }

        val chapterOverrides = extractParenthesizedChapterVerseMatches(text, explicitRanges)
            .filter { item ->
                explicitRanges.none { existing ->
                    item.start <= existing.last && existing.first <= item.endExclusive - 1
                }
            }
            .map { it.start to it.chapter }
            .sortedBy { it.first }

        var latestBook: BibleBookEntry? = null
        var latestChapter: Int? = null
        var eventIdx = 0
        for ((offset, ch) in chapterOverrides) {
            while (eventIdx < events.size && events[eventIdx].offset < offset) {
                val ev = events[eventIdx]
                if (ev.chapter != null) {
                    latestBook = ev.book
                    latestChapter = ev.chapter
                } else {
                    if (latestBook != ev.book) {
                        latestChapter = null
                    }
                    latestBook = ev.book
                }
                eventIdx++
            }
            if (latestBook != null) {
                latestChapter = ch
            }
        }
        while (eventIdx < events.size) {
            val ev = events[eventIdx]
            if (ev.chapter != null) {
                latestBook = ev.book
                latestChapter = ev.chapter
            } else {
                if (latestBook != ev.book) {
                    latestChapter = null
                }
                latestBook = ev.book
            }
            eventIdx++
        }
        return latestBook to latestChapter
    }

    private data class NormalizedVerseSpec(
        val englishSpec: String,
        val displaySpec: String
    )

    private fun normalizeVerseSpec(raw: String): NormalizedVerseSpec {
        val compactDisplay = raw
            .replace(Regex("""\s*([-–—])\s*"""), "$1")
            .replace(Regex("""\s*,\s*"""), ", ")
            .trim()
        val englishApi = compactDisplay
            .replace('–', '-')
            .replace('—', '-')
            .replace(", ", ",")
        return NormalizedVerseSpec(
            englishSpec = englishApi,
            displaySpec = compactDisplay
        )
    }
}
