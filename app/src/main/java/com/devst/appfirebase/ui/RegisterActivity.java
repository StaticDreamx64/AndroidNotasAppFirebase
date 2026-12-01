package com.devst.appfirebase.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.devst.appfirebase.R;
import com.devst.appfirebase.viewmodel.AuthViewModel;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Pantalla de registro de usuarios nuevos (correo + contraseña).
 */
public class RegisterActivity extends AppCompatActivity {

    private TextInputLayout tilEmail, tilPassword, tilConfirmar;
    private TextInputEditText etEmail, etPassword, etConfirmar;
    private Button btnRegistrar, btnIrLogin;
    private ProgressBar progreso;

    private AuthViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        UiUtils.aplicarInsets(findViewById(R.id.root));

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirmar = findViewById(R.id.tilConfirmar);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmar = findViewById(R.id.etConfirmar);
        btnRegistrar = findViewById(R.id.btnRegistrar);
        btnIrLogin = findViewById(R.id.btnIrLogin);
        progreso = findViewById(R.id.progreso);

        setupObservers();
        setupListeners();
    }

    private void setupObservers() {
        // Al registrarse, Firebase deja la sesión iniciada: pasamos directo a la lista de tareas
        viewModel.getAutenticado().observe(this, ok -> {
            if (Boolean.TRUE.equals(ok)) {
                Toast.makeText(this, "Cuenta creada correctamente", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        });

        viewModel.getCargando().observe(this, cargando -> {
            boolean ocupado = Boolean.TRUE.equals(cargando);
            progreso.setVisibility(ocupado ? View.VISIBLE : View.GONE);
            btnRegistrar.setEnabled(!ocupado);
            btnIrLogin.setEnabled(!ocupado);
        });

        viewModel.getMensaje().observe(this, texto -> {
            if (texto != null) {
                Toast.makeText(this, texto, Toast.LENGTH_LONG).show();
                viewModel.mensajeMostrado();
            }
        });
    }

    private void setupListeners() {
        btnRegistrar.setOnClickListener(v -> intentarRegistro());

        etConfirmar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                intentarRegistro();
                return true;
            }
            return false;
        });

        // Volver al login
        btnIrLogin.setOnClickListener(v -> finish());
    }

    private void intentarRegistro() {
        String email = textoDe(etEmail);
        String password = textoDe(etPassword);
        String confirmar = textoDe(etConfirmar);

        String errorEmail = viewModel.validarEmail(email);
        String errorPassword = viewModel.validarPassword(password);
        String errorConfirmar = viewModel.validarConfirmacion(password, confirmar);
        tilEmail.setError(errorEmail);
        tilPassword.setError(errorPassword);
        tilConfirmar.setError(errorConfirmar);

        if (errorEmail == null && errorPassword == null && errorConfirmar == null) {
            if (!UiUtils.hayConexion(this)) {
                Toast.makeText(this, R.string.sin_conexion, Toast.LENGTH_LONG).show();
                return;
            }
            viewModel.registrar(email, password);
        }
    }

    private String textoDe(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString();
    }
}
