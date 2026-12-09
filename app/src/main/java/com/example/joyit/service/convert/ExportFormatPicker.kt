package com.example.joyit.feature.convert

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassSegmentedControl
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.service.convert.AudioExportFormat
import com.example.joyit.service.convert.AudioExportOptions
import com.example.joyit.service.convert.Mp3Bitrate

/** Reusable format (MP3 / M4A) and MP3 CBR bitrate selector for audio exports. */
@Composable
fun ExportFormatPicker(
    options: AudioExportOptions,
    onOptionsChange: (AudioExportOptions) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val onAccent = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
    ) {
        GlassSegmentedControl(
            options = AudioExportFormat.entries.map { it.label },
            selectedIndex = if (options.format == AudioExportFormat.MP3) 0 else 1,
            onSelect = { index ->
                val format = AudioExportFormat.entries[index]
                onOptionsChange(options.copy(format = format))
            },
            modifier = Modifier.testTag("export_format_selector"),
        )

        AnimatedVisibility(visible = options.format == AudioExportFormat.MP3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Mp3Bitrate.entries.forEach { bitrate ->
                    val selected = options.bitrate == bitrate
                    val chipBg = if (selected) {
                        JoyAccent.brush
                    } else {
                        val idle = colors.textPrimary.copy(alpha = if (isLight) 0.06f else 0.09f)
                        Brush.linearGradient(listOf(idle, idle))
                    }
                    val borderColor = if (selected) {
                        Color.White.copy(alpha = 0.34f)
                    } else {
                        colors.iconGlassBorder.copy(alpha = 0.45f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = if (compact) 36.dp else 40.dp)
                            .clip(JoyTheme.shapes.pill)
                            .background(chipBg)
                            .border(0.8.dp, borderColor, JoyTheme.shapes.pill)
                            .glassClickable { onOptionsChange(options.copy(bitrate = bitrate)) }
                            .testTag("bitrate_${bitrate.kbps}")
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = bitrate.label,
                            style = JoyTheme.typography.labelMedium.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (selected) onAccent else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (!compact) {
            Text(
                text = options.format.subtitle,
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}