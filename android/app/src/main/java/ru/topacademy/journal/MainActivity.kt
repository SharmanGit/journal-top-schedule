package ru.topacademy.journal

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.content.ContextCompat
import ru.topacademy.journal.domain.model.ThemeMode
import ru.topacademy.journal.domain.util.AppIntegrityChecker
import ru.topacademy.journal.ui.MainViewModel
import ru.topacademy.journal.ui.screens.LoginScreen
import ru.topacademy.journal.ui.screens.MainScreen
import ru.topacademy.journal.ui.theme.JournalTheme
import ru.topacademy.journal.worker.NotificationHelper
import ru.topacademy.journal.worker.ReminderScheduler

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val targetTabState = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!AppIntegrityChecker.isSignatureValid(this)) {
            finishAffinity()
            return
        }

        targetTabState.intValue = intent?.getIntExtra(NotificationHelper.EXTRA_TARGET_TAB, 0) ?: 0

        requestNotificationPermissionIfNeeded()
        if (viewModel.uiState.value.isLoggedIn) {
            ReminderScheduler.scheduleAll(this)
        }

        setContent {
            val state by viewModel.uiState.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val useDark = when (state.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            val calendarPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { result ->
                val granted = result[Manifest.permission.READ_CALENDAR] == true &&
                    result[Manifest.permission.WRITE_CALENDAR] == true
                if (granted) {
                    viewModel.loadCalendars()
                }
            }

            JournalTheme(isDark = useDark) {
                if (!state.isLoggedIn) {
                    LoginScreen(
                        isLoading = state.isLoading,
                        errorMessage = state.errorMessage,
                        onLoginLive = { user, pass -> viewModel.loginLive(user, pass) },
                        onLoginDemo = { viewModel.loginDemo() }
                    )
                } else {
                    MainScreen(
                        state = state,
                        initialTab = targetTabState.intValue,
                        onRefresh = { viewModel.refreshAll() },
                        onSelectBranch = { viewModel.setActiveBranch(it) },
                        onSelectDate = { viewModel.selectDate(it) },
                        onShiftWeek = { viewModel.shiftWeek(it) },
                        onToday = { viewModel.goToToday() },
                        onSelectThemeMode = { viewModel.setThemeMode(it) },
                        onSwitchGroup = { viewModel.switchGroup(it) },
                        onToggleHwReminders = { viewModel.toggleHwReminders(it) },
                        onToggleLessonReminders = { viewModel.toggleLessonReminders(it) },
                        onRequestCalendarPermissionAndLoad = {
                            val hasRead = ContextCompat.checkSelfPermission(
                                this, Manifest.permission.READ_CALENDAR
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasWrite = ContextCompat.checkSelfPermission(
                                this, Manifest.permission.WRITE_CALENDAR
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasRead && hasWrite) {
                                viewModel.loadCalendars()
                            } else {
                                calendarPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CALENDAR,
                                        Manifest.permission.WRITE_CALENDAR
                                    )
                                )
                            }
                        },
                        onSetCalendarSync = { enabled, calId ->
                            viewModel.setCalendarSync(enabled, calId)
                        },
                        onCheckUpdates = { viewModel.checkForUpdates(silent = false) },
                        onClearToast = { viewModel.clearToast() },
                        onLogout = { viewModel.logout() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        targetTabState.intValue = intent.getIntExtra(NotificationHelper.EXTRA_TARGET_TAB, 0)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }
    }
}
