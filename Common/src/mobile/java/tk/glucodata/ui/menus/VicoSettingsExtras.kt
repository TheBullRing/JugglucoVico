/*
 * Fase 8 — Ajustes > Etiquetas numéricas y Ajustes > Pantalla del path Compose/Vico,
 * más un diálogo de ayuda HTML reutilizable.
 *
 *  • VicoLabelsDialog   — réplica de tk.glucodata.settings.LabelsClass (lista de etiquetas,
 *                         alta/edición con peso y redondeo, borrar la última, etiqueta de comida)
 *  • VicoDisplayDialog  — réplica de Settings.displaysettings() (rangos, escala manual, umbral,
 *                         predicción Dexcom, eje de glucosa a la izquierda, formato de hora…)
 *  • VicoHtmlHelpDialog — texto de ayuda HTML (R.string.*help) con enlaces pulsables
 *
 * Mismas llamadas Natives que el NanoVG para que ambos paths compartan datos.
 */
package tk.glucodata.ui.menus

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import java.math.BigDecimal
import tk.glucodata.Applic
import tk.glucodata.Natives

private fun fmtNum(v: Float): String =
    try { BigDecimal(v.toString()).stripTrailingZeros().toPlainString() }
    catch (_: Throwable) { v.toString() }

private fun parseNum(text: String): Float? = text.trim().replace(',', '.').toFloatOrNull()

// ─────────────────────────────────────────────────────────────────────────────
// Ayuda HTML
// ─────────────────────────────────────────────────────────────────────────────

/** Diálogo con un texto de ayuda HTML (los `R.string.*help` son CDATA con `<p>`, `<a>`, `<ul>`…). */
@Composable
internal fun VicoHtmlHelpDialog(title: String, html: String, onClose: () -> Unit) {
    val linkColor = MaterialTheme.colorScheme.primary
    val text: AnnotatedString = remember(html, linkColor) {
        AnnotatedString.fromHtml(
            htmlString = html,
            linkStyles = TextLinkStyles(
                style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
            ),
        )
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(text, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Cerrar") } },
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Etiquetas numéricas
// ─────────────────────────────────────────────────────────────────────────────

private const val MAX_LABELS = 40

/**
 * Etiquetas numéricas (para glucosa capilar, comidas, insulina…). La última etiqueta de la lista
 * nativa es reservada y no se muestra; las nuevas se insertan justo antes de ella.
 */
@Composable
fun VicoLabelsDialog(onDismiss: () -> Unit) {
    val context      = LocalContext.current
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    val garmin       = remember { runCatching { Natives.gethasgarmin() }.getOrDefault(false) }
    val fixedLabels  = remember { runCatching { Natives.staticnum() }.getOrDefault(false) }
    var labels       by remember { mutableStateOf(Natives.getLabels()?.toList() ?: emptyList()) }
    var mealVar      by remember { mutableIntStateOf(runCatching { Natives.getmealvar().toInt() }.getOrDefault(0)) }
    var mealMenu     by remember { mutableStateOf(false) }
    // -2 = cerrado, -1 = nueva, >=0 = editar esa posición.
    var editing      by remember { mutableIntStateOf(-2) }
    var askDelete    by remember { mutableStateOf(false) }
    var showHelp     by remember { mutableStateOf(false) }

    fun refresh() {
        labels = Natives.getLabels()?.toList() ?: emptyList()
        mealVar = runCatching { Natives.getmealvar().toInt() }.getOrDefault(0)
    }

    fun close() {
        // Igual que LabelsClass: avisa a los espejos/relojes si las etiquetas deben compartirse.
        runCatching {
            if (Natives.shouldsendlabels()) {
                Applic.wakemirrors()
                Applic.app.sendlabels()
            }
        }
        onDismiss()
    }

    val visible = labels.dropLast(1)

    Dialog(
        onDismissRequest = { close() },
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
                    "Etiquetas numéricas",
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
                    // Etiqueta por defecto del menú de comida
                    Text("Etiqueta de comida", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column {
                        OutlinedButton(
                            onClick = { mealMenu = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) { VicoFitText(labels.getOrNull(mealVar) ?: "—", style = MaterialTheme.typography.bodyMedium) }
                        DropdownMenu(expanded = mealMenu, onDismissRequest = { mealMenu = false }) {
                            labels.forEachIndexed { i, name ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = {
                                        mealVar = i
                                        runCatching { Natives.setmealvar(i.toByte()) }
                                        mealMenu = false
                                    },
                                )
                            }
                        }
                    }

                    Text(
                        "Etiquetas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    visible.forEachIndexed { i, name ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { editing = i },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Text(
                                name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                            )
                        }
                    }
                    if (visible.isEmpty()) {
                        Text("No hay etiquetas.", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Fila de acciones: tres botones de texto corto + Cerrar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { showHelp = true }) { Text("Ayuda") }
                    if (!fixedLabels) {
                        if (visible.isNotEmpty()) {
                            TextButton(onClick = { askDelete = true }) {
                                Text("Borrar última", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (visible.size < MAX_LABELS) {
                            TextButton(onClick = { editing = -1 }) { Text("Nueva") }
                        }
                    }
                    TextButton(onClick = { close() }) { Text("Cerrar", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (editing != -2) {
        val pos = editing
        LabelEditDialog(
            initialName   = if (pos >= 0) labels.getOrElse(pos) { "" } else "",
            initialPrec   = if (pos >= 0 && garmin) fmtNum(Natives.getprec(pos)) else "",
            initialWeight = if (pos >= 0) fmtNum(Natives.getweight(pos)) else "",
            garmin        = garmin,
            canSave       = !fixedLabels,
            onCancel      = { editing = -2 },
            onSave        = { name, prec, weight ->
                val target = if (pos >= 0) pos else labels.size - 1
                if (weight > 0f) {
                    Toast.makeText(context, "Peso usado: ${fmtNum(weight)}", Toast.LENGTH_LONG).show()
                }
                if (Natives.setlabel(target, name, prec, weight)) {
                    editing = -2
                    refresh()
                } else {
                    Toast.makeText(context, "«$name» es demasiado largo", Toast.LENGTH_SHORT).show()
                }
            },
        )
    }

    if (askDelete) {
        val nr = labels.size - 2
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("¿Eliminar etiqueta?") },
            text = { Text(labels.getOrElse(nr) { "" }) },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    if (nr >= 0) {
                        runCatching { Natives.setnrlabel(nr) }
                        refresh()
                    }
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Cancelar") } },
        )
    }

    if (showHelp) {
        VicoHtmlHelpDialog("Etiquetas numéricas", context.getString(tk.glucodata.R.string.labelhelp)) {
            showHelp = false
        }
    }
}

@Composable
private fun LabelEditDialog(
    initialName: String,
    initialPrec: String,
    initialWeight: String,
    garmin: Boolean,
    canSave: Boolean,
    onCancel: () -> Unit,
    onSave: (name: String, prec: Float, weight: Float) -> Unit,
) {
    val context = LocalContext.current
    var name   by remember { mutableStateOf(initialName) }
    var prec   by remember { mutableStateOf(initialPrec) }
    var weight by remember { mutableStateOf(initialWeight) }
    var showHelp by remember { mutableStateOf(false) }

    val precValue   = if (garmin) parseNum(prec) else 0f
    val weightValue = if (weight.isBlank()) 0f else parseNum(weight)
    val valid = name.isNotBlank() && precValue != null && weightValue != null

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
                Text("Etiqueta", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (garmin) {
                    OutlinedTextField(
                        value = prec,
                        onValueChange = { prec = it },
                        label = { Text("Redondear a") },
                        singleLine = true,
                        isError = precValue == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it },
                    label = { Text("Peso") },
                    singleLine = true,
                    isError = weightValue == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showHelp = true }) { Text("Ayuda") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onCancel) { Text("Cancelar") }
                    if (canSave) {
                        TextButton(
                            enabled = valid,
                            onClick = { onSave(name.trim(), precValue ?: 0f, weightValue ?: 0f) },
                        ) { Text("Guardar", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    if (showHelp) {
        VicoHtmlHelpDialog("Etiqueta", context.getString(tk.glucodata.R.string.newlabelhelp)) { showHelp = false }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Pantalla
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Ajustes de pantalla: rango del gráfico y rango objetivo, escala manual, umbral, predicción de
 * Dexcom, eje de glucosa a la izquierda, formato de hora y valor actual fijo. Los rangos y el
 * umbral se aplican al cerrar, como en `displaysettings()`.
 */
@Composable
fun VicoDisplayDialog(onDismiss: () -> Unit, onNavigateTo: ((VicoMenuState) -> Unit)? = null) {
    val context      = LocalContext.current
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    val mmol         = remember { Natives.getunit() == 1 }
    val unitLabel    = if (mmol) "mmol/L" else "mg/dL"

    var graphLow   by remember { mutableStateOf(fmtNum(Natives.graphlow())) }
    var graphHigh  by remember { mutableStateOf(fmtNum(Natives.graphhigh())) }
    var targetLow  by remember { mutableStateOf(fmtNum(Natives.targetlow())) }
    var targetHigh by remember { mutableStateOf(fmtNum(Natives.targethigh())) }
    var threshold  by remember { mutableStateOf(fmtNum(Natives.getthreshold())) }
    // En NanoVG la casilla "escala manual" está marcada cuando fixatex/fixatey (automático) es false.
    var manualX    by remember { mutableStateOf(!Natives.getfixatex()) }
    var manualY    by remember { mutableStateOf(!Natives.getfixatey()) }
    var dexFuture  by remember { mutableStateOf(Natives.getdexcomPredict()) }
    var levelLeft  by remember { mutableStateOf(Natives.getlevelleft()) }
    var hour12     by remember { mutableStateOf(!Natives.gethour24()) }
    var clampNow   by remember { mutableStateOf(Natives.getcurrentRelative()) }
    var showHelp   by remember { mutableStateOf(false) }

    val gl = parseNum(graphLow);  val gh = parseNum(graphHigh)
    val tl = parseNum(targetLow); val th = parseNum(targetHigh)
    val thr = parseNum(threshold)
    val valid = gl != null && gh != null && tl != null && th != null && thr != null &&
        gl < gh && tl < th && thr in 0f..0.8f

    fun persist() {
        if (!valid) return
        if (thr!! != Natives.getthreshold()) Natives.setthreshold(thr)
        Natives.setfixatex(!manualX)
        Natives.setfixatey(!manualY)
        Natives.setGraphRange(gl!!, gh!!)
        Natives.setTargetRange(tl!!, th!!)
        tk.glucodata.chart.NativeGraphDataRepository.notifyDataChanged()
    }

    fun saveAndClose() {
        persist()
        onDismiss()
    }

    // Tema, Colores e IOB sustituyen este diálogo: se guardan antes los valores editados.
    fun saveAndGo(next: VicoMenuState) {
        persist()
        onNavigateTo?.invoke(next)
    }

    Dialog(
        onDismissRequest = { saveAndClose() },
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
                    "Pantalla",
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
                    RangeRow("Rango del gráfico ($unitLabel)", graphLow, { graphLow = it }, graphHigh, { graphHigh = it },
                        isError = gl == null || gh == null || (gl != null && gh != null && gl >= gh))
                    RangeRow("Rango objetivo ($unitLabel)", targetLow, { targetLow = it }, targetHigh, { targetHigh = it },
                        isError = tl == null || th == null || (tl != null && th != null && tl >= th))

                    OutlinedTextField(
                        value = threshold,
                        onValueChange = { threshold = it },
                        label = { Text("Umbral (0,0 – 0,8)", maxLines = 1) },
                        singleLine = true,
                        isError = thr == null || thr !in 0f..0.8f,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text("Escala manual", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    DisplayCheck("Tiempo", manualX) { manualX = it }
                    DisplayCheck("Glucosa", manualY) { manualY = it }

                    DisplayCheck("Predicción de Dexcom", dexFuture) {
                        dexFuture = it; Natives.setdexcomPredict(it)
                    }
                    DisplayCheck("Eje de glucosa a la izquierda", levelLeft) {
                        levelLeft = it; Natives.setlevelleft(it)
                        tk.glucodata.chart.NativeGraphDataRepository.notifyDataChanged()
                    }
                    DisplayCheck("Reloj de 12 horas", hour12) {
                        hour12 = it; Applic.sethour24(!it)
                        tk.glucodata.chart.NativeGraphDataRepository.notifyDataChanged()
                    }
                    DisplayCheck("Fijar el valor actual en el borde", clampNow) {
                        clampNow = it; Natives.setcurrentRelative(it)
                    }

                    VicoLanguageRow()

                    if (onNavigateTo != null) {
                        OutlinedButton(
                            onClick = { saveAndGo(VicoMenuState.Theme) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { VicoFitText("Tema") }
                        OutlinedButton(
                            onClick = { saveAndGo(VicoMenuState.Colors) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { VicoFitText("Colores") }
                        OutlinedButton(
                            onClick = { saveAndGo(VicoMenuState.Iob) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { VicoFitText("IOB") }
                    }

                    if (!valid) {
                        Text(
                            "Revisa los valores marcados: no se guardarán los rangos hasta que sean válidos.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { showHelp = true }) { Text("Ayuda") }
                    TextButton(onClick = { saveAndClose() }) { Text("Cerrar", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (showHelp) {
        VicoHtmlHelpDialog("Pantalla", context.getString(tk.glucodata.R.string.displayhelp)) { showHelp = false }
    }
}

@Composable
private fun RangeRow(
    label: String,
    low: String, onLow: (String) -> Unit,
    high: String, onHigh: (String) -> Unit,
    isError: Boolean,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = low, onValueChange = onLow, singleLine = true, isError = isError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            Text("–")
            OutlinedTextField(
                value = high, onValueChange = onHigh, singleLine = true, isError = isError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DisplayCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
