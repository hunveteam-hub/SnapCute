package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AsyncState
import com.example.model.BoothLayout
import com.example.model.DoodleBrushType
import com.example.model.DoodleColors
import com.example.model.DoodleStroke
import com.example.model.FilmDateColor
import com.example.model.FlipbookSpeed
import com.example.model.FrameTheme
import com.example.model.NormalizedPoint
import com.example.model.PhotoFilter
import com.example.model.RestyleStyle
import com.example.model.StickerItem
import com.example.model.StickerPalette
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PastelShimmerBox
import com.example.ui.components.StickerCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.StudioTab
import com.example.ui.viewmodel.StudioUiState
import com.example.ui.viewmodel.StudioViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
    viewModel: StudioViewModel,
    onBack: () -> Unit,
    onNextGroup: () -> Unit,
    onFeedback: (String) -> Unit,
    onSavedAndOpenGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    BackHandler(onBack = onBack)

    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let {
            onFeedback(it)
            viewModel.clearFeedback()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Bar atas Studio
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("studio_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = s.backLabel
                    )
                }
                Text(
                    text = s.studioTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onNextGroup,
                    modifier = Modifier.testTag("studio_next_group_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = s.studioNextGroup,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
                IconButton(
                    onClick = {
                        viewModel.prepareShareIntent { intent: Intent ->
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.testTag("studio_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = s.studioShare,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                Button(
                    onClick = {
                        viewModel.saveStrip(exportToPhone = true) {
                            onSavedAndOpenGallery()
                        }
                    },
                    enabled = !state.isSaving && state.frames.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("studio_save_button")
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.studioSave, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Kawasan Pratonton Utama (Strip Interaktif ATAU Animasi Flipbook)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 18.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (state.activeTab == StudioTab.FLIPBOOK) {
                FlipbookPreviewStage(
                    frames = state.frames.take(state.layout.shotCount),
                    frameTheme = state.selectedFrame,
                    filter = state.selectedFilter,
                    dateStampEnabled = state.dateStampEnabled,
                    dateStampColor = state.dateStampColor,
                    speed = state.flipbookSpeed,
                    boomerang = state.flipbookBoomerang,
                    caption = state.caption
                )
            } else {
                InteractiveStripCanvas(
                    state = state,
                    onAddStroke = viewModel::addStroke,
                    onSelectSticker = viewModel::selectSticker,
                    onMoveSticker = viewModel::moveSticker
                )
            }
        }

        // Panel Alat Bawah (Tab + Kandungan)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 10.dp)
            ) {
                // Bar Tab Alat
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(StudioTab.entries) { tab ->
                        val active = tab == state.activeTab
                        val icon = when (tab) {
                            StudioTab.FILTER -> Icons.Rounded.FilterVintage
                            StudioTab.FRAME -> Icons.Rounded.GridView
                            StudioTab.STICKER -> Icons.Rounded.Widgets
                            StudioTab.DOODLE -> Icons.Rounded.Brush
                            StudioTab.CAPTION -> Icons.Rounded.TextFields
                            StudioTab.AI_MAGIC -> Icons.Rounded.AutoAwesome
                            StudioTab.FLIPBOOK -> Icons.Rounded.MovieFilter
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.2.dp,
                                if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_tab_${tab.name}")
                                .clickable { viewModel.selectTab(tab) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = s.tabLabel(tab),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Kandungan Tab
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp)
                ) {
                    when (state.activeTab) {
                        StudioTab.FILTER -> FilterToolPanel(state, viewModel::selectFilter)
                        StudioTab.FRAME -> FrameToolPanel(
                            state = state,
                            onSelectFrame = viewModel::selectFrame,
                            onSelectLayout = viewModel::selectLayout,
                            onToggleDateStamp = viewModel::toggleDateStamp,
                            onSelectDateColor = viewModel::selectDateStampColor
                        )
                        StudioTab.STICKER -> StickerToolPanel(
                            state = state,
                            onAddSticker = viewModel::addSticker,
                            onScaleChange = viewModel::updateSelectedStickerScale,
                            onRotationChange = viewModel::updateSelectedStickerRotation,
                            onRemoveSelected = viewModel::removeSelectedSticker
                        )
                        StudioTab.DOODLE -> DoodleToolPanel(
                            state = state,
                            onSelectBrush = viewModel::selectBrush,
                            onSelectColor = viewModel::selectBrushColor,
                            onUndo = viewModel::undoStroke,
                            onClear = viewModel::clearStrokes
                        )
                        StudioTab.CAPTION -> CaptionToolPanel(
                            state = state,
                            onCaptionChange = viewModel::updateCaption,
                            onSubtitleChange = viewModel::updateSubtitle,
                            onColorChange = viewModel::selectCaptionColor
                        )
                        StudioTab.AI_MAGIC -> AiMagicToolPanel(
                            state = state,
                            onSelectSlot = viewModel::selectAiSlot,
                            onSelectStyle = viewModel::selectAiStyle,
                            onRunRestyle = viewModel::runAiRestyle,
                            onToggleBeforeAfter = viewModel::toggleBeforeAfter,
                            onRestoreOriginal = viewModel::restoreOriginalSlot
                        )
                        StudioTab.FLIPBOOK -> FlipbookToolPanel(
                            state = state,
                            onSelectSpeed = viewModel::selectFlipbookSpeed,
                            onToggleBoomerang = viewModel::toggleBoomerang,
                            onExportGif = { viewModel.exportFlipbookGif(saveToPhoneGallery = true) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveStripCanvas(
    state: StudioUiState,
    onAddStroke: (DoodleStroke) -> Unit,
    onSelectSticker: (String?) -> Unit,
    onMoveSticker: (String, Float, Float) -> Unit
) {
    val isGrid = state.layout == BoothLayout.GRID_2X2
    val aspect = when (state.layout) {
        BoothLayout.STRIP_3 -> 0.44f
        BoothLayout.STRIP_4 -> 0.36f
        BoothLayout.GRID_2X2 -> 0.92f
    }
    val frameBg = Color(state.selectedFrame.bgColor)
    val frameBorder = Color(state.selectedFrame.borderColor)
    val framePattern = Color(state.selectedFrame.patternColor)
    val accent = Color(state.selectedFrame.accentColor)
    val dateStr = remember { SimpleDateFormat("''yy MM dd", Locale.ENGLISH).format(Date()) }
    val activeDoodlePoints = remember { mutableStateListOf<NormalizedPoint>() }

    val colorFilter = remember(state.selectedFilter) {
        state.selectedFilter.matrix?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val maxW = maxWidth
        val maxH = maxHeight
        val targetH = if (maxW / aspect <= maxH) maxW / aspect else maxH
        val targetW = targetH * aspect

        val density = LocalDensity.current
        val widthPx = with(density) { targetW.toPx() }
        val heightPx = with(density) { targetH.toPx() }

        Box(
            modifier = Modifier
                .size(targetW, targetH)
                .clip(RoundedCornerShape(16.dp))
                .background(frameBg)
                .border(3.dp, frameBorder, RoundedCornerShape(16.dp))
                .clickable(enabled = state.activeTab != StudioTab.DOODLE) { onSelectSticker(null) }
        ) {
            // Corak bingkai pastel
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 22.dp.toPx()
                when (state.selectedFrame.patternType) {
                    "gingham" -> {
                        var x = 0f
                        while (x < size.width) {
                            drawRect(framePattern.copy(alpha = 0.45f), Offset(x, 0f), androidx.compose.ui.geometry.Size(step * 0.5f, size.height))
                            x += step
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawRect(framePattern.copy(alpha = 0.45f), Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, step * 0.5f))
                            y += step
                        }
                    }
                    "diagonal" -> {
                        var d = -size.height
                        while (d < size.width + size.height) {
                            drawLine(framePattern.copy(alpha = 0.5f), Offset(d, 0f), Offset(d + size.height, size.height), strokeWidth = 8.dp.toPx())
                            d += step * 1.2f
                        }
                    }
                    "grid" -> {
                        var x = 0f
                        while (x < size.width) {
                            drawLine(framePattern.copy(alpha = 0.55f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                            x += step
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(framePattern.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                            y += step
                        }
                    }
                    else -> {
                        var y = 12.dp.toPx()
                        var row = 0
                        while (y < size.height) {
                            var x = if (row % 2 == 0) 10.dp.toPx() else 22.dp.toPx()
                            while (x < size.width) {
                                drawCircle(framePattern.copy(alpha = 0.7f), radius = 2.6.dp.toPx(), center = Offset(x, y))
                                x += step * 1.3f
                            }
                            y += step * 1.3f
                            row++
                        }
                    }
                }
            }

            // Kandungan strip: header + foto slot + kapsyen
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isGrid) 14.dp else 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "★ SNAPCOMEL ★",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (isGrid) 11.sp else 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    letterSpacing = 1.2.sp
                )

                val count = minOf(state.frames.size, state.layout.shotCount)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(state.layout.rows) { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            repeat(state.layout.columns) { col ->
                                val idx = row * state.layout.columns + col
                                val bmp = if (idx < count) {
                                    if (state.showBeforeAfterOriginal && idx == state.aiSlotIndex) {
                                        state.originalFrames.getOrNull(idx)
                                    } else {
                                        state.frames.getOrNull(idx)
                                    }
                                } else null

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.55f))
                                        .border(1.5.dp, frameBorder, RoundedCornerShape(8.dp))
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Foto ${idx + 1}",
                                            contentScale = ContentScale.Crop,
                                            colorFilter = colorFilter,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (state.dateStampEnabled) {
                                            Text(
                                                text = dateStr,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = if (isGrid) 8.sp else 7.sp,
                                                color = Color(state.dateStampColor.argb),
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(4.dp)
                                            )
                                        }
                                    }
                                    if (state.aiRestyleState is AsyncState.Loading && idx == state.aiSlotIndex && state.activeTab == StudioTab.AI_MAGIC) {
                                        PastelShimmerBox(
                                            label = "AI...",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.caption.ifBlank { "SnapComel Memories" },
                        style = if (isGrid) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                        color = Color(state.captionColorArgb),
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    if (state.subtitle.isNotBlank()) {
                        Text(
                            text = state.subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = Color(state.selectedFrame.textColor).copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }
                }
            }

            // Lapisan Coretan Tangan
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(alpha = 0.99f)
                    .then(
                        if (state.activeTab == StudioTab.DOODLE) {
                            Modifier.pointerInput(state.activeBrush, state.activeBrushColor, state.activeBrushWidth) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        activeDoodlePoints.clear()
                                        activeDoodlePoints.add(
                                            NormalizedPoint(
                                                (offset.x / widthPx).coerceIn(0f, 1f),
                                                (offset.y / heightPx).coerceIn(0f, 1f)
                                            )
                                        )
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val p = change.position
                                        activeDoodlePoints.add(
                                            NormalizedPoint(
                                                (p.x / widthPx).coerceIn(0f, 1f),
                                                (p.y / heightPx).coerceIn(0f, 1f)
                                            )
                                        )
                                    },
                                    onDragEnd = {
                                        if (activeDoodlePoints.size >= 2) {
                                            onAddStroke(
                                                DoodleStroke(
                                                    points = activeDoodlePoints.toList(),
                                                    colorArgb = state.activeBrushColor,
                                                    strokeWidthRatio = state.activeBrushWidth,
                                                    brushType = state.activeBrush
                                                )
                                            )
                                        }
                                        activeDoodlePoints.clear()
                                    }
                                )
                            }
                        } else Modifier
                    )
            ) {
                fun drawOneStroke(
                    pts: List<NormalizedPoint>,
                    color: Int,
                    widthRatio: Float,
                    brushType: DoodleBrushType
                ) {
                    if (pts.size < 2) return
                    val path = Path().apply {
                        moveTo(pts.first().x * size.width, pts.first().y * size.height)
                        for (pt in pts.drop(1)) {
                            lineTo(pt.x * size.width, pt.y * size.height)
                        }
                    }
                    val baseW = widthRatio * size.width
                    when (brushType) {
                        DoodleBrushType.SOLID -> {
                            drawPath(path, Color(color), style = Stroke(baseW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                        DoodleBrushType.PASTEL -> {
                            drawPath(path, Color(color).copy(alpha = 0.58f), style = Stroke(baseW * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                        DoodleBrushType.NEON -> {
                            drawPath(path, Color(color).copy(alpha = 0.35f), style = Stroke(baseW * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(path, Color.White.copy(alpha = 0.9f), style = Stroke(baseW * 0.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                        DoodleBrushType.ERASER -> {
                            drawPath(
                                path,
                                Color.Transparent,
                                style = Stroke(baseW * 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                blendMode = androidx.compose.ui.graphics.BlendMode.Clear
                            )
                        }
                    }
                }
                state.strokes.forEach { s ->
                    drawOneStroke(s.points, s.colorArgb, s.strokeWidthRatio, s.brushType)
                }
                if (activeDoodlePoints.size >= 2) {
                    drawOneStroke(
                        activeDoodlePoints,
                        state.activeBrushColor,
                        state.activeBrushWidth,
                        state.activeBrush
                    )
                }
            }

            // Lapisan Pelekat Boleh Diseret
            state.stickers.forEach { item ->
                val isSelected = item.id == state.selectedStickerId && state.activeTab != StudioTab.DOODLE
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (item.normX * widthPx - 28.dp.toPx()).roundToInt(),
                                y = (item.normY * heightPx - 28.dp.toPx()).roundToInt()
                            )
                        }
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (isSelected) {
                                Modifier
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.35f))
                            } else Modifier
                        )
                        .pointerInput(item.id, state.activeTab) {
                            if (state.activeTab != StudioTab.DOODLE) {
                                detectDragGestures(
                                    onDragStart = { onSelectSticker(item.id) },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        onMoveSticker(
                                            item.id,
                                            dragAmount.x / widthPx,
                                            dragAmount.y / heightPx
                                        )
                                    }
                                )
                            }
                        }
                        .clickable(enabled = state.activeTab != StudioTab.DOODLE) {
                            onSelectSticker(item.id)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.glyph,
                        fontSize = (28f * item.scale).sp,
                        modifier = Modifier.rotate(item.rotationDeg)
                    )
                }
            }
        }
    }
}

@Composable
fun FlipbookPreviewStage(
    frames: List<Bitmap>,
    frameTheme: FrameTheme,
    filter: PhotoFilter,
    dateStampEnabled: Boolean,
    dateStampColor: FilmDateColor,
    speed: FlipbookSpeed,
    boomerang: Boolean,
    caption: String,
    modifier: Modifier = Modifier
) {
    val sequence = remember(frames, boomerang) {
        if (boomerang && frames.size > 2) {
            frames + frames.dropLast(1).drop(1).reversed()
        } else frames
    }
    var currentIdx by remember(sequence) { mutableIntStateOf(0) }
    LaunchedEffect(sequence, speed) {
        if (sequence.size > 1) {
            while (true) {
                delay(speed.frameDelayMs)
                currentIdx = (currentIdx + 1) % sequence.size
            }
        }
    }
    val activeBmp = sequence.getOrNull(currentIdx)
    val colorFilter = remember(filter) {
        filter.matrix?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
    }
    val dateStr = remember { SimpleDateFormat("''yy MM dd", Locale.ENGLISH).format(Date()) }

    StickerCard(
        containerColor = Color(frameTheme.bgColor),
        borderColor = Color(frameTheme.borderColor),
        modifier = modifier
            .fillMaxWidth(0.92f)
            .aspectRatio(1.08f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "★ FLIPBOOK ${if (sequence.isNotEmpty()) "${currentIdx + 1}/${sequence.size}" else ""} ★",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(frameTheme.accentColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(2.dp, Color(frameTheme.borderColor), RoundedCornerShape(14.dp))
            ) {
                if (activeBmp != null) {
                    Crossfade(targetState = activeBmp, label = "flipbook_frame") { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Bingkai Flipbook",
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (dateStampEnabled) {
                        Text(
                            text = dateStr,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = Color(dateStampColor.argb),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        )
                    }
                }
            }
            Text(
                text = caption.ifBlank { "SnapComel Flipbook" },
                style = MaterialTheme.typography.titleMedium,
                color = Color(frameTheme.textColor)
            )
        }
    }
}

@Composable
private fun FilterToolPanel(
    state: StudioUiState,
    onSelect: (PhotoFilter) -> Unit
) {
    val s = LocalAppStrings.current
    val sample = state.frames.firstOrNull()
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(PhotoFilter.entries) { filter ->
            val active = filter == state.selectedFilter
            val cf = remember(filter) {
                filter.matrix?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .testTag("filter_chip_${filter.id}")
                    .clickable { onSelect(filter) }
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(filter.swatch)
                        .border(
                            width = if (active) 3.dp else 1.dp,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(18.dp)
                        )
                ) {
                    if (sample != null) {
                        Image(
                            bitmap = sample.asImageBitmap(),
                            contentDescription = s.filterLabel(filter),
                            contentScale = ContentScale.Crop,
                            colorFilter = cf,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = s.filterLabel(filter),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun FrameToolPanel(
    state: StudioUiState,
    onSelectFrame: (FrameTheme) -> Unit,
    onSelectLayout: (BoothLayout) -> Unit,
    onToggleDateStamp: (Boolean) -> Unit,
    onSelectDateColor: (FilmDateColor) -> Unit
) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(FrameTheme.entries) { theme ->
                val active = theme == state.selectedFrame
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .testTag("frame_chip_${theme.id}")
                        .clickable { onSelectFrame(theme) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(theme.bgColor))
                            .border(
                                width = if (active) 3.dp else 1.5.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else Color(theme.borderColor),
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("★", color = Color(theme.accentColor), fontSize = 18.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = s.frameLabel(theme),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = s.studioDateStamp,
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilmDateColor.entries.forEach { dc ->
                    val chosen = dc == state.dateStampColor
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(dc.argb))
                            .border(
                                width = if (chosen) 2.5.dp else 1.dp,
                                color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable { onSelectDateColor(dc) }
                    )
                }
                Switch(
                    checked = state.dateStampEnabled,
                    onCheckedChange = onToggleDateStamp
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BoothLayout.entries.filter { it.shotCount <= state.frames.size.coerceAtLeast(3) }.forEach { l ->
                val active = l == state.layout
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { onSelectLayout(l) }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(s.layoutLabel(l), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun StickerToolPanel(
    state: StudioUiState,
    onAddSticker: (String) -> Unit,
    onScaleChange: (Float) -> Unit,
    onRotationChange: (Float) -> Unit,
    onRemoveSelected: () -> Unit
) {
    val s = LocalAppStrings.current
    val selected = state.stickers.firstOrNull { it.id == state.selectedStickerId }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StickerPalette) { glyph ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onAddSticker(glyph) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = glyph, fontSize = 24.sp)
                    }
                }
            }
        }

        if (selected != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(s.studioSizeLabel, style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = selected.scale,
                    onValueChange = onScaleChange,
                    valueRange = 0.5f..2.0f,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRemoveSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = s.studioRemoveSticker,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(s.studioRotateLabel, style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = selected.rotationDeg,
                    onValueChange = onRotationChange,
                    valueRange = -180f..180f,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Text(
                text = s.studioStickerHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun DoodleToolPanel(
    state: StudioUiState,
    onSelectBrush: (DoodleBrushType) -> Unit,
    onSelectColor: (Int) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit
) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DoodleBrushType.entries.forEach { brush ->
                    val active = brush == state.activeBrush
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onSelectBrush(brush) }
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = s.brushLabel(brush),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Row {
                IconButton(onClick = onUndo, enabled = state.strokes.isNotEmpty()) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                }
                IconButton(onClick = onClear, enabled = state.strokes.isNotEmpty()) {
                    Icon(Icons.Rounded.Delete, contentDescription = s.galleryDeleteBtn)
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(DoodleColors) { col ->
                val chosen = col == state.activeBrushColor
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(col))
                        .border(
                            width = if (chosen) 3.dp else 1.5.dp,
                            color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(col) }
                )
            }
        }

        Text(
            text = s.studioDoodleHint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CaptionToolPanel(
    state: StudioUiState,
    onCaptionChange: (String) -> Unit,
    onSubtitleChange: (String) -> Unit,
    onColorChange: (Int) -> Unit
) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = state.caption,
            onValueChange = onCaptionChange,
            label = { Text(s.studioCaptionHint) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("studio_caption_input")
        )
        OutlinedTextField(
            value = state.subtitle,
            onValueChange = onSubtitleChange,
            label = { Text(s.studioSubtitleHint) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(DoodleColors) { col ->
                val active = col == state.captionColorArgb
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(col))
                        .border(
                            width = if (active) 3.dp else 1.dp,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onColorChange(col) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiMagicToolPanel(
    state: StudioUiState,
    onSelectSlot: (Int) -> Unit,
    onSelectStyle: (RestyleStyle) -> Unit,
    onRunRestyle: () -> Unit,
    onToggleBeforeAfter: (Boolean) -> Unit,
    onRestoreOriginal: () -> Unit
) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(s.studioSlotLabel, style = MaterialTheme.typography.labelLarge)
            state.frames.take(state.layout.shotCount).forEachIndexed { idx, _ ->
                val active = idx == state.aiSlotIndex
                Surface(
                    shape = CircleShape,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { onSelectSlot(idx) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(RestyleStyle.entries) { style ->
                val active = style == state.aiStyle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.5.dp,
                        if (active) MaterialTheme.colorScheme.secondary else Color.Transparent
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("ai_style_${style.name}")
                        .clickable { onSelectStyle(style) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(style.emoji, fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.restyleLabel(style), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        when (val aiState = state.aiRestyleState) {
            is AsyncState.Loading -> {
                PastelShimmerBox(
                    label = s.studioAiLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                )
            }
            is AsyncState.Error -> {
                ErrorBanner(message = aiState.message, onRetry = onRunRestyle)
            }
            is AsyncState.Success -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleBeforeAfter(!state.showBeforeAfterOriginal) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (state.showBeforeAfterOriginal) s.studioAiSeeResult else s.studioAiSeeOriginal)
                    }
                    OutlinedButton(onClick = onRestoreOriginal) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.studioAiOriginalBtn)
                    }
                }
            }
            is AsyncState.Idle -> {
                Button(
                    onClick = onRunRestyle,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_ai_restyle_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.studioAiRunBtn(state.aiSlotIndex + 1, s.restyleLabel(state.aiStyle)))
                }
            }
        }
    }
}

@Composable
private fun FlipbookToolPanel(
    state: StudioUiState,
    onSelectSpeed: (FlipbookSpeed) -> Unit,
    onToggleBoomerang: (Boolean) -> Unit,
    onExportGif: () -> Unit
) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FlipbookSpeed.entries.forEach { spd ->
                    val active = spd == state.flipbookSpeed
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onSelectSpeed(spd) }
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                s.speedLabel(spd),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.studioBoomerang, style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(6.dp))
                Switch(checked = state.flipbookBoomerang, onCheckedChange = onToggleBoomerang)
            }
        }

        when (val gState = state.gifExportState) {
            is AsyncState.Loading -> {
                PastelShimmerBox(
                    label = s.studioGifLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                )
            }
            is AsyncState.Error -> ErrorBanner(message = gState.message, onRetry = onExportGif)
            else -> {
                Button(
                    onClick = onExportGif,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("export_gif_button")
                ) {
                    Icon(Icons.Rounded.MovieFilter, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (gState is AsyncState.Success) s.studioExportGifAgain else s.studioExportGif,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
