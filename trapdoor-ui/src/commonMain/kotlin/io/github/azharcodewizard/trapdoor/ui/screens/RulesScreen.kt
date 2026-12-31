package io.github.azharcodewizard.trapdoor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.azharcodewizard.trapdoor.FaultKind
import io.github.azharcodewizard.trapdoor.MockRule
import io.github.azharcodewizard.trapdoor.ui.RuleDraft
import io.github.azharcodewizard.trapdoor.ui.RuleEditorError
import io.github.azharcodewizard.trapdoor.ui.RuleKind
import io.github.azharcodewizard.trapdoor.ui.TrapdoorController
import io.github.azharcodewizard.trapdoor.ui.TrapdoorUiState
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorBadge
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorButton
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorCard
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorEmptyState
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorFilterChip
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorIconButton
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorTextField
import io.github.azharcodewizard.trapdoor.ui.resources.Res
import io.github.azharcodewizard.trapdoor.ui.resources.ic_delete
import io.github.azharcodewizard.trapdoor.ui.resources.ic_plus
import io.github.azharcodewizard.trapdoor.ui.resources.ill_empty_rules
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_action_cancel
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_action_clear_all
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_action_new_rule
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_action_reset_hits
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_action_save_rule
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cd_delete
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_delay_ms
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_error_path
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_error_status
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_fault_io
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_fault_message
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_fault_timeout
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_host
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_kind_fault
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_kind_patch
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_kind_synthetic
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_max_hits
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_name
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_patch_remove
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_patch_set
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_path
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_priority
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_response_body
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_status_code
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_editor_title
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_empty_rules_body
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_empty_rules_title
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_rule_hits
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_rule_max_hits
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_rule_priority
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_rules_active_count
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorRadii
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorSpacing
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun RulesTabContent(
    state: TrapdoorUiState,
    onNewRule: () -> Unit,
    onToggleRule: (String, Boolean) -> Unit,
    onDeleteRule: (String) -> Unit,
    onResetHits: () -> Unit,
    onClearRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TrapdoorTheme.colors
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TrapdoorSpacing.sm, vertical = TrapdoorSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(Res.string.trapdoor_rules_active_count, state.activeRuleCount),
                style = TrapdoorTheme.typography.monoMetric,
                color = colors.inkMuted,
                maxLines = 1
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                if (state.rules.isNotEmpty()) {
                    TrapdoorButton(
                        text = stringResource(Res.string.trapdoor_action_reset_hits),
                        onClick = onResetHits
                    )
                    TrapdoorButton(
                        text = stringResource(Res.string.trapdoor_action_clear_all),
                        onClick = onClearRules,
                        destructive = true
                    )
                }
                TrapdoorButton(
                    text = stringResource(Res.string.trapdoor_action_new_rule),
                    onClick = onNewRule,
                    primary = true,
                    icon = Res.drawable.ic_plus
                )
            }
        }

        HorizontalDivider(color = colors.border, thickness = 1.dp)

        if (state.rules.isEmpty()) {
            TrapdoorEmptyState(
                illustration = Res.drawable.ill_empty_rules,
                title = stringResource(Res.string.trapdoor_empty_rules_title),
                body = stringResource(Res.string.trapdoor_empty_rules_body),
                actionText = stringResource(Res.string.trapdoor_action_new_rule),
                onAction = onNewRule,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(TrapdoorSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(TrapdoorSpacing.xs)
            ) {
                items(items = state.rules, key = { it.id }) { rule ->
                    MockRuleCard(
                        rule = rule,
                        hits = state.ruleHits[rule.id] ?: 0,
                        onToggle = { enabled -> onToggleRule(rule.id, enabled) },
                        onDelete = { onDeleteRule(rule.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MockRuleCard(
    rule: MockRule,
    hits: Int,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val colors = TrapdoorTheme.colors
    val firstSpec = rule.sequence.first()
    val methodText = if (rule.matcher.methods.isEmpty()) TrapdoorController.ANY_METHOD else rule.matcher.methods.joinToString("/")

    TrapdoorCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = rule.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onAccent,
                            checkedTrackColor = colors.accent,
                            uncheckedThumbColor = colors.inkMuted,
                            uncheckedTrackColor = colors.surfaceMuted,
                            uncheckedBorderColor = colors.border
                        )
                    )
                    TrapdoorIconButton(
                        icon = Res.drawable.ic_delete,
                        contentDescription = stringResource(Res.string.trapdoor_cd_delete),
                        tint = colors.inkMuted,
                        onClick = onDelete
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = rule.matcher.pathRegex ?: "*",
                style = TrapdoorTheme.typography.monoBody.copy(color = colors.inkMuted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TrapdoorBadge(
                    text = methodText,
                    foreground = colors.ink,
                    background = colors.surfaceMuted
                )
                val kindLabel = when {
                    firstSpec.fault != FaultKind.NONE -> stringResource(Res.string.trapdoor_editor_kind_fault)
                    firstSpec.patch != null || firstSpec.passthrough -> stringResource(Res.string.trapdoor_editor_kind_patch)
                    else -> firstSpec.statusCode.toString()
                }
                val kindFg = when {
                    firstSpec.fault != FaultKind.NONE -> colors.fault
                    firstSpec.patch != null || firstSpec.passthrough -> colors.patched
                    else -> colors.mocked
                }
                val kindBg = when {
                    firstSpec.fault != FaultKind.NONE -> colors.faultContainer
                    firstSpec.patch != null || firstSpec.passthrough -> colors.patchedContainer
                    else -> colors.mockedContainer
                }
                TrapdoorBadge(text = kindLabel, foreground = kindFg, background = kindBg)
                TrapdoorBadge(
                    text = stringResource(Res.string.trapdoor_label_rule_priority, rule.priority),
                    foreground = colors.inkMuted,
                    background = colors.surfaceMuted
                )
                TrapdoorBadge(
                    text = stringResource(Res.string.trapdoor_label_rule_hits, hits),
                    foreground = colors.inkMuted,
                    background = colors.surfaceMuted
                )
                rule.maxHits?.let { limit ->
                    TrapdoorBadge(
                        text = stringResource(Res.string.trapdoor_label_rule_max_hits, limit),
                        foreground = colors.inkMuted,
                        background = colors.surfaceMuted
                    )
                }
            }
        }
    }
}

@Composable
fun RuleEditorPane(
    draft: RuleDraft,
    onUpdateDraft: ((RuleDraft) -> RuleDraft) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TrapdoorTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TrapdoorSpacing.sm, vertical = TrapdoorSpacing.xs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.trapdoor_editor_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TrapdoorButton(
                    text = stringResource(Res.string.trapdoor_action_cancel),
                    onClick = onCancel
                )
                TrapdoorButton(
                    text = stringResource(Res.string.trapdoor_action_save_rule),
                    onClick = onSave,
                    primary = true
                )
            }
        }

        HorizontalDivider(color = colors.border, thickness = 1.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(TrapdoorSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(TrapdoorSpacing.sm)
        ) {
            draft.error?.let { error ->
                val errorText = when (error) {
                    RuleEditorError.EMPTY_PATH -> stringResource(Res.string.trapdoor_editor_error_path)
                    RuleEditorError.INVALID_STATUS -> stringResource(Res.string.trapdoor_editor_error_status)
                }
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.fault,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(TrapdoorRadii.card)
                        .background(colors.faultContainer)
                        .border(1.dp, colors.fault.copy(alpha = 0.3f), TrapdoorRadii.card)
                        .padding(10.dp)
                )
            }

            TrapdoorTextField(
                value = draft.name,
                onValueChange = { next -> onUpdateDraft { it.copy(name = next) } },
                label = stringResource(Res.string.trapdoor_editor_name),
                placeholder = "Mock checkout retry"
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TrapdoorController.SUPPORTED_METHODS.forEach { method ->
                    TrapdoorFilterChip(
                        label = method,
                        selected = draft.method == method,
                        onClick = { onUpdateDraft { it.copy(method = method) } }
                    )
                }
            }

            TrapdoorTextField(
                value = draft.pathRegex,
                onValueChange = { next -> onUpdateDraft { it.copy(pathRegex = next) } },
                label = stringResource(Res.string.trapdoor_editor_path),
                placeholder = "/v1/.*",
                monospace = true
            )

            TrapdoorTextField(
                value = draft.hostRegex,
                onValueChange = { next -> onUpdateDraft { it.copy(hostRegex = next) } },
                label = stringResource(Res.string.trapdoor_editor_host),
                placeholder = "api\\.example\\.com",
                monospace = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TrapdoorFilterChip(
                    label = stringResource(Res.string.trapdoor_editor_kind_synthetic),
                    selected = draft.kind == RuleKind.SYNTHETIC,
                    onClick = { onUpdateDraft { it.copy(kind = RuleKind.SYNTHETIC) } }
                )
                TrapdoorFilterChip(
                    label = stringResource(Res.string.trapdoor_editor_kind_patch),
                    selected = draft.kind == RuleKind.PATCH,
                    onClick = { onUpdateDraft { it.copy(kind = RuleKind.PATCH) } }
                )
                TrapdoorFilterChip(
                    label = stringResource(Res.string.trapdoor_editor_kind_fault),
                    selected = draft.kind == RuleKind.FAULT,
                    onClick = { onUpdateDraft { it.copy(kind = RuleKind.FAULT) } }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (draft.kind != RuleKind.FAULT) {
                    TrapdoorTextField(
                        value = draft.statusCode,
                        onValueChange = { next -> onUpdateDraft { it.copy(statusCode = next) } },
                        label = stringResource(Res.string.trapdoor_editor_status_code),
                        placeholder = "200",
                        monospace = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                TrapdoorTextField(
                    value = draft.delayMs,
                    onValueChange = { next -> onUpdateDraft { it.copy(delayMs = next) } },
                    label = stringResource(Res.string.trapdoor_editor_delay_ms),
                    placeholder = "0",
                    monospace = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TrapdoorTextField(
                    value = draft.priority,
                    onValueChange = { next -> onUpdateDraft { it.copy(priority = next) } },
                    label = stringResource(Res.string.trapdoor_editor_priority),
                    placeholder = "0",
                    monospace = true,
                    modifier = Modifier.weight(1f)
                )
                TrapdoorTextField(
                    value = draft.maxHits,
                    onValueChange = { next -> onUpdateDraft { it.copy(maxHits = next) } },
                    label = stringResource(Res.string.trapdoor_editor_max_hits),
                    placeholder = "",
                    monospace = true,
                    modifier = Modifier.weight(1f)
                )
            }

            when (draft.kind) {
                RuleKind.SYNTHETIC -> {
                    TrapdoorTextField(
                        value = draft.body,
                        onValueChange = { next -> onUpdateDraft { it.copy(body = next) } },
                        label = stringResource(Res.string.trapdoor_editor_response_body),
                        placeholder = "{}",
                        singleLine = false,
                        minLines = 5,
                        monospace = true
                    )
                }
                RuleKind.PATCH -> {
                    TrapdoorTextField(
                        value = draft.patchSetText,
                        onValueChange = { next -> onUpdateDraft { it.copy(patchSetText = next) } },
                        label = stringResource(Res.string.trapdoor_editor_patch_set),
                        placeholder = "user.isPro=true",
                        singleLine = false,
                        minLines = 3,
                        monospace = true
                    )
                    TrapdoorTextField(
                        value = draft.patchRemoveText,
                        onValueChange = { next -> onUpdateDraft { it.copy(patchRemoveText = next) } },
                        label = stringResource(Res.string.trapdoor_editor_patch_remove),
                        placeholder = "debug.banner",
                        singleLine = false,
                        minLines = 2,
                        monospace = true
                    )
                }
                RuleKind.FAULT -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TrapdoorFilterChip(
                            label = stringResource(Res.string.trapdoor_editor_fault_io),
                            selected = draft.faultKind == FaultKind.IO_FAILURE,
                            onClick = { onUpdateDraft { it.copy(faultKind = FaultKind.IO_FAILURE) } }
                        )
                        TrapdoorFilterChip(
                            label = stringResource(Res.string.trapdoor_editor_fault_timeout),
                            selected = draft.faultKind == FaultKind.TIMEOUT,
                            onClick = { onUpdateDraft { it.copy(faultKind = FaultKind.TIMEOUT) } }
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    TrapdoorTextField(
                        value = draft.faultMessage,
                        onValueChange = { next -> onUpdateDraft { it.copy(faultMessage = next) } },
                        label = stringResource(Res.string.trapdoor_editor_fault_message),
                        placeholder = "Simulated connection drop",
                        monospace = true
                    )
                }
            }
        }
    }
}
