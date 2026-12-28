package com.rnfverse.rnfmusic.ui.screen.home.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rnfverse.rnfmusic.ui.theme.typo
import com.rnfverse.rnfmusic.viewModel.AnalyticsViewModel
import org.jetbrains.compose.resources.stringResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.cancel
import rnfmusic.composeapp.generated.resources.delete
import rnfmusic.composeapp.generated.resources.delete_all_history
import rnfmusic.composeapp.generated.resources.delete_all_history_confirm
import rnfmusic.composeapp.generated.resources.delete_day_history
import rnfmusic.composeapp.generated.resources.delete_day_history_confirm
import rnfmusic.composeapp.generated.resources.share
import rnfmusic.composeapp.generated.resources.share_listening_text
import rnfmusic.composeapp.generated.resources.daily_listening_average
import rnfmusic.composeapp.generated.resources.daily_listening_time

/**
 * Listening time per day, like a phone's screen-on time: seven bars for a week, tap a bar to read
 * that day's total, arrows to go to earlier weeks. Built from the same play events as the rest of
 * Analytics (listened seconds, grouped by the local calendar day).
 */
@Composable
fun DailyListeningSection(
    viewModel: AnalyticsViewModel,
    inset: Dp,
) {
    val state by viewModel.dailyListening.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadDailyListening() }
    val days = state.days
    if (days.isEmpty()) return

    val selected = state.selected ?: days.last().first
    val selectedSeconds = days.firstOrNull { it.first == selected }?.second ?: 0L
    val maxSeconds = days.maxOf { it.second }.coerceAtLeast(1L)
    val average = days.sumOf { it.second } / days.size
    val canGoForward = state.weekOffset > 0
    val barShape = RoundedCornerShape(6.dp)
    var showShare by remember { mutableStateOf(false) }

    if (showShare) {
        ShareListeningSheet(days = days, selected = selected, onDismiss = { showShare = false })
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = inset, vertical = 12.dp),
    ) {
        Text(
            stringResource(Res.string.daily_listening_time),
            style = typo().titleMedium,
            color = Color.White,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "‹",
                style = typo().titleLarge,
                color = Color.White,
                modifier =
                    Modifier
                        .clickable { viewModel.stepDailyWeek(-1) }
                        .padding(horizontal = 14.dp, vertical = 4.dp),
            )
            Text(
                "${formatChartDayShort(days.first().first)} – ${formatChartDayShort(days.last().first)}",
                style = typo().bodySmall,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Text(
                "›",
                style = typo().titleLarge,
                color = Color.White.copy(alpha = if (canGoForward) 1f else 0.25f),
                modifier =
                    Modifier
                        .clickable(enabled = canGoForward) { viewModel.stepDailyWeek(1) }
                        .padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(formatChartDay(selected), style = typo().bodySmall, color = Color.White.copy(alpha = 0.7f))
        Text(
            formatListeningTime(selectedSeconds),
            style = typo().titleLarge,
            fontSize = 30.sp,
            color = Color.White,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEach { (day, seconds) ->
                val isSelected = day == selected
                val barHeight = (92.dp * (seconds.toFloat() / maxSeconds)).coerceAtLeast(4.dp)
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { viewModel.selectDay(day) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.6f)
                            .height(barHeight)
                            .clip(barShape)
                            .let {
                                if (isSelected) {
                                    it.background(
                                        Brush.verticalGradient(listOf(Color(0xFFD946EF), Color(0xFF6366F1))),
                                    )
                                } else {
                                    it.background(Color.White.copy(alpha = 0.25f))
                                }
                            },
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        weekdayFullName(day.dayOfWeek).take(1).uppercase(),
                        style = typo().bodySmall,
                        color = Color.White.copy(alpha = if (isSelected) 1f else 0.6f),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "${stringResource(Res.string.daily_listening_average)}: ${formatListeningTime(average)}",
            style = typo().bodySmall,
            color = Color.White.copy(alpha = 0.7f),
        )
        TextButton(onClick = { showShare = true }) {
            Text(stringResource(Res.string.share), color = Color.White)
        }
    }
}
