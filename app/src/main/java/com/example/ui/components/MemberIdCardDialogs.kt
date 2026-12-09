package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Church
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BaptismStatus
import com.example.data.ChurchMemberDetail
import com.example.data.MaritalStatus
import com.example.data.MemberQrUtils
import com.example.data.UserProfile
import com.example.data.formatBirthDateReadable
import com.example.data.rememberBase64ImageBitmap
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.ChristmasDarkRedDeep
import com.example.ui.theme.ChristmasDarkRedRich
import com.example.ui.theme.ChristmasRed
import com.example.ui.theme.ChristmasRedDeep
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldLight
import com.example.ui.theme.LocalIsChristmasTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SanctuaryPine
import com.example.ui.theme.SanctuaryPineDeep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat

/**
 * Kad Ahli (Member ID Card) displayed at the top of the Account tab directly below the user profile.
 * Synced in real time with the Admin Members directory (/church_member_details) via verified Google email.
 *
 * Preview displays:
 * 1. Gambar (3:4 passport photo)
 * 2. Nama (Full Name)
 * 3. Tarikh Lahir (Birthdate + auto-calculated age)
 * 4. Status Baptisan (Baptize status)
 * 5. Nombor Keanggotaan SIB ("Belum ada" if unassigned)
 * Plus a button to view full member details (including MyKad, Phone No., Marital Status, etc.).
 */
@Composable
fun OwnMemberIdCard(
    ownMemberDetail: ChurchMemberDetail?,
    userProfile: UserProfile?,
    currentUserDisplayName: String?,
    currentUserEmail: String?,
    onFillOrEditMemberDetails: (() -> Unit)? = null,
    onViewFullDetails: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val effectiveName = ownMemberDetail?.fullName?.takeIf { it.isNotBlank() }
        ?: userProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: currentUserDisplayName?.takeIf { it.isNotBlank() }
        ?: tr("Ahli Jemaat SIB Toburon", "SIB Toburon Member")

    val effectivePhoto = ownMemberDetail?.passportPhotoBase64?.takeIf { it.isNotBlank() }
        ?: userProfile?.photoBase64?.takeIf { it.isNotBlank() }

    val sibNumberDisplay = ownMemberDetail?.resolvedSibMembershipLabel(lang)
        ?: tr("Belum ada", "Not yet assigned")
    val hasSibNumber = !ownMemberDetail?.sibMembershipNumber.isNullOrBlank()

    val birthDateDisplay = ownMemberDetail?.birthDate
        ?.takeIf { it.isNotBlank() }
        ?.let { formatBirthDateReadable(it, lang) }
        ?: "-"
    val calculatedAge = ownMemberDetail?.calculatedAge()
    val ageBadgeText = calculatedAge?.let { tr("$it thn", "$it yrs") }

    val baptismDisplay = ownMemberDetail?.resolvedBaptismStatus()?.localizedLabel(lang) ?: "-"

    val memberQrPayload = remember(
        ownMemberDetail?.id,
        ownMemberDetail?.sibMembershipNumber,
        currentUserEmail,
        userProfile?.id
    ) {
        MemberQrUtils.buildMemberQrPayload(
            memberId = ownMemberDetail?.id,
            email = currentUserEmail ?: userProfile?.email,
            uid = userProfile?.id,
            sibNumber = ownMemberDetail?.sibMembershipNumber
        )
    }

    val qrBitmap by produceState<ImageBitmap?>(initialValue = null, memberQrPayload) {
        value = withContext(Dispatchers.Default) {
            MemberQrUtils.generateQrCodeBitmap(content = memberQrPayload, sizePx = 384)
        }
    }
    var showEnlargedQr by remember { mutableStateOf(false) }
    var showFullDetailsDialog by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("account_member_id_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MemberIdCardBanner(
                subtitle = tr("KAD AHLI JEMAAT", "CONGREGATION MEMBER CARD"),
                onClose = null,
                compact = true
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // Compact Hero Row: 3:4 Portrait + Name + Phone + MyKad
                val decodedPhoto = rememberBase64ImageBitmap(effectivePhoto)
                val initials = remember(effectiveName) {
                    effectiveName
                        .trim()
                        .split(Regex("\\s+"))
                        .filter { it.isNotEmpty() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifEmpty { "ST" }
                }

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .width(92.dp)
                            .height(126.dp)
                            .testTag("member_id_passport_photo")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (decodedPhoto != null) {
                                Image(
                                    bitmap = decodedPhoto,
                                    contentDescription = tr("Foto pasport $effectiveName", "Passport photo of $effectiveName"),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = initials,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = tr("TIADA FOTO", "NO PHOTO"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = tr("Nama", "Name"),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = effectiveName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        CompactIdCardTile(
                            icon = Icons.Filled.Cake,
                            label = tr("TARIKH LAHIR", "BIRTH DATE"),
                            value = birthDateDisplay,
                            badgeText = ageBadgeText,
                            isMutedValue = birthDateDisplay == "-",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kad_ahli_dob_value")
                        )

                        CompactIdCardTile(
                            icon = Icons.Filled.WaterDrop,
                            label = tr("STATUS BAPTISAN", "BAPTISM STATUS"),
                            value = baptismDisplay,
                            isMutedValue = ownMemberDetail == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kad_ahli_baptism_value")
                        )
                    }
                }

                // Middle Row: SIB Membership No. + View Full Details button + Merged QR Code
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        CompactIdCardTile(
                            icon = Icons.Filled.ConfirmationNumber,
                            label = tr("NO. KEANGGOTAAN SIB", "SIB MEMBERSHIP NO."),
                            value = sibNumberDisplay,
                            isMonospace = hasSibNumber,
                            isMutedValue = !hasSibNumber,
                            isExpandedTile = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kad_ahli_sib_number_value")
                        )

                        FilledTonalButton(
                            onClick = {
                                if (onViewFullDetails != null) {
                                    onViewFullDetails()
                                } else {
                                    showFullDetailsDialog = true
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .testTag("account_view_full_member_details_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr("Lihat Butiran Penuh", "View Full Details"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Merged Scannable QR Code in bottom-right corner
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showEnlargedQr = true }
                            .testTag("member_card_qr_code")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        ) {
                            val bitmap = qrBitmap
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = tr(
                                        "Kod QR Kad Ahli $effectiveName",
                                        "Member Card QR Code for $effectiveName"
                                    ),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = tr("Kod QR Ahli", "Member QR Code"),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }
                }

                if (ownMemberDetail == null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tr(
                                    "Isi maklumat ahli untuk memautkan Kad Ahli anda.",
                                    "Fill in member details to link your Member Card."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                if (onFillOrEditMemberDetails != null) {
                    val isUnfilled = ownMemberDetail == null
                    Button(
                        onClick = onFillOrEditMemberDetails,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isUnfilled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                            contentColor = if (isUnfilled) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSecondary
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag(
                                if (isUnfilled) "account_fill_member_details_button"
                                else "account_edit_member_details_button"
                            )
                    ) {
                        Icon(
                            imageVector = if (isUnfilled) Icons.Filled.PersonAdd else Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isUnfilled) {
                                tr("Isi Maklumat Ahli", "Fill Member Details")
                            } else {
                                tr("Kemaskini Maklumat Ahli", "Update Member Details")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showEnlargedQr) {
        MemberQrEnlargedDialog(
            qrBitmap = qrBitmap,
            memberName = effectiveName,
            sibBadgeLabel = if (hasSibNumber) {
                "SIB: $sibNumberDisplay"
            } else {
                tr("NO. SIB: Belum ada", "SIB NO: Not yet assigned")
            },
            onDismiss = { showEnlargedQr = false }
        )
    }

    if (showFullDetailsDialog) {
        Dialog(
            onDismissRequest = { showFullDetailsDialog = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            OwnMemberFullDetailsOverlay(
                ownMemberDetail = ownMemberDetail,
                userProfile = userProfile,
                currentUserDisplayName = currentUserDisplayName,
                currentUserEmail = currentUserEmail,
                onDismiss = { showFullDetailsDialog = false },
                onFillOrEditDetails = if (onFillOrEditMemberDetails != null) {
                    {
                        showFullDetailsDialog = false
                        onFillOrEditMemberDetails()
                    }
                } else {
                    null
                },
                applySafeDrawingPadding = true
            )
        }
    }
}

@Composable
fun OwnMemberFullDetailsOverlay(
    ownMemberDetail: ChurchMemberDetail?,
    userProfile: UserProfile?,
    currentUserDisplayName: String?,
    currentUserEmail: String?,
    onDismiss: () -> Unit,
    onFillOrEditDetails: (() -> Unit)?,
    applySafeDrawingPadding: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val effectiveName = ownMemberDetail?.fullName?.takeIf { it.isNotBlank() }
        ?: userProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: currentUserDisplayName?.takeIf { it.isNotBlank() }
        ?: tr("Ahli Jemaat SIB Toburon", "SIB Toburon Member")

    val effectivePhoto = ownMemberDetail?.passportPhotoBase64?.takeIf { it.isNotBlank() }
        ?: userProfile?.photoBase64?.takeIf { it.isNotBlank() }

    val fallbackEmail = currentUserEmail ?: userProfile?.email
    val qrPayload = remember(
        ownMemberDetail?.id,
        ownMemberDetail?.sibMembershipNumber,
        currentUserEmail,
        userProfile?.id
    ) {
        MemberQrUtils.buildMemberQrPayload(
            memberId = ownMemberDetail?.id,
            email = currentUserEmail ?: userProfile?.email,
            uid = userProfile?.id,
            sibNumber = ownMemberDetail?.sibMembershipNumber
        )
    }

    val age = ownMemberDetail?.calculatedAge()
    val ageDisplay = age?.let { tr("$it tahun", "$it years old") } ?: "-"
    val readableBirthDate = ownMemberDetail?.birthDate
        ?.takeIf { it.isNotBlank() }
        ?.let { formatBirthDateReadable(it, lang) }
        ?: "-"
    val myKadDisplay = ownMemberDetail?.myKadNumber?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
    val phoneDisplay = ownMemberDetail?.phoneNumber?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
    val sibNumberDisplay = ownMemberDetail?.resolvedSibMembershipLabel(lang)
        ?: tr("Belum ada", "Not yet assigned")
    val hasSibNumber = !ownMemberDetail?.sibMembershipNumber.isNullOrBlank()
    val isBaptized = ownMemberDetail?.resolvedBaptismStatus() == BaptismStatus.DIBAPTIS
    val baptismStatusLabel = ownMemberDetail?.resolvedBaptismStatus()?.localizedLabel(lang)
        ?: tr("Belum diisi", "Not yet filled")
    val denominationDisplay = ownMemberDetail?.denomination?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
    val genderLabel = ownMemberDetail?.resolvedGender()?.localizedLabel(lang) ?: "-"
    val maritalLabel = ownMemberDetail?.resolvedMaritalStatusLabel(lang) ?: "-"
    val spouseFieldLabel = ownMemberDetail?.resolvedSpouseFieldLabel(lang)
        ?: tr("Nama Pasangan", "Spouse's Name")
    val spouseDisplay = ownMemberDetail?.spouseName?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
    val emailDisplay = ownMemberDetail?.memberEmail?.trim()?.takeIf { it.isNotEmpty() }
        ?: fallbackEmail?.trim()?.takeIf { it.isNotEmpty() }
        ?: "-"
    val directoryStatusDisplay = if (ownMemberDetail != null) {
        tr("Berdaftar dalam Direktori Ahli", "Registered in Members Directory")
    } else {
        tr("Belum Dilengkapkan", "Not Yet Completed")
    }
    val lastUpdatedDisplay = remember(ownMemberDetail?.updatedAt, ownMemberDetail?.createdAt, lang) {
        val timestamp = ownMemberDetail?.updatedAt ?: ownMemberDetail?.createdAt
        if (timestamp != null) {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", lang.locale).format(timestamp.toDate())
        } else {
            "-"
        }
    }

    var showEnlargedQr by remember { mutableStateOf(false) }
    val qrBitmap by produceState<ImageBitmap?>(initialValue = null, qrPayload) {
        value = withContext(Dispatchers.Default) {
            MemberQrUtils.generateQrCodeBitmap(content = qrPayload, sizePx = 384)
        }
    }

    val decodedPhoto = rememberBase64ImageBitmap(effectivePhoto)
    val initials = remember(effectiveName) {
        effectiveName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "ST" }
    }

    BackHandler { onDismiss() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.64f))
            .pointerInput(Unit) {
                detectTapGestures { onDismiss() }
            }
            .then(if (applySafeDrawingPadding) Modifier.safeDrawingPadding() else Modifier)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            val dialogMaxHeight = maxHeight
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxWidth()
                    .heightIn(max = dialogMaxHeight)
                    .pointerInput(Unit) {
                        detectTapGestures { /* absorb taps inside card */ }
                    }
                    .testTag("own_member_full_details_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = dialogMaxHeight)
                ) {
                    MemberIdCardBanner(
                        subtitle = tr("SENARAI DATA INDIVIDU", "INDIVIDUAL DATA LIST"),
                        onClose = onDismiss,
                        compact = true
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        // Compact Portrait + Name + Badges Summary Header
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .width(62.dp)
                                        .height(82.dp)
                                        .testTag("member_full_details_passport_photo")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                    ) {
                                        if (decodedPhoto != null) {
                                            Image(
                                                bitmap = decodedPhoto,
                                                contentDescription = tr(
                                                    "Foto pasport $effectiveName",
                                                    "Passport photo of $effectiveName"
                                                ),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = initials,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = effectiveName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = if (hasSibNumber) {
                                                    "SIB: $sibNumberDisplay"
                                                } else {
                                                    tr("SIB: Belum ada", "SIB: None")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = if (hasSibNumber) FontFamily.Monospace else FontFamily.Default,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isBaptized) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                        ) {
                                            Text(
                                                text = baptismStatusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isBaptized) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Section 1: All Personal Data Fields
                        IndividualDataSectionTitle(
                            title = tr("BUTIRAN PERIBADI", "PERSONAL DETAILS")
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                IndividualDataListRow(
                                    icon = Icons.Filled.Person,
                                    label = tr("Nama Penuh", "Full Name"),
                                    value = effectiveName
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.CreditCard,
                                    label = tr("No. Kad Pengenalan (MyKad)", "ID Number (MyKad)"),
                                    value = myKadDisplay,
                                    isMonospace = myKadDisplay != "-",
                                    isMutedValue = myKadDisplay == "-"
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.Phone,
                                    label = tr("No. Telefon (Tel. No.)", "Phone Number (Tel. No.)"),
                                    value = phoneDisplay,
                                    isMonospace = phoneDisplay != "-",
                                    isMutedValue = phoneDisplay == "-"
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.Cake,
                                    label = tr("Tarikh Lahir", "Date of Birth"),
                                    value = readableBirthDate,
                                    isMutedValue = readableBirthDate == "-"
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.CalendarToday,
                                    label = tr("Umur", "Age"),
                                    value = ageDisplay,
                                    isMutedValue = ageDisplay == "-"
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.Wc,
                                    label = tr("Jantina", "Gender"),
                                    value = genderLabel,
                                    isMutedValue = genderLabel == "-"
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.Favorite,
                                    label = tr("Status Perkahwinan", "Marital Status"),
                                    value = maritalLabel,
                                    isMutedValue = maritalLabel == "-"
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.Person,
                                    label = spouseFieldLabel,
                                    value = spouseDisplay,
                                    isMutedValue = spouseDisplay == "-"
                                )
                            }
                        }

                        // Section 2: All Spiritual & Membership Record Fields
                        IndividualDataSectionTitle(
                            title = tr("REKOD KEROHANIAN & KEANGGOTAAN", "SPIRITUAL & MEMBERSHIP RECORD")
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                IndividualDataListRow(
                                    icon = Icons.Filled.WaterDrop,
                                    label = tr("Status Baptisan", "Baptism Status"),
                                    value = baptismStatusLabel,
                                    isMutedValue = ownMemberDetail == null
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.Church,
                                    label = tr("Denominasi Gereja", "Church Denomination"),
                                    value = denominationDisplay,
                                    isMutedValue = denominationDisplay == "-"
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.ConfirmationNumber,
                                    label = tr("No. Keanggotaan SIB", "SIB Membership No."),
                                    value = sibNumberDisplay,
                                    isMonospace = hasSibNumber,
                                    isMutedValue = !hasSibNumber
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.Email,
                                    label = tr("Akaun Google Terpaut", "Linked Google Account"),
                                    value = emailDisplay,
                                    isMutedValue = emailDisplay == "-"
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.VerifiedUser,
                                    label = tr("Status Direktori Ahli", "Members Directory Status"),
                                    value = directoryStatusDisplay,
                                    isMutedValue = ownMemberDetail == null
                                )
                                IndividualDataDivider()
                                IndividualDataListRow(
                                    icon = Icons.Filled.Schedule,
                                    label = tr("Dikemaskini Pada", "Last Updated"),
                                    value = lastUpdatedDisplay,
                                    isMutedValue = lastUpdatedDisplay == "-"
                                )
                            }
                        }

                        // Section 3: Member QR Code Row
                        IndividualDataSectionTitle(
                            title = tr("KOD QR KEANGGOTAAN", "MEMBERSHIP QR CODE")
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showEnlargedQr = true }
                                .testTag("own_member_full_details_qr_row")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp)
                                    ) {
                                        val bitmap = qrBitmap
                                        if (bitmap != null) {
                                            Image(
                                                bitmap = bitmap,
                                                contentDescription = tr(
                                                    "Kod QR Kad Ahli $effectiveName",
                                                    "Member Card QR Code for $effectiveName"
                                                ),
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.QrCode2,
                                                contentDescription = tr("Kod QR Ahli", "Member QR Code"),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = tr("Kod QR Kad Ahli", "Member Card QR Code"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = tr(
                                            "Ketik untuk besarkan & imbas oleh Admin",
                                            "Tap to enlarge & scan by Admin"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = tr("Besarkan Kod QR", "Enlarge QR Code"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("own_member_full_details_close_button")
                        ) {
                            Text(tr("Tutup", "Close"))
                        }
                        if (onFillOrEditDetails != null) {
                            val isUnfilled = ownMemberDetail == null
                            Button(
                                onClick = onFillOrEditDetails,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("own_member_full_details_edit_button")
                            ) {
                                Icon(
                                    imageVector = if (isUnfilled) Icons.Filled.PersonAdd else Icons.Filled.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isUnfilled) {
                                        tr("Isi Maklumat", "Fill Details")
                                    } else {
                                        tr("Kemaskini", "Update")
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEnlargedQr) {
        MemberQrEnlargedDialog(
            qrBitmap = qrBitmap,
            memberName = effectiveName,
            sibBadgeLabel = if (hasSibNumber) {
                "SIB: $sibNumberDisplay"
            } else {
                tr("NO. SIB: Belum ada", "SIB NO: Not yet assigned")
            },
            onDismiss = { showEnlargedQr = false }
        )
    }
}

@Composable
private fun IndividualDataSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun IndividualDataDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        modifier = Modifier.padding(horizontal = 14.dp)
    )
}

@Composable
private fun IndividualDataListRow(
    icon: ImageVector,
    label: String,
    value: String,
    isMonospace: Boolean = false,
    isMutedValue: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
                fontWeight = if (isMutedValue) FontWeight.Normal else FontWeight.SemiBold,
                color = if (isMutedValue) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

/**
 * Admin full Member ID Card modal showing passport-size portrait, synced Kad Ahli details,
 * and full Admin church member records (Gender, Marital Status + Spouse, Baptism + Denomination, Email).
 */
@Composable
fun AdminMemberIdCardDialog(
    detail: ChurchMemberDetail,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    onExportCvPdf: (() -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    val age = detail.calculatedAge()
    val readableBirthDate = formatBirthDateReadable(detail.birthDate, lang)
    val myKadDisplay = detail.myKadNumber?.takeIf { it.isNotBlank() } ?: "-"
    val phoneDisplay = detail.phoneNumber?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
    val sibNumberDisplay = detail.resolvedSibMembershipLabel(lang)
    val hasSibNumber = !detail.sibMembershipNumber.isNullOrBlank()
    val memberQrPayload = remember(detail.id, detail.sibMembershipNumber, detail.memberEmail) {
        MemberQrUtils.buildMemberQrPayload(
            memberId = detail.id,
            email = detail.memberEmail,
            sibNumber = detail.sibMembershipNumber
        )
    }
    val isBaptized = detail.resolvedBaptismStatus() == BaptismStatus.DIBAPTIS
    val isMarried = detail.resolvedMaritalStatus() == MaritalStatus.BERKAHWIN

    BackHandler(enabled = !isBusy) {
        onDismiss()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.64f))
            .pointerInput(isBusy) {
                detectTapGestures {
                    if (!isBusy) onDismiss()
                }
            }
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            val dialogMaxHeight = maxHeight
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = dialogMaxHeight)
                    .pointerInput(Unit) {
                        detectTapGestures { /* absorb taps inside card */ }
                    }
                    .testTag("member_detail_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = dialogMaxHeight)
                ) {
                    MemberIdCardBanner(
                        subtitle = tr("KAD AHLI RASMI", "OFFICIAL MEMBER CARD"),
                        onClose = { if (!isBusy) onDismiss() }
                    )

                // Scrollable ID Card Body
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    // Top Portrait + Name + Baptism Status
                    MemberIdHeroRow(
                        fullName = detail.fullName,
                        topCodeLabel = if (hasSibNumber) {
                            "SIB: $sibNumberDisplay"
                        } else {
                            tr("NO. SIB: Belum ada", "SIB NO: Not yet assigned")
                        },
                        passportPhotoBase64 = detail.passportPhotoBase64,
                        statusLabel = detail.resolvedBaptismStatus().localizedLabel(lang),
                        isHighlightedStatus = isBaptized,
                        badgeIcon = Icons.Filled.WaterDrop,
                        subLine = if (isBaptized && detail.denomination.isNotBlank()) {
                            tr("Denominasi: ${detail.denomination}", "Denomination: ${detail.denomination}")
                        } else {
                            tr("Ahli Jemaat SIB Toburon", "SIB Toburon Member")
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Row 1: MyKad + SIB Membership Number (Matches Kad Ahli)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IdCardFieldTile(
                                icon = Icons.Filled.CreditCard,
                                label = tr("NOMBOR ID (MYKAD)", "ID NUMBER (MYKAD)"),
                                value = myKadDisplay,
                                isMonospace = myKadDisplay != "-",
                                modifier = Modifier.weight(1f)
                            )
                            IdCardFieldTile(
                                icon = Icons.Filled.ConfirmationNumber,
                                label = tr("NO. KEANGGOTAAN SIB", "SIB MEMBERSHIP NO."),
                                value = sibNumberDisplay,
                                isMonospace = hasSibNumber,
                                isMutedValue = !hasSibNumber,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Row 2: Tarikh Lahir (+ auto umur) + Jantina
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IdCardFieldTile(
                                icon = Icons.Filled.Cake,
                                label = tr("TARIKH LAHIR", "DATE OF BIRTH"),
                                value = readableBirthDate,
                                badgeText = age?.let { tr("$it thn", "$it yrs") },
                                modifier = Modifier.weight(1f)
                            )
                            IdCardFieldTile(
                                icon = Icons.Filled.Wc,
                                label = tr("JANTINA", "GENDER"),
                                value = detail.resolvedGender().localizedLabel(lang),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Tel. No.
                        IdCardFieldTile(
                            icon = Icons.Filled.Phone,
                            label = tr("NO. TELEFON (TEL. NO.)", "PHONE NUMBER (TEL. NO.)"),
                            value = phoneDisplay,
                            isMonospace = phoneDisplay != "-",
                            isMutedValue = phoneDisplay == "-",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("member_detail_phone_value")
                        )

                        // Row 3: Status Perkahwinan + Status Baptisan
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IdCardFieldTile(
                                icon = Icons.Filled.Favorite,
                                label = tr("PERKAHWINAN", "MARITAL STATUS"),
                                value = detail.resolvedMaritalStatusLabel(lang),
                                modifier = Modifier.weight(1f)
                            )
                            IdCardFieldTile(
                                icon = Icons.Filled.WaterDrop,
                                label = tr("STATUS BAPTISAN", "BAPTISM STATUS"),
                                value = detail.resolvedBaptismStatus().localizedLabel(lang),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Conditional Row: Nama Suami / Nama Isteri (if Berkahwin)
                        if (isMarried && !detail.spouseName.isNullOrBlank()) {
                            IdCardFieldTile(
                                icon = Icons.Filled.Person,
                                label = detail.resolvedSpouseFieldLabel(lang).uppercase(),
                                value = detail.spouseName,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Conditional Row: Denominasi Gereja (if Sudah Dibaptis)
                        if (isBaptized && detail.denomination.isNotBlank()) {
                            IdCardFieldTile(
                                icon = Icons.Filled.Church,
                                label = tr("DENOMINASI GEREJA", "CHURCH DENOMINATION"),
                                value = detail.denomination,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Auto-linked Google Account Email (syncs automatically when member signs in with Google)
                        if (!detail.memberEmail.isNullOrBlank()) {
                            IdCardFieldTile(
                                icon = Icons.Filled.Email,
                                label = tr("AKAUN GOOGLE TERPAUT AUTOMATIK", "AUTO-LINKED GOOGLE ACCOUNT"),
                                value = detail.memberEmail,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                MemberIdCardFooterStrip(
                    qrPayload = memberQrPayload,
                    memberName = detail.fullName,
                    sibBadgeLabel = if (hasSibNumber) {
                        "SIB: $sibNumberDisplay"
                    } else {
                        tr("NO. SIB: Belum ada", "SIB NO: Not yet assigned")
                    }
                )

                // Admin Actions: Export PDF (CV) + Padam & Edit
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    if (onExportCvPdf != null) {
                        FilledTonalButton(
                            onClick = onExportCvPdf,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("member_detail_export_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr("Eksport Data Individu (PDF)", "Export Individual Data (PDF)"),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onRequestDelete,
                            enabled = !isBusy,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("member_detail_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Padam", "Delete"))
                        }
                        Button(
                            onClick = onEdit,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("member_detail_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Edit", "Edit"))
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun MemberIdCardBanner(
    subtitle: String,
    onClose: (() -> Unit)? = null,
    compact: Boolean = false
) {
    val isChristmas = LocalIsChristmasTheme.current
    val isDark = LocalIsDarkTheme.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = when {
                            isChristmas && isDark -> listOf(ChristmasDarkRedDeep, ChristmasDarkRedRich)
                            isChristmas -> listOf(ChristmasRedDeep, ChristmasRed)
                            else -> listOf(SanctuaryPineDeep, SanctuaryPine)
                        }
                    )
                )
                .padding(
                    start = if (compact) 14.dp else 16.dp,
                    end = if (onClose != null) 8.dp else if (compact) 14.dp else 16.dp,
                    top = if (compact) 9.dp else 12.dp,
                    bottom = if (compact) 9.dp else 12.dp
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    AsyncImage(
                        model = R.drawable.sib_toburon_logo,
                        contentDescription = tr("Logo Gereja SIB Toburon", "SIB Toburon Church Emblem"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (compact) 36.dp else 42.dp)
                            .clip(CircleShape)
                            .background(Color.White, CircleShape)
                            .border(1.5.dp, HarvestGoldLight, CircleShape)
                            .padding(2.dp)
                    )
                    Spacer(Modifier.width(if (compact) 10.dp else 12.dp))
                    Column {
                        Text(
                            text = "GEREJA SIB TOBURON",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            color = HarvestGoldLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onClose != null) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = tr("Tutup", "Close"),
                            tint = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        }
        // Signature Harvest Gold Metallic Accent Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.5.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(HarvestGold, HarvestGoldLight, HarvestGold)
                    )
                )
        )
    }
}

@Composable
private fun MemberIdHeroRow(
    fullName: String,
    topCodeLabel: String,
    passportPhotoBase64: String?,
    statusLabel: String,
    isHighlightedStatus: Boolean,
    subLine: String,
    badgeIcon: ImageVector = Icons.Filled.WaterDrop
) {
    val decodedPhoto = rememberBase64ImageBitmap(passportPhotoBase64)
    val initials = remember(fullName) {
        fullName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "ST" }
    }

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Classic 3:4 Passport-Size Portrait Photo Frame (96.dp x 124.dp)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 4.dp,
            modifier = Modifier
                .width(96.dp)
                .height(124.dp)
                .testTag("member_id_passport_photo")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                if (decodedPhoto != null) {
                    Image(
                        bitmap = decodedPhoto,
                        contentDescription = tr("Foto pasport $fullName", "Passport photo of $fullName"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = tr("TIADA FOTO", "NO PHOTO"),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Member Identity Column
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = topCodeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tr("NAMA", "NAME"),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = fullName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Status Chip
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isHighlightedStatus) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = if (isHighlightedStatus) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isHighlightedStatus) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = subLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IdCardFieldTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    isMonospace: Boolean = false,
    isMutedValue: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
                    fontWeight = if (isMutedValue) FontWeight.Medium else FontWeight.SemiBold,
                    color = if (isMutedValue) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (badgeText != null) {
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberIdCardFooterStrip(
    qrPayload: String,
    memberName: String,
    sibBadgeLabel: String,
    footerLabel: String = tr("AHLI BERDAFTAR • SIB TOBURON", "REGISTERED MEMBER • SIB TOBURON")
) {
    var showEnlargedQr by remember { mutableStateOf(false) }
    val qrBitmap by produceState<ImageBitmap?>(initialValue = null, qrPayload) {
        value = withContext(Dispatchers.Default) {
            MemberQrUtils.generateQrCodeBitmap(content = qrPayload, sizePx = 384)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = footerLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = tr(
                                "Ketik Kod QR untuk besarkan & imbas",
                                "Tap QR Code to enlarge & scan"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                // Scannable Member QR Code (tappable to enlarge full-size for effortless Admin scanning)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showEnlargedQr = true }
                        .testTag("member_card_qr_code")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    ) {
                        val bitmap = qrBitmap
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = tr("Kod QR Kad Ahli $memberName", "Member Card QR Code for $memberName"),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = tr("Kod QR Ahli", "Member QR Code"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
    }

    if (showEnlargedQr) {
        MemberQrEnlargedDialog(
            qrBitmap = qrBitmap,
            memberName = memberName,
            sibBadgeLabel = sibBadgeLabel,
            onDismiss = { showEnlargedQr = false }
        )
    }
}

@Composable
private fun CompactIdCardTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    isMonospace: Boolean = false,
    isMutedValue: Boolean = false,
    isExpandedTile: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (isExpandedTile) 3.dp else 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isExpandedTile) 10.dp else 8.dp,
                    vertical = if (isExpandedTile) 8.dp else 5.dp
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (isExpandedTile) 8.5.sp else 9.sp,
                    letterSpacing = if (isExpandedTile) 0.15.sp else 0.3.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (isExpandedTile) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = if (isExpandedTile) 12.5.sp else 11.5.sp,
                    fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
                    fontWeight = if (isMutedValue) FontWeight.Medium else FontWeight.SemiBold,
                    color = if (isMutedValue) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = if (isExpandedTile) 9.5.sp else 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(
                                horizontal = if (isExpandedTile) 6.dp else 5.dp,
                                vertical = if (isExpandedTile) 2.dp else 1.dp
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberQrEnlargedDialog(
    qrBitmap: ImageBitmap?,
    memberName: String,
    sibBadgeLabel: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 10.dp,
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .testTag("member_qr_enlarged_dialog")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = tr("Kod QR Kad Ahli", "Member Card QR Code"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = tr("Tutup", "Close")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(240.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap,
                                contentDescription = tr("Kod QR besar $memberName", "Enlarged QR Code for $memberName"),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Text(
                    text = memberName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = sibBadgeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = tr(
                        "Tunjukkan Kod QR ini kepada Admin SIB Toburon untuk melihat maklumat penuh ahli anda.",
                        "Show this QR Code to an SIB Toburon Admin to view your full church member details."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SibMemberOnboardingPromptDialog(
    memberDisplayName: String?,
    isBusy: Boolean = false,
    onMemberFillNow: () -> Unit,
    onDismissForLater: () -> Unit,
    onNotMemberDontAskAgain: () -> Unit
) {
    Dialog(onDismissRequest = onDismissForLater) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 10.dp,
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .testTag("member_onboarding_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MemberIdCardBanner(
                    subtitle = tr("KEAHLIAN JEMAAT", "CHURCH MEMBERSHIP"),
                    onClose = onDismissForLater
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Badge,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Ahli SIB Toburon?", "Member of SIB Toburon?"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val greetingName = memberDisplayName?.trim()?.takeIf { it.isNotEmpty() }
                            if (greetingName != null) {
                                Text(
                                    text = tr("Syalom, $greetingName", "Shalom, $greetingName"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Text(
                        text = tr(
                            "Kami mendapati butiran Kad Ahli anda belum diisi dan nama anda belum berada dalam senarai ahli SIB Toburon. Jika anda ahli gereja kami, sila lengkapkan maklumat Kad Ahli anda supaya direkodkan dan terpaut secara automatik.",
                            "We noticed you haven't filled in your Church Member Card details and aren't in the SIB Toburon members list yet. If you are a member of SIB Toburon, please complete your member details now or dismiss to fill them in later."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(2.dp))

                    Button(
                        onClick = onMemberFillNow,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("member_onboarding_yes_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr("Ya, Ahli • Isi Kad Ahli", "Yes, Member • Fill Member Card"),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = onDismissForLater,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("member_onboarding_later_button")
                    ) {
                        Text(
                            text = tr("Isi Kemudian", "Dismiss • Fill Later"),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    TextButton(
                        onClick = onNotMemberDontAskAgain,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("member_onboarding_never_button")
                    ) {
                        Text(
                            text = tr("Bukan Ahli • Jangan Tanya Lagi", "Not a Member • Don't Ask Again"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

