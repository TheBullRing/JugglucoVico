/*
 * Fase 8 — Estadísticas (Menú > Datos > Estadísticas) del path Compose/Vico.
 *
 * En el NanoVG las estadísticas las dibuja el renderizador nativo (percentile.cpp) sobre el
 * lienzo GL; en el path Compose ese lienzo no existe, por lo que "Ver estadísticas" calculaba
 * y no mostraba nada. Este diálogo lee las mismas series (stream o historial de todos los
 * sensores, con las mismas llamadas Natives que NativeGraphDataRepository) y calcula en Kotlin:
 * media, desviación, CV, GMI, tiempo en rango por franjas y perfil ambulatorio de glucosa
 * (percentiles por hora del día). El informe web del NanoVG se mantiene como botón.
 */
package tk.glucodata.ui.menus

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.TimeZone
import kotlin.math.sqrt
import tk.glucodata.Applic
import tk.glucodata.Natives

// ─────────────────────────────────────────────────────────────────────────────
// Cálculo
// ─────────────────────────────────────────────────────────────────────────────

private const val AGP_BUCKETS = 48            // medias horas
private const val AGP_MIN_SAMPLES = 5

private val ColorVeryLow  = Color(0xFFB71C1C)
private val ColorLow      = Color(0xFFE53935)
private val ColorInRange  = Color(0xFF43A047)
private val ColorHigh     = Color(0xFFFFB300)
private val ColorVeryHigh = Color(0xFFF57C00)

private class AgpPoint(
    val minuteOfDay: Int,
    val p10: Float, val p25: Float, val p50: Float, val p75: Float, val p90: Float,
)

/** Todos los valores en mg/dL. */
private class StatsResult(
    val count: Int,
    val mean: Float,
    val sd: Float,
    val min: Float,
    val max: Float,
    val fromSec: Long,
    val toSec: Long,
    /** Fracciones: muy baja, baja, en rango, alta, muy alta. */
    val tir: FloatArray,
    val agp: List<AgpPoint>,
    val lowMg: Float,
    val highMg: Float,
)

/** Series (segundos Unix, mg/dL) de todos los sensores visibles; mismo protocolo que NativeGraphDataRepository. */
private fun loadSamples(history: Boolean, fromSec: Long): Pair<LongArray, FloatArray> {
    val times = ArrayList<Long>()
    val values = ArrayList<Float>()
    val ptrs = Natives.allSensorPtrs() ?: return Pair(LongArray(0), FloatArray(0))
    for (ptr in ptrs) {
        if (ptr == 0L || Natives.getHidefromSensorptr(ptr)) continue
        var pos = 0
        while (true) {
            val packed = if (history) Natives.historyfromSensorptr(ptr, pos) else Natives.streamfromSensorptr(ptr, pos)
            val t = packed and 0xFFFFFFFFL
            if (t == 0L) break
            val next = ((packed shr 48) and 0xFFFFL).toInt()
            val mg = ((packed shr 32) and 0xFFFFL).toFloat()
            if (mg > 0f && t >= fromSec) {
                times.add(t)
                values.add(mg)
            }
            if (next <= pos) break
            pos = next
        }
    }
    return Pair(times.toLongArray(), values.toFloatArray())
}

private fun percentile(sorted: FloatArray, frac: Float): Float {
    if (sorted.size == 1) return sorted[0]
    val idx = frac * (sorted.size - 1)
    val lo = idx.toInt()
    val hi = minOf(lo + 1, sorted.size - 1)
    val over = idx - lo
    return sorted[lo] * (1f - over) + sorted[hi] * over
}

private fun computeStats(days: Int, history: Boolean, mmol: Boolean): StatsResult? {
    val nowSec = System.currentTimeMillis() / 1000L
    val fromSec = nowSec - days * 86_400L
    val (times, values) = loadSamples(history, fromSec)
    if (values.isEmpty()) return null

    val toMg: (Float) -> Float = { if (mmol) it * 18f else it }
    val lowMg = toMg(Natives.targetlow())
    val highMg = toMg(Natives.targethigh())
    var veryLowMg = toMg(
        if (Natives.hasalarmverylow()) Natives.alarmverylow() else if (mmol) 3.0f else 54f)
    var veryHighMg = toMg(
        if (Natives.hasalarmveryhigh()) Natives.alarmveryhigh() else if (mmol) 13.9f else 250f)
    if (veryLowMg > lowMg) veryLowMg = lowMg
    if (veryHighMg < highMg) veryHighMg = highMg

    val n = values.size
    var sum = 0.0
    var min = Float.MAX_VALUE
    var max = 0f
    var first = Long.MAX_VALUE
    var last = 0L
    val bins = IntArray(5)
    val tz = TimeZone.getDefault()
    val buckets = Array(AGP_BUCKETS) { ArrayList<Float>() }
    for (i in 0 until n) {
        val v = values[i]
        sum += v
        if (v < min) min = v
        if (v > max) max = v
        if (times[i] < first) first = times[i]
        if (times[i] > last) last = times[i]
        bins[when {
            v < veryLowMg  -> 0
            v < lowMg      -> 1
            v <= highMg    -> 2
            v <= veryHighMg -> 3
            else           -> 4
        }]++
        val ms = times[i] * 1000L
        val minuteOfDay = (((ms + tz.getOffset(ms)) / 60_000L) % 1440L).toInt().let { if (it < 0) it + 1440 else it }
        buckets[minuteOfDay * AGP_BUCKETS / 1440].add(v)
    }
    val mean = (sum / n).toFloat()
    var sq = 0.0
    for (v in values) sq += (v - mean).toDouble() * (v - mean)
    val sd = sqrt(sq / n).toFloat()

    val agp = ArrayList<AgpPoint>()
    for (b in 0 until AGP_BUCKETS) {
        val list = buckets[b]
        if (list.size < AGP_MIN_SAMPLES) continue
        val sorted = list.toFloatArray().also { it.sort() }
        agp.add(AgpPoint(
            minuteOfDay = (b * 1440 / AGP_BUCKETS) + (1440 / AGP_BUCKETS) / 2,
            p10 = percentile(sorted, .10f), p25 = percentile(sorted, .25f),
            p50 = percentile(sorted, .50f), p75 = percentile(sorted, .75f),
            p90 = percentile(sorted, .90f),
        ))
    }
    return StatsResult(
        count = n, mean = mean, sd = sd, min = min, max = max,
        fromSec = first, toSec = last,
        tir = FloatArray(5) { bins[it].toFloat() / n },
        agp = agp, lowMg = lowMg, highMg = highMg,
    )
}

/** Mismo informe web que ofrece el botón de guardar del NanoVG (necesita el servidor xDrip activo). */
private fun openWebReport(context: android.content.Context, days: Int, history: Boolean) {
    val endtime = Natives.percentileEndtime(days)
    val key = Natives.getApiSecret()
    val addkey = if (!key.isNullOrEmpty()) "$key/" else ""
    val type = (if (Natives.getDoCalibrate())
        (if (Natives.getCalibratePast()) "&pastvalues" else "") + "&calibrated"
    else "&") + (if (history) "history" else "stream")
    val url = "http://127.0.0.1:${Natives.gethttpport()}/${addkey}x/report?amounts&days=$days&endtime=$endtime$type&hl=${Applic.curlang ?: ""}"
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Throwable) {
        Toast.makeText(context, "No se pudo abrir el informe", Toast.LENGTH_LONG).show()
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// UI
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Diálogo de estadísticas: periodo en días, stream o historial, resumen numérico,
 * tiempo en rango y perfil ambulatorio de glucosa (AGP).
 */
@Composable
fun VicoStatsDialog(onDismiss: () -> Unit) {
    val context      = LocalContext.current
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val mmol         = remember { Natives.getunit() == 1 }
    val unitLabel    = if (mmol) "mmol/L" else "mg/dL"

    var daysText   by remember { mutableStateOf("${Natives.getAnalysedays().coerceAtLeast(1)}") }
    var useHistory by remember { mutableStateOf(runCatching { Natives.getAnalysehistory() }.getOrDefault(false)) }
    var appliedDays by remember { mutableIntStateOf(daysText.toIntOrNull() ?: 14) }
    var appliedHistory by remember { mutableStateOf(useHistory) }
    var request    by remember { mutableIntStateOf(0) }
    var loading    by remember { mutableStateOf(true) }
    var result     by remember { mutableStateOf<StatsResult?>(null) }
    var showHelp   by remember { mutableStateOf(false) }
    var showNeedServer by remember { mutableStateOf(false) }

    LaunchedEffect(request) {
        loading = true
        result = withContext(Dispatchers.Default) {
            runCatching { computeStats(appliedDays, appliedHistory, mmol) }.getOrNull()
        }
        loading = false
    }

    val linkColor = MaterialTheme.colorScheme.primary
    val helpText: AnnotatedString = remember(linkColor) {
        AnnotatedString.fromHtml(
            htmlString = context.getString(tk.glucodata.R.string.stathelp),
            linkStyles = TextLinkStyles(
                style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
            ),
        )
    }

    fun apply() {
        val d = daysText.trim().toIntOrNull()
        if (d == null || d <= 0) {
            Toast.makeText(context, "'${daysText.trim()}' no es un número de días válido", Toast.LENGTH_SHORT).show()
            return
        }
        appliedDays = d
        appliedHistory = useHistory
        request++
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties       = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape          = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            modifier       = Modifier
                .fillMaxWidth(0.96f)
                .heightIn(max = screenHeight * 0.94f),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Estadísticas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Parámetros
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = daysText,
                            onValueChange = { daysText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Días") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = useHistory, onCheckedChange = { useHistory = it })
                        Text("Historial", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(onClick = { apply() }, modifier = Modifier.fillMaxWidth()) {
                        VicoFitText("Calcular", style = MaterialTheme.typography.labelLarge)
                    }

                    // Resultados
                    val r = result
                    when {
                        loading -> Text(
                            "Calculando…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        r == null -> Text(
                            if (appliedHistory) "No hay valores de historial en los últimos $appliedDays días."
                            else "No hay valores de stream en los últimos $appliedDays días.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        else -> StatsContent(r, mmol, unitLabel, appliedDays, appliedHistory)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { showHelp = true }) { Text("Ayuda") }
                    TextButton(onClick = {
                        if (Natives.getusexdripwebserver()) openWebReport(context, appliedDays, appliedHistory)
                        else showNeedServer = true
                    }) { Text("Informe web") }
                    TextButton(onClick = onDismiss) { Text("Cerrar", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text("Estadísticas") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(helpText, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Cerrar") } },
        )
    }
    if (showNeedServer) {
        AlertDialog(
            onDismissRequest = { showNeedServer = false },
            title = { Text("Servidor web necesario") },
            text = {
                Text("El informe web lo genera el servidor web de xDrip integrado. " +
                    "Actívalo en Ajustes > Intercambiar datos > Seguidor Nightscout (\"Servidor activo\").")
            },
            confirmButton = { TextButton(onClick = { showNeedServer = false }) { Text("Aceptar") } },
        )
    }
}

@Composable
private fun StatsContent(r: StatsResult, mmol: Boolean, unitLabel: String, days: Int, history: Boolean) {
    fun conv(mg: Float) = if (mmol) mg / 18f else mg
    fun fmt(mg: Float) = if (mmol) "%.1f".format(conv(mg)) else "%.0f".format(mg)
    fun pct(f: Float) = "%.0f %%".format(f * 100f)

    val cv  = if (r.mean > 0f) r.sd / r.mean * 100f else 0f
    val gmi = 3.31f + 0.02392f * r.mean
    val df  = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    Text(
        "${df.format(Date(r.fromSec * 1000L))} – ${df.format(Date(r.toSec * 1000L))}  " +
            "(${r.count} valores, ${if (history) "historial" else "stream"}, $days d)",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    // Resumen
    StatsCard {
        StatRow("Media", "${fmt(r.mean)} $unitLabel")
        StatRow("Desviación estándar", "${fmt(r.sd)} $unitLabel")
        StatRow("Variabilidad (CV)", "%.1f %%".format(cv))
        StatRow("GMI (A1c estimada)", "%.1f %%".format(gmi))
        StatRow("Mínimo / máximo", "${fmt(r.min)} / ${fmt(r.max)} $unitLabel")
    }

    // Tiempo en rango
    Text("Tiempo en rango", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    StatsCard {
        Row(
            modifier = Modifier.fillMaxWidth().height(28.dp),
        ) {
            val colors = listOf(ColorVeryLow, ColorLow, ColorInRange, ColorHigh, ColorVeryHigh)
            r.tir.forEachIndexed { i, f ->
                if (f > 0f) Box(Modifier.weight(f).height(28.dp).background(colors[i]))
            }
        }
        Spacer(Modifier.height(6.dp))
        TirRow(ColorVeryHigh, "Muy alta", pct(r.tir[4]))
        TirRow(ColorHigh, "Alta", pct(r.tir[3]))
        TirRow(ColorInRange, "En rango (${fmt(r.lowMg)}–${fmt(r.highMg)} $unitLabel)", pct(r.tir[2]))
        TirRow(ColorLow, "Baja", pct(r.tir[1]))
        TirRow(ColorVeryLow, "Muy baja", pct(r.tir[0]))
    }

    // AGP
    Text("Perfil ambulatorio (AGP)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    StatsCard {
        if (r.agp.size < 2) {
            Text("Datos insuficientes para el perfil por hora del día.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            AgpChart(r, mmol)
            Row(modifier = Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("0", "6", "12", "18", "24").forEach {
                    Text(it, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                "Mediana, 25–75 % y 10–90 % por hora del día ($unitLabel). Líneas: rango objetivo.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun StatsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp)) { content() }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TirRow(color: Color, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).background(color))
        Text(label, style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(start = 8.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AgpChart(r: StatsResult, mmol: Boolean) {
    val bandOuter = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    val bandInner = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val median    = MaterialTheme.colorScheme.primary
    val grid      = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

    // Escala en mg/dL con margen; siempre incluye el rango objetivo.
    val yMin = minOf(r.agp.minOf { it.p10 }, r.lowMg) - 10f
    val yMax = maxOf(r.agp.maxOf { it.p90 }, r.highMg) + 10f

    Box(Modifier.fillMaxWidth().height(180.dp)) {
        Canvas(Modifier.fillMaxWidth().height(180.dp)) {
            val w = size.width
            val h = size.height
            fun x(minute: Int) = minute / 1440f * w
            fun y(mg: Float) = h - (mg - yMin) / (yMax - yMin) * h

            // Rango objetivo
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            for (t in listOf(r.lowMg, r.highMg)) {
                drawLine(grid, Offset(0f, y(t)), Offset(w, y(t)), strokeWidth = 1.5f, pathEffect = dash)
            }

            fun band(upper: (AgpPoint) -> Float, lower: (AgpPoint) -> Float, color: Color) {
                val p = Path()
                r.agp.forEachIndexed { i, a ->
                    if (i == 0) p.moveTo(x(a.minuteOfDay), y(upper(a))) else p.lineTo(x(a.minuteOfDay), y(upper(a)))
                }
                for (a in r.agp.asReversed()) p.lineTo(x(a.minuteOfDay), y(lower(a)))
                p.close()
                drawPath(p, color)
            }
            band({ it.p90 }, { it.p10 }, bandOuter)
            band({ it.p75 }, { it.p25 }, bandInner)

            val line = Path()
            r.agp.forEachIndexed { i, a ->
                if (i == 0) line.moveTo(x(a.minuteOfDay), y(a.p50)) else line.lineTo(x(a.minuteOfDay), y(a.p50))
            }
            drawPath(line, median, style = Stroke(width = 4f))
        }
    }
}
