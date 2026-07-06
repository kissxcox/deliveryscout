# DeliveryScout — MVP

Asistente Android que evalúa pedidos de delivery con reglas configurables.
Solo RECOMIENDA (BUENO / MALO / DUDOSO). Nunca acepta pedidos automáticamente,
no intercepta tráfico, no modifica otras apps y no pide credenciales.

## Pipeline
Notificación u OCR → OrderParser (regex local) → [IA opcional si es ambiguo]
→ RuleEngine → Overlay flotante + historial Room.

## Cómo probar paso a paso
1. Abrir en Android Studio (Hedgehog o superior), sync Gradle, Run en dispositivo real.
2. En la pantalla Inicio:
   - Botón 1: activar acceso a notificaciones para DeliveryScout.
   - Botón 2: permitir "mostrar sobre otras apps".
3. Prueba sin app real: en "Probar con texto manual" pega un texto tipo:
   `McDonald's / $21.50 · 6.2 mi · 25 min / Silver Spring, MD`
   y toca "Evaluar". Debe aparecer la burbuja ✅ BUENO.
4. Prueba de rechazo: cambia el texto a `$15 · 14 mi · Washington DC` → ❌ MALO
   (zona prohibida + demasiadas millas).
5. Prueba de DUDOSO: pega texto sin `$` ni millas → ⚠️ DUDOSO.
6. En Reglas: ajusta mínimos, zonas y lista negra; guarda; repite las pruebas.
7. En Historial: verifica que cada evaluación quedó registrada con estadísticas.
8. Fase 2 real: manda una notificación desde una app observada
   (o simula con `adb shell` / una app de prueba de notificaciones y añade su
   package a la lista de observados en Reglas).
9. Fase 3: toca "Iniciar OCR", acepta el diálogo de captura del sistema,
   abre la app de delivery y espera un pedido en pantalla (captura cada 3s).

## Notas
- Los package names por defecto son ejemplos: verifica el package real de tu
  app de delivery con `adb shell pm list packages | grep -i <nombre>`.
- La IA (Fase 5) está apagada por defecto. Para activarla: switch en Reglas
  + inyectar la API key vía BuildConfig (nunca hardcodearla).
- Revisa el acuerdo de driver de tu plataforma respecto a apps de terceros.

## Generar el APK sin instalar nada (GitHub Actions)
1. Crea una cuenta gratis en github.com si no tienes.
2. Crea un repositorio nuevo (privado está bien), ej: "deliveryscout".
3. Sube TODO el contenido de esta carpeta (arrastra los archivos/carpetas
   en "uploading an existing file", incluyendo la carpeta .github).
4. Ve a la pestaña "Actions" del repo → workflow "Build APK" → "Run workflow"
   (o se lanza solo al subir los archivos).
5. Espera ~5-8 minutos a que termine (círculo verde).
6. Entra al run terminado → sección "Artifacts" → descarga "DeliveryScout-APK".
7. Descomprime el zip descargado → app-debug.apk → pásalo al teléfono
   e instala (activa "instalar apps de fuentes desconocidas").
