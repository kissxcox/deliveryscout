package com.dd.deliveryscout.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dd.deliveryscout.data.Rules
import com.dd.deliveryscout.data.RulesRepository
import kotlinx.coroutines.launch

/** Punto 7: pantalla de configuración de reglas (Fase 1). */
@Composable
fun RulesScreen() {
    val ctx = LocalContext.current
    val repo = remember { RulesRepository(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    val saved by repo.rules.collectAsState(initial = Rules())

    var minPay by remember(saved) { mutableStateOf(saved.minPay.toString()) }
    var minPerMile by remember(saved) { mutableStateOf(saved.minPerMile.toString()) }
    var maxMiles by remember(saved) { mutableStateOf(saved.maxMiles.toString()) }
    var zones by remember(saved) { mutableStateOf(saved.bannedZones.joinToString(", ")) }
    var blacklist by remember(saved) { mutableStateOf(saved.blacklistedStores.joinToString(", ")) }
    var packages by remember(saved) { mutableStateOf(saved.watchedPackages.joinToString(", ")) }
    var aiEnabled by remember(saved) { mutableStateOf(saved.aiEnabled) }
    var snack by remember { mutableStateOf(false) }

    Column(
        Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Reglas de evaluación", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(minPay, { minPay = it }, Modifier.fillMaxWidth(),
            label = { Text("Aceptar si paga mínimo ($)") })
        OutlinedTextField(minPerMile, { minPerMile = it }, Modifier.fillMaxWidth(),
            label = { Text("Aceptar si paga mínimo por milla ($/mi)") })
        OutlinedTextField(maxMiles, { maxMiles = it }, Modifier.fillMaxWidth(),
            label = { Text("Rechazar si supera estas millas") })
        OutlinedTextField(zones, { zones = it }, Modifier.fillMaxWidth(),
            label = { Text("Zonas prohibidas (separadas por coma)") })
        OutlinedTextField(blacklist, { blacklist = it }, Modifier.fillMaxWidth(),
            label = { Text("Restaurantes en lista negra (coma)") })
        OutlinedTextField(packages, { packages = it }, Modifier.fillMaxWidth(),
            label = { Text("Paquetes de apps a observar (coma)") },
            supportingText = { Text("Ej: com.doordash.driverapp") })

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = aiEnabled, onCheckedChange = { aiEnabled = it })
            Spacer(Modifier.width(8.dp))
            Text("Usar IA solo si el texto es ambiguo (Fase 5, opcional)")
        }

        Button(onClick = {
            scope.launch {
                repo.save(Rules(
                    minPay = minPay.toDoubleOrNull() ?: 18.0,
                    minPerMile = minPerMile.toDoubleOrNull() ?: 2.0,
                    maxMiles = maxMiles.toDoubleOrNull() ?: 12.0,
                    bannedZones = zones.splitCsv(),
                    blacklistedStores = blacklist.splitCsv(),
                    watchedPackages = packages.splitCsv(),
                    aiEnabled = aiEnabled
                ))
                snack = true
            }
        }, Modifier.fillMaxWidth()) { Text("Guardar reglas") }

        if (snack) Text("✅ Reglas guardadas", color = MaterialTheme.colorScheme.primary)
    }
}

private fun String.splitCsv() =
    split(",").map { it.trim() }.filter { it.isNotEmpty() }
