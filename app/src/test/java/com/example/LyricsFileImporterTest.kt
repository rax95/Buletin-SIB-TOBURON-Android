package com.example

import com.example.data.LyricsFileImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LyricsFileImporterTest {

    @Test
    fun parseLyricsFromText_multipleSongsWithSeparatorsAndOptionalMetadata() {
        val raw = """
            Tuhan Adalah Gembalaku
            Key: G • Worship

            Tuhan adalah gembalaku
            Takkan kekurangan aku

            Ia membaringkan aku
            Di padang yang berumput hijau

            ===

            Kasih-Mu Tiada Tandingnya

            Kasih-Mu ya Tuhan
            Mengalir dalam hidupku
        """.trimIndent()

        val result = LyricsFileImporter.parseLyricsFromText(raw)
        assertEquals(2, result.size)

        assertEquals("Tuhan Adalah Gembalaku", result[0].title)
        assertEquals("Key: G • Worship", result[0].subtitle)
        assertTrue(result[0].content.contains("Tuhan adalah gembalaku"))
        assertTrue(result[0].content.contains("Di padang yang berumput hijau"))

        assertEquals("Kasih-Mu Tiada Tandingnya", result[1].title)
        assertNull(result[1].subtitle)
        assertEquals("Kasih-Mu ya Tuhan\nMengalir dalam hidupku", result[1].content)
    }

    @Test
    fun parseLyricsFromText_singleSongWithoutSeparator() {
        val raw = """
            Amazing Grace
            Artis: John Newton
            Amazing grace how sweet the sound
            That saved a wretch like me
        """.trimIndent()

        val result = LyricsFileImporter.parseLyricsFromText(raw)
        assertEquals(1, result.size)
        assertEquals("Amazing Grace", result[0].title)
        assertEquals("Artis: John Newton", result[0].subtitle)
        assertEquals(
            "Amazing grace how sweet the sound\nThat saved a wretch like me",
            result[0].content
        )
    }

    @Test
    fun parseLyricsFromDocxBytes_headingStylesSplitMultipleSongsAndPreserveSoftBreaks() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p>
                  <w:pPr><w:pStyle w:val="Title"/></w:pPr>
                  <w:r><w:t>KOLEKSI LIRIK</w:t></w:r>
                </w:p>
                <w:p>
                  <w:pPr><w:pStyle w:val="Heading1"/></w:pPr>
                  <w:r><w:t>Sungguh Besar Kau Allahku</w:t></w:r>
                </w:p>
                <w:p>
                  <w:r><w:t>Key: A</w:t></w:r>
                </w:p>
                <w:p>
                  <w:r><w:t>Bila ku pandang bintang di langit</w:t><w:br/><w:t>Dan dengar guruh menderu</w:t></w:r>
                </w:p>
                <w:p>
                  <w:pPr><w:pStyle w:val="Heading1"/></w:pPr>
                  <w:r><w:t>Bersyukur Selalu</w:t></w:r>
                </w:p>
                <w:p>
                  <w:r><w:t>Ku naikkan syukur kepada-Mu</w:t></w:r>
                </w:p>
              </w:body>
            </w:document>
        """.trimIndent()

        val docxBytes = buildDocxBytes(xml)
        val result = LyricsFileImporter.parseLyricsFromDocxBytes(docxBytes)

        assertEquals(2, result.size)
        assertEquals("Sungguh Besar Kau Allahku", result[0].title)
        assertEquals("Key: A", result[0].subtitle)
        assertEquals(
            "Bila ku pandang bintang di langit\nDan dengar guruh menderu",
            result[0].content
        )
        assertEquals("Bersyukur Selalu", result[1].title)
        assertNull(result[1].subtitle)
        assertEquals("Ku naikkan syukur kepada-Mu", result[1].content)
    }

    @Test
    fun parseLyricsFromDocxBytes_separatorLinesInsideParagraphsAlsoWork() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p><w:r><w:t>Lagu Pertama</w:t></w:r></w:p>
                <w:p><w:r><w:t>Baris satu</w:t></w:r></w:p>
                <w:p><w:r><w:t>===</w:t></w:r></w:p>
                <w:p><w:r><w:t>Lagu Kedua</w:t></w:r></w:p>
                <w:p><w:r><w:t>Baris dua</w:t></w:r></w:p>
              </w:body>
            </w:document>
        """.trimIndent()

        val result = LyricsFileImporter.parseLyricsFromDocxBytes(buildDocxBytes(xml))
        assertEquals(2, result.size)
        assertEquals("Lagu Pertama", result[0].title)
        assertEquals("Baris satu", result[0].content)
        assertEquals("Lagu Kedua", result[1].title)
        assertEquals("Baris dua", result[1].content)
    }

    private fun buildDocxBytes(documentXml: String): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("word/document.xml"))
            zip.write(documentXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return out.toByteArray()
    }
}
