package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.BuildConfig
import com.example.data.local.JsonCodecs
import com.example.data.model.ClubConfig
import com.example.data.model.ClubHighlights
import com.example.data.model.DrawStage
import com.example.data.model.DuesConfig
import com.example.data.model.MatchSummary
import com.example.data.model.Player
import com.example.data.model.WeeklyDrawState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

class SupabaseApiException(val code: Int, override val message: String) : IOException(message)

class SupabaseClient(private val context: Context) {

    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    companion object {
        const val TABLE_JOGADORES = "pelada_jogadores"
        const val TABLE_DESTAQUES = "pelada_destaques"
        const val TABLE_SORTEIOS = "pelada_sorteios"
        const val TABLE_SUMULAS = "pelada_sumulas"
        const val TABLE_CONFIG = "pelada_config"
        const val TABLE_MENSALIDADE_CONFIG = "pelada_mensalidade_config"
        const val STORAGE_BUCKET = "pelada-imagens"
    }

    private fun Request.Builder.withSupabaseHeaders(prefer: String? = null): Request.Builder {
        header("apikey", publishableKey)
        header("Authorization", "Bearer $publishableKey")
        if (prefer != null) {
            header("Prefer", prefer)
        }
        return this
    }

    private suspend fun executeString(request: Request): String = withContext(Dispatchers.IO) {
        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw SupabaseApiException(
                    code = response.code,
                    message = "Supabase HTTP ${response.code}: $bodyStr"
                )
            }
            bodyStr
        }
    }

    // --- JOGADORES ---

    suspend fun fetchPlayers(): List<Player> {
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_JOGADORES?select=*&order=nome.asc")
            .get()
            .withSupabaseHeaders()
            .build()
        val arr = JSONArray(executeString(req))
        return List(arr.length()) { idx -> parsePlayer(arr.getJSONObject(idx)) }
    }

    suspend fun insertPlayersBatch(players: List<Player>): List<Player> {
        val arr = JSONArray().apply {
            players.forEach { p ->
                put(
                    JSONObject().apply {
                        if (p.id > 0L) put("id", p.id)
                        put("nome", p.name)
                        put("estrelas", p.stars.toDouble())
                        put("email_vinculado", p.linkedEmail ?: JSONObject.NULL)
                        put("foto_url", p.photoUrl ?: JSONObject.NULL)
                        put("gols", p.goals)
                        put("assistencias", p.assists)
                        put("vitorias", p.wins)
                        put("empates", p.draws)
                        put("derrotas", p.losses)
                    }
                )
            }
        }
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_JOGADORES?on_conflict=id")
            .post(arr.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders("resolution=ignore-duplicates,return=representation")
            .build()
        val resArr = JSONArray(executeString(req))
        return List(resArr.length()) { idx -> parsePlayer(resArr.getJSONObject(idx)) }
    }

    suspend fun createPlayer(name: String, stars: Float, photoUrl: String?): Player {
        val payload = JSONObject().apply {
            put("nome", name.trim())
            put("estrelas", stars.toDouble())
            put("foto_url", photoUrl ?: JSONObject.NULL)
        }
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_JOGADORES")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders("return=representation")
            .build()
        val resArr = JSONArray(executeString(req))
        return parsePlayer(resArr.getJSONObject(0))
    }

    suspend fun patchPlayer(playerId: Long, fields: JSONObject) {
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_JOGADORES?id=eq.$playerId")
            .patch(fields.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders("return=minimal")
            .build()
        executeString(req)
    }

    // --- DESTAQUES ---

    suspend fun fetchHighlights(): ClubHighlights? {
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_DESTAQUES?id=eq.1&select=*")
            .get()
            .withSupabaseHeaders()
            .build()
        val arr = JSONArray(executeString(req))
        if (arr.length() == 0) return null
        return parseHighlights(arr.getJSONObject(0))
    }

    suspend fun upsertHighlights(highlights: ClubHighlights) {
        val payload = JSONObject().apply {
            put("id", 1)
            put("rodada_label", highlights.roundLabel)
            put("foto_time_url", highlights.teamOfTheWeekPhotoUrl ?: JSONObject.NULL)
            put("artilheiro_id", highlights.topScorerOfDayId ?: JSONObject.NULL)
            put("foto_artilheiro_url", highlights.topScorerPhotoUrl ?: JSONObject.NULL)
            put("assistencia_id", highlights.topAssistOfDayId ?: JSONObject.NULL)
            put("foto_assistencia_url", highlights.topAssistPhotoUrl ?: JSONObject.NULL)
            put("craque_id", highlights.mvpOfDayId ?: JSONObject.NULL)
            put("foto_craque_url", highlights.mvpPhotoUrl ?: JSONObject.NULL)
        }
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_DESTAQUES?on_conflict=id")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders("resolution=merge-duplicates,return=minimal")
            .build()
        executeString(req)
    }

    // --- SORTEIOS ---

    suspend fun fetchDrawState(): WeeklyDrawState? {
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_SORTEIOS?id=eq.1&select=*")
            .get()
            .withSupabaseHeaders()
            .build()
        val arr = JSONArray(executeString(req))
        if (arr.length() == 0) return null
        return parseDrawState(arr.getJSONObject(0))
    }

    suspend fun upsertDrawState(draw: WeeklyDrawState) {
        val payload = JSONObject().apply {
            put("id", 1)
            put("etapa", draw.stage.name)
            put("pergunta_enquete", draw.pollQuestion)
            put("texto_sim", draw.yesButtonText)
            put("texto_nao", draw.noButtonText)
            put("votos_json", JsonCodecs.encodeBoolMap(draw.votes))
            put("convidados_json", JsonCodecs.encodeGuests(draw.guests))
            put("times_json", JsonCodecs.encodeTeams(draw.teams))
            put("reservas_json", JsonCodecs.encodeStringList(draw.reserves))
        }
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_SORTEIOS?on_conflict=id")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders("resolution=merge-duplicates,return=minimal")
            .build()
        executeString(req)
    }

    // --- SÚMULAS ---

    suspend fun fetchMatchSummary(): MatchSummary? {
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_SUMULAS?id=eq.1&select=*")
            .get()
            .withSupabaseHeaders()
            .build()
        val arr = JSONArray(executeString(req))
        if (arr.length() == 0) return null
        return parseMatchSummary(arr.getJSONObject(0))
    }

    suspend fun upsertMatchSummary(summary: MatchSummary) {
        val payload = JSONObject().apply {
            put("id", summary.id)
            put("sorteio_id", summary.sorteioId)
            put("rodada_label", summary.roundLabel)
            put("times_placares_json", JsonCodecs.encodeTeams(summary.teams))
            put(
                "gols_jogadores_json",
                JsonCodecs.encodeRoundStats(
                    playerStats = summary.playerGoals,
                    guestStats = summary.guestGoals,
                    guestSnapshot = summary.guestSnapshot,
                    topScorerGuest = summary.topScorerGuest,
                    topAssistGuest = summary.topAssistGuest,
                    mvpGuest = summary.mvpGuest
                )
            )
            put(
                "assistencias_jogadores_json",
                JsonCodecs.encodeRoundStats(
                    playerStats = summary.playerAssists,
                    guestStats = summary.guestAssists
                )
            )
            put("finalizada", summary.finalized)
        }
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_SUMULAS?on_conflict=id")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders("resolution=merge-duplicates,return=minimal")
            .build()
        executeString(req)
    }

    // --- CONFIG ---

    suspend fun fetchClubConfig(): ClubConfig? {
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_CONFIG?id=eq.1&select=*")
            .get()
            .withSupabaseHeaders()
            .build()
        val arr = JSONArray(executeString(req))
        if (arr.length() == 0) return null
        return parseClubConfig(arr.getJSONObject(0))
    }

    suspend fun upsertClubConfig(config: ClubConfig) {
        val payload = JSONObject().apply {
            put("id", 1)
            put("nome_clube", config.clubName)
            put("escudo_url", config.customCrestUrl ?: JSONObject.NULL)
            put("senha_diretoria", config.masterPassword)
        }
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_CONFIG?on_conflict=id")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders("resolution=merge-duplicates,return=minimal")
            .build()
        executeString(req)
    }

    // --- MENSALIDADE CONFIG ---

    suspend fun fetchDuesConfig(): DuesConfig? {
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_MENSALIDADE_CONFIG?id=eq.1&select=*")
            .get()
            .withSupabaseHeaders()
            .build()
        val arr = JSONArray(executeString(req))
        if (arr.length() == 0) return null
        return parseDuesConfig(arr.getJSONObject(0))
    }

    suspend fun upsertDuesConfig(config: DuesConfig) {
        val payload = JSONObject().apply {
            put("id", 1)
            put("titulo", config.title)
            put("descricao", config.description)
            put("chave_pix", config.pixKey)
            put("mensagem_cobranca", config.billingMessageTemplate)
        }
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$TABLE_MENSALIDADE_CONFIG?on_conflict=id")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders("resolution=merge-duplicates,return=minimal")
            .build()
        executeString(req)
    }

    // --- STORAGE UPLOAD (bucket: pelada-imagens) ---

    suspend fun uploadImage(uri: Uri, folder: String, prefix: String): String = withContext(Dispatchers.IO) {
        val bytes = compressUriToJpeg(uri)
            ?: throw IOException("Não foi possível ler a imagem selecionada.")
        val objectPath = "$folder/${prefix}_${System.currentTimeMillis()}.jpg"
        val req = Request.Builder()
            .url("$baseUrl/storage/v1/object/$STORAGE_BUCKET/$objectPath")
            .post(bytes.toRequestBody("image/jpeg".toMediaType()))
            .withSupabaseHeaders()
            .header("x-upsert", "true")
            .build()
        executeString(req)
        "$baseUrl/storage/v1/object/public/$STORAGE_BUCKET/$objectPath"
    }

    private fun compressUriToJpeg(uri: Uri): ByteArray? {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 1280) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return rawBytes

        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            bitmap.recycle()
            out.toByteArray()
        }
    }

    // --- JSON PARSERS ---

    private fun JSONObject.optNullableString(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (isNull(key)) null else optLong(key).takeIf { it > 0L }

    private fun parsePlayer(obj: JSONObject): Player = Player(
        id = obj.getLong("id"),
        name = obj.optString("nome"),
        stars = obj.optDouble("estrelas", 3.5).toFloat(),
        linkedEmail = obj.optNullableString("email_vinculado"),
        photoUrl = obj.optNullableString("foto_url"),
        goals = obj.optInt("gols", 0),
        assists = obj.optInt("assistencias", 0),
        wins = obj.optInt("vitorias", 0),
        draws = obj.optInt("empates", 0),
        losses = obj.optInt("derrotas", 0),
        paidUntilMonth = obj.optNullableString("pago_ate_mes"),
        planType = obj.optNullableString("tipo_plano") ?: "MENSAL",
        debtorBadge = obj.optNullableString("badge_devedor"),
        whatsapp = obj.optNullableString("whatsapp")
    )

    private fun parseHighlights(obj: JSONObject): ClubHighlights = ClubHighlights(
        id = obj.optInt("id", 1),
        roundLabel = obj.optString("rodada_label", "Rodada #18 • Sábado"),
        teamOfTheWeekPhotoUrl = obj.optNullableString("foto_time_url"),
        topScorerOfDayId = obj.optNullableLong("artilheiro_id"),
        topScorerPhotoUrl = obj.optNullableString("foto_artilheiro_url"),
        topAssistOfDayId = obj.optNullableLong("assistencia_id"),
        topAssistPhotoUrl = obj.optNullableString("foto_assistencia_url"),
        mvpOfDayId = obj.optNullableLong("craque_id"),
        mvpPhotoUrl = obj.optNullableString("foto_craque_url")
    )

    private fun parseDrawState(obj: JSONObject): WeeklyDrawState {
        val etapaRaw = obj.optString("etapa", DrawStage.AWAITING_RELEASE.name)
        val stage = runCatching { DrawStage.valueOf(etapaRaw) }
            .getOrDefault(DrawStage.AWAITING_RELEASE)
        return WeeklyDrawState(
            id = obj.optInt("id", 1),
            stage = stage,
            pollQuestion = obj.optString("pergunta_enquete", "Sabadou às 16h — Quem vai?"),
            yesButtonText = obj.optString("texto_sim", "Sim"),
            noButtonText = obj.optString("texto_nao", "Não"),
            votes = JsonCodecs.decodeBoolMap(obj.optJSONObject("votos_json")),
            guests = JsonCodecs.decodeGuests(obj.optJSONArray("convidados_json")),
            teams = JsonCodecs.decodeTeams(obj.optJSONArray("times_json")),
            reserves = JsonCodecs.decodeStringList(obj.optJSONArray("reservas_json"))
        )
    }

    private fun parseMatchSummary(obj: JSONObject): MatchSummary {
        val goalsJson = obj.optJSONObject("gols_jogadores_json")
        val assistsJson = obj.optJSONObject("assistencias_jogadores_json")
        return MatchSummary(
            id = obj.optLong("id", 1L),
            sorteioId = obj.optInt("sorteio_id", 1),
            roundLabel = obj.optString("rodada_label", "Rodada #18 • Sábado"),
            teams = JsonCodecs.decodeTeams(obj.optJSONArray("times_placares_json")),
            playerGoals = JsonCodecs.decodeIntMap(goalsJson),
            playerAssists = JsonCodecs.decodeIntMap(assistsJson),
            guestGoals = JsonCodecs.decodeGuestIntMap(goalsJson),
            guestAssists = JsonCodecs.decodeGuestIntMap(assistsJson),
            guestSnapshot = JsonCodecs.decodeGuests(goalsJson?.optJSONArray(JsonCodecs.KEY_GUESTS_META)),
            topScorerGuest = JsonCodecs.decodeGuestHighlight(goalsJson?.optJSONObject(JsonCodecs.KEY_HL_SCORER)),
            topAssistGuest = JsonCodecs.decodeGuestHighlight(goalsJson?.optJSONObject(JsonCodecs.KEY_HL_ASSIST)),
            mvpGuest = JsonCodecs.decodeGuestHighlight(goalsJson?.optJSONObject(JsonCodecs.KEY_HL_MVP)),
            finalized = obj.optBoolean("finalizada", false)
        )
    }

    private fun parseClubConfig(obj: JSONObject): ClubConfig = ClubConfig(
        id = obj.optInt("id", 1),
        clubName = obj.optString("nome_clube", "Sabadou Football Club"),
        customCrestUrl = obj.optNullableString("escudo_url"),
        masterPassword = obj.optString("senha_diretoria", "123456")
    )

    private fun parseDuesConfig(obj: JSONObject): DuesConfig = DuesConfig(
        id = obj.optInt("id", 1),
        title = obj.optString("titulo", "MENSALIDADE SABADOU FC"),
        description = obj.optString(
            "descricao",
            "Valor: R$ 40,00 | Vencimento até dia 10 de cada mês. Envie o comprovante após o pagamento."
        ),
        pixKey = obj.optString("chave_pix", "pix@sabadoufc.com.br"),
        billingMessageTemplate = obj.optString(
            "mensagem_cobranca",
            "Fala {nome}! Passando para lembrar que a mensalidade de {mes} do Sabadou FC está em aberto. Chave Pix: {pix}"
        )
    )
}
