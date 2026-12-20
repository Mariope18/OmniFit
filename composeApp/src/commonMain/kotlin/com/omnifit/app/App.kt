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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.omnifit.app.platform.rememberOmniFitDependencies
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.app.theme.OmniFitAvatar
import com.omnifit.app.theme.OmniFitTheme
import com.omnifit.app.ui.MisureTabScreen
import com.omnifit.app.ui.OggiTabScreen
import com.omnifit.app.ui.ProfileScreen
import com.omnifit.app.ui.ProgressiTabScreen
import com.omnifit.app.ui.SedutaTabScreen
import com.omnifit.app.ui.SettingsScreen
import com.omnifit.shared.model.AppMode
import com.omnifit.shared.model.ThemeMode
import com.omnifit.shared.model.UserPreferences
import com.omnifit.shared.model.WorkoutSource
import com.omnifit.shared.storage.preferences.UserSettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class MainTab(val label: String, val icon: ImageVector) {
    OGGI("Oggi", Icons.Rounded.Home),
    SEDUTA("Seduta", Icons.Rounded.FitnessCenter),
    PROGRESSI("Progressi", Icons.Rounded.TrendingUp),
    MISURE("Misure", Icons.Rounded.Straighten)
}

private enum class OverlayScreen {
    NONE,
    PROFILE,
    SETTINGS
}

@Composable
fun App(onThemeChanged: (ThemeMode) -> Unit = {}) {
    val deps = rememberOmniFitDependencies()
    val scope = rememberCoroutineScope()

    val profile by deps.settings.profileFlow.collectAsState(initial = UserSettingsRepository.defaultProfile())
    val preferences by deps.settings.preferencesFlow.collectAsState(initial = UserPreferences())
    val catalog by deps.repository.catalogFlow.collectAsState(initial = emptyList())
    val logs by deps.repository.logsFlow.collectAsState(initial = emptyList())
    val measurements by deps.repository.measurementsFlow.collectAsState(initial = emptyList())

    val activeSource = if (profile.coachEnabled && profile.activeMode == AppMode.COACH) {
        WorkoutSource.COACH
    } else {
        WorkoutSource.PERSONAL
    }
    val templates by remember(activeSource) {
        deps.repository.observeTemplates(activeSource)
    }.collectAsState(initial = emptyList())
    val mesocycles by remember(activeSource) {
        deps.repository.observeMesocycles(activeSource)
    }.collectAsState(initial = emptyList())

    var currentTab by remember { mutableStateOf(MainTab.OGGI) }
    var overlay by remember { mutableStateOf(OverlayScreen.NONE) }
    var showCalendarDialog by remember { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        deps.repository.ensureDefaultCatalogSeeded()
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

    OmniFitTheme(themeMode = preferences.themeMode) {
        val t = LocalOmniFitTokens.current

        Box(modifier = Modifier.fillMaxSize().background(t.background)) {
            when (overlay) {
                OverlayScreen.PROFILE -> {
                    ProfileScreen(
                        profile = profile,
                        sessionsCount = logs.size,
                        measurementsCount = measurements.size,
                        catalogCount = catalog.size,
                        onBack = { overlay = OverlayScreen.NONE },
                        onSaveProfile = { updated ->
                            scope.launch { deps.settings.updateProfile { updated } }
                        },
                        onModeChange = { nextMode ->
                            scope.launch { deps.settings.setActiveMode(nextMode) }
                        },
                        onToggleCoachEnabledDebug = { enabled ->
                            scope.launch { deps.settings.setCoachEnabled(enabled) }
                        },
                        onMessage = { toastMessage = it }
                    )
                }

                OverlayScreen.SETTINGS -> {
                    SettingsScreen(
                        preferences = preferences,
                        onBack = { overlay = OverlayScreen.NONE },
                        onUpdatePreferences = { updated ->
                            scope.launch { deps.settings.updatePreferences { updated } }
                        },
                        onExportBackup = { onReady ->
                            scope.launch {
                                val json = deps.repository.exportBackupJson()
                                onReady(json)
                            }
                        },
                        onImportBackup = { rawJson, onDone ->
                            scope.launch {
                                val result = runCatching {
                                    val snap = deps.repository.importBackupJson(rawJson)
                                    "Importato: ${snap.templates.size} schede, ${snap.mesocycles.size} mesocicli, ${snap.logs.size} sedute, ${snap.measurements.size} misure."
                                }
                                onDone(result)
                            }
                        },
                        onMessage = { toastMessage = it }
                    )
                }

                OverlayScreen.NONE -> {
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
                                if (profile.coachEnabled && profile.activeMode == AppMode.COACH) {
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
                                    onClick = { overlay = OverlayScreen.SETTINGS }
                                )
                                OmniFitAvatar(
                                    displayName = profile.displayName,
                                    avatarUri = profile.avatarUri,
                                    size = 38.dp,
                                    onClick = { overlay = OverlayScreen.PROFILE }
                                )
                            }
                        }

                        HorizontalDivider(color = t.border, thickness = 1.dp)

                        // Scrollable Tab Content
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            when (currentTab) {
                                MainTab.OGGI -> OggiTabScreen(
                                    profile = profile,
                                    preferences = preferences,
                                    catalogCount = catalog.size,
                                    templatesCount = templates.size,
                                    mesocyclesCount = mesocycles.size,
                                    logsCount = logs.size,
                                    onOpenProfile = { overlay = OverlayScreen.PROFILE },
                                    onOpenSettings = { overlay = OverlayScreen.SETTINGS }
                                )
                                MainTab.SEDUTA -> SedutaTabScreen(
                                    profile = profile,
                                    templatesCount = templates.size,
                                    mesocyclesCount = mesocycles.size
                                )
                                MainTab.PROGRESSI -> ProgressiTabScreen(
                                    preferences = preferences
                                )
                                MainTab.MISURE -> MisureTabScreen(
                                    profile = profile,
                                    measurementsCount = measurements.size,
                                    onOpenProfile = { overlay = OverlayScreen.PROFILE }
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                        }

                        // Bottom Navigation Bar (4 tabs)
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

            // Transient Toast Banner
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

            // Calendar Dialog
            if (showCalendarDialog) {
                AlertDialog(
                    onDismissRequest = { showCalendarDialog = false },
                    containerColor = t.surface,
                    title = { Text("Calendario allenamenti", color = t.text, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Sedute salvate offline nel diario: ${logs.size}.",
                                color = t.text,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "La vista mensile completa e la sincronizzazione con Google Calendar \"Workout\" verranno attivate nelle Milestone 4–5.",
                                color = t.muted,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showCalendarDialog = false }) {
                            Text("Chiudi", color = t.accent, fontWeight = FontWeight.Bold)
                        }
                    }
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
