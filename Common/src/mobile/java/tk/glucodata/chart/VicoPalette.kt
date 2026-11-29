/*
 * Paleta de colores del gráfico Vico (equivalente Compose de "Colores" de Ajustes > Pantalla).
 *
 * En NanoVG los colores se cambian tocando un elemento del canvas GL y llamando a
 * Natives.setlastcolor(), algo que no existe en el path Compose. Aquí se guardan los tres
 * colores semánticos que usa el gráfico (en rango, advertencia, crítico) en su propio
 * SharedPreferences, sin tocar ninguna clave de NanoVG.
 *
 * Los valores son estado de Compose: al cambiarlos, gráfico, velocímetro y chips se recomponen.
 */
package tk.glucodata.chart

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import tk.glucodata.Applic

object VicoPalette {
    val DEFAULT_IN_RANGE = Color(0xFF2ECC71)
    val DEFAULT_WARNING  = Color(0xFFF39C12)
    val DEFAULT_CRITICAL = Color(0xFFE74C3C)

    private const val PREFS = "vico_palette"
    private const val KEY_IN_RANGE = "in_range"
    private const val KEY_WARNING  = "warning"
    private const val KEY_CRITICAL = "critical"

    private fun prefs() = Applic.app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun load(key: String, default: Color): Color {
        val p = prefs()
        return if (p.contains(key)) Color(p.getInt(key, default.toArgb())) else default
    }

    /** Verde: glucosa dentro del rango objetivo. */
    var inRange by mutableStateOf(load(KEY_IN_RANGE, DEFAULT_IN_RANGE))
        private set

    /** Naranja: fuera del objetivo pero sin ser crítico. */
    var warning by mutableStateOf(load(KEY_WARNING, DEFAULT_WARNING))
        private set

    /** Rojo: glucosa muy alta o muy baja. */
    var critical by mutableStateOf(load(KEY_CRITICAL, DEFAULT_CRITICAL))
        private set

    fun updateInRange(c: Color) { inRange = c; prefs().edit().putInt(KEY_IN_RANGE, c.toArgb()).apply() }
    fun updateWarning(c: Color) { warning = c; prefs().edit().putInt(KEY_WARNING, c.toArgb()).apply() }
    fun updateCritical(c: Color) { critical = c; prefs().edit().putInt(KEY_CRITICAL, c.toArgb()).apply() }

    fun reset() {
        inRange = DEFAULT_IN_RANGE
        warning = DEFAULT_WARNING
        critical = DEFAULT_CRITICAL
        prefs().edit().clear().apply()
    }
}
