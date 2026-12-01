package com.devst.appfirebase.ui;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.provider.CalendarContract;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.devst.appfirebase.model.Tarea;

import java.io.File;

/**
 * Intents IMPLÍCITOS: la app no dice qué aplicación usar, solo la acción que
 * quiere hacer (compartir, agendar, enviar correo) y Android muestra las apps
 * instaladas que pueden hacerla. Si no hay ninguna, se captura la excepción.
 */
public class Acciones {

    // Intent implícito 1: ACTION_SEND (compartir texto por WhatsApp, Gmail, etc.)
    public static void compartir(Activity activity, Tarea tarea) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, "Tarea: " + tarea.getTitulo());
        intent.putExtra(Intent.EXTRA_TEXT, textoDe(tarea));
        lanzar(activity, Intent.createChooser(intent, "Compartir tarea"));
    }

    // Intent implícito 2: ACTION_INSERT (crear un evento en la app de calendario)
    public static void agendarEnCalendario(Activity activity, Tarea tarea) {
        Intent intent = new Intent(Intent.ACTION_INSERT);
        intent.setData(CalendarContract.Events.CONTENT_URI);
        intent.putExtra(CalendarContract.Events.TITLE, tarea.getTitulo());
        intent.putExtra(CalendarContract.Events.DESCRIPTION, textoDe(tarea));
        lanzar(activity, intent);
    }

    // Intent implícito 3: ACTION_SENDTO con "mailto:" (abrir la app de correo con el mensaje listo)
    public static void enviarPorCorreo(Activity activity, Tarea tarea) {
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:"));
        intent.putExtra(Intent.EXTRA_SUBJECT, "Tarea: " + tarea.getTitulo());
        intent.putExtra(Intent.EXTRA_TEXT, textoDe(tarea));
        lanzar(activity, intent);
    }

    // Intent implícito 4: ACTION_VIEW con "geo:" (abrir la ubicación de la tarea en la app de mapas instalada)
    public static void verEnMapa(Activity activity, Tarea tarea) {
        if (!tarea.tieneUbicacion()) return;
        String coordenadas = tarea.getLatitud() + "," + tarea.getLongitud();
        // "q=lat,lng(Etiqueta)" pone un marcador con el título de la tarea
        Uri uri = Uri.parse("geo:" + coordenadas + "?q=" + coordenadas + "(" + Uri.encode(tarea.getTitulo()) + ")");
        lanzar(activity, new Intent(Intent.ACTION_VIEW, uri));
    }

    // Comparte un archivo (el CSV exportado) con otra app. El FileProvider entrega una dirección
    // segura (content://) y se concede permiso de lectura solo a la app que lo reciba.
    public static void compartirArchivo(Activity activity, File archivo) {
        try {
            Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".fileprovider", archivo);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/csv");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.putExtra(Intent.EXTRA_SUBJECT, "Mis tareas y notas");
            intent.setClipData(ClipData.newRawUri("", uri));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            lanzar(activity, Intent.createChooser(intent, "Compartir archivo CSV"));
        } catch (IllegalArgumentException e) {
            Toast.makeText(activity, "No se pudo compartir el archivo", Toast.LENGTH_LONG).show();
        }
    }

    // Texto que se comparte de una tarea
    private static String textoDe(Tarea tarea) {
        StringBuilder sb = new StringBuilder(tarea.getTitulo());
        if (tarea.getDescripcion() != null && !tarea.getDescripcion().isEmpty()) {
            sb.append("\n").append(tarea.getDescripcion());
        }
        sb.append("\nPrioridad: ").append(tarea.getPrioridad());
        sb.append("\nEstado: ").append(tarea.isCompletada() ? "Completada" : "Pendiente");
        return sb.toString();
    }

    // Lanza el intent; si ninguna app puede atenderlo, avisa en vez de cerrar la app
    private static void lanzar(Activity activity, Intent intent) {
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(activity, "No hay una aplicación disponible para esta acción",
                    Toast.LENGTH_LONG).show();
        }
    }
}
