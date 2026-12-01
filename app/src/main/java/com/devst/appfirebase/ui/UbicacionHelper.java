package com.devst.appfirebase.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

/**
 * GPS: obtiene la ubicación actual del dispositivo con el proveedor de ubicación de
 * Google Play Services (FusedLocationProviderClient), que combina GPS, Wi-Fi y red móvil.
 *
 * La ubicación es un dato sensible, por eso Android exige que el usuario dé el permiso
 * en tiempo de ejecución. Esta clase solo pide la ubicación si el permiso ya fue concedido.
 */
public class UbicacionHelper {

    public interface Callback {
        void onUbicacion(double latitud, double longitud);
        void onError(String mensaje);
    }

    // ¿Tiene la app permiso de ubicación (precisa o aproximada)?
    public static boolean tienePermiso(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    // Pide la ubicación actual. El resultado llega a "callback" cuando el sistema la tiene.
    @SuppressLint("MissingPermission") // el permiso se comprueba justo aquí abajo
    public static void obtener(Context context, Callback callback) {
        if (!tienePermiso(context)) {
            callback.onError("Falta el permiso de ubicación");
            return;
        }
        FusedLocationProviderClient cliente = LocationServices.getFusedLocationProviderClient(context);
        CancellationTokenSource cancelacion = new CancellationTokenSource();

        cliente.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancelacion.getToken())
                .addOnSuccessListener(ubicacion -> {
                    if (ubicacion != null) {
                        callback.onUbicacion(ubicacion.getLatitude(), ubicacion.getLongitude());
                    } else {
                        callback.onError("No se pudo obtener la ubicación. Revisa que el GPS esté activado");
                    }
                })
                .addOnFailureListener(e ->
                        callback.onError("Error al obtener la ubicación: " + e.getMessage()));
    }
}
