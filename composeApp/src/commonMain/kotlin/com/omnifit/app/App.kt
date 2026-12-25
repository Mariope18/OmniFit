package com.omnifit.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.platform.KeepScreenAwakeEffect
import com.omnifit.app.platform.PlatformBackHandler
import com.omnifit.app.platform.rememberOmniFitDependencies
import com.omnifit.app.platform.rememberRestTimerController
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitAvatar
import com.omnifit.app.theme.OmniFitTheme
import com.omnifit.app.ui.CalendarDialog
import com.omnifit.app.ui.HistorySafeDeleteDialog
import com.omnifit.app.ui.MesocycleSingleWeekDayEditorScreen
import com.omnifit.app.ui.MisureScreen
import com.omnifit.app.ui.OggiScreen
import com.omnifit.app.ui.ProfileScreen
import com.omnifit.app.ui.ProgressiScreen
import com.omnifit.app.ui.SchedaOverviewScreen
import com.omnifit.app.ui.SchedaWizardScreen
import com.omnifit.app.ui.SedutaScreen
import com.omnifit.app.ui.SettingsScreen
import com.omnifit.app.ui.components.FloatingRestTimerBar
import com.omnifit.shared.domain.ActiveDraftProgramSyncer
import com.omnifit.shared.domain.ActiveProgramResolver
import com.omnifit.shared.domain.ExerciseHistoryResolver
import com.omnifit.shared.domain.MesocycleGenerator
import com.omnifit.shared.domain.SessionStopwatch
import com.omnifit.shared.model.ActiveExerciseDraft
import com.omnifit.shared.model.ActiveProgramKind
import com.omnifit.shared.model.ActiveProgramSelection
import com.omnifit.shared.model.ActiveSessionDraft
import com.omnifit.shared.model.ActiveSetDraft
import com.omnifit.shared.model.ActiveWorkoutKind
import com.omnifit.shared.model.ActiveWorkoutRef
import com.omnifit.shared.model.AppMode
import com.omnifit.shared.model.LcaTrafficLight
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.ThemeMode
import com.omnifit.shared.model.UserPreferences
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSource
import com.omnifit.shared.storage.preferences.UserSettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

private enum class MainTab(val label: String, val icon: ImageVector) {
    OGGI("Oggi", Icons.Rounded.Home),
    SEDUTA("Seduta", Icons.Rounded.FitnessCenter),
    PROGRESSI("Progressi", Icons.AutoMirrored.Rounded.TrendingUp),
    MISURE("Misure", Icons.Rounded.Straighten)
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data object Profile : OverlayRoute
    data object Settings : OverlayRoute
    data class SchedaOverview(val schedaId: String) : OverlayRoute
    data class SchedaWizard(val existing: Mesocycle?, val returnToOverview: Boolean = false) : OverlayRoute
    data class SchedaDayEditor(val scheda: Mesocycle, val weekNumber: Int, val day: WorkoutDayTemplate) : OverlayRoute
}

@Composable
fun App(onThemeChanged: (ThemeMode) -> Unit = {}) {
    val deps = rememberOmniFitDependencies()
    val scope = rememberCoroutineScope()

    val profile by deps.settings.profileFlow.collectAsState(initial = UserSettingsRepository.defaultProfile())
    val preferences by deps.settings.preferencesFlow.collectAsState(initial = UserPreferences())
    val activeDraft by deps.settings.activeSessionDraftFlow.collectAsState(initial = null)
    val catalog by deps.repository.catalogFlow.collectAsState(initial = emptyList())
    val logs by deps.repository.logsFlow.collectAsState(initial = emptyList())
    val measurements by deps.repository.measurementsFlow.collectAsState(initial = emptyList())
    val personalTemplates by deps.repository.observeTemplates(WorkoutSource.PERSONAL).collectAsState(initial = emptyList())
    val personalSchede by deps.repository.observeMesocycles(WorkoutSource.PERSONAL).collectAsState(initial = emptyList())
    val coachTemplates by deps.repository.observeTemplates(WorkoutSource.COACH).collectAsState(initial = emptyList())
    val coachMesocycles by deps.repository.observeMesocycles(WorkoutSource.COACH).collectAsState(initial = emptyList())

    val restTimerController = rememberRestTimerController(
        soundEnabled = preferences.timerSoundEnabled,
        vibrationEnabled = preferences.timerVibrationEnabled
    )
    val restTimerState by restTimerController.state.collectAsState()

    var currentTab by remember { mutableStateOf(MainTab.OGGI) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var deleteSchedaRequest by remember { mutableStateOf<Mesocycle?>(null) }
    var showCalendarDialog by remember { mutableStateOf(false) }
    var lcaStatus by remember { mutableStateOf(LcaTrafficLight.GREEN) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        deps.repository.ensureDefaultCatalogSeeded()
        deps.repository.migrateLegacyPersonalTemplatesToSchede()
    }

    LaunchedEffect(preferences.themeMode) {
        onThemeChanged(preferences.themeMode)
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2600)
            toastMessage = null
        }
    }

    LaunchedEffect(activeDraft?.ref?.mesocycleId, personalSchede, coachMesocycles) {
        val currentDraft = activeDraft ?: return@LaunchedEffect
        val ownerScheda = (personalSchede + coachMesocycles).firstOrNull { it.id == currentDraft.ref.mesocycleId }
            ?: return@LaunchedEffect
        val hydrated = ActiveDraftProgramSyncer.hydrateMissingDraftMetadataFromMesocycle(currentDraft, ownerScheda)
        if (hydrated != currentDraft) {
            deps.settings.saveActiveSessionDraft(hydrated)
        }
    }

    // Keep screen awake ONLY when inside active Seduta tab and enabled in Impostazioni
    KeepScreenAwakeEffect(
        enabled = preferences.keepScreenAwake && overlay == OverlayRoute.None && currentTab == MainTab.SEDUTA
    )

    // Handle native Android swipe-back gesture cleanly instead of closing the app
    PlatformBackHandler(enabled = overlay != OverlayRoute.None) {
        val current = overlay
        overlay = if (current is OverlayRoute.SchedaWizard && current.returnToOverview && current.existing != null) {
            OverlayRoute.SchedaOverview(current.existing.id)
        } else {
            OverlayRoute.None
        }
    }
    PlatformBackHandler(enabled = overlay == OverlayRoute.None && currentTab != MainTab.OGGI) {
        currentTab = MainTab.OGGI
    }

    val isCoachMode = profile.coachEnabled && profile.activeMode == AppMode.COACH
    val visibleDraft = activeDraft?.takeIf { draft ->
        if (isCoachMode) draft.source == WorkoutSource.COACH
        else draft.source == WorkoutSource.PERSONAL
    }
    val resolvedActivePersonalProgram = remember(
        preferences.activePersonalProgram,
        personalSchede,
        personalTemplates,
        logs
    ) {
        ActiveProgramResolver.resolve(
            selection = preferences.activePersonalProgram,
            mesocycles = personalSchede,
            templates = personalTemplates,
            logs = logs
        )
    }

    val importableDays = remember(personalSchede) {
        personalSchede.flatMap { scheda ->
            val days = scheda.templateDays.ifEmpty { scheda.weeks.firstOrNull()?.days.orEmpty() }
            days.filter { it.exercises.isNotEmpty() }.map { d ->
                d.copy(name = if (days.size == 1 && d.name.equals(scheda.name, ignoreCase = true)) scheda.name else "${scheda.name} · ${d.name}")
            }
        }
    }

    fun sessionTitleForSchedaDay(scheda: Mesocycle, weekNum: Int, day: WorkoutDayTemplate): String =
        if (!scheda.hasWeeks) {
            val singleDayCount = scheda.weeks.firstOrNull()?.days?.size ?: 1
            if (singleDayCount <= 1 && day.name.equals(scheda.name, ignoreCase = true)) {
                scheda.name
            } else {
                "${scheda.name} · ${day.name}"
            }
        } else {
            "${scheda.name} · S$weekNum · ${day.name}"
        }

    fun startDraftFromTemplate(ref: ActiveWorkoutRef, title: String, day: WorkoutDayTemplate) {
        val now = Clock.System.now().toEpochMilliseconds()
        val draft = ActiveSessionDraft(
            ref = ref,
            title = title,
            source = day.source,
            startedAtEpochMs = now,
            accumulatedElapsedSec = 0,
            timerRunningSinceEpochMs = null,
            lcaStatus = lcaStatus,
            exercises = day.exercises.map { pe ->
                val hints = ExerciseHistoryResolver.previousPlaceholdersForExercise(pe, logs)
                ActiveExerciseDraft(
                    programExercise = pe,
                    sets = hints.mapIndexed { idx, h ->
                        val preselectedRir = pe.rirTarget ?: h.rir ?: 2.0
                        ActiveSetDraft(
                            setNumber = idx + 1,
                            rir = preselectedRir,
                            prevWeightKg = h.weightKg,
                            prevReps = h.reps,
                            prevRir = h.rir ?: pe.rirTarget
                        )
                    }
                )
            }
        )
        scope.launch { deps.settings.saveActiveSessionDraft(draft) }
        currentTab = MainTab.SEDUTA
    }

    OmniFitTheme(themeMode = preferences.themeMode) {
        val t = LocalOmniFitTokens.current

        Box(modifier = Modifier.fillMaxSize().background(t.background)) {
            when (val route = overlay) {
                is OverlayRoute.Profile -> {
                    ProfileScreen(
                        profile = profile,
                        sessionsCount = logs.size,
                        measurementsCount = measurements.size,
                        catalogCount = catalog.size,
                        onBack = { overlay = OverlayRoute.None },
                        onSaveProfile = { updated -> scope.launch { deps.settings.updateProfile { updated } } },
                        onModeChange = { nextMode -> scope.launch { deps.settings.setActiveMode(nextMode) } },
                        onToggleCoachEnabledDebug = { enabled -> scope.launch { deps.settings.setCoachEnabled(enabled) } },
                        onMessage = { toastMessage = it }
                    )
                }

                is OverlayRoute.Settings -> {
                    SettingsScreen(
                        preferences = preferences,
                        onBack = { overlay = OverlayRoute.None },
                        onUpdatePreferences = { updated -> scope.launch { deps.settings.updatePreferences { updated } } },
                        onExportBackup = { onReady ->
                            scope.launch { onReady(deps.repository.exportBackupJson()) }
                        },
                        onImportBackup = { rawJson, onDone ->
                            scope.launch {
                                val result = runCatching {
                                    val snap = deps.repository.importBackupJson(rawJson)
                                    deps.repository.migrateLegacyPersonalTemplatesToSchede()
                                    val totalSchede = snap.mesocycles.size + snap.templates.size
                                    "Importato: $totalSchede schede, ${snap.logs.size} sedute, ${snap.measurements.size} misure."
                                }
                                onDone(result)
                            }
                        },
                        onMessage = { toastMessage = it }
                    )
                }

                is OverlayRoute.SchedaOverview -> {
                    val targetScheda = (personalSchede + coachMesocycles).firstOrNull { it.id == route.schedaId }
                    if (targetScheda == null) {
                        overlay = OverlayRoute.None
                    } else {
                        SchedaOverviewScreen(
                            scheda = targetScheda,
                            effortScale = preferences.effortScale,
                            onBack = { overlay = OverlayRoute.None },
                            onEditScheda = if (targetScheda.source == WorkoutSource.PERSONAL) {
                                { overlay = OverlayRoute.SchedaWizard(targetScheda, returnToOverview = true) }
                            } else {
                                null
                            },
                            onStartDay = { weekNum, day ->
                                val kind = if (targetScheda.source == WorkoutSource.COACH) {
                                    ActiveWorkoutKind.COACH
                                } else {
                                    ActiveWorkoutKind.MESOCYCLE
                                }
                                overlay = OverlayRoute.None
                                startDraftFromTemplate(
                                    ref = ActiveWorkoutRef(
                                        kind = kind,
                                        mesocycleId = targetScheda.id,
                                        weekNumber = weekNum,
                                        dayId = day.id
                                    ),
                                    title = sessionTitleForSchedaDay(targetScheda, weekNum, day),
                                    day = day
                                )
                            },
                            onMessage = { toastMessage = it }
                        )
                    }
                }

                is OverlayRoute.SchedaWizard -> {
                    SchedaWizardScreen(
                        existing = route.existing,
                        importableTemplates = importableDays,
                        catalog = catalog,
                        effortScale = preferences.effortScale,
                        onBack = {
                            overlay = if (route.returnToOverview && route.existing != null) {
                                OverlayRoute.SchedaOverview(route.existing.id)
                            } else {
                                OverlayRoute.None
                            }
                        },
                        onSave = { saved ->
                            val autoActivate = route.existing == null && resolvedActivePersonalProgram == null
                            val currentDraft = activeDraft
                            scope.launch {
                                deps.repository.upsertMesocycle(saved)
                                if (autoActivate) {
                                    deps.settings.setActivePersonalProgram(
                                        ActiveProgramSelection(ActiveProgramKind.MESOCYCLE, saved.id)
                                    )
                                }
                                if (currentDraft?.ref?.mesocycleId == saved.id) {
                                    val synced = ActiveDraftProgramSyncer.syncDraftWithMesocycle(currentDraft, saved, logs)
                                    if (synced != currentDraft) {
                                        deps.settings.saveActiveSessionDraft(synced)
                                    }
                                }
                            }
                            overlay = if (route.returnToOverview) {
                                OverlayRoute.SchedaOverview(saved.id)
                            } else {
                                OverlayRoute.None
                            }
                            toastMessage = when {
                                autoActivate -> "Scheda \"${saved.name}\" creata e resa Attiva!"
                                route.existing == null -> "Scheda \"${saved.name}\" creata!"
                                else -> "Scheda aggiornata!"
                            }
                        },
                        onCreateCustomCatalog = { cat -> scope.launch { deps.repository.upsertCatalogExercise(cat) } },
                        onDeleteCustomCatalog = { id -> scope.launch { deps.repository.deleteCustomExercise(id) } },
                        onMessage = { toastMessage = it }
                    )
                }

                is OverlayRoute.SchedaDayEditor -> {
                    MesocycleSingleWeekDayEditorScreen(
                        mesocycle = route.scheda,
                        weekNumber = route.weekNumber,
                        day = route.day,
                        singleTemplates = importableDays,
                        catalog = catalog,
                        effortScale = preferences.effortScale,
                        onBack = { overlay = OverlayRoute.None },
                        onSave = { updatedDay ->
                            val updatedWeeks = route.scheda.weeks.map { wk ->
                                if (wk.weekNumber != route.weekNumber) wk
                                else wk.copy(days = wk.days.map { d -> if (d.id == updatedDay.id) updatedDay else d })
                            }
                            val updatedTemplateDays = if (!route.scheda.hasWeeks) {
                                updatedWeeks.firstOrNull()?.days ?: route.scheda.templateDays
                            } else {
                                route.scheda.templateDays
                            }
                            val updatedScheda = route.scheda.copy(
                                weeks = updatedWeeks,
                                templateDays = updatedTemplateDays
                            )
                            val currentDraft = activeDraft
                            scope.launch {
                                deps.repository.upsertMesocycle(updatedScheda)
                                if (currentDraft?.ref?.mesocycleId == updatedScheda.id) {
                                    val synced = ActiveDraftProgramSyncer.syncDraftWithMesocycle(currentDraft, updatedScheda, logs)
                                    if (synced != currentDraft) {
                                        deps.settings.saveActiveSessionDraft(synced)
                                    }
                                }
                            }
                            overlay = OverlayRoute.None
                            toastMessage = if (route.scheda.hasWeeks) {
                                "Solo Settimana ${route.weekNumber} aggiornata!"
                            } else {
                                "Seduta aggiornata!"
                            }
                        },
                        onCreateCustomCatalog = { cat -> scope.launch { deps.repository.upsertCatalogExercise(cat) } },
                        onDeleteCustomCatalog = { id -> scope.launch { deps.repository.deleteCustomExercise(id) } },
                        onMessage = { toastMessage = it }
                    )
                }

                OverlayRoute.None -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                    ) {
                        // Clean Top Bar: Calendar, Settings, Profile Avatar (NO mode switch!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "OmniFit",
                                    color = t.text,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp
                                )
                                if (isCoachMode) {
                                    Surface(
                                        color = t.accentSoft,
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, t.accent.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = "COACH",
                                            color = t.accentSoftFg,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TopBarIconButton(
                                    icon = Icons.Rounded.CalendarMonth,
                                    contentDescription = "Calendario",
                                    onClick = { showCalendarDialog = true }
                                )
                                TopBarIconButton(
                                    icon = Icons.Rounded.Settings,
                                    contentDescription = "Impostazioni",
                                    onClick = { overlay = OverlayRoute.Settings }
                                )
                                OmniFitAvatar(
                                    displayName = profile.displayName,
                                    avatarUri = profile.avatarUri,
                                    size = 38.dp,
                                    onClick = { overlay = OverlayRoute.Profile }
                                )
                            }
                        }

                        HorizontalDivider(color = t.border, thickness = 1.dp)

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                when (currentTab) {
                                    MainTab.OGGI -> OggiScreen(
                                        profile = profile,
                                        preferences = preferences,
                                        personalSchede = personalSchede,
                                        coachMesocycles = coachMesocycles,
                                        coachTemplates = coachTemplates,
                                        resolvedActiveProgram = resolvedActivePersonalProgram,
                                        logs = logs,
                                        lcaStatus = lcaStatus,
                                        onLcaChange = { lcaStatus = it },
                                        onSetActiveProgram = { sel ->
                                            scope.launch { deps.settings.setActivePersonalProgram(sel) }
                                            toastMessage = if (sel == null) {
                                                "Scheda attiva disattivata."
                                            } else {
                                                "Scheda attiva aggiornata!"
                                            }
                                        },
                                        onNewScheda = { overlay = OverlayRoute.SchedaWizard(null) },
                                        onViewScheda = { scheda -> overlay = OverlayRoute.SchedaOverview(scheda.id) },
                                        onEditScheda = { overlay = OverlayRoute.SchedaWizard(it) },
                                        onDeleteScheda = { deleteSchedaRequest = it },
                                        onSelectSchedaWeek = { scheda, weekNum ->
                                            scope.launch { deps.repository.upsertMesocycle(scheda.copy(selectedWeek = weekNum)) }
                                        },
                                        onEditSchedaDay = { scheda, weekNum, day ->
                                            overlay = OverlayRoute.SchedaDayEditor(scheda, weekNum, day)
                                        },
                                        onOpenSchedaDay = { scheda, weekNum, day ->
                                            val kind = if (scheda.source == WorkoutSource.COACH) ActiveWorkoutKind.COACH else ActiveWorkoutKind.MESOCYCLE
                                            startDraftFromTemplate(
                                                ref = ActiveWorkoutRef(kind = kind, mesocycleId = scheda.id, weekNumber = weekNum, dayId = day.id),
                                                title = sessionTitleForSchedaDay(scheda, weekNum, day),
                                                day = day
                                            )
                                        },
                                        onOpenCoachSingle = { tpl ->
                                            startDraftFromTemplate(
                                                ref = ActiveWorkoutRef(kind = ActiveWorkoutKind.COACH, singleTemplateId = tpl.id),
                                                title = tpl.name,
                                                day = tpl
                                            )
                                        },
                                        onCloneCoachToPersonal = {
                                            val srcMeso = coachMesocycles.firstOrNull()
                                            val srcTpl = coachTemplates.firstOrNull()
                                            val now = Clock.System.now().toEpochMilliseconds()
                                            if (srcMeso != null) {
                                                val cleanTemplateDays = srcMeso.templateDays.ifEmpty {
                                                    srcMeso.weeks.firstOrNull()?.days.orEmpty()
                                                }.map { d ->
                                                    d.copy(
                                                        source = WorkoutSource.PERSONAL,
                                                        exercises = d.exercises.map { it.copy(ptTargetLabel = null) }
                                                    )
                                                }
                                                val cloned = Mesocycle(
                                                    id = "scheda_copy_$now",
                                                    name = "Copia: ${srcMeso.name}",
                                                    source = WorkoutSource.PERSONAL,
                                                    weeks = MesocycleGenerator.generateWeeks(
                                                        durationWeeks = srcMeso.weeks.size.coerceAtLeast(4),
                                                        templateDays = cleanTemplateDays,
                                                        deloadLastWeek = srcMeso.deloadLastWeek,
                                                        source = WorkoutSource.PERSONAL
                                                    ),
                                                    isActive = true,
                                                    createdAtEpochMs = now,
                                                    splitName = srcMeso.splitName,
                                                    deloadLastWeek = srcMeso.deloadLastWeek,
                                                    templateDays = cleanTemplateDays,
                                                    selectedWeek = 1,
                                                    hasWeeks = srcMeso.hasWeeks
                                                )
                                                scope.launch { deps.repository.upsertMesocycle(cloned) }
                                                toastMessage = "Scheda Coach duplicata in Personale!"
                                            } else if (srcTpl != null) {
                                                val cleanDay = srcTpl.copy(
                                                    source = WorkoutSource.PERSONAL,
                                                    dayCode = "A",
                                                    exercises = srcTpl.exercises.map { it.copy(ptTargetLabel = null) }
                                                )
                                                val cloned = Mesocycle(
                                                    id = "scheda_copy_$now",
                                                    name = "Copia: ${srcTpl.name}",
                                                    source = WorkoutSource.PERSONAL,
                                                    weeks = MesocycleGenerator.generateFreeWeek(listOf(cleanDay), WorkoutSource.PERSONAL),
                                                    isActive = true,
                                                    createdAtEpochMs = now,
                                                    splitName = "Libera · 1 giorno",
                                                    deloadLastWeek = false,
                                                    templateDays = listOf(cleanDay),
                                                    selectedWeek = 1,
                                                    hasWeeks = false
                                                )
                                                scope.launch { deps.repository.upsertMesocycle(cloned) }
                                                toastMessage = "Scheda Coach duplicata in Personale!"
                                            }
                                        }
                                    )

                                    MainTab.SEDUTA -> SedutaScreen(
                                        profile = profile,
                                        preferences = preferences,
                                        draft = visibleDraft,
                                        resolvedActiveProgram = resolvedActivePersonalProgram,
                                        personalSchede = personalSchede,
                                        catalog = catalog,
                                        logs = logs,
                                        onDraftChange = { updated ->
                                            val fixedNotesChanged = visibleDraft?.exercises?.map { it.programExercise.fixedNote } !=
                                                updated.exercises.map { it.programExercise.fixedNote }
                                            scope.launch {
                                                deps.settings.saveActiveSessionDraft(updated)
                                                if (fixedNotesChanged && updated.source == WorkoutSource.PERSONAL) {
                                                    val mesoId = updated.ref.mesocycleId
                                                    val singleId = updated.ref.singleTemplateId
                                                    if (mesoId != null) {
                                                        val scheda = personalSchede.firstOrNull { it.id == mesoId }
                                                        if (scheda != null) {
                                                            ActiveDraftProgramSyncer
                                                                .applyDraftFixedNotesToMesocycle(updated, scheda)
                                                                ?.let { deps.repository.upsertMesocycle(it) }
                                                        }
                                                    } else if (singleId != null) {
                                                        val tpl = personalTemplates.firstOrNull { it.id == singleId }
                                                        if (tpl != null) {
                                                            val notesById = updated.exercises.associate { it.programExercise.id to it.programExercise.fixedNote }
                                                            val notesByKey = updated.exercises.associate {
                                                                (it.programExercise.catalogId ?: it.programExercise.name.trim().lowercase()) to it.programExercise.fixedNote
                                                            }
                                                            val nextEx = tpl.exercises.map { ex ->
                                                                val nextNote = notesById[ex.id] ?: notesByKey[ex.catalogId ?: ex.name.trim().lowercase()]
                                                                if (nextNote != null && nextNote != ex.fixedNote) ex.copy(fixedNote = nextNote) else ex
                                                            }
                                                            if (nextEx != tpl.exercises) {
                                                                deps.repository.upsertTemplate(tpl.copy(exercises = nextEx))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        onPersistStructureToBase = { d ->
                                            val updatedExercises = MesocycleGenerator.normalizeExercises(
                                                exercises = d.exercises.map { exDraft ->
                                                    exDraft.programExercise.copy(setsCount = exDraft.sets.size)
                                                },
                                                isDeload = false
                                            )
                                            scope.launch {
                                                when (d.ref.kind) {
                                                    ActiveWorkoutKind.SINGLE -> {
                                                        val tpl = personalTemplates.firstOrNull { it.id == d.ref.singleTemplateId }
                                                        if (tpl != null) deps.repository.upsertTemplate(tpl.copy(exercises = updatedExercises))
                                                    }
                                                    ActiveWorkoutKind.MESOCYCLE -> {
                                                        val scheda = personalSchede.firstOrNull { it.id == d.ref.mesocycleId }
                                                        if (scheda != null) {
                                                            val nextWeeks = scheda.weeks.map { wk ->
                                                                if (wk.weekNumber != d.ref.weekNumber) wk
                                                                else wk.copy(days = wk.days.map { day ->
                                                                    if (day.id == d.ref.dayId) day.copy(exercises = updatedExercises) else day
                                                                })
                                                            }
                                                            val nextTemplateDays = if (!scheda.hasWeeks) {
                                                                nextWeeks.firstOrNull()?.days ?: scheda.templateDays
                                                            } else {
                                                                scheda.templateDays
                                                            }
                                                            deps.repository.upsertMesocycle(
                                                                scheda.copy(weeks = nextWeeks, templateDays = nextTemplateDays)
                                                            )
                                                        }
                                                    }
                                                    ActiveWorkoutKind.COACH -> Unit
                                                }
                                                deps.settings.saveActiveSessionDraft(d.copy(structureModified = false))
                                            }
                                        },
                                        onFinishAndSave = { log ->
                                            restTimerController.skip()
                                            val finishingDraft = visibleDraft
                                            scope.launch {
                                                if (finishingDraft != null && finishingDraft.source == WorkoutSource.PERSONAL) {
                                                    val mesoId = finishingDraft.ref.mesocycleId
                                                    if (mesoId != null) {
                                                        val scheda = personalSchede.firstOrNull { it.id == mesoId }
                                                        if (scheda != null) {
                                                            ActiveDraftProgramSyncer
                                                                .applyDraftFixedNotesToMesocycle(finishingDraft, scheda)
                                                                ?.let { deps.repository.upsertMesocycle(it) }
                                                        }
                                                    }
                                                }
                                                deps.repository.upsertLog(log)
                                                deps.settings.saveActiveSessionDraft(null)
                                            }
                                            currentTab = MainTab.OGGI
                                            toastMessage = "Seduta salvata! Diario, 1RM e Calendario aggiornati."
                                        },
                                        onResetDraft = {
                                            restTimerController.skip()
                                            visibleDraft?.let { d ->
                                                val now = Clock.System.now().toEpochMilliseconds()
                                                val reset = SessionStopwatch.reset(d, now).copy(
                                                    sessionNote = "",
                                                    exercises = d.exercises.map { ex ->
                                                        ex.copy(
                                                            todayNote = "",
                                                            sets = ex.sets.map { s ->
                                                                s.copy(
                                                                    weightKg = null,
                                                                    reps = null,
                                                                    rir = ex.programExercise.rirTarget ?: s.prevRir ?: 2.0,
                                                                    completed = false
                                                                )
                                                            }
                                                        )
                                                    }
                                                )
                                                scope.launch { deps.settings.saveActiveSessionDraft(reset) }
                                            }
                                        },
                                        onStartFromActiveSingle = { tpl ->
                                            startDraftFromTemplate(
                                                ref = ActiveWorkoutRef(kind = ActiveWorkoutKind.SINGLE, singleTemplateId = tpl.id),
                                                title = tpl.name,
                                                day = tpl
                                            )
                                        },
                                        onStartFromActiveMesoDay = { scheda, weekNum, day ->
                                            startDraftFromTemplate(
                                                ref = ActiveWorkoutRef(
                                                    kind = ActiveWorkoutKind.MESOCYCLE,
                                                    mesocycleId = scheda.id,
                                                    weekNumber = weekNum,
                                                    dayId = day.id
                                                ),
                                                title = sessionTitleForSchedaDay(scheda, weekNum, day),
                                                day = day
                                            )
                                        },
                                        onNewScheda = { overlay = OverlayRoute.SchedaWizard(null) },
                                        onGoToOggi = { currentTab = MainTab.OGGI },
                                        onSetChecked = { restSec, exerciseName, isSupersetStep ->
                                            restTimerController.triggerLightHaptic(preferences.timerVibrationEnabled)
                                            if (isSupersetStep) {
                                                toastMessage = "Serie salvata · passa subito al prossimo esercizio!"
                                            } else {
                                                restTimerController.start(restSec, exerciseName)
                                            }
                                        },
                                        onHoldTimerCompleted = {
                                            restTimerController.playCompletionFeedback(
                                                soundEnabled = preferences.timerSoundEnabled,
                                                vibrationEnabled = preferences.timerVibrationEnabled
                                            )
                                        },
                                        onToggleDiaryAlwaysOpen = { open ->
                                            scope.launch { deps.settings.updatePreferences { it.copy(diaryAlwaysOpen = open) } }
                                        },
                                        onMessage = { toastMessage = it }
                                    )

                                    MainTab.PROGRESSI -> ProgressiScreen(
                                        catalog = catalog,
                                        logs = logs,
                                        preferences = preferences,
                                        onUpdateTrackedIds = { ids ->
                                            scope.launch { deps.settings.updatePreferences { it.copy(tracked1RmExerciseIds = ids) } }
                                        }
                                    )

                                    MainTab.MISURE -> MisureScreen(
                                        profile = profile,
                                        preferences = preferences,
                                        measurements = measurements,
                                        onAddMeasurement = { entry ->
                                            scope.launch { deps.repository.upsertMeasurement(entry) }
                                            toastMessage = "Nuova rilevazione salvata!"
                                        },
                                        onDeleteMeasurement = { id ->
                                            scope.launch { deps.repository.deleteMeasurement(id) }
                                            toastMessage = "Rilevazione eliminata."
                                        },
                                        onUpdateVisibleOptional = { list ->
                                            scope.launch { deps.settings.updatePreferences { it.copy(visibleOptionalMeasures = list) } }
                                        },
                                        onOpenProfile = { overlay = OverlayRoute.Profile }
                                    )
                                }
                                Spacer(Modifier.height(if (restTimerState.isRunning) 84.dp else 18.dp))
                            }

                            // Floating Rest Timer Bar above Bottom Nav
                            androidx.compose.animation.AnimatedVisibility(
                                visible = restTimerState.isRunning,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                FloatingRestTimerBar(
                                    state = restTimerState,
                                    onMinus15 = { restTimerController.adjustSeconds(-15) },
                                    onPlus15 = { restTimerController.adjustSeconds(15) },
                                    onSkip = { restTimerController.skip() }
                                )
                            }
                        }

                        HorizontalDivider(color = t.border, thickness = 1.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(t.navBg)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { currentTab = tab }
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (selected) t.accentSoft else Color.Transparent)
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            tint = if (selected) t.accentSoftFg else t.muted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = tab.label,
                                        color = if (selected) t.text else t.muted,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Toast Banner
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 66.dp, start = 20.dp, end = 20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = t.text,
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = toastMessage.orEmpty(),
                        color = t.background,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // History-safe delete dialog
            deleteSchedaRequest?.let { scheda ->
                HistorySafeDeleteDialog(
                    kindLabel = "la scheda",
                    title = scheda.name,
                    onDismiss = { deleteSchedaRequest = null },
                    onDeleteKeepLogs = {
                        scope.launch {
                            deps.repository.deleteMesocycle(scheda.id)
                            if (activeDraft?.ref?.mesocycleId == scheda.id) {
                                deps.settings.saveActiveSessionDraft(null)
                            }
                            if (preferences.activePersonalProgram?.kind == ActiveProgramKind.MESOCYCLE &&
                                preferences.activePersonalProgram?.id == scheda.id
                            ) {
                                deps.settings.setActivePersonalProgram(null)
                            }
                        }
                        deleteSchedaRequest = null
                        toastMessage = "Eliminata (storico e 1RM al sicuro)."
                    },
                    onDeleteWithLogs = {
                        scope.launch {
                            deps.repository.deleteMesocycle(scheda.id)
                            logs.filter { it.mesocycleId == scheda.id }.forEach { deps.repository.deleteLog(it.id) }
                            if (activeDraft?.ref?.mesocycleId == scheda.id) {
                                deps.settings.saveActiveSessionDraft(null)
                            }
                            if (preferences.activePersonalProgram?.kind == ActiveProgramKind.MESOCYCLE &&
                                preferences.activePersonalProgram?.id == scheda.id
                            ) {
                                deps.settings.setActivePersonalProgram(null)
                            }
                        }
                        deleteSchedaRequest = null
                        toastMessage = "Eliminata definitivamente."
                    }
                )
            }

            if (showCalendarDialog) {
                CalendarDialog(
                    logs = logs,
                    autoSyncCalendar = preferences.autoSyncCalendar,
                    onDismiss = { showCalendarDialog = false }
                )
            }
        }
    }
}

@Composable
private fun TopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(t.surface2)
            .border(1.dp, t.border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = t.text,
            modifier = Modifier.size(19.dp)
        )
    }
}
