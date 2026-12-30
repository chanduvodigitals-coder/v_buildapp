package com.homeworkout.clone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowLeft
import androidx.compose.material.icons.filled.ArrowRight
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homeworkout.clone.data.catalog.LocalCatalog
import com.homeworkout.clone.data.local.LocalSessionRecord
import com.homeworkout.clone.ui.components.AppBackTopBar
import com.homeworkout.clone.ui.components.WorkoutArtwork
import com.homeworkout.clone.ui.i18n.LocalAppStrings
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import com.homeworkout.clone.ui.theme.RealDivider
import com.homeworkout.clone.ui.theme.RealGuideBg
import com.homeworkout.clone.ui.theme.RealGuideTextBlack
import com.homeworkout.clone.ui.theme.RealGuideTextGray
import com.homeworkout.clone.ui.theme.RealTextMuted
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * Full-screen interactive History Calendar & Weekly Summary (every date is clickable!).
 */
@Composable
fun HistoryScreen(
    sessions: List<LocalSessionRecord>,
    initialDateIso: String? = null,
    onBack: () -> Unit,
    onOpenWorkout: (Int) -> Unit
) {
    val s = LocalAppStrings.current
    val today = remember { LocalDate.now() }
    val initialDate = remember(initialDateIso) {
        initialDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
    }
    var currentMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var selectedDate by remember { mutableStateOf(initialDate) }
    var filterToSelectedDay by remember { mutableStateOf(initialDateIso != null) }

    val activeDates = remember(sessions) { sessions.map { it.localDate }.toSet() }
    val monthSessions = remember(sessions, currentMonth) {
        val prefix = String.format("%04d-%02d", currentMonth.year, currentMonth.monthValue)
        sessions.filter { it.localDate.startsWith(prefix) }
    }

    // Selected date's exact Sunday-Saturday week
    val weekStart = remember(selectedDate) { selectedDate.minusDays((selectedDate.dayOfWeek.value % 7).toLong()) }
    val weekEnd = remember(weekStart) { weekStart.plusDays(6) }
    val weekRangeLabel = remember(weekStart, weekEnd) {
        val fmt = DateTimeFormatter.ofPattern("MMM d")
        "${weekStart.format(fmt)} - ${weekEnd.format(fmt)}"
    }
    val weekSessions = remember(sessions, weekStart, weekEnd) {
        sessions.filter { rec ->
            val d = runCatching { LocalDate.parse(rec.localDate) }.getOrNull()
            d != null && !d.isBefore(weekStart) && !d.isAfter(weekEnd)
        }
    }
    val selectedDaySessions = remember(sessions, selectedDate) {
        val target = selectedDate.toString()
        sessions.filter { it.localDate == target }
    }
    val displayedSessions = if (filterToSelectedDay) selectedDaySessions else monthSessions
    val summaryList = if (filterToSelectedDay) weekSessions else monthSessions
    val totalDurSec = summaryList.sumOf { it.durationSec }
    val totalKcal = summaryList.sumOf { it.caloriesKcal }

    Column(
        modifier = Modifier.fillMaxSize().background(RealGuideBg)
    ) {
        AppBackTopBar(title = s.historyTitle, onBack = onBack)

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
            // Interactive Calendar Card
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            currentMonth = currentMonth.minusMonths(1)
                            selectedDate = currentMonth.atDay(1)
                            filterToSelectedDay = false
                        }) {
                            Icon(Icons.Default.ArrowLeft, contentDescription = "Previous month", tint = RealGuideTextGray)
                        }
                        Text(
                            text = String.format("%d/%02d", currentMonth.year, currentMonth.monthValue),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = RealGuideTextBlack
                        )
                        IconButton(onClick = {
                            currentMonth = currentMonth.plusMonths(1)
                            selectedDate = currentMonth.atDay(1)
                            filterToSelectedDay = false
                        }) {
                            Icon(Icons.Default.ArrowRight, contentDescription = "Next month", tint = RealGuideTextGray)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                            Text(
                                text = d,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontSize = 13.sp,
                                color = RealGuideTextGray
                            )
                        }
                    }

                    val firstDayOfMonth = currentMonth.atDay(1)
                    val startOffset = firstDayOfMonth.dayOfWeek.value % 7
                    val daysInMonth = currentMonth.lengthOfMonth()
                    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7

                    for (row in 0 until totalCells / 7) {
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                            for (col in 0..6) {
                                val cellIdx = row * 7 + col
                                val dayNum = cellIdx - startOffset + 1
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    if (dayNum in 1..daysInMonth) {
                                        val date = currentMonth.atDay(dayNum)
                                        val dateStr = date.toString()
                                        val isActive = activeDates.contains(dateStr)
                                        val isSelected = date == selectedDate
                                        val isToday = date == today
                                        val isFuture = date.isAfter(today)

                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isSelected && isActive -> RealBlueAction
                                                        isSelected -> Color(0xFF0D0722)
                                                        isActive -> Color(0xFF3E8BFF)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .then(
                                                    if (isToday && !isSelected) Modifier.border(1.8.dp, RealBlueAction, CircleShape)
                                                    else Modifier
                                                )
                                                .clickable {
                                                    selectedDate = date
                                                    filterToSelectedDay = true
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                fontSize = 15.sp,
                                                fontWeight = if (isSelected || isActive || isToday) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isSelected || isActive -> Color.White
                                                    isToday -> RealBlueAction
                                                    isFuture -> RealTextMuted
                                                    else -> RealGuideTextBlack
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            // Weekly Summary Header + optional "Show all month" toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.weeklySummary,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = RealGuideTextBlack
                    )
                    if (filterToSelectedDay) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFEEF4FF),
                            modifier = Modifier.clickable { filterToSelectedDay = false }
                        ) {
                            Text(
                                text = s.showAllMonth,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = RealBlueAction,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Summary Row Card (reflects selected day's week!)
            item {
                Column(modifier = Modifier.fillMaxWidth().background(Color.White)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = weekRangeLabel,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = RealGuideTextBlack
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${summaryList.size} ${s.metricWorkout}",
                                fontSize = 13.sp,
                                color = RealGuideTextGray
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFF4F81EE), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(LocalCatalog.formatDuration(totalDurSec), fontSize = 13.sp, color = RealGuideTextBlack)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFF6D3F), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(String.format("%.1f %s", totalKcal, s.metricKcal), fontSize = 13.sp, color = RealGuideTextBlack)
                            }
                        }
                    }
                    if (filterToSelectedDay) {
                        HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                        val dayLabel = selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy"))
                        val dayKcal = selectedDaySessions.sumOf { it.caloriesKcal }
                        Row(
                            modifier = Modifier.fillMaxWidth().background(Color(0xFFF6F8FC)).padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(dayLabel, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = RealGuideTextBlack)
                            Text(
                                "${selectedDaySessions.size} ${s.metricWorkout} · ${String.format("%.1f", dayKcal)} ${s.metricKcal}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RealBlueAction
                            )
                        }
                    }
                    HorizontalDivider(color = RealDivider)
                }
            }

            if (displayedSessions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().background(Color.White).padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (filterToSelectedDay) s.noWorkoutsDay else s.noWorkoutsMonth,
                            fontSize = 14.sp,
                            color = RealGuideTextGray
                        )
                    }
                }
            } else {
                items(displayedSessions, key = { it.id }) { rec ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .clickable { if (rec.workoutId in 1..9999) onOpenWorkout(rec.workoutId) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WorkoutArtwork(
                                imageKey = rec.imageKey,
                                contentDescription = rec.title,
                                modifier = Modifier.size(68.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.timestampLabel, fontSize = 13.sp, color = RealGuideTextGray)
                                Spacer(Modifier.height(2.dp))
                                Text(rec.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = RealGuideTextBlack)
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFF4F81EE), modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(LocalCatalog.formatDuration(rec.durationSec), fontSize = 12.sp, color = RealGuideTextGray)
                                    Spacer(Modifier.width(14.dp))
                                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFF6D3F), modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(String.format("%.1f %s", rec.caloriesKcal, s.metricKcal), fontSize = 12.sp, color = RealGuideTextGray)
                                }
                            }
                        }
                        HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                    }
                }
            }
        }
    }
}
