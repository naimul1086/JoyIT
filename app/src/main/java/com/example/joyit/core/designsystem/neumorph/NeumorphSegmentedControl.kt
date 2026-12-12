package com.example.joyit.core.designsystem.neumorph

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme

/**
 * Solid Neumorph Segmented Control:
 * Raised matte pill track + elevated solid JoyAccent active pill (ZERO inner shadows!).
 */
@Composable
fun NeumorphSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = JoyTheme.colors
    val pillShape = CircleShape
    val isLight = colors.isLight
    val density = LocalDensity.current
    val safeSelected = selectedIndex.coerceIn(0, options.lastIndex)

    val activeAccent = if (isLight) colors.accentStart else colors.accentEnd
    val onAccent = if (activeAccent.luminance() > 0.65f) Color(0xFF14161D) else Color.White

    val outerLightShadowColor = colors.neuShadowLight.copy(alpha = if (isLight) 0.48f else 0.40f).toArgb()
    val outerDarkShadowColor = colors.neuShadowDark.copy(alpha = if (isLight) 0.56f else 0.80f).toArgb()
    val outerOffsetPx = with(density) { 4.dp.toPx() }
    val outerBlurPx = with(density) { 9.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .drawBehind {
                val r = size.height * 0.5f
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = outerDarkShadowColor
                        maskFilter = BlurMaskFilter(outerBlurPx, BlurMaskFilter.Blur.NORMAL)
                    }
                    val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = outerLightShadowColor
                        maskFilter = BlurMaskFilter(outerBlurPx * 0.72f, BlurMaskFilter.Blur.NORMAL)
                    }
                    native.drawRoundRect(
                        outerOffsetPx, outerOffsetPx,
                        size.width + outerOffsetPx, size.height + outerOffsetPx,
                        r, r, darkPaint,
                    )
                    native.drawRoundRect(
                        -outerOffsetPx * 0.72f, -outerOffsetPx * 0.72f,
                        size.width - outerOffsetPx * 0.72f, size.height - outerOffsetPx * 0.72f,
                        r, r, lightPaint,
                    )
                }
            }
            .clip(pillShape)
            .background(colors.neuSurface),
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
                label = "neuSegmentIndicator",
            )
            val pillLeftPx = with(density) { indicatorX.toPx() }
            val pillWidthPx = with(density) { itemWidth.toPx() }

            Box(
                modifier = Modifier
                    .offset(x = indicatorX)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = 6.dp,
                        shape = pillShape,
                        clip = false,
                        ambientColor = JoyAccent.glow.copy(alpha = 0.42f),
                        spotColor = JoyAccent.glow.copy(alpha = 0.48f),
                    )
                    .clip(pillShape)
                    .background(JoyAccent.brush),
            )

            Box(modifier = Modifier.fillMaxSize()) {
                NeuSegmentLabelsRow(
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
                NeuSegmentLabelsRow(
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
private fun NeuSegmentLabelsRow(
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