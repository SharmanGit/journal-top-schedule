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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.topacademy.journal.domain.model.HomeworkItem
import ru.topacademy.journal.domain.model.HomeworkStatus
import ru.topacademy.journal.ui.theme.ActiveGreen
import ru.topacademy.journal.ui.theme.ActiveGreenBg
import ru.topacademy.journal.ui.theme.AmberBg
import ru.topacademy.journal.ui.theme.AmberPrimary
import ru.topacademy.journal.ui.theme.BlueAccent
import ru.topacademy.journal.ui.theme.BlueBg
import ru.topacademy.journal.ui.theme.LocalJournalColors
import ru.topacademy.journal.ui.theme.RedAlert
import ru.topacademy.journal.ui.theme.RedAlertBg

private enum class HwFilter(val label: String) {
    ALL("Все"),
    ASSIGNED("Не сдано"),
    OVERDUE("Просрочено"),
    SUBMITTED("На проверке"),
    CHECKED("Проверено")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeworkScreen(items: List<HomeworkItem>) {
    val colors = LocalJournalColors.current
    val context = LocalContext.current
    var filter by remember { mutableStateOf(HwFilter.ALL) }
    var selectedItem by remember { mutableStateOf<HomeworkItem?>(null) }

    val filtered = items.filter { item ->
        when (filter) {
            HwFilter.ALL -> true
            HwFilter.ASSIGNED -> item.status == HomeworkStatus.ASSIGNED
            HwFilter.OVERDUE -> item.status == HomeworkStatus.OVERDUE
            HwFilter.SUBMITTED -> item.status == HomeworkStatus.SUBMITTED
            HwFilter.CHECKED -> item.status == HomeworkStatus.CHECKED
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HwFilter.entries.forEach { entry ->
                FilterChip(
                    selected = filter == entry,
                    onClick = { filter = entry },
                    label = { Text(entry.label, fontSize = 12.sp) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Заданий в этой категории нет", color = colors.textSecondary, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    HomeworkCard(item = item, onClick = { selectedItem = item })
                }
            }
        }
    }

    selectedItem?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { selectedItem = null },
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(item.subject, color = colors.textSecondary, fontSize = 12.sp)
                Text(item.title, color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = buildString {
                        append("Срок сдачи: ").append(item.dueDate)
                        if (item.teacherName.isNotBlank()) append(" • ").append(item.teacherName)
                    },
                    color = colors.textMuted,
                    fontSize = 12.sp
                )
                if (item.description.isNotBlank()) {
                    Text(item.description, color = colors.textPrimary, fontSize = 14.sp)
                }
                item.grade?.let { g ->
                    MiniPill(text = "Оценка: $g / ${item.maxGrade}", bg = ActiveGreenBg, fg = ActiveGreen)
                }
                if (!item.teacherComment.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.card)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Комментарий преподавателя: ${item.teacherComment}",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
                if (item.attachments.isNotEmpty()) {
                    item.attachments.forEach { file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BlueBg)
                                .clickable {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(file.url))
                                    runCatching { context.startActivity(intent) }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = BlueAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(file.name, color = BlueAccent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Spacer(modifier = Modifier.padding(bottom = 16.dp))
            }
        }
    }
}

@Composable
private fun HomeworkCard(item: HomeworkItem, onClick: () -> Unit) {
    val colors = LocalJournalColors.current
    val context = LocalContext.current

    val (statusText, bg, fg) = when (item.status) {
        HomeworkStatus.ASSIGNED -> Triple("Не сдано", BlueBg, BlueAccent)
        HomeworkStatus.SUBMITTED -> Triple("На проверке", AmberBg, AmberPrimary)
        HomeworkStatus.CHECKED -> Triple("Проверено", ActiveGreenBg, ActiveGreen)
        HomeworkStatus.OVERDUE -> Triple("Просрочено", RedAlertBg, RedAlert)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, if (item.status == HomeworkStatus.OVERDUE) RedAlert else colors.border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.subject,
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            MiniPill(text = statusText, bg = bg, fg = fg)
        }

        Text(
            text = item.title,
            color = colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (item.description.isNotBlank()) {
            Text(text = item.description, color = colors.textSecondary, fontSize = 13.sp)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
            val dueMeta = buildString {
                append("Срок сдачи: ").append(item.dueDate)
                if (item.teacherName.isNotBlank()) {
                    append(" • ").append(item.teacherName)
                }
            }
            Text(
                text = dueMeta,
                color = colors.textMuted,
                fontSize = 12.sp
            )
        }

        item.grade?.let { grade ->
            MiniPill(text = "Оценка: $grade / ${item.maxGrade}", bg = ActiveGreenBg, fg = ActiveGreen)
        }

        if (!item.teacherComment.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface)
                    .padding(10.dp)
            ) {
                Text(
                    text = "Комментарий преподавателя: ${item.teacherComment}",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        if (item.attachments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item.attachments.forEach { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BlueBg)
                            .clickable {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(file.url))
                                runCatching { context.startActivity(intent) }
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = BlueAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = file.name,
                            color = BlueAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
