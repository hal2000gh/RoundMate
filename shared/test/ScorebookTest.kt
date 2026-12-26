package com.hal2000pd.gamepoints

import kotlin.test.Test
import kotlin.test.assertEquals

class ScorebookTest {
    private val ada = Player("ada", "Ada")
    private val bo = Player("bo", "Bo")
    private val cam = Player("cam", "Cam")
    private val game = Game("first", "First game", 0L, ScoringRule.Highest, listOf(ada, bo, cam))

    @Test
    fun scoresFollowPlayersWhenReorderedAndEditingReplacesTheRound() {
        val updated = game
            .recordRound(0, mapOf("ada" to -4, "bo" to 10, "cam" to 0))
            .recordRound(1, mapOf("ada" to 2, "bo" to 1, "cam" to -2))
            .reorder(listOf("cam", "ada", "bo"))
            .recordRound(0, mapOf("cam" to 7, "ada" to -4, "bo" to 3))

        assertEquals(listOf(cam, ada, bo), updated.players)
        assertEquals(mapOf("ada" to -2L, "bo" to 4L, "cam" to 5L), updated.totals())
        assertEquals(2, updated.rounds.size)
    }

    @Test
    fun scoringRuleDeterminesRankAndEqualTotalsShareIt() {
        val scored = game.recordRound(0, mapOf("ada" to -3, "bo" to -3, "cam" to 2))

        assertEquals(
            listOf(Standing(1, cam, 2), Standing(2, ada, -3), Standing(2, bo, -3)),
            scored.standings(),
        )
        assertEquals(
            listOf(Standing(1, ada, -3), Standing(1, bo, -3), Standing(3, cam, 2)),
            scored.copy(rule = ScoringRule.Lowest).standings(),
        )
    }

    @Test
    fun legacyGameNamesUseTheLatestMatchingRule() {
        val latest = game.copy(id = "latest", name = "FIRST GAME", createdAt = 30L, rule = ScoringRule.Lowest)
        val unplayed = GameDefinition.fromLegacyName("Unplayed", listOf(latest, game))
        val migrated = GameDefinition.fromLegacyName(game.name, listOf(latest, game))

        assertEquals(GameDefinition(game.name, ScoringRule.Lowest), migrated)
        assertEquals(GameDefinition("Unplayed", ScoringRule.Highest), unplayed)
    }

    @Test
    fun recordingScoresInAnotherGameKeepsTheOriginalGame() {
        val first = game.recordRound(0, mapOf("ada" to 7, "bo" to 3, "cam" to 2))
        val second = game.copy(id = "second")
        val book = Scorebook(players = listOf(ada, bo, cam), games = listOf(first, second))
        val updated = book.updateGame(second.id) {
            it.recordRound(0, mapOf("ada" to 1, "bo" to 0, "cam" to 4))
        }

        assertEquals(first, updated.games.first())
        assertEquals(1L, updated.games.last().totals().getValue("ada"))
    }
}
