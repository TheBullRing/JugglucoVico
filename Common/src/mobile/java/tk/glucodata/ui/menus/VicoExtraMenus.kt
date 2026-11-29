/*
 * Fase 8 â€” MenÃºs Compose nativos para el path Vico.
 *
 * VicoExtraMenus: diÃ¡logos adicionales del path Vico.
 *
 *  â€¢ VicoNightscoutFollowerDialog  â€” M12b, Seguidor Nightscout
 *  â€¢ VicoLibreViewDialog           â€” M12c, LibreView
 *  â€¢ VicoCalibrationDialog         â€” M3,   CalibraciÃ³n
 *  â€¢ VicoStatsDialog               â€” M5,   EstadÃ­sticas
 *  â€¢ VicoAlarmsDialog              â€” M11,  Alarmas
 */
package tk.glucodata.ui.menus

import android.content.Intent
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

// â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
// M12b â€” Seguidor Nightscout (servidor Xdrip local)
// â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

/**
 * DiÃ¡logo "Seguidor Nightscout" â€” rÃ©plica de [tk.glucodata.Nightscout.show()].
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
                                    Toast.makeText(context, "Puerto SSL no vÃ¡lido (1024â€“65535)", Toast.LENGTH_SHORT).show()
                                intervalNum == null ->
                                    Toast.makeText(context, "Intervalo no vÃ¡lido", Toast.LENGTH_SHORT).show()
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

// â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
// M12c â€” LibreView
// â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

/**
 * DiÃ¡logo LibreView â€” rÃ©plica de [tk.glucodata.Libreview] config.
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
                    label = { Text("Correo electrÃ³nico") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("ContraseÃ±a") },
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

// â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
// M3 â€” CalibraciÃ³n
// â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

/**
 * DiÃ¡logo de calibraciÃ³n â€” rÃ©plica de [tk.glucodata.settings.Calibration.show()].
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
                    text = "CalibraciÃ³n",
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

// â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
// M5 â€” EstadÃ­sticas
// â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

/**
 * DiÃ¡logo de estadÃ­sticas â€” rÃ©plica de [tk.glucodata.Stats].
 */
@Composable
fun VicoStatsDialog(onDismiss: () -> Unit) {
    var days       by remember { mutableStateOf("${Natives.getAnalysedays()}") }
    var useHistory by remember { mutableStateOf(false) } // se pasa a analysedays al confirmar

    Dialog(
        onDismissRequest = onDismiss,
        properties       = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "EstadÃ­sticas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp),
                )

                OutlinedTextField(
                    value = days,
                    onValueChange = { days = it },
                    label = { Text("DÃ­as") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Switch(
                        checked = useHistory,
                        onCheckedChange = { useHistory = it },
                    )
                    Text("Usar historial", modifier = Modifier.padding(start = 12.dp),
                         style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    TextButton(
                        onClick = {
                            val d = days.trim().toIntOrNull()
                            if (d != null && d > 0) {
                                Natives.analysedays(d, useHistory)
                                Natives.makepercentages()
                                tk.glucodata.chart.NativeGraphDataRepository.notifyDataChanged()
                                onDismiss()
                            }
                        },
                    ) { Text("Ver estadÃ­sticas", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

// â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
// M11 â€” Alarmas
// â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

/**
 * DiÃ¡logo de alarmas â€” rÃ©plica de los campos que expone [Natives.setalarms]
 * y [Natives.setAdvancedAlarms].
 */
@Composable
fun VicoAlarmsDialog(onDismiss: () -> Unit) {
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

    // Tonos por alarma. Kinds nativos: 0=baja, 1=alta, 2=valor, 4=pÃ©rdida, 5=muy baja, 6=muy alta.
    val context       = LocalContext.current
    val ringKinds     = remember { intArrayOf(0, 1, 2, 4, 5, 6) }
    val ringUris      = remember {
        mutableStateMapOf<Int, String>().apply {
            ringKinds.forEach { put(it, runCatching { Natives.readring(it) }.getOrNull() ?: "") }
        }
    }
    val ringChanged   = remember { mutableSetOf<Int>() }
    var pendingKind   by remember { mutableIntStateOf(-1) }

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
                ringChanged.add(kind)
            }
        }
    }

    fun ringTitle(kind: Int): String {
        val uri = ringUris[kind].orEmpty()
        if (uri.isEmpty()) return "Predeterminado"
        return try { Notify.mkrings(uri, kind)?.getTitle(context) ?: uri } catch (_: Throwable) { "Desconocido" }
    }

    fun pickRing(kind: Int) {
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
            Toast.makeText(context, "No se encontrÃ³ selector de tonos", Toast.LENGTH_LONG).show()
        }
    }

    fun resetRing(kind: Int) {
        ringUris[kind] = ""
        ringChanged.add(kind)
    }

    fun playRing(kind: Int) {
        try {
            val ring = Notify.mkrings(ringUris[kind].orEmpty(), kind) ?: return
            val dur  = Natives.readalarmduration(kind).takeIf { it > 0 } ?: 5
            Notify.playring(ring, dur, true, false, false, Natives.getalarmdisturb(kind), kind)
        } catch (_: Throwable) {
            Toast.makeText(context, "No se puede reproducir el tono", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) { onDispose { Notify.stopalarm() } }

    val hiRange = if (unit == 1) 4f..20f  else 72f..360f
    val loRange = if (unit == 1) 2f..12f  else 36f..216f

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
                    "Alarmas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp),
                )

                AlarmMasterRow("Alarmas activadas", alarmsOn) { alarmsOn = it; Natives.setUSEALARM(it) }

                if (alarmsOn) {
                    Divider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 6.dp))
                    AlarmSliderSection("Glucosa alta",     unitLabel, hasHigh,  highVal,  hiRange, { hasHigh  = it }) { highVal  = it }
                    if (hasHigh) AlarmRingtoneRow(ringTitle(1), { playRing(1) }, { pickRing(1) }) { resetRing(1) }
                    Divider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                    AlarmSliderSection("Glucosa baja",     unitLabel, hasLow,   lowVal,   loRange, { hasLow   = it }) { lowVal   = it }
                    if (hasLow) AlarmRingtoneRow(ringTitle(0), { playRing(0) }, { pickRing(0) }) { resetRing(0) }
                    Divider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                    AlarmSliderSection("Glucosa muy alta", unitLabel, hasVHigh, vHighVal, hiRange, { hasVHigh = it }) { vHighVal = it }
                    if (hasVHigh) AlarmRingtoneRow(ringTitle(6), { playRing(6) }, { pickRing(6) }) { resetRing(6) }
                    Divider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                    AlarmSliderSection("Glucosa muy baja", unitLabel, hasVLow,  vLowVal,  loRange, { hasVLow  = it }) { vLowVal  = it }
                    if (hasVLow) AlarmRingtoneRow(ringTitle(5), { playRing(5) }, { pickRing(5) }) { resetRing(5) }
                    Divider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                    AlarmMasterRow("Alarma por pÃ©rdida de seÃ±al", hasLoss)  { hasLoss  = it }
                    if (hasLoss) AlarmRingtoneRow(ringTitle(4), { playRing(4) }, { pickRing(4) }) { resetRing(4) }
                    AlarmMasterRow("Alarma al recibir valor",     hasValue) { hasValue = it }
                    if (hasValue) AlarmRingtoneRow(ringTitle(2), { playRing(2) }, { pickRing(2) }) { resetRing(2) }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    TextButton(
                        onClick = {
                            Natives.setalarms(lowVal, highVal, hasLow, hasHigh, hasValue, hasLoss)
                            Natives.setAdvancedAlarms(
                                vLowVal, vHighVal, hasVLow, hasVHigh,
                                false, false, 0f, 0f,
                            )
                            ringChanged.forEach { kind ->
                                val ok = try {
                                    Natives.writering(
                                        kind, ringUris[kind].orEmpty(),
                                        Natives.alarmhassound(kind),
                                        Natives.alarmhasflash(kind),
                                        Natives.alarmhasvibration(kind),
                                    )
                                } catch (_: Throwable) { false }
                                if (!ok) Toast.makeText(context, "No se pudo guardar el tono", Toast.LENGTH_SHORT).show()
                            }
                            onDismiss()
                        },
                    ) { Text("Guardar", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun AlarmRingtoneRow(title: String, onPlay: () -> Unit, onPick: () -> Unit, onDefault: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 52.dp),
    ) {
        Text(
            "Tono: $title",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
        )
        TextButton(onClick = onPlay) { Text("Probar") }
        TextButton(onClick = onPick) { Text("Cambiar") }
        TextButton(onClick = onDefault) { Text("Defecto") }
    }
}



@Composable
private fun AlarmMasterRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    ) {
        Switch(checked = checked, onCheckedChange = onChange)
        Text(label, modifier = Modifier.padding(start = 12.dp),
             style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AlarmSliderSection(
    title: String, unit: String,
    enabled: Boolean, value: Float,
    range: ClosedFloatingPointRange<Float>,
    onToggle: (Boolean) -> Unit,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Switch(checked = enabled, onCheckedChange = onToggle)
            Text(title, modifier = Modifier.padding(start = 12.dp).weight(1f),
                 style = MaterialTheme.typography.bodyMedium)
            if (enabled) {
                val fmt = if (unit == "mmol/L") "%.1f $unit" else "%.0f $unit"
                Text(fmt.format(value), style = MaterialTheme.typography.bodySmall,
                     color = MaterialTheme.colorScheme.primary)
            }
        }
        if (enabled) {
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )
        }
    }
}
