package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SavedStripEntity
import com.example.model.BoothLayout
import com.example.model.FilmDateColor
import com.example.model.FlipbookSpeed
import com.example.model.FrameTheme
import com.example.model.PhotoFilter
import com.example.ui.components.StickerCard
import com.example.ui.components.Y2KBadgePill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.viewmodel.GalleryViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel,
    onStartBooth: () -> Unit,
    onRemixInStudio: (SavedStripEntity) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val strips by viewModel.allStrips.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let {
            onFeedback(it)
            viewModel.clearFeedback()
        }
    }

    val filtered = if (state.selectedLayoutFilter == "all") {
        strips
    } else {
        strips.filter { it.layoutId == state.selectedLayoutFilter }
    }

    val filterOptions = listOf(
        "all" to s.galleryFilterAll,
        BoothLayout.STRIP_3.id to s.layoutLabel(BoothLayout.STRIP_3),
        BoothLayout.STRIP_4.id to s.layoutLabel(BoothLayout.STRIP_4),
        BoothLayout.GRID_2X2.id to s.layoutLabel(BoothLayout.GRID_2X2)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.galleryTitle,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = s.galleryCountLabel(strips.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Y2KBadgePill(
                text = s.galleryLocalBadge,
                icon = Icons.Rounded.AutoAwesome,
                backgroundColor = MintContainer,
                contentColor = OnMintContainer
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filterOptions) { (id, label) ->
                val active = state.selectedLayoutFilter == id
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.2.dp,
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("gallery_filter_$id")
                        .clickable { viewModel.setLayoutFilter(id) }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            EmptyGalleryState(
                onStartBooth = onStartBooth,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { item ->
                    GalleryStripTile(
                        entity = item,
                        onClick = { viewModel.openDetail(item) }
                    )
                }
            }
        }
    }

    val detail = state.activeDetailStrip
    if (detail != null) {
        Dialog(
            onDismissRequest = viewModel::closeDetail,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .padding(vertical = 20.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = detail.caption.ifBlank { "SnapComel Memories" },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = viewModel::closeDetail) {
                            Icon(Icons.Rounded.Close, contentDescription = s.boothClose)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (!state.showFlipbookMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { viewModel.toggleFlipbookMode(false) }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    s.galleryViewStrip,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (!state.showFlipbookMode) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (state.showFlipbookMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("gallery_flipbook_toggle")
                                .clickable { viewModel.toggleFlipbookMode(true) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.MovieFilter,
                                    contentDescription = null,
                                    tint = if (state.showFlipbookMode) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    s.galleryViewFlipbook,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (state.showFlipbookMode) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.showFlipbookMode && state.detailFrames.isNotEmpty()) {
                            FlipbookPreviewStage(
                                frames = state.detailFrames,
                                frameTheme = FrameTheme.fromId(detail.frameThemeId),
                                filter = PhotoFilter.fromId(detail.filterId),
                                dateStampEnabled = detail.dateStampEnabled,
                                dateStampColor = FilmDateColor.AMBER,
                                speed = FlipbookSpeed.NORMAL,
                                boomerang = true,
                                caption = detail.caption
                            )
                        } else {
                            AsyncImage(
                                model = File(detail.stripImagePath),
                                contentDescription = stringResource(R.string.cd_saved_strip),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.saveStripToPhone(detail) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.gallerySaveBtn, style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = {
                                if (state.showFlipbookMode) {
                                    viewModel.shareOrExportGif(detail) { i: Intent -> context.startActivity(i) }
                                } else {
                                    viewModel.shareStrip(detail) { i: Intent -> context.startActivity(i) }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.showFlipbookMode) s.galleryShareGifBtn else s.galleryShareBtn, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.closeDetail()
                                onRemixInStudio(detail)
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.galleryRemixBtn)
                        }
                        TextButton(
                            onClick = { viewModel.requestDelete(detail) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                s.galleryDeleteBtn,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    val deleteTarget = state.deleteTarget
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text(s.galleryDeleteTitle) },
            text = { Text(s.galleryDeleteBody) },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(s.galleryDeleteBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDelete) {
                    Text(s.galleryCancelBtn)
                }
            }
        )
    }
}

@Composable
private fun GalleryStripTile(
    entity: SavedStripEntity,
    onClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val dateText = SimpleDateFormat("dd MMM", Locale.ENGLISH).format(Date(entity.createdAt))
    StickerCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gallery_item_${entity.id}")
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.76f)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                AsyncImage(
                    model = File(entity.stripImagePath),
                    contentDescription = stringResource(R.string.cd_saved_strip),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (!entity.gifPath.isNullOrBlank()) {
                    Y2KBadgePill(
                        text = "GIF",
                        icon = Icons.Rounded.MovieFilter,
                        backgroundColor = MintContainer,
                        contentColor = OnMintContainer,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = entity.caption.ifBlank { "SnapComel" },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${s.layoutLabel(BoothLayout.fromId(entity.layoutId))} • $dateText",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyGalleryState(
    onStartBooth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val previewEmpty = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_gallery_1798191734581)
    } else null

    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AsyncImage(
            model = R.drawable.img_empty_gallery_1798191734581,
            contentDescription = stringResource(R.string.cd_empty_gallery),
            placeholder = previewEmpty,
            error = previewEmpty,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(210.dp)
                .clip(RoundedCornerShape(28.dp))
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = s.galleryEmptyTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = s.galleryEmptyBody,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = onStartBooth,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .height(52.dp)
                .testTag("empty_gallery_start_booth")
        ) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(s.lobbyCtaStart, style = MaterialTheme.typography.labelLarge)
        }
    }
}
