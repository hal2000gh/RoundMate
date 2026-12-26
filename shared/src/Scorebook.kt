package com.hal2000pd.gamepoints

data class Player(val id: String, val name: String)

enum class ScoringRule {
    Highest,
    Lowest,
}

data class GameDefinition(val name: String, val rule: ScoringRule) {
    companion object {
        internal fun fromLegacyName(name: String, games: List<Game>): GameDefinition {
            val latestGame = games.asSequence()
                .filter { it.name.equals(name, ignoreCase = true) }
                .maxByOrNull { it.createdAt }
            return GameDefinition(name, latestGame?.rule ?: ScoringRule.Highest)
        }
    }
}

data class Game(
    val id: String,
    val name: String,
    val createdAt: Long,
    val rule: ScoringRule,
    val players: List<Player>,
    val rounds: List<Map<String, Int>> = emptyList(),
    val finished: Boolean = false,
) {
    fun totals(): Map<String, Long> {
        val totals = players.associate { it.id to 0L }.toMutableMap()
        for (round in rounds) {
            for ((playerId, score) in round) {
                totals[playerId] = totals.getValue(playerId) + score
            }
        }
        return totals
    }

    fun standings(): List<Standing> {
        val totals = totals()
        val byTotal = compareBy<Player> { totals.getValue(it.id) }
        val ranked = players.sortedWith(if (rule == ScoringRule.Lowest) byTotal else byTotal.reversed())
        var previousTotal: Long? = null
        var rank = 0
        return ranked.mapIndexed { index, player ->
            val total = totals.getValue(player.id)
            if (total != previousTotal) rank = index + 1
            previousTotal = total
            Standing(rank, player, total)
        }
    }

    fun recordRound(index: Int, scores: Map<String, Int>): Game {
        require(index in 0..rounds.size)
        require(scores.keys == players.map { it.id }.toSet())
        val updated = rounds.toMutableList()
        if (index == rounds.size) {
            check(!finished)
            updated.add(scores.toMap())
        } else {
            updated[index] = scores.toMap()
        }
        return copy(rounds = updated)
    }

    fun reorder(playerIds: List<String>): Game {
        if (finished) return this
        val byId = players.associateBy { it.id }
        require(playerIds.size == players.size && playerIds.toSet() == byId.keys)
        return copy(players = playerIds.map(byId::getValue))
    }
}

data class Standing(val rank: Int, val player: Player, val total: Long)

data class Scorebook(
    val players: List<Player> = emptyList(),
    val games: List<Game> = emptyList(),
    val gameDefinitions: List<GameDefinition> = emptyList(),
    val language: AppLanguage = AppLanguage.System,
) {
    fun updateGame(id: String, update: (Game) -> Game): Scorebook {
        check(games.any { it.id == id })
        return copy(games = games.map { if (it.id == id) update(it) else it })
    }
}
