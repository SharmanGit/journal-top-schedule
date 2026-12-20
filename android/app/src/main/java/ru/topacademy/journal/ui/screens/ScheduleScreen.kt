package ru.topacademy.journal.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.topacademy.journal.domain.model.BranchInfo
import ru.topacademy.journal.domain.model.LessonStatus
import ru.topacademy.journal.domain.model.StudentLesson
import ru.topacademy.journal.ui.theme.ActiveGreen
import ru.topacademy.journal.ui.theme.ActiveGreenBg
import ru.topacademy.journal.ui.theme.AmberBg
import ru.topacademy.journal.ui.theme.AmberPrimary
import ru.topacademy.journal.ui.theme.BlueAccent
import ru.topacademy.journal.ui.theme.BlueBg
import ru.topacademy.journal.ui.theme.LocalJournalColors
import ru.topacademy.journal.ui.theme.VioletAccent
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ScheduleScreen(
    branches: List<BranchInfo>,
    activeBranchId: String,
    selectedWeekStart: LocalDate,
    selectedDate: LocalDate,
    lessons: List<StudentLesson>,
    statuses: Map<String, LessonStatus>,
    onSelectBranch: (String) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onToday: () -> Unit
) {
    val colors = LocalJournalColors.current
    val isoFmt = DateTimeFormatter.ISO_LOCAL_DATE
    val monthFmt = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru"))
    val selectedDateStr = selectedDate.format(isoFmt)

    val dayLessons = lessons
        .filter { it.date == selectedDateStr }
        .filter { activeBranchId == "all" || it.branchId == activeBranchId }
        .sortedBy { it.startTime }

    val dayNames = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")

    Column(modifier = Modifier.fillMaxSize()) {
        if (branches.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeBranchId == "all",
                    onClick = { onSelectBranch("all") },
                    label = { Text("Все", fontSize = 12.sp) }
                )
                branches.forEach { branch ->
                    FilterChip(
                        selected = activeBranchId == branch.id,
                        onClick = { onSelectBranch(branch.id) },
                        label = { Text(branch.name, fontSize = 12.sp) }
                    )
                }
            }
        }

        // Week navigation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { onShiftWeek(-1) }) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Предыдущая неделя", tint = colors.textPrimary)
            }
            Text(
                text = selectedWeekStart.format(monthFmt).replaceFirstChar { it.uppercase() },
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier.clickable(onClick = onToday)
            )
            IconButton(onClick = { onShiftWeek(1) }) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Следующая неделя", tint = colors.textPrimary)
            }
        }

        // Day ribbon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val today = LocalDate.now()
            for (i in 0..6) {
                val day = selectedWeekStart.plusDays(i.toLong())
                val isSelected = day == selectedDate
                val isToday = day == today
                val hasLessons = lessons.any {
                    it.date == day.format(isoFmt) &&
                        (activeBranchId == "all" || it.branchId == activeBranchId)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) BlueAccent else colors.card)
                        .border(
                            width = 1.dp,
                            color = when {
                                isSelected -> BlueAccent
                                isToday -> AmberPrimary
                                else -> colors.border
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectDate(day) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = dayNames[i],
                        fontSize = 10.sp,
                        color = if (isSelected) Color.White.copy(alpha = 0.85f) else colors.textMuted
                    )
                    Text(
                        text = day.dayOfMonth.toString(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                when {
                                    !hasLessons -> Color.Transparent
                                    isSelected -> Color.White
                                    else -> ActiveGreen
                                }
                            )
                    )
                }
            }
        }

        // Lessons list
        if (dayLessons.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "На этот день пар нет — можно отдохнуть или закрыть ДЗ",
                    color = colors.textSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(dayLessons, key = { it.id }) { lesson ->
                    LessonCard(
                        lesson = lesson,
                        status = statuses[lesson.id] ?: LessonStatus.UPCOMING
                    )
                }
            }
        }
    }
}

@Composable
private fun LessonCard(lesson: StudentLesson, status: LessonStatus) {
    val colors = LocalJournalColors.current
    val context = LocalContext.current

    val borderColor = when (status) {
        LessonStatus.LIVE -> ActiveGreen
        LessonStatus.NEXT -> BlueAccent
        else -> colors.border
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${lesson.number} пара • ${lesson.startTime}–${lesson.endTime}",
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            StatusBadge(status)
        }

        Text(
            text = lesson.subject,
            color = colors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (lesson.topic.isNotBlank()) {
            Text(
                text = lesson.topic,
                color = colors.textSecondary,
                fontSize = 13.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(lesson.teacherName, color = colors.textSecondary, fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (lesson.onlineUrl != null) Icons.Rounded.Videocam else Icons.Rounded.Place,
                    contentDescription = null,
                    tint = if (lesson.onlineUrl != null) VioletAccent else colors.textMuted,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = lesson.room,
                    color = if (lesson.onlineUrl != null) VioletAccent else colors.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Chips for grades / attendance
        if (lesson.classworkGrade != null || lesson.homeworkGrade != null || lesson.attendanceMark != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                lesson.attendanceMark?.let { mark ->
                    val bg = if (mark == "П") ActiveGreenBg else AmberBg
                    val fg = if (mark == "П") ActiveGreen else AmberPrimary
                    MiniPill(text = "Посещение: $mark", bg = bg, fg = fg)
                }
                lesson.classworkGrade?.let { g ->
                    MiniPill(text = "Пара: $g", bg = BlueBg, fg = BlueAccent)
                }
                lesson.homeworkGrade?.let { g ->
                    MiniPill(text = "ДЗ: $g", bg = ActiveGreenBg, fg = ActiveGreen)
                }
            }
        }

        lesson.onlineUrl?.let { url ->
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    runCatching { context.startActivity(intent) }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VioletAccent),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Открыть онлайн-пару", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun StatusBadge(status: LessonStatus) {
    val (label, bg, fg) = when (status) {
        LessonStatus.LIVE -> Triple("Идёт сейчас", ActiveGreenBg, ActiveGreen)
        LessonStatus.NEXT -> Triple("Следующая", BlueBg, BlueAccent)
        LessonStatus.DONE -> Triple("Прошла", Color(0x1F64748B), Color(0xFF94A3B8))
        LessonStatus.UPCOMING -> return
    }
    MiniPill(text = label, bg = bg, fg = fg)
}

@Composable
fun MiniPill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text = text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
