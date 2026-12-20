package ru.topacademy.journal.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.topacademy.journal.domain.model.HomeworkStatus
import ru.topacademy.journal.ui.MainUiState
import ru.topacademy.journal.ui.theme.BlueAccent
import ru.topacademy.journal.ui.theme.BlueBg
import ru.topacademy.journal.ui.theme.LocalJournalColors

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
fun MainScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onSelectBranch: (String) -> Unit,
    onSelectDate: (java.time.LocalDate) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onToday: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleHwReminders: (Boolean) -> Unit,
    onToggleLessonReminders: (Boolean) -> Unit,
    onRequestCalendarPermissionAndLoad: () -> Unit,
    onSetCalendarSync: (Boolean, Long) -> Unit,
    onCheckUpdates: () -> Unit,
    onClearToast: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = LocalJournalColors.current
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showProfile by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusToast) {
        val msg = state.statusToast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearToast()
    }

    val pendingHwCount = state.homework.count {
        it.status == HomeworkStatus.ASSIGNED || it.status == HomeworkStatus.OVERDUE
    }

    val tabs = listOf(
        NavTab("Пары", Icons.Rounded.CalendarMonth),
        NavTab(if (pendingHwCount > 0) "ДЗ ($pendingHwCount)" else "ДЗ", Icons.Rounded.Assignment),
        NavTab("Оценки", Icons.Rounded.Grade),
        NavTab("Рейтинг", Icons.Rounded.EmojiEvents)
    )

    Scaffold(
        containerColor = colors.bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.header)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Journal TOP",
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = state.profile?.let { "${it.groupName} • ${it.fullName}" } ?: "Ученик",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.isRefreshing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = BlueAccent,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(18.dp)
                            )
                        } else {
                            IconButton(onClick = onRefresh) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Обновить", tint = colors.textPrimary)
                            }
                        }
                        IconButton(onClick = { showProfile = true }) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = "Профиль", tint = colors.textPrimary)
                        }
                    }
                }

                state.updateInfo?.let { info ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BlueBg)
                            .clickable {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl))
                                runCatching { context.startActivity(intent) }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Доступна версия ${info.latestVersion}",
                            color = BlueAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("Обновить", color = BlueAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = colors.header,
                modifier = Modifier.navigationBarsPadding()
            ) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> ScheduleScreen(
                    branches = state.profile?.branches.orEmpty(),
                    activeBranchId = state.activeBranchId,
                    selectedWeekStart = state.selectedWeekStart,
                    selectedDate = state.selectedDate,
                    lessons = state.lessons,
                    statuses = state.lessonStatuses,
                    onSelectBranch = onSelectBranch,
                    onSelectDate = onSelectDate,
                    onShiftWeek = onShiftWeek,
                    onToday = onToday
                )
                1 -> HomeworkScreen(items = state.homework)
                2 -> GradesScreen(
                    averageGrade = if (state.grades.isNotEmpty()) {
                        state.grades.map { it.value }.average()
                    } else {
                        state.profile?.averageGrade
                    },
                    attendance = state.attendance,
                    grades = state.grades
                )
                3 -> GamificationScreen(summary = state.gamification)
            }
        }
    }

    if (showProfile) {
        ProfileSheet(
            state = state,
            onDismiss = { showProfile = false },
            onToggleDarkTheme = onToggleDarkTheme,
            onToggleHwReminders = onToggleHwReminders,
            onToggleLessonReminders = onToggleLessonReminders,
            onRequestCalendarPermissionAndLoad = onRequestCalendarPermissionAndLoad,
            onSetCalendarSync = onSetCalendarSync,
            onCheckUpdates = onCheckUpdates,
            onLogout = onLogout
        )
    }
}
