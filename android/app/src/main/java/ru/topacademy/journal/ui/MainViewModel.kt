package ru.topacademy.journal.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.topacademy.journal.BuildConfig
import ru.topacademy.journal.data.calendar.DeviceCalendarSyncManager
import ru.topacademy.journal.data.network.JournalSessionManager
import ru.topacademy.journal.data.network.UnauthorizedException
import ru.topacademy.journal.data.repository.JournalRepository
import ru.topacademy.journal.domain.model.AppUpdateInfo
import ru.topacademy.journal.domain.model.AttendanceStats
import ru.topacademy.journal.domain.model.CalendarOption
import ru.topacademy.journal.domain.model.GamificationSummary
import ru.topacademy.journal.domain.model.GradeRecord
import ru.topacademy.journal.domain.model.HomeworkItem
import ru.topacademy.journal.domain.model.LessonStatus
import ru.topacademy.journal.domain.model.StudentLesson
import ru.topacademy.journal.domain.model.StudentProfile
import ru.topacademy.journal.domain.model.ThemeMode
import ru.topacademy.journal.domain.util.AppUpdateChecker
import ru.topacademy.journal.domain.util.LessonStateCalculator
import ru.topacademy.journal.widget.ScheduleWidgetUpdater
import ru.topacademy.journal.worker.ReminderScheduler
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

data class MainUiState(
    val isLoggedIn: Boolean = false,
    val isDemoMode: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val isDarkTheme: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val isOffline: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val hwRemindersEnabled: Boolean = true,
    val lessonRemindersEnabled: Boolean = true,
    val calendarSyncEnabled: Boolean = false,
    val selectedCalendarId: Long = -1L,
    val availableCalendars: List<CalendarOption> = emptyList(),
    val profile: StudentProfile? = null,
    val activeBranchId: String = "all",
    val selectedWeekStart: LocalDate = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
    val selectedDate: LocalDate = LocalDate.now(),
    val lessons: List<StudentLesson> = emptyList(),
    val lessonStatuses: Map<String, LessonStatus> = emptyMap(),
    val homework: List<HomeworkItem> = emptyList(),
    val grades: List<GradeRecord> = emptyList(),
    val attendance: AttendanceStats? = null,
    val gamification: GamificationSummary? = null,
    val updateInfo: AppUpdateInfo? = null,
    val statusToast: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val session = JournalSessionManager(context)
    private val repo = JournalRepository(context)
    private val calendarSync = DeviceCalendarSyncManager(context)
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    private val _uiState = MutableStateFlow(
        MainUiState(
            isLoggedIn = session.isLoggedIn,
            isDemoMode = session.isDemoMode,
            isDarkTheme = session.isDarkTheme,
            themeMode = session.themeMode,
            lastSyncMillis = session.lastSyncMillis,
            hwRemindersEnabled = session.hwRemindersEnabled,
            lessonRemindersEnabled = session.lessonRemindersEnabled,
            calendarSyncEnabled = session.calendarSyncEnabled,
            selectedCalendarId = session.selectedCalendarId,
            activeBranchId = session.activeBranchId
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        if (session.isLoggedIn) {
            refreshAll()
        }
        checkForUpdates(silent = true)
    }

    fun loginDemo() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repo.loginDemo()
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoggedIn = true,
                        isDemoMode = true,
                        isLoading = false,
                        profile = result.getOrNull()
                    )
                }
                ReminderScheduler.scheduleAll(context)
                refreshAll()
            } else {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.exceptionOrNull()?.message)
                }
            }
        }
    }

    fun loginLive(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Введите логин и пароль") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repo.loginLive(username.trim(), password)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoggedIn = true,
                        isDemoMode = false,
                        isLoading = false,
                        profile = result.getOrNull()
                    )
                }
                ReminderScheduler.scheduleAll(context)
                refreshAll()
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Не удалось войти"
                    )
                }
            }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            val profileRes = repo.getProfile()
            val gradesRes = repo.getGrades()
            val hwRes = repo.getHomework()
            val attRes = repo.getAttendance()
            val gamRes = repo.getGamification()
            val weekStart = _uiState.value.selectedWeekStart
            val lessonsRes = repo.getSchedule(
                weekStart.format(dateFmt),
                weekStart.plusDays(13).format(dateFmt)
            )

            val anyUnauthorized = listOf(profileRes, gradesRes, hwRes, attRes, gamRes, lessonsRes)
                .any { it.exceptionOrNull() is UnauthorizedException }
            if (anyUnauthorized) {
                repo.logout()
                ReminderScheduler.cancelAll(context)
                _uiState.update {
                    MainUiState(
                        themeMode = session.themeMode,
                        isDarkTheme = session.isDarkTheme,
                        errorMessage = "Сессия истекла. Войдите снова."
                    )
                }
                return@launch
            }

            val profile = profileRes.getOrNull()
            val hw = hwRes.getOrDefault(_uiState.value.homework)
            val grades = gradesRes.getOrDefault(_uiState.value.grades)
            val attendance = attRes.getOrNull() ?: _uiState.value.attendance
            val gamification = gamRes.getOrNull() ?: _uiState.value.gamification
            val lessons = lessonsRes.getOrDefault(_uiState.value.lessons)
            val statuses = LessonStateCalculator.computeStatuses(lessons)
            val onlineOk = profileRes.isSuccess || gradesRes.isSuccess || lessonsRes.isSuccess
            if (onlineOk) repo.markSyncedNow()

            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    isOffline = !onlineOk,
                    lastSyncMillis = repo.getLastSyncMillis(),
                    profile = profile ?: it.profile,
                    lessons = lessons,
                    lessonStatuses = statuses,
                    homework = hw,
                    grades = grades,
                    attendance = attendance,
                    gamification = gamification
                )
            }
            ScheduleWidgetUpdater.refresh(context)
            if (_uiState.value.calendarSyncEnabled && _uiState.value.selectedCalendarId > 0L) {
                calendarSync.syncLessons(_uiState.value.selectedCalendarId, lessons)
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        session.themeMode = mode
        _uiState.update { it.copy(themeMode = mode, isDarkTheme = mode != ThemeMode.LIGHT) }
    }

    fun switchGroup(groupId: String) {
        viewModelScope.launch {
            val res = repo.changeCurrentGroup(groupId)
            if (res.isSuccess) {
                _uiState.update { it.copy(statusToast = "Группа переключена") }
                refreshAll()
            } else {
                _uiState.update {
                    it.copy(statusToast = res.exceptionOrNull()?.message ?: "Не удалось сменить группу")
                }
            }
        }
    }

    fun selectDate(date: LocalDate) {
        val newWeekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekChanged = newWeekStart != _uiState.value.selectedWeekStart
        _uiState.update { it.copy(selectedDate = date, selectedWeekStart = newWeekStart) }
        if (weekChanged) {
            loadWeek(newWeekStart)
        }
    }

    fun shiftWeek(deltaWeeks: Long) {
        val nextStart = _uiState.value.selectedWeekStart.plusWeeks(deltaWeeks)
        _uiState.update { it.copy(selectedWeekStart = nextStart, selectedDate = nextStart) }
        loadWeek(nextStart)
    }

    fun goToToday() {
        selectDate(LocalDate.now())
    }

    private fun loadWeek(weekStart: LocalDate) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val lessons = repo.getSchedule(
                weekStart.format(dateFmt),
                weekStart.plusDays(13).format(dateFmt)
            ).getOrDefault(emptyList())
            val statuses = LessonStateCalculator.computeStatuses(lessons)
            _uiState.update {
                it.copy(isRefreshing = false, lessons = lessons, lessonStatuses = statuses)
            }
        }
    }

    fun setActiveBranch(branchId: String) {
        session.activeBranchId = branchId
        _uiState.update { it.copy(activeBranchId = branchId) }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        session.isDarkTheme = enabled
        _uiState.update { it.copy(isDarkTheme = enabled) }
    }

    fun toggleHwReminders(enabled: Boolean) {
        session.hwRemindersEnabled = enabled
        _uiState.update { it.copy(hwRemindersEnabled = enabled) }
        ReminderScheduler.scheduleAll(context)
    }

    fun toggleLessonReminders(enabled: Boolean) {
        session.lessonRemindersEnabled = enabled
        _uiState.update { it.copy(lessonRemindersEnabled = enabled) }
        ReminderScheduler.scheduleAll(context)
    }

    fun loadCalendars() {
        val calendars = calendarSync.getWritableCalendars()
        _uiState.update { it.copy(availableCalendars = calendars) }
    }

    fun setCalendarSync(enabled: Boolean, calendarId: Long = _uiState.value.selectedCalendarId) {
        session.calendarSyncEnabled = enabled
        session.selectedCalendarId = calendarId
        _uiState.update { it.copy(calendarSyncEnabled = enabled, selectedCalendarId = calendarId) }
        viewModelScope.launch {
            if (enabled && calendarId > 0L) {
                calendarSync.syncLessons(calendarId, _uiState.value.lessons)
                _uiState.update { it.copy(statusToast = "Расписание синхронизировано с календарём") }
            } else {
                calendarSync.clearSyncedEvents()
                _uiState.update { it.copy(statusToast = "События удалены из календаря") }
            }
        }
    }

    fun checkForUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            val info = AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
            _uiState.update {
                it.copy(
                    updateInfo = info,
                    statusToast = if (!silent && info == null) "У вас актуальная версия" else it.statusToast
                )
            }
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    fun logout() {
        viewModelScope.launch {
            calendarSync.clearSyncedEvents()
            repo.logout()
            ReminderScheduler.cancelAll(context)
            ScheduleWidgetUpdater.refresh(context)
            _uiState.update {
                MainUiState(
                    isDarkTheme = session.isDarkTheme,
                    hwRemindersEnabled = session.hwRemindersEnabled,
                    lessonRemindersEnabled = session.lessonRemindersEnabled
                )
            }
        }
    }
}
