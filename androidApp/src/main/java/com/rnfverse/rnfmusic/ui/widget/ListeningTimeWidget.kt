package com.rnfverse.rnfmusic.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.rnfverse.domain.extension.now
import com.rnfverse.domain.repository.AnalyticsRepository
import com.rnfverse.rnfmusic.MainActivity
import com.rnfverse.rnfmusic.R
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private val TimeBg = Color(0xFF0B1226)
private val TimeCyan = Color(0xFF22D3EE)
private val TimeMuted = Color.White.copy(alpha = 0.65f)

private data class DayBar(
    val letter: String,
    val seconds: Long,
    val isToday: Boolean,
)

/** "2h 15m", "45m" or "30s". */
private fun timeText(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m"
        else -> "${seconds}s"
    }
}

/**
 * How long you listened today, with the last seven days as bars, like a phone's screen-on time.
 * It reads the same play history as the Analytics page; the numbers are fetched once per update
 * (every 30 minutes, and each time the app is left), never while the widget is drawn.
 */
class ListeningTimeWidget :
    GlanceAppWidget(),
    KoinComponent {
    override val sizeMode: SizeMode = SizeMode.Exact

    private val analyticsRepository by inject<AnalyticsRepository>()

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val today = now().date
        val start = today.minus(DatePeriod(days = 6))
        val perDay =
            runCatching {
                analyticsRepository.getDailyListeningSeconds(start.atTime(0, 0), today.atTime(23, 59, 59))
            }.getOrDefault(emptyMap())
        val days =
            (0..6).map { i ->
                val d = start.plus(DatePeriod(days = i))
                DayBar(d.dayOfWeek.name.first().toString(), perDay[d] ?: 0L, d == today)
            }
        val label = context.getString(R.string.widget_time_label)
        val todayText = context.getString(R.string.widget_time_today)
        val averageText = context.getString(R.string.widget_time_average)
        provideContent { Content(days, label, todayText, averageText) }
    }

    @Composable
    private fun Content(
        days: List<DayBar>,
        label: String,
        todayText: String,
        averageText: String,
    ) {
        val today = days.last()
        val longest = days.maxOf { it.seconds }.coerceAtLeast(1L)
        val average = days.sumOf { it.seconds } / days.size
        Box(
            GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(TimeBg))
                .cornerRadius(24.dp)
                .padding(14.dp)
                .clickable(actionStartActivity<MainActivity>()),
        ) {
            Column(GlanceModifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        provider = ImageProvider(R.drawable.rounded_insights_24),
                        contentDescription = null,
                        modifier = GlanceModifier.size(18.dp),
                        colorFilter = ColorFilter.tint(ColorProvider(TimeCyan)),
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    Text(label, style = TextStyle(color = ColorProvider(TimeMuted), fontSize = 12.sp))
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        timeText(today.seconds),
                        style = TextStyle(color = ColorProvider(Color.White), fontSize = 30.sp, fontWeight = FontWeight.Bold),
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    Text(
                        todayText,
                        modifier = GlanceModifier.padding(bottom = 5.dp),
                        style = TextStyle(color = ColorProvider(TimeMuted), fontSize = 12.sp),
                    )
                }
                Spacer(GlanceModifier.defaultWeight())
                Row(GlanceModifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.Bottom) {
                    days.forEach { day ->
                        Column(
                            GlanceModifier.defaultWeight().fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Box(
                                GlanceModifier
                                    .width(12.dp)
                                    .height(maxOf(4f, 40f * day.seconds / longest).dp)
                                    .background(ColorProvider(if (day.isToday) TimeCyan else Color.White.copy(alpha = 0.25f)))
                                    .cornerRadius(4.dp),
                            ) {}
                            Text(
                                day.letter,
                                style =
                                    TextStyle(
                                        color = ColorProvider(if (day.isToday) Color.White else TimeMuted),
                                        fontSize = 10.sp,
                                    ),
                            )
                        }
                    }
                }
                Text(
                    "$averageText ${timeText(average)}",
                    modifier = GlanceModifier.padding(top = 4.dp),
                    style = TextStyle(color = ColorProvider(TimeMuted), fontSize = 11.sp),
                )
            }
        }
    }
}
