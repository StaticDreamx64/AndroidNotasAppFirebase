package com.devst.appfirebase.model;

/**
 * Nota personal guardada en SQLite (solo en el teléfono, funciona sin internet).
 * Cada fila de la tabla "notas" es un objeto Nota.
 */
public class Nota {

    private long id;            // clave primaria autoincremental (0 = nota nueva, aún sin guardar)
    private String uid;         // UID del usuario dueño (cada usuario ve solo sus notas)
    private String titulo;
    private String contenido;
    private String categoria;   // Personal | Estudio | Trabajo | Otro
    private int importancia;    // 1 a 5 (RatingBar)
    private String foto;        // ruta del archivo de la foto en el almacenamiento de la app (puede ser null)
    private long creada;        // fecha de creación en milisegundos

    public Nota() {}

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getContenido() { return contenido; }
    public void setContenido(String contenido) { this.contenido = contenido; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public int getImportancia() { return importancia; }
    public void setImportancia(int importancia) { this.importancia = importancia; }

    public String getFoto() { return foto; }
    public void setFoto(String foto) { this.foto = foto; }

    public long getCreada() { return creada; }
    public void setCreada(long creada) { this.creada = creada; }
}
