package ru.topacademy.journal

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import ru.topacademy.journal.domain.util.AppIntegrityChecker
import ru.topacademy.journal.ui.MainViewModel
import ru.topacademy.journal.ui.screens.LoginScreen
import ru.topacademy.journal.ui.screens.MainScreen
import ru.topacademy.journal.ui.theme.JournalTheme
import ru.topacademy.journal.worker.ReminderScheduler

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!AppIntegrityChecker.isSignatureValid(this)) {
            finishAffinity()
            return
        }

        requestNotificationPermissionIfNeeded()
        if (viewModel.uiState.value.isLoggedIn) {
            ReminderScheduler.scheduleAll(this)
        }

        setContent {
            val state by viewModel.uiState.collectAsState()

            val calendarPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { result ->
                val granted = result[Manifest.permission.READ_CALENDAR] == true &&
                    result[Manifest.permission.WRITE_CALENDAR] == true
                if (granted) {
                    viewModel.loadCalendars()
                }
            }

            JournalTheme(isDark = state.isDarkTheme) {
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
                        onRefresh = { viewModel.refreshAll() },
                        onSelectBranch = { viewModel.setActiveBranch(it) },
                        onSelectDate = { viewModel.selectDate(it) },
                        onShiftWeek = { viewModel.shiftWeek(it) },
                        onToday = { viewModel.goToToday() },
                        onToggleDarkTheme = { viewModel.toggleDarkTheme(it) },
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
