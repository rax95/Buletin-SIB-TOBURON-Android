package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.ui.i18n.tr

@Composable
fun LegalAndLicensesCard(
    onOpenPrivacyPolicy: () -> Unit,
    onOpenLicenses: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("account_legal_licenses_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Gavel,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = tr("Privasi & Perundangan", "Privacy & Legal"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            LegalActionRow(
                icon = Icons.Filled.PrivacyTip,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                title = tr("Dasar Privasi", "Privacy Policy"),
                subtitle = tr(
                    "Cara data akaun, profil ahli, notifikasi & AI diuruskan",
                    "How account, member profile, notification & AI data is handled"
                ),
                onClick = onOpenPrivacyPolicy,
                testTag = "open_privacy_policy_button"
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            LegalActionRow(
                icon = Icons.Filled.Code,
                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                title = tr("Lesen Sumber Terbuka", "Open Source Licenses"),
                subtitle = tr(
                    "Notis & lesen pustaka pihak ketiga yang digunakan",
                    "Third-party software notices & open source licenses"
                ),
                onClick = onOpenLicenses,
                testTag = "open_source_licenses_button"
            )
        }
    }
}

@Composable
private fun LegalActionRow(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = iconContainerColor,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

private data class PolicySection(
    val number: String,
    val titleMs: String,
    val titleEn: String,
    val bodyMs: String,
    val bodyEn: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit
) {
    val sections = remember {
        listOf(
            PolicySection(
                number = "1",
                titleMs = "Pengenalan & Pengawal Data",
                titleEn = "Introduction & Data Controller",
                bodyMs = "Aplikasi rasmi SIB Toburon dibangunkan untuk memudahkan penyampaian warta gereja, jadual ibadah, galeri foto, maklumat jemaat, dan perbincangan komuniti. Kami komited melindungi privasi anda serta memastikan maklumat peribadi hanya digunakan untuk tujuan pelayanan dan komunikasi jemaat.",
                bodyEn = "The official SIB Toburon app is built to share church news, worship schedules, photo galleries, congregation info, and community discussions. We are committed to protecting your privacy and ensuring personal data is used strictly for church ministry and congregation communication."
            ),
            PolicySection(
                number = "2",
                titleMs = "Maklumat yang Dikumpul",
                titleEn = "Information We Collect",
                bodyMs = "• Akaun Log Masuk Google: Apabila anda log masuk menggunakan Google, kami menerima nama paparan, alamat e-mel, dan ID pengguna unik (UID) daripada Firebase Authentication. Anda juga boleh menggunakan Mod Tetamu tanpa log masuk.\n" +
                    "• Profil & Direktori Ahli: Nama paparan, kumpulan persekutuan, gambar profil pilihan, serta butiran pendaftaran ahli (jika anda mengisinya secara sukarela) disimpan dalam Cloud Firestore untuk pengurusan ahli oleh admin gereja.\n" +
                    "• Kandungan Komuniti: Topik perbincangan, komen, balasan, tanda suka, simpanan (bookmark), serta gambar atau dokumen (PDF/DOCX/TXT) yang anda muat naik secara sukarela.\n" +
                    "• Keutamaan & Token Notifikasi: Token Firebase Cloud Messaging (FCM) dan pilihan topik notifikasi disimpan bagi menghantar makluman berita, jadual, galeri, info, atau kemas kini aplikasi.",
                bodyEn = "• Google Sign-In Account: When you sign in with Google, we receive your display name, email address, and unique user ID (UID) via Firebase Authentication. You may also browse in Guest Mode without signing in.\n" +
                    "• Profile & Member Directory: Your display name, fellowship group, optional profile photo, and voluntary church member registration details (if submitted) are stored in Cloud Firestore for congregation administration.\n" +
                    "• Community Content: Discussions, comments, replies, likes, bookmarks, and optional photos or files (PDF/DOCX/TXT) that you choose to post.\n" +
                    "• Notification Preferences & Token: Your Firebase Cloud Messaging (FCM) token and topic preferences are stored when you enable notifications for news, schedules, gallery, info, or app updates."
            ),
            PolicySection(
                number = "3",
                titleMs = "Kebenaran Peranti yang Digunakan",
                titleEn = "Device Permissions Used",
                bodyMs = "• Kamera (CAMERA): Hanya diminta apabila anda memilih untuk mengambil foto profil/galeri/perbincangan atau mengimbas kod QR ahli.\n" +
                    "• Notifikasi (POST_NOTIFICATIONS): Kebenaran masa jalan pilihan untuk memaparkan makluman warta dan jadual terkini.\n" +
                    "• Internet & Keadaan Rangkaian: Diperlukan untuk penyegerakan data masa nyata dan ciri pembantu AI.\n" +
                    "• Pemilih Foto Sistem (Photo Picker): Aplikasi menggunakan Android Photo Picker tanpa meminta kebenaran capaian storan penuh.",
                bodyEn = "• Camera (CAMERA): Requested only when you choose to take a profile, gallery, or discussion photo, or scan a member QR code.\n" +
                    "• Notifications (POST_NOTIFICATIONS): Optional runtime permission used to deliver real-time church alerts and schedule reminders.\n" +
                    "• Internet & Network State: Required for real-time Cloud Firestore synchronization and AI assistant features.\n" +
                    "• System Photo Picker: Media selection uses Android's privacy-preserving Photo Picker without broad storage permissions."
            ),
            PolicySection(
                number = "4",
                titleMs = "Perkhidmatan Pihak Ketiga & Pemprosesan AI",
                titleEn = "Third-Party Services & AI Processing",
                bodyMs = "• Google Firebase: Kami menggunakan Firebase Authentication, Cloud Firestore, Cloud Messaging, dan Firebase App Check untuk pengesahan selamat, penyegerakan pangkalan data, dan perlindungan penyalahgunaan.\n" +
                    "• Pembantu AI Gemini (Firebase AI Logic): Apabila anda mengetik 'Tanya AI', 'Ringkas AI', 'Terjemah AI', atau Ringkasan AI Perbincangan, teks berita atau utas perbincangan yang dipilih serta soalan anda dihantar melalui Firebase AI Logic kepada model Gemini untuk menjana ringkasan, terjemahan, atau jawapan. Kata laluan akaun anda tidak pernah dikongsi.",
                bodyEn = "• Google Firebase: We use Firebase Authentication, Cloud Firestore, Cloud Messaging, and Firebase App Check for secure sign-in, real-time database sync, push alerts, and abuse protection.\n" +
                    "• Gemini AI Features (Firebase AI Logic): When you tap 'Ask AI', 'AI Summary', 'AI Translate', or Discussion AI Summary, only the selected article/discussion text and your prompt are sent via Firebase AI Logic to Gemini to generate responses. Account credentials are never shared."
            ),
            PolicySection(
                number = "5",
                titleMs = "Perkongsian Data, Keselamatan & Hak Anda",
                titleEn = "Data Sharing, Security & Your Rights",
                bodyMs = "• Tiada Jualan Data atau Iklan: Data anda tidak pernah dijual, disewa, atau dikongsi kepada pengiklan atau broker data pihak ketiga.\n" +
                    "• Kawalan Pengguna: Anda boleh mengemas kini nama paparan dan kumpulan persekutuan, memadam gambar profil, memadam topik atau balasan perbincangan anda sendiri, mematikan notifikasi pada bila-bila masa, atau log keluar daripada aplikasi.\n" +
                    "• Pemadaman Rekod Ahli: Untuk memohon kemas kini atau pemadaman rekod keahlian gereja secara kekal, sila hubungi pentadbir SIB Toburon.",
                bodyEn = "• No Data Selling or Ads: Your information is never sold, rented, or shared with third-party advertisers or data brokers.\n" +
                    "• User Controls: You can edit your display name and fellowship group, remove your profile photo, delete your own discussion posts or replies, disable notifications anytime, or sign out.\n" +
                    "• Record Deletion Requests: To request permanent updates or deletion of your church member directory record, please contact the SIB Toburon administrators."
            ),
            PolicySection(
                number = "6",
                titleMs = "Hubungi Kami",
                titleEn = "Contact Us",
                bodyMs = "Sekiranya anda mempunyai sebarang pertanyaan tentang Dasar Privasi ini atau pengendalian data dalam aplikasi SIB Toburon, sila hubungi pentadbir gereja melalui e-mel: Raxxon47@gmail.com.",
                bodyEn = "If you have any questions about this Privacy Policy or how data is handled in the SIB Toburon app, please contact the church administrator via email: Raxxon47@gmail.com."
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = tr("Dasar Privasi", "Privacy Policy"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("privacy_policy_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_navigate_back)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("privacy_policy_dialog")
        ) { innerPadding ->
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                ) {
                    item(key = "privacy_header") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Dasar Privasi SIB Toburon", "SIB Toburon Privacy Policy"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tr(
                                            "Versi Aplikasi ${BuildConfig.VERSION_NAME} • Kemas kini Disember 2026",
                                            "App Version ${BuildConfig.VERSION_NAME} • Updated December 2026"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(sections, key = { it.number }) { section ->
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            ),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = section.number,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                    Text(
                                        text = tr(section.titleMs, section.titleEn),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                SelectionContainer {
                                    Text(
                                        text = tr(section.bodyMs, section.bodyEn),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item(key = "privacy_bottom_spacer") {
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

private enum class OpenSourceLicenseType(
    val shortLabel: String,
    val fullTitle: String,
    val licenseText: String
) {
    APACHE_2_0(
        shortLabel = "Apache-2.0",
        fullTitle = "Apache License, Version 2.0",
        licenseText = """
Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
        """.trimIndent()
    ),
    GOOGLE_APIS_TOS(
        shortLabel = "Google SDK",
        fullTitle = "Android Software Development Kit & Google APIs Terms",
        licenseText = """
This component is distributed under the Google APIs Terms of Service and Android Software Development Kit License Agreement.
Use of Google ML Kit and Play Services APIs is subject to Google's applicable developer terms:
https://developers.google.com/ml-kit/terms
https://developer.android.com/studio/terms
        """.trimIndent()
    ),
    MIT(
        shortLabel = "MIT",
        fullTitle = "The MIT License (MIT)",
        licenseText = """
Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
        """.trimIndent()
    ),
    EPL_1_0(
        shortLabel = "EPL-1.0",
        fullTitle = "Eclipse Public License - v 1.0",
        licenseText = """
This program and the accompanying materials are made available under the terms of the Eclipse Public License v1.0 which accompanies this distribution, and is available at http://www.eclipse.org/legal/epl-v10.html
        """.trimIndent()
    )
}

private data class OpenSourceLibraryNotice(
    val id: String,
    val name: String,
    val artifact: String,
    val version: String,
    val copyright: String,
    val license: OpenSourceLicenseType
)

private val APP_OPEN_SOURCE_LIBRARIES = listOf(
    OpenSourceLibraryNotice(
        id = "compose",
        name = "Jetpack Compose (UI, Material 3, Icons, Activity)",
        artifact = "androidx.compose.* / androidx.activity:activity-compose",
        version = "BOM 2024.09.00 / 1.10.1",
        copyright = "Copyright (C) The Android Open Source Project",
        license = OpenSourceLicenseType.APACHE_2_0
    ),
    OpenSourceLibraryNotice(
        id = "androidx_core",
        name = "AndroidX Core KTX & Lifecycle & Navigation",
        artifact = "androidx.core:core-ktx, androidx.lifecycle:*, androidx.navigation:navigation-compose",
        version = "1.18.0 / 2.8.7 / 2.8.9",
        copyright = "Copyright (C) The Android Open Source Project",
        license = OpenSourceLicenseType.APACHE_2_0
    ),
    OpenSourceLibraryNotice(
        id = "camerax",
        name = "AndroidX CameraX",
        artifact = "androidx.camera:camera-{core,camera2,lifecycle,view}",
        version = "1.5.0",
        copyright = "Copyright (C) The Android Open Source Project",
        license = OpenSourceLicenseType.APACHE_2_0
    ),
    OpenSourceLibraryNotice(
        id = "workmanager",
        name = "AndroidX WorkManager",
        artifact = "androidx.work:work-runtime-ktx",
        version = "2.11.0",
        copyright = "Copyright (C) The Android Open Source Project",
        license = OpenSourceLicenseType.APACHE_2_0
    ),
    OpenSourceLibraryNotice(
        id = "credentials",
        name = "AndroidX Credentials & Google Identity",
        artifact = "androidx.credentials:credentials*, com.google.android.libraries.identity.googleid:googleid",
        version = "1.5.0 / 1.1.1",
        copyright = "Copyright (C) The Android Open Source Project & Google LLC",
        license = OpenSourceLicenseType.APACHE_2_0
    ),
    OpenSourceLibraryNotice(
        id = "kotlin_coroutines",
        name = "Kotlin Standard Library & Kotlinx Coroutines",
        artifact = "org.jetbrains.kotlin / org.jetbrains.kotlinx:kotlinx-coroutines-{core,android}",
        version = "2.4.21 / 1.10.2",
        copyright = "Copyright (C) JetBrains s.r.o. and Kotlin Contributors",
        license = OpenSourceLicenseType.APACHE_2_0
    ),
    OpenSourceLibraryNotice(
        id = "firebase_sdk",
        name = "Firebase Android SDK (AI Logic, Firestore, Auth, Messaging, App Check)",
        artifact = "com.google.firebase:firebase-{ai,firestore,auth,messaging,appcheck-*}",
        version = "BOM 35.1.0",
        copyright = "Copyright (C) Google LLC",
        license = OpenSourceLicenseType.APACHE_2_0
    ),
    OpenSourceLibraryNotice(
        id = "coil",
        name = "Coil Compose",
        artifact = "io.coil-kt:coil-compose",
        version = "2.7.0",
        copyright = "Copyright (C) Coil Contributors",
        license = OpenSourceLicenseType.APACHE_2_0
    ),
    OpenSourceLibraryNotice(
        id = "zxing",
        name = "ZXing (Zebra Crossing) Core",
        artifact = "com.google.zxing:core",
        version = "3.5.3",
        copyright = "Copyright (C) ZXing Authors",
        license = OpenSourceLicenseType.APACHE_2_0
    ),
    OpenSourceLibraryNotice(
        id = "mlkit_barcode",
        name = "ML Kit Barcode Scanning",
        artifact = "com.google.mlkit:barcode-scanning",
        version = "17.3.0",
        copyright = "Copyright (C) Google LLC",
        license = OpenSourceLicenseType.GOOGLE_APIS_TOS
    ),
    OpenSourceLibraryNotice(
        id = "robolectric",
        name = "Robolectric (Unit Testing)",
        artifact = "org.robolectric:robolectric",
        version = "4.16.1",
        copyright = "Copyright (C) Xtreme Labs and Robolectric Contributors",
        license = OpenSourceLicenseType.MIT
    ),
    OpenSourceLibraryNotice(
        id = "junit",
        name = "JUnit 4 (Unit Testing)",
        artifact = "junit:junit",
        version = "4.13.2",
        copyright = "Copyright (C) JUnit Contributors",
        license = OpenSourceLicenseType.EPL_1_0
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenSourceLicensesDialog(
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    val filteredLibraries = remember(searchQuery) {
        val query = searchQuery.trim()
        if (query.isBlank()) {
            APP_OPEN_SOURCE_LIBRARIES
        } else {
            APP_OPEN_SOURCE_LIBRARIES.filter { lib ->
                lib.name.contains(query, ignoreCase = true) ||
                    lib.artifact.contains(query, ignoreCase = true) ||
                    lib.license.shortLabel.contains(query, ignoreCase = true)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = tr("Lesen Sumber Terbuka", "Open Source Licenses"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("licenses_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_navigate_back)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("open_source_licenses_dialog")
        ) { innerPadding ->
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = tr(
                                    "Aplikasi SIB Toburon dibina dengan sokongan pustaka sumber terbuka dan SDK berikut. Ketik mana-mana pustaka untuk melihat teks lesen penuh.",
                                    "The SIB Toburon app is built with the following open source libraries and SDKs. Tap any library to view its full license notice."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        text = tr("Cari pustaka atau lesen…", "Search library or license…"),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = stringResource(R.string.cd_clear_search)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("licenses_search_input")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        items(filteredLibraries, key = { it.id }) { lib ->
                            val isExpanded = expandedId == lib.id
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                                ),
                                border = BorderStroke(
                                    width = if (isExpanded) 1.5.dp else 1.dp,
                                    color = if (isExpanded) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.large)
                                    .clickable {
                                        expandedId = if (isExpanded) null else lib.id
                                    }
                                    .testTag("license_item_${lib.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = lib.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "${lib.artifact} (${lib.version})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = lib.license.shortLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = if (isExpanded) {
                                                tr("Tutup butiran lesen", "Collapse license details")
                                            } else {
                                                tr("Buka butiran lesen", "Expand license details")
                                            },
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(top = 12.dp)
                                        ) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                            Text(
                                                text = lib.license.fullTitle,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = lib.copyright,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                SelectionContainer {
                                                    Text(
                                                        text = lib.license.licenseText,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontFamily = FontFamily.Monospace
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "licenses_bottom_spacer") {
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}
