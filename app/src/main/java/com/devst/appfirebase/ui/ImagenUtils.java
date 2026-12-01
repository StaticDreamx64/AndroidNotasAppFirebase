package com.devst.appfirebase.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.widget.ImageView;

import com.devst.appfirebase.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Utilidades para las fotos de las notas. Las fotos se guardan como archivos
 * en el almacenamiento privado de la app (carpeta "fotos") y en SQLite solo se
 * guarda su ruta.
 */
public class ImagenUtils {

    // Crea un archivo nuevo y vacío para una foto
    public static File nuevoArchivo(Context context) throws IOException {
        File carpeta = new File(context.getFilesDir(), "fotos");
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta de fotos");
        }
        return new File(carpeta, "IMG_" + System.currentTimeMillis() + ".jpg");
    }

    // Copia una imagen elegida desde la galería al almacenamiento privado de la app
    public static File copiarDesdeUri(Context context, Uri uri) throws IOException {
        File destino = nuevoArchivo(context);
        try (InputStream entrada = context.getContentResolver().openInputStream(uri);
             OutputStream salida = new FileOutputStream(destino)) {
            if (entrada == null) throw new IOException("No se pudo abrir la imagen");
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = entrada.read(buffer)) > 0) {
                salida.write(buffer, 0, leidos);
            }
        }
        return destino;
    }

    public static void borrar(String ruta) {
        if (ruta == null) return;
        File archivo = new File(ruta);
        if (archivo.exists()) {
            archivo.delete();
        }
    }

    // Muestra la foto en el ImageView, reducida para no gastar memoria de más.
    // Si no hay foto, muestra un ícono de nota.
    public static void cargar(ImageView vista, String ruta, int maxPx) {
        if (ruta == null || !new File(ruta).exists()) {
            vista.setImageResource(R.drawable.ic_note);
            return;
        }
        // 1) Leer solo las dimensiones
        BitmapFactory.Options medidas = new BitmapFactory.Options();
        medidas.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(ruta, medidas);

        // 2) Calcular cuánto reducir (potencias de 2)
        int reduccion = 1;
        while (medidas.outWidth / (reduccion * 2) >= maxPx
                && medidas.outHeight / (reduccion * 2) >= maxPx) {
            reduccion *= 2;
        }

        // 3) Cargar la imagen ya reducida
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inSampleSize = reduccion;
        Bitmap bitmap = BitmapFactory.decodeFile(ruta, opciones);
        if (bitmap == null) {
            vista.setImageResource(R.drawable.ic_note);
            return;
        }
        vista.setImageBitmap(rotarSegunExif(ruta, bitmap));
    }

    // Las fotos de la cámara suelen quedar "acostadas": se corrigen con el dato EXIF
    private static Bitmap rotarSegunExif(String ruta, Bitmap bitmap) {
        try {
            ExifInterface exif = new ExifInterface(ruta);
            int orientacion = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            int grados;
            switch (orientacion) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    grados = 90;
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    grados = 180;
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    grados = 270;
                    break;
                default:
                    return bitmap;
            }
            Matrix matriz = new Matrix();
            matriz.postRotate(grados);
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matriz, true);
        } catch (IOException e) {
            return bitmap;
        }
    }
}
