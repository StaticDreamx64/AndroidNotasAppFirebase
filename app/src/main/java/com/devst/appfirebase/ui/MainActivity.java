package com.devst.appfirebase.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.devst.appfirebase.R;
import com.devst.appfirebase.model.Tarea;
import com.devst.appfirebase.viewmodel.AuthViewModel;
import com.devst.appfirebase.viewmodel.TareaViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

/**
 * Pantalla principal: lista de tareas del usuario conectado (CRUD completo).
 */
public class MainActivity extends AppCompatActivity implements TareaAdapter.Listener {

    private View raiz;
    private MaterialToolbar toolbar;
    private TextView tvResumen, tvVacio;
    private RecyclerView rvTareas;
    private ExtendedFloatingActionButton fabNueva;

    private TareaAdapter adapter;
    private TareaViewModel tareaViewModel;
    private AuthViewModel authViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        // Acceso restringido: sin usuario autenticado no se puede ver esta pantalla
        if (authViewModel.getUsuarioActual() == null) {
            irALogin();
            return;
        }

        setContentView(R.layout.activity_main);
        UiUtils.aplicarInsets(findViewById(R.id.root));

        tareaViewModel = new ViewModelProvider(this).get(TareaViewModel.class);
        // El UID del usuario es lo que relaciona cada tarea con su dueño
        tareaViewModel.iniciar(authViewModel.getUsuarioActual().getUid());

        raiz = findViewById(R.id.root);
        toolbar = findViewById(R.id.toolbar);
        tvResumen = findViewById(R.id.tvResumen);
        tvVacio = findViewById(R.id.tvVacio);
        rvTareas = findViewById(R.id.rvTareas);
        fabNueva = findViewById(R.id.fabNueva);

        adapter = new TareaAdapter(this);
        rvTareas.setLayoutManager(new LinearLayoutManager(this));
        rvTareas.setAdapter(adapter);

        setupObservers();
        setupListeners();
    }

    private void setupObservers() {
        tareaViewModel.getTareas().observe(this, this::mostrarTareas);

        tareaViewModel.getMensaje().observe(this, texto -> {
            if (texto != null) {
                Snackbar.make(raiz, texto, Snackbar.LENGTH_SHORT).show();
                tareaViewModel.mensajeMostrado();
            }
        });
    }

    private void setupListeners() {
        fabNueva.setOnClickListener(v -> mostrarDialogoTarea(null));

        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_logout) {
                cerrarSesion();
                return true;
            }
            return false;
        });
    }

    private void mostrarTareas(List<Tarea> tareas) {
        adapter.setTareas(tareas);

        int pendientes = 0;
        for (Tarea t : tareas) {
            if (!t.isCompletada()) pendientes++;
        }

        String email = authViewModel.getUsuarioActual() != null
                ? authViewModel.getUsuarioActual().getEmail() : "";
        tvResumen.setText(getString(R.string.resumen, email, pendientes, tareas.size()));

        tvVacio.setVisibility(tareas.isEmpty() ? View.VISIBLE : View.GONE);
        rvTareas.setVisibility(tareas.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // ---------- Callbacks del adaptador ----------

    @Override
    public void onCambiarEstado(Tarea tarea, boolean completada) {
        tareaViewModel.cambiarEstado(tarea.getId(), completada);
    }

    @Override
    public void onEditar(Tarea tarea) {
        mostrarDialogoTarea(tarea);
    }

    @Override
    public void onEliminar(Tarea tarea) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.eliminar_titulo)
                .setMessage(getString(R.string.eliminar_mensaje, tarea.getTitulo()))
                .setPositiveButton(R.string.eliminar, (d, w) -> tareaViewModel.eliminarTarea(tarea.getId()))
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    // ---------- Diálogo crear / editar ----------

    // Si "existente" es null el diálogo CREA una tarea; si no, EDITA esa tarea.
    private void mostrarDialogoTarea(@Nullable Tarea existente) {
        View vista = getLayoutInflater().inflate(R.layout.dialog_tarea, null);
        TextInputLayout tilTitulo = vista.findViewById(R.id.tilTitulo);
        TextInputLayout tilDescripcion = vista.findViewById(R.id.tilDescripcion);
        TextInputEditText etTitulo = vista.findViewById(R.id.etTitulo);
        TextInputEditText etDescripcion = vista.findViewById(R.id.etDescripcion);
        RadioGroup rgPrioridad = vista.findViewById(R.id.rgPrioridad);

        if (existente != null) {
            etTitulo.setText(existente.getTitulo());
            etDescripcion.setText(existente.getDescripcion());
            rgPrioridad.check(radioDe(existente.getPrioridad()));
        } else {
            rgPrioridad.check(R.id.rbMedia);
        }

        AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(existente == null ? R.string.nueva_tarea : R.string.editar_tarea)
                .setView(vista)
                .setPositiveButton(R.string.guardar, null) // se define abajo para no cerrar si hay errores
                .setNegativeButton(R.string.cancelar, null)
                .create();
        dialogo.show();

        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String titulo = etTitulo.getText() == null ? "" : etTitulo.getText().toString();
            String descripcion = etDescripcion.getText() == null ? "" : etDescripcion.getText().toString();

            String errorTitulo = tareaViewModel.validarTitulo(titulo);
            String errorDescripcion = tareaViewModel.validarDescripcion(descripcion);
            tilTitulo.setError(errorTitulo);
            tilDescripcion.setError(errorDescripcion);
            if (errorTitulo != null || errorDescripcion != null) return; // el diálogo sigue abierto

            String prioridad = prioridadDe(rgPrioridad.getCheckedRadioButtonId());
            if (existente == null) {
                tareaViewModel.crearTarea(titulo, descripcion, prioridad);
            } else {
                tareaViewModel.actualizarTarea(existente.getId(), titulo, descripcion, prioridad);
            }
            dialogo.dismiss();
        });
    }

    private int radioDe(String prioridad) {
        if (TareaViewModel.ALTA.equals(prioridad)) return R.id.rbAlta;
        if (TareaViewModel.BAJA.equals(prioridad)) return R.id.rbBaja;
        return R.id.rbMedia;
    }

    private String prioridadDe(int radioId) {
        if (radioId == R.id.rbAlta) return TareaViewModel.ALTA;
        if (radioId == R.id.rbBaja) return TareaViewModel.BAJA;
        return TareaViewModel.MEDIA;
    }

    // ---------- Sesión ----------

    private void cerrarSesion() {
        tareaViewModel.detenerEscucha(); // deja de leer datos del usuario antes de salir
        authViewModel.cerrarSesion();
        irALogin();
    }

    private void irALogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
