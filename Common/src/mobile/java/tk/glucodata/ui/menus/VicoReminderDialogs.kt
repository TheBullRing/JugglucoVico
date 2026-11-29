/*
 * Fase 8 — Recordatorios (Ajustes > Recordatorios) del path Compose/Vico.
 *
 * Réplica de tk.glucodata.setNumAlarm (NanoVG) usando las mismas llamadas nativas:
 *   Natives.getNumAlarmCount / getNumAlarm / setNumAlarm / delNumAlarm / getLabels
 * y el tono de recordatorios (RingTones kind 3) con Natives.readring / writering.
 *
 * Un recordatorio salta si, a la hora final, no se ha introducido ninguna cantidad
 * con esa etiqueta desde la hora inicial.
 */
package tk.glucodata.ui.menus

import android.app.TimePickerDialog
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.core.content.IntentCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal
import tk.glucodata.Applic
import tk.glucodata.Natives
import tk.glucodata.Notify
import tk.glucodata.NumAlarm

/** Tipo nativo del tono de los recordatorios (RingTones kind 3). */
private const val REMINDER_RING_KIND = 3

/** Duración máxima (s) de la prueba del tono. */
private const val REMINDER_PREVIEW_SECONDS = 5

private val ReminderButtonPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)

/** Un recordatorio leído de la capa nativa. Los tiempos están en minutos desde medianoche. */
private data class ReminderItem(
    val pos: Int,
    val value: Float,
    val labelIndex: Int,
    val startMin: Int,
    val endMin: Int,
)

private fun readReminders(): List<ReminderItem> {
    val out = ArrayList<ReminderItem>()
    val count = runCatching { Natives.getNumAlarmCount() }.getOrDefault(0)
    for (pos in 0 until count) {
        try {
            val obj  = Natives.getNumAlarm(pos) ?: continue
            val v    = obj[0] as Float
            val rest = obj[1] as ShortArray
            out.add(ReminderItem(pos, v, rest[3].toInt(), rest[0].toInt(), rest[1].toInt()))
        } catch (_: Throwable) {
        }
    }
    return out
}

private fun readLabels(): List<String> =
    runCatching { Natives.getLabels()?.toList() }.getOrNull() ?: emptyList()

private fun formatReminderValue(v: Float): String =
    try { BigDecimal(v.toString()).stripTrailingZeros().toPlainString() }
    catch (_: Throwable) { v.toString() }

private fun formatMinutes(min: Int): String = "%02d:%02d".format(min / 60, min % 60)

// ─────────────────────────────────────────────────────────────────────────────
// Lista de recordatorios
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Diálogo de recordatorios: lista de recordatorios existentes, alta/edición y tono.
 * Al cerrarse reprograma las alarmas con [NumAlarm.handlealarm], como el NanoVG.
 */
@Composable
fun VicoRemindersDialog(onDismiss: () -> Unit) {
    val context      = LocalContext.current
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    val labels    = remember { readLabels() }
    val reminders = remember { mutableStateListOf<ReminderItem>().apply { addAll(readReminders()) } }
    // -2 = diálogo de edición cerrado, -1 = nuevo, >=0 = posición a editar.
    var editing   by remember { mutableIntStateOf(-2) }
    var showHelp  by remember { mutableStateOf(false) }

    fun refresh() { reminders.clear(); reminders.addAll(readReminders()) }

    DisposableEffect(Unit) {
        onDispose { runCatching { NumAlarm.handlealarm(Applic.app) } }
    }

    val linkColor = MaterialTheme.colorScheme.primary
    val helpText: AnnotatedString = remember(linkColor) {
        AnnotatedString.fromHtml(
            htmlString = context.getString(tk.glucodata.R.string.reminders),
            linkStyles = TextLinkStyles(
                style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
            ),
        )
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
                    "Recordatorios",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (reminders.isEmpty()) {
                        Text(
                            "No hay recordatorios. Pulsa «Nuevo» para crear uno.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    reminders.forEach { r ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { editing = r.pos },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "${formatReminderValue(r.value)}  ${labels.getOrElse(r.labelIndex) { "?" }}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    "${formatMinutes(r.startMin)} – ${formatMinutes(r.endMin)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    Text(
                        "Tono del recordatorio",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            ReminderToneSection()
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { showHelp = true }) { Text("Ayuda") }
                    TextButton(onClick = { editing = -1 }) { Text("Nuevo") }
                    TextButton(onClick = onDismiss) { Text("Cerrar", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (editing != -2) {
        ReminderEditDialog(
            pos      = editing,
            labels   = labels,
            existing = reminders.firstOrNull { it.pos == editing },
            onDone   = { editing = -2; refresh() },
            onCancel = { editing = -2 },
        )
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text("Recordatorios") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(helpText, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Cerrar") } },
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Alta / edición
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Edita (o crea si [pos] < 0) un recordatorio. Como en NanoVG, editar es borrar el
 * recordatorio anterior y crear uno nuevo; se guarda solo si hay etiqueta, la cantidad
 * es un número y la hora inicial difiere de la final.
 */
@Composable
private fun ReminderEditDialog(
    pos: Int,
    labels: List<String>,
    existing: ReminderItem?,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current

    var labelSel   by remember { mutableIntStateOf(existing?.labelIndex ?: if (labels.isNotEmpty()) 0 else -1) }
    var valueText  by remember { mutableStateOf(existing?.let { formatReminderValue(it.value) } ?: "") }
    var startMin   by remember { mutableIntStateOf(existing?.startMin ?: 8 * 60) }
    var endMin     by remember { mutableIntStateOf(existing?.endMin ?: 12 * 60) }
    var menuOpen   by remember { mutableStateOf(false) }
    var askDelete  by remember { mutableStateOf(false) }

    val parsedValue: Float? = valueText.trim().replace(',', '.').toFloatOrNull()
    val canSave = labelSel in labels.indices && parsedValue != null && startMin != endMin

    fun pickTime(current: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(
            context,
            { _, h, m -> onPicked(h * 60 + m) },
            current / 60, current % 60, true,
        ).show()
    }

    Dialog(
        onDismissRequest = onCancel,
        properties       = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape          = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            modifier       = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    if (existing != null) "Editar recordatorio" else "Nuevo recordatorio",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                // Etiqueta
                Column {
                    Text("Etiqueta", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { menuOpen = true },
                        enabled = labels.isNotEmpty(),
                        contentPadding = ReminderButtonPadding,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        VicoFitText(
                            labels.getOrNull(labelSel) ?: "Sin etiquetas",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        labels.forEachIndexed { i, name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = { labelSel = i; menuOpen = false },
                            )
                        }
                    }
                }

                // Cantidad
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text("Cantidad") },
                    singleLine = true,
                    isError = valueText.isNotBlank() && parsedValue == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Horas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { pickTime(startMin) { startMin = it } },
                        contentPadding = ReminderButtonPadding,
                        modifier = Modifier.weight(1f),
                    ) { VicoFitText("Desde ${formatMinutes(startMin)}", style = MaterialTheme.typography.labelLarge) }
                    OutlinedButton(
                        onClick = { pickTime(endMin) { endMin = it } },
                        contentPadding = ReminderButtonPadding,
                        modifier = Modifier.weight(1f),
                    ) { VicoFitText("Hasta ${formatMinutes(endMin)}", style = MaterialTheme.typography.labelLarge) }
                }
                if (startMin == endMin) {
                    Text(
                        "La hora inicial y la final deben ser distintas.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (existing != null) {
                        TextButton(onClick = { askDelete = true }) {
                            Text("Eliminar", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onCancel) { Text("Cancelar") }
                    TextButton(
                        enabled = canSave,
                        onClick = {
                            try {
                                if (existing != null) Natives.delNumAlarm(pos)
                                Natives.setNumAlarm(labelSel, parsedValue!!, startMin, endMin)
                                onDone()
                            } catch (_: Throwable) {
                                Toast.makeText(context, "No se pudo guardar el recordatorio", Toast.LENGTH_SHORT).show()
                            }
                        },
                    ) { Text("Guardar", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("¿Eliminar recordatorio?") },
            text = {
                Text("${valueText}  ${labels.getOrNull(labelSel).orEmpty()}  " +
                    "${formatMinutes(startMin)} – ${formatMinutes(endMin)}")
            },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    runCatching { Natives.delNumAlarm(pos) }
                    onDone()
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Cancelar") } },
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Tono de los recordatorios
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Selector de tono para los recordatorios (kind 3). Cada cambio se persiste en el acto
 * con [Natives.writering], igual que hace RingTones en el NanoVG al elegir un tono.
 */
@Composable
private fun ReminderToneSection() {
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()
    val kind    = REMINDER_RING_KIND

    fun computeTitle(uri: String): String =
        try { Notify.mkrings(uri, kind)?.getTitle(context) ?: "Desconocido" }
        catch (_: Throwable) { "Desconocido" }

    var uri       by remember { mutableStateOf(runCatching { Natives.readring(kind) }.getOrNull() ?: "") }
    var name      by remember { mutableStateOf(computeTitle(uri)) }
    var sound     by remember { mutableStateOf(runCatching { Natives.alarmhassound(kind) }.getOrDefault(true)) }
    var vibrate   by remember { mutableStateOf(runCatching { Natives.alarmhasvibration(kind) }.getOrDefault(false)) }
    var playing   by remember { mutableStateOf(false) }
    val hasFlashHw = remember { runCatching { tk.glucodata.Flash.hasFlash(context) }.getOrDefault(false) }
    var flash     by remember { mutableStateOf(runCatching { Natives.alarmhasflash(kind) }.getOrDefault(false)) }
    var disturb   by remember { mutableStateOf(runCatching { Natives.getalarmdisturb(kind) }.getOrDefault(false)) }
    var duration  by remember { mutableStateOf(runCatching { Natives.readalarmduration(kind).toString() }.getOrDefault("0")) }

    fun stopPlay() {
        if (playing) {
            try { Notify.stopalarm() } catch (_: Throwable) {}
            playing = false
        }
    }

    fun persist() {
        val ok = try {
            Natives.writering(kind, uri, sound, hasFlashHw && flash, vibrate)
        } catch (_: Throwable) { false }
        if (!ok) Toast.makeText(context, "No se pudo guardar el tono", Toast.LENGTH_SHORT).show()
    }

    fun persistDuration(text: String) {
        val d = text.toIntOrNull() ?: return
        if (d in 0..65535) runCatching { Natives.writealarmduration(kind, d) }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val picked = result.data?.let {
                IntentCompat.getParcelableExtra(it, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            }
            if (picked != null) {
                uri  = picked.toString()
                name = computeTitle(uri)
                persist()
            }
        }
    }

    fun pick() {
        stopPlay()
        try {
            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, false)
                if (uri.isNotEmpty()) putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(uri))
            }
            launcher.launch(intent)
        } catch (_: Throwable) {
            Toast.makeText(context, "No se encontró selector de tonos", Toast.LENGTH_LONG).show()
        }
    }

    fun play() {
        if (playing) { stopPlay(); return }
        try {
            val ring = Notify.mkrings(uri, kind) ?: return
            val dur  = (duration.toIntOrNull()?.takeIf { it > 0 } ?: REMINDER_PREVIEW_SECONDS)
                .coerceAtMost(REMINDER_PREVIEW_SECONDS * 2)
            Notify.playring(ring, dur, sound, hasFlashHw && flash, vibrate, disturb, kind)
            playing = true
            scope.launch {
                delay(dur * 1000L + 300L)
                playing = false
            }
        } catch (_: Throwable) {
            playing = false
            Toast.makeText(context, "No se puede reproducir el tono", Toast.LENGTH_SHORT).show()
        }
    }

    // Solo se detiene el sonido si lo ha iniciado este diálogo.
    DisposableEffect(Unit) { onDispose { if (playing) Notify.stopalarm() } }

    AlarmToneSection(
        name      = name,
        isDefault = uri.isEmpty(),
        sound     = sound,
        vibrate   = vibrate,
        onSound   = { stopPlay(); sound = it; persist() },
        onVibrate = { stopPlay(); vibrate = it; persist() },
        playing   = playing,
        onPlay    = { play() },
        onPick    = { pick() },
        onReset   = { stopPlay(); uri = ""; name = computeTitle(""); persist() },
        flash     = if (hasFlashHw) flash else null,
        onFlash   = { stopPlay(); flash = it; persist() },
        disturb   = disturb,
        onDisturb = {
            disturb = it
            runCatching { Natives.setalarmdisturb(kind, it) }
            if (it) requestNotificationPolicyAccess(context)
        },
        duration  = duration,
        onDuration = { duration = it; persistDuration(it) },
    )
}
