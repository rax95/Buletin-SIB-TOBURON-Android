package com.example

import com.example.data.ChurchSchedule
import com.example.ui.components.IBADAH_AHAD_SIBTT_TITLE
import com.example.ui.components.IbadahAhadSibttField
import com.example.ui.components.buildIbadahAhadSibttDescription
import com.example.ui.components.extractIbadahAhadSibttDisplayData
import com.example.ui.components.formatScheduleForShareCopy
import com.example.ui.components.formatScheduleTitleDisplay
import com.example.ui.components.parseIbadahAhadSibttDescription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleFormatUtilsTest {

    @Test
    fun ibadahAhadSibtt_buildAndParse_preservesAll15FieldsAndMultilineContent() {
        val input = mapOf(
            IbadahAhadSibttField.MC to "Pn. Anna",
            IbadahAhadSibttField.WORSHIP_LEADER to "En. David",
            IbadahAhadSibttField.PENGKHOTBAH to "Pdt. Markus",
            IbadahAhadSibttField.DOA_PEMBUKAAN to "Dkn. Lukas",
            IbadahAhadSibttField.PENGAKUAN_IMAN to "Pn. Ruth",
            IbadahAhadSibttField.DOA_KOLEKTEE to "En. Samuel",
            IbadahAhadSibttField.PEMBACAAN_FIRMAN to "Sdri. Grace",
            IbadahAhadSibttField.PEMBERKATAN_PKK to "Pdt. Markus",
            IbadahAhadSibttField.KESAKSIAN to "",
            IbadahAhadSibttField.PEMUZIK to "Pasukan Muzik A",
            IbadahAhadSibttField.PENARI_REBANA to "-",
            IbadahAhadSibttField.MULTIMEDIA to "Sdr. Daniel",
            IbadahAhadSibttField.DOA_PENANGGUHAN to "Pdt. Markus",
            IbadahAhadSibttField.LAPORAN_PERSEMBAHAN to "Umum: RM500\nMisi: RM200",
            IbadahAhadSibttField.PENGUMUMAN to "1. Gotong-royong Sabtu\n2. Mesyuarat AJK"
        )

        val built = buildIbadahAhadSibttDescription(input)
        assertTrue(built.contains("🎤 *MC*\nPn. Anna"))
        assertTrue(built.contains("💬 *Kesaksian*\n-"))
        assertTrue(built.contains("💰📊 *Laporan Pungutan Persembahan*\nUmum: RM500\nMisi: RM200"))
        assertTrue(built.contains("📢 *Pengumuman*\n1. Gotong-royong Sabtu\n2. Mesyuarat AJK"))

        val parsed = parseIbadahAhadSibttDescription(built)
        assertNotNull(parsed)
        assertEquals("Pn. Anna", parsed!![IbadahAhadSibttField.MC])
        assertEquals("", parsed[IbadahAhadSibttField.KESAKSIAN])
        assertEquals("", parsed[IbadahAhadSibttField.PENARI_REBANA])
        assertEquals("Umum: RM500\nMisi: RM200", parsed[IbadahAhadSibttField.LAPORAN_PERSEMBAHAN])
        assertEquals("1. Gotong-royong Sabtu\n2. Mesyuarat AJK", parsed[IbadahAhadSibttField.PENGUMUMAN])
    }

    @Test
    fun parseIbadahAhadSibttDescription_returnsNullForStandardDescriptions() {
        assertNull(parseIbadahAhadSibttDescription("Ibadah umum dan persekutuan doa bersama jemaat."))
    }

    @Test
    fun formatScheduleForShareCopy_formatsIbadahAndStandardSchedulesCleanly() {
        val desc = buildIbadahAhadSibttDescription(
            mapOf(
                IbadahAhadSibttField.MC to "Pn. Anna",
                IbadahAhadSibttField.PENGKHOTBAH to "Pdt. Markus"
            )
        )
        val ibadahSchedule = ChurchSchedule(
            id = "s1",
            title = IBADAH_AHAD_SIBTT_TITLE,
            description = desc,
            dateLabel = "Ahad, 06 Dis 2026",
            timeLabel = "8:00 AM - 10:00 AM",
            location = "Gereja SIB Toburon Tengah",
            speaker = "Penyelaras Lama"
        )

        val copiedIbadah = formatScheduleForShareCopy(ibadahSchedule)
        assertTrue(copiedIbadah.startsWith(IBADAH_AHAD_SIBTT_TITLE))
        assertTrue(copiedIbadah.contains("📅 Ahad, 06 Dis 2026"))
        assertTrue(copiedIbadah.contains("⏰ 8:00 AM - 10:00 AM"))
        assertTrue(copiedIbadah.contains("📍 Gereja SIB Toburon Tengah"))
        assertTrue(copiedIbadah.contains("🎤 *MC*\nPn. Anna"))
        // Should not emit separate speaker/coordinator line for Ibadah Ahad SIBTT schedules
        assertFalse(copiedIbadah.contains("👤"))

        val standardSchedule = ChurchSchedule(
            id = "s2",
            title = "Persekutuan Doa",
            description = "Doa syafaat untuk gereja dan komuniti.",
            dateLabel = "Rabu, 09 Dis 2026",
            timeLabel = "7:30 PM",
            location = "Bilik Doa",
            speaker = "Dkn. Yohanes"
        )
        val copiedStandard = formatScheduleForShareCopy(standardSchedule)
        assertTrue(copiedStandard.contains("👤 Dkn. Yohanes"))
        assertTrue(copiedStandard.contains("Doa syafaat untuk gereja dan komuniti."))
    }

    @Test
    fun extractIbadahAhadSibttDisplayData_separatesRoleGridAndMultilineCardsAndCleansTitle() {
        assertEquals("⛪ IBADAH AHAD SIBTT ⛪", formatScheduleTitleDisplay(IBADAH_AHAD_SIBTT_TITLE))

        val parsed = parseIbadahAhadSibttDescription(
            buildIbadahAhadSibttDescription(
                mapOf(
                    IbadahAhadSibttField.MC to "Pn. Anna",
                    IbadahAhadSibttField.WORSHIP_LEADER to "En. David",
                    IbadahAhadSibttField.PENGKHOTBAH to "Pdt. Markus",
                    IbadahAhadSibttField.KESAKSIAN to "",
                    IbadahAhadSibttField.PENARI_REBANA to "-",
                    IbadahAhadSibttField.LAPORAN_PERSEMBAHAN to "Umum: RM500",
                    IbadahAhadSibttField.PENGUMUMAN to "Gotong-royong Sabtu"
                )
            )
        )!!

        val display = extractIbadahAhadSibttDisplayData(parsed)
        assertEquals(
            listOf(
                IbadahAhadSibttField.MC to "Pn. Anna",
                IbadahAhadSibttField.WORSHIP_LEADER to "En. David",
                IbadahAhadSibttField.PENGKHOTBAH to "Pdt. Markus"
            ),
            display.gridRoleItems
        )
        assertEquals(
            listOf(
                IbadahAhadSibttField.LAPORAN_PERSEMBAHAN to "Umum: RM500",
                IbadahAhadSibttField.PENGUMUMAN to "Gotong-royong Sabtu"
            ),
            display.fullWidthItems
        )
    }
}
