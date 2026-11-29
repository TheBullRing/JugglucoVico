/*
 * Fase 8 — Diálogos Compose restantes de Ajustes del path Vico:
 *
 *  • VicoFloatingDialog   — réplica de tk.glucodata.FloatingConfig (glucosa flotante:
 *                           activar, tamaño de fuente, colores, transparencia, táctil, hora, "encima")
 *  • VicoLogDialog        — réplica de settings/LogConfig (registro de trace.log y logcat);
 *                           solo útil en compilaciones con BuildConfig.doLog
 *  • VicoSchedulesDialog  — réplica de Settings.scheduleProfiles/changeProfile (programación de
 *                           perfiles de alarma por hora, máximo 10)
 *  • VicoThemeDialog      — réplica de settings/SelectTheme (tema, forma y radio de los botones)
 *  • VicoLanguageRow      — réplica del spinner de idioma de Settings (AppCompatDelegate)
 *
 * Mismas llamadas Natives que el NanoVG para que ambos paths compartan datos. Los miembros
 * package-private de Floating se alcanzan mediante tk.glucodata.VicoFloatingBridge.
 *
 * "Colores" (SetColors): Natives.setlastcolor solo actúa sobre el elemento "tocado" del canvas GL de
 * NanoVG, que no existe en el path Compose; VicoColorsDialog edita en su lugar VicoPalette.
 */
package tk.glucodata.ui.menus

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.view.ContextThemeWrapper
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.os.LocaleListCompat
import java.util.Locale
import kotlin.math.roundToInt
import tk.glucodata.Applic
import tk.glucodata.DynamicThemeUtils
import tk.glucodata.MainActivity
import tk.glucodata.Natives
import tk.glucodata.Notify
import tk.glucodata.NumAlarm
import tk.glucodata.VicoFloatingBridge
import tk.glucodata.chart.VicoPalette
import tk.glucodata.settings.AppTheme
import androidx.compose.ui.graphics.Color as ComposeColor

// ─────────────────────────────────────────────────────────────────────────────
// Utilidades compartidas
// ─────────────────────────────────────────────────────────────────────────────

/** Marco estándar: título, cuerpo desplazable y fila de botones a la derecha. */
@Composable
internal fun AppearancePanel(
    title: String,
    onDismiss: () -> Unit,
    buttons: @Composable RowScope.() -> Unit,
    body: @Composable ColumnScope.() -> Unit,
) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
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
                    title,
                    style      = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier   = Modifier.padding(bottom = 8.dp),
                )
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = body,
                )
                Row(
                    modifier              = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    content               = buttons,
                )
            }
        }
    }
}

@Composable
internal fun AppearanceCheck(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled) { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange, enabled = enabled)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun AppearanceLabel(text: String) {
    Text(
        text, style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
    )
}

/** Selector de color HSV con tres deslizadores (sustituye a AmbilWarnaDialog). */
@Composable
internal fun VicoColorPicker(initial: Int, onColorChange: (Int) -> Unit) {
    val init  = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) } }
    val alpha = remember { android.graphics.Color.alpha(initial) }
    var hue by remember { mutableFloatStateOf(init[0]) }
    var sat by remember { mutableFloatStateOf(init[1]) }
    var value by remember { mutableFloatStateOf(init[2]) }

    fun current(): Int = android.graphics.Color.HSVToColor(alpha, floatArrayOf(hue, sat, value))

    Box(
        Modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(ComposeColor(current() or 0xFF000000.toInt()))
            .border(1.dp, MaterialTheme.colorScheme.outline),
    )
    Text("Tono", style = MaterialTheme.typography.labelSmall)
    Slider(value = hue, onValueChange = { hue = it; onColorChange(current()) }, valueRange = 0f..359.9f,
        modifier = Modifier.fillMaxWidth())
    Text("Saturación", style = MaterialTheme.typography.labelSmall)
    Slider(value = sat, onValueChange = { sat = it; onColorChange(current()) }, valueRange = 0f..1f,
        modifier = Modifier.fillMaxWidth())
    Text("Brillo", style = MaterialTheme.typography.labelSmall)
    Slider(value = value, onValueChange = { value = it; onColorChange(current()) }, valueRange = 0f..1f,
        modifier = Modifier.fillMaxWidth())
}

// ─────────────────────────────────────────────────────────────────────────────
// Glucosa flotante
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun VicoFloatingDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val act     = context as? MainActivity
    val metrics = context.resources.displayMetrics

    val maxFont = remember { maxOf(5, metrics.heightPixels * 7 / 10) }
    var active       by remember { mutableStateOf(Natives.getfloatglucose()) }
    var editBackground by remember { mutableStateOf(true) }
    var transparent  by remember {
        mutableStateOf(android.graphics.Color.alpha(Natives.getfloatingbackground()) != 0xFF)
    }
    var touchable    by remember { mutableStateOf(Natives.getfloatingTouchable()) }
    var showTime     by remember { mutableStateOf(VicoFloatingBridge.getShowTime()) }
    var above        by remember { mutableStateOf(!Natives.gethidefloatinJuggluco()) }
    var showHelp     by remember { mutableStateOf(false) }
    var font         by remember {
        val cur = Natives.getfloatingFontsize()
        val start = if (cur < 5 || cur > (metrics.heightPixels * 0.8).toInt()) Notify.glucosesize else cur.toFloat()
        mutableFloatStateOf(start.coerceIn(5f, maxFont.toFloat()))
    }

    // Como en FloatingConfig: si la glucosa flotante está "oculta" dentro de Juggluco se muestra
    // mientras se configura y se retira al cerrar.
    DisposableEffect(Unit) {
        if (Natives.gethidefloatinJuggluco()) runCatching { VicoFloatingBridge.ensureFloating() }
        onDispose {
            if (Natives.gethidefloatinJuggluco()) runCatching { VicoFloatingBridge.removeFloating() }
        }
    }

    AppearancePanel(
        title = "Glucosa flotante",
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = { showHelp = true }) { Text("Ayuda") }
            TextButton(onClick = onDismiss) { Text("Cerrar", fontWeight = FontWeight.Bold) }
        },
    ) {
        AppearanceCheck("Activa", active) {
            active = it
            act?.let { a -> tk.glucodata.Floating.setfloatglucose(a, it) }
        }

        AppearanceLabel("Tamaño de fuente: ${font.roundToInt()}")
        Slider(
            value = font,
            onValueChange = { font = it },
            onValueChangeFinished = { act?.let { a -> VicoFloatingBridge.setFontSize(a, font.roundToInt()) } },
            valueRange = 5f..maxFont.toFloat(),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = !editBackground, onClick = { editBackground = false })
            Text("Primer plano", modifier = Modifier.padding(end = 16.dp))
            RadioButton(selected = editBackground, onClick = { editBackground = true })
            Text("Fondo")
        }

        if (editBackground) {
            AppearanceCheck("Transparente", transparent) {
                transparent = it
                VicoFloatingBridge.setBackgroundTransparent(it)
            }
        }
        if (!(editBackground && transparent)) {
            androidx.compose.runtime.key(editBackground, transparent) {
                VicoColorPicker(
                    initial = VicoFloatingBridge.getColor(editBackground),
                    onColorChange = { VicoFloatingBridge.setColor(editBackground, it) },
                )
            }
        }

        AppearanceCheck("Táctil", touchable) {
            touchable = it
            VicoFloatingBridge.setTouchable(it)
        }
        AppearanceCheck("Mostrar la hora", showTime) {
            showTime = it
            act?.let { a -> VicoFloatingBridge.setShowTime(a, it) }
        }
        AppearanceCheck("Encima de Juggluco", above) {
            above = it
            Natives.sethidefloatinJuggluco(!it)
        }
    }

    if (showHelp) {
        VicoHtmlHelpDialog("Glucosa flotante", context.getString(tk.glucodata.R.string.floatingconfig)) {
            showHelp = false
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Registro (logging)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun VicoLogDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var refresh    by remember { mutableIntStateOf(0) }
    var logOn      by remember { mutableStateOf(Natives.islogging()) }
    var logcatOn   by remember { mutableStateOf(Natives.islogcat()) }
    var showHelp   by remember { mutableStateOf(false) }

    @Suppress("UNUSED_EXPRESSION") refresh
    val logSize    = Natives.getLogfilesize()
    val logcatSize = Natives.getLogcatfilesize()

    fun saveRequest(filename: String, request: Int) {
        val a = context as? MainActivity ?: return
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_TITLE, filename)
            putExtra(Intent.EXTRA_LOCAL_ONLY, true)
        }
        try {
            @Suppress("DEPRECATION")
            a.startActivityForResult(intent, request)
        } catch (_: Throwable) {
            Toast.makeText(context, "No se pudo abrir el selector de archivos", Toast.LENGTH_SHORT).show()
        }
    }

    AppearancePanel(
        title = "Registro",
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = { showHelp = true }) { Text("Ayuda") }
            TextButton(onClick = onDismiss) { Text("Cerrar", fontWeight = FontWeight.Bold) }
        },
    ) {
        AppearanceLabel("trace.log")
        AppearanceCheck("Activar registro", logOn) { logOn = it; Natives.dolog(it) }
        Text("Tamaño del archivo: $logSize", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { Natives.zeroLog(); refresh++ }, modifier = Modifier.weight(1f)) {
                VicoFitText("Borrar")
            }
            OutlinedButton(
                onClick = { saveRequest("trace.log", MainActivity.REQUEST_SAVE_LOG) },
                modifier = Modifier.weight(1f),
            ) { VicoFitText("Guardar") }
        }

        AppearanceLabel("logcat")
        AppearanceCheck("Activar registro", logcatOn) { logcatOn = it; Natives.dologcat(it) }
        Text("Tamaño del archivo: $logcatSize", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { Natives.zeroLogcat(); refresh++ }, modifier = Modifier.weight(1f)) {
                VicoFitText("Borrar")
            }
            OutlinedButton(
                onClick = { saveRequest("logcat.txt", MainActivity.REQUEST_SAVE_LOGCAT) },
                modifier = Modifier.weight(1f),
            ) { VicoFitText("Guardar") }
        }
    }

    if (showHelp) {
        VicoHtmlHelpDialog("Registro", context.getString(tk.glucodata.R.string.loghelp)) { showHelp = false }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Programación de perfiles de alarma
// ─────────────────────────────────────────────────────────────────────────────

private const val MAX_SCHEDULES = 10
private const val NR_PROFILES = 6

internal fun vicoProfileName(index: Int): String = if (index == 0) "Predeterminado" else "Perfil $index"

private fun fmtHm(min: Int): String = "%02d:%02d".format(Locale.US, min / 60, min % 60)

/** Lista de cambios automáticos de perfil de alarma ("HH:MM → Perfil n"). */
@Composable
fun VicoSchedulesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var entries  by remember { mutableStateOf(readSchedules()) }
    // -2 = cerrado, -1 = nueva, >=0 = editar esa posición.
    var editing  by remember { mutableIntStateOf(-2) }
    var showHelp by remember { mutableStateOf(false) }

    AppearancePanel(
        title = "Programación de perfiles",
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = { showHelp = true }) { Text("Ayuda") }
            TextButton(onClick = {
                if (entries.size >= MAX_SCHEDULES) {
                    Toast.makeText(context, "Demasiadas programaciones", Toast.LENGTH_LONG).show()
                } else editing = -1
            }) { Text("Nueva") }
            TextButton(onClick = onDismiss) { Text("Cerrar", fontWeight = FontWeight.Bold) }
        },
    ) {
        if (entries.isEmpty()) {
            Text("No hay programaciones.", style = MaterialTheme.typography.bodyMedium)
        }
        entries.forEachIndexed { i, (min, profile) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editing = i }
                    .padding(vertical = 10.dp),
            ) {
                Text("${fmtHm(min)}   →   ${vicoProfileName(profile)}", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }

    if (editing != -2) {
        ScheduleEditDialog(
            index = editing,
            existing = entries.getOrNull(editing),
            onDone = { entries = readSchedules(); editing = -2 },
            onCancel = { editing = -2 },
        )
    }
    if (showHelp) {
        VicoHtmlHelpDialog("Programación", context.getString(tk.glucodata.R.string.schedulehelp)) { showHelp = false }
    }
}

private fun readSchedules(): List<Pair<Int, Int>> =
    (0 until Natives.nrScheduledProfiles()).map { i ->
        val mp = Natives.getScheduleProfile(i)
        mp[0].toInt() to mp[1].toInt()
    }

@Composable
private fun ScheduleEditDialog(
    index: Int,
    existing: Pair<Int, Int>?,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    var minutes  by remember { mutableIntStateOf(existing?.first ?: 8 * 60) }
    var profile  by remember { mutableIntStateOf(existing?.second ?: 0) }
    var menuOpen by remember { mutableStateOf(false) }

    AppearancePanel(
        title = if (existing != null) "Editar programación" else "Nueva programación",
        onDismiss = onCancel,
        buttons = {
            if (existing != null) {
                TextButton(onClick = {
                    Natives.removeScheduleProfile(index)
                    runCatching { NumAlarm.handlealarm(Applic.app) }
                    onDone()
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            }
            TextButton(onClick = onCancel) { Text("Cancelar") }
            TextButton(onClick = {
                val r = Natives.setScheduleProfile(if (existing != null) index else -1, minutes, profile)
                if (r >= 0) {
                    runCatching { NumAlarm.handlealarm(Applic.app) }
                    onDone()
                } else {
                    Toast.makeText(context, "Demasiadas programaciones", Toast.LENGTH_SHORT).show()
                }
            }) { Text("Guardar", fontWeight = FontWeight.Bold) }
        },
    ) {
        AppearanceLabel("Hora")
        OutlinedButton(
            onClick = {
                TimePickerDialog(
                    context,
                    { _, h, m -> minutes = h * 60 + m },
                    minutes / 60, minutes % 60, true,
                ).show()
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(fmtHm(minutes)) }

        AppearanceLabel("Perfil")
        Column {
            OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                VicoFitText(vicoProfileName(profile))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                for (p in 0 until NR_PROFILES) {
                    DropdownMenuItem(
                        text = { Text(vicoProfileName(p)) },
                        onClick = { profile = p; menuOpen = false },
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Tema
// ─────────────────────────────────────────────────────────────────────────────

/** Radio (dp) y forma por defecto de los botones de un tema, como `SelectTheme.selectTheme`. */
private fun themeButtonDefaults(context: Context, theme: AppTheme, fallbackRadius: Int, fallbackOval: Boolean): Pair<Int, Boolean> {
    return try {
        val ctx = ContextThemeWrapper(context, theme.styleResId)
        val ta = ctx.obtainStyledAttributes(
            intArrayOf(tk.glucodata.R.attr.buttonCornerRadius, tk.glucodata.R.attr.themedButtonBackground),
        )
        try {
            val px = ta.getDimensionPixelSize(0, -1)
            val dp = if (px >= 0) (px / ctx.resources.displayMetrics.density + 0.5f).toInt() else fallbackRadius
            val oval = ta.getResourceId(1, 0) == tk.glucodata.R.drawable.button_oval
            dp.coerceIn(0, 25) to oval
        } finally {
            ta.recycle()
        }
    } catch (_: Throwable) {
        fallbackRadius to fallbackOval
    }
}

@Composable
fun VicoThemeDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val themes  = remember { AppTheme.values() }
    var selected by remember { mutableIntStateOf(Natives.getTheme().takeIf { it in themes.indices } ?: 0) }
    var radius   by remember { mutableIntStateOf(Natives.getradius().coerceIn(0, 25)) }
    var oval     by remember { mutableStateOf(Natives.getisOval()) }
    var showHelp by remember { mutableStateOf(false) }

    val shapeEditable = themes[selected] != AppTheme.DEFAULT

    fun choose(theme: AppTheme) {
        val idx = themes.indexOf(theme)
        if (idx == selected) return
        selected = idx
        val (r, o) = themeButtonDefaults(context, theme, radius, oval)
        radius = r
        oval = o
    }

    @Composable
    fun group(title: String, dark: Boolean) {
        AppearanceLabel(title)
        AppTheme.getThemesByGroup(dark).forEach { theme ->
            val swatch = remember(theme) {
                runCatching {
                    val ctx = ContextThemeWrapper(context, theme.styleResId)
                    DynamicThemeUtils.resolveAttributeColor(
                        ctx, android.R.attr.windowBackground,
                        if (theme.isDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE,
                    ) or 0xFF000000.toInt()
                }.getOrDefault(if (theme.isDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
            Row(
                modifier = Modifier.fillMaxWidth().clickable { choose(theme) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = themes[selected] == theme, onClick = { choose(theme) })
                Box(
                    Modifier.size(20.dp)
                        .background(ComposeColor(swatch))
                        .border(1.dp, MaterialTheme.colorScheme.outline),
                )
                Spacer(Modifier.width(8.dp))
                Text(theme.toString(), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    AppearancePanel(
        title = "Tema",
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = { showHelp = true }) { Text("Ayuda") }
            TextButton(onClick = onDismiss) { Text("Cancelar") }
            TextButton(onClick = {
                Natives.setradius(radius)
                Natives.setisOval(oval)
                Natives.setTheme(selected)
                onDismiss()
                (context as? android.app.Activity)?.recreate()
            }) { Text("Aplicar", fontWeight = FontWeight.Bold) }
        },
    ) {
        Text(themes[selected].toString(), style = MaterialTheme.typography.titleMedium)

        AppearanceLabel("Forma de los botones")
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = !oval, onClick = { if (shapeEditable) oval = false }, enabled = shapeEditable)
            Text("Rectángulo", modifier = Modifier.padding(end = 16.dp))
            RadioButton(selected = oval, onClick = { if (shapeEditable) oval = true }, enabled = shapeEditable)
            Text("Óvalo")
        }
        Text("Radio: ${radius}dp", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = radius.toFloat(),
            onValueChange = { radius = it.roundToInt() },
            valueRange = 0f..25f,
            enabled = shapeEditable && !oval,
            modifier = Modifier.fillMaxWidth(),
        )

        group("Oscuros", dark = true)
        group("Claros", dark = false)
    }

    if (showHelp) {
        VicoHtmlHelpDialog("Tema", context.getString(tk.glucodata.R.string.themes)) { showHelp = false }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Idioma
// ─────────────────────────────────────────────────────────────────────────────

private val SUPPORTED_LANGUAGES = listOf(
    "ar", "az", "be", "de", "en", "es", "fa", "fr", "hi", "it", "ja",
    "ko", "nl", "pl", "pt", "ru", "sv", "tr", "uk", "uz", "zh",
)

/** Selector de idioma de la app (0 = idioma del sistema). Cambiarlo recrea la actividad. */
@Composable
internal fun VicoLanguageRow() {
    val current = remember {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) 0
        else (SUPPORTED_LANGUAGES.indexOf(locales.get(0)?.language) + 1).coerceAtLeast(0)
    }
    var menuOpen by remember { mutableStateOf(false) }

    fun label(index: Int): String =
        if (index == 0) "Idioma del sistema"
        else Locale.forLanguageTag(SUPPORTED_LANGUAGES[index - 1]).let {
            it.getDisplayName(it).replaceFirstChar { c -> c.uppercase() }
        }

    Column {
        AppearanceLabel("Idioma")
        OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
            VicoFitText(label(current))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            for (i in 0..SUPPORTED_LANGUAGES.size) {
                DropdownMenuItem(
                    text = { Text(label(i)) },
                    onClick = {
                        menuOpen = false
                        if (i != current) {
                            AppCompatDelegate.setApplicationLocales(
                                if (i == 0) LocaleListCompat.getEmptyLocaleList()
                                else LocaleListCompat.forLanguageTags(SUPPORTED_LANGUAGES[i - 1]),
                            )
                        }
                    },
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Colores
// ─────────────────────────────────────────────────────────────────────────────

/** Edita los tres colores semánticos del gráfico Vico ([VicoPalette]). */
@Composable
fun VicoColorsDialog(onDismiss: () -> Unit) {
    // 0 = en rango, 1 = advertencia, 2 = crítico
    var selected by remember { mutableIntStateOf(0) }
    // Se incrementa al restablecer para que el selector HSV se reinicie con el color por defecto.
    var resetCount by remember { mutableIntStateOf(0) }

    val names  = listOf("En rango", "Advertencia", "Crítico")
    val colors = listOf(VicoPalette.inRange, VicoPalette.warning, VicoPalette.critical)

    AppearancePanel(
        title = "Colores",
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = { VicoPalette.reset(); resetCount++ }) { Text("Restablecer") }
            TextButton(onClick = onDismiss) { Text("Cerrar", fontWeight = FontWeight.Bold) }
        },
    ) {
        Text(
            "Colores del gráfico, del velocímetro y de los indicadores de glucosa.",
            style = MaterialTheme.typography.bodyMedium,
        )
        names.forEachIndexed { i, name ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { selected = i },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == i, onClick = { selected = i })
                Box(
                    Modifier.size(20.dp)
                        .background(colors[i])
                        .border(1.dp, MaterialTheme.colorScheme.outline),
                )
                Spacer(Modifier.width(8.dp))
                Text(name, style = MaterialTheme.typography.bodyMedium)
            }
        }
        androidx.compose.runtime.key(selected, resetCount) {
            VicoColorPicker(
                initial = colors[selected].toArgb(),
                onColorChange = {
                    val c = ComposeColor(it)
                    when (selected) {
                        0 -> VicoPalette.updateInRange(c)
                        1 -> VicoPalette.updateWarning(c)
                        else -> VicoPalette.updateCritical(c)
                    }
                },
            )
        }
    }
}
