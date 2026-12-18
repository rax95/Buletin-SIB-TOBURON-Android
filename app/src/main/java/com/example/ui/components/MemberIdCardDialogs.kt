package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarToday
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
@OptIn(ExperimentalLayoutApi::class)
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

    // Keep the physical-style KAD AHLI JEMAAT card locked to its original teal, ivory & gold design colors
    // regardless of system Dark Mode or seasonal themes.
    val cardBodyBackground = Color(0xFFFCFBF7)
    val cardBorderColor = Color(0xFFD6CEC0)
    val cardWatermarkColor = Color(0xFFC5A869).copy(alpha = 0.22f)
    val namePillContainer = Color(0xFF0A565D)
    val namePillText = Color.White
    val memberNameColor = Color(0xFF063741)
    val stripBackground = Color(0xFFEAF3F3).copy(alpha = 0.92f)
    val stripTabBackground = Color(0xFFD7E9EA)
    val stripTabContentColor = Color(0xFF154E54)
    val stripBorderColor = Color(0xFFCBE0E0)
    val photoOuterFrameColor = Color(0xFFC39C4D)
    val photoFallbackBackground = Color(0xFFD1EFE8).copy(alpha = 0.55f)
    val actionTealContainer = Color(0xFF0A565D)
    val actionGoldContainer = Color(0xFFAC882B)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cardBodyBackground,
            border = BorderStroke(1.dp, cardBorderColor),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("account_member_id_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MemberIdCardBanner(
                    subtitle = tr("KAD AHLI JEMAAT", "CONGREGATION MEMBER CARD"),
                    onClose = null,
                    compact = true,
                    preserveOriginalColors = true
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clipToBounds()
                ) {
                    // Subtle radiant cross watermark in bottom-right background
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                    ) {
                        drawRadiantCrossWatermark(
                            center = Offset(size.width * 0.84f, size.height * 0.44f),
                            crossHeight = size.height * 0.68f,
                            color = cardWatermarkColor
                        )
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        val isCompactWidth = maxWidth < 330.dp
                        val photoWidth = if (isCompactWidth) 94.dp else 108.dp
                        val photoHeight = if (isCompactWidth) 144.dp else 164.dp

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

                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 10.dp else 14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Left: Tall 3:4 Passport Photo in classic gold + white double frame
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.8.dp, photoOuterFrameColor),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier
                                        .width(photoWidth)
                                        .height(photoHeight)
                                        .testTag("member_id_passport_photo")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(photoFallbackBackground),
                                        contentAlignment = Alignment.Center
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
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(6.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = actionTealContainer.copy(alpha = 0.14f),
                                                    modifier = Modifier.size(42.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = initials,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = actionTealContainer
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    text = tr("TIADA FOTO", "NO PHOTO"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF4F666B)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Right: Name pill + Member Name + 3 stacked tabbed field strips
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = namePillContainer
                                        ) {
                                            Text(
                                                text = tr("Nama", "Name"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = namePillText,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = effectiveName,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontSize = if (isCompactWidth) 17.5.sp else 19.5.sp,
                                                lineHeight = if (isCompactWidth) 21.sp else 23.sp
                                            ),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = memberNameColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    MemberCardTabTile(
                                        icon = Icons.Filled.Cake,
                                        label = tr("TARIKH LAHIR", "BIRTH DATE"),
                                        value = birthDateDisplay,
                                        badgeText = ageBadgeText,
                                        stripBackground = stripBackground,
                                        tabBackground = stripTabBackground,
                                        tabContentColor = stripTabContentColor,
                                        borderColor = stripBorderColor,
                                        isMutedValue = birthDateDisplay == "-",
                                        preserveOriginalColors = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("kad_ahli_dob_value")
                                    )

                                    MemberCardTabTile(
                                        icon = Icons.Filled.WaterDrop,
                                        label = tr("STATUS BAPTISAN", "BAPTISM STATUS"),
                                        value = baptismDisplay,
                                        stripBackground = stripBackground,
                                        tabBackground = stripTabBackground,
                                        tabContentColor = stripTabContentColor,
                                        borderColor = stripBorderColor,
                                        isMutedValue = ownMemberDetail == null,
                                        preserveOriginalColors = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("kad_ahli_baptism_value")
                                    )

                                    MemberCardTabTile(
                                        icon = Icons.Filled.ConfirmationNumber,
                                        label = tr("NO. KEANGGOTAAN SIB", "SIB MEMBERSHIP NO."),
                                        value = sibNumberDisplay,
                                        stripBackground = stripBackground,
                                        tabBackground = stripTabBackground,
                                        tabContentColor = stripTabContentColor,
                                        borderColor = stripBorderColor,
                                        isMonospace = hasSibNumber,
                                        isMutedValue = !hasSibNumber,
                                        preserveOriginalColors = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("kad_ahli_sib_number_value")
                                    )
                                }
                            }

                            if (ownMemberDetail == null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFFFE5C7).copy(alpha = 0.72f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Info,
                                            contentDescription = null,
                                            tint = Color(0xFF3A1E04),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = tr(
                                                "Isi maklumat ahli untuk memautkan Kad Ahli anda.",
                                                "Fill in member details to link your Member Card."
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF3A1E04)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom external action row: QR quick button on left, View details & Update details gold buttons on right
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = cardBodyBackground,
                border = BorderStroke(1.dp, cardBorderColor),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showEnlargedQr = true }
                    .testTag("member_card_qr_code")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCode2,
                        contentDescription = tr("Kod QR Kad Ahli", "Member Card QR Code"),
                        tint = actionTealContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "QR",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = memberNameColor
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Button(
                    onClick = {
                        if (onViewFullDetails != null) {
                            onViewFullDetails()
                        } else {
                            showFullDetailsDialog = true
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = actionGoldContainer,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("account_view_full_member_details_button")
                ) {
                    Text(
                        text = tr("Lihat butiran", "View details"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onFillOrEditMemberDetails != null) {
                    val isUnfilled = ownMemberDetail == null
                    Button(
                        onClick = onFillOrEditMemberDetails,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isUnfilled) {
                                actionTealContainer
                            } else {
                                actionGoldContainer
                            },
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(
                                if (isUnfilled) "account_fill_member_details_button"
                                else "account_edit_member_details_button"
                            )
                    ) {
                        Text(
                            text = if (isUnfilled) {
                                tr("Isi butiran", "Fill details")
                            } else {
                                tr("Kemaskini", "Update details")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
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

                    MemberIndividualDataListBody(
                        effectiveName = effectiveName,
                        effectivePhotoBase64 = effectivePhoto,
                        myKadDisplay = myKadDisplay,
                        phoneDisplay = phoneDisplay,
                        readableBirthDate = readableBirthDate,
                        ageDisplay = ageDisplay,
                        genderLabel = genderLabel,
                        maritalLabel = maritalLabel,
                        spouseFieldLabel = spouseFieldLabel,
                        spouseDisplay = spouseDisplay,
                        baptismStatusLabel = baptismStatusLabel,
                        isBaptized = isBaptized,
                        isMemberRecordPresent = ownMemberDetail != null,
                        sibNumberDisplay = sibNumberDisplay,
                        hasSibNumber = hasSibNumber,
                        emailDisplay = emailDisplay,
                        directoryStatusDisplay = directoryStatusDisplay,
                        lastUpdatedDisplay = lastUpdatedDisplay,
                        qrBitmap = qrBitmap,
                        onOpenEnlargedQr = { showEnlargedQr = true },
                        qrRowTestTag = "own_member_full_details_qr_row",
                        modifier = Modifier.weight(1f, fill = false)
                    )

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
private fun MemberIndividualDataListBody(
    effectiveName: String,
    effectivePhotoBase64: String?,
    myKadDisplay: String,
    phoneDisplay: String,
    readableBirthDate: String,
    ageDisplay: String,
    genderLabel: String,
    maritalLabel: String,
    spouseFieldLabel: String,
    spouseDisplay: String,
    baptismStatusLabel: String,
    isBaptized: Boolean,
    isMemberRecordPresent: Boolean,
    sibNumberDisplay: String,
    hasSibNumber: Boolean,
    emailDisplay: String,
    directoryStatusDisplay: String,
    lastUpdatedDisplay: String,
    qrBitmap: ImageBitmap?,
    onOpenEnlargedQr: () -> Unit,
    qrRowTestTag: String,
    phoneValueTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    val decodedPhoto = rememberBase64ImageBitmap(effectivePhotoBase64)
    val initials = remember(effectiveName) {
        effectiveName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "ST" }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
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
                    isMutedValue = phoneDisplay == "-",
                    valueTestTag = phoneValueTestTag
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
                    isMutedValue = !isMemberRecordPresent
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
                    isMutedValue = !isMemberRecordPresent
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
                .clickable(onClick = onOpenEnlargedQr)
                .testTag(qrRowTestTag)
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
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap,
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
    isMutedValue: Boolean = false,
    valueTestTag: String? = null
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
                },
                modifier = if (valueTestTag != null) Modifier.testTag(valueTestTag) else Modifier
            )
        }
    }
}

/**
 * Admin Member Detail modal styled identically to Account's Individual Data List
 * ("SENARAI DATA INDIVIDU" / "INDIVIDUAL DATA LIST"), with Admin PDF export, Delete, and Edit actions.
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
    val effectiveName = detail.fullName.trim().ifEmpty {
        tr("Ahli Jemaat SIB Toburon", "SIB Toburon Member")
    }
    val age = detail.calculatedAge()
    val ageDisplay = age?.let { tr("$it tahun", "$it years old") } ?: "-"
    val readableBirthDate = detail.birthDate
        .takeIf { it.isNotBlank() }
        ?.let { formatBirthDateReadable(it, lang) }
        ?: "-"
    val myKadDisplay = detail.myKadNumber?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
    val phoneDisplay = detail.phoneNumber?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
    val sibNumberDisplay = detail.resolvedSibMembershipLabel(lang)
    val hasSibNumber = !detail.sibMembershipNumber.isNullOrBlank()
    val isBaptized = detail.resolvedBaptismStatus() == BaptismStatus.DIBAPTIS
    val baptismStatusLabel = detail.resolvedBaptismStatus().localizedLabel(lang)
    val genderLabel = detail.resolvedGender().localizedLabel(lang)
    val maritalLabel = detail.resolvedMaritalStatusLabel(lang)
    val spouseFieldLabel = detail.resolvedSpouseFieldLabel(lang)
    val spouseDisplay = detail.spouseName?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
    val emailDisplay = detail.memberEmail?.trim()?.takeIf { it.isNotEmpty() } ?: "-"
    val directoryStatusDisplay = tr("Berdaftar dalam Direktori Ahli", "Registered in Members Directory")
    val lastUpdatedDisplay = remember(detail.updatedAt, detail.createdAt, lang) {
        val timestamp = detail.updatedAt ?: detail.createdAt
        if (timestamp != null) {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", lang.locale).format(timestamp.toDate())
        } else {
            "-"
        }
    }

    val memberQrPayload = remember(detail.id, detail.sibMembershipNumber, detail.memberEmail) {
        MemberQrUtils.buildMemberQrPayload(
            memberId = detail.id,
            email = detail.memberEmail,
            sibNumber = detail.sibMembershipNumber
        )
    }
    var showEnlargedQr by remember { mutableStateOf(false) }
    val qrBitmap by produceState<ImageBitmap?>(initialValue = null, memberQrPayload) {
        value = withContext(Dispatchers.Default) {
            MemberQrUtils.generateQrCodeBitmap(content = memberQrPayload, sizePx = 384)
        }
    }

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
            .safeDrawingPadding()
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
                    .testTag("member_detail_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = dialogMaxHeight)
                ) {
                    MemberIdCardBanner(
                        subtitle = tr("SENARAI DATA INDIVIDU", "INDIVIDUAL DATA LIST"),
                        onClose = { if (!isBusy) onDismiss() },
                        compact = true
                    )

                    MemberIndividualDataListBody(
                        effectiveName = effectiveName,
                        effectivePhotoBase64 = detail.passportPhotoBase64,
                        myKadDisplay = myKadDisplay,
                        phoneDisplay = phoneDisplay,
                        readableBirthDate = readableBirthDate,
                        ageDisplay = ageDisplay,
                        genderLabel = genderLabel,
                        maritalLabel = maritalLabel,
                        spouseFieldLabel = spouseFieldLabel,
                        spouseDisplay = spouseDisplay,
                        baptismStatusLabel = baptismStatusLabel,
                        isBaptized = isBaptized,
                        isMemberRecordPresent = true,
                        sibNumberDisplay = sibNumberDisplay,
                        hasSibNumber = hasSibNumber,
                        emailDisplay = emailDisplay,
                        directoryStatusDisplay = directoryStatusDisplay,
                        lastUpdatedDisplay = lastUpdatedDisplay,
                        qrBitmap = qrBitmap,
                        onOpenEnlargedQr = { showEnlargedQr = true },
                        qrRowTestTag = "member_card_qr_code",
                        phoneValueTestTag = "member_detail_phone_value",
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    // Admin Actions: Export PDF (CV) + Delete & Edit
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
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
private fun MemberIdCardBanner(
    subtitle: String,
    onClose: (() -> Unit)? = null,
    compact: Boolean = false,
    preserveOriginalColors: Boolean = false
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
                            preserveOriginalColors -> listOf(Color(0xFF063A43), Color(0xFF0D5960))
                            isChristmas && isDark -> listOf(ChristmasDarkRedDeep, ChristmasDarkRedRich)
                            isChristmas -> listOf(ChristmasRedDeep, ChristmasRed)
                            else -> listOf(Color(0xFF063A43), Color(0xFF0D5960))
                        }
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRadiantCrossWatermark(
                    center = Offset(size.width * 0.88f, size.height * 0.54f),
                    crossHeight = size.height * 0.84f,
                    color = Color.White.copy(alpha = 0.12f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (compact) 14.dp else 16.dp,
                        end = if (onClose != null) 8.dp else if (compact) 14.dp else 16.dp,
                        top = if (compact) 9.dp else 12.dp,
                        bottom = if (compact) 9.dp else 12.dp
                    )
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
                            .size(if (compact) 38.dp else 42.dp)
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

private fun DrawScope.drawRadiantCrossWatermark(
    center: Offset,
    crossHeight: Float,
    color: Color
) {
    if (crossHeight <= 0f) return
    val strokeW = (crossHeight * 0.025f).coerceIn(1.2f, 3.2f)
    val armThickness = crossHeight * 0.16f
    val halfArm = armThickness / 2f
    val topLen = crossHeight * 0.30f
    val bottomLen = crossHeight * 0.54f
    val sideLen = crossHeight * 0.28f

    val crossPath = Path().apply {
        moveTo(center.x - halfArm, center.y - topLen)
        lineTo(center.x + halfArm, center.y - topLen)
        lineTo(center.x + halfArm, center.y - halfArm)
        lineTo(center.x + halfArm + sideLen, center.y - halfArm)
        lineTo(center.x + halfArm + sideLen, center.y + halfArm)
        lineTo(center.x + halfArm, center.y + halfArm)
        lineTo(center.x + halfArm, center.y + bottomLen)
        lineTo(center.x - halfArm, center.y + bottomLen)
        lineTo(center.x - halfArm, center.y + halfArm)
        lineTo(center.x - halfArm - sideLen, center.y + halfArm)
        lineTo(center.x - halfArm - sideLen, center.y - halfArm)
        lineTo(center.x - halfArm, center.y - halfArm)
        close()
    }

    drawPath(
        path = crossPath,
        color = color,
        style = Stroke(width = strokeW)
    )

    val rayCount = 24
    val innerRadius = crossHeight * 0.42f
    val outerRadius = crossHeight * 0.86f
    val rayStroke = (strokeW * 0.78f).coerceAtLeast(1f)
    for (i in 0 until rayCount) {
        val angle = (i * (2.0 * PI / rayCount))
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()
        val start = Offset(center.x + innerRadius * cosA, center.y + innerRadius * sinA)
        val end = Offset(center.x + outerRadius * cosA, center.y + outerRadius * sinA)
        drawLine(
            color = color,
            start = start,
            end = end,
            strokeWidth = rayStroke,
            cap = StrokeCap.Round
        )
    }
}


@Composable
private fun MemberCardTabTile(
    icon: ImageVector,
    label: String,
    value: String,
    stripBackground: Color,
    tabBackground: Color,
    tabContentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    isMonospace: Boolean = false,
    isMutedValue: Boolean = false,
    preserveOriginalColors: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = stripBackground,
        border = BorderStroke(0.6.dp, borderColor),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                color = tabBackground
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tabContentColor,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.35.sp,
                        color = tabContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 13.sp,
                    fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
                    fontWeight = if (isMutedValue) FontWeight.Medium else FontWeight.Bold,
                    color = when {
                        preserveOriginalColors && isMutedValue -> Color(0xFF4F666B)
                        preserveOriginalColors -> Color(0xFF0A1F24)
                        isMutedValue -> MaterialTheme.colorScheme.onSurfaceVariant
                        isDark -> MaterialTheme.colorScheme.onSurface
                        else -> Color(0xFF0A1F24)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (badgeText != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFFE0B45B), Color(0xFFC28E2E))
                                )
                            )
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF281904),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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

