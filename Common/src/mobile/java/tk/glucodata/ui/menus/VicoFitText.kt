/*
 * Fase 8 — Texto de botón de una sola línea para los menús Compose del path Vico.
 */
package tk.glucodata.ui.menus

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * Texto que nunca salta de línea: si no cabe en el ancho disponible reduce el tamaño de
 * fuente un 7 % cada vez hasta que cabe (mínimo [minFontSize]); como último recurso
 * se corta con elipsis. Pensado para etiquetas de botones en filas con `weight(1f)`,
 * cuyo ancho depende del idioma y del tamaño de pantalla.
 */
@Composable
internal fun VicoFitText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    minFontSize: TextUnit = 10.sp,
) {
    val baseSize = if (style.fontSize.isSpecified) style.fontSize else 14.sp
    var fontSize by remember(text, baseSize) { mutableStateOf(baseSize) }
    Text(
        text       = text,
        modifier   = modifier,
        color      = color,
        fontWeight = fontWeight,
        textAlign  = textAlign,
        style      = style.copy(fontSize = fontSize),
        maxLines   = 1,
        softWrap   = false,
        overflow   = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (result.didOverflowWidth && fontSize.value > minFontSize.value) {
                fontSize = (fontSize.value * 0.93f).coerceAtLeast(minFontSize.value).sp
            }
        },
    )
}
