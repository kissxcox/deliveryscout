package com.dd.deliveryscout.ocr

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.dd.deliveryscout.domain.OrderData
import com.dd.deliveryscout.domain.OrderPipeline
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.*

/**
 * Fase 3: módulo OCR preparado para leer texto de la pantalla.
 *
 * Flujo:
 *  1. MainActivity pide permiso de captura con MediaProjectionManager
 *     (diálogo oficial del sistema; el usuario SIEMPRE lo autoriza).
 *  2. Este foreground service crea un VirtualDisplay + ImageReader.
 *  3. Cada CAPTURE_INTERVAL_MS toma un frame, lo pasa por ML Kit
 *     (OCR on-device, sin internet) y envía el texto al pipeline.
 *
 * MVP: captura periódica manual (el usuario la activa cuando trabaja).
 */
class ScreenOcrService : Service() {

    companion object {
        const val EXTRA_RESULT_CODE = "resultCode"
        const val EXTRA_RESULT_DATA = "resultData"
        private const val CAPTURE_INTERVAL_MS = 3_000L
        private const val CHANNEL_ID = "ocr_channel"

        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, ScreenOcrService::class.java).apply {
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                context.startForegroundService(intent)
            else context.startService(intent)
        }

        fun stop(context: Context) =
            context.stopService(Intent(context, ScreenOcrService::class.java))
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var projection: MediaProjection? = null
    private var imageReader: ImageReader? = null
    private var lastOcrText: String = ""
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundWithNotification()

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: return START_NOT_STICKY
        @Suppress("DEPRECATION")
        val data = intent.getParcelableExtra<Intent>(EXTRA_RESULT_DATA) ?: return START_NOT_STICKY

        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mpm.getMediaProjection(resultCode, data)
        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { stopSelf() }
        }, null)

        setupCapture()
        return START_STICKY
    }

    private fun setupCapture() {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels

        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        projection?.createVirtualDisplay(
            "DeliveryScoutOCR", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader!!.surface, null, null
        )

        scope.launch {
            while (isActive) {
                delay(CAPTURE_INTERVAL_MS)
                captureAndRecognize()
            }
        }
    }

    private suspend fun captureAndRecognize() {
        val image = imageReader?.acquireLatestImage() ?: return
        val bitmap: Bitmap = try {
            val plane = image.planes[0]
            val rowPadding = plane.rowStride - plane.pixelStride * image.width
            Bitmap.createBitmap(
                image.width + rowPadding / plane.pixelStride,
                image.height, Bitmap.Config.ARGB_8888
            ).apply { copyPixelsFromBuffer(plane.buffer) }
        } finally { image.close() }

        val input = InputImage.fromBitmap(bitmap, 0)
        val text = runCatching {
            kotlinx.coroutines.suspendCancellableCoroutine<String> { cont ->
                recognizer.process(input)
                    .addOnSuccessListener { cont.resume(it.text) {} }
                    .addOnFailureListener { cont.resume("") {} }
            }
        }.getOrDefault("")
        bitmap.recycle()

        // Solo procesar si parece un pedido y cambió respecto al frame anterior
        if (text.length > 20 && text != lastOcrText && text.contains('$')) {
            lastOcrText = text
            OrderPipeline.process(applicationContext, text, OrderData.Source.OCR)
        }
    }

    private fun startForegroundWithNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Lectura de pantalla",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("DeliveryScout activo")
            .setContentText("Leyendo pantalla para evaluar pedidos (toca para detener)")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            startForeground(1, notif, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(1, notif)
    }

    override fun onDestroy() {
        scope.cancel()
        imageReader?.close()
        projection?.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
