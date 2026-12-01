package com.example.ui.components

import com.example.data.ChurchSchedule

const val IBADAH_AHAD_SIBTT_TITLE = "⛪ *IBADAH AHAD SIBTT* ⛪"
const val MAX_SCHEDULE_DESCRIPTION_LENGTH = 4000

enum class ScheduleFormatType {
    STANDARD,
    IBADAH_AHAD_SIBTT
}

enum class IbadahAhadSibttField(
    val headerLine: String,
    val emoji: String,
    val label: String,
    val isMultiline: Boolean = false
) {
    MC("🎤 *MC*", "🎤", "MC"),
    WORSHIP_LEADER("🎶 *Worship Leader*", "🎶", "Worship Leader"),
    PENGKHOTBAH("📖 *Pengkhotbah*", "📖", "Pengkhotbah"),
    DOA_PEMBUKAAN("🙏 *Doa Pembukaan*", "🙏", "Doa Pembukaan"),
    PENGAKUAN_IMAN("✝️ *Pengakuan Iman Rasuli*", "✝️", "Pengakuan Iman Rasuli"),
    DOA_KOLEKTEE("🤝 *Doa Kolektee*", "🤝", "Doa Kolektee"),
    PEMBACAAN_FIRMAN("📜 *Pembacaan Firman*", "📜", "Pembacaan Firman"),
    PEMBERKATAN_PKK("🕊️ *Pemberkatan PKK*", "🕊️", "Pemberkatan PKK"),
    KESAKSIAN("💬 *Kesaksian*", "💬", "Kesaksian"),
    PEMUZIK("🎹 *Pemuzik*", "🎹", "Pemuzik"),
    PENARI_REBANA("💃 *Penari Rebana*", "💃", "Penari Rebana"),
    MULTIMEDIA("🎥 *Multimedia*", "🎥", "Multimedia"),
    DOA_PENANGGUHAN(
        "🙏 *Doa Penangguhan Ibadah & Doa Pemberkatan*",
        "🙏",
        "Doa Penangguhan Ibadah & Doa Pemberkatan"
    ),
    LAPORAN_PERSEMBAHAN(
        "💰📊 *Laporan Pungutan Persembahan*",
        "💰",
        "Laporan Pungutan Persembahan",
        isMultiline = true
    ),
    PENGUMUMAN("📢 *Pengumuman*", "📢", "Pengumuman", isMultiline = true);
}

data class IbadahAhadSibttDisplayData(
    val gridRoleItems: List<Pair<IbadahAhadSibttField, String>>,
    val fullWidthItems: List<Pair<IbadahAhadSibttField, String>>
)

fun extractIbadahAhadSibttDisplayData(
    parsed: Map<IbadahAhadSibttField, String>
): IbadahAhadSibttDisplayData {
    val gridItems = IbadahAhadSibttField.entries
        .filter { !it.isMultiline }
        .mapNotNull { field ->
            val value = parsed[field]?.trim().orEmpty()
            if (value.isNotEmpty() && value != "-") field to value else null
        }
    val fullWidth = IbadahAhadSibttField.entries
        .filter { it.isMultiline }
        .mapNotNull { field ->
            val value = parsed[field]?.trim().orEmpty()
            if (value.isNotEmpty() && value != "-") field to value else null
        }
    return IbadahAhadSibttDisplayData(
        gridRoleItems = gridItems,
        fullWidthItems = fullWidth
    )
}

fun formatScheduleTitleDisplay(rawTitle: String): String =
    rawTitle.replace(Regex("""\*([^*]+)\*""")) { match -> match.groupValues[1] }.trim()

fun buildIbadahAhadSibttDescription(values: Map<IbadahAhadSibttField, String>): String {
    return IbadahAhadSibttField.entries.joinToString("\n\n") { field ->
        val cleanValue = values[field]?.trim().orEmpty().ifBlank { "-" }
        "${field.headerLine}\n$cleanValue"
    }
}

fun parseIbadahAhadSibttDescription(description: String): Map<IbadahAhadSibttField, String>? {
    if (description.isBlank()) return null

    val headerToField = IbadahAhadSibttField.entries.associateBy { it.headerLine }
    val lines = description.replace("\r\n", "\n").split('\n')
    val collected = linkedMapOf<IbadahAhadSibttField, StringBuilder>()
    var activeField: IbadahAhadSibttField? = null
    var matchedHeaders = 0

    for (rawLine in lines) {
        val trimmed = rawLine.trim()
        val matchedField = headerToField[trimmed]
        if (matchedField != null) {
            activeField = matchedField
            collected.getOrPut(matchedField) { StringBuilder() }
            matchedHeaders++
        } else if (activeField != null) {
            val builder = collected.getValue(activeField)
            if (builder.isNotEmpty() || trimmed.isNotEmpty()) {
                if (builder.isNotEmpty()) builder.append('\n')
                builder.append(rawLine.trimEnd())
            }
        }
    }

    if (matchedHeaders < 3) return null

    return IbadahAhadSibttField.entries.associateWith { field ->
        val raw = collected[field]?.toString()?.trim().orEmpty()
        if (raw == "-") "" else raw
    }
}

fun formatScheduleForShareCopy(
    schedule: ChurchSchedule,
    timeDisplay: String = formatScheduleTimeDisplay(schedule.timeLabel)
): String {
    val sb = StringBuilder()
    val cleanTitle = schedule.title.trim()
    if (cleanTitle.isNotEmpty()) {
        sb.appendLine(cleanTitle)
        sb.appendLine()
    }
    if (schedule.dateLabel.isNotBlank()) {
        sb.appendLine("📅 ${schedule.dateLabel.trim()}")
    }
    if (timeDisplay.isNotBlank()) {
        sb.appendLine("⏰ ${timeDisplay.trim()}")
    }
    if (schedule.location.isNotBlank()) {
        sb.appendLine("📍 ${schedule.location.trim()}")
    }
    val cleanSpeaker = schedule.speaker.trim()
    if (cleanSpeaker.isNotBlank() &&
        parseIbadahAhadSibttDescription(schedule.description) == null &&
        !schedule.description.contains(cleanSpeaker, ignoreCase = true)
    ) {
        sb.appendLine("👤 $cleanSpeaker")
    }
    val cleanDescription = schedule.description.trim()
    if (cleanDescription.isNotEmpty()) {
        sb.appendLine()
        sb.append(cleanDescription)
    }
    return sb.toString().trim()
}
