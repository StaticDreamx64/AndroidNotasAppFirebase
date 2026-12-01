package com.devst.appfirebase.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.devst.appfirebase.model.Tarea;
import com.devst.appfirebase.repositorio.TareaRepositorio;

import java.util.ArrayList;
import java.util.List;

/**
 * ViewModel de la pantalla principal: valida los datos y llama al repositorio.
 * La Activity solo "observa" los LiveData y dibuja.
 */
public class TareaViewModel extends ViewModel {

    public static final String ALTA = "Alta";
    public static final String MEDIA = "Media";
    public static final String BAJA = "Baja";

    private static final int TITULO_MIN = 3;
    private static final int TITULO_MAX = 60;
    private static final int DESCRIPCION_MAX = 200;

    private final TareaRepositorio repositorio = new TareaRepositorio();

    private final MutableLiveData<List<Tarea>> tareas = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> mensaje = new MutableLiveData<>();

    private String uid;

    // --- Getters para que la Vista "observe" ---

    public LiveData<List<Tarea>> getTareas() { return tareas; }

    public LiveData<String> getMensaje() { return mensaje; }

    // La Vista avisa que ya mostró el mensaje (evita que se repita al girar la pantalla)
    public void mensajeMostrado() { mensaje.setValue(null); }

    // --- Ciclo de vida ---

    // Empieza a escuchar las tareas del usuario. Si ya empezó (p. ej. al girar la pantalla), no hace nada.
    public void iniciar(String uid) {
        if (this.uid != null) return;
        this.uid = uid;
        repositorio.escucharTareas(uid, tareas, mensaje);
    }

    public void detenerEscucha() {
        repositorio.detener();
    }

    @Override
    protected void onCleared() {
        repositorio.detener();
    }

    // --- Validaciones (devuelven el texto del error o null si está todo bien) ---

    // idExcluido = ID de la tarea que se está editando (null si es una tarea nueva),
    // para que no se compare consigo misma al buscar títulos repetidos.
    public String validarTitulo(String titulo, String idExcluido) {
        if (titulo == null || titulo.trim().isEmpty()) return "El título es obligatorio";
        if (titulo.trim().length() < TITULO_MIN) return "Mínimo " + TITULO_MIN + " caracteres";
        if (titulo.trim().length() > TITULO_MAX) return "Máximo " + TITULO_MAX + " caracteres";

        // Duplicados: no puede haber dos tareas del usuario con el mismo título
        List<Tarea> actuales = tareas.getValue();
        if (actuales != null) {
            for (Tarea otra : actuales) {
                boolean esLaMisma = idExcluido != null && idExcluido.equals(otra.getId());
                if (!esLaMisma && otra.getTitulo() != null
                        && otra.getTitulo().trim().equalsIgnoreCase(titulo.trim())) {
                    return "Ya existe una tarea con ese título";
                }
            }
        }
        return null;
    }

    public String validarDescripcion(String descripcion) {
        if (descripcion != null && descripcion.trim().length() > DESCRIPCION_MAX) {
            return "Máximo " + DESCRIPCION_MAX + " caracteres";
        }
        return null;
    }

    // La ubicación es opcional, pero si viene debe tener las dos coordenadas y estar en rango
    private boolean ubicacionValida(Double latitud, Double longitud) {
        if (latitud == null && longitud == null) return true;
        if (latitud == null || longitud == null) return false;
        return latitud >= -90 && latitud <= 90 && longitud >= -180 && longitud <= 180;
    }

    // --- Operaciones CRUD que llama la Vista ---

    public void crearTarea(String titulo, String descripcion, String prioridad,
                           Double latitud, Double longitud) {
        if (uid == null) {
            mensaje.setValue("Error: no hay un usuario conectado");
            return;
        }
        if (validarTitulo(titulo, null) != null || validarDescripcion(descripcion) != null
                || !ubicacionValida(latitud, longitud)) {
            mensaje.setValue("Error: revisa los datos de la tarea");
            return;
        }
        Tarea tarea = new Tarea(titulo.trim(), descripcion.trim(), prioridad, uid);
        tarea.setLatitud(latitud);
        tarea.setLongitud(longitud);
        repositorio.crear(tarea, mensaje);
    }

    public void actualizarTarea(String id, String titulo, String descripcion, String prioridad,
                                Double latitud, Double longitud) {
        if (validarTitulo(titulo, id) != null || validarDescripcion(descripcion) != null
                || !ubicacionValida(latitud, longitud)) {
            mensaje.setValue("Error: revisa los datos de la tarea");
            return;
        }
        repositorio.actualizar(id, titulo.trim(), descripcion.trim(), prioridad, latitud, longitud, mensaje);
    }

    public void cambiarEstado(String id, boolean completada) {
        repositorio.cambiarEstado(id, completada, mensaje);
    }

    public void eliminarTarea(String id) {
        repositorio.eliminar(id, mensaje);
    }
}
