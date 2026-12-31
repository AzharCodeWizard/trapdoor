package io.github.azharcodewizard.trapdoor.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.azharcodewizard.trapdoor.MockMode
import io.github.azharcodewizard.trapdoor.Trapdoor
import io.github.azharcodewizard.trapdoor.TrapdoorEngine
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorIconButton
import io.github.azharcodewizard.trapdoor.ui.platform.textToClipEntry
import io.github.azharcodewizard.trapdoor.ui.resources.Res
import io.github.azharcodewizard.trapdoor.ui.resources.ic_cassette
import io.github.azharcodewizard.trapdoor.ui.resources.ic_close
import io.github.azharcodewizard.trapdoor.ui.resources.ic_rules
import io.github.azharcodewizard.trapdoor.ui.resources.ic_theme
import io.github.azharcodewizard.trapdoor.ui.resources.ic_traffic
import io.github.azharcodewizard.trapdoor.ui.resources.ic_trapdoor_hatch
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_action_copied
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_action_rule_created
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_loaded
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cd_brand
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cd_close
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cd_open_handle
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cd_theme
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_mode_mock_first
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_mode_mock_only
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_mode_off
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_mode_record
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_tab_cassettes
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_tab_rules
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_tab_traffic
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_title
import io.github.azharcodewizard.trapdoor.ui.screens.CassettesTabContent
import io.github.azharcodewizard.trapdoor.ui.screens.RuleEditorPane
import io.github.azharcodewizard.trapdoor.ui.screens.RulesTabContent
import io.github.azharcodewizard.trapdoor.ui.screens.TrafficTabContent
import io.github.azharcodewizard.trapdoor.ui.theme.DarkTrapdoorColors
import io.github.azharcodewizard.trapdoor.ui.theme.LightTrapdoorColors
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorMotion
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorRadii
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorSpacing
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun TrapdoorHost(
    engine: TrapdoorEngine = Trapdoor,
    showEdgeHandle: Boolean = false,
    darkThemeDefault: Boolean = false,
    content: @Composable () -> Unit
) {
    val isOpen by engine.isOpen.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                val isShortcut = event.type == KeyEventType.KeyDown &&
                    event.key == Key.D &&
                    event.isShiftPressed &&
                    (event.isCtrlPressed || event.isMetaPressed)
                if (isShortcut) {
                    engine.toggleOpen()
                    true
                } else {
                    false
                }
            }
            .focusable()
    ) {
        content()

        if (showEdgeHandle && !isOpen) {
            val handleDescription = stringResource(Res.string.trapdoor_cd_open_handle)
            val handleColor = if (darkThemeDefault) DarkTrapdoorColors.accent else LightTrapdoorColors.accent
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(width = 24.dp, height = 64.dp)
                    .semantics { contentDescription = handleDescription }
                    .clickable(role = Role.Button, onClick = engine::open),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 6.dp, height = 44.dp)
                        .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                        .background(handleColor)
                )
            }
        }

        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(tween(TrapdoorMotion.STANDARD_DURATION_MS, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(TrapdoorMotion.STANDARD_DURATION_MS, easing = FastOutSlowInEasing)) { it / 12 },
            exit = fadeOut(tween(TrapdoorMotion.STANDARD_DURATION_MS, easing = FastOutSlowInEasing)) +
                slideOutVertically(tween(TrapdoorMotion.STANDARD_DURATION_MS, easing = FastOutSlowInEasing)) { it / 12 }
        ) {
            TrapdoorInspector(
                engine = engine,
                darkThemeDefault = darkThemeDefault,
                onDismiss = engine::close
            )
        }
    }
}

@Composable
fun TrapdoorInspector(
    engine: TrapdoorEngine = Trapdoor,
    darkThemeDefault: Boolean = false,
    initialTab: TrapdoorTab = TrapdoorTab.TRAFFIC,
    onDismiss: () -> Unit = engine::close
) {
    val scope = rememberCoroutineScope()
    val controller = remember(engine) {
        TrapdoorController(engine = engine, scope = scope, initialDarkTheme = darkThemeDefault).apply {
            selectTab(initialTab)
        }
    }
    DisposableEffect(controller) {
        onDispose { controller.dispose() }
    }

    val state by controller.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboard.current

    var toastEvent by remember { mutableStateOf<ToastEvent?>(null) }

    LaunchedEffect(toastEvent) {
        if (toastEvent != null) {
            delay(2000)
            toastEvent = null
        }
    }

    LaunchedEffect(controller) {
        controller.feedback.collect { event ->
            toastEvent = when (event) {
                TrapdoorFeedback.RuleSaved -> ToastEvent.RuleSaved
                is TrapdoorFeedback.CassetteLoaded -> ToastEvent.CassetteLoaded(event.count)
            }
        }
    }

    val copyToClipboard: (String) -> Unit = { value ->
        scope.launch {
            clipboard.setClipEntry(textToClipEntry(value))
            toastEvent = ToastEvent.Copied
        }
    }

    TrapdoorTheme(darkTheme = state.darkTheme) {
        val colors = TrapdoorTheme.colors
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
            color = colors.canvas
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TrapdoorHeader(
                        mockMode = state.mockMode,
                        onSelectMode = controller::setMockMode,
                        onToggleTheme = controller::toggleDarkTheme,
                        onClose = onDismiss
                    )

                    val draft = state.editorDraft
                    if (draft != null) {
                        RuleEditorPane(
                            draft = draft,
                            onUpdateDraft = controller::updateDraft,
                            onSave = controller::saveDraftRule,
                            onCancel = controller::dismissEditor,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        AnimatedContent(
                            targetState = state.activeTab,
                            transitionSpec = {
                                fadeIn(tween(TrapdoorMotion.STANDARD_DURATION_MS)) togetherWith
                                    fadeOut(tween(TrapdoorMotion.STANDARD_DURATION_MS))
                            },
                            modifier = Modifier.weight(1f),
                            label = "trapdoor-tab"
                        ) { tab ->
                            when (tab) {
                                TrapdoorTab.TRAFFIC -> TrafficTabContent(
                                    state = state,
                                    onSearchChange = controller::updateSearchQuery,
                                    onFilterSelect = controller::selectTrafficFilter,
                                    onOpenTransaction = controller::openTransaction,
                                    onClearTransactions = controller::clearTransactions,
                                    onCloseDetail = controller::closeTransaction,
                                    onSelectDetailTab = controller::selectDetailTab,
                                    onLiveToMock = controller::startRuleFromTransaction,
                                    onCopyCurl = { copyToClipboard(controller.toCurl(it)) },
                                    onCopyKotlinSnippet = { copyToClipboard(controller.toKotlinSnippet(it)) },
                                    onCopyText = copyToClipboard
                                )
                                TrapdoorTab.RULES -> RulesTabContent(
                                    state = state,
                                    onNewRule = controller::startNewRule,
                                    onToggleRule = controller::toggleRuleEnabled,
                                    onDeleteRule = controller::deleteRule,
                                    onResetHits = controller::resetRuleHits,
                                    onClearRules = controller::clearRules
                                )
                                TrapdoorTab.CASSETTES -> CassettesTabContent(
                                    state = state,
                                    onCassetteNameChange = controller::updateCassetteName,
                                    onGenerateCassette = controller::generateCassetteJson,
                                    onCopyText = copyToClipboard,
                                    onImportJsonChange = controller::updateImportCassetteJson,
                                    onImportCassette = controller::importCassette
                                )
                            }
                        }

                        HorizontalDivider(color = colors.border, thickness = 1.dp)
                        TrapdoorBottomBar(
                            activeTab = state.activeTab,
                            trafficCount = state.allTransactions.size,
                            ruleCount = state.activeRuleCount,
                            onSelectTab = controller::selectTab
                        )
                    }
                }

                toastEvent?.let { currentToast ->
                    val message = when (currentToast) {
                        ToastEvent.Copied -> stringResource(Res.string.trapdoor_action_copied)
                        ToastEvent.RuleSaved -> stringResource(Res.string.trapdoor_action_rule_created)
                        is ToastEvent.CassetteLoaded -> stringResource(
                            Res.string.trapdoor_cassette_loaded,
                            currentToast.count
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 68.dp, start = TrapdoorSpacing.md, end = TrapdoorSpacing.md)
                            .clip(TrapdoorRadii.card)
                            .background(colors.ink)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.surface
                        )
                    }
                }
            }
        }
    }
}

private sealed interface ToastEvent {
    data object Copied : ToastEvent
    data object RuleSaved : ToastEvent
    data class CassetteLoaded(val count: Int) : ToastEvent
}

@Composable
private fun TrapdoorHeader(
    mockMode: MockMode,
    onSelectMode: (MockMode) -> Unit,
    onToggleTheme: () -> Unit,
    onClose: () -> Unit
) {
    val colors = TrapdoorTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = TrapdoorSpacing.sm, end = 4.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(Res.drawable.ic_trapdoor_hatch),
                    contentDescription = stringResource(Res.string.trapdoor_cd_brand),
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.trapdoor_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrapdoorIconButton(
                    icon = Res.drawable.ic_theme,
                    contentDescription = stringResource(Res.string.trapdoor_cd_theme),
                    tint = colors.inkMuted,
                    onClick = onToggleTheme
                )
                TrapdoorIconButton(
                    icon = Res.drawable.ic_close,
                    contentDescription = stringResource(Res.string.trapdoor_cd_close),
                    onClick = onClose
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = TrapdoorSpacing.sm, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModeSegment(
                label = stringResource(Res.string.trapdoor_mode_off),
                selected = mockMode == MockMode.OFF,
                onClick = { onSelectMode(MockMode.OFF) }
            )
            ModeSegment(
                label = stringResource(Res.string.trapdoor_mode_record),
                selected = mockMode == MockMode.PASSTHROUGH_RECORD,
                onClick = { onSelectMode(MockMode.PASSTHROUGH_RECORD) }
            )
            ModeSegment(
                label = stringResource(Res.string.trapdoor_mode_mock_first),
                selected = mockMode == MockMode.MOCK_FIRST,
                onClick = { onSelectMode(MockMode.MOCK_FIRST) }
            )
            ModeSegment(
                label = stringResource(Res.string.trapdoor_mode_mock_only),
                selected = mockMode == MockMode.MOCK_ONLY,
                onClick = { onSelectMode(MockMode.MOCK_ONLY) }
            )
        }

        HorizontalDivider(color = colors.border, thickness = 1.dp)
    }
}

@Composable
private fun ModeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = TrapdoorTheme.colors
    val bg = if (selected) colors.accent else colors.surfaceMuted
    val fg = if (selected) colors.onAccent else colors.inkMuted
    val border = if (selected) colors.accent else colors.border
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = TrapdoorSpacing.minTouch)
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(TrapdoorRadii.badge)
                .background(bg)
                .border(1.dp, border, TrapdoorRadii.badge)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = TrapdoorTheme.typography.monoBadge,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun TrapdoorBottomBar(
    activeTab: TrapdoorTab,
    trafficCount: Int,
    ruleCount: Int,
    onSelectTab: (TrapdoorTab) -> Unit
) {
    val colors = TrapdoorTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        BottomTabItem(
            icon = Res.drawable.ic_traffic,
            label = "${stringResource(Res.string.trapdoor_tab_traffic)} ($trafficCount)",
            selected = activeTab == TrapdoorTab.TRAFFIC,
            onClick = { onSelectTab(TrapdoorTab.TRAFFIC) },
            modifier = Modifier.weight(1f)
        )
        BottomTabItem(
            icon = Res.drawable.ic_rules,
            label = "${stringResource(Res.string.trapdoor_tab_rules)} ($ruleCount)",
            selected = activeTab == TrapdoorTab.RULES,
            onClick = { onSelectTab(TrapdoorTab.RULES) },
            modifier = Modifier.weight(1f)
        )
        BottomTabItem(
            icon = Res.drawable.ic_cassette,
            label = stringResource(Res.string.trapdoor_tab_cassettes),
            selected = activeTab == TrapdoorTab.CASSETTES,
            onClick = { onSelectTab(TrapdoorTab.CASSETTES) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BottomTabItem(
    icon: DrawableResource,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TrapdoorTheme.colors
    val tint = if (selected) colors.accent else colors.inkMuted
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}
