package com.devst.appfirebase.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * SENSOR DE LUZ con una finalidad funcional: si el ambiente está oscuro la app cambia
 * sola al modo oscuro (menos brillo para los ojos) y vuelve al modo claro cuando hay luz.
 *
 * Se activa en onResume() y se detiene en onPause() de la Activity: un sensor encendido
 * gasta batería, así que nunca se deja registrado cuando la pantalla no está visible.
 */
public class LuzAutomatica implements SensorEventListener {

    // Umbrales en lux. Entre ambos hay una "zona muerta" para que no cambie de un lado a otro sin parar.
    private static final float LUX_OSCURO = 15f;   // menos que esto = ambiente oscuro
    private static final float LUX_CLARO = 60f;    // más que esto = ambiente con luz
    private static final long ESPERA_MS = 2000;    // la lectura debe mantenerse 2 s antes de cambiar

    private static final String PREFS = "ajustes";
    private static final String KEY_ACTIVADO = "modo_auto_luz";

    private final Context context;
    private final SensorManager sensorManager;
    private final Sensor sensorLuz;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private Boolean pedidoOscuro = null; // modo que se pidió y está esperando confirmación

    private final Runnable aplicarCambio = () -> {
        if (pedidoOscuro != null) {
            AppCompatDelegate.setDefaultNightMode(pedidoOscuro
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO);
        }
    };

    public LuzAutomatica(Context context) {
        this.context = context;
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        // Puede ser null: no todos los equipos tienen sensor de luz
        this.sensorLuz = sensorManager == null ? null : sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
    }

    public boolean haySensor() {
        return sensorLuz != null;
    }

    // --- Ajuste guardado: el usuario puede activar o desactivar el modo automático ---

    public static boolean estaActivado(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ACTIVADO, true);
    }

    public static void guardarActivado(Context context, boolean activado) {
        SharedPreferences.Editor editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        editor.putBoolean(KEY_ACTIVADO, activado);
        editor.apply();
    }

    // Vuelve a seguir el modo del sistema (al desactivar el modo automático)
    public static void restablecer() {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    // --- Ciclo de vida del sensor ---

    public void iniciar() {
        if (sensorLuz != null && estaActivado(context)) {
            sensorManager.registerListener(this, sensorLuz, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    public void detener() {
        if (sensorManager != null) sensorManager.unregisterListener(this);
        handler.removeCallbacks(aplicarCambio);
        pedidoOscuro = null;
    }

    // --- Lecturas del sensor ---

    @Override
    public void onSensorChanged(SensorEvent evento) {
        float lux = evento.values[0];

        boolean deseadoOscuro;
        if (lux < LUX_OSCURO) {
            deseadoOscuro = true;
        } else if (lux > LUX_CLARO) {
            deseadoOscuro = false;
        } else {
            return; // zona intermedia: no se cambia nada
        }

        boolean yaOscuro = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES;
        if (deseadoOscuro == yaOscuro) {
            // Ya está en el modo correcto: se cancela cualquier cambio pendiente
            handler.removeCallbacks(aplicarCambio);
            pedidoOscuro = null;
            return;
        }

        // Si es un cambio nuevo, se espera 2 segundos; si la luz vuelve antes, se cancela
        if (pedidoOscuro == null || pedidoOscuro != deseadoOscuro) {
            pedidoOscuro = deseadoOscuro;
            handler.removeCallbacks(aplicarCambio);
            handler.postDelayed(aplicarCambio, ESPERA_MS);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int precision) {
        // No se necesita
    }
}
