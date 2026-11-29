/*
 * Fase 8 — Menús Compose nativos para el path Vico.
 *
 * VicoExtraMenus: diálogos adicionales del path Vico.
 *
 *  • VicoNightscoutFollowerDialog  — M12b, Seguidor Nightscout
 *  • VicoLibreViewDialog           — M12c, LibreView
 *  • VicoCalibrationDialog         — M3,   Calibración
 *  (VicoStatsDialog vive ahora en VicoStatsDialog.kt)
 *  • VicoAlarmsDialog              — M11,  Alarmas
 */
package tk.glucodata.ui.menus

import android.content.Intent
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.DisposableEffect
import android.media.RingtoneManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateMapOf
import androidx.core.content.IntentCompat
import tk.glucodata.Notify
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tk.glucodata.Natives
import tk.glucodata.Flash
import tk.glucodata.SuperGattCallback

// ─────────────────────────────────────────────────────────────────────────────
// M12b — Seguidor Nightscout (servidor Xdrip local)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Diálogo "Seguidor Nightscout" — réplica de [tk.glucodata.Nightscout.show()].
 * Gestiona el servidor Xdrip local (SSL port, interval, api secret).
 */
@Composable
fun VicoNightscoutFollowerDialog(onDismiss: () -> Unit) {
    val context      = LocalContext.current
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    var apiSecret    by remember { mutableStateOf(Natives.getApiSecret() ?: "") }
    var secretVisible by remember { mutableStateOf(false) }
    var sslPort      by remember { mutableStateOf("${Natives.getsslport()}") }
    var interval     by remember { mutableStateOf("${Natives.getinterval()}") }
    var serverActive by remember { mutableStateOf(Natives.getusexdripwebserver()) }
    var localOnly    by remember { mutableStateOf(Natives.getXdripServerLocal()) }
    var useSSL       by remember { mutableStateOf(Natives.getuseSSL()) }
    var treatments   by remember { mutableStateOf(Natives.getGiveAmounts()) }
    val nightError   = remember { Natives.nightError() }

    Dialog(
        onDismissRequest = onDismiss,
        properties       = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = screenHeight * 0.88f),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Seguidor Nightscout",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp),
                )

                OutlinedTextField(
                    value = apiSecret,
                    onValueChange = { apiSecret = it },
                    label = { Text("api_secret") },
                    singleLine = true,
                    visualTransformation = if (secretVisible) VisualTransformation.None
                                          else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        TextButton(onClick = { secretVisible = !secretVisible }) {
                            Text(if (secretVisible) "Ocultar" else "Ver")
                        }
                    },
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = sslPort,
                        onValueChange = { sslPort = it },
                        label = { Text("Puerto SSL") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = interval,
                        onValueChange = { interval = it },
                        label = { Text("Intervalo (min)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                if (nightError.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = nightError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Divider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))

                FollowerSwitchRow("Servidor activo",       serverActive)  { serverActive = it; Natives.setusexdripwebserver(it) }
                FollowerSwitchRow("Solo red local",        localOnly)     { localOnly = it; Natives.setXdripServerLocal(it) }
                FollowerSwitchRow("Usar SSL",              useSSL)        {
                    val err = Natives.setuseSSL(it)
                    if (err == null) useSSL = it
                    else Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                }
                FollowerSwitchRow("Enviar tratamientos",   treatments)    { treatments = it; Natives.setGiveAmounts(it) }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Puerto HTTP = 17580 (fijo)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Divider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    TextButton(
                        onClick = {
                            val portNum = sslPort.trim().toIntOrNull()
                            val intervalNum = interval.trim().toIntOrNull()
                            when {
                                portNum == null || portNum < 1024 || portNum > 65535 ->
                                    Toast.makeText(context, "Puerto SSL no válido (1024–65535)", Toast.LENGTH_SHORT).show()
                                intervalNum == null ->
                                    Toast.makeText(context, "Intervalo no válido", Toast.LENGTH_SHORT).show()
                                else -> {
                                    val cur = Natives.getApiSecret() ?: ""
                                    if (apiSecret != cur) Natives.setApiSecret(apiSecret)
                                    if (portNum != Natives.getsslport()) Natives.setsslport(portNum)
                                    if (intervalNum != Natives.getinterval()) Natives.setinterval(intervalNum)
                                    onDismiss()
                                }
                            }
                        },
                    ) { Text("Guardar", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun FollowerSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    ) {
        Switch(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, modifier = Modifier.padding(start = 12.dp),
             style = MaterialTheme.typography.bodyMedium)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// M12c — LibreView
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Diálogo LibreView — réplica de [tk.glucodata.Libreview] config.
 */
@Composable
fun VicoLibreViewDialog(onDismiss: () -> Unit) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    var email        by remember { mutableStateOf(Natives.getlibreemail() ?: "") }
    var password     by remember { mutableStateOf(Natives.getlibrepass() ?: "") }
    var passVisible  by remember { mutableStateOf(false) }
    var useLibreView by remember { mutableStateOf(Natives.getuselibreview()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties       = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = screenHeight * 0.88f),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "LibreView",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp),
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Correo electrónico") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    visualTransformation = if (passVisible) VisualTransformation.None
                                          else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        TextButton(onClick = { passVisible = !passVisible }) {
                            Text(if (passVisible) "Ocultar" else "Ver")
                        }
                    },
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Switch(
                        checked = useLibreView,
                        onCheckedChange = { useLibreView = it; Natives.setuselibreview(it) },
                    )
                    Text("Activo", modifier = Modifier.padding(start = 12.dp),
                         style = MaterialTheme.typography.bodyMedium)
                }

                Divider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))

                OutlinedButton(
                    onClick = { Natives.wakelibreview(0) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Enviar ahora") }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    TextButton(
                        onClick = {
                            Natives.setlibreemail(email)
                            Natives.setlibrepass(password)
                            onDismiss()
                        },
                    ) { Text("Guardar", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// M3 — Calibración
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Diálogo de calibración — réplica de [tk.glucodata.settings.Calibration.show()].
 */
@Composable
fun VicoCalibrationDialog(onDismiss: () -> Unit) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    var calibrateA  by remember { mutableStateOf(Natives.getCalibrateA()) }
    var doCalibrate by remember { mutableStateOf(Natives.getDoCalibrate()) }
    var calibPast   by remember { mutableStateOf(Natives.getCalibratePast()) }
    var allValues   by remember { mutableStateOf(Natives.getAllValues()) }
    val labels: List<String> = remember { Natives.getLabels()?.toList() ?: emptyList() }
    var bloodVar    by remember { mutableIntStateOf(Natives.getbloodvar().toInt()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties       = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = screenHeight * 0.88f),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Calibración",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp),
                )

                CalibSwitchRow("Calibrar (A)", calibrateA) { calibrateA = it; Natives.setCalibrateA(it) }

                Divider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 6.dp))

                if (labels.isNotEmpty()) {
                    Text(
                        "Tipo de glucosa capilar",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    labels.forEachIndexed { idx, label ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            RadioButton(
                                selected = bloodVar == idx,
                                onClick = { bloodVar = idx; Natives.setbloodvar(idx.toByte()) },
                            )
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Divider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 6.dp))
                }

                CalibSwitchRow("Activo", doCalibrate) {
                    doCalibrate = it
                    Natives.setDoCalibrate(it)
                    if (it) Natives.setshowcalibratedstream(true)
                }
                CalibSwitchRow("Calibrar pasado",    calibPast)  { calibPast = it; Natives.setCalibratePast(it) }
                CalibSwitchRow("Todos los valores",  allValues)  { allValues = it; Natives.setAllValues(it) }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cerrar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibSwitchRow(
    label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    ) {
        Switch(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, modifier = Modifier.padding(start = 12.dp),
             style = MaterialTheme.typography.bodyMedium)
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// M11 — Alarmas
// ─────────────────────────────────────────────────────────────────────────────

/** Duración máxima (s) de la reproducción de prueba de un tono. */
private const val RING_PREVIEW_MAX_SECONDS = 10

private val AlarmButtonPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)

/**
 * Diálogo de alarmas — réplica de los campos que expone [Natives.setalarms]
 * y [Natives.setAdvancedAlarms].
 *
 * Cada alarma es una tarjeta con interruptor, umbral (si aplica) y tono. El nombre del
 * tono se obtiene igual que en `RingTones.gettitle()` (también para el tono por defecto).
 */
@Composable
fun VicoAlarmsDialog(onDismiss: () -> Unit) {
    // Al cambiar de perfil los valores nativos son otros: se reconstruye el contenido para releerlos.
    var profileVersion by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.key(profileVersion) {
        VicoAlarmsContent(onDismiss = onDismiss, onProfileChanged = { profileVersion++ })
    }
}

@Composable
private fun VicoAlarmsContent(onDismiss: () -> Unit, onProfileChanged: () -> Unit) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val unit         = remember { Natives.getunit() } // 1=mmol/L, 2=mg/dL
    val unitLabel    = if (unit == 1) "mmol/L" else "mg/dL"

    var alarmsOn   by remember { mutableStateOf(Natives.getUSEALARM()) }
    var hasHigh    by remember { mutableStateOf(Natives.hasalarmhigh()) }
    var highVal    by remember { mutableFloatStateOf(Natives.alarmhigh()) }
    var hasLow     by remember { mutableStateOf(Natives.hasalarmlow()) }
    var lowVal     by remember { mutableFloatStateOf(Natives.alarmlow()) }
    var hasLoss    by remember { mutableStateOf(Natives.hasalarmloss()) }
    var hasValue   by remember { mutableStateOf(Natives.hasvaluealarm()) }
    var hasVHigh   by remember { mutableStateOf(Natives.hasalarmveryhigh()) }
    var vHighVal   by remember { mutableFloatStateOf(Natives.alarmveryhigh()) }
    var hasVLow    by remember { mutableStateOf(Natives.hasalarmverylow()) }
    var vLowVal    by remember { mutableFloatStateOf(Natives.alarmverylow()) }
    // Alarmas predictivas (kinds 7 y 8). Antes se guardaban siempre desactivadas al pulsar Guardar.
    var hasPreLow  by remember { mutableStateOf(Natives.hasalarmprelow()) }
    var preLowVal  by remember { mutableFloatStateOf(Natives.alarmprelow()) }
    var hasPreHigh by remember { mutableStateOf(Natives.hasalarmprehigh()) }
    var preHighVal by remember { mutableFloatStateOf(Natives.alarmprehigh()) }
    // Perfil de alarmas activo (0 = predeterminado) y su programación horaria.
    val profile        = remember { Natives.getProfile() }
    var profileMenu    by remember { mutableStateOf(false) }
    var showSchedules  by remember { mutableStateOf(false) }

    // Tonos por alarma. Kinds nativos: 0=baja, 1=alta, 2=valor, 4=pérdida, 5=muy baja, 6=muy alta,
    // 7=previsión baja, 8=previsión alta.
    val context       = LocalContext.current
    val scope         = rememberCoroutineScope()
    val ringKinds     = remember { intArrayOf(0, 1, 2, 4, 5, 6, 7, 8) }

    fun computeTitle(kind: Int, uri: String): String =
        try { Notify.mkrings(uri, kind)?.getTitle(context) ?: "Desconocido" }
        catch (_: Throwable) { "Desconocido" }

    val ringUris      = remember {
        mutableStateMapOf<Int, String>().apply {
            ringKinds.forEach { put(it, runCatching { Natives.readring(it) }.getOrNull() ?: "") }
        }
    }
    // Nombre visible del tono; se recalcula solo al cambiar el tono (crear un Ringtone es caro).
    val ringTitles    = remember {
        mutableStateMapOf<Int, String>().apply {
            ringKinds.forEach { put(it, computeTitle(it, ringUris[it].orEmpty())) }
        }
    }
    // Sonido y vibración son independientes (solo tono, solo vibración o ambos), como en RingTones.java.
    val ringSound     = remember {
        mutableStateMapOf<Int, Boolean>().apply {
            ringKinds.forEach { put(it, runCatching { Natives.alarmhassound(it) }.getOrDefault(true)) }
        }
    }
    val ringVibrate   = remember {
        mutableStateMapOf<Int, Boolean>().apply {
            ringKinds.forEach { put(it, runCatching { Natives.alarmhasvibration(it) }.getOrDefault(false)) }
        }
    }
    val ringChanged   = remember { mutableSetOf<Int>() }
    // Duración (s), pausa tras sonar (min), flash y "no molestar", por alarma (como RingTones.java).
    val hasFlashHw    = remember { runCatching { Flash.hasFlash(context) }.getOrDefault(false) }
    val ringDuration  = remember {
        mutableStateMapOf<Int, String>().apply {
            ringKinds.forEach { put(it, runCatching { Natives.readalarmduration(it).toString() }.getOrDefault("0")) }
        }
    }
    val ringSuspension = remember {
        mutableStateMapOf<Int, String>().apply {
            ringKinds.forEach { put(it, runCatching { Natives.readalarmsuspension(it).toString() }.getOrDefault("0")) }
        }
    }
    val ringFlash     = remember {
        mutableStateMapOf<Int, Boolean>().apply {
            ringKinds.forEach { put(it, runCatching { Natives.alarmhasflash(it) }.getOrDefault(false)) }
        }
    }
    val ringDisturb   = remember {
        mutableStateMapOf<Int, Boolean>().apply {
            ringKinds.forEach { put(it, runCatching { Natives.getalarmdisturb(it) }.getOrDefault(false)) }
        }
    }
    var pendingKind   by remember { mutableIntStateOf(-1) }
    var playingKind   by remember { mutableIntStateOf(-1) }

    fun stopPlay() {
        if (playingKind != -1) {
            try { Notify.stopalarm() } catch (_: Throwable) {}
            playingKind = -1
        }
    }

    val ringLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val kind = pendingKind
        pendingKind = -1
        if (kind >= 0 && result.resultCode == android.app.Activity.RESULT_OK) {
            val picked = result.data?.let {
                IntentCompat.getParcelableExtra(it, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            }
            if (picked != null) {
                ringUris[kind] = picked.toString()
                ringTitles[kind] = computeTitle(kind, picked.toString())
                ringChanged.add(kind)
            }
        }
    }

    fun pickRing(kind: Int) {
        stopPlay()
        try {
            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, false)
                ringUris[kind]?.takeIf { it.isNotEmpty() }?.let {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it))
                }
            }
            pendingKind = kind
            ringLauncher.launch(intent)
        } catch (_: Throwable) {
            pendingKind = -1
            Toast.makeText(context, "No se encontró selector de tonos", Toast.LENGTH_LONG).show()
        }
    }

    fun resetRing(kind: Int) {
        stopPlay()
        ringUris[kind] = ""
        ringTitles[kind] = computeTitle(kind, "")
        ringChanged.add(kind)
    }

    // Pulsar de nuevo mientras suena detiene la prueba. La prueba se limita a
    // RING_PREVIEW_MAX_SECONDS aunque la duración configurada de la alarma sea mayor.
    fun playRing(kind: Int) {
        if (playingKind == kind) { stopPlay(); return }
        try {
            val ring = Notify.mkrings(ringUris[kind].orEmpty(), kind) ?: return
            val dur  = (ringDuration[kind]?.toIntOrNull()?.takeIf { it > 0 } ?: 5)
                .coerceAtMost(RING_PREVIEW_MAX_SECONDS)
            Notify.playring(
                ring, dur,
                ringSound[kind] ?: true,
                hasFlashHw && (ringFlash[kind] ?: false),
                ringVibrate[kind] ?: false,
                ringDisturb[kind] ?: false, kind,
            )
            playingKind = kind
            scope.launch {
                delay(dur * 1000L + 300L)
                if (playingKind == kind) playingKind = -1
            }
        } catch (_: Throwable) {
            playingKind = -1
            Toast.makeText(context, "No se puede reproducir el tono", Toast.LENGTH_SHORT).show()
        }
    }

    // Solo se detiene el sonido si lo ha iniciado este diálogo (no una alarma real en curso).
    DisposableEffect(Unit) { onDispose { if (playingKind != -1) Notify.stopalarm() } }

    val hiRange = if (unit == 1) 4f..20f  else 72f..360f
    val loRange = if (unit == 1) 2f..12f  else 36f..216f
    val preLoRange = if (unit == 1) 3f..14f else 54f..252f

    fun setDisturb(kind: Int, on: Boolean) {
        ringDisturb[kind] = on
        if (on) requestNotificationPolicyAccess(context)
    }

    @Composable
    fun toneSection(kind: Int) {
        val uri = ringUris[kind].orEmpty()
        AlarmToneSection(
            name      = ringTitles[kind] ?: "",
            isDefault = uri.isEmpty(),
            sound     = ringSound[kind] ?: true,
            vibrate   = ringVibrate[kind] ?: false,
            onSound   = { stopPlay(); ringSound[kind] = it; ringChanged.add(kind) },
            onVibrate = { stopPlay(); ringVibrate[kind] = it; ringChanged.add(kind) },
            playing   = playingKind == kind,
            onPlay    = { playRing(kind) },
            onPick    = { pickRing(kind) },
            onReset   = { resetRing(kind) },
            flash     = if (hasFlashHw) (ringFlash[kind] ?: false) else null,
            onFlash   = { stopPlay(); ringFlash[kind] = it; ringChanged.add(kind) },
            disturb   = ringDisturb[kind] ?: false,
            onDisturb = { setDisturb(kind, it) },
            duration  = ringDuration[kind] ?: "0",
            onDuration = { ringDuration[kind] = it },
            suspension = if (kind == 2 || kind == 4) null else (ringSuspension[kind] ?: "0"),
            onSuspension = { ringSuspension[kind] = it },
        )
    }

    fun saveAll() {
        stopPlay()
        Natives.setalarms(lowVal, highVal, hasLow, hasHigh, hasValue, hasLoss)
        Natives.setAdvancedAlarms(
            vLowVal, vHighVal, hasVLow, hasVHigh,
            hasPreLow, hasPreHigh, preLowVal, preHighVal,
        )
        // Duración, pausa y "no molestar" (mismas validaciones que RingTones.java).
        var invalid = false
        ringKinds.forEach { kind ->
            try {
                val dur = ringDuration[kind]?.toIntOrNull()
                if (dur != null && dur in 0..65535) Natives.writealarmduration(kind, dur)
                else if (dur != null) invalid = true
                if (kind != 2 && kind != 4) {
                    val sus = ringSuspension[kind]?.toIntOrNull()
                    if (sus != null && sus in 0..4095) {
                        SuperGattCallback.writealarmsuspension(kind, sus.toShort())
                    } else if (sus != null) invalid = true
                }
                Natives.setalarmdisturb(kind, ringDisturb[kind] ?: false)
            } catch (_: Throwable) { invalid = true }
        }
        ringChanged.forEach { kind ->
            val ok = try {
                Natives.writering(
                    kind, ringUris[kind].orEmpty(),
                    ringSound[kind] ?: Natives.alarmhassound(kind),
                    hasFlashHw && (ringFlash[kind] ?: false),
                    ringVibrate[kind] ?: Natives.alarmhasvibration(kind),
                )
            } catch (_: Throwable) { false }
            if (!ok) Toast.makeText(context, "No se pudo guardar el tono", Toast.LENGTH_SHORT).show()
        }
        if (invalid) Toast.makeText(context, "Duración o pausa fuera de rango", Toast.LENGTH_SHORT).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties       = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .heightIn(max = screenHeight * 0.94f),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Alarmas",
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
                    // Perfil de alarmas (Settings.getProfileSpinner del NanoVG) y su programación horaria.
                    AlarmSectionLabel("Perfil")
                    Column {
                        OutlinedButton(onClick = { profileMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            VicoFitText(vicoProfileName(profile))
                        }
                        androidx.compose.material3.DropdownMenu(
                            expanded = profileMenu,
                            onDismissRequest = { profileMenu = false },
                        ) {
                            for (p in 0 until 6) {
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(vicoProfileName(p)) },
                                    onClick = {
                                        profileMenu = false
                                        if (p != profile) {
                                            // Como en NanoVG: guarda el perfil actual y carga el elegido.
                                            saveAll()
                                            (context as? tk.glucodata.MainActivity)?.let {
                                                tk.glucodata.settings.Settings.setProfile(it, p)
                                            }
                                            onProfileChanged()
                                        }
                                    },
                                )
                            }
                        }
                    }
                    OutlinedButton(onClick = { showSchedules = true }, modifier = Modifier.fillMaxWidth()) {
                        VicoFitText("Programar perfiles")
                    }

                    AlarmCard("Alarmas activadas", alarmsOn, { alarmsOn = it; Natives.setUSEALARM(it) })

                    if (alarmsOn) {
                        AlarmSectionLabel("Glucosa")

                        AlarmCard("Muy alta", hasVHigh, { hasVHigh = it },
                            valueText = formatAlarmValue(vHighVal, unitLabel)) {
                            Slider(value = vHighVal, onValueChange = { vHighVal = it }, valueRange = hiRange,
                                modifier = Modifier.fillMaxWidth())
                            toneSection(6)
                        }
                        AlarmCard("Alta", hasHigh, { hasHigh = it },
                            valueText = formatAlarmValue(highVal, unitLabel)) {
                            Slider(value = highVal, onValueChange = { highVal = it }, valueRange = hiRange,
                                modifier = Modifier.fillMaxWidth())
                            toneSection(1)
                        }
                        AlarmCard("Baja", hasLow, { hasLow = it },
                            valueText = formatAlarmValue(lowVal, unitLabel)) {
                            Slider(value = lowVal, onValueChange = { lowVal = it }, valueRange = loRange,
                                modifier = Modifier.fillMaxWidth())
                            toneSection(0)
                        }
                        AlarmCard("Muy baja", hasVLow, { hasVLow = it },
                            valueText = formatAlarmValue(vLowVal, unitLabel)) {
                            Slider(value = vLowVal, onValueChange = { vLowVal = it }, valueRange = loRange,
                                modifier = Modifier.fillMaxWidth())
                            toneSection(5)
                        }
                        AlarmCard("Previsión alta", hasPreHigh, { hasPreHigh = it },
                            valueText = formatAlarmValue(preHighVal, unitLabel)) {
                            Slider(value = preHighVal, onValueChange = { preHighVal = it }, valueRange = hiRange,
                                modifier = Modifier.fillMaxWidth())
                            toneSection(8)
                        }
                        AlarmCard("Previsión baja", hasPreLow, { hasPreLow = it },
                            valueText = formatAlarmValue(preLowVal, unitLabel)) {
                            Slider(value = preLowVal, onValueChange = { preLowVal = it }, valueRange = preLoRange,
                                modifier = Modifier.fillMaxWidth())
                            toneSection(7)
                        }

                        AlarmSectionLabel("Otras alarmas")

                        AlarmCard("Pérdida de señal", hasLoss, { hasLoss = it }) { toneSection(4) }
                        AlarmCard("Valor recibido", hasValue, { hasValue = it }) { toneSection(2) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    TextButton(
                        onClick = {
                            saveAll()
                            onDismiss()
                        },
                    ) { Text("Guardar", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (showSchedules) {
        VicoSchedulesDialog(onDismiss = { showSchedules = false })
    }
}

private fun formatAlarmValue(value: Float, unit: String): String =
    if (unit == "mmol/L") "%.1f %s".format(value, unit) else "%.0f %s".format(value, unit)

@Composable
private fun AlarmSectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
}

/**
 * Tarjeta de una alarma: título + valor + interruptor en la cabecera; el [content]
 * (umbral, tono) solo se muestra con la alarma activada.
 */
@Composable
private fun AlarmCard(
    title: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    valueText: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                if (enabled && valueText != null) {
                    Text(valueText, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp))
                }
                Switch(checked = enabled, onCheckedChange = onToggle)
            }
            if (enabled && content != null) content()
        }
    }
}

/**
 * "No molestar": la alarma solo puede saltarse el modo No molestar si la app tiene acceso a la
 * política de notificaciones. Si aún no lo tiene se abre la pantalla de ajustes del sistema
 * (igual que `MainActivity.asknotificationAccess()` en el NanoVG).
 */
internal fun requestNotificationPolicyAccess(context: android.content.Context) {
    try {
        val nm = context.applicationContext
            .getSystemService(android.content.Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        if (nm != null && !nm.isNotificationPolicyAccessGranted) {
            Toast.makeText(
                context,
                "Concede a Juggluco acceso a «No molestar» para que la alarma suene en ese modo",
                Toast.LENGTH_LONG,
            ).show()
            context.startActivity(
                Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } else {
            Natives.setaskedNotify(true)
        }
    } catch (_: Throwable) {
    }
}

/** Nombre del tono + botones Probar/Detener, Cambiar y Restablecer (en una sola fila). */
@Composable
internal fun AlarmToneSection(
    name: String,
    isDefault: Boolean,
    sound: Boolean,
    vibrate: Boolean,
    onSound: (Boolean) -> Unit,
    onVibrate: (Boolean) -> Unit,
    playing: Boolean,
    onPlay: () -> Unit,
    onPick: () -> Unit,
    onReset: () -> Unit,
    // Opcionales (null = no se muestra): flash, "no molestar", duración (s) y pausa (min).
    flash: Boolean? = null,
    onFlash: (Boolean) -> Unit = {},
    disturb: Boolean? = null,
    onDisturb: (Boolean) -> Unit = {},
    duration: String? = null,
    onDuration: (String) -> Unit = {},
    suspension: String? = null,
    onSuspension: (String) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = sound, onCheckedChange = onSound)
            Text("Sonido", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(12.dp))
            Checkbox(checked = vibrate, onCheckedChange = onVibrate)
            Text("Vibración", style = MaterialTheme.typography.bodyMedium)
        }
        if (flash != null || disturb != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (flash != null) {
                    Checkbox(checked = flash, onCheckedChange = onFlash)
                    Text("Flash", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(12.dp))
                }
                if (disturb != null) {
                    Checkbox(checked = disturb, onCheckedChange = onDisturb)
                    Text("No molestar", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (duration != null || suspension != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (duration != null) {
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { onDuration(it.filter(Char::isDigit).take(5)) },
                        label = { Text("Duración (s)", maxLines = 1) },
                        singleLine = true,
                        isError = duration.toIntOrNull()?.let { it > 65535 } ?: true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (suspension != null) {
                    OutlinedTextField(
                        value = suspension,
                        onValueChange = { onSuspension(it.filter(Char::isDigit).take(4)) },
                        label = { Text("Pausa (min)", maxLines = 1) },
                        singleLine = true,
                        isError = suspension.toIntOrNull()?.let { it > 4095 } ?: true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (sound) {
            Text("Tono", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                if (isDefault) "$name (predeterminado)" else name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedButton(onClick = onPlay, contentPadding = AlarmButtonPadding, modifier = Modifier.weight(1f)) {
                VicoFitText(if (playing) "■ Detener" else "▶ Probar", style = MaterialTheme.typography.labelMedium)
            }
            if (sound) {
                OutlinedButton(onClick = onPick, contentPadding = AlarmButtonPadding, modifier = Modifier.weight(1f)) {
                    VicoFitText("Cambiar", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = onReset, enabled = !isDefault, contentPadding = AlarmButtonPadding,
                    modifier = Modifier.weight(1f)) {
                    VicoFitText("Restablecer", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
