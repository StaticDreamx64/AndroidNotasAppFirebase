package com.devst.appfirebase.ui;

import android.content.Context;
import android.database.sqlite.SQLiteException;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.devst.appfirebase.model.Nota;
import com.devst.appfirebase.model.Tarea;
import com.devst.appfirebase.repositorio.NotaRepositorio;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * PROCESO EN SEGUNDO PLANO: exporta las tareas (Firestore) y las notas (SQLite) a un archivo CSV.
 *
 * El trabajo corre en un hilo aparte (ExecutorService) para no bloquear la pantalla.
 * Solo el hilo principal puede tocar las vistas, por eso los avisos de progreso
 * se envían de vuelta con un Handler que apunta al hilo principal (Looper.getMainLooper()).
 */
public class ExportadorCsv {

    private static final String TAG = "ExportadorCsv";

    // Un solo hilo de trabajo: las exportaciones se hacen una tras otra
    private static final ExecutorService EJECUTOR = Executors.newSingleThreadExecutor();

    // La Activity implementa esto para enterarse del avance (siempre se llama en el hilo principal)
    public interface Callback {
        void onProgreso(int porcentaje);
        void onTerminado(File archivo);
        void onError(String mensaje);
    }

    public static void exportar(Context context, String uid, List<Tarea> tareas, Callback callback) {
        Context app = context.getApplicationContext();
        Handler principal = new Handler(Looper.getMainLooper());

        EJECUTOR.execute(() -> {
            Log.d(TAG, "Exportando en el hilo: " + Thread.currentThread().getName());
            NotaRepositorio repositorio = null;
            try {
                // Leer SQLite también es trabajo de disco: se hace aquí, fuera del hilo principal
                repositorio = new NotaRepositorio(app);
                List<Nota> notas = repositorio.obtenerTodas(uid);

                int total = tareas.size() + notas.size();
                if (total == 0) {
                    principal.post(() -> callback.onError("No hay tareas ni notas para exportar"));
                    return;
                }

                File carpeta = new File(app.getCacheDir(), "exportes");
                if (!carpeta.exists() && !carpeta.mkdirs()) {
                    throw new IOException("No se pudo crear la carpeta de exportación");
                }
                String fecha = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
                File archivo = new File(carpeta, "mis_datos_" + fecha + ".csv");

                int[] ultimoPorcentaje = {-1};
                try (Writer escritor = new BufferedWriter(
                        new OutputStreamWriter(new FileOutputStream(archivo), StandardCharsets.UTF_8))) {
                    escritor.write('﻿'); // marca para que Excel reconozca las tildes (UTF-8)
                    escritor.write("Tipo,Título,Detalle,Prioridad o categoría,Estado o importancia\n");

                    int hechos = 0;
                    for (Tarea t : tareas) {
                        escritor.write(fila("Tarea", t.getTitulo(), t.getDescripcion(), t.getPrioridad(),
                                t.isCompletada() ? "Completada" : "Pendiente"));
                        hechos++;
                        avisarProgreso(principal, callback, hechos, total, ultimoPorcentaje);
                    }
                    for (Nota n : notas) {
                        escritor.write(fila("Nota", n.getTitulo(), n.getContenido(), n.getCategoria(),
                                n.getImportancia() + " de 5"));
                        hechos++;
                        avisarProgreso(principal, callback, hechos, total, ultimoPorcentaje);
                    }
                }
                principal.post(() -> callback.onTerminado(archivo));

            } catch (IOException | SQLiteException e) {
                Log.w(TAG, "Error al exportar", e);
                principal.post(() -> callback.onError("No se pudo exportar: " + e.getMessage()));
            } finally {
                if (repositorio != null) repositorio.close();
            }
        });
    }

    // Envía el porcentaje al hilo principal (solo si cambió, para no saturarlo)
    private static void avisarProgreso(Handler principal, Callback callback, int hechos, int total,
                                       int[] ultimoPorcentaje) {
        int porcentaje = hechos * 100 / total;
        if (porcentaje != ultimoPorcentaje[0]) {
            ultimoPorcentaje[0] = porcentaje;
            principal.post(() -> callback.onProgreso(porcentaje));
        }
    }

    private static String fila(String... campos) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < campos.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(campo(campos[i]));
        }
        return sb.append('\n').toString();
    }

    // Protege el CSV: comillas dobles escapadas y, si el texto empieza como una fórmula de Excel
    // (= + - @), se antepone un apóstrofo para que no se ejecute al abrir el archivo.
    private static String campo(String texto) {
        if (texto == null) texto = "";
        if (!texto.isEmpty() && "=+-@".indexOf(texto.charAt(0)) >= 0) {
            texto = "'" + texto;
        }
        return "\"" + texto.replace("\"", "\"\"") + "\"";
    }
}
