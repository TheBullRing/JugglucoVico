/*
 * Puente público Java → Compose para el diálogo de sensores Bluetooth del path Vico.
 *
 * SensorBluetooth.mygatts() y los campos de SuperGattCallback (SerialNumber,
 * constatstatusstr, streamingEnabled()...) son package-private, por lo que Kotlin
 * (paquete tk.glucodata.ui.menus) no puede accederlos —ni directamente ni con
 * reflexión getMethod/getField, que solo ve miembros públicos. Este fichero NUEVO
 * vive en el paquete tk.glucodata para exponerlos sin modificar ningún fichero NanoVG.
 *
 * Replica la información que muestra bluediag.showinfo() y las acciones de bluediag
 * (Finalizar, Olvidar, buscar).
 */
package tk.glucodata;

import java.util.ArrayList;
import java.util.List;

public final class VicoSensorBridge {
    private VicoSensorBridge() {}

    /** Instantánea inmutable del estado de un sensor BLE. */
    public static final class Info {
        public final String serial;
        public final String address;
        public final String status;
        public final String handshake;
        public final boolean streaming;
        /** Libre 1/2 usan los textos "streamingenabled"; el resto "sensorstreamed". */
        public final boolean legacyGen;
        public final int rssi;
        public final long startTime;
        public final long connectChange0, connectChange1;
        public final long keyTime0, keyTime1;
        public final long glucoseTime0, glucoseTime1;
        public final String sensorText;

        Info(SuperGattCallback g) {
            serial = g.SerialNumber != null ? g.SerialNumber : "Error";
            address = g.mActiveDeviceAddress;
            status = g.constatstatusstr;
            handshake = g.handshake;
            boolean s;
            try { s = g.streamingEnabled(); } catch (Throwable t) { s = false; }
            streaming = s;
            legacyGen = g.sensorgen <= 2;
            rssi = g.readrssi;
            startTime = g.starttime;
            connectChange0 = g.constatchange[0];
            connectChange1 = g.constatchange[1];
            keyTime0 = g.wrotepass[0];
            keyTime1 = g.wrotepass[1];
            glucoseTime0 = g.charcha[0];
            glucoseTime1 = g.charcha[1];
            String t;
            try { t = g.getinfo(); } catch (Throwable th) { t = ""; }
            sensorText = t != null ? t : "";
        }
    }

    /** Lista actual de sensores BLE (misma fuente que bluediag.start()). */
    public static List<Info> list() {
        ArrayList<Info> out = new ArrayList<>();
        ArrayList<SuperGattCallback> gatts = SensorBluetooth.mygatts();
        if (gatts != null) {
            // copia defensiva: la lista original puede mutar desde otros hilos
            for (SuperGattCallback g : new ArrayList<>(gatts)) {
                if (g != null) out.add(new Info(g));
            }
        }
        return out;
    }

    public static boolean useBluetooth() {
        return Natives.getusebluetooth();
    }

    public static String formatTime(long ms) {
        return ms == 0L ? "" : bluediag.datestr(ms);
    }

    private static SuperGattCallback find(String serial) {
        ArrayList<SuperGattCallback> gatts = SensorBluetooth.mygatts();
        if (gatts == null) return null;
        for (SuperGattCallback g : new ArrayList<>(gatts)) {
            if (g != null && serial != null && serial.equals(g.SerialNumber)) return g;
        }
        return null;
    }

    /** Equivale a bluediag.confirmFinish() tras confirmar. */
    public static void finish(String serial) {
        SuperGattCallback g = find(serial);
        if (g == null) return;
        g.finishSensor();
        SensorBluetooth.sensorEnded(serial);
    }

    /** Equivale al botón "Olvidar" de bluediag.showinfo(). */
    public static void forget(String serial) {
        SuperGattCallback g = find(serial);
        if (g == null) return;
        g.searchforDeviceAddress();
        g.close();
        SensorBluetooth.startscan();
    }

    public static void startScan() {
        SensorBluetooth.startscan();
    }
}
