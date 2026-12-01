package com.devst.appfirebase.ui;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.devst.appfirebase.R;
import com.devst.appfirebase.model.Tarea;
import com.devst.appfirebase.viewmodel.TareaViewModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador del RecyclerView: convierte cada Tarea en una tarjeta (item_tarea.xml).
 */
public class TareaAdapter extends RecyclerView.Adapter<TareaAdapter.TareaViewHolder> {

    // La Activity implementa esto para reaccionar a lo que hace el usuario con cada tarjeta
    public interface Listener {
        void onCambiarEstado(Tarea tarea, boolean completada);
        void onEditar(Tarea tarea);
        void onEliminar(Tarea tarea);
        void onMas(View anchor, Tarea tarea); // menú con acciones (compartir, calendario, correo, mapa)
    }

    private final List<Tarea> tareas = new ArrayList<>();
    private final Listener listener;

    public TareaAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setTareas(List<Tarea> nuevas) {
        tareas.clear();
        if (nuevas != null) tareas.addAll(nuevas);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TareaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_tarea, parent, false);
        return new TareaViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull TareaViewHolder h, int position) {
        Tarea tarea = tareas.get(position);

        h.tvTitulo.setText(tarea.getTitulo());

        String descripcion = tarea.getDescripcion();
        if (descripcion == null || descripcion.isEmpty()) {
            h.tvDescripcion.setVisibility(View.GONE);
        } else {
            h.tvDescripcion.setVisibility(View.VISIBLE);
            h.tvDescripcion.setText(descripcion);
        }

        String textoPrioridad = "Prioridad: " + tarea.getPrioridad();
        if (tarea.tieneUbicacion()) {
            textoPrioridad += " · " + h.itemView.getContext().getString(R.string.con_ubicacion);
        }
        h.tvPrioridad.setText(textoPrioridad);
        h.barraPrioridad.setBackgroundColor(
                ContextCompat.getColor(h.itemView.getContext(), colorDe(tarea.getPrioridad())));

        // Quitar el listener antes de marcar el check evita que se dispare solo al reciclar vistas
        h.cbCompletada.setOnCheckedChangeListener(null);
        h.cbCompletada.setChecked(tarea.isCompletada());
        h.cbCompletada.setOnCheckedChangeListener(
                (boton, marcado) -> listener.onCambiarEstado(tarea, marcado));

        // Tarea hecha: título tachado y más tenue
        if (tarea.isCompletada()) {
            h.tvTitulo.setPaintFlags(h.tvTitulo.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            h.itemView.setAlpha(0.6f);
        } else {
            h.tvTitulo.setPaintFlags(h.tvTitulo.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            h.itemView.setAlpha(1f);
        }

        h.itemView.setOnClickListener(v -> listener.onEditar(tarea));
        h.btnEliminar.setOnClickListener(v -> listener.onEliminar(tarea));
        h.btnMas.setOnClickListener(v -> listener.onMas(v, tarea));
    }

    @Override
    public int getItemCount() {
        return tareas.size();
    }

    private int colorDe(String prioridad) {
        if (TareaViewModel.ALTA.equals(prioridad)) return R.color.prioridad_alta;
        if (TareaViewModel.BAJA.equals(prioridad)) return R.color.prioridad_baja;
        return R.color.prioridad_media;
    }

    static class TareaViewHolder extends RecyclerView.ViewHolder {
        final View barraPrioridad;
        final CheckBox cbCompletada;
        final TextView tvTitulo, tvDescripcion, tvPrioridad;
        final ImageButton btnEliminar, btnMas;

        TareaViewHolder(@NonNull View itemView) {
            super(itemView);
            barraPrioridad = itemView.findViewById(R.id.barraPrioridad);
            cbCompletada = itemView.findViewById(R.id.cbCompletada);
            tvTitulo = itemView.findViewById(R.id.tvTitulo);
            tvDescripcion = itemView.findViewById(R.id.tvDescripcion);
            tvPrioridad = itemView.findViewById(R.id.tvPrioridad);
            btnEliminar = itemView.findViewById(R.id.btnEliminar);
            btnMas = itemView.findViewById(R.id.btnMas);
        }
    }
}
