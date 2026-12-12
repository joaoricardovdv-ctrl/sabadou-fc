package com.example.data.local

import com.example.data.model.GuestParticipant
import com.example.data.model.MatchTeam
import com.example.data.model.WeeklyGuestHighlight
import org.json.JSONArray
import org.json.JSONObject

object JsonCodecs {

    const val KEY_GUESTS_META = "_guests_meta"
    const val KEY_HL_SCORER = "_hl_scorer"
    const val KEY_HL_ASSIST = "_hl_assist"
    const val KEY_HL_MVP = "_hl_mvp"

    fun decodeBoolMap(obj: JSONObject?): Map<Long, Boolean> {
        if (obj == null) return emptyMap()
        val result = mutableMapOf<Long, Boolean>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            key.toLongOrNull()?.let { id ->
                result[id] = obj.optBoolean(key, false)
            }
        }
        return result
    }

    fun encodeBoolMap(map: Map<Long, Boolean>): JSONObject {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k.toString(), v) }
        return obj
    }

    fun decodeIntMap(obj: JSONObject?): Map<Long, Int> {
        if (obj == null) return emptyMap()
        val result = mutableMapOf<Long, Int>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            key.toLongOrNull()?.let { id ->
                result[id] = obj.optInt(key, 0)
            }
        }
        return result
    }

    fun decodeGuestIntMap(obj: JSONObject?): Map<String, Int> {
        if (obj == null) return emptyMap()
        val result = mutableMapOf<String, Int>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key.startsWith("G:")) {
                val guestId = key.removePrefix("G:")
                if (guestId.isNotBlank()) {
                    result[guestId] = obj.optInt(key, 0)
                }
            }
        }
        return result
    }

    fun encodeIntMap(map: Map<Long, Int>): JSONObject {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k.toString(), v) }
        return obj
    }

    fun encodeRoundStats(
        playerStats: Map<Long, Int>,
        guestStats: Map<String, Int>,
        guestSnapshot: List<GuestParticipant> = emptyList(),
        topScorerGuest: WeeklyGuestHighlight? = null,
        topAssistGuest: WeeklyGuestHighlight? = null,
        mvpGuest: WeeklyGuestHighlight? = null
    ): JSONObject {
        val obj = encodeIntMap(playerStats)
        guestStats.forEach { (guestId, value) ->
            if (guestId.isNotBlank() && value > 0) {
                obj.put("G:$guestId", value)
            }
        }
        if (guestSnapshot.isNotEmpty()) {
            obj.put(KEY_GUESTS_META, encodeGuests(guestSnapshot))
        }
        topScorerGuest?.let { obj.put(KEY_HL_SCORER, encodeGuestHighlight(it)) }
        topAssistGuest?.let { obj.put(KEY_HL_ASSIST, encodeGuestHighlight(it)) }
        mvpGuest?.let { obj.put(KEY_HL_MVP, encodeGuestHighlight(it)) }
        return obj
    }

    fun decodeGuestHighlight(obj: JSONObject?): WeeklyGuestHighlight? {
        if (obj == null) return null
        val id = obj.optString("guestId")
        val name = obj.optString("name")
        if (id.isBlank() || name.isBlank()) return null
        return WeeklyGuestHighlight(
            guestId = id,
            name = name,
            stars = obj.optDouble("stars", 3.0).toFloat(),
            goalsInRound = obj.optInt("goalsInRound", 0),
            assistsInRound = obj.optInt("assistsInRound", 0)
        )
    }

    fun encodeGuestHighlight(highlight: WeeklyGuestHighlight): JSONObject = JSONObject().apply {
        put("guestId", highlight.guestId)
        put("name", highlight.name)
        put("stars", highlight.stars.toDouble())
        put("goalsInRound", highlight.goalsInRound)
        put("assistsInRound", highlight.assistsInRound)
    }

    fun decodeGuests(arr: JSONArray?): List<GuestParticipant> {
        if (arr == null) return emptyList()
        return List(arr.length()) { idx ->
            val obj = arr.optJSONObject(idx) ?: return@List null
            GuestParticipant(
                id = obj.optString("id"),
                name = obj.optString("name"),
                stars = obj.optDouble("stars", 3.0).toFloat()
            )
        }.filterNotNull()
    }

    fun encodeGuests(guests: List<GuestParticipant>): JSONArray {
        val arr = JSONArray()
        guests.forEach { guest ->
            arr.put(
                JSONObject().apply {
                    put("id", guest.id)
                    put("name", guest.name)
                    put("stars", guest.stars.toDouble())
                }
            )
        }
        return arr
    }

    fun decodeStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
    }

    fun encodeStringList(items: List<String>): JSONArray {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr
    }

    fun decodeTeams(arr: JSONArray?): List<MatchTeam> {
        if (arr == null) return emptyList()
        return List(arr.length()) { idx ->
            val obj = arr.optJSONObject(idx) ?: return@List null
            val membersArr = obj.optJSONArray("memberKeys") ?: JSONArray()
            val members = List(membersArr.length()) { mIdx -> membersArr.optString(mIdx) }
                .filter { it.isNotBlank() }
            MatchTeam(
                id = obj.optString("id"),
                name = obj.optString("name"),
                memberKeys = members,
                wins = obj.optInt("wins", 0),
                draws = obj.optInt("draws", 0),
                losses = obj.optInt("losses", 0)
            )
        }.filterNotNull()
    }

    fun encodeTeams(teams: List<MatchTeam>): JSONArray {
        val arr = JSONArray()
        teams.forEach { team ->
            val membersArr = JSONArray().apply {
                team.memberKeys.forEach { put(it) }
            }
            arr.put(
                JSONObject().apply {
                    put("id", team.id)
                    put("name", team.name)
                    put("memberKeys", membersArr)
                    put("wins", team.wins)
                    put("draws", team.draws)
                    put("losses", team.losses)
                }
            )
        }
        return arr
    }
}
