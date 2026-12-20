package ru.topacademy.journal.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.topacademy.journal.BuildConfig
import ru.topacademy.journal.domain.model.ThemeMode
import ru.topacademy.journal.ui.MainUiState
import ru.topacademy.journal.ui.theme.BlueAccent
import ru.topacademy.journal.ui.theme.LocalJournalColors
import ru.topacademy.journal.ui.theme.RedAlert
import java.net.URL

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    state: MainUiState,
    onDismiss: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSwitchGroup: (String) -> Unit,
    onToggleHwReminders: (Boolean) -> Unit,
    onToggleLessonReminders: (Boolean) -> Unit,
    onRequestCalendarPermissionAndLoad: () -> Unit,
    onSetCalendarSync: (Boolean, Long) -> Unit,
    onCheckUpdates: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = LocalJournalColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.profile?.let { profile ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarView(url = profile.photoUrl)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(profile.fullName, color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${profile.groupName} • ${profile.streamName}",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                        if (state.isDemoMode) {
                            Text("Режим: Демо-данные", color = BlueAccent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                if (profile.branches.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Активная группа:", color = colors.textSecondary, fontSize = 12.sp)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            profile.branches.forEach { b ->
                                FilterChip(
                                    selected = b.groupName == profile.groupName,
                                    onClick = { onSwitchGroup(b.id) },
                                    label = { Text(b.groupName, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = colors.border)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Тема оформления", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.themeMode == ThemeMode.SYSTEM,
                        onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                        label = { Text("Системная", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = state.themeMode == ThemeMode.DARK,
                        onClick = { onSelectThemeMode(ThemeMode.DARK) },
                        label = { Text("Тёмная", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = state.themeMode == ThemeMode.LIGHT,
                        onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                        label = { Text("Светлая", fontSize = 12.sp) }
                    )
                }
            }

            SettingSwitchRow(
                title = "Напоминания о ДЗ",
                subtitle = "За 1–3 дня до дедлайна",
                checked = state.hwRemindersEnabled,
                onCheckedChange = onToggleHwReminders
            )
            SettingSwitchRow(
                title = "Напоминания о парах",
                subtitle = "За 15–30 минут до начала",
                checked = state.lessonRemindersEnabled,
                onCheckedChange = onToggleLessonReminders
            )
            SettingSwitchRow(
                title = "Синхронизация с Календарём",
                subtitle = if (state.calendarSyncEnabled) "Синхронизация включена" else "Добавлять пары в календарь устройства",
                checked = state.calendarSyncEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) onRequestCalendarPermissionAndLoad()
                    else onSetCalendarSync(false, -1L)
                }
            )

            if (state.availableCalendars.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.card)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Выберите календарь:", color = colors.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp))
                    state.availableCalendars.forEach { cal ->
                        val selected = cal.id == state.selectedCalendarId && state.calendarSyncEnabled
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSetCalendarSync(true, cal.id) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(cal.displayName, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(cal.accountName, color = colors.textMuted, fontSize = 11.sp)
                            }
                            if (selected) {
                                Text("Выбран", color = BlueAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.border)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Версия ${BuildConfig.VERSION_NAME}", color = colors.textMuted, fontSize = 12.sp)
                TextButton(onClick = onCheckUpdates) {
                    Text("Проверить обновления", color = BlueAccent, fontSize = 12.sp)
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onLogout()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Выйти из аккаунта", color = RedAlert, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AvatarView(url: String?) {
    val colors = LocalJournalColors.current
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(url) {
        if (!url.isNullOrBlank()) {
            bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    URL(url).openStream().use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
        }
    }

    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Аватар",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(52.dp).clip(CircleShape)
        )
    } else {
        Box(
            modifier = Modifier.size(52.dp).clip(CircleShape).background(colors.card),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalJournalColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = colors.textMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
