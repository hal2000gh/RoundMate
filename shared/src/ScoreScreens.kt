package com.hal2000pd.gamepoints

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun HistoryScreen(
    modifier: Modifier,
    games: List<Game>,
    formatGameDate: (Long) -> String,
    busy: Boolean,
    newGame: () -> Unit,
    openGame: (Game) -> Unit,
    deleteGame: (Game) -> Unit,
) {
    ScreenList(modifier) {
        item { Button(newGame, Modifier.fillMaxWidth(), enabled = !busy) { Text(AppString.NewGame.text()) } }
        item { Heading(AppString.History.text()) }
        if (games.isEmpty()) {
            item { Text(AppString.EmptyHistory.text()) }
        }
        items(games.sortedByDescending { it.createdAt }, key = { it.id }) { game ->
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier.weight(1f)
                            .clickable(enabled = !busy, role = Role.Button, onClick = { openGame(game) })
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(game.name, style = MaterialTheme.typography.titleLarge)
                        Text(formatGameDate(game.createdAt), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            gameSummary(game),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(game.players.joinToString { it.name }, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (game.finished) {
                        DeleteGameButton(game.name, enabled = !busy, onClick = { deleteGame(game) })
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteGameButton(gameName: String, enabled: Boolean, onClick: () -> Unit) {
    val description = AppString.DeleteNamedGame.text(gameName)
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.padding(end = 8.dp).semantics { contentDescription = description },
        colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) {
        val color = LocalContentColor.current
        Canvas(Modifier.size(24.dp)) {
            val unit = size.width / 24f
            val outline = Path().apply {
                moveTo(4 * unit, 6 * unit)
                lineTo(20 * unit, 6 * unit)
                moveTo(9 * unit, 6 * unit)
                lineTo(9 * unit, 3 * unit)
                lineTo(15 * unit, 3 * unit)
                lineTo(15 * unit, 6 * unit)
                moveTo(6 * unit, 6 * unit)
                lineTo(7 * unit, 21 * unit)
                lineTo(17 * unit, 21 * unit)
                lineTo(18 * unit, 6 * unit)
            }
            val strokeWidth = 2.dp.toPx()
            drawPath(outline, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(color, Offset(12 * unit, 10 * unit), Offset(12 * unit, 17 * unit), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
internal fun SettingsScreen(
    modifier: Modifier,
    language: AppLanguage,
    busy: Boolean,
    onLanguageSelected: (AppLanguage) -> Unit,
) {
    ScreenList(modifier) {
        item {
            Heading(AppString.Language.text())
            Column(Modifier.selectableGroup().fillMaxWidth()) {
                for (option in AppLanguage.entries) {
                    val label = when (option) {
                        AppLanguage.System -> AppString.SystemDefault
                        AppLanguage.English -> AppString.English
                        AppLanguage.German -> AppString.German
                    }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                            selected = language == option,
                            enabled = !busy,
                            role = Role.RadioButton,
                            onClick = { onLanguageSelected(option) },
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = language == option, onClick = null, enabled = !busy)
                        Text(label.text())
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlayersScreen(
    modifier: Modifier,
    players: List<Player>,
    busy: Boolean,
    editPlayer: (Player?) -> Unit,
) {
    val nameComparator = LocalNameComparator.current
    ScreenList(modifier) {
        item {
            Button({ editPlayer(null) }, Modifier.fillMaxWidth(), enabled = !busy) {
                Text(AppString.AddPlayer.text())
            }
        }
        if (players.isEmpty()) item { Text(AppString.EmptyPlayers.text()) }
        items(players.sortedWith(compareBy(nameComparator) { it.name }), key = { it.id }) { player ->
            ListItem(
                trailingContent = {
                    TextButton({ editPlayer(player) }, enabled = !busy) { Text(AppString.Rename.text()) }
                },
            ) { Text(player.name) }
            HorizontalDivider()
        }
    }
}

@Composable
internal fun SetupScreen(
    modifier: Modifier,
    roster: List<Player>,
    definitions: List<GameDefinition>,
    selectedGameName: String?,
    busy: Boolean,
    selectGameName: (String) -> Unit,
    addGameName: () -> Unit,
    addPlayer: () -> Unit,
    startGame: (GameDefinition, List<Player>) -> Unit,
) {
    val definition = definitions.find { it.name == selectedGameName } ?: definitions.singleOrNull()
    var chooseName by remember { mutableStateOf(false) }
    var selectedIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val rosterById = roster.associateBy { it.id }
    val selected = selectedIds.mapNotNull(rosterById::get)
    val listState = rememberLazyListState()
    val move: (Int, Int) -> Unit = { from, to ->
        selectedIds = ArrayList(selectedIds.moved(from, to))
    }
    val drag = rememberPlayerOrderDragState(listState, selectedIds, move)

    val nameComparator = LocalNameComparator.current
    ScreenList(modifier, spacing = 4, state = listState) {
        item {
            Heading(AppString.GameName.text())
            if (definitions.isNotEmpty()) {
                Box {
                    OutlinedButton(
                        onClick = { chooseName = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    ) { Text(definition?.name ?: AppString.ChooseGame.text()) }
                    DropdownMenu(expanded = chooseName, onDismissRequest = { chooseName = false }) {
                        definitions.sortedBy { it.name.lowercase() }.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.name) },
                                onClick = {
                                    selectGameName(option.name)
                                    chooseName = false
                                },
                            )
                        }
                    }
                }
            }
            if (definition != null) Text(definition.rule.label())
            TextButton(addGameName, enabled = !busy) { Text(AppString.AddGameName.text()) }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(AppString.Participants.text(), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(addPlayer, enabled = !busy) { Text(AppString.AddPlayer.text()) }
            }
        }
        if (roster.isEmpty()) item { Text(AppString.PlayerRequired.text()) }
        items(roster.sortedWith(compareBy(nameComparator) { it.name }), key = { it.id }) { player ->
            val checked = player.id in selectedIds
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                    value = checked,
                    enabled = !busy,
                    role = Role.Checkbox,
                    onValueChange = {
                        selectedIds = ArrayList(
                            if (it) selectedIds + player.id else selectedIds - player.id,
                        )
                    },
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked, onCheckedChange = null, enabled = !busy)
                Text(player.name)
            }
        }
        if (selected.isNotEmpty()) item { Heading(AppString.ScorecardOrder.text()) }
        orderItems(selected, busy, drag, move)
        item {
            Button(
                { if (definition != null) startGame(definition, selected) },
                Modifier.fillMaxWidth(),
                enabled = !busy && definition != null && selected.isNotEmpty(),
            ) { Text(AppString.StartGame.text()) }
        }
    }
}

@Composable
internal fun PlayerEditor(
    player: Player?,
    players: List<Player>,
    busy: Boolean,
    saveError: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    NameEditor(
        original = player?.name,
        usedNames = players.filter { it.id != player?.id }.map { it.name },
        title = if (player == null) AppString.AddPlayer.text() else AppString.RenamePlayer.text(),
        fieldLabel = AppString.PlayerName.text(),
        saveLabel = AppString.SavePlayer.text(),
        busy = busy,
        saveError = saveError,
        onDismiss = onDismiss,
        onSave = onSave,
    )
}

@Composable
internal fun GameNamesScreen(
    modifier: Modifier,
    definitions: List<GameDefinition>,
    busy: Boolean,
    editName: (String?) -> Unit,
) {
    val nameComparator = LocalNameComparator.current
    ScreenList(modifier) {
        item {
            Button({ editName(null) }, Modifier.fillMaxWidth(), enabled = !busy) {
                Text(AppString.AddGameName.text())
            }
        }
        if (definitions.isEmpty()) item { Text(AppString.EmptyGameSetup.text()) }
        items(definitions.sortedWith(compareBy(nameComparator) { it.name }), key = { it.name }) { definition ->
            ListItem(
                supportingContent = { Text(definition.rule.label()) },
                trailingContent = {
                    TextButton({ editName(definition.name) }, enabled = !busy) { Text(AppString.Edit.text()) }
                },
            ) { Text(definition.name) }
            HorizontalDivider()
        }
    }
}

@Composable
internal fun GameDefinitionEditor(
    original: GameDefinition?,
    definitions: List<GameDefinition>,
    busy: Boolean,
    saveError: String?,
    onDismiss: () -> Unit,
    onSave: (GameDefinition) -> Unit,
) {
    var rule by rememberSaveable(original?.name) {
        mutableStateOf(original?.rule ?: ScoringRule.Highest)
    }
    NameEditor(
        original = original?.name,
        usedNames = definitions.map { it.name }.filter { it != original?.name },
        title = AppString.GameSetup.text(),
        fieldLabel = AppString.GameName.text(),
        saveLabel = AppString.SaveGameSetup.text(),
        busy = busy,
        saveError = saveError,
        onDismiss = onDismiss,
        onSave = { onSave(GameDefinition(it, rule)) },
    ) {
        Column(Modifier.selectableGroup()) {
            Text(AppString.Scoring.text(), style = MaterialTheme.typography.titleSmall)
            for (option in ScoringRule.entries) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                        selected = rule == option,
                        enabled = !busy,
                        role = Role.RadioButton,
                        onClick = { rule = option },
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(selected = rule == option, onClick = null, enabled = !busy)
                    Text(option.label())
                }
            }
        }
    }
}

@Composable
private fun NameEditor(
    original: String?,
    usedNames: List<String>,
    title: String,
    fieldLabel: String,
    saveLabel: String,
    busy: Boolean,
    saveError: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    extraContent: @Composable () -> Unit = {},
) {
    var name by rememberSaveable(original) { mutableStateOf(original.orEmpty()) }
    val trimmed = name.trim()
    val duplicate = usedNames.any { it.equals(trimmed, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(fieldLabel) },
                    singleLine = true,
                    enabled = !busy,
                    isError = duplicate,
                    supportingText = {
                        if (duplicate) Text(AppString.DuplicateName.text())
                        else if (saveError != null) Text(saveError)
                    },
                )
                extraContent()
            }
        },
        confirmButton = {
            TextButton({ onSave(trimmed) }, enabled = !busy && trimmed.isNotEmpty() && !duplicate) {
                Text(saveLabel)
            }
        },
        dismissButton = { TextButton(onDismiss, enabled = !busy) { Text(AppString.Cancel.text()) } },
    )
}

@Composable
internal fun GameScreen(
    modifier: Modifier,
    game: Game,
    gameDate: String,
    busy: Boolean,
    onRound: (Int) -> Unit,
    onStandings: () -> Unit,
    onOrder: () -> Unit,
    onFinish: () -> Unit,
) {
    val totals = remember(game.players, game.rounds) { game.totals() }
    val horizontalScroll = rememberScrollState()
    val roundLabel = AppString.Round.text()
    val totalLabel = AppString.Total.text()
    val titleStyle = MaterialTheme.typography.titleSmall
    val scoreStyle = MaterialTheme.typography.bodyMedium
    val textMeasurer = rememberTextMeasurer()
    val minimumPlayerWidth = with(LocalDensity.current) {
        val widestWord = game.players.maxOfOrNull { player ->
            player.name.split(' ').maxOf { word ->
                textMeasurer.measure(word, titleStyle, softWrap = false).size.width
            }
        } ?: 0
        (widestWord + 2 * 4.dp.roundToPx()).toDp().coerceAtLeast(72.dp)
    }
    val labelWidth = with(LocalDensity.current) {
        val widestLabel = maxOf(
            textMeasurer.measure(roundLabel, titleStyle, maxLines = 1).size.width,
            textMeasurer.measure(totalLabel, titleStyle, maxLines = 1).size.width,
            textMeasurer.measure(game.rounds.size.toString(), scoreStyle, maxLines = 1).size.width,
        )
        (widestLabel.toDp() + 8.dp).coerceAtLeast(52.dp)
    }
    ScreenList(modifier, spacing = 0) {
        item {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(game.name, style = MaterialTheme.typography.headlineMedium)
                    Text(gameDate, style = MaterialTheme.typography.bodyMedium)
                    Text(game.rule.label())
                    Text(gameSummary(game))
                }
            }
            if (!game.finished) {
                Button(
                    { onRound(game.rounds.size) },
                    Modifier.padding(top = 12.dp).fillMaxWidth(),
                    enabled = !busy,
                ) { Text(AppString.AddRound.text()) }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val buttonPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                if (!game.finished) {
                    OutlinedButton(onOrder, enabled = !busy, contentPadding = buttonPadding) {
                        Text(AppString.PlayerOrder.text(), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onStandings, enabled = !busy, contentPadding = buttonPadding) {
                    Text(AppString.Standings.text(), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item {
            ScoreRow(roundLabel, labelWidth, minimumPlayerWidth, horizontalScroll, game.players.map { it.name }, highlighted = true)
            ScoreRow(
                totalLabel, labelWidth, minimumPlayerWidth, horizontalScroll,
                game.players.map { totals.getValue(it.id).toString() },
                highlighted = true,
            )
        }
        if (game.rounds.isEmpty()) item { Text(AppString.EmptyRounds.text(), Modifier.padding(vertical = 16.dp)) }
        itemsIndexed(game.rounds) { index, round ->
            ScoreRow(
                label = (index + 1).toString(),
                labelWidth = labelWidth,
                minimumPlayerWidth = minimumPlayerWidth,
                scroll = horizontalScroll,
                values = game.players.map { round.getValue(it.id).toString() },
                onClick = if (busy) null else ({ onRound(index) }),
            )
            HorizontalDivider()
        }
        item {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.CenterEnd) {
                TextButton(onFinish, enabled = !busy) {
                    Text(if (game.finished) AppString.ReopenGame.text() else AppString.FinishGame.text())
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(
    label: String,
    labelWidth: Dp,
    minimumPlayerWidth: Dp,
    scroll: androidx.compose.foundation.ScrollState,
    values: List<String>,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val style = if (highlighted) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
    val background = if (highlighted) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface
    val click = if (onClick != null) Modifier.clickable(
        onClickLabel = AppString.EditRound.text(label), role = Role.Button, onClick = onClick,
    ) else Modifier
    Row(
        Modifier.fillMaxWidth().background(background).then(click).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            Modifier.width(labelWidth).padding(horizontal = 4.dp),
            style = style,
            softWrap = false,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        BoxWithConstraints(Modifier.weight(1f)) {
            val needsScroll = with(LocalDensity.current) {
                minimumPlayerWidth.roundToPx() * values.size > constraints.maxWidth
            }
            val playerRow = Modifier.fillMaxWidth()
            Row(
                if (needsScroll) playerRow.horizontalScroll(scroll) else playerRow,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val column = if (needsScroll) Modifier.width(minimumPlayerWidth) else Modifier.weight(1f)
                values.forEach { value ->
                    Text(
                        value,
                        column.padding(horizontal = 4.dp, vertical = 10.dp),
                        textAlign = TextAlign.Center,
                        style = style,
                    )
                }
            }
        }
    }
}

@Composable
internal fun StandingsScreen(modifier: Modifier, game: Game, gameDate: String) {
    val standings = remember(game) { game.standings() }
    ScreenList(modifier) {
        item {
            Heading(game.name)
            Text(gameDate, style = MaterialTheme.typography.bodyMedium)
            Text(game.rule.label())
        }
        items(standings, key = { it.player.id }) { standing ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.medium) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("${standing.rank}.", style = MaterialTheme.typography.titleMedium)
                    Text(standing.player.name, Modifier.weight(1f))
                    Text(standing.total.toString(), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
internal fun OrderScreen(
    modifier: Modifier,
    game: Game,
    busy: Boolean,
    save: (List<String>) -> Unit,
) {
    var ids by rememberSaveable(game.id) { mutableStateOf(ArrayList(game.players.map { it.id })) }
    val players = game.players.associateBy { it.id }
    val listState = rememberLazyListState()
    val move: (Int, Int) -> Unit = { from, to ->
        ids = ArrayList(ids.moved(from, to))
    }
    val drag = rememberPlayerOrderDragState(listState, ids, move)
    ScreenList(modifier, state = listState) {
        orderItems(ids.map(players::getValue), busy, drag, move)
        item {
            Button({ save(ids) }, Modifier.fillMaxWidth(), enabled = !busy) { Text(AppString.SaveOrder.text()) }
        }
    }
}

@Composable
internal fun RoundScreen(
    modifier: Modifier,
    game: Game,
    index: Int,
    busy: Boolean,
    save: (Map<String, Int>) -> Unit,
) {
    val existing = game.rounds.getOrNull(index)
    var entries by rememberSaveable(game.id, index) {
        mutableStateOf(ArrayList(game.players.map { existing?.get(it.id)?.toString().orEmpty() }))
    }
    val parsed = entries.map { entry ->
        val score = entry.trim()
        if (score.isEmpty() || score == "-") 0 else score.toIntOrNull()
    }
    Column(modifier) {
        ScreenList(Modifier.weight(1f).fillMaxWidth(), spacing = 4) {
            item { Heading(AppString.RoundNumber.text(index + 1)) }
            itemsIndexed(game.players, key = { _, player -> player.id }) { position, player ->
                val entry = entries[position]
                OutlinedTextField(
                    value = entry,
                    onValueChange = { value -> entries = ArrayList(entries).apply { set(position, value) } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(player.name) },
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = entry.isNotEmpty() && entry != "-" && parsed[position] == null,
                    supportingText = {
                        if (entry.isNotEmpty() && entry != "-" && parsed[position] == null) {
                            Text(AppString.InvalidScore.text())
                        }
                    },
                    trailingIcon = {
                        val signDescription = AppString.ChangeSign.text(player.name)
                        FilledTonalIconButton(
                            onClick = {
                                entries = ArrayList(entries).apply {
                                    set(position, if (entry.startsWith("-")) entry.drop(1) else "-$entry")
                                }
                            },
                            modifier = Modifier.semantics {
                                contentDescription = signDescription
                            },
                            enabled = !busy,
                            shape = CircleShape,
                        ) { Text("+/-", style = MaterialTheme.typography.labelLarge) }
                    },
                )
            }
        }
        Button(
            { save(game.players.mapIndexed { i, player -> player.id to checkNotNull(parsed[i]) }.toMap()) },
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            enabled = !busy && parsed.all { it != null },
        ) { Text(AppString.SaveRound.text()) }
    }
}

@Composable
private fun ScreenList(
    modifier: Modifier,
    spacing: Int = 12,
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.dp),
        content = content,
    )
}

@Composable
private fun Heading(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun gameSummary(game: Game): String {
    val status = if (game.finished) AppString.Finished.text() else AppString.InProgress.text()
    val count = if (game.rounds.size == 1) AppString.OneRound.text()
    else AppString.ManyRounds.text(game.rounds.size)
    return "$status · $count"
}

private fun <T> List<T>.moved(from: Int, to: Int): List<T> =
    toMutableList().apply { add(to, removeAt(from)) }
