package com.devst.appfirebase.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.devst.appfirebase.R;
import com.devst.appfirebase.model.Nota;
import com.devst.appfirebase.viewmodel.NotaViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;
import java.util.Locale;

/**
 * Notas locales guardadas en SQLite. Funciona sin internet.
 * Muestra un resumen por categoría (TableLayout) y la lista de notas (RecyclerView).
 */
public class NotasActivity extends AppCompatActivity implements NotaAdapter.Listener {

    private View raiz;
    private MaterialToolbar toolbar;
    private TableLayout tablaResumen;
    private TextView tvVacio;
    private RecyclerView rvNotas;
    private ExtendedFloatingActionButton fabNueva;

    private NotaAdapter adapter;
    private NotaViewModel viewModel;
    private LuzAutomatica luzAutomatica;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notas);
        UiUtils.aplicarInsets(findViewById(R.id.root));

        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) { // sin sesión no se muestran notas
            finish();
            return;
        }

        viewModel = new ViewModelProvider(this).get(NotaViewModel.class);
        viewModel.iniciar(usuario.getUid());
        luzAutomatica = new LuzAutomatica(this);

        raiz = findViewById(R.id.root);
        toolbar = findViewById(R.id.toolbar);
        tablaResumen = findViewById(R.id.tablaResumen);
        tvVacio = findViewById(R.id.tvVacio);
        rvNotas = findViewById(R.id.rvNotas);
        fabNueva = findViewById(R.id.fabNueva);

        adapter = new NotaAdapter(this);
        rvNotas.setLayoutManager(new LinearLayoutManager(this));
        rvNotas.setAdapter(adapter);

        toolbar.setNavigationOnClickListener(v -> finish());

        // Intent EXPLÍCITO: se indica la clase exacta de la pantalla que se abre
        fabNueva.setOnClickListener(v ->
                startActivity(new Intent(this, NotaEditorActivity.class)));

        setupObservers();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Al volver del editor se relee la base para mostrar los cambios
        if (viewModel != null) viewModel.cargar();
        if (luzAutomatica != null) luzAutomatica.iniciar();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (luzAutomatica != null) luzAutomatica.detener();
    }

    private void setupObservers() {
        viewModel.getNotas().observe(this, this::mostrarNotas);

        viewModel.getMensaje().observe(this, texto -> {
            if (texto != null) {
                Snackbar.make(raiz, texto, Snackbar.LENGTH_SHORT).setAnchorView(fabNueva).show();
                viewModel.mensajeMostrado();
            }
        });
    }

    private void mostrarNotas(List<Nota> notas) {
        adapter.setNotas(notas);
        actualizarResumen(notas);
        tvVacio.setVisibility(notas.isEmpty() ? View.VISIBLE : View.GONE);
        rvNotas.setVisibility(notas.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // Llena la tabla: por cada categoría, cuántas notas hay y su importancia promedio
    private void actualizarResumen(List<Nota> notas) {
        int filas = tablaResumen.getChildCount();
        if (filas > 1) {
            tablaResumen.removeViews(1, filas - 1); // la fila 0 es el encabezado (está en el XML)
        }
        for (String categoria : getResources().getStringArray(R.array.categorias)) {
            int cantidad = 0;
            int suma = 0;
            for (Nota n : notas) {
                if (categoria.equals(n.getCategoria())) {
                    cantidad++;
                    suma += n.getImportancia();
                }
            }
            String promedio = cantidad == 0 ? "-"
                    : String.format(Locale.getDefault(), "%.1f", (double) suma / cantidad);
            tablaResumen.addView(crearFila(categoria, String.valueOf(cantidad), promedio));
        }
    }

    private TableRow crearFila(String... textos) {
        TableRow fila = new TableRow(this);
        int margen = (int) (8 * getResources().getDisplayMetrics().density);
        for (String texto : textos) {
            TextView celda = new TextView(this);
            celda.setText(texto);
            celda.setPadding(margen, margen / 2, margen, margen / 2);
            fila.addView(celda);
        }
        return fila;
    }

    // ---------- Callbacks del adaptador ----------

    @Override
    public void onEditar(Nota nota) {
        // Intent EXPLÍCITO con datos: se envía el ID de la nota a la otra pantalla
        Intent intent = new Intent(this, NotaEditorActivity.class);
        intent.putExtra(NotaEditorActivity.EXTRA_NOTA_ID, nota.getId());
        startActivity(intent);
    }

    @Override
    public void onEliminar(Nota nota) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.eliminar_nota_titulo)
                .setMessage(getString(R.string.eliminar_nota_mensaje, nota.getTitulo()))
                .setPositiveButton(R.string.eliminar, (d, w) -> {
                    if (viewModel.eliminar(nota)) {
                        ImagenUtils.borrar(nota.getFoto()); // también se borra el archivo de la foto
                    }
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }
}
