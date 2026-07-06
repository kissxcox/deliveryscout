package com.dd.deliveryscout.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dd.deliveryscout.data.db.OrderDatabase
import java.text.SimpleDateFormat
import java.util.*

/** Punto 8: historial local + estadísticas (Fase 7). */
@Composable
fun HistoryScreen() {
    val ctx = LocalContext.current
    val dao = remember { OrderDatabase.get(ctx.applicationContext).orderDao() }
    val orders by dao.latest().collectAsState(initial = emptyList())
    val goodCount by dao.countByVerdict("BUENO").collectAsState(initial = 0)
    val badCount by dao.countByVerdict("MALO").collectAsState(initial = 0)
    val doubtCount by dao.countByVerdict("DUDOSO").collectAsState(initial = 0)
    val avgPerMile by dao.avgGoodPerMile().collectAsState(initial = null)
    val fmt = remember { SimpleDateFormat("MM/dd HH:mm", Locale.US) }

    Column(Modifier.padding(16.dp)) {
        Text("Historial de pedidos", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))

        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat("✅ Buenos", goodCount.toString())
                Stat("❌ Malos", badCount.toString())
                Stat("⚠️ Dudosos", doubtCount.toString())
                Stat("$/mi buenos", avgPerMile?.let { "%.2f".format(it) } ?: "—")
            }
        }
        Spacer(Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(orders) { o ->
                val color = when (o.verdict) {
                    "BUENO" -> Color(0xFF1B5E20)
                    "MALO" -> Color(0xFFB71C1C)
                    else -> Color(0xFFE65100)
                }
                Card {
                    Column(Modifier.padding(12.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()) {
                            Text(o.verdict, color = color,
                                style = MaterialTheme.typography.titleMedium)
                            Text(fmt.format(Date(o.timestamp)),
                                style = MaterialTheme.typography.bodySmall)
                        }
                        Text(buildString {
                            o.restaurant?.let { append("$it · ") }
                            o.pay?.let { append("$%.2f".format(it)) }
                            o.miles?.let { append(" · %.1f mi".format(it)) }
                            if (o.multiStop) append(" · multi-parada")
                            append(" · ${o.source}")
                        })
                        Text(o.reasons, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
