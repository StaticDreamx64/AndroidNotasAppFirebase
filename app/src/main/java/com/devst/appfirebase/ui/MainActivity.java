package com.devst.appfirebase.ui;

import android.Manifest;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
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

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pantalla principal: lista de tareas del usuario conectado (CRUD completo).
 */
public class MainActivity extends AppCompatActivity implements TareaAdapter.Listener {

    private View raiz;
    private MaterialToolbar toolbar;
    private TextView tvResumen, tvVacio;
    private RecyclerView rvTareas;
    private ExtendedFloatingActionButton fabNueva;
    private ProgressBar progresoExportar;

    private LuzAutomatica luzAutomatica;   // sensor de luz
    private MediaPlayer reproductor;       // sonido al completar una tarea
    private boolean exportando = false;

    private TareaAdapter adapter;
    private TareaViewModel tareaViewModel;
    private AuthViewModel authViewModel;

    // Permiso de ubicación (GPS): se pide en tiempo de ejecución cuando el usuario toca "Usar mi ubicación".
    // Qué hacer cuando el usuario lo conceda se guarda en alConcederUbicacion.
    private Runnable alConcederUbicacion;
    private final ActivityResultLauncher<String[]> permisoUbicacion = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), resultado -> {
                Runnable accion = alConcederUbicacion;
                alConcederUbicacion = null;
                if (UbicacionHelper.tienePermiso(this)) {
                    if (accion != null) accion.run();
                } else {
                    Toast.makeText(this, R.string.permiso_ubicacion_denegado, Toast.LENGTH_LONG).show();
                }
            });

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
        progresoExportar = findViewById(R.id.progresoExportar);
        luzAutomatica = new LuzAutomatica(this);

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
            if (item.getItemId() == R.id.action_notas) {
                // Intent EXPLÍCITO: abre la pantalla de notas locales (SQLite)
                startActivity(new Intent(this, NotasActivity.class));
                return true;
            }
            if (item.getItemId() == R.id.action_mapa) {
                abrirMapa();
                return true;
            }
            if (item.getItemId() == R.id.action_exportar) {
                exportarCsv();
                return true;
            }
            if (item.getItemId() == R.id.action_luz) {
                alternarModoAutomatico(item);
                return true;
            }
            return false;
        });

        // La casilla del menú refleja el ajuste guardado
        MenuItem itemLuz = toolbar.getMenu().findItem(R.id.action_luz);
        if (itemLuz != null) itemLuz.setChecked(LuzAutomatica.estaActivado(this));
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
        avisarSiSinConexion();
        tareaViewModel.cambiarEstado(tarea.getId(), completada);
        if (completada) reproducirSonido();
    }

    // Menú de la tarjeta: cada opción lanza un Intent IMPLÍCITO (ver clase Acciones)
    @Override
    public void onMas(View anchor, Tarea tarea) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenuInflater().inflate(R.menu.menu_tarea, menu.getMenu());
        // "Ver en el mapa" solo aparece si la tarea tiene ubicación
        menu.getMenu().findItem(R.id.accion_ubicacion).setVisible(tarea.tieneUbicacion());
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.accion_compartir) {
                Acciones.compartir(this, tarea);
                return true;
            }
            if (id == R.id.accion_calendario) {
                Acciones.agendarEnCalendario(this, tarea);
                return true;
            }
            if (id == R.id.accion_correo) {
                Acciones.enviarPorCorreo(this, tarea);
                return true;
            }
            if (id == R.id.accion_ubicacion) {
                Acciones.verEnMapa(this, tarea);
                return true;
            }
            return false;
        });
        menu.show();
    }

    // Firestore guarda los cambios sin internet y los envía al volver la conexión; se avisa al usuario
    private void avisarSiSinConexion() {
        if (!UiUtils.hayConexion(this)) {
            Snackbar.make(raiz, R.string.sin_conexion_aviso, Snackbar.LENGTH_LONG).show();
        }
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
                .setPositiveButton(R.string.eliminar, (d, w) -> {
                    avisarSiSinConexion();
                    tareaViewModel.eliminarTarea(tarea.getId());
                })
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
        TextView tvUbicacion = vista.findViewById(R.id.tvUbicacion);
        Button btnUbicacion = vista.findViewById(R.id.btnUbicacion);
        Button btnQuitarUbicacion = vista.findViewById(R.id.btnQuitarUbicacion);

        // Ubicación elegida en este diálogo: [0] = latitud, [1] = longitud (null = sin ubicación)
        final Double[] ubicacion = new Double[2];

        // Actualiza el texto y el botón "Quitar" según haya o no ubicación
        final Runnable refrescarUbicacion = () -> {
            boolean hay = ubicacion[0] != null && ubicacion[1] != null;
            tvUbicacion.setText(hay
                    ? getString(R.string.ubicacion_guardada, String.format(Locale.US, "%.5f, %.5f", ubicacion[0], ubicacion[1]))
                    : getString(R.string.sin_ubicacion));
            btnQuitarUbicacion.setVisibility(hay ? View.VISIBLE : View.GONE);
        };

        if (existente != null) {
            etTitulo.setText(existente.getTitulo());
            etDescripcion.setText(existente.getDescripcion());
            rgPrioridad.check(radioDe(existente.getPrioridad()));
            ubicacion[0] = existente.getLatitud();
            ubicacion[1] = existente.getLongitud();
        } else {
            rgPrioridad.check(R.id.rbMedia);
        }
        refrescarUbicacion.run();

        // GPS: pide la ubicación actual (y el permiso si todavía no lo tiene)
        btnUbicacion.setOnClickListener(v -> {
            Runnable obtener = () -> {
                btnUbicacion.setEnabled(false);
                tvUbicacion.setText(R.string.obteniendo_ubicacion);
                UbicacionHelper.obtener(this, new UbicacionHelper.Callback() {
                    @Override
                    public void onUbicacion(double latitud, double longitud) {
                        ubicacion[0] = latitud;
                        ubicacion[1] = longitud;
                        btnUbicacion.setEnabled(true);
                        refrescarUbicacion.run();
                    }

                    @Override
                    public void onError(String mensaje) {
                        btnUbicacion.setEnabled(true);
                        refrescarUbicacion.run();
                        Toast.makeText(MainActivity.this, mensaje, Toast.LENGTH_LONG).show();
                    }
                });
            };
            if (UbicacionHelper.tienePermiso(this)) {
                obtener.run();
            } else {
                alConcederUbicacion = obtener; // se ejecuta si el usuario acepta el permiso
                permisoUbicacion.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION});
            }
        });

        btnQuitarUbicacion.setOnClickListener(v -> {
            ubicacion[0] = null;
            ubicacion[1] = null;
            refrescarUbicacion.run();
        });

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

            String errorTitulo = tareaViewModel.validarTitulo(titulo, existente != null ? existente.getId() : null);
            String errorDescripcion = tareaViewModel.validarDescripcion(descripcion);
            tilTitulo.setError(errorTitulo);
            tilDescripcion.setError(errorDescripcion);
            if (errorTitulo != null || errorDescripcion != null) return; // el diálogo sigue abierto

            String prioridad = prioridadDe(rgPrioridad.getCheckedRadioButtonId());
            avisarSiSinConexion();
            if (existente == null) {
                tareaViewModel.crearTarea(titulo, descripcion, prioridad, ubicacion[0], ubicacion[1]);
            } else {
                tareaViewModel.actualizarTarea(existente.getId(), titulo, descripcion, prioridad,
                        ubicacion[0], ubicacion[1]);
            }
            dialogo.dismiss();
        });
    }

    // ---------- Mapa ----------

    // Intent EXPLÍCITO con putExtra: envía a MapaActivity solo las tareas que tienen ubicación
    private void abrirMapa() {
        List<Tarea> todas = tareaViewModel.getTareas().getValue();
        ArrayList<String> titulos = new ArrayList<>();
        ArrayList<String> prioridades = new ArrayList<>();
        List<Double> lats = new ArrayList<>();
        List<Double> lngs = new ArrayList<>();
        if (todas != null) {
            for (Tarea t : todas) {
                if (t.tieneUbicacion()) {
                    titulos.add(t.getTitulo());
                    prioridades.add(t.getPrioridad());
                    lats.add(t.getLatitud());
                    lngs.add(t.getLongitud());
                }
            }
        }
        if (titulos.isEmpty()) {
            Snackbar.make(raiz, R.string.sin_tareas_ubicadas, Snackbar.LENGTH_LONG).show();
            return;
        }
        double[] latitudes = new double[lats.size()];
        double[] longitudes = new double[lngs.size()];
        for (int i = 0; i < latitudes.length; i++) {
            latitudes[i] = lats.get(i);
            longitudes[i] = lngs.get(i);
        }
        Intent intent = new Intent(this, MapaActivity.class);
        intent.putStringArrayListExtra(MapaActivity.EXTRA_TITULOS, titulos);
        intent.putStringArrayListExtra(MapaActivity.EXTRA_PRIORIDADES, prioridades);
        intent.putExtra(MapaActivity.EXTRA_LATITUDES, latitudes);
        intent.putExtra(MapaActivity.EXTRA_LONGITUDES, longitudes);
        startActivity(intent);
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

    // ---------- Exportar a CSV (proceso en segundo plano) ----------

    private void exportarCsv() {
        if (exportando) return;
        exportando = true;
        progresoExportar.setProgress(0);
        progresoExportar.setVisibility(View.VISIBLE);

        // Se entrega una copia de la lista: el hilo trabaja con sus propios datos
        List<Tarea> copia = new ArrayList<>(tareaViewModel.getTareas().getValue());
        ExportadorCsv.exportar(this, authViewModel.getUsuarioActual().getUid(), copia,
                new ExportadorCsv.Callback() {
                    @Override
                    public void onProgreso(int porcentaje) {
                        if (!isDestroyed()) progresoExportar.setProgress(porcentaje);
                    }

                    @Override
                    public void onTerminado(File archivo) {
                        exportando = false;
                        if (isDestroyed()) return;
                        progresoExportar.setVisibility(View.GONE);
                        Snackbar.make(raiz, R.string.exportacion_lista, Snackbar.LENGTH_SHORT).show();
                        Acciones.compartirArchivo(MainActivity.this, archivo);
                    }

                    @Override
                    public void onError(String mensaje) {
                        exportando = false;
                        if (isDestroyed()) return;
                        progresoExportar.setVisibility(View.GONE);
                        Snackbar.make(raiz, mensaje, Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    // ---------- Sensor de luz ----------

    private void alternarModoAutomatico(MenuItem item) {
        boolean activar = !item.isChecked();
        if (activar && !luzAutomatica.haySensor()) {
            Snackbar.make(raiz, R.string.sin_sensor_luz, Snackbar.LENGTH_LONG).show();
            return;
        }
        item.setChecked(activar);
        LuzAutomatica.guardarActivado(this, activar);
        if (activar) {
            luzAutomatica.iniciar();
        } else {
            luzAutomatica.detener();
            LuzAutomatica.restablecer();
        }
    }

    // ---------- Audio ----------

    // Reproduce un sonido corto (res/raw/ding.wav) y libera el reproductor al terminar
    private void reproducirSonido() {
        liberarReproductor();
        reproductor = MediaPlayer.create(this, R.raw.ding); // devuelve null si falla
        if (reproductor == null) return;
        reproductor.setOnCompletionListener(mp -> liberarReproductor());
        reproductor.start();
    }

    private void liberarReproductor() {
        if (reproductor != null) {
            reproductor.release();
            reproductor = null;
        }
    }

    // ---------- Ciclo de vida ----------

    @Override
    protected void onResume() {
        super.onResume();
        if (luzAutomatica != null) luzAutomatica.iniciar(); // el sensor solo trabaja con la pantalla visible
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (luzAutomatica != null) luzAutomatica.detener();
    }

    @Override
    protected void onStop() {
        super.onStop();
        liberarReproductor();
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
