package com.rnfverse.rnfmusic.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rnfverse.domain.extension.now
import com.rnfverse.domain.repository.AnalyticsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** What the "Listening Today" tile shows: today, how it compares with yesterday, and the last seven days. */
class RnfHomeViewModel(
    private val analyticsRepository: AnalyticsRepository,
) : ViewModel() {
    data class Summary(
        val todaySeconds: Long = 0L,
        val yesterdaySeconds: Long = 0L,
        val weekSeconds: List<Long> = List(7) { 0L },
    ) {
        /**
         * Change in percent: today against yesterday, or, when yesterday has nothing, against your average on the
         * earlier days of the week that you listened. With no earlier listening at all, a first day shows +100%.
         * Null only when there is nothing to show (no listening today and nothing before).
         */
        val changePercent: Int?
            get() {
                val earlier = weekSeconds.dropLast(1).filter { it > 0 }
                val baseline = if (yesterdaySeconds > 0) yesterdaySeconds else if (earlier.isEmpty()) 0L else earlier.sum() / earlier.size
                return when {
                    baseline > 0 -> (((todaySeconds - baseline) * 100) / baseline).toInt().coerceAtMost(999)
                    todaySeconds > 0 -> 100
                    else -> null
                }
            }
    }

    private val _summary = MutableStateFlow(Summary())
    val summary: StateFlow<Summary> get() = _summary.asStateFlow()

    // Kept for the screens that only need the number.
    val todaySeconds: Long get() = _summary.value.todaySeconds

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val today = now().date
            val start = today.minus(DatePeriod(days = 6))
            val perDay =
                runCatching {
                    analyticsRepository.getDailyListeningSeconds(start.atTime(0, 0), today.atTime(23, 59, 59))
                }.getOrDefault(emptyMap())
            val week = (0..6).map { i -> perDay[start.plus(DatePeriod(days = i))] ?: 0L }
            _summary.value = Summary(week[6], week[5], week)
        }
    }
}
