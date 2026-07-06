package com.dd.deliveryscout.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.dd.deliveryscout.data.RulesRepository
import com.dd.deliveryscout.domain.OrderData
import com.dd.deliveryscout.domain.OrderPipeline
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

/**
 * Fase 2: lee notificaciones SOLO de las apps que el usuario eligió.
 * Usa la API oficial de Android (requiere que el usuario active el
 * acceso en Ajustes -> Acceso a notificaciones).
 */
class DeliveryNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var lastText: String? = null // evita procesar duplicados

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        scope.launch {
            val rules = RulesRepository(applicationContext).rules.first()
            if (sbn.packageName !in rules.watchedPackages) return@launch

            val extras = sbn.notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

            val fullText = listOf(title, if (bigText.length > text.length) bigText else text)
                .filter { it.isNotBlank() }
                .joinToString("\n")

            if (fullText.isBlank() || fullText == lastText) return@launch
            lastText = fullText

            OrderPipeline.process(applicationContext, fullText, OrderData.Source.NOTIFICATION)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
