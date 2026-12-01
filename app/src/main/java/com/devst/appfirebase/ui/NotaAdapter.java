package com.devst.appfirebase.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.devst.appfirebase.R;
import com.devst.appfirebase.model.Nota;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador del RecyclerView de notas: convierte cada Nota en una tarjeta (item_nota.xml).
 */
public class NotaAdapter extends RecyclerView.Adapter<NotaAdapter.NotaViewHolder> {

    public interface Listener {
        void onEditar(Nota nota);
        void onEliminar(Nota nota);
    }

    private final List<Nota> notas = new ArrayList<>();
    private final Listener listener;

    public NotaAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setNotas(List<Nota> nuevas) {
        notas.clear();
        if (nuevas != null) notas.addAll(nuevas);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NotaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_nota, parent, false);
        return new NotaViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull NotaViewHolder h, int position) {
        Nota nota = notas.get(position);

        h.tvTitulo.setText(nota.getTitulo());

        String contenido = nota.getContenido();
        if (contenido == null || contenido.isEmpty()) {
            h.tvContenido.setVisibility(View.GONE);
        } else {
            h.tvContenido.setVisibility(View.VISIBLE);
            h.tvContenido.setText(contenido);
        }

        h.ratingImportancia.setRating(nota.getImportancia());
        h.tvCategoria.setText(nota.getCategoria());
        ImagenUtils.cargar(h.ivMiniatura, nota.getFoto(), 128);

        h.itemView.setOnClickListener(v -> listener.onEditar(nota));
        h.btnEliminar.setOnClickListener(v -> listener.onEliminar(nota));
    }

    @Override
    public int getItemCount() {
        return notas.size();
    }

    static class NotaViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivMiniatura;
        final TextView tvTitulo, tvContenido, tvCategoria;
        final RatingBar ratingImportancia;
        final ImageButton btnEliminar;

        NotaViewHolder(@NonNull View itemView) {
            super(itemView);
            ivMiniatura = itemView.findViewById(R.id.ivMiniatura);
            tvTitulo = itemView.findViewById(R.id.tvTitulo);
            tvContenido = itemView.findViewById(R.id.tvContenido);
            tvCategoria = itemView.findViewById(R.id.tvCategoria);
            ratingImportancia = itemView.findViewById(R.id.ratingImportancia);
            btnEliminar = itemView.findViewById(R.id.btnEliminar);
        }
    }
}
