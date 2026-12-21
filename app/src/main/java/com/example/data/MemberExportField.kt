package com.example.data

import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageManager

/**
 * Selectable member detail columns for admin member list exports (Excel & PDF).
 */
enum class MemberExportField(
    val excelColumnWidth: Int,
    val pdfWeight: Float,
    val labelMs: String,
    val labelEn: String
) {
    PROFILE_PHOTO(
        excelColumnWidth = 11,
        pdfWeight = 0.0f, // Fixed pt width in PDF so portraits keep crisp 3:4 aspect ratio
        labelMs = "Gambar Profil",
        labelEn = "Profile Picture"
    ),
    FULL_NAME(
        excelColumnWidth = 28,
        pdfWeight = 2.2f,
        labelMs = "Nama Penuh",
        labelEn = "Full Name"
    ),
    MYKAD(
        excelColumnWidth = 18,
        pdfWeight = 1.5f,
        labelMs = "No. MyKad",
        labelEn = "MyKad No."
    ),
    PHONE(
        excelColumnWidth = 17,
        pdfWeight = 1.4f,
        labelMs = "No. Tel",
        labelEn = "Tel. No."
    ),
    GENDER(
        excelColumnWidth = 12,
        pdfWeight = 1.0f,
        labelMs = "Jantina",
        labelEn = "Gender"
    ),
    BIRTH_DATE(
        excelColumnWidth = 16,
        pdfWeight = 1.3f,
        labelMs = "Tarikh Lahir",
        labelEn = "Date of Birth"
    ),
    AGE(
        excelColumnWidth = 12,
        pdfWeight = 0.8f,
        labelMs = "Umur",
        labelEn = "Age"
    ),
    MARITAL_STATUS(
        excelColumnWidth = 18,
        pdfWeight = 1.3f,
        labelMs = "Status Perkahwinan",
        labelEn = "Marital Status"
    ),
    SPOUSE_NAME(
        excelColumnWidth = 22,
        pdfWeight = 1.6f,
        labelMs = "Nama Pasangan",
        labelEn = "Spouse Name"
    ),
    BAPTISM_STATUS(
        excelColumnWidth = 18,
        pdfWeight = 1.3f,
        labelMs = "Status Baptisan",
        labelEn = "Baptism Status"
    ),
    SIB_NUMBER(
        excelColumnWidth = 20,
        pdfWeight = 1.3f,
        labelMs = "No. Keanggotaan SIB",
        labelEn = "SIB Membership No."
    ),
    EMAIL(
        excelColumnWidth = 28,
        pdfWeight = 2.0f,
        labelMs = "Emel Google Terpaut",
        labelEn = "Linked Google Email"
    );

    fun localizedLabel(lang: AppLanguage = AppLanguageManager.current()): String =
        if (lang == AppLanguage.EN) labelEn else labelMs

    fun excelHeaderLabel(lang: AppLanguage = AppLanguageManager.current()): String =
        when (this) {
            AGE -> if (lang == AppLanguage.EN) "Age (Years)" else "Umur (Tahun)"
            else -> localizedLabel(lang)
        }

    fun pdfHeaderLabel(lang: AppLanguage = AppLanguageManager.current()): String =
        when (this) {
            MYKAD -> "MyKad"
            PHONE -> if (lang == AppLanguage.EN) "Phone" else "No. Tel"
            BIRTH_DATE -> if (lang == AppLanguage.EN) "Birth Date" else "Tarikh Lahir"
            MARITAL_STATUS -> if (lang == AppLanguage.EN) "Marital" else "Perkahwinan"
            SPOUSE_NAME -> if (lang == AppLanguage.EN) "Spouse" else "Pasangan"
            BAPTISM_STATUS -> if (lang == AppLanguage.EN) "Baptism" else "Baptisan"
            SIB_NUMBER -> if (lang == AppLanguage.EN) "SIB No." else "No. SIB"
            EMAIL -> if (lang == AppLanguage.EN) "Email" else "Emel"
            PROFILE_PHOTO -> if (lang == AppLanguage.EN) "Photo" else "Foto"
            else -> localizedLabel(lang)
        }

    companion object {
        fun defaultSet(): Set<MemberExportField> = entries.toSet()

        fun basicPreset(): Set<MemberExportField> = setOf(
            PROFILE_PHOTO,
            FULL_NAME,
            PHONE,
            GENDER,
            AGE
        )

        fun churchRecordPreset(): Set<MemberExportField> = setOf(
            PROFILE_PHOTO,
            FULL_NAME,
            GENDER,
            BAPTISM_STATUS,
            SIB_NUMBER
        )

        fun orderedList(selected: Set<MemberExportField>): List<MemberExportField> =
            entries.filter { it in selected }
    }
}
