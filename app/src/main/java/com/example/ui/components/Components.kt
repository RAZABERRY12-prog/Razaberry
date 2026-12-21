package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.local.XpHistoryEntity
import com.example.ui.theme.*

fun categoryColor(category: String): Color = when (category) {
    "College", "Class" -> CatCollege
    "Exam" -> ErrorCoral
    "Study", "Tech" -> CatStudy
    "Workout" -> CatWorkout
    "Personal", "Reflection" -> CatHabit
    "Sleep" -> CatSleep
    "Meal" -> OrangePeach
    "Mobility", "Hygiene", "Wake" -> OrangeBright
    "Commute", "Break", "Free" -> CatBreak
    else -> OrangeVibrant
}

fun categoryIcon(category: String): ImageVector = when (category) {
    "College", "Class" -> Icons.Rounded.School
    "Exam" -> Icons.Rounded.AssignmentLate
    "Study" -> Icons.Rounded.MenuBook
    "Tech" -> Icons.Rounded.Code
    "Workout" -> Icons.Rounded.FitnessCenter
    "Meal" -> Icons.Rounded.Restaurant
    "Commute" -> Icons.Rounded.DirectionsTransit
    "Break", "Free" -> Icons.Rounded.Coffee
    "Mobility" -> Icons.Rounded.SelfImprovement
    "Hygiene" -> Icons.Rounded.WaterDrop
    "Wake" -> Icons.Rounded.WbSunny
    "Reflection" -> Icons.Rounded.EditNote
    "Personal" -> Icons.Rounded.AutoAwesome
    "Sleep" -> Icons.Rounded.Bedtime
    else -> Icons.Rounded.Schedule
}

@Composable
fun SectionOutletCard(
    outletTag: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    collapsible: Boolean = true,
    initialExpanded: Boolean = true,
    onViewAll: (() -> Unit)? = null,
    viewAllLabel: String = "View all",
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initialExpanded) }
    val glowState = LocalRazaberryAccent.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("outlet_${outletTag.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accentColor.copy(alpha = glowState.borderGlowAlpha * 0.65f)),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onViewAll != null) {
                    TextButton(
                        onClick = onViewAll,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("view_all_${outletTag.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = viewAllLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (collapsible) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.testTag("toggle_${outletTag.lowercase().replace(" ", "_")}")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun StatPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    containerColor: Color = tint.copy(alpha = 0.14f),
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickableMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        modifier = modifier
            .heightIn(min = if (onClick != null) 48.dp else 34.dp)
            .clip(RoundedCornerShape(50))
            .then(clickableMod),
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AiNoticeBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = WarningDarkBg.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "AI notice",
                tint = WarningAmber,
                modifier = Modifier.size(18.dp).padding(top = 1.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = OrangeGlow
            )
        }
    }
}

@Composable
fun XpAnalyticsChart(
    history: List<XpHistoryEntity>,
    modifier: Modifier = Modifier,
    heightDp: Int = 140
) {
    val last7 = remember(history) {
        val today = DateUtils.todayIso()
        val map = history.associateBy { it.dateIso }
        (6 downTo 0).map { offset ->
            val d = DateUtils.addDaysIso(today, -offset)
            val entry = map[d]
            Triple(DateUtils.dayOfWeekShort(d).take(2), entry?.xpEarned ?: 0, entry?.tasksCompleted ?: 0)
        }
    }
    val maxXp = (last7.maxOfOrNull { it.second } ?: 100).coerceAtLeast(60)
    val accent = LocalRazaberryAccent.current
    val barBrush = Brush.verticalGradient(listOf(accent.bright, accent.primary, accent.deep))
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
        ) {
            val barCount = last7.size
            val slotWidth = size.width / barCount
            val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())
            val topPad = 14.dp.toPx()
            val bottomPad = 6.dp.toPx()
            val chartHeight = size.height - topPad - bottomPad

            // Subtle horizontal guide lines
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = topPad + chartHeight * (1f - frac)
                drawLine(
                    color = trackColor.copy(alpha = 0.6f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            last7.forEachIndexed { i, (_, xp, _) ->
                val cx = slotWidth * i + slotWidth / 2f
                val frac = (xp.toFloat() / maxXp.toFloat()).coerceIn(0.05f, 1f)
                val barH = chartHeight * frac
                // Track bar
                drawRoundRect(
                    color = trackColor.copy(alpha = 0.35f),
                    topLeft = Offset(cx - barWidth / 2f, topPad),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                // Active XP bar
                drawRoundRect(
                    brush = barBrush,
                    topLeft = Offset(cx - barWidth / 2f, topPad + chartHeight - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            last7.forEach { (label, xp, _) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${xp}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.soft
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun OrangeProgressBar(
    progress: Float,
    color: Color = MaterialTheme.colorScheme.primary,
    heightDp: Int = 8,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(color.copy(alpha = 0.8f), color)
                    )
                )
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}
