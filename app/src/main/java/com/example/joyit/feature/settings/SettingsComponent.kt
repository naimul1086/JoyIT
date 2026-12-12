package com.example.joyit.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassIconBadge
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.liquidGlassRimBrush
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyColorPreset
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyFontPreset
import com.example.joyit.core.designsystem.theme.JoyPresetRegistry
import com.example.joyit.core.designsystem.theme.JoyTheme

@Composable
internal fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = JoyTheme.colors
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = JoyTheme.shapes.card,
        elevation = when {
            colors.isNothing -> 0.dp
            colors.isNeumorph -> 9.dp
            else -> JoyDimensions.ElevationSoft
        },
        floating = false,
    ) {
        Column(content = content)
    }
}

@Composable
internal fun SettingsDivider(startInset: Dp = 66.dp) {
    val colors = JoyTheme.colors
    Box(
        modifier = Modifier
            .padding(start = startInset)
            .fillMaxWidth()
            .height(1.dp)
            .background(if (colors.isNothing) colors.nothingBorder else colors.dividerPrimary),
    )
}

@Composable
internal fun SectionLabel(text: String) {
    val colors = JoyTheme.colors
    Text(
        text = when {
            colors.isNothing -> "// ${text.uppercase()}"
            colors.isNeumorph -> text.uppercase()
            else -> text
        },
        style = when {
            colors.isNothing -> JoyTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.Medium,
            )
            colors.isNeumorph -> JoyTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.SemiBold,
            )
            else -> JoyTheme.typography.bodySmall
        },
        color = colors.textSecondary,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp),
    )
}

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    trailing: String? = null,
    trailingBadge: (@Composable () -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlassIconBadge(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(12.dp),
            elevation = when {
                isNothing -> 0.dp
                colors.isNeumorph -> 3.5.dp
                else -> 3.dp
            },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = JoyTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingBadge != null) {
            trailingBadge()
        }
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = JoyTheme.typography.bodyMedium.copy(
                    fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.bodyMedium.fontFamily,
                ),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.iconSecondary,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
internal fun ChoiceRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val activeAccent = if (colors.isLight) colors.accentStart else colors.accentEnd
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = JoyTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = colors.textPrimary,
            )
            if (subtitle != null) {
                Text(text = subtitle, style = JoyTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
        RadioIndicator(selected = selected, activeAccent = activeAccent)
    }
}

@Composable
internal fun FontChoiceRow(
    preset: JoyFontPreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph
    val activeAccent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val family = preset.fontFamily

    val badgeMod = when {
        isNothing -> Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) activeAccent.copy(alpha = 0.14f) else colors.nothingCanvas,
            )
            .border(
                1.dp,
                if (selected) activeAccent else colors.nothingBorder,
                RoundedCornerShape(12.dp),
            )
        isNeumorph -> Modifier
            .size(40.dp)
            .neumorphicShadow(
                shape = RoundedCornerShape(12.dp),
                surfaceColor = colors.neuSurface,
                offset = 2.5.dp,
                blur = 5.5.dp,
                cornerRadius = 12.dp,
            )
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) lerp(colors.neuSurface, activeAccent, if (colors.isLight) 0.14f else 0.22f)
                else colors.neuSurface,
            )
            .then(
                if (selected) Modifier.border(1.dp, activeAccent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                else Modifier,
            )
        else -> Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) activeAccent.copy(alpha = 0.16f) else colors.glassOverlay,
            )
            .border(
                0.85.dp,
                if (selected) activeAccent.copy(alpha = 0.65f) else colors.glassBorder,
                RoundedCornerShape(12.dp),
            )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = badgeMod,
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Aa",
                style = JoyTheme.typography.titleMedium.copy(
                    fontFamily = family,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (selected) activeAccent else colors.textPrimary,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = preset.title,
                style = JoyTheme.typography.bodyLarge.copy(
                    fontFamily = family,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = preset.subtitle,
                style = JoyTheme.typography.bodySmall.copy(fontFamily = family),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RadioIndicator(selected = selected, activeAccent = activeAccent)
    }
}

@Composable
private fun RadioIndicator(
    selected: Boolean,
    activeAccent: Color,
) {
    val colors = JoyTheme.colors
    val checkTint = if (activeAccent.luminance() > 0.65f) Color(0xFF14161D) else Color.White
    when {
        colors.isNothing -> {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd)))
                        .border(1.dp, activeAccent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = checkTint,
                        modifier = Modifier.size(15.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .border(1.dp, colors.nothingBorder, CircleShape),
                )
            }
        }
        colors.isNeumorph -> {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .accentGlowShadow(
                            glowColor = colors.accentGlow,
                            offsetY = 2.dp,
                            blur = 8.dp,
                            isCircle = true,
                        )
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = checkTint,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            lerp(
                                colors.neuSurface,
                                colors.textPrimary,
                                if (colors.isLight) 0.05f else 0.08f,
                            ),
                        )
                        .border(
                            0.8.dp,
                            colors.dividerSecondary.copy(alpha = 0.65f),
                            CircleShape,
                        ),
                )
            }
        }
        selected -> {
            GlassIconBadge(modifier = Modifier.size(28.dp), shape = CircleShape, elevation = 2.dp) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = activeAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        else -> Spacer(modifier = Modifier.size(28.dp))
    }
}

/**
 * 25-preset surface theme picker for Appearance (Solid Neumorph, Liquid Glass & Nothing UI).
 */
@Composable
internal fun SurfaceThemePicker(
    title: String,
    selected: JoyColorPreset,
    isLightPreview: Boolean,
    onSelect: (JoyColorPreset) -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val activeInk = if (colors.isLight) colors.accentStart else colors.accentEnd
    val selectedSurfaceName = if (isLightPreview) selected.lightSurfaceLabel else selected.darkSurfaceLabel

    Column(modifier = Modifier.padding(vertical = 14.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = selectedSurfaceName,
                style = JoyTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.labelMedium.fontFamily,
                ),
                color = activeInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(JoyColorPreset.entries, key = { it.name }) { preset ->
                val isSelected = preset == selected
                val spec = remember(preset, isLightPreview) {
                    JoyPresetRegistry.spec(preset, isLightPreview)
                }
                val label = if (isLightPreview) preset.lightSurfaceLabel else preset.darkSurfaceLabel
                val orbColor = spec.neuSurface
                val checkTint = if (orbColor.luminance() > 0.62f) Color(0xFF1A1D24) else Color.White

                Column(
                    modifier = Modifier
                        .width(68.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { onSelect(preset) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .then(
                                when {
                                    isNothing -> Modifier
                                        .clip(CircleShape)
                                        .background(colors.nothingCanvas)
                                        .border(
                                            width = if (isSelected) 1.8.dp else 1.dp,
                                            color = if (isSelected) activeInk else colors.nothingBorder,
                                            shape = CircleShape,
                                        )
                                    colors.isNeumorph -> Modifier
                                        .neumorphicShadow(
                                            shape = CircleShape,
                                            surfaceColor = colors.neuSurface,
                                            offset = 3.5.dp,
                                            blur = 7.dp,
                                            isCircle = true,
                                        )
                                        .then(
                                            if (isSelected) Modifier.border(1.8.dp, activeInk, CircleShape)
                                            else Modifier,
                                        )
                                    else -> Modifier
                                        .clip(CircleShape)
                                        .background(colors.glassOverlay)
                                        .border(
                                            width = if (isSelected) 1.8.dp else 0.85.dp,
                                            color = if (isSelected) activeInk else colors.glassBorder,
                                            shape = CircleShape,
                                        )
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(spec.neuSurface, spec.neuCanvas),
                                    ),
                                )
                                .border(
                                    width = 0.75.dp,
                                    color = if (isLightPreview) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.14f),
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = checkTint,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = label,
                        style = JoyTheme.typography.labelMedium.copy(
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) activeInk else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * 25-preset button & accent color picker (plus "Auto / Match Surface") across all 3 UI styles.
 */
@Composable
internal fun AccentColorPicker(
    title: String,
    surfacePreset: JoyColorPreset,
    selectedAccent: JoyColorPreset?,
    isLightPreview: Boolean,
    onSelect: (JoyColorPreset?) -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val activeInk = if (colors.isLight) colors.accentStart else colors.accentEnd
    val surfaceSpec = remember(surfacePreset, isLightPreview) {
        JoyPresetRegistry.spec(surfacePreset, isLightPreview)
    }
    val activeLabel = selectedAccent?.accentLabel ?: "Auto (${surfacePreset.accentLabel})"

    Column(modifier = Modifier.padding(vertical = 14.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = activeLabel,
                style = JoyTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.labelMedium.fontFamily,
                ),
                color = activeInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "MATCH_SURFACE") {
                AccentSwatchItem(
                    label = "Auto",
                    accentStart = surfaceSpec.accentStart,
                    accentEnd = surfaceSpec.accentEnd,
                    isSelected = selectedAccent == null,
                    isAuto = true,
                    onClick = { onSelect(null) },
                )
            }

            items(JoyColorPreset.entries, key = { it.name }) { preset ->
                val spec = remember(preset, isLightPreview) {
                    JoyPresetRegistry.spec(preset, isLightPreview)
                }
                AccentSwatchItem(
                    label = preset.accentLabel,
                    accentStart = spec.accentStart,
                    accentEnd = spec.accentEnd,
                    isSelected = selectedAccent == preset,
                    isAuto = false,
                    onClick = { onSelect(preset) },
                )
            }
        }
    }
}

@Composable
private fun AccentSwatchItem(
    label: String,
    accentStart: Color,
    accentEnd: Color,
    isSelected: Boolean,
    isAuto: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val activeInk = if (colors.isLight) colors.accentStart else colors.accentEnd
    val checkTint = if (accentEnd.luminance() > 0.65f) Color(0xFF14161D) else Color.White

    if (colors.isNeumorph) {
        Column(
            modifier = Modifier
                .width(64.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.RadioButton,
                    onClick = onClick,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .neumorphicShadow(
                        shape = CircleShape,
                        surfaceColor = colors.neuSurface,
                        offset = 3.2.dp,
                        blur = 6.5.dp,
                        isCircle = true,
                    )
                    .then(
                        if (isSelected) Modifier.border(1.8.dp, accentEnd, CircleShape)
                        else Modifier,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(accentStart, accentEnd))),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = checkTint,
                            modifier = Modifier.size(16.dp),
                        )
                    } else if (isAuto) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Match surface",
                            tint = checkTint,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Text(
                text = label,
                style = JoyTheme.typography.labelMedium.copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (isSelected) activeInk else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    val tileShape = RoundedCornerShape(16.dp)
    val tileFill = when {
        isNothing && isSelected -> activeInk.copy(alpha = if (colors.isLight) 0.12f else 0.18f)
        isNothing -> colors.nothingCanvas
        isSelected -> activeInk.copy(alpha = if (colors.isLight) 0.14f else 0.24f)
        else -> colors.glassOverlay
    }

    Column(
        modifier = Modifier
            .width(68.dp)
            .clip(tileShape)
            .background(tileFill)
            .then(
                if (isNothing) {
                    Modifier.border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) activeInk else colors.nothingBorder,
                        shape = tileShape,
                    )
                } else {
                    Modifier.border(
                        width = if (isSelected) 1.4.dp else 0.85.dp,
                        brush = if (isSelected) {
                            Brush.linearGradient(listOf(accentStart, accentEnd))
                        } else {
                            liquidGlassRimBrush(colors)
                        },
                        shape = tileShape,
                    )
                },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 6.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(accentStart, accentEnd)))
                .border(0.85.dp, Color.White.copy(alpha = 0.72f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = checkTint,
                    modifier = Modifier.size(15.dp),
                )
            } else if (isAuto) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Match surface",
                    tint = checkTint,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 10.5.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (isSelected) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Compact horizontal scrollable swatch picker for quick theme preset selection.
 */
@Composable
internal fun ThemePresetPicker(
    selected: JoyColorPreset,
    isLightPreview: Boolean,
    onSelect: (JoyColorPreset) -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val activeInk = if (colors.isLight) colors.accentStart else colors.accentEnd

    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = selected.title,
                style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            Text(
                text = selected.subtitle,
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(JoyColorPreset.entries, key = { it.name }) { preset ->
                val isSelected = preset == selected
                val spec = remember(preset, isLightPreview) {
                    JoyPresetRegistry.spec(preset, isLightPreview)
                }
                val tileShape = RoundedCornerShape(16.dp)
                val tileFill = when {
                    isNothing && isSelected -> activeInk.copy(alpha = if (colors.isLight) 0.12f else 0.18f)
                    isNothing -> colors.nothingCanvas
                    isSelected -> activeInk.copy(alpha = if (colors.isLight) 0.14f else 0.24f)
                    else -> colors.glassOverlay
                }

                Column(
                    modifier = Modifier
                        .width(74.dp)
                        .clip(tileShape)
                        .background(tileFill)
                        .then(
                            if (isNothing) {
                                Modifier.border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) activeInk else colors.nothingBorder,
                                    shape = tileShape,
                                )
                            } else {
                                Modifier.border(
                                    width = if (isSelected) 1.5.dp else 0.85.dp,
                                    brush = if (isSelected) {
                                        Brush.linearGradient(listOf(activeInk, activeInk))
                                    } else {
                                        liquidGlassRimBrush(colors)
                                    },
                                    shape = tileShape,
                                )
                            },
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { onSelect(preset) },
                        )
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(spec.backgroundTertiary, spec.background),
                                ),
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(spec.accentStart, spec.accentEnd)))
                                .border(0.8.dp, Color.White.copy(alpha = 0.80f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = preset.title,
                        style = JoyTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}