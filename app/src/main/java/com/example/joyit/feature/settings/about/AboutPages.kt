@file:OptIn(ExperimentalLayoutApi::class)

package com.example.joyit.feature.settings.about

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassIconBadge
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme

/** A settings page: a back button and title on top, scrollable content below. */
@Composable
fun SettingsSubPage(
    title: String,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val h = JoyDimensions.ScreenHorizontal
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = h, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                size = if (isNeumorph || isNothing) 42.dp else 40.dp,
                iconSize = 20.dp,
            )
            if (isNeumorph || isNothing) {
                Text(
                    text = title.uppercase(),
                    style = JoyTheme.typography.labelMedium.copy(
                        fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.labelMedium.fontFamily,
                        fontSize = 14.sp,
                        letterSpacing = 2.2.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.size(42.dp))
            } else {
                Text(
                    text = title,
                    style = JoyTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = h)
                .padding(bottom = contentPadding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
private fun InfoCard(
    title: String?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = when {
            isNothing -> RoundedCornerShape(18.dp)
            isNeumorph -> RoundedCornerShape(22.dp)
            else -> JoyTheme.shapes.card
        },
        fill = if (isNothing) colors.nothingSurface else colors.glassPrimary,
        elevation = if (isNeumorph) 7.dp else 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (title != null) {
                Text(
                    text = if (isNothing) "// ${title.uppercase()}" else title,
                    style = if (isNothing) {
                        JoyTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.0.sp,
                        )
                    } else {
                        JoyTheme.typography.titleMedium
                    },
                    color = colors.textPrimary,
                )
            }
            content()
        }
    }
}

@Composable
private fun Divider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(JoyTheme.colors.dividerPrimary),
    )
}

@Composable
private fun FactRow(label: String, value: String) {
    val colors = JoyTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = JoyTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.width(110.dp),
        )
        Text(
            text = value,
            style = JoyTheme.typography.bodyMedium,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BulletLine(text: String) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = if (colors.isNothing) "//" else "•",
            style = JoyTheme.typography.bodyMedium.copy(
                fontFamily = if (colors.isNothing) FontFamily.Monospace else JoyTheme.typography.bodyMedium.fontFamily,
            ),
            color = if (colors.isNothing) accent else colors.textSecondary,
        )
        Text(
            text = text,
            style = JoyTheme.typography.bodyMedium,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun Chip(text: String) {
    val colors = JoyTheme.colors
    Box(
        modifier = Modifier
            .then(
                when {
                    colors.isNothing -> Modifier
                        .clip(JoyTheme.shapes.pill)
                        .background(colors.nothingCanvas)
                        .border(1.dp, colors.nothingBorder, JoyTheme.shapes.pill)
                    colors.isNeumorph -> Modifier
                        .neumorphicShadow(
                            shape = JoyTheme.shapes.pill,
                            surfaceColor = colors.neuSurface,
                            offset = 2.5.dp,
                            blur = 5.dp,
                            cornerRadius = 20.dp,
                        )
                        .clip(JoyTheme.shapes.pill)
                    else -> Modifier
                        .clip(JoyTheme.shapes.pill)
                        .background(colors.textPrimary.copy(alpha = 0.08f))
                },
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            style = if (colors.isNothing) {
                JoyTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            } else {
                JoyTheme.typography.bodySmall
            },
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun ChipGroup(label: String, items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = JoyTheme.typography.bodySmall, color = JoyTheme.colors.textSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEach { Chip(it) }
        }
    }
}

@Composable
private fun NavRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val accentTint = if (colors.isLight) colors.accentStart else colors.accentEnd
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassClickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (colors.isNeumorph || colors.isNothing) {
            GlassIconBadge(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                elevation = 3.dp,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.iconPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = JoyTheme.typography.bodyLarge, color = colors.textPrimary)
            if (subtitle != null) {
                Text(text = subtitle, style = JoyTheme.typography.bodySmall, color = colors.textSecondary)
            }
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
fun CreatorPhoto(size: Dp, modifier: Modifier = Modifier) {
    val colors = JoyTheme.colors
    val context = LocalContext.current
    val resId = remember { context.resources.getIdentifier("creator", "drawable", context.packageName) }
    Box(
        modifier = modifier
            .size(size)
            .then(
                when {
                    colors.isNothing -> Modifier
                        .clip(CircleShape)
                        .background(colors.nothingSurface)
                        .border(1.dp, colors.nothingBorder, CircleShape)
                    colors.isNeumorph -> Modifier
                        .neumorphicShadow(CircleShape, elevation = 6.dp, offset = 3.5.dp, isCircle = true)
                        .clip(CircleShape)
                    else -> Modifier
                        .clip(CircleShape)
                        .background(colors.backgroundTertiary)
                        .border(1.dp, colors.dividerPrimary, CircleShape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (resId != 0) {
            Image(
                painter = painterResource(resId),
                contentDescription = "MD Naimul Islam",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = "N",
                style = JoyTheme.typography.headlineLarge,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
fun AboutCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .glassClickable(onClick = onClick),
        shape = when {
            isNothing -> RoundedCornerShape(18.dp)
            isNeumorph -> RoundedCornerShape(22.dp)
            else -> JoyTheme.shapes.card
        },
        fill = if (isNothing) colors.nothingSurface else colors.glassPrimary,
        elevation = if (isNeumorph) 7.dp else 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(if (isNeumorph || isNothing) 16.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CreatorPhoto(size = 48.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "About JoyIT",
                    style = JoyTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Player, team and creator",
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textSecondary,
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
}

@Composable
fun AboutHubPage(
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    onPlayerInfo: () -> Unit,
    onTeamInfo: () -> Unit,
    onCreator: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    SettingsSubPage(title = "About", onBack = onBack, contentPadding = contentPadding) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .glassClickable(onClick = onCreator),
            shape = when {
                isNothing -> RoundedCornerShape(18.dp)
                isNeumorph -> RoundedCornerShape(22.dp)
                else -> JoyTheme.shapes.card
            },
            fill = if (isNothing) colors.nothingSurface else colors.glassPrimary,
            elevation = if (isNeumorph) 7.dp else 4.dp,
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CreatorPhoto(size = 64.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Learn about the creator",
                        style = JoyTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "MD Naimul Islam",
                        style = JoyTheme.typography.bodyMedium,
                        color = colors.textSecondary,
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

        InfoCard(title = null) {
            NavRow(Icons.Rounded.Info, "Player info", "What JoyIT is and what it can do", onPlayerInfo)
            Divider()
            NavRow(Icons.Rounded.Groups, "Team info", "The people behind JoyIT", onTeamInfo)
            Divider()
            NavRow(Icons.Rounded.Person, "Creator", "MD Naimul Islam", onCreator)
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun PlayerInfoPage(
    onBack: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "1.0"
    }
    SettingsSubPage(title = "Player info", onBack = onBack, contentPadding = contentPadding) {
        InfoCard(title = "JoyIT") {
            Text(
                text = "A clean, modern video and music player for the files on your phone.",
                style = JoyTheme.typography.bodyMedium,
                color = JoyTheme.colors.textSecondary,
            )
            Divider()
            FactRow("Version", version)
            FactRow("Platform", "Android")
            FactRow("Language", "Kotlin")
            FactRow("Interface", "Jetpack Compose")
        }
        InfoCard(title = "Built with") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Media3 ExoPlayer", "MediaStore", "Room", "Hilt", "Coroutines and Flow", "MVVM").forEach { Chip(it) }
            }
        }
        InfoCard(title = "What it does") {
            BulletLine("Plays video and music from your own device, with background audio")
            BulletLine("Gestures: brightness, volume, seek, double tap and hold for 2x")
            BulletLine("Queue with shuffle and repeat, sleep timer and picture-in-picture")
            BulletLine("Subtitles and audio tracks, with an equalizer for video and music")
            BulletLine("Playlists, favorites and selecting many files at once")
            BulletLine("Rename, share, delete with a Recycle bin")
            BulletLine("Light, dark or system theme with Liquid Glass, Solid Neumorph & Nothing UI")
            BulletLine("12 custom app typography fonts with live instant preview")
        }
    }
}

private data class TeamMember(val name: String, val role: String)

private val teamMembers = listOf(
    TeamMember("MD Naimul Islam", "Creator and Android developer"),
)

private data class Inspirer(val name: String, val place: String)

private val inspirers = listOf(
    Inspirer("Anika Tahsin", "Northern University Bangladesh"),
    Inspirer("Farhana Urme", "Northern University Bangladesh"),
    Inspirer("Kamrun Nahar Pushpita", "Northern University Bangladesh"),
    Inspirer("GM Sourav", "City University"),
    Inspirer("Y A Muzahid", "Dhaka International University"),
)

private fun initialsOf(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(1).uppercase()
        else -> (words.first().take(1) + words.last().take(1)).uppercase()
    }
}

@Composable
private fun TeamLogo(size: Dp) {
    val colors = JoyTheme.colors
    val context = LocalContext.current
    val resId = remember { context.resources.getIdentifier("team_logo", "drawable", context.packageName) }
    Box(
        modifier = Modifier
            .size(size)
            .then(
                if (colors.isNeumorph) {
                    Modifier.neumorphicShadow(CircleShape, elevation = 8.dp, offset = 4.dp, isCircle = true)
                } else {
                    Modifier
                },
            )
            .clip(CircleShape)
            .background(if (colors.isNothing) colors.nothingSurface else colors.backgroundTertiary)
            .border(2.dp, JoyAccent.brush, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (resId != 0) {
            Image(
                painter = painterResource(resId),
                contentDescription = "Team Code & Gears",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = "C&G",
                style = JoyTheme.typography.headlineLarge,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun InitialAvatar(name: String, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(JoyAccent.brush),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initialsOf(name),
            style = JoyTheme.typography.titleMedium,
            color = Color.White,
        )
    }
}

@Composable
fun TeamInfoPage(
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    onCreator: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    SettingsSubPage(title = "Team info", onBack = onBack, contentPadding = contentPadding) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = when {
                isNothing -> RoundedCornerShape(18.dp)
                isNeumorph -> RoundedCornerShape(22.dp)
                else -> JoyTheme.shapes.card
            },
            fill = if (isNothing) colors.nothingSurface else colors.glassPrimary,
            elevation = if (isNeumorph) 7.dp else 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TeamLogo(size = 104.dp)
                Text(
                    text = "Team Code & Gears",
                    style = JoyTheme.typography.headlineLarge,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    text = "The team behind JoyIT",
                    style = JoyTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        Text(
            text = if (isNothing) "// CORE TEAM" else "Core team",
            style = if (isNothing) {
                JoyTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, letterSpacing = 1.2.sp)
            } else {
                JoyTheme.typography.bodySmall
            },
            color = colors.textSecondary,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
        )
        InfoCard(title = null) {
            teamMembers.forEachIndexed { index, member ->
                if (index > 0) Divider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassClickable(onClick = onCreator)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CreatorPhoto(size = 48.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = member.name, style = JoyTheme.typography.bodyLarge, color = colors.textPrimary)
                        Text(text = member.role, style = JoyTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.iconSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Text(
            text = if (isNothing) "// INSPIRATION" else "People who always inspire me",
            style = if (isNothing) {
                JoyTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, letterSpacing = 1.2.sp)
            } else {
                JoyTheme.typography.bodySmall
            },
            color = colors.textSecondary,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
        )
        InfoCard(title = null) {
            inspirers.forEachIndexed { index, person ->
                if (index > 0) Divider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    InitialAvatar(name = person.name, size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = person.name, style = JoyTheme.typography.bodyLarge, color = colors.textPrimary)
                        Text(text = person.place, style = JoyTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun CreatorPage(
    onBack: () -> Unit,
    contentPadding: PaddingValues,
) {
    val colors = JoyTheme.colors
    val uriHandler = LocalUriHandler.current
    SettingsSubPage(title = "Creator", onBack = onBack, contentPadding = contentPadding) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CreatorPhoto(size = 128.dp)
            Text(
                text = "MD Naimul Islam",
                style = JoyTheme.typography.headlineLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                text = "Aspiring Software Engineer | Android Developer",
                style = JoyTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }

        InfoCard(title = "Education") {
            FactRow("University", "Northern University Bangladesh")
            FactRow("Department", "Computer Science and Engineering")
            FactRow("Semester", "11th")
            FactRow("Graduation", "May 2027")
        }

        InfoCard(title = "Interests") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "Android development",
                    "Software engineering",
                    "Backend development",
                    "Mobile apps",
                    "AI and machine learning",
                ).forEach { Chip(it) }
            }
        }

        InfoCard(title = "Skills") {
            ChipGroup("Languages", listOf("Kotlin", "Java", "C++", "C"))
            ChipGroup("Android", listOf("Android SDK", "XML UI", "Room", "Firebase", "Retrofit", "REST APIs"))
            ChipGroup("Architecture", listOf("MVVM", "MVC", "Clean Architecture"))
            ChipGroup("Tools", listOf("Android Studio", "IntelliJ IDEA", "VS Code", "Git and GitHub", "Spring Boot (learning)"))
        }

        InfoCard(title = "Projects") {
            BulletLine("JoyIT: Android audio and video player")
            BulletLine("EasyBuy: e-commerce Android app with Firebase, Retrofit and Room")
            BulletLine("CampusConnect: planned Android app with a Spring Boot backend")
            BulletLine("Secure Auth: Spring Boot backend with JWT and PostgreSQL")
            BulletLine("Multi-game arcade in C++")
        }

        InfoCard(title = "Research") {
            Text(
                text = "Students' depression detection using EEG signals",
                style = JoyTheme.typography.bodyLarge,
                color = colors.textPrimary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("EEG processing", "PCA", "1D CNN", "Machine learning", "LOSO evaluation").forEach { Chip(it) }
            }
        }

        InfoCard(title = "Goals") {
            BulletLine("Become a skilled software engineer, strong in Android and backend")
            BulletLine("Computer science, AI and machine learning studies")
        }

        InfoCard(title = "Find me") {
            LinkRow("GitHub", "naimul1086") { open(uriHandler, "https://github.com/naimul1086") }
            Divider()
            LinkRow("LinkedIn", "naimul1086") { open(uriHandler, "https://linkedin.com/in/naimul1086/") }
            Divider()
            LinkRow("LeetCode", "Naimul_1086") { open(uriHandler, "https://leetcode.com/u/Naimul_1086/") }
        }
    }
}

@Composable
private fun LinkRow(label: String, value: String, onClick: () -> Unit) {
    val colors = JoyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassClickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = JoyTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.width(110.dp),
        )
        Text(
            text = value,
            style = JoyTheme.typography.bodyMedium,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open",
            tint = colors.iconSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun open(handler: androidx.compose.ui.platform.UriHandler, url: String) {
    try {
        handler.openUri(url)
    } catch (_: Exception) {
    }
}