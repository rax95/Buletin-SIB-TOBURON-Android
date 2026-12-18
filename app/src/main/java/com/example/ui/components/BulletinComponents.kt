package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.data.CoverPreset
import com.example.data.rememberBase64ImageBitmap
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageManager
import com.example.ui.i18n.tr
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.expressivePressScale
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun BulletinCoverImage(
    coverPreset: CoverPreset,
    imageUrl: String?,
    imageBase64: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    useOriginalSize: Boolean = false
) {
    val context = LocalContext.current
    val decodedBitmap = rememberBase64ImageBitmap(imageBase64)
    val fallbackRes = when (coverPreset) {
        CoverPreset.SANCTUARY -> R.drawable.img_hero_sanctuary
        CoverPreset.WORSHIP -> R.drawable.img_news_worship
        CoverPreset.FELLOWSHIP -> R.drawable.img_gallery_fellowship
        CoverPreset.CUSTOM -> R.drawable.img_hero_sanctuary
    }

    when {
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        !imageUrl.isNullOrBlank() -> {
            AsyncImage(
                model = remember(context, imageUrl, fallbackRes, useOriginalSize) {
                    ImageRequest.Builder(context)
                        .data(imageUrl)
                        .apply {
                            if (useOriginalSize) size(Size.ORIGINAL) else size(800, 600)
                        }
                        .fallback(fallbackRes)
                        .error(fallbackRes)
                        .crossfade(true)
                        .build()
                },
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        else -> {
            AsyncImage(
                model = remember(context, fallbackRes) {
                    ImageRequest.Builder(context)
                        .data(fallbackRes)
                        .size(800, 600)
                        .crossfade(false)
                        .build()
                },
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
    }
}

@Composable
fun BulletinOriginalRatioImage(
    coverPreset: CoverPreset,
    imageUrl: String?,
    imageBase64: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val decodedBitmap = rememberBase64ImageBitmap(imageBase64)
    val fallbackRes = when (coverPreset) {
        CoverPreset.SANCTUARY -> R.drawable.img_hero_sanctuary
        CoverPreset.WORSHIP -> R.drawable.img_news_worship
        CoverPreset.FELLOWSHIP -> R.drawable.img_gallery_fellowship
        CoverPreset.CUSTOM -> R.drawable.img_hero_sanctuary
    }

    when {
        decodedBitmap != null -> {
            val naturalRatio = if (decodedBitmap.height > 0 && decodedBitmap.width > 0) {
                (decodedBitmap.width.toFloat() / decodedBitmap.height.toFloat()).coerceIn(0.2f, 5f)
            } else {
                1f
            }
            Image(
                bitmap = decodedBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = modifier
                    .fillMaxWidth()
                    .aspectRatio(naturalRatio)
            )
        }
        !imageUrl.isNullOrBlank() -> {
            var loadedRatio by remember(imageUrl) { mutableStateOf<Float?>(null) }
            val ratioModifier = if (loadedRatio != null) {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(loadedRatio!!)
            } else {
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 320.dp)
            }
            AsyncImage(
                model = remember(context, imageUrl, fallbackRes) {
                    ImageRequest.Builder(context)
                        .data(imageUrl)
                        .size(Size.ORIGINAL)
                        .fallback(fallbackRes)
                        .error(fallbackRes)
                        .crossfade(true)
                        .build()
                },
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                onSuccess = { success ->
                    val d = success.result.drawable
                    if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                        loadedRatio = (d.intrinsicWidth.toFloat() / d.intrinsicHeight.toFloat()).coerceIn(0.2f, 5f)
                    }
                },
                modifier = modifier.then(ratioModifier)
            )
        }
        else -> {
            var fallbackRatio by remember(fallbackRes) { mutableStateOf<Float?>(null) }
            val ratioModifier = if (fallbackRatio != null) {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(fallbackRatio!!)
            } else {
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 320.dp)
            }
            AsyncImage(
                model = remember(context, fallbackRes) {
                    ImageRequest.Builder(context)
                        .data(fallbackRes)
                        .size(Size.ORIGINAL)
                        .crossfade(false)
                        .build()
                },
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                onSuccess = { success ->
                    val d = success.result.drawable
                    if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                        fallbackRatio = (d.intrinsicWidth.toFloat() / d.intrinsicHeight.toFloat()).coerceIn(0.2f, 5f)
                    }
                },
                modifier = modifier.then(ratioModifier)
            )
        }
    }
}

@Composable
fun ZoomableNewsImageDialog(
    imageUrl: String?,
    imageBase64: String?,
    caption: String,
    onDismiss: () -> Unit
) {
    var scale by remember(imageUrl, imageBase64) { mutableFloatStateOf(1f) }
    var offset by remember(imageUrl, imageBase64) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampOffset(raw: Offset, targetScale: Float, size: IntSize): Offset {
        if (targetScale <= 1.01f || size.width <= 0 || size.height <= 0) {
            return Offset.Zero
        }
        val maxX = (size.width * (targetScale - 1f)) / 2f
        val maxY = (size.height * (targetScale - 1f)) / 2f
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.94f),
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .testTag("news_image_zoom_dialog")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .onSizeChanged { newSize ->
                            containerSize = newSize
                            offset = clampOffset(offset, scale, newSize)
                        }
                        .pointerInput(imageUrl, imageBase64) {
                            detectTapGestures(
                                onDoubleTap = { tapOffset ->
                                    if (scale > 1.1f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        val targetScale = 2.5f
                                        val center = Offset(
                                            x = containerSize.width / 2f,
                                            y = containerSize.height / 2f
                                        )
                                        val focalOffset = (center - tapOffset) * (targetScale - 1f)
                                        scale = targetScale
                                        offset = clampOffset(focalOffset, targetScale, containerSize)
                                    }
                                }
                            )
                        }
                        .pointerInput(imageUrl, imageBase64) {
                            val touchSlop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var pastTouchSlop = false
                                var totalPan = Offset.Zero
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2 || scale > 1.02f) {
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        val centroid = event.calculateCentroid(useCurrent = true)
                                        if (!pastTouchSlop) {
                                            totalPan += panChange
                                            if (
                                                pressedCount >= 2 ||
                                                abs(zoomChange - 1f) > 0.01f ||
                                                totalPan.getDistance() > touchSlop
                                            ) {
                                                pastTouchSlop = true
                                            }
                                        }
                                        if (pastTouchSlop && (zoomChange != 1f || panChange != Offset.Zero)) {
                                            val oldScale = scale
                                            val newScale = (oldScale * zoomChange).coerceIn(1f, 5f)
                                            val ratio = if (oldScale > 0f) newScale / oldScale else 1f
                                            val center = Offset(
                                                x = containerSize.width / 2f,
                                                y = containerSize.height / 2f
                                            )
                                            val updatedOffset = if (newScale > 1.02f) {
                                                val focalAnchor = if (centroid != Offset.Unspecified) {
                                                    (centroid - center) * (1f - ratio)
                                                } else {
                                                    Offset.Zero
                                                }
                                                val candidate = (offset * ratio) + focalAnchor + panChange
                                                clampOffset(candidate, newScale, containerSize)
                                            } else {
                                                Offset.Zero
                                            }
                                            scale = if (newScale <= 1.02f) 1f else newScale
                                            offset = updatedOffset
                                            event.changes.forEach { change ->
                                                if (change.positionChanged()) change.consume()
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                        .testTag("news_image_zoom_viewport")
                ) {
                    BulletinCoverImage(
                        coverPreset = CoverPreset.CUSTOM,
                        imageUrl = imageUrl,
                        imageBase64 = imageBase64,
                        contentDescription = caption.ifBlank { tr("Gambar artikel", "Article photo") },
                        contentScale = ContentScale.Fit,
                        useOriginalSize = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 56.dp)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                            .testTag("news_image_zoom_content")
                    )
                }

                // Subtle zoom hint / reset pill at top-start
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = scale > 1.02f) {
                            scale = 1f
                            offset = Offset.Zero
                        }
                        .testTag("news_image_zoom_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ZoomIn,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (scale > 1.02f) {
                                "${(scale * 100).roundToInt()}% • ${tr("Tetap semula", "Tap to reset")}"
                            } else {
                                tr("Cubit untuk zum", "Pinch to zoom")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(48.dp)
                        .testTag("news_image_zoom_close_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = tr("Tutup pratonton gambar", "Close image preview"),
                                tint = Color.White
                            )
                        }
                    }
                }

                if (caption.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.62f))
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontStyle = FontStyle.Italic
                            ),
                            color = Color.White.copy(alpha = 0.94f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditorialSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = tr("Padam carian", "Clear search")
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = Color.Transparent
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTagName)
    )
}

@Composable
fun <T> CategoryFilterRow(
    items: List<T>,
    selected: T?,
    labelProvider: (T) -> String,
    onSelect: (T?) -> Unit,
    modifier: Modifier = Modifier,
    allLabel: String = tr("Semua", "All"),
    keyProvider: (T) -> Any = labelProvider,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = contentPadding,
            modifier = Modifier.weight(1f)
        ) {
            item(key = "all_chip") {
                val isAllSelected = selected == null
                val chipBg by animateColorAsState(
                    targetValue = if (isAllSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                    },
                    animationSpec = ExpressiveMotion.effectsDefault(),
                    label = "all_chip_bg"
                )
                FilterChip(
                    selected = isAllSelected,
                    onClick = { onSelect(null) },
                    shape = RoundedCornerShape(50),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isAllSelected,
                        borderColor = Color.Transparent,
                        selectedBorderColor = Color.Transparent
                    ),
                    label = {
                        Text(
                            text = allLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = chipBg,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.expressivePressScale(pressedScale = 0.95f)
                )
            }
            items(items, key = { keyProvider(it) }) { category ->
                val isSelected = selected == category
                val chipBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                    },
                    animationSpec = ExpressiveMotion.effectsDefault(),
                    label = "cat_chip_bg"
                )
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(if (isSelected) null else category) },
                    shape = RoundedCornerShape(50),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = Color.Transparent,
                        selectedBorderColor = Color.Transparent
                    ),
                    label = {
                        Text(
                            text = labelProvider(category),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = chipBg,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.expressivePressScale(pressedScale = 0.95f)
                )
            }
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(6.dp))
            trailingContent()
        }
    }
}

@Composable
fun CategoryChooserActionPill(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (emphasized) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
        },
        contentColor = if (emphasized) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (emphasized) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .expressivePressScale(pressedScale = 0.95f)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EmptyBulletinState(
    icon: ImageVector,
    title: String,
    description: String,
    isAdmin: Boolean,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (isAdmin && primaryActionLabel != null && onPrimaryAction != null) {
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onPrimaryAction,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .expressivePressScale()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(primaryActionLabel)
                }
            }
        }
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = tr("Masalah Penyegerakan", "Sync Issue"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun AdminStatPill(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun formatIndonesianTimestamp(
    timestamp: Timestamp?,
    lang: AppLanguage = AppLanguageManager.current()
): String {
    val date = (timestamp ?: Timestamp.now()).toDate()
    val datePart = SimpleDateFormat("dd MMM yyyy", lang.locale).format(date)
    val timePart = SimpleDateFormat("h:mm a", java.util.Locale.US).format(date)
    return "$datePart • $timePart"
}

fun formatTimeAmPm(hour24: Int, minute: Int): String {
    val safeHour = hour24.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val period = if (safeHour < 12) "AM" else "PM"
    val hour12 = when {
        safeHour == 0 -> 12
        safeHour > 12 -> safeHour - 12
        else -> safeHour
    }
    return String.format(java.util.Locale.US, "%d:%02d %s", hour12, safeMinute, period)
}

fun formatScheduleTimeDisplay(rawTimeLabel: String): String {
    val trimmed = rawTimeLabel.trim()
    if (trimmed.isEmpty()) return trimmed
    val timeRegex = Regex("(\\d{1,2})[:.](\\d{2})(?:\\s*(AM|PM))?", RegexOption.IGNORE_CASE)
    val matches = timeRegex.findAll(trimmed).toList()
    if (matches.isEmpty()) {
        return trimmed
            .replace(Regex("\\s*(MYT|WITA|WIB)\\b", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    fun matchToAmPm(m: MatchResult): String {
        val rawHour = m.groupValues[1].toIntOrNull() ?: 8
        val minute = (m.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
        val meridiem = m.groupValues[3].uppercase(java.util.Locale.US)
        val hour24 = when (meridiem) {
            "AM" -> if (rawHour == 12) 0 else rawHour.coerceIn(0, 11)
            "PM" -> if (rawHour == 12) 12 else (rawHour.coerceIn(1, 11) + 12)
            else -> rawHour.coerceIn(0, 23)
        }
        return formatTimeAmPm(hour24, minute)
    }

    return if (matches.size >= 2) {
        "${matchToAmPm(matches[0])} - ${matchToAmPm(matches[1])}"
    } else {
        matchToAmPm(matches[0])
    }
}

