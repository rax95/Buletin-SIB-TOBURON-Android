package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.ui.i18n.tr

private data class TermsSection(
    val number: String,
    val titleMs: String,
    val titleEn: String,
    val bodyMs: String,
    val bodyEn: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsAndConditionsDialog(
    onDismiss: () -> Unit
) {
    val sections = remember {
        listOf(
            TermsSection(
                number = "1",
                titleMs = "Penerimaan Terma & Tujuan Aplikasi",
                titleEn = "Acceptance of Terms & App Purpose",
                bodyMs = "Dengan mengakses atau menggunakan aplikasi rasmi SIB Toburon, anda bersetuju untuk mematuhi Terma & Syarat ini. Aplikasi ini disediakan khusus bagi komuniti SIB Toburon untuk perkongsian warta gereja, jadual ibadah, galeri aktiviti, renungan harian, maklumat pelayanan, serta perbincangan jemaat.",
                bodyEn = "By accessing or using the official SIB Toburon app, you agree to be bound by these Terms & Conditions. This app is provided for the SIB Toburon congregation to share church bulletins, worship schedules, activity galleries, daily devotionals, ministry info, and community discussions."
            ),
            TermsSection(
                number = "2",
                titleMs = "Akaun Pengguna, Mod Tetamu & Pentadbir",
                titleEn = "User Accounts, Guest Mode & Administrators",
                bodyMs = "• Akaun Google: Ciri interaktif seperti perbincangan, komen, tanda suka, profil ahli, dan penyegerakan keahlian memerlukan log masuk Google yang sah. Anda bertanggungjawab ke atas semua aktiviti melalui akaun anda.\n" +
                    "• Mod Tetamu: Tetamu dibenarkan membaca kandungan umum yang diterbitkan secara baca-sahaja tanpa log masuk.\n" +
                    "• Peranan Pentadbir: Pentadbir gereja yang dilantik mengurus kandungan rasmi, pengumuman, jadual, kategori, dan direktori ahli dengan penuh amanah dan tanggungjawab.",
                bodyEn = "• Google Sign-In: Interactive features such as discussions, comments, likes, member profiles, and membership sync require a valid Google account. You are responsible for all activity under your signed-in account.\n" +
                    "• Guest Mode: Guests may browse publicly published church content in read-only mode without signing in.\n" +
                    "• Administrator Roles: Authorized church administrators are responsible for managing official announcements, schedules, categories, and the member directory."
            ),
            TermsSection(
                number = "3",
                titleMs = "Garis Panduan Komuniti & Kandungan Pengguna",
                titleEn = "Community Guidelines & User Content",
                bodyMs = "• Gunakan bahasa yang sopan, membina, dan saling menghormati dalam ruangan Perbincangan serta komen.\n" +
                    "• Dilarang memuat naik kandungan berunsur fitnah, kebencian, spam, iklan komersial tanpa kebenaran, bahan tidak bermoral, atau dokumen/imej berhak cipta tanpa izin.\n" +
                    "• Anda mengekalkan pemilikan ke atas kandungan yang anda kongsi, namun memberikan kebenaran kepada aplikasi SIB Toburon untuk memaparkannya kepada jemaat. Pentadbir berhak menyederhanakan atau memadam kandungan yang melanggar garis panduan.",
                bodyEn = "• Maintain respectful, encouraging, and constructive communication in Discussions and comments.\n" +
                    "• Do not post defamatory, hateful, harassing, spam, unauthorized commercial promotional content, or copyrighted files/images without permission.\n" +
                    "• You retain ownership of content you post while granting SIB Toburon permission to display it within the congregation app. Church administrators reserve the right to moderate or remove violating content."
            ),
            TermsSection(
                number = "4",
                titleMs = "Pedoman Harian, Ayat Alkitab & Sumber Luar",
                titleEn = "Daily Devotional, Bible Verses & External Sources",
                bodyMs = "• Renungan Pedoman Harian (teks dan audio MP3 pilihan) dipaparkan daripada sumber rasmi pedomanharian.org untuk kegunaan rohani peribadi sahaja.\n" +
                    "• Petikan ayat Alkitab (BM, TB, NIV, NLT, NKJV) diambil daripada bible.com dan tertakluk kepada hak cipta penerbit serta terma perkhidmatan masing-masing.\n" +
                    "• Aplikasi ini juga memautkan ke portal pendaftaran atau sumber web luar; SIB Toburon tidak mengawal polisi atau kandungan tapak web pihak ketiga.",
                bodyEn = "• Daily devotionals (including text and optional MP3 audio) are retrieved from pedomanharian.org for personal devotional use only.\n" +
                    "• Scripture passages (BM, TB, NIV, NLT, NKJV) are retrieved from bible.com and remain subject to the respective Bible publishers' copyrights and terms.\n" +
                    "• The app may also open external links such as the member registration portal; SIB Toburon does not control third-party websites or their policies."
            ),
            TermsSection(
                number = "5",
                titleMs = "Penafian Ciri Pintar AI (Gemini)",
                titleEn = "AI-Powered Features Disclaimer",
                bodyMs = "Ringkasan AI, terjemahan automatik, pembantu sembang AI, panduan renungan, dan carian ayat berbantukan Gemini disediakan sebagai alat bantu maklumat sahaja. Output AI kadangkala mungkin mengandungi ketidaktepatan; sentiasa rujuk teks Alkitab penuh dan pengumuman rasmi pimpinan gereja untuk pengajaran atau keputusan muktamad.",
                bodyEn = "AI summaries, translations, chat assistance, devotional insights, and Gemini-assisted verse lookups are provided for informational convenience only. AI outputs may occasionally contain inaccuracies; always verify against the full Scripture passage and official church leadership announcements."
            ),
            TermsSection(
                number = "6",
                titleMs = "Direktori Ahli, Kod QR & Privasi Jemaat",
                titleEn = "Member Directory, QR Codes & Congregation Privacy",
                bodyMs = "Maklumat keahlian, rekod pendaftaran, dan kod QR ahli adalah untuk tujuan pengurusan pelayanan SIB Toburon sahaja. Pengguna dan pentadbir dilarang menyalahgunakan, menyalin secara pukal, atau mengedarkan maklumat peribadi ahli kepada pihak luar.",
                bodyEn = "Member directory details, registration records, and member QR codes are intended strictly for SIB Toburon ministry administration. Users and administrators must not misuse, harvest, or distribute congregation personal information to external parties."
            ),
            TermsSection(
                number = "7",
                titleMs = "Ketersediaan Perkhidmatan & Had Liabiliti",
                titleEn = "Service Availability & Limitation of Liability",
                bodyMs = "Aplikasi ini disediakan atas dasar 'sebagaimana adanya' dan 'mengikut ketersediaan'. Gangguan rangkaian internet, penyelenggaraan Firebase, atau perubahan tapak web pihak ketiga boleh menjejaskan fungsi tertentu buat sementara waktu. Pihak gereja dan pembangun tidak bertanggungjawab atas sebarang kerugian tidak langsung akibat penggunaan atau gangguan aplikasi.",
                bodyEn = "This app is provided on an 'as-is' and 'as-available' basis. Internet outages, Firebase maintenance, or external website changes may temporarily affect certain features. Church administrators and developers are not liable for any indirect loss arising from app usage or service interruptions."
            ),
            TermsSection(
                number = "8",
                titleMs = "Perubahan Terma & Hubungi Kami",
                titleEn = "Changes to Terms & Contact",
                bodyMs = "Kami boleh mengemas kini Terma & Syarat ini dari semasa ke semasa selaras dengan kemas kini ciri aplikasi. Penggunaan berterusan aplikasi selepas kemas kini menandakan persetujuan anda terhadap terma terbaharu. Sebarang pertanyaan boleh dihantar ke: Raxxon47@gmail.com.",
                bodyEn = "We may update these Terms & Conditions periodically as app features evolve. Continued use of the app after updates constitutes acceptance of the revised terms. For questions, contact the church administrator at: Raxxon47@gmail.com."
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
                            text = tr("Terma & Syarat", "Terms & Conditions"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("terms_conditions_back_button")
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
                .testTag("terms_conditions_dialog")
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
                    item(key = "terms_header") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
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
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Terma & Syarat SIB Toburon", "SIB Toburon Terms & Conditions"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tr(
                                            "Versi Aplikasi ${BuildConfig.VERSION_NAME} • Berkuat kuasa Disember 2026",
                                            "App Version ${BuildConfig.VERSION_NAME} • Effective December 2026"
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

                    item(key = "terms_bottom_spacer") {
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}
