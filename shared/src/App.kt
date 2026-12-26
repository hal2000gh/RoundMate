package com.hal2000pd.gamepoints

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private enum class Screen(val title: AppString? = null) {
    History,
    Players(AppString.Players),
    GameNames(AppString.GameSetup),
    Settings(AppString.Settings),
    Setup(AppString.NewGame),
    Game(AppString.Scorecard),
    Standings(AppString.Standings),
    Order(AppString.PlayerOrder),
    Round(AppString.RoundScores),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class, ExperimentalUuidApi::class)
@Composable
internal fun App(
    book: Scorebook,
    busy: Boolean,
    error: AppString?,
    save: suspend ((Scorebook) -> Scorebook) -> Boolean,
    formatGameDate: (Long) -> String = { Instant.fromEpochMilliseconds(it).toString() },
    backHandler: @Composable (Boolean, () -> Unit) -> Unit = { _, _ -> },
) {
    var screen by rememberSaveable { mutableStateOf(Screen.History) }
    var gameId by rememberSaveable { mutableStateOf<String?>(null) }
    var roundIndex by rememberSaveable { mutableIntStateOf(0) }
    var editingPlayerId by rememberSaveable { mutableStateOf<String?>(null) }
    var showPlayerEditor by rememberSaveable { mutableStateOf(false) }
    var editingGameName by rememberSaveable { mutableStateOf<String?>(null) }
    var showGameNameEditor by rememberSaveable { mutableStateOf(false) }
    var selectedGameName by rememberSaveable { mutableStateOf<String?>(null) }
    var gameToDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val game = book.games.find { it.id == gameId }
    val gameToDelete = book.games.find { it.id == gameToDeleteId && it.finished }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val errorMessage = error?.text()
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) snackbar.showSnackbar(errorMessage)
    }

    LaunchedEffect(gameId, game) {
        if (gameId != null && game == null) {
            gameId = null
            screen = Screen.History
        }
    }

    fun goBack() {
        screen = when (screen) {
            Screen.Round, Screen.Standings, Screen.Order -> Screen.Game
            else -> Screen.History
        }
    }

    fun updateGame(change: (Game) -> Game, afterSave: () -> Unit = {}) {
        val id = game?.id ?: return
        scope.launch {
            if (save { it.updateGame(id, change) }) afterSave()
        }
    }

    backHandler(screen != Screen.History) { if (!busy) goBack() }

    ScorebookTheme {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    title = { Text(screen.title?.text() ?: "RoundMate", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        if (screen != Screen.History) {
                            TextButton(onClick = ::goBack, enabled = !busy) { Text(AppString.Back.text()) }
                        }
                    },
                    actions = {
                        if (screen == Screen.History) {
                            MainMenu(enabled = !busy, onNavigate = { screen = it })
                        }
                    },
                )
            },
        ) { padding ->
            Box(
                Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                val content = Modifier.widthIn(max = 760.dp).fillMaxSize()
                when (screen) {
                    Screen.History -> HistoryScreen(
                        content, book.games, formatGameDate, busy,
                        newGame = {
                            selectedGameName = null
                            screen = Screen.Setup
                        },
                        openGame = {
                            gameId = it.id
                            screen = Screen.Game
                        },
                        deleteGame = { gameToDeleteId = it.id },
                    )
                    Screen.Players -> PlayersScreen(content, book.players, busy) {
                        editingPlayerId = it?.id
                        showPlayerEditor = true
                    }
                    Screen.GameNames -> GameNamesScreen(content, book.gameDefinitions, busy) {
                        editingGameName = it
                        showGameNameEditor = true
                    }
                    Screen.Settings -> SettingsScreen(content, book.language, busy) { language ->
                        if (language != book.language) {
                            scope.launch { save { it.copy(language = language) } }
                        }
                    }
                    Screen.Setup -> SetupScreen(
                        content, book.players, book.gameDefinitions, selectedGameName, busy,
                        selectGameName = { selectedGameName = it },
                        addGameName = {
                            editingGameName = null
                            showGameNameEditor = true
                        },
                        addPlayer = {
                            editingPlayerId = null
                            showPlayerEditor = true
                        },
                        startGame = { definition, players ->
                            val created = Game(
                                Uuid.random().toString(), definition.name, Clock.System.now().toEpochMilliseconds(),
                                definition.rule, players,
                            )
                            scope.launch {
                                if (save { it.copy(games = it.games + created) }) {
                                    gameId = created.id
                                    screen = Screen.Game
                                }
                            }
                        },
                    )
                    Screen.Game -> if (game != null) {
                        GameScreen(
                            content, game, formatGameDate(game.createdAt), busy,
                            onRound = { index ->
                                roundIndex = index
                                screen = Screen.Round
                            },
                            onStandings = { screen = Screen.Standings },
                            onOrder = { screen = Screen.Order },
                            onFinish = { updateGame({ it.copy(finished = !it.finished) }) },
                        )
                    }
                    Screen.Standings -> if (game != null) {
                        StandingsScreen(content, game, formatGameDate(game.createdAt))
                    }
                    Screen.Order -> if (game != null) {
                        OrderScreen(content, game, busy) { order ->
                            updateGame({ it.reorder(order) }, ::goBack)
                        }
                    }
                    Screen.Round -> if (game != null) {
                        RoundScreen(content, game, roundIndex, busy) { scores ->
                            updateGame({ it.recordRound(roundIndex, scores) }, ::goBack)
                        }
                    }
                }
            }
        }

        if (gameToDelete != null) {
            AlertDialog(
                onDismissRequest = { if (!busy) gameToDeleteId = null },
                title = { Text(AppString.DeleteQuestion.text()) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(gameToDelete.name, style = MaterialTheme.typography.titleMedium)
                        Text(formatGameDate(gameToDelete.createdAt))
                        Text(AppString.DeleteMessage.text())
                        if (errorMessage != null) Text(errorMessage, color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton({ gameToDeleteId = null }, enabled = !busy) { Text(AppString.Cancel.text()) }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            scope.launch {
                                if (save { current ->
                                        current.copy(games = current.games.filterNot { it.id == gameToDelete.id && it.finished })
                                    }
                                ) {
                                    gameToDeleteId = null
                                }
                            }
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text(AppString.DeleteGame.text()) }
                },
            )
        }

        if (showGameNameEditor) {
            val original = book.gameDefinitions.find { it.name == editingGameName }
            GameDefinitionEditor(
                original, book.gameDefinitions, busy, errorMessage,
                onDismiss = { if (!busy) showGameNameEditor = false },
                onSave = { definition ->
                    scope.launch {
                        if (save { current ->
                                val definitions = if (original == null) {
                                    current.gameDefinitions + definition
                                } else {
                                    current.gameDefinitions.map { if (it.name == original.name) definition else it }
                                }
                                current.copy(gameDefinitions = definitions)
                            }
                        ) {
                            if (screen == Screen.Setup) selectedGameName = definition.name
                            showGameNameEditor = false
                        }
                    }
                },
            )
        }

        if (showPlayerEditor) {
            val player = book.players.find { it.id == editingPlayerId }
            PlayerEditor(
                player, book.players, busy, errorMessage,
                onDismiss = { if (!busy) showPlayerEditor = false },
                onSave = { name ->
                    val updated = Player(player?.id ?: Uuid.random().toString(), name)
                    scope.launch {
                        if (save { current ->
                                val players = if (player == null) current.players + updated
                                else current.players.map { if (it.id == updated.id) updated else it }
                                current.copy(players = players)
                            }
                        ) showPlayerEditor = false
                    }
                },
            )
        }
    }
}

@Composable
private fun MainMenu(enabled: Boolean, onNavigate: (Screen) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val description = AppString.Menu.text()
    val destinations = listOf(
        Screen.Players to AppString.PlayerSetup,
        Screen.GameNames to AppString.GameSetup,
        Screen.Settings to AppString.Settings,
    )
    Box {
        IconButton(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = description },
        ) {
            val color = LocalContentColor.current
            Canvas(Modifier.size(24.dp)) {
                for (line in 1..3) {
                    val y = size.height * line / 4
                    drawLine(
                        color = color,
                        start = Offset(3.dp.toPx(), y),
                        end = Offset(size.width - 3.dp.toPx(), y),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            for ((screen, label) in destinations) {
                DropdownMenuItem(
                    text = { Text(label.text()) },
                    onClick = {
                        expanded = false
                        onNavigate(screen)
                    },
                )
            }
        }
    }
}

@Composable
internal fun ScorebookLoading(busy: Boolean, retry: () -> Unit) {
    ScorebookTheme {
        Surface {
            Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                if (busy) {
                    CircularProgressIndicator()
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(AppString.LoadFailed.text())
                        Button(onClick = retry) { Text(AppString.Retry.text()) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScorebookTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(
            primary = Color(0xFF86DAC5),
            onPrimary = Color(0xFF00382D),
            primaryContainer = Color(0xFF005143),
            onPrimaryContainer = Color(0xFFA3F3DF),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF006B58),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFA3F3DF),
            onPrimaryContainer = Color(0xFF002019),
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}

@Preview
@Composable
fun App() {
    var book by remember { mutableStateOf(Scorebook()) }
    CompositionLocalProvider(LocalAppLanguage provides book.language.resolve("en")) {
        App(
            book = book,
            busy = false,
            error = null,
            save = { update ->
                book = update(book)
                true
            },
        )
    }
}
