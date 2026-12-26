package com.hal2000pd.gamepoints

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage {
    System,
    English,
    German;

    internal fun resolve(systemLanguageTag: String): AppLanguage = when (this) {
        System -> if (systemLanguageTag.substringBefore('-').equals("de", ignoreCase = true)) German else English
        English, German -> this
    }
}

internal val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.English }
internal val LocalNameComparator = staticCompositionLocalOf {
    Comparator<String> { first, second -> first.compareTo(second, ignoreCase = true) }
}

internal enum class AppString(private val english: String, private val german: String) {
    Menu("Menu", "Menü"),
    Back("Back", "Zurück"),
    PlayerSetup("Player setup", "Spielerverwaltung"),
    GameSetup("Game setup", "Spiel einrichten"),
    Settings("Settings", "Einstellungen"),
    Language("Language", "Sprache"),
    SystemDefault("System default", "Systemstandard"),
    English("English", "Englisch"),
    German("German", "Deutsch"),
    Players("Players", "Spieler"),
    NewGame("New game", "Neues Spiel"),
    Scorecard("Scorecard", "Punktetabelle"),
    Standings("Standings", "Rangliste"),
    PlayerOrder("Player order", "Spielerreihenfolge"),
    RoundScores("Round scores", "Rundenpunkte"),
    History("History", "Spielverlauf"),
    DeleteQuestion("Delete game?", "Spiel löschen?"),
    DeleteMessage("This permanently deletes the game and all its round scores.", "Dieses Spiel und alle zugehörigen Rundenpunkte werden dauerhaft gelöscht."),
    Cancel("Cancel", "Abbrechen"),
    DeleteGame("Delete game", "Spiel löschen"),
    DeleteNamedGame("Delete {0}", "{0} löschen"),
    LoadFailed("Could not open saved games.", "Gespeicherte Spiele konnten nicht geladen werden."),
    SaveFailed("Could not save your changes. Try again.", "Änderungen konnten nicht gespeichert werden. Versuche es erneut."),
    Retry("Retry", "Erneut versuchen"),
    EmptyHistory("Start a game to keep track of each round’s scores.", "Starte ein Spiel, um die Punkte jeder Runde festzuhalten."),
    Finished("Finished", "Abgeschlossen"),
    InProgress("In progress", "Läuft"),
    OneRound("1 round", "1 Runde"),
    ManyRounds("{0} rounds", "{0} Runden"),
    AddPlayer("Add player", "Spieler hinzufügen"),
    EmptyPlayers("Add players to reuse them in future games.", "Füge Spieler hinzu, um sie auch in späteren Spielen auswählen zu können."),
    Rename("Rename", "Umbenennen"),
    GameName("Game name", "Spielname"),
    ChooseGame("Choose a game name", "Spiel auswählen"),
    AddGameName("Add game name", "Spiel hinzufügen"),
    Participants("Participants", "Mitspielende"),
    PlayerRequired("Add a player to start a game.", "Füge einen Spieler hinzu, um ein Spiel zu starten."),
    ScorecardOrder("Scorecard order", "Reihenfolge in der Punktetabelle"),
    StartGame("Start game", "Spiel starten"),
    RenamePlayer("Rename player", "Spieler umbenennen"),
    PlayerName("Player name", "Spielername"),
    SavePlayer("Save player", "Spieler speichern"),
    EmptyGameSetup("Set up a game to choose it when starting a scorecard.", "Richte ein Spiel ein, um es beim Start auswählen zu können."),
    Edit("Edit", "Bearbeiten"),
    SaveGameSetup("Save game setup", "Spiel speichern"),
    Scoring("Scoring", "Wertung"),
    DuplicateName("This name is already in use.", "Dieser Name wird bereits verwendet."),
    HighestWins("Highest total wins", "Höchste Gesamtpunktzahl gewinnt"),
    LowestWins("Lowest total wins", "Niedrigste Gesamtpunktzahl gewinnt"),
    AddRound("Add round", "Runde hinzufügen"),
    ReopenGame("Reopen game", "Spiel wieder öffnen"),
    FinishGame("Finish game", "Spiel abschließen"),
    Round("Round", "Runde"),
    Total("Total", "Summe"),
    EmptyRounds("No rounds recorded.", "Noch keine Runden erfasst."),
    EditRound("Edit round {0}", "Runde {0} bearbeiten"),
    SaveOrder("Save order", "Reihenfolge speichern"),
    RoundNumber("Round {0}", "Runde {0}"),
    InvalidScore("Enter a whole number between −2,147,483,648 and 2,147,483,647.", "Gib eine ganze Zahl zwischen −2.147.483.648 und 2.147.483.647 ein."),
    ChangeSign("Change score sign for {0}", "Vorzeichen der Punkte für {0} ändern"),
    SaveRound("Save round", "Runde speichern"),
    ReorderPlayer("Drag to reorder {0}", "{0} durch Ziehen verschieben"),
    Up("Move up", "Nach oben verschieben"),
    Down("Move down", "Nach unten verschieben"),
    ;

    @Composable
    fun text(): String = if (LocalAppLanguage.current == AppLanguage.German) german else english

    @Composable
    fun text(value: Any): String = text().replace("{0}", value.toString())
}

@Composable
internal fun ScoringRule.label(): String = when (this) {
    ScoringRule.Highest -> AppString.HighestWins.text()
    ScoringRule.Lowest -> AppString.LowestWins.text()
}
