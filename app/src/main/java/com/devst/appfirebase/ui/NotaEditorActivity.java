package com.devst.appfirebase.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;

import com.devst.appfirebase.R;
import com.devst.appfirebase.model.Nota;
import com.devst.appfirebase.viewmodel.NotaViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.io.File;
import java.io.IOException;

/**
 * Crear o editar una nota. Si llega el extra EXTRA_NOTA_ID se edita esa nota;
 * si no, se crea una nueva. Usa Spinner, RatingBar, ImageView y dos Intents
 * implícitos (cámara y galería).
 */
public class NotaEditorActivity extends AppCompatActivity {

    // Clave del dato que envía NotasActivity con putExtra
    public static final String EXTRA_NOTA_ID = "nota_id";

    // Claves para guardar el estado si la pantalla se destruye (p. ej. al girar o mientras está la cámara)
    private static final String KEY_FOTO_ACTUAL = "foto_actual";
    private static final String KEY_FOTO_ORIGINAL = "foto_original";
    private static final String KEY_FOTO_TEMPORAL = "foto_temporal";

    private View raiz;
    private TextInputLayout tilTitulo, tilContenido;
    private TextInputEditText etTitulo, etContenido;
    private Spinner spCategoria;
    private RatingBar ratingImportancia;
    private ImageView ivFoto;
    private Button btnCamara, btnGaleria, btnQuitarFoto, btnGuardar;

    private NotaViewModel viewModel;
    private long notaId = 0;          // 0 = nota nueva
    private String fotoOriginal;      // foto que tenía la nota al abrir el editor
    private String fotoActual;        // foto que se está mostrando ahora
    private String fotoTemporal;      // archivo donde la cámara está guardando la foto
    private boolean guardada = false;

    // Resultado de la cámara (se registra aquí, antes de que la Activity empiece)
    private final ActivityResultLauncher<Intent> camaraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() == RESULT_OK && fotoTemporal != null) {
                    reemplazarFoto(fotoTemporal);
                } else {
                    ImagenUtils.borrar(fotoTemporal); // se canceló: se borra el archivo vacío
                }
                fotoTemporal = null;
            });

    // Resultado de la galería
    private final ActivityResultLauncher<Intent> galeriaLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                Intent datos = resultado.getData();
                if (resultado.getResultCode() == RESULT_OK && datos != null && datos.getData() != null) {
                    try {
                        File copia = ImagenUtils.copiarDesdeUri(this, datos.getData());
                        reemplazarFoto(copia.getAbsolutePath());
                    } catch (IOException e) {
                        Snackbar.make(raiz, "No se pudo cargar la imagen: " + e.getMessage(),
                                Snackbar.LENGTH_LONG).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nota_editor);
        UiUtils.aplicarInsets(findViewById(R.id.root));

        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) {
            finish();
            return;
        }

        viewModel = new ViewModelProvider(this).get(NotaViewModel.class);
        viewModel.iniciar(usuario.getUid());

        raiz = findViewById(R.id.root);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        tilTitulo = findViewById(R.id.tilTitulo);
        tilContenido = findViewById(R.id.tilContenido);
        etTitulo = findViewById(R.id.etTitulo);
        etContenido = findViewById(R.id.etContenido);
        spCategoria = findViewById(R.id.spCategoria);
        ratingImportancia = findViewById(R.id.ratingImportancia);
        ivFoto = findViewById(R.id.ivFoto);
        btnCamara = findViewById(R.id.btnCamara);
        btnGaleria = findViewById(R.id.btnGaleria);
        btnQuitarFoto = findViewById(R.id.btnQuitarFoto);
        btnGuardar = findViewById(R.id.btnGuardar);

        // Spinner con las categorías (vienen de strings.xml)
        ArrayAdapter<CharSequence> adaptador = ArrayAdapter.createFromResource(
                this, R.array.categorias, android.R.layout.simple_spinner_item);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategoria.setAdapter(adaptador);

        // Dato recibido desde la pantalla anterior (0 si no se envió nada = nota nueva)
        notaId = getIntent().getLongExtra(EXTRA_NOTA_ID, 0);
        toolbar.setTitle(notaId == 0 ? R.string.nueva_nota : R.string.editar_nota);
        toolbar.setNavigationOnClickListener(v -> finish());

        if (savedInstanceState != null) {
            // La pantalla se recreó: los textos los restaura Android, las rutas de las fotos las restauramos aquí
            fotoActual = savedInstanceState.getString(KEY_FOTO_ACTUAL);
            fotoOriginal = savedInstanceState.getString(KEY_FOTO_ORIGINAL);
            fotoTemporal = savedInstanceState.getString(KEY_FOTO_TEMPORAL);
        } else if (notaId != 0) {
            cargarNota();
        }
        mostrarFoto();

        viewModel.getMensaje().observe(this, texto -> {
            if (texto != null) {
                Snackbar.make(raiz, texto, Snackbar.LENGTH_LONG).show();
                viewModel.mensajeMostrado();
            }
        });

        btnCamara.setOnClickListener(v -> tomarFoto());
        btnGaleria.setOnClickListener(v -> elegirDeGaleria());
        btnQuitarFoto.setOnClickListener(v -> reemplazarFoto(null));
        btnGuardar.setOnClickListener(v -> guardar());
    }

    private void cargarNota() {
        Nota nota = viewModel.obtener(notaId);
        if (nota == null) {
            Toast.makeText(this, "La nota ya no existe", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        etTitulo.setText(nota.getTitulo());
        etContenido.setText(nota.getContenido());
        spCategoria.setSelection(indiceDeCategoria(nota.getCategoria()));
        ratingImportancia.setRating(nota.getImportancia());
        fotoOriginal = nota.getFoto();
        fotoActual = nota.getFoto();
    }

    private int indiceDeCategoria(String categoria) {
        for (int i = 0; i < spCategoria.getCount(); i++) {
            if (spCategoria.getItemAtPosition(i).toString().equals(categoria)) return i;
        }
        return 0;
    }

    // ---------- Fotos ----------

    // Intent implícito 4: ACTION_IMAGE_CAPTURE (abre la app de cámara)
    private void tomarFoto() {
        try {
            File archivo = ImagenUtils.nuevoArchivo(this);
            fotoTemporal = archivo.getAbsolutePath();
            // FileProvider entrega a la cámara una dirección segura (content://) para escribir la foto
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", archivo);
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            camaraLauncher.launch(intent);
        } catch (IOException e) {
            Snackbar.make(raiz, "No se pudo preparar la foto: " + e.getMessage(),
                    Snackbar.LENGTH_LONG).show();
        } catch (ActivityNotFoundException e) {
            ImagenUtils.borrar(fotoTemporal);
            fotoTemporal = null;
            Snackbar.make(raiz, "No hay una aplicación de cámara disponible",
                    Snackbar.LENGTH_LONG).show();
        }
    }

    // Intent implícito 5: ACTION_GET_CONTENT (abre el selector de imágenes de la galería)
    private void elegirDeGaleria() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        try {
            galeriaLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            Snackbar.make(raiz, "No hay una aplicación de galería disponible",
                    Snackbar.LENGTH_LONG).show();
        }
    }

    // Cambia la foto; si la anterior era una foto nueva aún no guardada, borra su archivo
    private void reemplazarFoto(String nueva) {
        if (fotoActual != null && !fotoActual.equals(fotoOriginal)) {
            ImagenUtils.borrar(fotoActual);
        }
        fotoActual = nueva;
        mostrarFoto();
    }

    private void mostrarFoto() {
        ImagenUtils.cargar(ivFoto, fotoActual, 800);
        btnQuitarFoto.setVisibility(fotoActual == null ? View.GONE : View.VISIBLE);
    }

    // ---------- Guardar ----------

    private void guardar() {
        String titulo = textoDe(etTitulo);
        String contenido = textoDe(etContenido);

        String errorTitulo = viewModel.validarTitulo(titulo, notaId);
        String errorContenido = viewModel.validarContenido(contenido);
        tilTitulo.setError(errorTitulo);
        tilContenido.setError(errorContenido);
        if (errorTitulo != null || errorContenido != null) return; // se queda en la pantalla

        Nota nota = new Nota();
        nota.setId(notaId);
        nota.setTitulo(titulo.trim());
        nota.setContenido(contenido.trim());
        nota.setCategoria(String.valueOf(spCategoria.getSelectedItem()));
        nota.setImportancia((int) ratingImportancia.getRating());
        nota.setFoto(fotoActual);

        if (viewModel.guardar(nota)) {
            guardada = true;
            // Si se cambió o quitó la foto, el archivo de la foto anterior ya no sirve
            if (fotoOriginal != null && !fotoOriginal.equals(fotoActual)) {
                ImagenUtils.borrar(fotoOriginal);
            }
            Toast.makeText(this, notaId == 0 ? "Nota creada" : "Nota actualizada",
                    Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private String textoDe(TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString();
    }

    // ---------- Ciclo de vida ----------

    @Override
    protected void onSaveInstanceState(Bundle salida) {
        super.onSaveInstanceState(salida);
        salida.putString(KEY_FOTO_ACTUAL, fotoActual);
        salida.putString(KEY_FOTO_ORIGINAL, fotoOriginal);
        salida.putString(KEY_FOTO_TEMPORAL, fotoTemporal);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Si el usuario sale sin guardar, se borran las fotos nuevas que quedaron sueltas
        if (isFinishing() && !guardada) {
            if (fotoActual != null && !fotoActual.equals(fotoOriginal)) {
                ImagenUtils.borrar(fotoActual);
            }
            ImagenUtils.borrar(fotoTemporal);
        }
    }
}
