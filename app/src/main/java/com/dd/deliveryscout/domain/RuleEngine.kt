package com.dd.deliveryscout.domain

import com.dd.deliveryscout.data.Rules

/**
 * Algoritmo de decisión (punto 6 del pedido).
 *
 * Orden de evaluación:
 *   1. Sin datos mínimos (pago o millas) -> DUDOSO
 *   2. Reglas de rechazo (zona prohibida, exceso de millas, lista negra) -> MALO
 *   3. Reglas de aceptación (pago mínimo O tarifa por milla) -> BUENO
 *   4. Nada aplica -> MALO (no cumple ningún criterio de rentabilidad)
 */
object RuleEngine {

    fun evaluate(order: OrderData, rules: Rules): Evaluation {
        val reasons = mutableListOf<String>()

        // ---- 1. Información incompleta => DUDOSO ----
        if (!order.hasCoreData) {
            if (order.pay == null) reasons += "No se detectó el pago"
            if (order.miles == null) reasons += "No se detectó la distancia"
            return Evaluation(Verdict.DUDOSO, reasons)
        }
        val pay = order.pay!!
        val miles = order.miles!!
        val perMile = if (miles > 0) pay / miles else null

        // ---- 2. Rechazos duros => MALO ----
        val textLower = order.rawText.lowercase()
        rules.bannedZones.firstOrNull { textLower.contains(it.lowercase()) }?.let {
            reasons += "Zona prohibida: $it"
        }
        if (miles > rules.maxMiles) {
            reasons += "Demasiadas millas: %.1f > %.0f".format(miles, rules.maxMiles)
        }
        val bannedStore = order.restaurant?.let { r ->
            rules.blacklistedStores.firstOrNull { r.contains(it, ignoreCase = true) }
        } ?: rules.blacklistedStores.firstOrNull { it.isNotBlank() && textLower.contains(it.lowercase()) }
        if (bannedStore != null) reasons += "Restaurante en lista negra: $bannedStore"

        if (reasons.isNotEmpty()) return Evaluation(Verdict.MALO, reasons, perMile)

        // ---- 3. Aceptación => BUENO ----
        if (pay >= rules.minPay) {
            reasons += "Paga $%.2f (mínimo $%.2f)".format(pay, rules.minPay)
            return Evaluation(Verdict.BUENO, reasons, perMile)
        }
        if (perMile != null && perMile >= rules.minPerMile) {
            reasons += "Tarifa $%.2f/milla (mínimo $%.2f/mi)".format(perMile, rules.minPerMile)
            return Evaluation(Verdict.BUENO, reasons, perMile)
        }

        // ---- 4. No cumple criterios ----
        reasons += "Paga $%.2f y $%.2f/mi: por debajo de tus mínimos".format(pay, perMile ?: 0.0)
        return Evaluation(Verdict.MALO, reasons, perMile)
    }
}
