package com.dd.deliveryscout.domain

/**
 * Fase 4: parsing 100% local con expresiones regulares.
 * Diseñado para texto típico de notificaciones/pantallas de apps de delivery
 * en inglés y español. Ajusta los patrones a la app concreta que uses.
 */
object OrderParser {

    // "$18.50", "$7"
    private val payRegex = Regex("""\$\s?(\d{1,3}(?:\.\d{1,2})?)""")

    // "12.3 mi", "4 miles", "8.1 millas", "3.2 km"
    private val milesRegex = Regex(
        """(\d{1,3}(?:\.\d{1,2})?)\s?(mi(?:les?)?|millas?|km)\b""",
        RegexOption.IGNORE_CASE
    )

    // "25 min"
    private val minutesRegex = Regex("""(\d{1,3})\s?min""", RegexOption.IGNORE_CASE)

    // Indicadores de pedidos apilados / múltiples paradas
    private val multiStopRegex = Regex(
        """(\b2 (orders|pedidos)\b|stacked|batched|\+1 (order|pedido)|(\d)\s?(stops|paradas)|multiple stops)""",
        RegexOption.IGNORE_CASE
    )

    fun parse(text: String, source: OrderData.Source): OrderData {
        val pay = payRegex.findAll(text)
            .mapNotNull { it.groupValues[1].toDoubleOrNull() }
            .maxOrNull() // ante varios montos, el mayor suele ser el total ofrecido

        val milesMatch = milesRegex.find(text)
        val miles = milesMatch?.let {
            val value = it.groupValues[1].toDoubleOrNull()
            val unit = it.groupValues[2].lowercase()
            if (value != null && unit.startsWith("km")) value * 0.621371 else value
        }

        val minutes = minutesRegex.find(text)?.groupValues?.get(1)?.toIntOrNull()

        // Heurística simple para restaurante: primera línea corta sin números ni '$'
        val restaurant = text.lines()
            .map { it.trim() }
            .firstOrNull { it.length in 3..40 && !it.contains('$') && !it.any(Char::isDigit) }

        return OrderData(
            pay = pay,
            miles = miles,
            minutes = minutes,
            restaurant = restaurant,
            zone = null, // la zona se detecta contra la lista negra en RuleEngine
            multiStop = multiStopRegex.containsMatchIn(text),
            rawText = text,
            source = source
        )
    }
}
