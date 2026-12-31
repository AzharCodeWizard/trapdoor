package io.github.azharcodewizard.trapdoor.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.azharcodewizard.trapdoor.HttpTransaction
import io.github.azharcodewizard.trapdoor.TrafficSource
import io.github.azharcodewizard.trapdoor.ui.DetailTab
import io.github.azharcodewizard.trapdoor.ui.TrafficFilter
import io.github.azharcodewizard.trapdoor.ui.TrapdoorUiState
import io.github.azharcodewizard.trapdoor.ui.components.SourceBadge
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorBadge
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorButton
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorCard
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorEmptyState
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorFilterChip
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorIconButton
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorTextField
import io.github.azharcodewizard.trapdoor.ui.components.statusColors
import io.github.azharcodewizard.trapdoor.ui.resources.Res
import io.github.azharcodewizard.trapdoor.ui.resources.ic_back
import io.github.azharcodewizard.trapdoor.ui.resources.ic_copy
import io.github.azharcodewizard.trapdoor.ui.resources.ic_delete
import io.github.azharcodewizard.trapdoor.ui.resources.ic_mock
import io.github.azharcodewizard.trapdoor.ui.resources.ic_search
import io.github.azharcodewizard.trapdoor.ui.resources.ill_empty_traffic
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_action_copy_body
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_action_copy_curl
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_action_copy_kotlin
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_action_live_to_mock
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cd_back
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cd_clear
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_detail_overview
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_detail_request
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_detail_response
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_empty_filtered_body
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_empty_filtered_title
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_empty_traffic_body
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_empty_traffic_title
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_filter_all
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_filter_errors
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_filter_fault
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_filter_live
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_filter_mocked
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_filter_patched
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_body
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_duration
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_duration_ms
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_error
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_fault_status
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_headers
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_method
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_no_body
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_no_headers
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_query
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_rule
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_source
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_status
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_truncated
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_label_url
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_search_traffic_hint
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorMotion
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorRadii
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorSpacing
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun TrafficTabContent(
    state: TrapdoorUiState,
    onSearchChange: (String) -> Unit,
    onFilterSelect: (TrafficFilter) -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onClearTransactions: () -> Unit,
    onCloseDetail: () -> Unit,
    onSelectDetailTab: (DetailTab) -> Unit,
    onLiveToMock: (HttpTransaction) -> Unit,
    onCopyCurl: (HttpTransaction) -> Unit,
    onCopyKotlinSnippet: (HttpTransaction) -> Unit,
    onCopyText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = state.selectedTransaction
    AnimatedContent(
        targetState = selected,
        transitionSpec = {
            fadeIn(tween(TrapdoorMotion.STANDARD_DURATION_MS)) togetherWith
                fadeOut(tween(TrapdoorMotion.STANDARD_DURATION_MS))
        },
        modifier = modifier.fillMaxSize(),
        label = "traffic-detail-transition"
    ) { transaction ->
        if (transaction != null) {
            TransactionDetailPane(
                transaction = transaction,
                detailTab = state.detailTab,
                onBack = onCloseDetail,
                onSelectDetailTab = onSelectDetailTab,
                onLiveToMock = { onLiveToMock(transaction) },
                onCopyCurl = { onCopyCurl(transaction) },
                onCopyKotlinSnippet = { onCopyKotlinSnippet(transaction) },
                onCopyText = onCopyText
            )
        } else {
            TrafficListPane(
                state = state,
                onSearchChange = onSearchChange,
                onFilterSelect = onFilterSelect,
                onOpenTransaction = onOpenTransaction,
                onClearTransactions = onClearTransactions
            )
        }
    }
}

@Composable
private fun TrafficListPane(
    state: TrapdoorUiState,
    onSearchChange: (String) -> Unit,
    onFilterSelect: (TrafficFilter) -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onClearTransactions: () -> Unit
) {
    val colors = TrapdoorTheme.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TrapdoorSpacing.sm, vertical = TrapdoorSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrapdoorTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = stringResource(Res.string.trapdoor_search_traffic_hint),
                leadingIcon = Res.drawable.ic_search,
                monospace = true,
                modifier = Modifier.weight(1f)
            )
            if (state.allTransactions.isNotEmpty()) {
                Spacer(modifier = Modifier.width(4.dp))
                TrapdoorIconButton(
                    icon = Res.drawable.ic_delete,
                    contentDescription = stringResource(Res.string.trapdoor_cd_clear),
                    tint = colors.inkMuted,
                    onClick = onClearTransactions
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = TrapdoorSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TrapdoorFilterChip(
                label = stringResource(Res.string.trapdoor_filter_all),
                selected = state.trafficFilter == TrafficFilter.ALL,
                onClick = { onFilterSelect(TrafficFilter.ALL) }
            )
            TrapdoorFilterChip(
                label = stringResource(Res.string.trapdoor_filter_live),
                selected = state.trafficFilter == TrafficFilter.LIVE,
                onClick = { onFilterSelect(TrafficFilter.LIVE) }
            )
            TrapdoorFilterChip(
                label = stringResource(Res.string.trapdoor_filter_mocked),
                selected = state.trafficFilter == TrafficFilter.MOCKED,
                onClick = { onFilterSelect(TrafficFilter.MOCKED) }
            )
            TrapdoorFilterChip(
                label = stringResource(Res.string.trapdoor_filter_patched),
                selected = state.trafficFilter == TrafficFilter.PATCHED,
                onClick = { onFilterSelect(TrafficFilter.PATCHED) }
            )
            TrapdoorFilterChip(
                label = stringResource(Res.string.trapdoor_filter_fault),
                selected = state.trafficFilter == TrafficFilter.FAULT,
                onClick = { onFilterSelect(TrafficFilter.FAULT) }
            )
            TrapdoorFilterChip(
                label = stringResource(Res.string.trapdoor_filter_errors),
                selected = state.trafficFilter == TrafficFilter.ERRORS,
                onClick = { onFilterSelect(TrafficFilter.ERRORS) }
            )
        }

        HorizontalDivider(color = colors.border, thickness = 1.dp)

        if (state.filteredTransactions.isEmpty()) {
            val isEmptyStore = state.allTransactions.isEmpty()
            TrapdoorEmptyState(
                illustration = Res.drawable.ill_empty_traffic,
                title = stringResource(
                    if (isEmptyStore) Res.string.trapdoor_empty_traffic_title
                    else Res.string.trapdoor_empty_filtered_title
                ),
                body = stringResource(
                    if (isEmptyStore) Res.string.trapdoor_empty_traffic_body
                    else Res.string.trapdoor_empty_filtered_body
                ),
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(TrapdoorSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(TrapdoorSpacing.xs)
            ) {
                items(items = state.filteredTransactions, key = { it.id }) { tx ->
                    TransactionRow(
                        transaction = tx,
                        onClick = { onOpenTransaction(tx.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionRow(
    transaction: HttpTransaction,
    onClick: () -> Unit
) {
    val colors = TrapdoorTheme.colors
    val statusCode = transaction.response?.statusCode
    val (statusFg, statusBg) = statusColors(statusCode)
    val showStatusBadge = statusCode != null || transaction.source != TrafficSource.FAULT
    val statusText = statusCode?.toString() ?: stringResource(Res.string.trapdoor_label_fault_status)

    TrapdoorCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(TrapdoorSpacing.sm),
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TrapdoorBadge(
                        text = transaction.request.method,
                        foreground = colors.ink,
                        background = colors.surfaceMuted
                    )
                    if (showStatusBadge) {
                        TrapdoorBadge(
                            text = statusText,
                            foreground = statusFg,
                            background = statusBg
                        )
                    }
                    SourceBadge(source = transaction.source)
                }
                Text(
                    text = stringResource(Res.string.trapdoor_label_duration_ms, transaction.durationMs),
                    style = TrapdoorTheme.typography.monoMetric,
                    color = colors.inkMuted,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = transaction.request.path,
                style = TrapdoorTheme.typography.monoBody.copy(color = colors.ink),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = transaction.request.host,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                transaction.matchedRuleName?.let { ruleName ->
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ruleName,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionDetailPane(
    transaction: HttpTransaction,
    detailTab: DetailTab,
    onBack: () -> Unit,
    onSelectDetailTab: (DetailTab) -> Unit,
    onLiveToMock: () -> Unit,
    onCopyCurl: () -> Unit,
    onCopyKotlinSnippet: () -> Unit,
    onCopyText: (String) -> Unit
) {
    val colors = TrapdoorTheme.colors
    val statusCode = transaction.response?.statusCode
    val (statusFg, statusBg) = statusColors(statusCode)
    val statusText = statusCode?.toString() ?: stringResource(Res.string.trapdoor_label_fault_status)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrapdoorIconButton(
                icon = Res.drawable.ic_back,
                contentDescription = stringResource(Res.string.trapdoor_cd_back),
                onClick = onBack
            )
            TrapdoorBadge(
                text = transaction.request.method,
                foreground = colors.ink,
                background = colors.surfaceMuted
            )
            Spacer(modifier = Modifier.width(6.dp))
            TrapdoorBadge(
                text = statusText,
                foreground = statusFg,
                background = statusBg
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = transaction.request.path,
                style = TrapdoorTheme.typography.monoBody.copy(color = colors.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = TrapdoorSpacing.sm, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrapdoorButton(
                text = stringResource(Res.string.trapdoor_action_live_to_mock),
                onClick = onLiveToMock,
                primary = true,
                icon = Res.drawable.ic_mock
            )
            TrapdoorButton(
                text = stringResource(Res.string.trapdoor_action_copy_curl),
                onClick = onCopyCurl,
                icon = Res.drawable.ic_copy
            )
            TrapdoorButton(
                text = stringResource(Res.string.trapdoor_action_copy_kotlin),
                onClick = onCopyKotlinSnippet,
                icon = Res.drawable.ic_copy
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TrapdoorSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DetailSubTab(
                label = stringResource(Res.string.trapdoor_detail_overview),
                selected = detailTab == DetailTab.OVERVIEW,
                onClick = { onSelectDetailTab(DetailTab.OVERVIEW) },
                modifier = Modifier.weight(1f)
            )
            DetailSubTab(
                label = stringResource(Res.string.trapdoor_detail_request),
                selected = detailTab == DetailTab.REQUEST,
                onClick = { onSelectDetailTab(DetailTab.REQUEST) },
                modifier = Modifier.weight(1f)
            )
            DetailSubTab(
                label = stringResource(Res.string.trapdoor_detail_response),
                selected = detailTab == DetailTab.RESPONSE,
                onClick = { onSelectDetailTab(DetailTab.RESPONSE) },
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = colors.border, thickness = 1.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(TrapdoorSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(TrapdoorSpacing.sm)
        ) {
            when (detailTab) {
                DetailTab.OVERVIEW -> {
                    MetadataRow(stringResource(Res.string.trapdoor_label_url), transaction.request.url)
                    MetadataRow(stringResource(Res.string.trapdoor_label_method), transaction.request.method)
                    MetadataRow(stringResource(Res.string.trapdoor_label_status), statusText)
                    MetadataRow(stringResource(Res.string.trapdoor_label_source), transaction.source.name)
                    MetadataRow(
                        stringResource(Res.string.trapdoor_label_duration),
                        stringResource(Res.string.trapdoor_label_duration_ms, transaction.durationMs)
                    )
                    transaction.matchedRuleName?.let {
                        MetadataRow(stringResource(Res.string.trapdoor_label_rule), it)
                    }
                    transaction.errorMessage?.let {
                        MetadataRow(stringResource(Res.string.trapdoor_label_error), it)
                    }
                }
                DetailTab.REQUEST -> {
                    if (transaction.request.queryParams.isNotEmpty()) {
                        KeyValueSection(
                            title = stringResource(Res.string.trapdoor_label_query),
                            entries = transaction.request.queryParams
                        )
                    }
                    KeyValueSection(
                        title = stringResource(Res.string.trapdoor_label_headers),
                        entries = transaction.request.headers
                    )
                    BodySection(
                        title = stringResource(Res.string.trapdoor_label_body),
                        body = transaction.request.body,
                        truncated = transaction.request.bodyTruncated,
                        onCopy = onCopyText
                    )
                }
                DetailTab.RESPONSE -> {
                    KeyValueSection(
                        title = stringResource(Res.string.trapdoor_label_headers),
                        entries = transaction.response?.headers.orEmpty()
                    )
                    BodySection(
                        title = stringResource(Res.string.trapdoor_label_body),
                        body = transaction.response?.body,
                        truncated = transaction.response?.bodyTruncated == true,
                        onCopy = onCopyText
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailSubTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TrapdoorTheme.colors
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = TrapdoorSpacing.minTouch)
            .clickable(role = Role.Tab, onClick = onClick),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.accent else colors.inkMuted,
            modifier = Modifier.padding(vertical = 10.dp),
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) colors.accent else colors.surface.copy(alpha = 0f))
        )
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    val colors = TrapdoorTheme.colors
    TrapdoorCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            SelectionContainer {
                Text(
                    text = value,
                    style = TrapdoorTheme.typography.monoBody.copy(color = colors.ink)
                )
            }
        }
    }
}

@Composable
private fun KeyValueSection(title: String, entries: Map<String, String>) {
    val colors = TrapdoorTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink
        )
        if (entries.isEmpty()) {
            Text(
                text = stringResource(Res.string.trapdoor_label_no_headers),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )
        } else {
            TrapdoorCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    entries.entries.forEach { (key, value) ->
                        SelectionContainer {
                            Text(
                                text = "$key: $value",
                                style = TrapdoorTheme.typography.monoSmall.copy(color = colors.ink)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BodySection(
    title: String,
    body: String?,
    truncated: Boolean,
    onCopy: (String) -> Unit
) {
    val colors = TrapdoorTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink
                )
                if (truncated) {
                    TrapdoorBadge(
                        text = stringResource(Res.string.trapdoor_label_truncated),
                        foreground = colors.patched,
                        background = colors.patchedContainer
                    )
                }
            }
            if (!body.isNullOrEmpty()) {
                TrapdoorButton(
                    text = stringResource(Res.string.trapdoor_action_copy_body),
                    onClick = { onCopy(body) },
                    icon = Res.drawable.ic_copy
                )
            }
        }

        if (body.isNullOrEmpty()) {
            Text(
                text = stringResource(Res.string.trapdoor_label_no_body),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(TrapdoorRadii.card)
                    .background(colors.surfaceMuted)
                    .border(1.dp, colors.border, TrapdoorRadii.card)
                    .padding(TrapdoorSpacing.sm)
            ) {
                SelectionContainer {
                    Text(
                        text = body,
                        style = TrapdoorTheme.typography.monoBody.copy(color = colors.ink)
                    )
                }
            }
        }
    }
}
