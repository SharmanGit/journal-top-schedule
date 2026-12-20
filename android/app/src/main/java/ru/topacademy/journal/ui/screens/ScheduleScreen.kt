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
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Event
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.topacademy.journal.domain.model.BranchInfo
import ru.topacademy.journal.domain.model.HomeworkItem
import ru.topacademy.journal.domain.model.HomeworkStatus
import ru.topacademy.journal.domain.model.LessonStatus
import ru.topacademy.journal.domain.model.StudentLesson
import ru.topacademy.journal.ui.theme.ActiveGreen
import ru.topacademy.journal.ui.theme.ActiveGreenBg
import ru.topacademy.journal.ui.theme.AmberBg
import ru.topacademy.journal.ui.theme.AmberPrimary
import ru.topacademy.journal.ui.theme.BlueAccent
import ru.topacademy.journal.ui.theme.BlueBg
import ru.topacademy.journal.ui.theme.LocalJournalColors
import ru.topacademy.journal.ui.theme.RedAlert
import ru.topacademy.journal.ui.theme.RedAlertBg
import ru.topacademy.journal.ui.theme.VioletAccent
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private enum class ScheduleViewMode(val label: String) {
    LIST("Список"),
    WEEK("Неделя")
}

@Composable
fun ScheduleScreen(
    branches: List<BranchInfo>,
    activeBranchId: String,
    selectedWeekStart: LocalDate,
    selectedDate: LocalDate,
    lessons: List<StudentLesson>,
    statuses: Map<String, LessonStatus>,
    homework: List<HomeworkItem> = emptyList(),
    onSelectBranch: (String) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onToday: () -> Unit,
    onOpenHomework: () -> Unit = {}
) {
    val colors = LocalJournalColors.current
    val isoFmt = DateTimeFormatter.ISO_LOCAL_DATE
    val monthFmt = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru"))
    val groupHeaderFmt = DateTimeFormatter.ofPattern("EE, d MMMM", Locale("ru"))
    val selectedDateStr = selectedDate.format(isoFmt)
    val today = LocalDate.now()

    val branchFilteredLessons = lessons
        .filter { activeBranchId == "all" || it.branchId == activeBranchId }
        .sortedWith(compareBy({ it.date }, { it.startTime }))

    val weekEnd = selectedWeekStart.plusDays(6)
    val activeDaysThisWeek = branchFilteredLessons
        .mapNotNull { runCatching { LocalDate.parse(it.date, isoFmt) }.getOrNull() }
        .filter { !it.isBefore(selectedWeekStart) && !it.isAfter(weekEnd) }
        .distinct()
        .size

    // Auto-select compact List mode when the student has <= 3 lesson days per week.
    var userSelectedMode by remember { mutableStateOf<ScheduleViewMode?>(null) }
    val mode = userSelectedMode ?: if (activeDaysThisWeek in 1..3) {
        ScheduleViewMode.LIST
    } else {
        ScheduleViewMode.WEEK
    }

    val pendingHomework = homework
        .filter { it.status == HomeworkStatus.ASSIGNED || it.status == HomeworkStatus.OVERDUE }
        .sortedBy { it.dueDate }

    val dayLessons = branchFilteredLessons.filter { it.date == selectedDateStr }
    val dayNames = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")

    val nextUpcomingLesson = branchFilteredLessons.firstOrNull { lesson ->
        val d = runCatching { LocalDate.parse(lesson.date, isoFmt) }.getOrNull() ?: return@firstOrNull false
        val st = statuses[lesson.id]
        (!d.isBefore(today) && st != LessonStatus.DONE) || d.isAfter(selectedDate)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // View mode switcher + branch filter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScheduleViewMode.entries.forEach { entry ->
                FilterChip(
                    selected = mode == entry,
                    onClick = { userSelectedMode = entry },
                    label = { Text(entry.label, fontSize = 12.sp) }
                )
            }
            if (branches.size > 1) {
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
                .padding(horizontal = 12.dp, vertical = 2.dp),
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

        if (mode == ScheduleViewMode.LIST) {
            val grouped = branchFilteredLessons.groupBy { it.date }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (pendingHomework.isNotEmpty()) {
                    item(key = "hw_summary") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BlueBg)
                                .border(1.dp, BlueAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenHomework)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Assignment, contentDescription = null, tint = BlueAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Не сдано ДЗ: ${pendingHomework.size}",
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text("Открыть", color = BlueAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (grouped.isEmpty()) {
                    item(key = "empty_list") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "На ближайшие 2 недели занятий нет",
                                color = colors.textSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    grouped.forEach { (dateStr, dateLessons) ->
                        val parsedDate = runCatching { LocalDate.parse(dateStr, isoFmt) }.getOrNull()
                        val headerText = if (parsedDate != null) {
                            val formatted = parsedDate.format(groupHeaderFmt).replaceFirstChar { it.uppercase() }
                            when (parsedDate) {
                                today -> "Сегодня • $formatted"
                                today.plusDays(1) -> "Завтра • $formatted"
                                else -> formatted
                            }
                        } else {
                            dateStr
                        }
                        item(key = "hdr_$dateStr") {
                            Text(
                                text = headerText,
                                color = if (parsedDate == today) BlueAccent else colors.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(dateLessons, key = { it.id }) { lesson ->
                            LessonCard(
                                lesson = lesson,
                                status = statuses[lesson.id] ?: LessonStatus.UPCOMING
                            )
                        }
                    }
                }
            }
        } else {
            // Day ribbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0..6) {
                    val day = selectedWeekStart.plusDays(i.toLong())
                    val isSelected = day == selectedDate
                    val isToday = day == today
                    val hasLessons = branchFilteredLessons.any { it.date == day.format(isoFmt) }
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

            if (dayLessons.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "На этот день занятий нет",
                            color = colors.textSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    if (nextUpcomingLesson != null) {
                        val nextDate = runCatching { LocalDate.parse(nextUpcomingLesson.date, isoFmt) }.getOrNull()
                        val daysUntil = nextDate?.let { ChronoUnit.DAYS.between(today, it) }
                        val relLabel = when (daysUntil) {
                            0L -> "Сегодня"
                            1L -> "Завтра"
                            null -> nextUpcomingLesson.date
                            else -> if (daysUntil > 0) "Через $daysUntil дн." else nextUpcomingLesson.date
                        }
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(BlueBg)
                                    .border(1.dp, BlueAccent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        nextDate?.let(onSelectDate)
                                    }
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Event, contentDescription = null, tint = BlueAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Ближайшее занятие • $relLabel",
                                        color = BlueAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = nextUpcomingLesson.subject,
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${nextUpcomingLesson.date} • ${nextUpcomingLesson.startTime}–${nextUpcomingLesson.endTime} • ${nextUpcomingLesson.room}",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    if (pendingHomework.isNotEmpty()) {
                        item {
                            Text(
                                text = "Что нужно сделать до следующей пары",
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(pendingHomework.take(2), key = { "empty_hw_${it.id}" }) { hw ->
                            val isOverdue = hw.status == HomeworkStatus.OVERDUE
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.card)
                                    .border(1.dp, if (isOverdue) RedAlert else colors.border, RoundedCornerShape(14.dp))
                                    .clickable(onClick = onOpenHomework)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(hw.subject, color = colors.textSecondary, fontSize = 12.sp)
                                    MiniPill(
                                        text = if (isOverdue) "Просрочено" else "Не сдано",
                                        bg = if (isOverdue) RedAlertBg else BlueBg,
                                        fg = if (isOverdue) RedAlert else BlueAccent
                                    )
                                }
                                Text(hw.title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("Срок сдачи: ${hw.dueDate}", color = colors.textMuted, fontSize = 11.sp)
                            }
                        }
                    }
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
