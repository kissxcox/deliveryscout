package com.dd.deliveryscout.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.dd.deliveryscout.domain.Evaluation
import com.dd.deliveryscout.domain.OrderData
import com.dd.deliveryscout.domain.Verdict

/**
 * Fase 6: burbuja flotante con la recomendación.
 * Solo INFORMA — nunca toca la app de delivery ni acepta pedidos.
 */
class OverlayService : Service() {

    companion object {
        private const val EXTRA_VERDICT = "verdict"
        private const val EXTRA_DETAIL = "detail"
        private const val AUTO_DISMISS_MS = 12_000L

        fun show(context: Context, eval: Evaluation, order: OrderData) {
            if (!Settings.canDrawOverlays(context)) {
                // Sin permiso de overlay: caemos a un Toast como plan B
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, "${eval.verdict}: ${eval.reasons.firstOrNull()}", Toast.LENGTH_LONG).show()
                }
                return
            }
            val detail = buildString {
                order.pay?.let { append("$%.2f".format(it)) }
                order.miles?.let { append("  ·  %.1f mi".format(it)) }
                eval.perMile?.let { append("  ·  $%.2f/mi".format(it)) }
                if (order.multiStop) append("  ·  MULTI-PARADA")
                append("\n")
                append(eval.reasons.joinToString("\n"))
            }
            context.startService(Intent(context, OverlayService::class.java).apply {
                putExtra(EXTRA_VERDICT, eval.verdict.name)
                putExtra(EXTRA_DETAIL, detail)
            })
        }
    }

    private var overlayView: View? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val verdict = Verdict.valueOf(intent?.getStringExtra(EXTRA_VERDICT) ?: "DUDOSO")
        val detail = intent?.getStringExtra(EXTRA_DETAIL).orEmpty()
        showBubble(verdict, detail)
        return START_NOT_STICKY
    }

    private fun showBubble(verdict: Verdict, detail: String) {
        removeBubble()
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val (label, bg) = when (verdict) {
            Verdict.BUENO -> "✅ BUENO: conviene" to Color.parseColor("#1B5E20")
            Verdict.MALO -> "❌ MALO: no conviene" to Color.parseColor("#B71C1C")
            Verdict.DUDOSO -> "⚠️ DUDOSO: revisar manualmente" to Color.parseColor("#E65100")
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(40, 28, 40, 28)
            addView(TextView(context).apply {
                text = label; setTextColor(Color.WHITE); textSize = 18f
            })
            addView(TextView(context).apply {
                text = detail; setTextColor(Color.parseColor("#EEEEEE")); textSize = 13f
            })
            setOnClickListener { removeBubble() } // tocar para cerrar
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, // NO bloquea la app de abajo
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP; y = 120 }

        wm.addView(layout, params)
        overlayView = layout
        handler.postDelayed({ removeBubble() }, AUTO_DISMISS_MS)
    }

    private fun removeBubble() {
        overlayView?.let {
            runCatching { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        }
        overlayView = null
    }

    override fun onDestroy() { removeBubble(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
