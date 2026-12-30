package com.example.joyit.feature.stats

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.AudioArtworkImage
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.feature.settings.about.SettingsSubPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun ListeningStatsScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    viewModel: ListeningStatsViewModel = hiltViewModel(),
) {
    val stats by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = JoyTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (isLight) colors.accentStart else colors.accentEnd
    var confirmReset by remember { mutableStateOf(false) }

    SettingsSubPage(
        title = if (isNothing) "JOYIT // WRAPPED" else "JoyIT Wrapped",
        onBack = onBack,
        contentPadding = contentPadding,
    ) {
        // Hero summary card
        WrappedSurfaceCard {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isNothing) "OFFLINE LISTENING // STATS" else "Your Offline Listening",
                            style = JoyTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = if (isNothing) FontFamily.Monospace else null,
                            ),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = stats.latestPlayedTitle?.let { "Last spun: $it" }
                                ?: "Play songs or videos to build your Wrapped",
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // 2x2 big metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricTile(
                        label = "Total Plays",
                        value = stats.totalPlays.toString(),
                        accent = accent,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Total Time",
                        value = formatDurationCompact(stats.totalListenedMs),
                        accent = accent,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricTile(
                        label = "Tracks Played",
                        value = stats.uniqueTracksLabel(),
                        accent = accent,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Saved & Lists",
                        value = "${stats.favoritesCount} ♥ · ${stats.playlistsCount}",
                        accent = accent,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Audio vs Video ratio bar (weighted by exact time when available)
                val totalTimeForBar = stats.audioListenedMs + stats.videoWatchedMs
                val audioFrac = if (totalTimeForBar > 0L) {
                    (stats.audioListenedMs.toFloat() / totalTimeForBar.toFloat()).coerceIn(0f, 1f)
                } else {
                    val total = (stats.audioPlays + stats.videoPlays).coerceAtLeast(1)
                    (stats.audioPlays.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Audio ${stats.audioPlays} · ${formatDurationCompact(stats.audioListenedMs)}",
                            style = JoyTheme.typography.labelMedium,
                            color = accent,
                        )
                        Text(
                            text = "Video ${stats.videoPlays} · ${formatDurationCompact(stats.videoWatchedMs)}",
                            style = JoyTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(colors.textSecondary.copy(alpha = 0.20f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(audioFrac)
                                .clip(CircleShape)
                                .background(accent),
                        )
                    }
                }

                if (stats.totalPlays > 0) {
                    GlassButton(
                        text = "Share Wrapped Card",
                        icon = Icons.Rounded.Share,
                        onClick = {
                            scope.launch {
                                shareWrappedSummaryCard(
                                    context = context,
                                    stats = stats,
                                    accentColor = accent,
                                    isNothing = isNothing,
                                    isNeumorph = isNeumorph,
                                    isLight = isLight,
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Top Songs Section
        SectionHeader(if (isNothing) "// TOP TRACKS" else "Top Tracks")
        if (stats.topTracks.isEmpty()) {
            WrappedSurfaceCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = accent,
                    )
                    Text(
                        text = "No playback history yet. Start playing music and your top songs will rank right here!",
                        style = JoyTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        } else {
            WrappedSurfaceCard {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    stats.topTracks.forEachIndexed { idx, track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = JoyTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = if (isNothing) FontFamily.Monospace else null,
                                ),
                                color = if (idx == 0) accent else colors.textSecondary,
                                modifier = Modifier.width(26.dp),
                            )
                            AudioArtworkImage(
                                audioUri = track.uri,
                                albumArtUri = track.albumArtUri,
                                shape = RoundedCornerShape(10.dp),
                                sizePx = 128,
                                styledFallback = true,
                                modifier = Modifier.size(44.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${track.artist} · ${formatDurationCompact(track.listenedMs)}",
                                    style = JoyTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(JoyTheme.shapes.pill)
                                    .background(accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "${track.playCount}x",
                                    style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Artists Section
        if (stats.topArtists.isNotEmpty()) {
            SectionHeader(if (isNothing) "// TOP ARTISTS" else "Top Artists")
            val maxArtistPlays = stats.topArtists.maxOf { it.playCount }.coerceAtLeast(1)
            WrappedSurfaceCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    stats.topArtists.forEachIndexed { idx, artist ->
                        val frac = (artist.playCount.toFloat() / maxArtistPlays.toFloat()).coerceIn(0.08f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (idx == 0) Icons.Rounded.Favorite else Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    tint = if (idx == 0) accent else colors.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = artist.name,
                                    style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${artist.playCount} plays · ${formatDurationCompact(artist.listenedMs)}",
                                    style = JoyTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(colors.textSecondary.copy(alpha = 0.14f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(frac)
                                        .clip(CircleShape)
                                        .background(if (idx == 0) accent else accent.copy(alpha = 0.65f)),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Reset Stats button
        if (stats.totalPlays > 0) {
            GlassButton(
                text = if (confirmReset) "Tap again to erase stats" else "Reset listening stats",
                icon = Icons.Rounded.DeleteSweep,
                onClick = {
                    if (confirmReset) {
                        viewModel.resetStats()
                        confirmReset = false
                    } else {
                        confirmReset = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun ListeningStatsUiState.uniqueTracksLabel(): String = uniqueItemsPlayed.toString()

private fun formatDurationCompact(ms: Long): String {
    val totalSec = (ms / 1_000L).coerceAtLeast(0L)
    if (totalSec < 60L) return "${totalSec}s"
    val totalMin = totalSec / 60L
    val sec = totalSec % 60L
    if (totalMin < 60L) {
        return if (sec == 0L) "${totalMin}m" else "${totalMin}m ${sec}s"
    }
    val h = totalMin / 60L
    val m = totalMin % 60L
    return if (m == 0L) "${h}h" else "${h}h ${m}m"
}

@Composable
private fun SectionHeader(title: String) {
    val colors = JoyTheme.colors
    Text(
        text = title.uppercase(),
        style = JoyTheme.typography.labelMedium.copy(
            fontSize = 11.5.sp,
            letterSpacing = 1.6.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = colors.textSecondary,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
private fun WrappedSurfaceCard(content: @Composable () -> Unit) {
    val colors = JoyTheme.colors
    val shape = JoyTheme.shapes.card
    when {
        colors.isNothing -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.nothingSurface)
                .border(1.dp, colors.nothingBorder, shape),
        ) { content() }
        colors.isNeumorph -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .neumorphicShadow(
                    shape = shape,
                    surfaceColor = colors.neuSurface,
                    elevation = 7.dp,
                    offset = 4.dp,
                    cornerRadius = 22.dp,
                )
                .clip(shape)
                .background(colors.neuSurface),
        ) { content() }
        else -> GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            fill = colors.glassPrimary,
            elevation = 8.dp,
            floating = false,
        ) { content() }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val tileShape = RoundedCornerShape(16.dp)
    val bg = when {
        colors.isNothing -> colors.nothingCanvas
        colors.isNeumorph -> colors.neuInset
        else -> colors.textPrimary.copy(alpha = if (colors.isLight) 0.05f else 0.08f)
    }
    Column(
        modifier = modifier
            .clip(tileShape)
            .background(bg)
            .then(
                if (colors.isNothing) Modifier.border(1.dp, colors.nothingBorder, tileShape)
                else Modifier,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = JoyTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = if (colors.isNothing) FontFamily.Monospace else null,
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private suspend fun shareWrappedSummaryCard(
    context: Context,
    stats: ListeningStatsUiState,
    accentColor: Color,
    isNothing: Boolean,
    isNeumorph: Boolean,
    isLight: Boolean,
) {
    val file = withContext(Dispatchers.Default) {
        val w = 1080
        val h = 1920
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val accentInt = accentColor.toArgb()

        val bgTop = when {
            isNothing && isLight -> 0xFFF3F3F5.toInt()
            isNothing -> 0xFF0C0C0F.toInt()
            isLight -> 0xFFEEF3FA.toInt()
            else -> 0xFF10131E.toInt()
        }
        val bgBot = when {
            isNothing && isLight -> 0xFFE6E6EA.toInt()
            isNothing -> 0xFF15151A.toInt()
            isLight -> 0xFFDCE5F4.toInt()
            else -> 0xFF07090F.toInt()
        }
        val cardBg = when {
            isNothing && isLight -> 0xFFFFFFFF.toInt()
            isNothing -> 0xFF141418.toInt()
            isLight -> 0xEEFFFFFF.toInt()
            else -> 0xDD171B28.toInt()
        }
        val inkPrimary = if (isLight) 0xFF12151E.toInt() else 0xFFF5F7FC.toInt()
        val inkSecondary = if (isLight) 0xFF555E70.toInt() else 0xFFA2ABB8.toInt()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), bgTop, bgBot, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val cardRect = RectF(88f, 180f, w - 88f, h - 180f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = if (isNothing) accentInt else 0x44FFFFFF
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, strokePaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 32f
            typeface = Typeface.create(if (isNothing) Typeface.MONOSPACE else Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText("JOYIT // WRAPPED STATS", 148f, 290f, headerPaint)

        val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 86f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("${stats.totalPlays} Plays", 148f, 420f, bigPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 40f
        }
        canvas.drawText(
            "${formatDurationCompact(stats.audioListenedMs)} audio · ${formatDurationCompact(stats.videoWatchedMs)} video",
            148f,
            485f,
            subPaint,
        )

        var y = 600f
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("TOP TRACKS", 148f, y, sectionPaint)
        y += 50f

        val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textW = (w - 296).coerceAtLeast(300)
        stats.topTracks.take(5).forEachIndexed { idx, track ->
            val line = "#${idx + 1}  ${track.title} (${track.playCount}x)"
            val layout = StaticLayout.Builder.obtain(line, 0, line.length, rowPaint, textW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(1)
                .build()
            canvas.save()
            canvas.translate(148f, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 34f
        }

        if (stats.topArtists.isNotEmpty()) {
            y += 40f
            canvas.drawText("TOP ARTISTS", 148f, y, sectionPaint)
            y += 50f
            stats.topArtists.take(3).forEachIndexed { idx, artist ->
                val line = "${idx + 1}. ${artist.name} — ${artist.playCount} plays"
                val layout = StaticLayout.Builder.obtain(line, 0, line.length, rowPaint, textW)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setMaxLines(1)
                    .build()
                canvas.save()
                canvas.translate(148f, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 30f
            }
        }

        canvas.drawText("JOYIT HI-RES OFFLINE PLAYER", 148f, h - 250f, subPaint)

        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val png = File(dir, "joyit_wrapped_card.png")
        FileOutputStream(png).use { stream -> out.compress(Bitmap.CompressFormat.PNG, 95, stream) }
        out.recycle()
        png
    }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "My JoyIT Wrapped: ${stats.totalPlays} plays!")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share JoyIT Wrapped"))
}