package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.ui.i18n.AppLanguageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.util.zip.ZipInputStream

data class ParsedLyricDraft(
    val title: String,
    val subtitle: String? = null,
    val content: String
)

data class ImportedLyricsFileResult(
    val fileName: String,
    val drafts: List<ParsedLyricDraft>
)

object LyricsFileImporter {

    private const val MAX_FILE_BYTES = 5 * 1024 * 1024 // 5 MB safety cap
    private const val MAX_TITLE_LENGTH = 160
    private const val MAX_SUBTITLE_LENGTH = 160
    private const val MAX_CONTENT_LENGTH = 12000

    private val separatorLineRegex = Regex("""^\s*(={3,}|-{3,}|\*{3,}|#{3,})\s*$""")
    private val markdownHeadingRegex = Regex("""^\s*#{1,2}\s+(.+?)\s*$""")
    private val subtitleLineRegex = Regex(
        """^(key|kunci|nada|artis|artist|penyanyi|tempo|catatan|subtitle|note|pencipta|komposer)\s*[:\-]\s*.+$""",
        RegexOption.IGNORE_CASE
    )

    private data class DocxParagraph(
        val text: String,
        val isHeading: Boolean
    )

    suspend fun importFromUri(context: Context, uri: Uri): Result<ImportedLyricsFileResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val fileName = queryDisplayName(context, uri)
                val mimeType = resolver.getType(uri).orEmpty().lowercase()

                val bytes = resolver.openInputStream(uri)?.use { stream ->
                    readBoundedBytes(stream, MAX_FILE_BYTES)
                } ?: throw IllegalStateException(
                    AppLanguageManager.tr(
                        "Tidak dapat membuka fail yang dipilih.",
                        "Unable to open the selected file."
                    )
                )

                if (bytes.isEmpty()) {
                    throw IllegalArgumentException(
                        AppLanguageManager.tr(
                            "Fail yang dipilih kosong.",
                            "The selected file is empty."
                        )
                    )
                }

                val lowerName = fileName.lowercase()
                val isZip = bytes.size >= 4 &&
                    bytes[0] == 'P'.code.toByte() &&
                    bytes[1] == 'K'.code.toByte() &&
                    bytes[2] == 3.toByte() &&
                    bytes[3] == 4.toByte()

                val isLegacyDoc = bytes.size >= 4 &&
                    bytes[0] == 0xD0.toByte() &&
                    bytes[1] == 0xCF.toByte() &&
                    bytes[2] == 0x11.toByte() &&
                    bytes[3] == 0xE0.toByte()

                if (isLegacyDoc || (lowerName.endsWith(".doc") && !isZip)) {
                    throw IllegalArgumentException(
                        AppLanguageManager.tr(
                            "Format .doc lama tidak disokong. Sila simpan sebagai .docx atau .txt.",
                            "Legacy .doc format is not supported. Please save as .docx or .txt."
                        )
                    )
                }

                val drafts = when {
                    isZip || lowerName.endsWith(".docx") || mimeType.contains("wordprocessingml") -> {
                        parseLyricsFromDocxBytes(bytes)
                    }
                    lowerName.endsWith(".txt") || mimeType.startsWith("text/") || !isBinaryContent(bytes) -> {
                        parseLyricsFromText(decodeTextBytes(bytes))
                    }
                    else -> {
                        throw IllegalArgumentException(
                            AppLanguageManager.tr(
                                "Format fail tidak disokong. Sila pilih fail .txt atau .docx.",
                                "Unsupported file format. Please select a .txt or .docx file."
                            )
                        )
                    }
                }

                if (drafts.isEmpty()) {
                    throw IllegalArgumentException(
                        AppLanguageManager.tr(
                            "Tiada tajuk dan lirik yang sah dikesan. Pastikan setiap lagu mempunyai tajuk, baris lirik, dan pemisah '===' atau Heading 1.",
                            "No valid song titles and lyrics were detected. Ensure each song has a title, lyrics lines, and '===' separator or Heading 1."
                        )
                    )
                }

                ImportedLyricsFileResult(
                    fileName = fileName,
                    drafts = drafts
                )
            }
        }

    fun parseLyricsFromText(rawText: String): List<ParsedLyricDraft> {
        val normalized = rawText
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        if (normalized.isBlank()) return emptyList()

        val lines = normalized.split('\n')
        val hasExplicitSeparators = lines.any { separatorLineRegex.matches(it) }

        val blocks: List<List<String>> = if (hasExplicitSeparators) {
            splitLinesBySeparator(lines)
        } else if (lines.any { markdownHeadingRegex.matches(it) }) {
            splitLinesByMarkdownHeadings(lines)
        } else {
            listOf(lines)
        }

        return blocks.mapNotNull { parseBlockToLyricDraft(it) }
    }

    fun parseLyricsFromDocxBytes(bytes: ByteArray): List<ParsedLyricDraft> {
        val documentXmlBytes = extractDocumentXmlFromDocx(ByteArrayInputStream(bytes))
            ?: throw IllegalArgumentException(
                AppLanguageManager.tr(
                    "Fail ini bukan dokumen .docx Word yang sah (tiada kandungan word/document.xml).",
                    "This file is not a valid Word .docx document (missing word/document.xml)."
                )
            )

        val paragraphs = parseDocxParagraphs(ByteArrayInputStream(documentXmlBytes))
        if (paragraphs.isEmpty()) return emptyList()

        val hasExplicitSeparators = paragraphs.any { paragraph ->
            paragraph.text.split('\n').any { separatorLineRegex.matches(it) }
        }
        val hasHeadings = paragraphs.any { it.isHeading && it.text.isNotBlank() }

        if (hasExplicitSeparators) {
            val allLines = paragraphs.flatMap { it.text.split('\n') }
            return splitLinesBySeparator(allLines).mapNotNull { parseBlockToLyricDraft(it) }
        }

        if (hasHeadings) {
            val blocks = mutableListOf<List<String>>()
            var currentBlock: MutableList<String>? = null

            for (para in paragraphs) {
                val paraLines = para.text.split('\n').map { it.trimEnd() }
                if (para.isHeading && para.text.isNotBlank()) {
                    if (currentBlock != null) {
                        blocks.add(currentBlock)
                    }
                    currentBlock = mutableListOf<String>().apply {
                        add(paraLines.firstOrNull { it.isNotBlank() }?.trim().orEmpty())
                        paraLines.drop(1).forEach { add(it) }
                    }
                } else {
                    if (currentBlock == null) {
                        currentBlock = mutableListOf()
                    }
                    currentBlock.addAll(paraLines)
                }
            }
            if (currentBlock != null) {
                blocks.add(currentBlock)
            }
            val parsed = blocks.mapNotNull { parseBlockToLyricDraft(it) }
            if (parsed.isNotEmpty()) return parsed
        }

        val fallbackLines = paragraphs.flatMap { it.text.split('\n') }
        return parseLyricsFromText(fallbackLines.joinToString("\n"))
    }

    private fun splitLinesBySeparator(lines: List<String>): List<List<String>> {
        val blocks = mutableListOf<List<String>>()
        var current = mutableListOf<String>()
        for (line in lines) {
            if (separatorLineRegex.matches(line)) {
                if (current.any { it.isNotBlank() }) {
                    blocks.add(current)
                }
                current = mutableListOf()
            } else {
                current.add(line)
            }
        }
        if (current.any { it.isNotBlank() }) {
            blocks.add(current)
        }
        return blocks
    }

    private fun splitLinesByMarkdownHeadings(lines: List<String>): List<List<String>> {
        val blocks = mutableListOf<List<String>>()
        var current: MutableList<String>? = null
        for (line in lines) {
            val match = markdownHeadingRegex.matchEntire(line)
            if (match != null) {
                if (current != null && current.any { it.isNotBlank() }) {
                    blocks.add(current)
                }
                current = mutableListOf(match.groupValues[1].trim())
            } else {
                if (current == null) {
                    current = mutableListOf()
                }
                current.add(line)
            }
        }
        if (current != null && current.any { it.isNotBlank() }) {
            blocks.add(current)
        }
        return blocks
    }

    private fun parseBlockToLyricDraft(rawLines: List<String>): ParsedLyricDraft? {
        val trimmedEdgeLines = rawLines
            .dropWhile { it.isBlank() }
            .dropLastWhile { it.isBlank() }
        if (trimmedEdgeLines.isEmpty()) return null

        val rawTitle = trimmedEdgeLines.first().trim()
        val cleanTitle = (markdownHeadingRegex.matchEntire(rawTitle)?.groupValues?.get(1) ?: rawTitle)
            .trim()
            .take(MAX_TITLE_LENGTH)
        if (cleanTitle.isBlank()) return null

        var bodyStartIndex = 1
        var subtitle: String? = null

        // Allow optional metadata line (Key: / Artis: / etc.) immediately after title or after one blank line
        var probeIdx = 1
        while (probeIdx < trimmedEdgeLines.size && probeIdx <= 2 && trimmedEdgeLines[probeIdx].isBlank()) {
            probeIdx++
        }
        if (probeIdx < trimmedEdgeLines.size) {
            val candidate = trimmedEdgeLines[probeIdx].trim()
            if (subtitleLineRegex.matches(candidate)) {
                subtitle = candidate.take(MAX_SUBTITLE_LENGTH).takeIf { it.isNotBlank() }
                bodyStartIndex = probeIdx + 1
            }
        }

        val bodyLines = trimmedEdgeLines
            .drop(bodyStartIndex)
            .dropWhile { it.isBlank() }
            .dropLastWhile { it.isBlank() }
            .map { it.trimEnd() }

        val cleanContent = bodyLines.joinToString("\n").trimEnd().take(MAX_CONTENT_LENGTH)
        if (cleanContent.isBlank()) return null

        return ParsedLyricDraft(
            title = cleanTitle,
            subtitle = subtitle,
            content = cleanContent
        )
    }

    private fun extractDocumentXmlFromDocx(inputStream: InputStream): ByteArray? {
        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                    return readBoundedBytes(zip, MAX_FILE_BYTES * 2)
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return null
    }

    private fun parseDocxParagraphs(xmlStream: InputStream): List<DocxParagraph> {
        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val parser = factory.newPullParser()
        parser.setInput(xmlStream, "UTF-8")

        val paragraphs = mutableListOf<DocxParagraph>()
        var inParagraph = false
        var inParagraphProps = false
        var inTextElement = false
        var currentIsHeading = false
        val currentText = StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = localXmlName(parser.name)
                    when (tag) {
                        "p" -> {
                            inParagraph = true
                            inParagraphProps = false
                            inTextElement = false
                            currentIsHeading = false
                            currentText.clear()
                        }
                        "pPr" -> if (inParagraph) inParagraphProps = true
                        "pStyle" -> if (inParagraph && inParagraphProps) {
                            val styleVal = findXmlAttribute(parser, "val").orEmpty()
                            if (isHeadingStyle(styleVal)) {
                                currentIsHeading = true
                            }
                        }
                        "t", "delText" -> if (inParagraph) inTextElement = true
                        "br", "cr" -> if (inParagraph) currentText.append('\n')
                        "tab" -> if (inParagraph) currentText.append("    ")
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inParagraph && inTextElement) {
                        currentText.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = localXmlName(parser.name)
                    when (tag) {
                        "t", "delText" -> inTextElement = false
                        "pPr" -> inParagraphProps = false
                        "p" -> {
                            if (inParagraph) {
                                paragraphs.add(
                                    DocxParagraph(
                                        text = currentText.toString(),
                                        isHeading = currentIsHeading
                                    )
                                )
                            }
                            inParagraph = false
                            inParagraphProps = false
                            inTextElement = false
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return paragraphs
    }

    private fun localXmlName(rawName: String?): String {
        val name = rawName.orEmpty()
        val colonIdx = name.indexOf(':')
        return if (colonIdx >= 0 && colonIdx + 1 < name.length) name.substring(colonIdx + 1) else name
    }

    private fun findXmlAttribute(parser: XmlPullParser, targetLocalName: String): String? {
        for (i in 0 until parser.attributeCount) {
            if (localXmlName(parser.getAttributeName(i)) == targetLocalName) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }

    private fun isHeadingStyle(styleId: String): Boolean {
        val lower = styleId.trim().lowercase()
        return lower == "title" ||
            lower == "tajuk" ||
            lower == "1" ||
            lower == "2" ||
            lower == "3" ||
            lower.startsWith("heading") ||
            lower.startsWith("tajuk")
    }

    private fun decodeTextBytes(bytes: ByteArray): String {
        val charset: Charset = when {
            bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() -> Charsets.UTF_16LE
            bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() -> Charsets.UTF_16BE
            else -> Charsets.UTF_8
        }
        return String(bytes, charset)
    }

    private fun isBinaryContent(bytes: ByteArray): Boolean {
        val sampleSize = minOf(bytes.size, 512)
        var controlCount = 0
        for (i in 0 until sampleSize) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) {
                // Could be UTF-16 if BOM is present; otherwise binary
                val hasUtf16Bom = bytes.size >= 2 && (
                    (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) ||
                        (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte())
                    )
                if (!hasUtf16Bom) return true
            } else if (b < 0x09 || (b in 0x0E..0x1F && b != 0x1B)) {
                controlCount++
            }
        }
        return controlCount > sampleSize / 10
    }

    private fun readBoundedBytes(stream: InputStream, maxBytes: Int): ByteArray {
        val buffer = ByteArray(8192)
        val output = java.io.ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException(
                    AppLanguageManager.tr(
                        "Saiz fail terlalu besar (maksimum 5 MB).",
                        "File size is too large (maximum 5 MB)."
                    )
                )
            }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "lirik"
    }
}
