package com.example.joyit.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.findActivity
import com.example.joyit.service.playback.PlaybackObserver
import com.example.joyit.service.playback.SleepTimerManager
import com.example.joyit.service.playback.SleepTimerReminder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SleepTimerReminderViewModel @Inject constructor(
    private val sleepTimerManager: SleepTimerManager,
    observer: PlaybackObserver,
) : ViewModel() {

    val reminder: StateFlow<SleepTimerReminder?> = sleepTimerManager.reminder

    init {
        observer.start()
    }

    fun cancelSleepTimer() {
        sleepTimerManager.cancel()
    }
}

/**
 * Floating 5-second sleep timer warning banner shown across the entire app (Mini Player,
 * Now Playing, and Video Player) with a one-tap "Off" button to cancel the timer.
 */
@Composable
fun SleepTimerReminderHost(
    modifier: Modifier = Modifier,
    viewModel: SleepTimerReminderViewModel = hiltViewModel(),
) {
    val reminder by viewModel.reminder.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val isInPip = activity?.isInPictureInPictureMode == true

    var lastReminder by remember { mutableStateOf<SleepTimerReminder?>(null) }
    LaunchedEffect(reminder) {
        if (reminder != null) lastReminder = reminder
    }

    val shown = reminder ?: lastReminder

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 16.dp, end = 16.dp, top = 64.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = reminder != null && !isInPip,
            enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { -it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 },
        ) {
            if (shown != null) {
                SleepTimerReminderCard(
                    reminder = shown,
                    onTurnOff = viewModel::cancelSleepTimer,
                )
            }
        }
    }
}

@Composable
private fun SleepTimerReminderCard(
    reminder: SleepTimerReminder,
    onTurnOff: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val accent = if (isLight) JoyAccent.start else JoyAccent.end
    val accentBrush = JoyAccent.brush
    val offInk = if (accent.luminance() > 0.65f) Color(0xFF111111) else Color.White

    val animatedProgress by animateFloatAsState(
        targetValue = reminder.progress,
        animationSpec = tween(durationMillis = 90, easing = LinearEasing),
        label = "sleepReminderProgress",
    )

    GlassSurface(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = accent.copy(alpha = if (isLight) 0.45f else 0.55f),
                shape = JoyTheme.shapes.card,
            )
            // Prevent taps on the card from toggling underlying player controls.
            .pointerInput(Unit) { detectTapGestures { } },
        shape = JoyTheme.shapes.card,
        fill = colors.backgroundTertiary.copy(alpha = 0.96f),
        elevation = 14.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CountdownRingBadge(
                    seconds = reminder.remainingSeconds,
                    progress = animatedProgress,
                    accent = accent,
                    accentBrush = accentBrush,
                    trackColor = colors.textPrimary.copy(alpha = if (isLight) 0.10f else 0.14f),
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sleep timer ending",
                        style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (reminder.isEndOfItem) {
                            "Pausing at end in ${reminder.remainingSeconds}s"
                        } else {
                            "Pausing playback in ${reminder.remainingSeconds}s"
                        },
                        style = JoyTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 72.dp, minHeight = 40.dp)
                        .clip(JoyTheme.shapes.pill)
                        .background(accentBrush)
                        .border(0.75.dp, Color.White.copy(alpha = 0.30f), JoyTheme.shapes.pill)
                        .glassClickable(
                            onClickLabel = "Turn off sleep timer",
                            onClick = onTurnOff,
                        )
                        .testTag("sleep_timer_reminder_off_button")
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = offInk,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Off",
                        style = JoyTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = offInk,
                        maxLines = 1,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(JoyTheme.shapes.pill)
                    .background(colors.textPrimary.copy(alpha = if (isLight) 0.10f else 0.14f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(JoyTheme.shapes.pill)
                        .background(accentBrush),
                )
            }
        }
    }
}

@Composable
private fun CountdownRingBadge(
    seconds: Int,
    progress: Float,
    accent: Color,
    accentBrush: Brush,
    trackColor: Color,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 3.dp.toPx()
            val inset = strokePx / 2f + 1.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            drawArc(
                brush = accentBrush,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Text(
            text = "$seconds",
            style = JoyTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = accent,
            maxLines = 1,
        )
    }
}