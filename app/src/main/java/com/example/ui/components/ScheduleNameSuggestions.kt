package com.example.ui.components

import android.content.Context
import androidx.core.content.edit
import com.example.data.ChurchSchedule
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

const val SCHEDULE_ROLE_SPEAKER = "SPEAKER"

enum class NameSuggestionSource {
    ROLE_HISTORY,
    SCHEDULE_HISTORY,
    MEMBER_DIRECTORY
}

data class ScheduleNameSuggestion(
    val name: String,
    val source: NameSuggestionSource,
    val sameRoleCount: Int,
    val totalCount: Int
)

data class RememberedScheduleNameRecord(
    val name: String,
    val roleCounts: Map<String, Int> = emptyMap(),
    val totalCount: Int = 1,
    val lastUsedAt: Long = 0L
)

data class ActiveNameInput(
    val prefixBeforeToken: String,
    val activeQuery: String,
    val alreadyEnteredNormalized: Set<String>
)

object ScheduleNameHistoryStore {
    private const val PREFS_NAME = "schedule_name_history_v1"
    private const val KEY_RECORDS_JSON = "remembered_names_json"
    private const val MAX_STORED_NAMES = 160

    private val lock = Any()

    fun loadRecords(context: Context): List<RememberedScheduleNameRecord> {
        synchronized(lock) {
            val prefs = (context.applicationContext ?: context)
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_RECORDS_JSON, null) ?: return emptyList()
            return parseRecordsJson(raw)
        }
    }

    fun recordNamesForRole(context: Context, roleKey: String, rawInput: String) {
        val extracted = ScheduleNameSuggestionEngine.extractIndividualNames(rawInput)
        if (extracted.isEmpty()) return
        val now = System.currentTimeMillis()

        synchronized(lock) {
            val prefs = (context.applicationContext ?: context)
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val existing = parseRecordsJson(prefs.getString(KEY_RECORDS_JSON, null))
                .associateBy { normalizeNameKey(it.name) }
                .toMutableMap()

            extracted.forEach { cleanName ->
                val key = normalizeNameKey(cleanName)
                if (key.isBlank()) return@forEach
                val prev = existing[key]
                val updatedCounts = prev?.roleCounts?.toMutableMap() ?: mutableMapOf()
                updatedCounts[roleKey] = (updatedCounts[roleKey] ?: 0) + 1
                existing[key] = RememberedScheduleNameRecord(
                    name = cleanName,
                    roleCounts = updatedCounts,
                    totalCount = (prev?.totalCount ?: 0) + 1,
                    lastUsedAt = now
                )
            }

            val trimmedList = existing.values
                .sortedWith(
                    compareByDescending<RememberedScheduleNameRecord> { it.lastUsedAt }
                        .thenByDescending { it.totalCount }
                )
                .take(MAX_STORED_NAMES)

            prefs.edit {
                putString(KEY_RECORDS_JSON, encodeRecordsJson(trimmedList))
            }
        }
    }

    fun recordIbadahAhadEntries(context: Context, values: Map<IbadahAhadSibttField, String>) {
        values.forEach { (field, raw) ->
            if (!field.isMultiline && raw.isNotBlank()) {
                recordNamesForRole(context, field.name, raw)
            }
        }
    }

    internal fun clear(context: Context) {
        synchronized(lock) {
            val prefs = (context.applicationContext ?: context)
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit(commit = true) { remove(KEY_RECORDS_JSON) }
        }
    }

    private fun parseRecordsJson(raw: String?): List<RememberedScheduleNameRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    if (name.isBlank()) continue
                    val rolesObj = obj.optJSONObject("roles")
                    val roleMap = buildMap<String, Int> {
                        if (rolesObj != null) {
                            rolesObj.keys().forEach { roleKey ->
                                val count = rolesObj.optInt(roleKey, 0)
                                if (count > 0) put(roleKey, count)
                            }
                        }
                    }
                    add(
                        RememberedScheduleNameRecord(
                            name = name,
                            roleCounts = roleMap,
                            totalCount = obj.optInt("totalCount", roleMap.values.sum().coerceAtLeast(1)),
                            lastUsedAt = obj.optLong("lastUsedAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeRecordsJson(records: List<RememberedScheduleNameRecord>): String {
        val arr = JSONArray()
        records.forEach { record ->
            val rolesObj = JSONObject()
            record.roleCounts.forEach { (role, count) ->
                rolesObj.put(role, count)
            }
            arr.put(
                JSONObject().apply {
                    put("name", record.name)
                    put("roles", rolesObj)
                    put("totalCount", record.totalCount)
                    put("lastUsedAt", record.lastUsedAt)
                }
            )
        }
        return arr.toString()
    }
}

object ScheduleNameSuggestionEngine {

    private val SPLIT_SEPARATORS_REGEX = Regex("""(?:\s*[,/&+\n\r]+\s*|\s+(?:dan|and)\s+)""", RegexOption.IGNORE_CASE)
    private val TRAILING_TOKEN_DELIMITER_REGEX = Regex("""[,/&+\n\r]""")
    private val HONORIFIC_PREFIX_REGEX = Regex(
        """^(?:pdt|pst|pastor|rev|sdr|sdri|en|encik|pn|puan|cik|bpk|ibu|dr|mr|mrs|ms)\.?\s+""",
        RegexOption.IGNORE_CASE
    )
    private val NON_NAME_ONLY_REGEX = Regex("""^(?:rm\s*[\d.,]+|[\d.,:/\s-]+|\d{1,2}[:.]\d{2}\s*(?:am|pm)?)$""", RegexOption.IGNORE_CASE)

    fun extractIndividualNames(rawValue: String): List<String> {
        val trimmed = rawValue.trim()
        if (trimmed.isBlank() || trimmed == "-") return emptyList()
        val seen = LinkedHashMap<String, String>()
        SPLIT_SEPARATORS_REGEX.split(trimmed).forEach { part ->
            val cleaned = part.trim().trimEnd('.', ';')
            if (cleaned.length < 2) return@forEach
            if (cleaned == "-" || cleaned.equals("n/a", ignoreCase = true) || cleaned.equals("tiada", ignoreCase = true)) {
                return@forEach
            }
            if (NON_NAME_ONLY_REGEX.matches(cleaned)) return@forEach
            if (cleaned.none { it.isLetter() }) return@forEach
            val key = normalizeNameKey(cleaned)
            if (key.isNotBlank() && !seen.containsKey(key)) {
                seen[key] = cleaned
            }
        }
        return seen.values.toList()
    }

    fun splitActiveNameQuery(fullInput: String): ActiveNameInput {
        val delimiterMatch = TRAILING_TOKEN_DELIMITER_REGEX.findAll(fullInput).lastOrNull()
        val splitIndex = if (delimiterMatch != null) delimiterMatch.range.last + 1 else 0
        val rawPrefix = fullInput.substring(0, splitIndex)
        val prefix = if (delimiterMatch != null && rawPrefix.isNotEmpty() && !rawPrefix.last().isWhitespace()) {
            "$rawPrefix "
        } else {
            rawPrefix
        }
        val activeQuery = fullInput.substring(splitIndex).trimStart()
        val alreadyEntered = extractIndividualNames(fullInput.substring(0, splitIndex))
            .mapTo(mutableSetOf()) { normalizeNameKey(it) }

        return ActiveNameInput(
            prefixBeforeToken = prefix,
            activeQuery = activeQuery,
            alreadyEnteredNormalized = alreadyEntered
        )
    }

    fun applySuggestedName(currentInput: String, suggestedName: String): String {
        val parsed = splitActiveNameQuery(currentInput)
        val cleanSuggestion = suggestedName.trim()
        if (parsed.prefixBeforeToken.isBlank()) {
            return cleanSuggestion
        }
        return "${parsed.prefixBeforeToken}$cleanSuggestion"
    }

    fun suggestNames(
        currentInput: String,
        targetRoleKey: String,
        rememberedRecords: List<RememberedScheduleNameRecord>,
        existingSchedules: List<ChurchSchedule>,
        memberNames: List<String>,
        maxResults: Int = 8
    ): List<ScheduleNameSuggestion> {
        val pool = mergeCandidatePool(
            rememberedRecords = rememberedRecords,
            existingSchedules = existingSchedules,
            memberNames = memberNames
        )
        if (pool.isEmpty()) return emptyList()

        val activeInput = splitActiveNameQuery(currentInput)
        val query = activeInput.activeQuery.trim()
        val queryNorm = normalizeForSearch(query)
        val exactCurrentNorm = normalizeNameKey(currentInput)
        val relatedRoles = relatedRoleKeys(targetRoleKey)

        val ranked = mutableListOf<Pair<Int, ScheduleNameSuggestion>>()

        for (candidate in pool.values) {
            val candKey = normalizeNameKey(candidate.name)
            if (candKey in activeInput.alreadyEnteredNormalized) continue
            if (query.isNotEmpty() && candKey == exactCurrentNorm) continue

            val sameRoleCount = relatedRoles.sumOf { candidate.roleCounts[it] ?: 0 }
            val source = when {
                sameRoleCount > 0 -> NameSuggestionSource.ROLE_HISTORY
                candidate.fromScheduleHistory -> NameSuggestionSource.SCHEDULE_HISTORY
                else -> NameSuggestionSource.MEMBER_DIRECTORY
            }

            if (queryNorm.isEmpty()) {
                val baseScore = when {
                    sameRoleCount > 0 -> 2000 + sameRoleCount.coerceAtMost(30) * 20
                    candidate.fromScheduleHistory -> 1000 + candidate.totalCount.coerceAtMost(30) * 10
                    else -> 200
                }
                val recencyBonus = (candidate.lastUsedAt / 100_000_000L).toInt().coerceIn(0, 99)
                ranked += (baseScore + recencyBonus) to ScheduleNameSuggestion(
                    name = candidate.name,
                    source = source,
                    sameRoleCount = sameRoleCount,
                    totalCount = candidate.totalCount
                )
            } else {
                val matchScore = computeSimilarityScore(candidate.name, queryNorm)
                if (matchScore <= 0) continue

                val roleBoost = if (sameRoleCount > 0) 140 + sameRoleCount.coerceAtMost(10) * 12 else 0
                val historyBoost = if (candidate.fromScheduleHistory) 45 + candidate.totalCount.coerceAtMost(10) * 4 else 0
                ranked += (matchScore + roleBoost + historyBoost) to ScheduleNameSuggestion(
                    name = candidate.name,
                    source = source,
                    sameRoleCount = sameRoleCount,
                    totalCount = candidate.totalCount
                )
            }
        }

        return ranked
            .sortedWith(
                compareByDescending<Pair<Int, ScheduleNameSuggestion>> { it.first }
                    .thenBy { it.second.name.lowercase(Locale.ROOT) }
            )
            .take(maxResults)
            .map { it.second }
    }

    private data class MutableCandidate(
        var name: String,
        val roleCounts: MutableMap<String, Int> = mutableMapOf(),
        var totalCount: Int = 0,
        var lastUsedAt: Long = 0L,
        var fromScheduleHistory: Boolean = false
    )

    private fun mergeCandidatePool(
        rememberedRecords: List<RememberedScheduleNameRecord>,
        existingSchedules: List<ChurchSchedule>,
        memberNames: List<String>
    ): Map<String, MutableCandidate> {
        val pool = LinkedHashMap<String, MutableCandidate>()

        fun upsert(
            name: String,
            roleKey: String?,
            incrementCount: Int,
            usedAt: Long,
            fromHistory: Boolean
        ) {
            val clean = name.trim()
            val key = normalizeNameKey(clean)
            if (key.isBlank()) return
            val existing = pool[key]
            if (existing == null) {
                val counts = mutableMapOf<String, Int>()
                if (roleKey != null && incrementCount > 0) {
                    counts[roleKey] = incrementCount
                }
                pool[key] = MutableCandidate(
                    name = clean,
                    roleCounts = counts,
                    totalCount = incrementCount,
                    lastUsedAt = usedAt,
                    fromScheduleHistory = fromHistory
                )
            } else {
                if (usedAt >= existing.lastUsedAt && clean.length >= existing.name.length) {
                    existing.name = clean
                }
                if (roleKey != null && incrementCount > 0) {
                    existing.roleCounts[roleKey] = (existing.roleCounts[roleKey] ?: 0) + incrementCount
                }
                existing.totalCount += incrementCount
                existing.lastUsedAt = maxOf(existing.lastUsedAt, usedAt)
                existing.fromScheduleHistory = existing.fromScheduleHistory || fromHistory
            }
        }

        rememberedRecords.forEach { rec ->
            val key = normalizeNameKey(rec.name)
            if (key.isNotBlank()) {
                val cand = pool.getOrPut(key) {
                    MutableCandidate(
                        name = rec.name,
                        totalCount = 0,
                        lastUsedAt = rec.lastUsedAt,
                        fromScheduleHistory = true
                    )
                }
                rec.roleCounts.forEach { (role, count) ->
                    cand.roleCounts[role] = (cand.roleCounts[role] ?: 0) + count
                }
                cand.totalCount += rec.totalCount.coerceAtLeast(1)
                cand.lastUsedAt = maxOf(cand.lastUsedAt, rec.lastUsedAt)
                cand.fromScheduleHistory = true
            }
        }

        existingSchedules.forEach { schedule ->
            val ts = schedule.updatedAt?.toDate()?.time
                ?: schedule.createdAt?.toDate()?.time
                ?: 0L
            extractIndividualNames(schedule.speaker).forEach { speakerName ->
                upsert(
                    name = speakerName,
                    roleKey = SCHEDULE_ROLE_SPEAKER,
                    incrementCount = 1,
                    usedAt = ts,
                    fromHistory = true
                )
            }
            val parsedSibtt = parseIbadahAhadSibttDescription(schedule.description)
            parsedSibtt?.forEach { (field, rawVal) ->
                if (!field.isMultiline) {
                    extractIndividualNames(rawVal).forEach { personName ->
                        upsert(
                            name = personName,
                            roleKey = field.name,
                            incrementCount = 1,
                            usedAt = ts,
                            fromHistory = true
                        )
                    }
                }
            }
        }

        memberNames.forEach { rawMemberName ->
            val clean = rawMemberName.trim()
            if (clean.length >= 2 && clean.any { it.isLetter() }) {
                upsert(
                    name = clean,
                    roleKey = null,
                    incrementCount = 0,
                    usedAt = 0L,
                    fromHistory = false
                )
            }
        }

        return pool
    }

    private fun relatedRoleKeys(targetRoleKey: String): Set<String> = when (targetRoleKey) {
        SCHEDULE_ROLE_SPEAKER -> setOf(SCHEDULE_ROLE_SPEAKER, IbadahAhadSibttField.PENGKHOTBAH.name)
        IbadahAhadSibttField.PENGKHOTBAH.name -> setOf(IbadahAhadSibttField.PENGKHOTBAH.name, SCHEDULE_ROLE_SPEAKER)
        else -> setOf(targetRoleKey)
    }

    private fun computeSimilarityScore(candidateName: String, queryNorm: String): Int {
        val fullNorm = normalizeForSearch(candidateName)
        if (fullNorm.isEmpty()) return 0

        val strippedNorm = HONORIFIC_PREFIX_REGEX.replace(fullNorm, "").trim().ifEmpty { fullNorm }
        val words = strippedNorm.split(' ').filter { it.isNotEmpty() }

        // 1. Exact full prefix or stripped-honorific prefix
        if (fullNorm.startsWith(queryNorm) || strippedNorm.startsWith(queryNorm)) {
            return 1000 - (fullNorm.length - queryNorm.length).coerceAtMost(80)
        }

        // 2. Word prefix match (e.g., typing surname or middle name)
        if (words.any { it.startsWith(queryNorm) }) {
            return 860
        }

        // 3. Substring match inside name
        if (fullNorm.contains(queryNorm)) {
            return 680
        }

        // 4. Initials / acronym match (e.g., "dl" -> "Daniel Lim", "pm" -> "Pdt. Markus")
        if (queryNorm.length >= 2) {
            val allWords = fullNorm.split(' ').filter { it.isNotEmpty() }
            val fullInitials = allWords.joinToString("") { it.first().toString() }
            val strippedInitials = words.joinToString("") { it.first().toString() }
            if (fullInitials.startsWith(queryNorm) || strippedInitials.startsWith(queryNorm)) {
                return 540
            }
        }

        // 5. Subsequence match (e.g., "mrks" -> "markus")
        if (queryNorm.length >= 2 && isSubsequence(queryNorm, strippedNorm.replace(" ", ""))) {
            return 440
        }

        // 6. Fuzzy edit distance against individual words or full stripped name for typo tolerance
        if (queryNorm.length >= 3) {
            val maxAllowedDistance = if (queryNorm.length >= 6) 2 else 1
            var bestDistance = Int.MAX_VALUE
            for (word in words) {
                if (kotlin.math.abs(word.length - queryNorm.length) <= maxAllowedDistance) {
                    val d = levenshteinDistance(queryNorm, word)
                    if (d <= maxAllowedDistance && d < bestDistance) {
                        bestDistance = d
                    }
                }
            }
            if (bestDistance <= maxAllowedDistance) {
                return 380 - bestDistance * 60
            }
        }

        return 0
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.isEmpty()) return true
        var i = 0
        for (ch in haystack) {
            if (ch == needle[i]) {
                i++
                if (i == needle.length) return true
            }
        }
        return false
    }

    private fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}

private fun normalizeNameKey(raw: String): String =
    raw.trim().replace(Regex("""\s+"""), " ").lowercase(Locale.ROOT)

private fun normalizeForSearch(raw: String): String =
    raw.trim().replace(Regex("""\s+"""), " ").lowercase(Locale.ROOT)
