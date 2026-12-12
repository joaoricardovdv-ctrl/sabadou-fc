package com.example

import com.example.data.remote.SupabaseClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class SupabaseLiveIntegrationTest {

    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val apiKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun Request.Builder.authHeaders(prefer: String? = null): Request.Builder {
        header("apikey", apiKey)
        header("Authorization", "Bearer $apiKey")
        if (prefer != null) header("Prefer", prefer)
        return this
    }

    private fun assertJsonArrayWithColumnsIfNonEmpty(tableName: String, body: String, columns: List<String>) {
        val trimmed = body.trim()
        assertTrue("$tableName must return JSON array, got: $trimmed", trimmed.startsWith("["))
        if (trimmed != "[]") {
            columns.forEach { col ->
                assertTrue("Missing column $col in $tableName", trimmed.contains(col))
            }
        }
    }

    @Test
    fun `all 5 pelada tables respond HTTP 200 with expected columns`() {
        // 1. pelada_jogadores
        val playersBody = getOk("$baseUrl/rest/v1/${SupabaseClient.TABLE_JOGADORES}?select=*&order=id.asc")
        assertJsonArrayWithColumnsIfNonEmpty(
            SupabaseClient.TABLE_JOGADORES,
            playersBody,
            listOf(
                "\"id\"", "\"nome\"", "\"estrelas\"", "\"gols\"", "\"assistencias\"",
                "\"vitorias\"", "\"empates\"", "\"derrotas\"", "\"email_vinculado\"", "\"foto_url\""
            )
        )

        // 2. pelada_destaques
        val highlightsBody = getOk("$baseUrl/rest/v1/${SupabaseClient.TABLE_DESTAQUES}?id=eq.1&select=*")
        assertJsonArrayWithColumnsIfNonEmpty(
            SupabaseClient.TABLE_DESTAQUES,
            highlightsBody,
            listOf(
                "\"rodada_label\"", "\"foto_time_url\"", "\"artilheiro_id\"",
                "\"foto_artilheiro_url\"", "\"assistencia_id\"", "\"foto_assistencia_url\"",
                "\"craque_id\"", "\"foto_craque_url\""
            )
        )

        // 3. pelada_sorteios
        val drawBody = getOk("$baseUrl/rest/v1/${SupabaseClient.TABLE_SORTEIOS}?id=eq.1&select=*")
        assertJsonArrayWithColumnsIfNonEmpty(
            SupabaseClient.TABLE_SORTEIOS,
            drawBody,
            listOf(
                "\"etapa\"", "\"pergunta_enquete\"", "\"texto_sim\"", "\"texto_nao\"",
                "\"votos_json\"", "\"convidados_json\"", "\"times_json\"", "\"reservas_json\""
            )
        )

        // 4. pelada_sumulas
        val summaryBody = getOk("$baseUrl/rest/v1/${SupabaseClient.TABLE_SUMULAS}?id=eq.1&select=*")
        assertJsonArrayWithColumnsIfNonEmpty(
            SupabaseClient.TABLE_SUMULAS,
            summaryBody,
            listOf(
                "\"sorteio_id\"", "\"rodada_label\"", "\"times_placares_json\"",
                "\"gols_jogadores_json\"", "\"assistencias_jogadores_json\"", "\"finalizada\""
            )
        )

        // 5. pelada_config
        val configBody = getOk("$baseUrl/rest/v1/${SupabaseClient.TABLE_CONFIG}?id=eq.1&select=*")
        assertJsonArrayWithColumnsIfNonEmpty(
            SupabaseClient.TABLE_CONFIG,
            configBody,
            listOf("\"nome_clube\"", "\"escudo_url\"", "\"senha_diretoria\"")
        )
    }

    @Test
    fun `mensalidade config table and player dues columns respond HTTP 200`() {
        val playersBody = getOk("$baseUrl/rest/v1/${SupabaseClient.TABLE_JOGADORES}?select=*&limit=1")
        listOf("\"pago_ate_mes\"", "\"tipo_plano\"", "\"badge_devedor\"", "\"whatsapp\"").forEach { col ->
            assertTrue("Missing dues column $col in pelada_jogadores", playersBody.contains(col))
        }

        val mensalidadeBody = getOk("$baseUrl/rest/v1/${SupabaseClient.TABLE_MENSALIDADE_CONFIG}?id=eq.1&select=*")
        listOf("\"titulo\"", "\"descricao\"", "\"chave_pix\"", "\"mensagem_cobranca\"").forEach { col ->
            assertTrue("Missing column $col in pelada_mensalidade_config", mensalidadeBody.contains(col))
        }
    }

    @Test
    fun `supabase pelada_jogadores CRUD roundtrip works and cleans up cleanly`() {
        val jsonType = "application/json; charset=utf-8".toMediaType()
        val probeName = "__QA_PROBE_${System.currentTimeMillis()}__"
        var createdId: Long? = null
        try {
            // CREATE
            val createJson = """{"nome":"$probeName","estrelas":4.5,"gols":2,"assistencias":1}"""
            val createReq = Request.Builder()
                .url("$baseUrl/rest/v1/${SupabaseClient.TABLE_JOGADORES}")
                .post(createJson.toRequestBody(jsonType))
                .authHeaders("return=representation")
                .build()
            val createdBody = client.newCall(createReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                assertTrue("POST failed: HTTP ${resp.code} $body", resp.isSuccessful)
                body
            }
            createdId = Regex("\"id\"\\s*:\\s*(\\d+)").find(createdBody)?.groupValues?.get(1)?.toLongOrNull()
            assertNotNull("Failed to extract created ID from: $createdBody", createdId)

            // PATCH
            val patchReq = Request.Builder()
                .url("$baseUrl/rest/v1/${SupabaseClient.TABLE_JOGADORES}?id=eq.$createdId")
                .patch("""{"gols":5,"assistencias":3}""".toRequestBody(jsonType))
                .authHeaders("return=representation")
                .build()
            val patchedBody = client.newCall(patchReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                assertTrue("PATCH failed: HTTP ${resp.code} $body", resp.isSuccessful)
                body
            }
            assertTrue("Patched goals=5 expected in $patchedBody", patchedBody.contains("\"gols\":5"))
            assertTrue("Patched assists=3 expected in $patchedBody", patchedBody.contains("\"assistencias\":3"))
        } finally {
            // DELETE cleanup
            if (createdId != null) {
                val deleteReq = Request.Builder()
                    .url("$baseUrl/rest/v1/${SupabaseClient.TABLE_JOGADORES}?id=eq.$createdId")
                    .delete()
                    .authHeaders("return=minimal")
                    .build()
                client.newCall(deleteReq).execute().use { resp ->
                    assertTrue("Cleanup DELETE failed: HTTP ${resp.code}", resp.isSuccessful)
                }
            }
        }
    }

    @Test
    fun `supabase storage bucket pelada-imagens upload public read and delete work`() {
        val tinyBytes = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(),
            0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01,
            0x01, 0x01, 0x00, 0x48, 0x00, 0x48, 0x00, 0x00,
            0xFF.toByte(), 0xD9.toByte()
        )
        val objectPath = "qa_probes/probe_${System.currentTimeMillis()}.jpg"
        try {
            val uploadReq = Request.Builder()
                .url("$baseUrl/storage/v1/object/${SupabaseClient.STORAGE_BUCKET}/$objectPath")
                .post(tinyBytes.toRequestBody("image/jpeg".toMediaType()))
                .authHeaders()
                .header("x-upsert", "true")
                .build()
            client.newCall(uploadReq).execute().use { resp ->
                assertTrue("Storage upload failed: HTTP ${resp.code} ${resp.body?.string()}", resp.isSuccessful)
            }

            val publicUrl = "$baseUrl/storage/v1/object/public/${SupabaseClient.STORAGE_BUCKET}/$objectPath"
            val readReq = Request.Builder().url(publicUrl).get().build()
            client.newCall(readReq).execute().use { resp ->
                assertEquals("Public storage read failed", 200, resp.code)
                assertEquals(tinyBytes.size, resp.body?.bytes()?.size)
            }
        } finally {
            val delReq = Request.Builder()
                .url("$baseUrl/storage/v1/object/${SupabaseClient.STORAGE_BUCKET}/$objectPath")
                .delete()
                .authHeaders()
                .build()
            client.newCall(delReq).execute().close()
        }
    }

    private fun getOk(url: String): String {
        val req = Request.Builder().url(url).get().authHeaders().build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            assertEquals("GET $url failed: $body", 200, resp.code)
            return body
        }
    }
}
