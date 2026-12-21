package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Base64
import com.example.R
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class MemberExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String
) {
    EXCEL(
        label = "Excel (.xlsx)",
        extension = "xlsx",
        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    ),
    PDF(
        label = "PDF (.pdf)",
        extension = "pdf",
        mimeType = "application/pdf"
    )
}

object MemberExportUtils {

    fun suggestedFileName(format: MemberExportFormat): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val prefix = AppLanguageManager.tr("Senarai_Ahli_SIB_Toburon", "SIB_Toburon_Members_List")
        return "${prefix}_${stamp}.${format.extension}"
    }

    fun suggestedMemberCvFileName(member: ChurchMemberDetail): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val safeName = member.fullName
            .trim()
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifEmpty { "Ahli_SIB" }
        return "${safeName}_Maklumat_Ahli_${stamp}.pdf"
    }

    suspend fun exportMemberCvPdfToUri(
        context: Context,
        uri: Uri,
        member: ChurchMemberDetail
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val bytes = buildMemberCvPdfBytes(context, member)
            val outputStream: OutputStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException(
                    AppLanguageManager.tr(
                        "Tidak dapat membuka storan peranti untuk menyimpan fail.",
                        "Unable to open device storage to save the file."
                    )
                )
            outputStream.use { out ->
                out.write(bytes)
                out.flush()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportMembersToUri(
        context: Context,
        uri: Uri,
        members: List<ChurchMemberDetail>,
        format: MemberExportFormat,
        selectedFields: Set<MemberExportField> = MemberExportField.defaultSet()
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val orderedFields = MemberExportField.orderedList(selectedFields)
            if (orderedFields.isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException(
                        AppLanguageManager.tr(
                            "Pilih sekurang-kurangnya satu maklumat untuk dieksport.",
                            "Please select at least one detail to export."
                        )
                    )
                )
            }
            val bytes = when (format) {
                MemberExportFormat.EXCEL -> buildExcelWorkbookBytes(members, selectedFields)
                MemberExportFormat.PDF -> buildPdfDocumentBytes(members, selectedFields)
            }
            val outputStream: OutputStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException(
                    AppLanguageManager.tr(
                        "Tidak dapat membuka storan peranti untuk menyimpan fail.",
                        "Unable to open device storage to save the file."
                    )
                )
            outputStream.use { out ->
                out.write(bytes)
                out.flush()
            }
            Result.success(members.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private data class EmbeddedExcelImage(
        val id: Int,
        val rowZeroBased: Int,
        val colZeroBased: Int,
        val jpegBytes: ByteArray
    )

    /**
     * Builds a standards-compliant OOXML Excel (.xlsx) workbook using ZipOutputStream.
     * Supports dynamic column selection and embeds profile photos via DrawingML when selected.
     */
    internal fun buildExcelWorkbookBytes(
        members: List<ChurchMemberDetail>,
        selectedFields: Set<MemberExportField> = MemberExportField.defaultSet()
    ): ByteArray {
        val lang = AppLanguageManager.current()
        val orderedFields = MemberExportField.orderedList(selectedFields)
            .ifEmpty { MemberExportField.orderedList(MemberExportField.defaultSet()) }
        val includePhoto = MemberExportField.PROFILE_PHOTO in orderedFields
        val photoColZeroBased = if (includePhoto) orderedFields.indexOf(MemberExportField.PROFILE_PHOTO) + 1 else -1

        val now = Date()
        val exportTimestamp = "${SimpleDateFormat("dd MMM yyyy", lang.locale).format(now)}, ${SimpleDateFormat("h:mm a", Locale.US).format(now)}"
        val headers = listOf(AppLanguageManager.tr("Bil", "No")) +
            orderedFields.map { it.excelHeaderLabel(lang) }
        val totalCols = headers.size
        val lastColLetter = colLetter(totalCols - 1)

        val rowsXml = StringBuilder()
        // Title row (Row 1)
        rowsXml.append("""<row r="1" ht="24" customHeight="1">""")
        rowsXml.append(
            inlineStringCell(
                "A1",
                AppLanguageManager.tr("SENARAI AHLI JEMAAT SIB TOBURON", "SIB TOBURON CONGREGATION MEMBERS LIST"),
                style = 2
            )
        )
        rowsXml.append("""</row>""")

        // Subtitle / Export metadata row (Row 2)
        rowsXml.append("""<row r="2" ht="18" customHeight="1">""")
        rowsXml.append(
            inlineStringCell(
                "A2",
                AppLanguageManager.tr(
                    "Dieksport pada: $exportTimestamp  •  Jumlah Ahli: ${members.size}",
                    "Exported on: $exportTimestamp  •  Total Members: ${members.size}"
                ),
                style = 3
            )
        )
        rowsXml.append("""</row>""")

        // Blank spacer row (Row 3)
        rowsXml.append("""<row r="3"/>""")

        // Header row (Row 4)
        rowsXml.append("""<row r="4" ht="24" customHeight="1">""")
        headers.forEachIndexed { colIdx, text ->
            val ref = "${colLetter(colIdx)}4"
            rowsXml.append(inlineStringCell(ref, text, style = 1))
        }
        rowsXml.append("""</row>""")

        val embeddedImages = mutableListOf<EmbeddedExcelImage>()

        // Data rows starting at Row 5 (0-based row 4)
        val dataRowHeightAttr = if (includePhoto) """ ht="58" customHeight="1"""" else """ ht="22" customHeight="1""""
        members.forEachIndexed { idx, member ->
            val rowNum = idx + 5
            rowsXml.append("""<row r="$rowNum"$dataRowHeightAttr>""")

            // Sequence number column (Col A)
            rowsXml.append("""<c r="A$rowNum" s="5"><v>${idx + 1}</v></c>""")

            orderedFields.forEachIndexed { fieldIdx, field ->
                val colIdx = fieldIdx + 1
                val ref = "${colLetter(colIdx)}$rowNum"
                when (field) {
                    MemberExportField.PROFILE_PHOTO -> {
                        val thumbBytes = encodePassportThumbnailJpeg(member.passportPhotoBase64, 120, 160)
                        if (thumbBytes != null) {
                            embeddedImages.add(
                                EmbeddedExcelImage(
                                    id = embeddedImages.size + 1,
                                    rowZeroBased = idx + 4,
                                    colZeroBased = photoColZeroBased,
                                    jpegBytes = thumbBytes
                                )
                            )
                            rowsXml.append("""<c r="$ref" s="5"/>""")
                        } else {
                            rowsXml.append(inlineStringCell(ref, "-", style = 5))
                        }
                    }
                    MemberExportField.AGE -> {
                        val ageInt = member.calculatedAge()
                        if (ageInt != null) {
                            rowsXml.append("""<c r="$ref" s="5"><v>$ageInt</v></c>""")
                        } else {
                            rowsXml.append(inlineStringCell(ref, "-", style = 5))
                        }
                    }
                    else -> {
                        val value = formatMemberFieldValue(member, field, lang, includeAgeUnit = false)
                        rowsXml.append(inlineStringCell(ref, value, style = 4))
                    }
                }
            }
            rowsXml.append("""</row>""")
        }

        val colsXml = buildString {
            append("""<col min="1" max="1" width="6" customWidth="1"/>""")
            orderedFields.forEachIndexed { idx, field ->
                val colNumber = idx + 2
                append("""<col min="$colNumber" max="$colNumber" width="${field.excelColumnWidth}" customWidth="1"/>""")
            }
        }

        val hasDrawings = embeddedImages.isNotEmpty()
        val drawingElement = if (hasDrawings) """<drawing r:id="rId1"/>""" else ""
        val sheetXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <cols>
    $colsXml
  </cols>
  <sheetData>
    $rowsXml
  </sheetData>
  <mergeCells count="2">
    <mergeCell ref="A1:${lastColLetter}1"/>
    <mergeCell ref="A2:${lastColLetter}2"/>
  </mergeCells>
  $drawingElement
</worksheet>"""

        val drawingTypesXml = if (hasDrawings) {
            """
  <Default Extension="jpeg" ContentType="image/jpeg"/>
  <Override PartName="/xl/drawings/drawing1.xml" ContentType="application/vnd.openxmlformats-officedocument.drawing+xml"/>"""
        } else {
            ""
        }
        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>$drawingTypesXml
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val sheetName = AppLanguageManager.tr("Senarai Ahli", "Members List")
        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="$sheetName" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

        val workbookRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="4">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="14"/><color rgb="FF1B4332"/><name val="Calibri"/></font>
    <font><i/><sz val="10"/><color rgb="FF555555"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1B4332"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD0D7D4"/></left>
      <right style="thin"><color rgb="FFD0D7D4"/></right>
      <top style="thin"><color rgb="FFD0D7D4"/></top>
      <bottom style="thin"><color rgb="FFD0D7D4"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="6">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="3" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml)
            writeZipEntry(zip, "_rels/.rels", rootRelsXml)
            writeZipEntry(zip, "xl/workbook.xml", workbookXml)
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml)
            writeZipEntry(zip, "xl/styles.xml", stylesXml)
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", sheetXml)

            if (hasDrawings) {
                val sheetRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/drawing" Target="../drawings/drawing1.xml"/>
</Relationships>"""
                writeZipEntry(zip, "xl/worksheets/_rels/sheet1.xml.rels", sheetRelsXml)
                writeZipEntry(zip, "xl/drawings/drawing1.xml", buildExcelDrawingXml(embeddedImages))
                writeZipEntry(zip, "xl/drawings/_rels/drawing1.xml.rels", buildExcelDrawingRelsXml(embeddedImages))
                embeddedImages.forEach { img ->
                    writeZipBinaryEntry(zip, "xl/media/image${img.id}.jpeg", img.jpegBytes)
                }
            }
        }
        return baos.toByteArray()
    }

    private fun buildExcelDrawingXml(images: List<EmbeddedExcelImage>): String {
        val photoWidthEmu = 457200L  // 36 pt (3:4 ratio)
        val photoHeightEmu = 609600L // 48 pt
        val colOffEmu = 160000L      // Centered within width=11 column
        val rowOffEmu = 63500L       // Centered within height=58 pt row

        val anchors = buildString {
            images.forEach { img ->
                append(
                    """
  <xdr:oneCellAnchor>
    <xdr:from>
      <xdr:col>${img.colZeroBased}</xdr:col>
      <xdr:colOff>$colOffEmu</xdr:colOff>
      <xdr:row>${img.rowZeroBased}</xdr:row>
      <xdr:rowOff>$rowOffEmu</xdr:rowOff>
    </xdr:from>
    <xdr:ext cx="$photoWidthEmu" cy="$photoHeightEmu"/>
    <xdr:pic>
      <xdr:nvPicPr>
        <xdr:cNvPr id="${img.id}" name="Photo_${img.id}"/>
        <xdr:cNvPicPr><a:picLocks noChangeAspect="1"/></xdr:cNvPicPr>
      </xdr:nvPicPr>
      <xdr:blipFill>
        <a:blip r:embed="rId${img.id}"/>
        <a:stretch><a:fillRect/></a:stretch>
      </xdr:blipFill>
      <xdr:spPr>
        <a:xfrm><a:off x="0" y="0"/><a:ext cx="$photoWidthEmu" cy="$photoHeightEmu"/></a:xfrm>
        <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
      </xdr:spPr>
    </xdr:pic>
    <xdr:clientData/>
  </xdr:oneCellAnchor>"""
                )
            }
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<xdr:wsDr xmlns:xdr="http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">$anchors
</xdr:wsDr>"""
    }

    private fun buildExcelDrawingRelsXml(images: List<EmbeddedExcelImage>): String {
        val rels = buildString {
            images.forEach { img ->
                append("""<Relationship Id="rId${img.id}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="../media/image${img.id}.jpeg"/>""")
            }
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  $rels
</Relationships>"""
    }

    private fun formatMemberFieldValue(
        member: ChurchMemberDetail,
        field: MemberExportField,
        lang: AppLanguage,
        includeAgeUnit: Boolean
    ): String {
        val ageUnit = if (lang == AppLanguage.EN) "yrs" else "thn"
        return when (field) {
            MemberExportField.PROFILE_PHOTO -> "-"
            MemberExportField.FULL_NAME -> member.fullName.trim().ifEmpty { "-" }
            MemberExportField.MYKAD -> member.myKadNumber?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
            MemberExportField.PHONE -> member.phoneNumber?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
            MemberExportField.GENDER -> member.resolvedGender().localizedLabel(lang)
            MemberExportField.BIRTH_DATE -> member.birthDate.trim().takeIf { it.isNotEmpty() }
                ?.let { formatBirthDateReadable(it, lang) } ?: "-"
            MemberExportField.AGE -> member.calculatedAge()?.let {
                if (includeAgeUnit) "$it $ageUnit" else it.toString()
            } ?: "-"
            MemberExportField.MARITAL_STATUS -> member.resolvedMaritalStatusLabel(lang)
            MemberExportField.SPOUSE_NAME -> member.spouseName?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
            MemberExportField.BAPTISM_STATUS -> member.resolvedBaptismStatus().localizedLabel(lang)
            MemberExportField.SIB_NUMBER -> member.resolvedSibMembershipLabel(lang)
            MemberExportField.EMAIL -> member.memberEmail?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
        }
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun writeZipBinaryEntry(zip: ZipOutputStream, name: String, bytes: ByteArray) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(bytes)
        zip.closeEntry()
    }

    private fun colLetter(index: Int): String = ('A' + index).toString()

    private fun inlineStringCell(ref: String, rawValue: String, style: Int): String {
        val escaped = rawValue
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
        return """<c r="$ref" t="inlineStr" s="$style"><is><t>$escaped</t></is></c>"""
    }

    internal data class PdfTableLayout(
        val orderedFields: List<MemberExportField>,
        val includePhoto: Boolean,
        val rowHeight: Float,
        val colTitles: List<String>,
        val colWidths: List<Float>
    )

    internal fun computePdfTableLayout(
        selectedFields: Set<MemberExportField>,
        tableWidth: Float,
        lang: AppLanguage = AppLanguageManager.current()
    ): PdfTableLayout {
        val orderedFields = MemberExportField.orderedList(selectedFields)
            .ifEmpty { MemberExportField.orderedList(MemberExportField.defaultSet()) }
        val includePhoto = MemberExportField.PROFILE_PHOTO in orderedFields
        val rowHeight = if (includePhoto) 54f else 24f
        val seqColWidth = 30f
        val photoColWidth = 46f
        val fixedWidth = seqColWidth + (if (includePhoto) photoColWidth else 0f)
        val textFields = orderedFields.filter { it != MemberExportField.PROFILE_PHOTO }
        val totalTextWeight = textFields.sumOf { it.pdfWeight.toDouble() }.toFloat().coerceAtLeast(1f)
        val remainingWidth = (tableWidth - fixedWidth).coerceAtLeast(0f)

        val colTitles = listOf(if (lang == AppLanguage.EN) "No" else "Bil") +
            orderedFields.map { it.pdfHeaderLabel(lang) }
        val colWidths = buildList {
            add(seqColWidth)
            orderedFields.forEach { field ->
                if (field == MemberExportField.PROFILE_PHOTO) {
                    add(photoColWidth)
                } else {
                    add((field.pdfWeight / totalTextWeight) * remainingWidth)
                }
            }
        }
        return PdfTableLayout(
            orderedFields = orderedFields,
            includePhoto = includePhoto,
            rowHeight = rowHeight,
            colTitles = colTitles,
            colWidths = colWidths
        )
    }

    /**
     * Builds a formatted A4 Landscape multi-page PDF report using Android's native PdfDocument.
     * Supports dynamic column selection and renders profile photo thumbnails when selected.
     */
    internal fun buildPdfDocumentBytes(
        members: List<ChurchMemberDetail>,
        selectedFields: Set<MemberExportField> = MemberExportField.defaultSet()
    ): ByteArray {
        val pageWidth = 842
        val pageHeight = 595
        val marginX = 32f
        val topMargin = 38f
        val bottomMargin = 40f
        val headerRowHeight = 26f
        val tableWidth = pageWidth - marginX * 2f

        val lang = AppLanguageManager.current()
        val layout = computePdfTableLayout(selectedFields, tableWidth, lang)
        val orderedFields = layout.orderedFields
        val includePhoto = layout.includePhoto
        val rowHeight = layout.rowHeight
        val colTitles = layout.colTitles
        val colWidths = layout.colWidths

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(27, 67, 50)
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(85, 95, 90)
            textSize = 10f
        }
        val headerBgPaint = Paint().apply {
            color = Color.rgb(27, 67, 50)
            style = Paint.Style.FILL
        }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.0f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val zebraBgPaint = Paint().apply {
            color = Color.rgb(244, 247, 245)
            style = Paint.Style.FILL
        }
        val cellTextSize = if (orderedFields.size >= 10) 8.0f else 9.0f
        val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 32, 30)
            textSize = cellTextSize
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(208, 215, 212)
            strokeWidth = 0.7f
            style = Paint.Style.STROKE
        }
        val placeholderBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(225, 237, 230)
            style = Paint.Style.FILL
        }
        val placeholderInitialsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(27, 67, 50)
            textSize = 11f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(110, 118, 114)
            textSize = 9f
        }

        val now = Date()
        val exportTimestamp = "${SimpleDateFormat("dd MMM yyyy", lang.locale).format(now)}, ${SimpleDateFormat("h:mm a", Locale.US).format(now)}"
        val firstPageStartY = topMargin + 52f
        val otherPageStartY = topMargin + 24f
        val maxContentY = pageHeight - bottomMargin

        val firstPageCapacity = ((maxContentY - firstPageStartY - headerRowHeight) / rowHeight).toInt().coerceAtLeast(1)
        val nextPageCapacity = ((maxContentY - otherPageStartY - headerRowHeight) / rowHeight).toInt().coerceAtLeast(1)

        val pages = mutableListOf<List<Pair<Int, ChurchMemberDetail>>>()
        val indexedMembers = members.mapIndexed { idx, m -> (idx + 1) to m }
        if (indexedMembers.isEmpty()) {
            pages.add(emptyList())
        } else {
            var cursor = 0
            while (cursor < indexedMembers.size) {
                val cap = if (pages.isEmpty()) firstPageCapacity else nextPageCapacity
                val end = (cursor + cap).coerceAtMost(indexedMembers.size)
                pages.add(indexedMembers.subList(cursor, end))
                cursor = end
            }
        }

        val pdf = PdfDocument()
        try {
            pages.forEachIndexed { pageIndex, pageRows ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas

                var currentY = topMargin
                if (pageIndex == 0) {
                    canvas.drawText(
                        AppLanguageManager.tr("SENARAI AHLI JEMAAT SIB TOBURON", "SIB TOBURON CONGREGATION MEMBERS LIST"),
                        marginX,
                        currentY + 14f,
                        titlePaint
                    )
                    canvas.drawText(
                        AppLanguageManager.tr(
                            "Dieksport pada: $exportTimestamp   •   Jumlah Ahli Berdaftar: ${members.size}",
                            "Exported on: $exportTimestamp   •   Total Registered Members: ${members.size}"
                        ),
                        marginX,
                        currentY + 32f,
                        subtitlePaint
                    )
                    currentY = firstPageStartY
                } else {
                    canvas.drawText(
                        AppLanguageManager.tr(
                            "Senarai Ahli Jemaat SIB Toburon (Sambungan)",
                            "SIB Toburon Congregation Members List (Continued)"
                        ),
                        marginX,
                        currentY + 12f,
                        subtitlePaint
                    )
                    currentY = otherPageStartY
                }

                // Draw Table Header
                canvas.drawRect(marginX, currentY, marginX + tableWidth, currentY + headerRowHeight, headerBgPaint)
                var xCursor = marginX
                colTitles.forEachIndexed { idx, colTitle ->
                    canvas.drawText(
                        ellipsizeText(colTitle, headerTextPaint, (colWidths[idx] - 8f).coerceAtLeast(10f)),
                        xCursor + 4f,
                        currentY + 16.5f,
                        headerTextPaint
                    )
                    xCursor += colWidths[idx]
                }
                currentY += headerRowHeight

                // Draw Rows
                pageRows.forEachIndexed { rowInPage, (seqNo, member) ->
                    if (rowInPage % 2 == 1) {
                        canvas.drawRect(marginX, currentY, marginX + tableWidth, currentY + rowHeight, zebraBgPaint)
                    }
                    canvas.drawRect(marginX, currentY, marginX + tableWidth, currentY + rowHeight, borderPaint)

                    var cellX = marginX
                    val textCenterBaselineY = currentY + (rowHeight / 2f) + (cellTextSize * 0.35f)

                    // Col 0: Sequence number
                    canvas.drawText(
                        seqNo.toString(),
                        cellX + 5f,
                        textCenterBaselineY,
                        cellTextPaint
                    )
                    cellX += colWidths[0]
                    canvas.drawLine(cellX, currentY, cellX, currentY + rowHeight, borderPaint)

                    // Dynamic selected fields
                    orderedFields.forEachIndexed { fieldIdx, field ->
                        val colWidth = colWidths[fieldIdx + 1]
                        if (field == MemberExportField.PROFILE_PHOTO) {
                            val thumbW = 34f
                            val thumbH = 44f
                            val left = cellX + ((colWidth - thumbW) / 2f)
                            val top = currentY + ((rowHeight - thumbH) / 2f)
                            val dst = RectF(left, top, left + thumbW, top + thumbH)
                            val bmp = decodeBase64Bitmap(member.passportPhotoBase64)
                            if (bmp != null) {
                                drawBitmapCenterCroppedInRoundedRect(canvas, bmp, dst, 4f)
                                bmp.recycle()
                            } else {
                                canvas.drawRoundRect(dst, 4f, 4f, placeholderBgPaint)
                                val initials = member.fullName
                                    .trim()
                                    .split(Regex("\\s+"))
                                    .filter { it.isNotEmpty() }
                                    .take(2)
                                    .joinToString("") { it.first().uppercaseChar().toString() }
                                    .ifEmpty { "ST" }
                                canvas.drawText(initials, dst.centerX(), dst.centerY() + 4f, placeholderInitialsPaint)
                            }
                            canvas.drawRoundRect(dst, 4f, 4f, borderPaint)
                        } else {
                            val maxTextW = (colWidth - 8f).coerceAtLeast(10f)
                            val value = formatMemberFieldValue(member, field, lang, includeAgeUnit = true)
                            if (includePhoto) {
                                val lines = wrapText(value, cellTextPaint, maxTextW).take(3)
                                val lineHeight = cellTextSize + 3.0f
                                val blockH = lines.size * lineHeight
                                var lineY = currentY + ((rowHeight - blockH) / 2f) + cellTextSize
                                lines.forEachIndexed { i, line ->
                                    val rendered = if (i == lines.lastIndex && lines.size == 3) {
                                        ellipsizeText(line, cellTextPaint, maxTextW)
                                    } else {
                                        line
                                    }
                                    canvas.drawText(rendered, cellX + 4f, lineY, cellTextPaint)
                                    lineY += lineHeight
                                }
                            } else {
                                canvas.drawText(
                                    ellipsizeText(value, cellTextPaint, maxTextW),
                                    cellX + 4f,
                                    textCenterBaselineY,
                                    cellTextPaint
                                )
                            }
                        }

                        cellX += colWidth
                        if (fieldIdx < orderedFields.lastIndex) {
                            canvas.drawLine(cellX, currentY, cellX, currentY + rowHeight, borderPaint)
                        }
                    }
                    currentY += rowHeight
                }

                // Footer
                canvas.drawText(
                    AppLanguageManager.tr(
                        "SIB Toburon • Dokumen Rasmi Pengurusan Admin",
                        "SIB Toburon • Official Admin Directory Report"
                    ),
                    marginX,
                    pageHeight - 18f,
                    footerPaint
                )
                val pageLabel = AppLanguageManager.tr(
                    "Halaman ${pageIndex + 1} / ${pages.size}",
                    "Page ${pageIndex + 1} / ${pages.size}"
                )
                val pageLabelWidth = footerPaint.measureText(pageLabel)
                canvas.drawText(
                    pageLabel,
                    pageWidth - marginX - pageLabelWidth,
                    pageHeight - 18f,
                    footerPaint
                )

                pdf.finishPage(page)
            }

            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos)
            return baos.toByteArray()
        } finally {
            pdf.close()
        }
    }

    /**
     * Builds an A4 Portrait CV / Resume-style Member Profile PDF for an individual church member.
     */
    internal fun buildMemberCvPdfBytes(
        context: Context,
        member: ChurchMemberDetail
    ): ByteArray {
        val pageWidth = 595
        val pageHeight = 842
        val headerHeight = 144f
        val goldBarHeight = 4f
        val bodyTop = headerHeight + goldBarHeight
        val footerTop = 804f

        val pineDeep = Color.rgb(16, 46, 38)
        val pineMid = Color.rgb(27, 67, 50)
        val goldAccent = Color.rgb(212, 175, 55)
        val goldLight = Color.rgb(243, 217, 139)
        val dividerColor = Color.rgb(210, 219, 214)
        val textDark = Color.rgb(24, 30, 27)
        val textMuted = Color.rgb(90, 102, 96)
        val badgeBg = Color.rgb(225, 240, 232)

        val lang = AppLanguageManager.current()
        val now = Date()
        val exportTimestamp = "${SimpleDateFormat("dd MMM yyyy", lang.locale).format(now)}, ${SimpleDateFormat("h:mm a", Locale.US).format(now)}"
        val displayName = member.fullName.trim().ifEmpty {
            AppLanguageManager.tr("Ahli Jemaat SIB Toburon", "SIB Toburon Member")
        }
        val sibLabel = member.resolvedSibMembershipLabel(lang)
        val hasSib = !member.sibMembershipNumber.isNullOrBlank()
        val myKadDisplay = member.myKadNumber?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
        val phoneDisplay = member.phoneNumber?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
        val birthDisplay = member.birthDate.trim().takeIf { it.isNotEmpty() }
            ?.let { formatBirthDateReadable(it, lang) } ?: "-"
        val ageValue = member.calculatedAge()
        val ageDisplay = ageValue?.let {
            if (lang == AppLanguage.EN) "$it years old" else "$it tahun"
        } ?: "-"
        val genderDisplay = member.resolvedGender().localizedLabel(lang)
        val maritalDisplay = member.resolvedMaritalStatusLabel(lang)
        val isMarried = member.resolvedMaritalStatus() == MaritalStatus.BERKAHWIN
        val spouseValue = member.spouseName?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
        val baptismStatus = member.resolvedBaptismStatus()
        val isBaptized = baptismStatus == BaptismStatus.DIBAPTIS
        val baptismDisplay = baptismStatus.localizedLabel(lang)
        val emailDisplay = member.memberEmail?.trim()?.takeIf { it.isNotEmpty() }
            ?: AppLanguageManager.tr("Belum dipautkan", "Not linked yet")

        val pdf = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            // 1. Page background
            val whitePaint = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), whitePaint)

            val borderLinePaint = Paint().apply {
                color = dividerColor
                strokeWidth = 0.9f
                style = Paint.Style.STROKE
            }

            // 3. Top Executive CV Header Banner
            val headerPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, pageWidth.toFloat(), headerHeight,
                    pineDeep, pineMid, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), headerHeight, headerPaint)

            // Subtle decorative watermark circle in top-right of banner
            val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(18, 255, 255, 255)
                style = Paint.Style.FILL
            }
            canvas.drawCircle(pageWidth - 36f, 24f, 88f, watermarkPaint)

            // Gold accent stripe
            val goldBarPaint = Paint().apply { color = goldAccent; style = Paint.Style.FILL }
            canvas.drawRect(0f, headerHeight, pageWidth.toFloat(), bodyTop, goldBarPaint)

            // 4. Passport Portrait (Top-Left inside Header)
            val photoRect = RectF(26f, 18f, 112f, 128f) // 86 x 110 pt (~3:4)
            val photoFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(photoRect, 9f, 9f, photoFramePaint)

            val innerPhotoRect = RectF(
                photoRect.left + 2.5f,
                photoRect.top + 2.5f,
                photoRect.right - 2.5f,
                photoRect.bottom - 2.5f
            )
            val passportBitmap = decodeBase64Bitmap(member.passportPhotoBase64)
            if (passportBitmap != null) {
                drawBitmapCenterCroppedInRoundedRect(canvas, passportBitmap, innerPhotoRect, 7f)
                passportBitmap.recycle()
            } else {
                val placeholderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(225, 237, 230)
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(innerPhotoRect, 7f, 7f, placeholderBg)
                val initials = displayName
                    .split(Regex("\\s+"))
                    .filter { it.isNotEmpty() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }
                    .ifEmpty { "ST" }
                val initialsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = pineMid
                    textSize = 24f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText(initials, innerPhotoRect.centerX(), innerPhotoRect.centerY() + 4f, initialsPaint)
                val noPhotoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = textMuted
                    textSize = 7.5f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText(
                    AppLanguageManager.tr("TIADA FOTO", "NO PHOTO"),
                    innerPhotoRect.centerX(),
                    innerPhotoRect.bottom - 12f,
                    noPhotoPaint
                )
            }

            // 5. Church Emblem (Top-Right inside Header)
            val emblemBitmap = runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.sib_toburon_logo)
            }.getOrNull()
            if (emblemBitmap != null) {
                val emblemRect = RectF(pageWidth - 68f, 18f, pageWidth - 26f, 60f)
                val emblemBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
                canvas.drawOval(emblemRect, emblemBgPaint)
                val emblemInner = RectF(emblemRect.left + 2f, emblemRect.top + 2f, emblemRect.right - 2f, emblemRect.bottom - 2f)
                drawBitmapCenterCroppedInRoundedRect(canvas, emblemBitmap, emblemInner, 20f)
                val emblemStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = goldLight
                    style = Paint.Style.STROKE
                    strokeWidth = 1.4f
                }
                canvas.drawOval(emblemRect, emblemStroke)
                emblemBitmap.recycle()
            }

            // 6. Header Text (Member Name & Badges)
            val headerTextLeft = 130f
            val headerMaxWidth = pageWidth - 82f - headerTextLeft
            val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = goldLight
                textSize = 8.5f
                letterSpacing = 0.08f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(
                AppLanguageManager.tr(
                    "GEREJA SIB TOBURON  •  MAKLUMAT AHLI",
                    "SIB TOBURON CHURCH  •  MEMBER INFORMATION"
                ),
                headerTextLeft,
                32f,
                eyebrowPaint
            )

            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val nameLines = wrapText(displayName, namePaint, headerMaxWidth).take(2)
            var nameY = 58f
            nameLines.forEachIndexed { idx, line ->
                val text = if (idx == 1 && nameLines.size == 2) {
                    ellipsizeText(line, namePaint, headerMaxWidth)
                } else {
                    line
                }
                canvas.drawText(text, headerTextLeft, nameY, namePaint)
                nameY += 23f
            }

            // Header Pill Badges (SIB No. + Baptism Status)
            val badgeY = (nameY + 4f).coerceAtMost(106f)
            val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pineDeep
                textSize = 8.8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val sibChipText = if (hasSib) "SIB: $sibLabel" else AppLanguageManager.tr("NO. SIB: Belum ada", "SIB NO: Unassigned")
            val sibChipWidth = pillTextPaint.measureText(sibChipText) + 18f
            val sibChipRect = RectF(headerTextLeft, badgeY, headerTextLeft + sibChipWidth, badgeY + 19f)
            val goldChipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldLight; style = Paint.Style.FILL }
            canvas.drawRoundRect(sibChipRect, 9.5f, 9.5f, goldChipPaint)
            canvas.drawText(sibChipText, sibChipRect.left + 9f, sibChipRect.top + 13f, pillTextPaint)

            val statusChipText = baptismDisplay
            val statusChipX = sibChipRect.right + 8f
            val availableStatusW = (pageWidth - 26f - statusChipX - 18f).coerceAtLeast(60f)
            val fittedStatusText = ellipsizeText(statusChipText, pillTextPaint, availableStatusW)
            val statusChipW = pillTextPaint.measureText(fittedStatusText) + 18f
            val statusChipRect = RectF(statusChipX, badgeY, statusChipX + statusChipW, badgeY + 19f)
            val statusChipBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isBaptized) badgeBg else Color.argb(46, 255, 255, 255)
                style = Paint.Style.FILL
            }
            val statusChipTextPaint = Paint(pillTextPaint).apply {
                color = if (isBaptized) pineDeep else Color.WHITE
            }
            canvas.drawRoundRect(statusChipRect, 9.5f, 9.5f, statusChipBg)
            canvas.drawText(fittedStatusText, statusChipRect.left + 9f, statusChipRect.top + 13f, statusChipTextPaint)

            // 7. FULL-WIDTH MAIN CV BODY
            val mainX = 30f
            val mainRight = pageWidth - 30f
            val mainW = mainRight - mainX // 535f
            var mainY = bodyTop + 28f

            val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textMuted
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 10.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }

            // Section 1: Personal Details
            mainY = drawCvSectionHeader(
                canvas,
                title = AppLanguageManager.tr("BUTIRAN PERIBADI", "PERSONAL DETAILS"),
                x = mainX, y = mainY, width = mainW,
                pineColor = pineDeep, goldColor = goldAccent, ruleColor = dividerColor
            )
            mainY = drawDetailKeyValueRow(
                canvas, mainX, mainY, mainW,
                AppLanguageManager.tr("Nama Penuh", "Full Name"),
                displayName, rowLabelPaint, rowValuePaint, dividerColor
            )
            mainY = drawDetailKeyValueRow(
                canvas, mainX, mainY, mainW,
                AppLanguageManager.tr("No. MyKad", "MyKad No."),
                myKadDisplay, rowLabelPaint, rowValuePaint, dividerColor
            )
            mainY = drawDetailKeyValueRow(
                canvas, mainX, mainY, mainW,
                AppLanguageManager.tr("No. Tel", "Tel. No."),
                phoneDisplay, rowLabelPaint, rowValuePaint, dividerColor
            )
            mainY = drawDetailKeyValueRow(
                canvas, mainX, mainY, mainW,
                AppLanguageManager.tr("Tarikh Lahir", "Date of Birth"),
                birthDisplay, rowLabelPaint, rowValuePaint, dividerColor
            )
            mainY = drawDetailKeyValueRow(
                canvas, mainX, mainY, mainW,
                AppLanguageManager.tr("Umur", "Age"),
                ageDisplay, rowLabelPaint, rowValuePaint, dividerColor
            )
            val hasSpouseRow = isMarried || !member.spouseName.isNullOrBlank()
            mainY = drawDetailKeyValueRow(
                canvas, mainX, mainY, mainW,
                AppLanguageManager.tr("Jantina", "Gender"),
                genderDisplay, rowLabelPaint, rowValuePaint, dividerColor
            )
            mainY = drawDetailKeyValueRow(
                canvas, mainX, mainY, mainW,
                AppLanguageManager.tr("Status Perkahwinan", "Marital Status"),
                maritalDisplay, rowLabelPaint, rowValuePaint, dividerColor,
                drawBottomDivider = hasSpouseRow
            )
            if (hasSpouseRow) {
                mainY = drawDetailKeyValueRow(
                    canvas, mainX, mainY, mainW,
                    member.resolvedSpouseFieldLabel(lang),
                    spouseValue, rowLabelPaint, rowValuePaint, dividerColor,
                    drawBottomDivider = false
                )
            }
            mainY += 18f

            // Section 2: Spiritual & Church Membership Record
            mainY = drawCvSectionHeader(
                canvas,
                title = AppLanguageManager.tr("REKOD KEROHANIAN & KEANGGOTAAN", "SPIRITUAL & MEMBERSHIP RECORD"),
                x = mainX, y = mainY, width = mainW,
                pineColor = pineDeep, goldColor = goldAccent, ruleColor = dividerColor
            )
            mainY = drawDetailKeyValueRow(
                canvas, mainX, mainY, mainW,
                AppLanguageManager.tr("Status Baptisan", "Baptism Status"),
                baptismDisplay, rowLabelPaint, rowValuePaint, dividerColor
            )
            mainY = drawDetailKeyValueRow(
                canvas, mainX, mainY, mainW,
                AppLanguageManager.tr("No. Keanggotaan SIB", "SIB Membership No."),
                sibLabel, rowLabelPaint, rowValuePaint, dividerColor
            )
            drawDetailKeyValueRow(
                canvas, mainX, mainY, mainW,
                AppLanguageManager.tr("Akaun Google Terpaut", "Linked Google Account"),
                emailDisplay, rowLabelPaint, rowValuePaint, dividerColor,
                drawBottomDivider = false
            )

            // 9. Document Footer
            canvas.drawLine(0f, footerTop, pageWidth.toFloat(), footerTop, borderLinePaint)
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textMuted
                textSize = 8.5f
            }
            canvas.drawText(
                AppLanguageManager.tr(
                    "Gereja SIB Toburon  •  Dokumen Maklumat Ahli Rasmi",
                    "SIB Toburon Church  •  Official Member Information Document"
                ),
                26f,
                footerTop + 22f,
                footerPaint
            )
            val rightFooter = AppLanguageManager.tr(
                "Dieksport: $exportTimestamp   •   Halaman 1 / 1",
                "Exported: $exportTimestamp   •   Page 1 / 1"
            )
            val rightFooterW = footerPaint.measureText(rightFooter)
            canvas.drawText(rightFooter, pageWidth - 26f - rightFooterW, footerTop + 22f, footerPaint)

            pdf.finishPage(page)

            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos)
            return baos.toByteArray()
        } finally {
            pdf.close()
        }
    }

    private fun drawCvSectionHeader(
        canvas: android.graphics.Canvas,
        title: String,
        x: Float,
        y: Float,
        width: Float,
        pineColor: Int,
        goldColor: Int,
        ruleColor: Int
    ): Float {
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pineColor
            textSize = 11f
            letterSpacing = 0.05f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(title, x, y, headerPaint)
        val ruleY = y + 6f
        canvas.drawLine(x, ruleY, x + width, ruleY, Paint().apply { color = ruleColor; strokeWidth = 0.9f })
        canvas.drawLine(x, ruleY, x + 52f, ruleY, Paint().apply { color = goldColor; strokeWidth = 2.2f })
        return y + 24f
    }

    private fun drawDetailKeyValueRow(
        canvas: android.graphics.Canvas,
        x: Float,
        startY: Float,
        width: Float,
        label: String,
        value: String,
        labelPaint: Paint,
        valuePaint: Paint,
        dividerColor: Int,
        drawBottomDivider: Boolean = true
    ): Float {
        val labelColWidth = width * 0.36f
        val valueX = x + labelColWidth + 12f
        val valueWidth = width - labelColWidth - 12f

        canvas.drawText(ellipsizeText(label, labelPaint, labelColWidth), x, startY, labelPaint)
        val lines = wrapText(value.ifBlank { "-" }, valuePaint, valueWidth).take(3)
        var y = startY
        lines.forEach { line ->
            canvas.drawText(line, valueX, y, valuePaint)
            y += 14.5f
        }
        val rowBottom = y - 1f
        if (drawBottomDivider) {
            canvas.drawLine(
                x, rowBottom, x + width, rowBottom,
                Paint().apply { color = dividerColor; strokeWidth = 0.6f }
            )
        }
        return rowBottom + 15f
    }

    private fun decodeBase64Bitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val cleaned = base64.substringAfter("base64,", base64).trim()
            val bytes = Base64.decode(cleaned, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun encodePassportThumbnailJpeg(
        base64: String?,
        targetWidth: Int,
        targetHeight: Int
    ): ByteArray? {
        val src = decodeBase64Bitmap(base64) ?: return null
        return try {
            val thumb = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(thumb)
            canvas.drawColor(Color.WHITE)
            val dst = RectF(0f, 0f, targetWidth.toFloat(), targetHeight.toFloat())
            drawBitmapCenterCroppedInRoundedRect(canvas, src, dst, 0f)
            val out = ByteArrayOutputStream()
            val ok = thumb.compress(Bitmap.CompressFormat.JPEG, 82, out)
            thumb.recycle()
            if (ok && out.size() > 0) out.toByteArray() else null
        } catch (_: Exception) {
            null
        } finally {
            src.recycle()
        }
    }

    private fun drawBitmapCenterCroppedInRoundedRect(
        canvas: android.graphics.Canvas,
        bitmap: Bitmap,
        dst: RectF,
        cornerRadius: Float
    ) {
        if (bitmap.width <= 0 || bitmap.height <= 0) return
        val dstRatio = dst.width() / dst.height()
        val srcRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bitmap.height * dstRatio).toInt().coerceAtLeast(1)
            val left = ((bitmap.width - cropW) / 2).coerceAtLeast(0)
            Rect(left, 0, (left + cropW).coerceAtMost(bitmap.width), bitmap.height)
        } else {
            val cropH = (bitmap.width / dstRatio).toInt().coerceAtLeast(1)
            val top = ((bitmap.height - cropH) / 2).coerceAtLeast(0)
            Rect(0, top, bitmap.width, (top + cropH).coerceAtMost(bitmap.height))
        }
        canvas.save()
        val clipPath = Path().apply {
            addRoundRect(dst, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, srcRect, dst, bitmapPaint)
        canvas.restore()
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return listOf("-")
        val result = mutableListOf<String>()
        val words = trimmed.split(Regex("\\s+"))
        var currentLine = StringBuilder()

        fun flushLine() {
            if (currentLine.isNotEmpty()) {
                result.add(currentLine.toString())
                currentLine = StringBuilder()
            }
        }

        words.forEach { word ->
            val candidate = if (currentLine.isEmpty()) word else "${currentLine} $word"
            if (paint.measureText(candidate) <= maxWidth) {
                currentLine.clear()
                currentLine.append(candidate)
            } else {
                flushLine()
                if (paint.measureText(word) <= maxWidth) {
                    currentLine.append(word)
                } else {
                    // Break extra-long tokens (such as emails or long IDs) cleanly
                    var chunk = StringBuilder()
                    word.forEach { ch ->
                        val next = chunk.toString() + ch
                        if (paint.measureText(next) <= maxWidth || chunk.isEmpty()) {
                            chunk.append(ch)
                        } else {
                            result.add(chunk.toString())
                            chunk = StringBuilder().append(ch)
                        }
                    }
                    if (chunk.isNotEmpty()) {
                        currentLine.append(chunk.toString())
                    }
                }
            }
        }
        flushLine()
        return if (result.isEmpty()) listOf("-") else result
    }

    private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + ellipsis
    }
}
