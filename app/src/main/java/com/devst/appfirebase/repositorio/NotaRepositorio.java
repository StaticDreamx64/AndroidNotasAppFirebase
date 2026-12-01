package com.devst.appfirebase.repositorio;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.devst.appfirebase.model.Nota;

import java.util.ArrayList;
import java.util.List;

/**
 * Base de datos local SQLite. Es a la vez el "helper" (crea y actualiza la base)
 * y el repositorio (CRUD de notas). Los datos quedan en el teléfono y siguen
 * disponibles al cerrar la app y sin conexión a internet.
 *
 * Todas las consultas usan parámetros (?), nunca se concatena texto del usuario
 * dentro del SQL: así se evita la inyección SQL.
 */
public class NotaRepositorio extends SQLiteOpenHelper {

    private static final String DB_NAME = "mistareas.db";
    private static final int DB_VERSION = 1;
    private static final String TABLA = "notas";

    public NotaRepositorio(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // Se ejecuta solo la primera vez, cuando la base de datos aún no existe
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLA + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "uid TEXT NOT NULL, "
                + "titulo TEXT NOT NULL, "
                + "contenido TEXT, "
                + "categoria TEXT, "
                + "importancia INTEGER, "
                + "foto TEXT, "
                + "creada INTEGER)");
    }

    // Se ejecuta si se sube DB_VERSION (cambia la estructura de la tabla)
    @Override
    public void onUpgrade(SQLiteDatabase db, int versionAnterior, int versionNueva) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLA);
        onCreate(db);
    }

    // CREATE
    public long insertar(Nota nota) {
        ContentValues valores = valoresDe(nota);
        valores.put("creada", System.currentTimeMillis());
        return getWritableDatabase().insertOrThrow(TABLA, null, valores);
    }

    // READ (todas las notas del usuario, las más nuevas primero)
    public List<Nota> obtenerTodas(String uid) {
        List<Nota> lista = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(TABLA, null, "uid = ?",
                new String[]{uid}, null, null, "creada DESC")) {
            while (c.moveToNext()) {
                lista.add(desdeCursor(c));
            }
        }
        return lista;
    }

    // READ (una nota por ID; null si no existe o es de otro usuario)
    public Nota obtenerPorId(long id, String uid) {
        try (Cursor c = getReadableDatabase().query(TABLA, null, "id = ? AND uid = ?",
                new String[]{String.valueOf(id), uid}, null, null, null)) {
            return c.moveToFirst() ? desdeCursor(c) : null;
        }
    }

    // UPDATE (devuelve cuántas filas cambió; 0 si la nota no existe)
    public int actualizar(Nota nota) {
        return getWritableDatabase().update(TABLA, valoresDe(nota), "id = ? AND uid = ?",
                new String[]{String.valueOf(nota.getId()), nota.getUid()});
    }

    // DELETE (devuelve cuántas filas borró)
    public int eliminar(long id, String uid) {
        return getWritableDatabase().delete(TABLA, "id = ? AND uid = ?",
                new String[]{String.valueOf(id), uid});
    }

    // ¿Ya hay otra nota del usuario con el mismo título? (idExcluido = la nota que se está editando)
    public boolean existeTitulo(String uid, String titulo, long idExcluido) {
        for (Nota n : obtenerTodas(uid)) {
            if (n.getId() != idExcluido && n.getTitulo() != null
                    && n.getTitulo().trim().equalsIgnoreCase(titulo.trim())) {
                return true;
            }
        }
        return false;
    }

    // --- Conversión entre Nota y filas de la base ---

    private ContentValues valoresDe(Nota nota) {
        ContentValues v = new ContentValues();
        v.put("uid", nota.getUid());
        v.put("titulo", nota.getTitulo());
        v.put("contenido", nota.getContenido());
        v.put("categoria", nota.getCategoria());
        v.put("importancia", nota.getImportancia());
        v.put("foto", nota.getFoto());
        return v;
    }

    private Nota desdeCursor(Cursor c) {
        Nota n = new Nota();
        n.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        n.setUid(c.getString(c.getColumnIndexOrThrow("uid")));
        n.setTitulo(c.getString(c.getColumnIndexOrThrow("titulo")));
        n.setContenido(c.getString(c.getColumnIndexOrThrow("contenido")));
        n.setCategoria(c.getString(c.getColumnIndexOrThrow("categoria")));
        n.setImportancia(c.getInt(c.getColumnIndexOrThrow("importancia")));
        n.setFoto(c.getString(c.getColumnIndexOrThrow("foto")));
        n.setCreada(c.getLong(c.getColumnIndexOrThrow("creada")));
        return n;
    }
}
