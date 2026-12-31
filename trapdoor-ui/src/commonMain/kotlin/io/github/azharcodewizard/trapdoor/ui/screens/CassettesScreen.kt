package io.github.azharcodewizard.trapdoor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.azharcodewizard.trapdoor.ui.TrapdoorUiState
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorButton
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorCard
import io.github.azharcodewizard.trapdoor.ui.components.TrapdoorTextField
import io.github.azharcodewizard.trapdoor.ui.resources.Res
import io.github.azharcodewizard.trapdoor.ui.resources.ic_copy
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_copy_json
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_default_name
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_export_btn
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_export_count
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_export_title
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_import_btn
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_import_hint
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_import_title
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_invalid_json
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_loaded
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_cassette_name
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorRadii
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorSpacing
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun CassettesTabContent(
    state: TrapdoorUiState,
    onCassetteNameChange: (String) -> Unit,
    onGenerateCassette: () -> Unit,
    onCopyText: (String) -> Unit,
    onImportJsonChange: (String) -> Unit,
    onImportCassette: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TrapdoorTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(TrapdoorSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(TrapdoorSpacing.sm)
    ) {
        TrapdoorCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(TrapdoorSpacing.xs)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.trapdoor_cassette_export_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink
                    )
                    Text(
                        text = stringResource(
                            Res.string.trapdoor_cassette_export_count,
                            state.allTransactions.count { it.response != null }
                        ),
                        style = TrapdoorTheme.typography.monoSmall,
                        color = colors.inkMuted
                    )
                }

                TrapdoorTextField(
                    value = state.cassetteName,
                    onValueChange = onCassetteNameChange,
                    label = stringResource(Res.string.trapdoor_cassette_name),
                    placeholder = stringResource(Res.string.trapdoor_cassette_default_name),
                    monospace = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TrapdoorButton(
                        text = stringResource(Res.string.trapdoor_cassette_export_btn),
                        onClick = onGenerateCassette,
                        primary = true
                    )
                    if (state.exportedCassetteJson.isNotEmpty()) {
                        TrapdoorButton(
                            text = stringResource(Res.string.trapdoor_cassette_copy_json),
                            onClick = { onCopyText(state.exportedCassetteJson) },
                            icon = Res.drawable.ic_copy
                        )
                    }
                }

                if (state.exportedCassetteJson.isNotEmpty()) {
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
                                text = state.exportedCassetteJson,
                                style = TrapdoorTheme.typography.monoSmall.copy(color = colors.ink)
                            )
                        }
                    }
                }
            }
        }

        TrapdoorCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(TrapdoorSpacing.xs)) {
                Text(
                    text = stringResource(Res.string.trapdoor_cassette_import_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink
                )
                TrapdoorTextField(
                    value = state.importCassetteJson,
                    onValueChange = onImportJsonChange,
                    placeholder = stringResource(Res.string.trapdoor_cassette_import_hint),
                    singleLine = false,
                    minLines = 5,
                    monospace = true
                )
                if (state.cassetteImportError) {
                    Text(
                        text = stringResource(Res.string.trapdoor_cassette_invalid_json),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.fault
                    )
                }
                state.cassetteLoadedCount?.let { loaded ->
                    Text(
                        text = stringResource(Res.string.trapdoor_cassette_loaded, loaded),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.live
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                TrapdoorButton(
                    text = stringResource(Res.string.trapdoor_cassette_import_btn),
                    onClick = onImportCassette,
                    primary = true
                )
            }
        }
    }
}
