package com.devst.appfirebase.repositorio;

import android.util.Log;

import androidx.lifecycle.MutableLiveData;

import com.devst.appfirebase.model.Tarea;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repositorio: la única clase que habla con Cloud Firestore.
 * Colección: "tareas". Cada documento tiene un campo "uid" con el dueño de la tarea.
 */
public class TareaRepositorio {

    private static final String TAG = "TareaRepositorio";
    private static final String COLLECTION_NAME = "tareas";

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private ListenerRegistration listener;

    // READ (en tiempo real): trae SOLO las tareas del usuario y avisa cada vez que algo cambia
    public void escucharTareas(String uid, MutableLiveData<List<Tarea>> tareas,
                               MutableLiveData<String> mensaje) {
        detener();
        listener = db.collection(COLLECTION_NAME)
                .whereEqualTo("uid", uid)
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) {
                        Log.w(TAG, "Error al leer tareas", e);
                        mensaje.postValue("Error al leer tareas: " + e.getMessage());
                        return;
                    }
                    if (snapshot == null) return;
                    List<Tarea> lista = snapshot.toObjects(Tarea.class);
                    ordenar(lista);
                    tareas.postValue(lista);
                });
    }

    // Deja de escuchar cambios (al cerrar sesión o destruir el ViewModel)
    public void detener() {
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }

    // CREATE: add() crea un documento nuevo con ID automático
    public void crear(Tarea tarea, MutableLiveData<String> mensaje) {
        db.collection(COLLECTION_NAME)
                .add(tarea)
                .addOnSuccessListener(ref -> {
                    Log.d(TAG, "Tarea creada con ID: " + ref.getId());
                    mensaje.postValue("Tarea creada");
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Error al crear", e);
                    mensaje.postValue("Error al crear: " + e.getMessage());
                });
    }

    // UPDATE: update() modifica solo los campos indicados (no pisa uid ni creadaEn)
    public void actualizar(String id, String titulo, String descripcion, String prioridad,
                           Double latitud, Double longitud, MutableLiveData<String> mensaje) {
        Map<String, Object> cambios = new HashMap<>();
        cambios.put("titulo", titulo);
        cambios.put("descripcion", descripcion);
        cambios.put("prioridad", prioridad);
        cambios.put("latitud", latitud);   // null = la tarea queda sin ubicación
        cambios.put("longitud", longitud);

        db.collection(COLLECTION_NAME).document(id)
                .update(cambios)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Tarea actualizada: " + id);
                    mensaje.postValue("Tarea actualizada");
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Error al actualizar", e);
                    mensaje.postValue("Error al actualizar: " + e.getMessage());
                });
    }

    // UPDATE (solo el estado): marcar como hecha / pendiente
    public void cambiarEstado(String id, boolean completada, MutableLiveData<String> mensaje) {
        db.collection(COLLECTION_NAME).document(id)
                .update("completada", completada)
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Error al cambiar estado", e);
                    mensaje.postValue("Error al cambiar estado: " + e.getMessage());
                });
    }

    // DELETE
    public void eliminar(String id, MutableLiveData<String> mensaje) {
        db.collection(COLLECTION_NAME).document(id)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Tarea eliminada: " + id);
                    mensaje.postValue("Tarea eliminada");
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Error al eliminar", e);
                    mensaje.postValue("Error al eliminar: " + e.getMessage());
                });
    }

    // Pendientes primero y, dentro de cada grupo, las más nuevas arriba.
    // (Se ordena aquí y no en la consulta para no necesitar un índice compuesto en Firestore.)
    private void ordenar(List<Tarea> lista) {
        Collections.sort(lista, (a, b) -> {
            if (a.isCompletada() != b.isCompletada()) {
                return a.isCompletada() ? 1 : -1;
            }
            // creadaEn es null mientras el servidor aún no confirma la escritura: se trata como "ahora"
            Date fa = a.getCreadaEn() != null ? a.getCreadaEn() : new Date();
            Date fb = b.getCreadaEn() != null ? b.getCreadaEn() : new Date();
            return fb.compareTo(fa);
        });
    }
}
