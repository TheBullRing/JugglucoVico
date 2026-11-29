/*
 * Puente público Java → Compose para la configuración de la glucosa flotante del path Vico.
 *
 * Floating.setbackgroundcolor/setforegroundcolor/makefloat son package-private, así que
 * Kotlin (paquete tk.glucodata.ui.menus) no puede llamarlos directamente. Este fichero NUEVO
 * vive en el paquete tk.glucodata (igual que VicoSensorBridge) y replica lo que hace
 * FloatingConfig.java sin modificar ningún fichero NanoVG.
 */
package tk.glucodata;

public final class VicoFloatingBridge {
    private VicoFloatingBridge() {}

    /** Color de fondo (background=true) o de texto (false), tal y como lo guarda Natives. */
    public static int getColor(boolean background) {
        return background ? Natives.getfloatingbackground() : Natives.getfloatingforeground();
    }

    /** Equivale a FloatingConfig.setcolor + Floating.invalidatefloat(). */
    public static void setColor(boolean background, int color) {
        if (background) Floating.setbackgroundcolor(color);
        else Floating.setforegroundcolor(color);
        Floating.invalidatefloat();
    }

    /** Hace transparente (alpha 0) u opaco (alpha 255) el fondo conservando el color. */
    public static void setBackgroundTransparent(boolean transparent) {
        Floating.setbackgroundalpha(transparent ? 0 : 0xff);
        Floating.invalidatefloat();
    }

    public static boolean getShowTime() { return Floating.showtime; }

    public static void setShowTime(MainActivity act, boolean show) {
        Floating.showtime = show;
        Natives.setfloattime(show);
        Floating.rewritefloating(act);
    }

    /** Tamaño de fuente en px; limitado como en FloatingConfig. */
    public static void setFontSize(MainActivity act, int size) {
        Natives.setfloatingFontsize(size);
        Floating.rewritefloating(act);
    }

    public static void setTouchable(boolean touchable) {
        Floating.setTouchable(touchable);
    }

    /** Crea la vista flotante si hay permiso (FloatingConfig lo hace al abrir con "ocultar en Juggluco"). */
    public static void ensureFloating() {
        Floating.makefloat();
    }

    public static void removeFloating() {
        Floating.removeFloating();
    }
}
