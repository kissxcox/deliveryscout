package com.dd.deliveryscout.domain

import android.content.Context
import com.dd.deliveryscout.ai.AiClassifier
import com.dd.deliveryscout.data.RulesRepository
import com.dd.deliveryscout.data.db.OrderDatabase
import com.dd.deliveryscout.data.db.OrderEntity
import com.dd.deliveryscout.service.OverlayService
import kotlinx.coroutines.flow.first

/**
 * Orquestador central: texto crudo -> parse -> (IA opcional) -> reglas
 * -> overlay + historial. Lo llaman tanto el NotificationListener como el OCR.
 */
object OrderPipeline {

    suspend fun process(context: Context, rawText: String, source: OrderData.Source) {
        val rules = RulesRepository(context).rules.first()

        // Fase 4: parsing local primero, siempre
        var order = OrderParser.parse(rawText, source)

        // Fase 5: IA SOLO si el texto es ambiguo y el usuario la activó
        if (!order.hasCoreData && rules.aiEnabled) {
            AiClassifier.tryExtract(rawText)?.let { aiOrder ->
                order = order.copy(
                    pay = order.pay ?: aiOrder.pay,
                    miles = order.miles ?: aiOrder.miles,
                    restaurant = order.restaurant ?: aiOrder.restaurant
                )
            }
        }

        val eval = RuleEngine.evaluate(order, rules)

        // Fase 7: guardar historial
        OrderDatabase.get(context).orderDao().insert(
            OrderEntity(
                pay = order.pay, miles = order.miles, minutes = order.minutes,
                restaurant = order.restaurant, multiStop = order.multiStop,
                verdict = eval.verdict.name,
                reasons = eval.reasons.joinToString(" · "),
                source = source.name, rawText = rawText.take(500)
            )
        )

        // Fase 6: mostrar overlay (solo recomienda, NUNCA acepta)
        OverlayService.show(context, eval, order)
    }
}
