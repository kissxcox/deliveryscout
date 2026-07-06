package com.dd.deliveryscout.domain

/**
 * Datos extraídos de un pedido. Todos los campos son opcionales porque
 * las notificaciones/pantallas no siempre muestran todo.
 */
data class OrderData(
    val pay: Double? = null,          // pago ofrecido en USD
    val miles: Double? = null,        // distancia total
    val minutes: Int? = null,         // tiempo estimado
    val restaurant: String? = null,   // tienda/restaurante
    val zone: String? = null,         // zona o dirección aproximada
    val multiStop: Boolean = false,   // pedido con múltiples paradas
    val rawText: String,              // texto original (para historial/depuración)
    val source: Source
) {
    enum class Source { NOTIFICATION, OCR, MANUAL }

    /** ¿Tenemos lo mínimo para evaluar con confianza? */
    val hasCoreData: Boolean get() = pay != null && miles != null
}

enum class Verdict { BUENO, MALO, DUDOSO }

data class Evaluation(
    val verdict: Verdict,
    val reasons: List<String>,
    val perMile: Double? = null
)
