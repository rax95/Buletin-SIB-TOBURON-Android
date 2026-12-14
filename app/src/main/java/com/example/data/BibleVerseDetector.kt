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
        BibleBookEntry("Exodus", "Keluaran", "EXO", listOf("Exodus", "Exod", "Ex", "Keluaran", "Kel")),
        BibleBookEntry("Leviticus", "Imamat", "LEV", listOf("Leviticus", "Lev", "Imamat", "Im")),
        BibleBookEntry("Numbers", "Bilangan", "NUM", listOf("Numbers", "Num", "Bilangan", "Bil")),
        BibleBookEntry("Deuteronomy", "Ulangan", "DEU", listOf("Deuteronomy", "Deut", "Deu", "Ulangan", "Ul")),
        BibleBookEntry("Joshua", "Yosua", "JOS", listOf("Joshua", "Josh", "Yosua", "Yos")),
        BibleBookEntry("Judges", "Hakim-hakim", "JDG", listOf("Judges", "Judg", "Jdg", "Hakim-hakim", "Hakim-Hakim", "Hakim", "Hak")),
        BibleBookEntry("Ruth", "Rut", "RUT", listOf("Ruth", "Rut")),
        BibleBookEntry("1 Samuel", "1 Samuel", "1SA", listOf("1 Samuel", "1 Sam", "I Samuel", "I Sam", "1Sam", "1Sm")),
        BibleBookEntry("2 Samuel", "2 Samuel", "2SA", listOf("2 Samuel", "2 Sam", "II Samuel", "II Sam", "2Sam", "2Sm")),
        BibleBookEntry("1 Kings", "1 Raja-raja", "1KI", listOf("1 Kings", "1 Kgs", "1 Ki", "I Kings", "I Kgs", "1 Raja-raja", "1 Raja-Raja", "1 Raja", "1 Raj", "1Raj")),
        BibleBookEntry("2 Kings", "2 Raja-raja", "2KI", listOf("2 Kings", "2 Kgs", "2 Ki", "II Kings", "II Kgs", "2 Raja-raja", "2 Raja-Raja", "2 Raja", "2 Raj", "2Raj")),
        BibleBookEntry("1 Chronicles", "1 Tawarikh", "1CH", listOf("1 Chronicles", "1 Chron", "1 Chr", "I Chronicles", "I Chron", "1 Tawarikh", "1 Taw", "1Taw")),
        BibleBookEntry("2 Chronicles", "2 Tawarikh", "2CH", listOf("2 Chronicles", "2 Chron", "2 Chr", "II Chronicles", "II Chron", "2 Tawarikh", "2 Taw", "2Taw")),
        BibleBookEntry("Ezra", "Ezra", "EZR", listOf("Ezra", "Ezr")),
        BibleBookEntry("Nehemiah", "Nehemia", "NEH", listOf("Nehemiah", "Neh", "Nehemia")),
        BibleBookEntry("Esther", "Ester", "EST", listOf("Esther", "Est", "Ester")),
        BibleBookEntry("Job", "Ayub", "JOB", listOf("Job", "Ayub", "Ayb")),
        BibleBookEntry("Psalms", "Mazmur", "PSA", listOf("Psalms", "Psalm", "Psa", "Ps", "Mazmur", "Mzm", "Maz", "Mz")),
        BibleBookEntry("Proverbs", "Amsal", "PRO", listOf("Proverbs", "Prov", "Pro", "Prv", "Amsal", "Ams")),
        BibleBookEntry("Ecclesiastes", "Pengkhotbah", "ECC", listOf("Ecclesiastes", "Eccl", "Ecc", "Pengkhotbah", "Pengkhutbah", "Pengk", "Pkh")),
        BibleBookEntry("Song of Solomon", "Kidung Agung", "SNG", listOf("Song of Solomon", "Song of Songs", "Song", "Kidung Agung", "Kidung", "Kid")),
        BibleBookEntry("Isaiah", "Yesaya", "ISA", listOf("Isaiah", "Isa", "Yesaya", "Yes")),
        BibleBookEntry("Jeremiah", "Yeremia", "JER", listOf("Jeremiah", "Jer", "Yeremia", "Yer")),
        BibleBookEntry("Lamentations", "Ratapan", "LAM", listOf("Lamentations", "Lam", "Ratapan", "Rat")),
        BibleBookEntry("Ezekiel", "Yehezkiel", "EZK", listOf("Ezekiel", "Ezek", "Ezk", "Yehezkiel", "Yeh")),
        BibleBookEntry("Daniel", "Daniel", "DAN", listOf("Daniel", "Dan")),
        BibleBookEntry("Hosea", "Hosea", "HOS", listOf("Hosea", "Hos")),
        BibleBookEntry("Joel", "Yoel", "JOL", listOf("Joel", "Yoel", "Yl")),
        BibleBookEntry("Amos", "Amos", "AMO", listOf("Amos")),
        BibleBookEntry("Obadiah", "Obaja", "OBA", listOf("Obadiah", "Obad", "Obaja")),
        BibleBookEntry("Jonah", "Yunus", "JON", listOf("Jonah", "Jon", "Yunus", "Yun")),
        BibleBookEntry("Micah", "Mikha", "MIC", listOf("Micah", "Mic", "Mikha", "Mik")),
        BibleBookEntry("Nahum", "Nahum", "NAM", listOf("Nahum", "Nah")),
        BibleBookEntry("Habakkuk", "Habakuk", "HAB", listOf("Habakkuk", "Hab", "Habakuk")),
        BibleBookEntry("Zephaniah", "Zefanya", "ZEP", listOf("Zephaniah", "Zeph", "Zep", "Zefanya", "Zef")),
        BibleBookEntry("Haggai", "Hagai", "HAG", listOf("Haggai", "Hag", "Hagai")),
        BibleBookEntry("Zechariah", "Zakharia", "ZEC", listOf("Zechariah", "Zech", "Zec", "Zakharia", "Zak")),
        BibleBookEntry("Malachi", "Maleakhi", "MAL", listOf("Malachi", "Mal", "Maleakhi")),

        // New Testament
        BibleBookEntry("Matthew", "Matius", "MAT", listOf("Matthew", "Matt", "Mt", "Matius", "Mat")),
        BibleBookEntry("Mark", "Markus", "MRK", listOf("Mark", "Mrk", "Mk", "Markus")),
        BibleBookEntry("Luke", "Lukas", "LUK", listOf("Luke", "Luk", "Lk", "Lukas")),
        BibleBookEntry("John", "Yohanes", "JHN", listOf("John", "Jhn", "Joh", "Jn", "Yohanes", "Yoh")),
        BibleBookEntry("Acts", "Kisah Para Rasul", "ACT", listOf("Acts", "Act", "Kisah Para Rasul", "Kisah Rasul-rasul", "Kisah Rasul", "Kis", "KPR")),
        BibleBookEntry("Romans", "Roma", "ROM", listOf("Romans", "Rom", "Roma", "Rm")),
        BibleBookEntry("1 Corinthians", "1 Korintus", "1CO", listOf("1 Corinthians", "1 Cor", "1 Co", "I Corinthians", "I Cor", "1 Korintus", "1 Kor", "1Kor", "I Kor")),
        BibleBookEntry("2 Corinthians", "2 Korintus", "2CO", listOf("2 Corinthians", "2 Cor", "2 Co", "II Corinthians", "II Cor", "2 Korintus", "2 Kor", "2Kor", "II Kor")),
        BibleBookEntry("Galatians", "Galatia", "GAL", listOf("Galatians", "Gal", "Galatia")),
        BibleBookEntry("Ephesians", "Efesus", "EPH", listOf("Ephesians", "Eph", "Efesus", "Efe", "Ef")),
        BibleBookEntry("Philippians", "Filipi", "PHP", listOf("Philippians", "Phil", "Php", "Filipi", "Flp", "Fil")),
        BibleBookEntry("Colossians", "Kolose", "COL", listOf("Colossians", "Col", "Kolose", "Kol")),
        BibleBookEntry("1 Thessalonians", "1 Tesalonika", "1TH", listOf("1 Thessalonians", "1 Thess", "1 Thes", "I Thessalonians", "I Thess", "1 Tesalonika", "1 Tes", "1Tes", "I Tes")),
        BibleBookEntry("2 Thessalonians", "2 Tesalonika", "2TH", listOf("2 Thessalonians", "2 Thess", "2 Thes", "II Thessalonians", "II Thess", "2 Tesalonika", "2 Tes", "2Tes", "II Tes")),
        BibleBookEntry("1 Timothy", "1 Timotius", "1TI", listOf("1 Timothy", "1 Tim", "I Timothy", "I Tim", "1 Timotius", "1Tim", "I Tim")),
        BibleBookEntry("2 Timothy", "2 Timotius", "2TI", listOf("2 Timothy", "2 Tim", "II Timothy", "II Tim", "2 Timotius", "2Tim", "II Tim")),
        BibleBookEntry("Titus", "Titus", "TIT", listOf("Titus", "Tit")),
        BibleBookEntry("Philemon", "Filemon", "PHM", listOf("Philemon", "Phlm", "Phm", "Filemon", "Flm")),
        BibleBookEntry("Hebrews", "Ibrani", "HEB", listOf("Hebrews", "Heb", "Ibrani", "Ibr")),
        BibleBookEntry("James", "Yakobus", "JAS", listOf("James", "Jas", "Yakobus", "Yak")),
        BibleBookEntry("1 Peter", "1 Petrus", "1PE", listOf("1 Peter", "1 Pet", "I Peter", "I Pet", "1 Petrus", "1 Ptr", "1Ptr", "1Pet", "I Ptr")),
        BibleBookEntry("2 Peter", "2 Petrus", "2PE", listOf("2 Peter", "2 Pet", "II Peter", "II Pet", "2 Petrus", "2 Ptr", "2Ptr", "2Pet", "II Ptr")),
        BibleBookEntry("1 John", "1 Yohanes", "1JN", listOf("1 John", "1 Jn", "1 Joh", "I John", "I Jn", "1 Yohanes", "1 Yoh", "1Yoh", "1Jn", "1Joh", "I Yoh")),
        BibleBookEntry("2 John", "2 Yohanes", "2JN", listOf("2 John", "2 Jn", "2 Joh", "II John", "II Jn", "2 Yohanes", "2 Yoh", "2Yoh", "2Jn", "2Joh", "II Yoh")),
        BibleBookEntry("3 John", "3 Yohanes", "3JN", listOf("3 John", "3 Jn", "3 Joh", "III John", "III Jn", "3 Yohanes", "3 Yoh", "3Yoh", "3Jn", "3Joh", "III Yoh")),
        BibleBookEntry("Jude", "Yudas", "JUD", listOf("Jude", "Jud", "Yudas", "Yud")),
        BibleBookEntry("Revelation", "Wahyu", "REV", listOf("Revelation", "Revelations", "Rev", "Wahyu", "Wah", "Why"))
    )

    private val SINGLE_CHAPTER_MAX_VERSES: Map<String, Int> = mapOf(
        "OBA" to 21,
        "PHM" to 25,
        "2JN" to 13,
        "3JN" to 15,
        "JUD" to 25
    )

    // Short aliases that collide with common Malay/English words when lowercase (e.g. Malay "dan" = "and")
    private val CASE_SENSITIVE_SHORT_ALIASES = setOf("dan", "song", "job", "act")

    private val ALIAS_TO_BOOK: Map<String, BibleBookEntry> = buildMap {
        BIBLE_BOOKS.forEach { entry ->
            entry.aliases.forEach { alias ->
                put(alias.lowercase(Locale.ROOT), entry)
            }
        }
    }

    private fun resolveBookFromAlias(rawAlias: String): BibleBookEntry? {
        val trimmed = rawAlias.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower in CASE_SENSITIVE_SHORT_ALIASES && trimmed.firstOrNull()?.isUpperCase() != true) {
            return null
        }
        return ALIAS_TO_BOOK[lower]
    }

    private val BOOK_ALTERNATION: String = ALIAS_TO_BOOK.keys
        .sortedByDescending { it.length }
        .joinToString("|") { Regex.escape(it) }

    // Verse list pattern like "16", "16a-17b", "1–2, 33–37", "1, 6, 13", "16 dan 17"
    // Prevents comma/conjunction items from swallowing the chapter number of a subsequent "ch:verse" (e.g. "8:12, 10:17").
    private const val VERSE_ITEM = """\d{1,3}[a-cA-C]?(?!\d)"""
    private const val NON_UNIT_AHEAD =
        """(?!\s*(?:orang|tahun|hari|kali|minggu|bulan|murid|rasul|perkara|hal|bab|pasal|fasal|chapter|%|AM|PM|PG|PTG|MLM|GMT|WIB|WITA|WIT)\b)"""
    private const val VERSE_SPAN_PATTERN =
        """$VERSE_ITEM(?:\s*[-–—]\s*$VERSE_ITEM(?!\s*[:.]\s*\d))?(?:(?:\s*,\s*$VERSE_ITEM(?!\s*[:.]\s*\d)|(?:\s+(?:dan|and)\s+|\s*&\s*)$VERSE_ITEM(?!\s*[:.]\s*\d)$NON_UNIT_AHEAD)(?:\s*[-–—]\s*$VERSE_ITEM(?!\s*[:.]\s*\d))?)*"""

    // Full Book Chapter:Verse (supports "Yohanes 14:15", "Yohanes fasal 14:15", "Yohanes 3.16", "Yohanes 14 ayat 16-17")
    private val EXPLICIT_VERSE_REGEX = Regex(
        """(?<![A-Za-z0-9])($BOOK_ALTERNATION)\.?\s+(?:(?:pasal|fasal|chapter|ch\.?)\s+)?(\d{1,3})(?:\s*:\s*|\.(?=\d)|\s+(?:ayat|ays?\.|verses?|vv?\.)\s*)($VERSE_SPAN_PATTERN)(?!\d)(?!\s*(?:AM|PM|PG|PTG|MLM|GMT|WIB|WITA|WIT|pagi|petang|malam)\b)""",
        RegexOption.IGNORE_CASE
    )

    // Single-chapter book shorthand (e.g. "Yudas 24-25", "Filemon 6", "Obaja 15")
    private val SINGLE_CHAPTER_VERSE_REGEX = Regex(
        """(?<![A-Za-z0-9])($BOOK_ALTERNATION)\.?\s+($VERSE_SPAN_PATTERN)(?!\d)(?!\s*(?::|\.(?=\d)|(?:AM|PM|PG|PTG|MLM|GMT|WIB|WITA|WIT)\b))""",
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

    // Parenthesized/bracketed scripture citation container (allows single line breaks inside parens for wrapped PDF/TXT)
    private val PAREN_GROUP_REGEX = Regex(
        """[\(\[]((?:[^()\[\]\r\n]|\r?\n(?!\s*\r?\n)){3,220})[\)\]]"""
    )

    // Allowed prose connectors inside parenthesized scripture groups
    private val ALLOWED_PAREN_PREFIX_REGEX = Regex(
        """^(?:[\s;,.:]|(?:baca|lihat|bnd\.?|bandingkan|read|see|cf\.?|dan|and|atau|or|pasal|fasal|chapter|ch\.?|juga|also)\b|(?:ayat|ays?\.|verses?|vv?\.)\s*$VERSE_SPAN_PATTERN)*$""",
        RegexOption.IGNORE_CASE
    )

    // Chapter:Verse entry inside a parenthesized/bracketed group or chained outside parens
    private val CHAPTER_VERSE_IN_GROUP_REGEX = Regex(
        """(?<![A-Za-z0-9:])(\d{1,3})\s*:\s*($VERSE_SPAN_PATTERN)(?!\d)(?!\s*(?:AM|PM|PG|PTG|MLM|GMT|WIB|WITA|WIT|pagi|petang|malam|tengah\s+hari|a\.m\.|p\.m\.)\b)""",
        RegexOption.IGNORE_CASE
    )

    // Connector allowed between chained same-book references outside parentheses (e.g. "Yohanes 14:15; 15:1-5" or "Yeremia 8:12, baca juga 10:17")
    private val OUTER_CHAIN_CONNECTOR_REGEX = Regex(
        """^(?:[\s;,]|\s+(?:baca|lihat|bnd\.?|bandingkan|read|see|cf\.?|dan|and|atau|or|juga|also)\b)*$""",
        RegexOption.IGNORE_CASE
    )

    // Contextual "ayat 9, 11" / "ay. 16-17" / "v. 16" / "vv. 16-17" when preceded by Book + Chapter context
    private val CONTEXT_AYAT_REGEX = Regex(
        """(?<![A-Za-z0-9])(?:(?:ayat|verses?)\s+|(?:ays?|vv?)\.\s*)($VERSE_SPAN_PATTERN)(?!\d)\b""",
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
        val explicitContextRanges = mutableListOf<IntRange>()
        val explicitEvents = mutableListOf<ContextEvent>()

        EXPLICIT_VERSE_REGEX.findAll(text).forEach { m ->
            val start = m.range.first
            val endExclusive = m.range.last + 1
            if (overlapsExcluded(start, endExclusive)) return@forEach

            val book = resolveBookFromAlias(m.groupValues[1]) ?: return@forEach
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
            explicitContextRanges.add(m.range)
            explicitEvents.add(ContextEvent(start, book, chapter))
        }

        // 1b. Collect single-chapter book explicit references (e.g., "Yudas 24-25", "Filemon 6")
        SINGLE_CHAPTER_VERSE_REGEX.findAll(text).forEach { m ->
            val start = m.range.first
            val endExclusive = m.range.last + 1
            if (overlapsExcluded(start, endExclusive)) return@forEach

            val book = resolveBookFromAlias(m.groupValues[1]) ?: return@forEach
            val maxVerse = SINGLE_CHAPTER_MAX_VERSES[book.usfmCode] ?: return@forEach
            val verseRaw = m.groupValues[2]
            val firstVerseNum = Regex("""\d+""").find(verseRaw)?.value?.toIntOrNull() ?: return@forEach
            if (firstVerseNum !in 1..maxVerse) return@forEach

            val rawVerseSpec = normalizeVerseSpec(verseRaw)
            val displayText = text.substring(start, endExclusive).trim()
            matches.add(
                DetectedBibleVerseMatch(
                    start = start,
                    endExclusive = endExclusive,
                    displayText = displayText,
                    canonicalEnglishRef = "${book.englishName} 1:${rawVerseSpec.englishSpec}",
                    canonicalMalayRef = "${book.malayName} 1:${rawVerseSpec.displaySpec}",
                    usfmBook = book.usfmCode,
                    chapter = 1,
                    verseSpec = rawVerseSpec.englishSpec
                )
            )
            usedRanges.add(start until endExclusive)
            explicitContextRanges.add(m.range)
            explicitEvents.add(ContextEvent(start, book, 1))
        }

        // 2. Scan book/chapter context transitions in `text`
        val contextEvents = buildList {
            addAll(explicitEvents)
            BOOK_CHAPTER_CONTEXT_REGEX.findAll(text).forEach { m ->
                val overlapsExplicit = explicitContextRanges.any { existing ->
                    m.range.first <= existing.last && existing.first <= m.range.last
                }
                if (overlapsExplicit) return@forEach
                val book = resolveBookFromAlias(m.groupValues[1]) ?: return@forEach
                val ch = m.groupValues[2].toIntOrNull()?.takeIf { it in 1..150 } ?: return@forEach
                add(ContextEvent(m.range.first, book, ch))
            }
            BOOK_BEFORE_PAREN_REGEX.findAll(text).forEach { m ->
                val overlapsExplicit = explicitContextRanges.any { existing ->
                    m.range.first <= existing.last && existing.first <= m.range.last
                }
                if (overlapsExplicit) return@forEach
                val book = resolveBookFromAlias(m.groupValues[1]) ?: return@forEach
                add(ContextEvent(m.range.first, book, null))
            }
            TITLE_BOOK_CONTEXT_REGEX.findAll(text).forEach { m ->
                val overlapsExplicit = explicitContextRanges.any { existing ->
                    m.range.first <= existing.last && existing.first <= m.range.last
                }
                if (overlapsExplicit) return@forEach
                val book = resolveBookFromAlias(m.groupValues[1]) ?: return@forEach
                add(ContextEvent(m.range.first, book, null))
            }
        }.sortedBy { it.offset }

        // Gather contextual (ch:verse), chained outer ch:verse, and "ayat X" candidates in positional order
        data class ContextualCandidate(
            val start: Int,
            val endExclusive: Int,
            val isChapterVerse: Boolean,
            val isOuterChain: Boolean,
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
                        isOuterChain = false,
                        chapter = item.chapter,
                        verseSpecRaw = item.verseSpecRaw
                    )
                )
            }
        }
        // Chained outer chapter:verse candidates (e.g. "Yohanes 14:15; 15:1-5")
        CHAPTER_VERSE_IN_GROUP_REGEX.findAll(text).forEach { m ->
            val start = m.range.first
            val endExclusive = m.range.last + 1
            if (overlapsExcluded(start, endExclusive)) return@forEach
            if (candidates.any { start < it.endExclusive && it.start < endExclusive }) return@forEach
            val ch = m.groupValues[1].toIntOrNull()?.takeIf { it in 1..150 } ?: return@forEach
            candidates.add(
                ContextualCandidate(
                    start = start,
                    endExclusive = endExclusive,
                    isChapterVerse = true,
                    isOuterChain = true,
                    chapter = ch,
                    verseSpecRaw = m.groupValues[2]
                )
            )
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
                        isOuterChain = false,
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

            if (candidate.isOuterChain) {
                // Only accept an outer ch:verse if it chains immediately from a prior match with connector punctuation/words
                val precedingMatch = matches
                    .filter { it.endExclusive <= candidate.start }
                    .maxByOrNull { it.endExclusive }
                    ?: continue
                val gapText = text.substring(precedingMatch.endExclusive, candidate.start)
                if (gapText.length > 40 || !OUTER_CHAIN_CONNECTOR_REGEX.matches(gapText)) {
                    continue
                }
            }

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
            val book = resolveBookFromAlias(m.groupValues[1]) ?: return@forEach
            val ch = m.groupValues[2].toIntOrNull()?.takeIf { it in 1..150 } ?: return@forEach
            explicitRanges.add(m.range)
            events.add(ContextEvent(m.range.first, book, ch))
        }
        SINGLE_CHAPTER_VERSE_REGEX.findAll(text).forEach { m ->
            val overlapsExplicit = explicitRanges.any { existing ->
                m.range.first <= existing.last && existing.first <= m.range.last
            }
            if (overlapsExplicit) return@forEach
            val book = resolveBookFromAlias(m.groupValues[1]) ?: return@forEach
            val maxVerse = SINGLE_CHAPTER_MAX_VERSES[book.usfmCode] ?: return@forEach
            val firstVerseNum = Regex("""\d+""").find(m.groupValues[2])?.value?.toIntOrNull() ?: return@forEach
            if (firstVerseNum !in 1..maxVerse) return@forEach
            explicitRanges.add(m.range)
            events.add(ContextEvent(m.range.first, book, 1))
        }
        BOOK_CHAPTER_CONTEXT_REGEX.findAll(text).forEach { m ->
            val overlapsExplicit = explicitRanges.any { existing ->
                m.range.first <= existing.last && existing.first <= m.range.last
            }
            if (overlapsExplicit) return@forEach
            val book = resolveBookFromAlias(m.groupValues[1]) ?: return@forEach
            val ch = m.groupValues[2].toIntOrNull()?.takeIf { it in 1..150 } ?: return@forEach
            events.add(ContextEvent(m.range.first, book, ch))
        }
        BOOK_BEFORE_PAREN_REGEX.findAll(text).forEach { m ->
            val overlapsExplicit = explicitRanges.any { existing ->
                m.range.first <= existing.last && existing.first <= m.range.last
            }
            if (overlapsExplicit) return@forEach
            val book = resolveBookFromAlias(m.groupValues[1]) ?: return@forEach
            events.add(ContextEvent(m.range.first, book, null))
        }
        TITLE_BOOK_CONTEXT_REGEX.findAll(text).forEach { m ->
            val overlapsExplicit = explicitRanges.any { existing ->
                m.range.first <= existing.last && existing.first <= m.range.last
            }
            if (overlapsExplicit) return@forEach
            val book = resolveBookFromAlias(m.groupValues[1]) ?: return@forEach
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

    /**
     * Computes a compact context hint string carrying the latest Bible book and optional
     * chapter active at the end of [text], seeded by [priorContextHint]. Useful for propagating
     * context across paragraphs or PDF pages in a document viewer.
     */
    fun resolveContextHintAfter(
        text: String,
        priorContextHint: String? = null
    ): String? {
        val combined = when {
            priorContextHint.isNullOrBlank() -> text
            text.isBlank() -> return priorContextHint
            else -> "$priorContextHint\n$text"
        }
        if (combined.isBlank()) return null
        val (book, chapter) = resolveLatestBookAndChapter(combined)
        book ?: return null
        return if (chapter != null) {
            "${book.englishName} $chapter"
        } else {
            "kitab ${book.englishName}"
        }
    }

    private data class NormalizedVerseSpec(
        val englishSpec: String,
        val displaySpec: String
    )

    private fun normalizeVerseSpec(raw: String): NormalizedVerseSpec {
        val collapsedWhitespace = raw.replace(Regex("""\s+"""), " ")
        val withCommas = collapsedWhitespace
            .replace(Regex("""\s+(?:dan|and)\s+|\s*&\s*""", RegexOption.IGNORE_CASE), ", ")
        val compactDisplay = withCommas
            .replace(Regex("""\s*([-–—])\s*"""), "$1")
            .replace(Regex("""\s*,\s*"""), ", ")
            .trim()
        val englishApi = compactDisplay
            .replace(Regex("""(\d)[a-cA-C]\b"""), "$1")
            .replace('–', '-')
            .replace('—', '-')
            .replace(", ", ",")
        return NormalizedVerseSpec(
            englishSpec = englishApi,
            displaySpec = compactDisplay
        )
    }
}
