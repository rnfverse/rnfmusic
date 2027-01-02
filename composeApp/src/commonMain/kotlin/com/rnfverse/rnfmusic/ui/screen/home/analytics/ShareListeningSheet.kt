package com.rnfverse.rnfmusic.ui.screen.home.analytics

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rnfverse.rnfmusic.expect.shareImage
import com.rnfverse.rnfmusic.expect.ui.toPngByteArray
import com.rnfverse.rnfmusic.ui.component.capture.capturable
import com.rnfverse.rnfmusic.ui.component.capture.rememberCaptureController
import com.rnfverse.rnfmusic.ui.theme.RnfColors
import com.rnfverse.rnfmusic.ui.theme.typo
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import multiplatform.network.cmptoast.ToastGravity
import multiplatform.network.cmptoast.showToast
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.circle_app_icon
import rnfmusic.composeapp.generated.resources.share
import rnfmusic.composeapp.generated.resources.share_listening_average
import rnfmusic.composeapp.generated.resources.share_listening_caption
import rnfmusic.composeapp.generated.resources.share_listening_failed
import rnfmusic.composeapp.generated.resources.share_listening_title

/** Shows the listening-time card and shares it as a picture, like sharing lyrics. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareListeningSheet(
    days: List<Pair<LocalDate, Long>>,
    selected: LocalDate,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val capture = rememberCaptureController()
    var busy by remember { mutableStateOf(false) }
    val chooserTitle = stringResource(Res.string.share_listening_title)
    val failed = stringResource(Res.string.share_listening_failed)
    val fileName = remember(selected) { "RnfMusic_listening_$selected.png" }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0B0F1E),
        contentColor = Color.White,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(chooserTitle, style = typo().titleLarge, modifier = Modifier.padding(bottom = 16.dp))
            // Only this card is captured and sent.
            Box(Modifier.capturable(capture)) { ShareListeningCard(days, selected) }
            Spacer(Modifier.height(18.dp))
            Button(
                enabled = !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        val bytes = capture.captureAsync().await().toPngByteArray()
                        val ok = bytes != null && shareImage(bytes, fileName, chooserTitle)
                        if (!ok) showToast(failed, ToastGravity.Bottom)
                        busy = false
                    }
                },
            ) { Text(stringResource(Res.string.share)) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** The picture itself: the day's total, the week as bars, and the RnfMusic mark. */
@Composable
fun ShareListeningCard(
    days: List<Pair<LocalDate, Long>>,
    selected: LocalDate,
) {
    val seconds = days.firstOrNull { it.first == selected }?.second ?: 0L
    val longest = days.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
    val average = if (days.isEmpty()) 0L else days.sumOf { it.second } / days.size
    Column(
        Modifier
            .width(320.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF0A1A38), Color(0xFF1A1450), Color(0xFF3E0F55))))
            .padding(24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(Res.drawable.circle_app_icon),
                contentDescription = null,
                modifier = Modifier.size(38.dp).clip(CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Text("RnfMusic", style = typo().titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(Modifier.height(30.dp))
        Text(
            formatListeningTime(seconds),
            style = typo().titleLarge.copy(brush = RnfColors.Gradient),
            fontSize = 50.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(Res.string.share_listening_caption, formatChartDay(selected)),
            style = typo().bodyLarge,
            color = Color.White.copy(alpha = 0.85f),
        )
        Spacer(Modifier.height(26.dp))
        Row(
            Modifier.fillMaxWidth().height(112.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEach { (day, s) ->
                val isSelected = day == selected
                val barHeight = (82.dp * (s.toFloat() / longest)).coerceAtLeast(4.dp)
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.62f)
                            .height(barHeight)
                            .clip(RoundedCornerShape(6.dp))
                            .let {
                                if (isSelected) {
                                    it.background(Brush.verticalGradient(listOf(RnfColors.Magenta, RnfColors.Indigo)))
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
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(Res.string.share_listening_average, formatListeningTime(average)),
            style = typo().bodySmall,
            color = Color.White.copy(alpha = 0.7f),
        )
    }
}
