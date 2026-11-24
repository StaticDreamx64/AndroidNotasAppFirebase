package com.devst.appfirebase.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/**
 * Modelo de una tarea. Cada objeto Tarea es un documento de la colección "tareas".
 *
 * Campos guardados en Firestore:
 *  - titulo      (String)  obligatorio
 *  - descripcion (String)  opcional
 *  - prioridad   (String)  "Alta" | "Media" | "Baja"
 *  - completada  (boolean) false = pendiente, true = hecha
 *  - uid         (String)  UID del usuario dueño (viene de Firebase Authentication)
 *  - creadaEn    (Date)    fecha de creación (la pone el servidor)
 */
public class Tarea {

    // Firestore rellena este campo con el ID del documento al leerlo. No se guarda como campo.
    @DocumentId
    private String id;

    private String titulo;
    private String descripcion;
    private String prioridad;
    private boolean completada;
    private String uid;

    // Si es null al guardar, Firestore pone la hora del servidor.
    @ServerTimestamp
    private Date creadaEn;

    // IMPORTANTE: constructor vacío requerido por Firestore para deserializar
    public Tarea() {}

    public Tarea(String titulo, String descripcion, String prioridad, String uid) {
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.prioridad = prioridad;
        this.uid = uid;
        this.completada = false;
    }

    // --- Getters y Setters (requeridos por Firestore) ---

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getPrioridad() { return prioridad; }
    public void setPrioridad(String prioridad) { this.prioridad = prioridad; }

    public boolean isCompletada() { return completada; }
    public void setCompletada(boolean completada) { this.completada = completada; }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public Date getCreadaEn() { return creadaEn; }
    public void setCreadaEn(Date creadaEn) { this.creadaEn = creadaEn; }
}
