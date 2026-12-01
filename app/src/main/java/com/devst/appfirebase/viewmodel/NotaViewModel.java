package com.devst.appfirebase.viewmodel;

import android.app.Application;
import android.database.sqlite.SQLiteException;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.devst.appfirebase.model.Nota;
import com.devst.appfirebase.repositorio.NotaRepositorio;

import java.util.ArrayList;
import java.util.List;

/**
 * ViewModel de las notas locales (SQLite): valida los datos y llama al repositorio.
 * Es AndroidViewModel porque SQLite necesita un Context (la Application).
 */
public class NotaViewModel extends AndroidViewModel {

    private static final int TITULO_MIN = 3;
    private static final int TITULO_MAX = 60;
    private static final int CONTENIDO_MAX = 500;

    private final NotaRepositorio repositorio;
    private final MutableLiveData<List<Nota>> notas = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> mensaje = new MutableLiveData<>();

    private String uid;

    public NotaViewModel(@NonNull Application application) {
        super(application);
        repositorio = new NotaRepositorio(application);
    }

    // --- Getters para que la Vista "observe" ---

    public LiveData<List<Nota>> getNotas() { return notas; }

    public LiveData<String> getMensaje() { return mensaje; }

    public void mensajeMostrado() { mensaje.setValue(null); }

    // --- Ciclo de vida ---

    public void iniciar(String uid) {
        this.uid = uid;
        cargar();
    }

    // Vuelve a leer las notas desde SQLite
    public void cargar() {
        if (uid == null) return;
        try {
            notas.setValue(repositorio.obtenerTodas(uid));
        } catch (SQLiteException e) {
            mensaje.setValue("Error al leer las notas: " + e.getMessage());
        }
    }

    @Override
    protected void onCleared() {
        repositorio.close();
    }

    // --- Validaciones (devuelven el texto del error o null si está bien) ---

    public String validarTitulo(String titulo, long idExcluido) {
        if (titulo == null || titulo.trim().isEmpty()) return "El título es obligatorio";
        if (titulo.trim().length() < TITULO_MIN) return "Mínimo " + TITULO_MIN + " caracteres";
        if (titulo.trim().length() > TITULO_MAX) return "Máximo " + TITULO_MAX + " caracteres";
        try {
            if (uid != null && repositorio.existeTitulo(uid, titulo, idExcluido)) {
                return "Ya tienes una nota con ese título";
            }
        } catch (SQLiteException e) {
            return "Error al validar: " + e.getMessage();
        }
        return null;
    }

    public String validarContenido(String contenido) {
        if (contenido != null && contenido.trim().length() > CONTENIDO_MAX) {
            return "Máximo " + CONTENIDO_MAX + " caracteres";
        }
        return null;
    }

    // --- Operaciones CRUD que llama la Vista ---

    public Nota obtener(long id) {
        try {
            return uid == null ? null : repositorio.obtenerPorId(id, uid);
        } catch (SQLiteException e) {
            mensaje.setValue("Error al leer la nota: " + e.getMessage());
            return null;
        }
    }

    // Crea la nota si id == 0; si no, la actualiza. Devuelve true si se guardó.
    public boolean guardar(Nota nota) {
        if (uid == null) {
            mensaje.setValue("Error: no hay un usuario conectado");
            return false;
        }
        if (validarTitulo(nota.getTitulo(), nota.getId()) != null
                || validarContenido(nota.getContenido()) != null) {
            mensaje.setValue("Error: revisa los datos de la nota");
            return false;
        }
        nota.setUid(uid);
        try {
            if (nota.getId() == 0) {
                repositorio.insertar(nota);
            } else if (repositorio.actualizar(nota) == 0) {
                mensaje.setValue("Error: la nota ya no existe");
                return false;
            }
            cargar();
            return true;
        } catch (SQLiteException e) {
            mensaje.setValue("Error al guardar la nota: " + e.getMessage());
            return false;
        }
    }

    // Devuelve true si se eliminó
    public boolean eliminar(Nota nota) {
        if (uid == null) return false;
        try {
            boolean ok = repositorio.eliminar(nota.getId(), uid) > 0;
            mensaje.setValue(ok ? "Nota eliminada" : "Error: la nota ya no existe");
            cargar();
            return ok;
        } catch (SQLiteException e) {
            mensaje.setValue("Error al eliminar la nota: " + e.getMessage());
            return false;
        }
    }
}
