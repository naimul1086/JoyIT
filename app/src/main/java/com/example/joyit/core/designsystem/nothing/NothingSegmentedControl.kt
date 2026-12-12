package com.example.joyit.core.designsystem.nothing

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Minimalist 1.dp framed monochrome capsule with crisp solid active accent pill. */
@Composable
fun NothingSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = JoyTheme.colors
    val pillShape = CircleShape
    val density = LocalDensity.current
    val safeSelected = selectedIndex.coerceIn(0, options.lastIndex)

    val activeAccent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val onAccent = if (activeAccent.luminance() > 0.65f) Color(0xFF111114) else Color.White

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(pillShape)
            .background(colors.nothingSurface)
            .border(1.dp, colors.nothingBorder, pillShape),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
        ) {
            val itemWidth = maxWidth / options.size
            val indicatorX by animateDpAsState(
                targetValue = itemWidth * safeSelected,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                label = "nothingSegmentIndicator",
            )
            val pillLeftPx = with(density) { indicatorX.toPx() }
            val pillWidthPx = with(density) { itemWidth.toPx() }

            Box(
                modifier = Modifier
                    .offset(x = indicatorX)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(pillShape)
                    .background(activeAccent),
            )

            Box(modifier = Modifier.fillMaxSize()) {
                NothingSegmentLabelsRow(
                    options = options,
                    selectedIndex = safeSelected,
                    textColor = colors.textSecondary,
                    onSelect = onSelect,
                    includeSemantics = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val pillPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(pillLeftPx, 0f, pillLeftPx + pillWidthPx, size.height),
                                        cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
                                    ),
                                )
                            }
                            clipPath(pillPath, clipOp = ClipOp.Difference) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )
                NothingSegmentLabelsRow(
                    options = options,
                    selectedIndex = safeSelected,
                    textColor = onAccent,
                    onSelect = onSelect,
                    includeSemantics = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val pillPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(pillLeftPx, 0f, pillLeftPx + pillWidthPx, size.height),
                                        cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
                                    ),
                                )
                            }
                            clipPath(pillPath, clipOp = ClipOp.Intersect) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun NothingSegmentLabelsRow(
    options: List<String>,
    selectedIndex: Int,
    textColor: Color,
    onSelect: (Int) -> Unit,
    includeSemantics: Boolean,
    modifier: Modifier = Modifier,
) {
    val labelStyle = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
    Row(modifier = modifier) {
        options.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex
            val itemModifier = if (includeSemantics) {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { this.selected = isSelected }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(index) },
                    )
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            }
            Box(
                modifier = itemModifier,
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = labelStyle,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }
    }
}