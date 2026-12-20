package ru.topacademy.journal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.topacademy.journal.domain.model.AttendanceStats
import ru.topacademy.journal.domain.model.GradeRecord
import ru.topacademy.journal.ui.theme.ActiveGreen
import ru.topacademy.journal.ui.theme.ActiveGreenBg
import ru.topacademy.journal.ui.theme.AmberBg
import ru.topacademy.journal.ui.theme.AmberPrimary
import ru.topacademy.journal.ui.theme.BlueAccent
import ru.topacademy.journal.ui.theme.BlueBg
import ru.topacademy.journal.ui.theme.LocalJournalColors
import ru.topacademy.journal.ui.theme.RedAlert
import ru.topacademy.journal.ui.theme.RedAlertBg

@Composable
fun GradesScreen(
    averageGrade: Double?,
    attendance: AttendanceStats?,
    grades: List<GradeRecord>
) {
    val colors = LocalJournalColors.current
    val subjects = remember(grades) { grades.map { it.subject }.distinct().sorted() }
    var selectedSubject by remember { mutableStateOf<String?>(null) }
    var showMonthAttendance by remember { mutableStateOf(false) }

    val filteredGrades = if (selectedSubject == null) grades else grades.filter { it.subject == selectedSubject }
    val displayAvg = if (filteredGrades.isNotEmpty()) {
        filteredGrades.map { it.value }.average()
    } else {
        averageGrade
    }

    val displayedAttendancePct = when {
        showMonthAttendance && attendance?.monthPercent != null -> "${attendance.monthPercent}%"
        attendance != null -> "${attendance.percent}%"
        else -> "—"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    label = if (selectedSubject == null) "Средний балл" else "Средний по предмету",
                    value = displayAvg?.let { String.format("%.1f", it) } ?: "—",
                    accent = BlueAccent,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = if (showMonthAttendance) "Посещаемость (мес.)" else "Посещаемость (всего)",
                    value = displayedAttendancePct,
                    accent = ActiveGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (attendance != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (attendance.monthPercent != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !showMonthAttendance,
                                onClick = { showMonthAttendance = false },
                                label = { Text("Всё время", fontSize = 12.sp) }
                            )
                            FilterChip(
                                selected = showMonthAttendance,
                                onClick = { showMonthAttendance = true },
                                label = { Text("За месяц", fontSize = 12.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.card)
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AttendanceChip("Был", attendance.present.toString(), ActiveGreen)
                        AttendanceChip("Опоздал", attendance.late.toString(), AmberPrimary)
                        AttendanceChip("Пропустил", attendance.absent.toString(), RedAlert)
                    }
                }
            }
        }

        if (subjects.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedSubject == null,
                        onClick = { selectedSubject = null },
                        label = { Text("Все предметы", fontSize = 12.sp) }
                    )
                    subjects.forEach { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "История оценок (${filteredGrades.size})",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(filteredGrades, key = { it.id }) { record ->
            val (bg, fg) = when {
                record.value >= (record.maxValue * 0.8) -> ActiveGreenBg to ActiveGreen
                record.value >= (record.maxValue * 0.6) -> BlueBg to BlueAccent
                record.value >= (record.maxValue * 0.4) -> AmberBg to AmberPrimary
                else -> RedAlertBg to RedAlert
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(record.subject, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("${record.type} • ${record.date} • ${record.teacherName}", color = colors.textMuted, fontSize = 11.sp)
                    if (!record.comment.isNullOrBlank()) {
                        Text(record.comment, color = colors.textSecondary, fontSize = 12.sp)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = record.value.toString(),
                        color = fg,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val colors = LocalJournalColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, color = colors.textSecondary, fontSize = 12.sp)
        Text(value, color = accent, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AttendanceChip(label: String, count: String, color: Color) {
    val colors = LocalJournalColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(count, color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, color = colors.textSecondary, fontSize = 11.sp)
    }
}
