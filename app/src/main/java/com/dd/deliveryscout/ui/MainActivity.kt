package com.dd.deliveryscout.ui

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.*
import com.dd.deliveryscout.ocr.ScreenOcrService
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val projectionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                ScreenOcrService.start(this, result.resultCode, result.data!!)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val nav = rememberNavController()
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = false, onClick = { nav.navigate("rules") },
                                icon = {}, label = { Text("Reglas") })
                            NavigationBarItem(
                                selected = false, onClick = { nav.navigate("history") },
                                icon = {}, label = { Text("Historial") })
                            NavigationBarItem(
                                selected = false, onClick = { nav.navigate("home") },
                                icon = {}, label = { Text("Inicio") })
                        }
                    }
                ) { padding ->
                    NavHost(nav, startDestination = "home", Modifier.padding(padding)) {
                        composable("home") { HomeScreen(
                            onStartOcr = { requestScreenCapture() },
                            onStopOcr = { ScreenOcrService.stop(this@MainActivity) }
                        ) }
                        composable("rules") { RulesScreen() }
                        composable("history") { HistoryScreen() }
                    }
                }
            }
        }
    }

    private fun requestScreenCapture() {
        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projectionLauncher.launch(mpm.createScreenCaptureIntent())
    }
}

@Composable
fun HomeScreen(onStartOcr: () -> Unit, onStopOcr: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.padding(20.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("DeliveryScout MVP", style = MaterialTheme.typography.headlineMedium)
        Text("Evalúa pedidos y solo recomienda: nunca acepta nada por ti.")

        HorizontalDivider()
        Text("Permisos necesarios", style = MaterialTheme.typography.titleMedium)

        Button(onClick = {
            ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }, Modifier.fillMaxWidth()) { Text("1. Activar acceso a notificaciones") }

        Button(onClick = {
            ctx.startActivity(Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${ctx.packageName}")
            ))
        }, Modifier.fillMaxWidth()) { Text("2. Permitir overlay flotante") }

        HorizontalDivider()
        Text("OCR de pantalla (Fase 3)", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onStartOcr) { Text("Iniciar OCR") }
            OutlinedButton(onClick = onStopOcr) { Text("Detener") }
        }

        HorizontalDivider()
        TestOrderCard()
    }
}

/** Modo de prueba: pega texto de un pedido y evalúa sin necesitar la app real. */
@Composable
fun TestOrderCard() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var text by remember { mutableStateOf("McDonald's\n$21.50 · 6.2 mi · 25 min\nSilver Spring, MD") }
    Card {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Probar con texto manual", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(value = text, onValueChange = { text = it },
                Modifier.fillMaxWidth(), minLines = 3)
            Button(onClick = {
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
                    com.dd.deliveryscout.domain.OrderPipeline.process(
                        ctx.applicationContext, text,
                        com.dd.deliveryscout.domain.OrderData.Source.MANUAL
                    )
                }
            }) { Text("Evaluar pedido de prueba") }
        }
    }
}
