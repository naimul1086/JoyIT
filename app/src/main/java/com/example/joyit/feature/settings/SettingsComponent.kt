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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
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
import com.example.joyit.core.designsystem.components.neumorphicInset
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyColorPreset
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyPresetRegistry
import com.example.joyit.core.designsystem.theme.JoyTheme

@Composable
internal fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val isNeumorph = JoyTheme.colors.isNeumorph
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = JoyTheme.shapes.card,
        elevation = if (isNeumorph) 9.dp else JoyDimensions.ElevationSoft,
        floating = false,
    ) {
        Column(content = content)
    }
}

@Composable
internal fun SettingsDivider(startInset: Dp = 66.dp) {
    Box(
        modifier = Modifier
            .padding(start = startInset)
            .fillMaxWidth()
            .height(1.dp)
            .background(JoyTheme.colors.dividerPrimary),
    )
}

@Composable
internal fun SectionLabel(text: String) {
    val colors = JoyTheme.colors
    Text(
        text = if (colors.isNeumorph) text.uppercase() else text,
        style = if (colors.isNeumorph) {
            JoyTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.SemiBold,
            )
        } else {
            JoyTheme.typography.bodySmall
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
) {
    val colors = JoyTheme.colors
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
            elevation = if (colors.isNeumorph) 3.5.dp else 3.dp,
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
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        if (trailing != null) {
            Text(text = trailing, style = JoyTheme.typography.bodyMedium, color = colors.textSecondary)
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
        if (colors.isNeumorph) {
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
                        tint = if (activeAccent.luminance() > 0.65f) Color(0xFF14161D) else Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .neumorphicInset(
                            shape = CircleShape,
                            insetColor = colors.neuInset,
                            depth = 3.dp,
                            blur = 5.dp,
                        ),
                )
            }
        } else if (selected) {
            GlassIconBadge(modifier = Modifier.size(28.dp), shape = CircleShape, elevation = 2.dp) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = activeAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            Spacer(modifier = Modifier.size(28.dp))
        }
    }
}

/**
 * 24-preset surface theme picker for Appearance in Solid Neumorph mode.
 */
@Composable
internal fun SurfaceThemePicker(
    title: String,
    selected: JoyColorPreset,
    isLightPreview: Boolean,
    onSelect: (JoyColorPreset) -> Unit,
) {
    val colors = JoyTheme.colors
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
                style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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
                                if (isSelected) {
                                    Modifier
                                        .neumorphicInset(
                                            shape = CircleShape,
                                            insetColor = colors.neuInset,
                                            depth = 3.5.dp,
                                            blur = 6.dp,
                                        )
                                        .border(1.8.dp, activeInk, CircleShape)
                                } else {
                                    Modifier.neumorphicShadow(
                                        shape = CircleShape,
                                        surfaceColor = colors.neuSurface,
                                        offset = 3.5.dp,
                                        blur = 7.dp,
                                        isCircle = true,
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
 * 24-preset button & accent color picker (plus "Match Surface") supporting both Neumorph and Liquid Glass.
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
    val activeInk = if (colors.isLight) colors.accentStart else colors.accentEnd
    val surfaceSpec = remember(surfacePreset, isLightPreview) {
        JoyPresetRegistry.spec(surfacePreset, isLightPreview)
    }
    val activeLabel = selectedAccent?.accentLabel ?: "Match (${surfacePreset.accentLabel})"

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
                style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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
                    .then(
                        if (isSelected) {
                            Modifier
                                .neumorphicInset(
                                    shape = CircleShape,
                                    insetColor = colors.neuInset,
                                    depth = 3.5.dp,
                                    blur = 6.dp,
                                )
                                .border(1.8.dp, accentEnd, CircleShape)
                        } else {
                            Modifier.neumorphicShadow(
                                shape = CircleShape,
                                surfaceColor = colors.neuSurface,
                                offset = 3.2.dp,
                                blur = 6.5.dp,
                                isCircle = true,
                            )
                        },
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
    val tileFill = if (isSelected) {
        activeInk.copy(alpha = if (colors.isLight) 0.14f else 0.24f)
    } else {
        colors.glassOverlay
    }

    Column(
        modifier = Modifier
            .width(68.dp)
            .clip(tileShape)
            .background(tileFill)
            .border(
                width = if (isSelected) 1.4.dp else 0.85.dp,
                brush = if (isSelected) {
                    Brush.linearGradient(listOf(accentStart, accentEnd))
                } else {
                    liquidGlassRimBrush(colors)
                },
                shape = tileShape,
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
 * Compact horizontal scrollable swatch picker for Liquid Glass Appearance theme selection.
 */
@Composable
internal fun ThemePresetPicker(
    selected: JoyColorPreset,
    isLightPreview: Boolean,
    onSelect: (JoyColorPreset) -> Unit,
) {
    val colors = JoyTheme.colors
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
                val tileFill = if (isSelected) {
                    activeInk.copy(alpha = if (colors.isLight) 0.14f else 0.24f)
                } else {
                    colors.glassOverlay
                }

                Column(
                    modifier = Modifier
                        .width(74.dp)
                        .clip(tileShape)
                        .background(tileFill)
                        .border(
                            width = if (isSelected) 1.5.dp else 0.85.dp,
                            brush = if (isSelected) {
                                Brush.linearGradient(listOf(activeInk, activeInk))
                            } else {
                                liquidGlassRimBrush(colors)
                            },
                            shape = tileShape,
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