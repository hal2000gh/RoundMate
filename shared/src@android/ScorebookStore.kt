package com.hal2000pd.gamepoints

import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException

internal class ScorebookStore(directory: File) {
    private val base = File(directory, "scorebook.json")
    private val file = AtomicFile(base)

    fun load(): Scorebook = synchronized(lock) { read() }

    fun update(change: (Scorebook) -> Scorebook): Scorebook = synchronized(lock) {
        val updated = change(read())
        val bytes = updated.toJson().toString().toByteArray(Charsets.UTF_8)
        val output = file.startWrite()
        try {
            output.write(bytes)
            output.fd.sync()
            file.finishWrite(output)
        } catch (failure: Exception) {
            file.failWrite(output)
            throw failure
        }
        // AtomicFile logs rename failures. Verify the committed bytes before acknowledging a save.
        check(file.readFully().contentEquals(bytes))
        updated
    }

    private fun read(): Scorebook {
        val bytes = try {
            file.readFully()
        } catch (failure: FileNotFoundException) {
            if (base.exists() || File(base.path + ".bak").exists()) throw failure
            return Scorebook()
        }
        val json = JSONObject(bytes.toString(Charsets.UTF_8))
        check(json.getInt("version") == 1)
        val games = json.getJSONArray("games").objects { entry ->
            val players = entry.getJSONArray("players").objects(::readPlayer)
            check(players.isNotEmpty() && players.distinctBy { it.id }.size == players.size)
            Game(
                id = entry.getString("id"),
                name = entry.getString("name"),
                createdAt = entry.getLong("createdAt"),
                rule = ScoringRule.valueOf(entry.getString("rule")),
                players = players,
                rounds = entry.getJSONArray("rounds").objects { scores ->
                    check(scores.length() == players.size)
                    players.associate { it.id to scores.getInt(it.id) }
                },
                finished = entry.getBoolean("finished"),
            )
        }
        val definitions = if (json.has("gameDefinitions")) {
            json.getJSONArray("gameDefinitions").objects { entry ->
                GameDefinition(entry.getString("name"), ScoringRule.valueOf(entry.getString("rule")))
            }
        } else {
            val names = if (json.has("gameNames")) {
                val entries = json.getJSONArray("gameNames")
                List(entries.length(), entries::getString)
            } else {
                games.map { it.name }.distinctBy { it.lowercase() }
            }
            names.map { GameDefinition.fromLegacyName(it, games) }
        }
        return Scorebook(
            players = json.getJSONArray("players").objects(::readPlayer),
            games = games,
            gameDefinitions = definitions,
            language = AppLanguage.entries.firstOrNull { it.name == json.optString("language") }
                ?: AppLanguage.System,
        )
    }

    private companion object {
        val lock = Any()
    }
}

private fun readPlayer(json: JSONObject) = Player(json.getString("id"), json.getString("name"))

private fun Player.toJson() = JSONObject().put("id", id).put("name", name)

private fun Scorebook.toJson() = JSONObject()
    .put("version", 1)
    .put("language", language.name)
    .put("gameDefinitions", JSONArray(gameDefinitions.map { definition ->
        JSONObject().put("name", definition.name).put("rule", definition.rule.name)
    }))
    .put("players", JSONArray(players.map { it.toJson() }))
    .put("games", JSONArray(games.map { game ->
        JSONObject()
            .put("id", game.id)
            .put("name", game.name)
            .put("createdAt", game.createdAt)
            .put("rule", game.rule.name)
            .put("players", JSONArray(game.players.map { it.toJson() }))
            .put("rounds", JSONArray(game.rounds.map { JSONObject(it) }))
            .put("finished", game.finished)
    }))

private fun <T> JSONArray.objects(read: (JSONObject) -> T): List<T> =
    List(length()) { index -> read(getJSONObject(index)) }
