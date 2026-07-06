package com.dd.deliveryscout.ai

import com.dd.deliveryscout.domain.OrderData
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Fase 5: extractor con IA — OPCIONAL y de último recurso.
 * Solo se llama cuando el parser local no logró extraer pago + millas
 * Y el usuario activó "aiEnabled" en la configuración.
 *
 * Implementación de referencia contra la API de Anthropic (Haiku es barato).
 * Puedes cambiar el endpoint por DeepSeek/OpenRouter con el mismo patrón.
 * La API key se guarda en local.properties / BuildConfig, NUNCA en el código.
 */
object AiClassifier {

    private const val API_URL = "https://api.anthropic.com/v1/messages"
    private const val MODEL = "claude-haiku-4-5-20251001"
    private var apiKey: String = "" // inyectar desde BuildConfig.AI_API_KEY

    fun configure(key: String) { apiKey = key }

    fun tryExtract(rawText: String): OrderData? {
        if (apiKey.isBlank()) return null
        return runCatching {
            val prompt = """
                Extrae del siguiente texto de un pedido de delivery estos campos y responde
                SOLO con JSON: {"pay": number|null, "miles": number|null, "restaurant": string|null}
                Texto: ${rawText.take(800)}
            """.trimIndent()

            val body = JSONObject()
                .put("model", MODEL)
                .put("max_tokens", 200)
                .put("messages", org.json.JSONArray().put(
                    JSONObject().put("role", "user").put("content", prompt)
                )).toString()

            val conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000; readTimeout = 8000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-api-key", apiKey)
                setRequestProperty("anthropic-version", "2023-06-01")
                doOutput = true
            }
            conn.outputStream.use { it.write(body.toByteArray()) }
            val response = conn.inputStream.bufferedReader().readText()

            val content = JSONObject(response).getJSONArray("content")
                .getJSONObject(0).getString("text")
                .replace("```json", "").replace("```", "").trim()
            val json = JSONObject(content)

            OrderData(
                pay = json.optDouble("pay").takeIf { !it.isNaN() },
                miles = json.optDouble("miles").takeIf { !it.isNaN() },
                restaurant = json.optString("restaurant").takeIf { it.isNotBlank() && it != "null" },
                rawText = rawText,
                source = OrderData.Source.OCR
            )
        }.getOrNull()
    }
}
