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
 * Pantalla de inicio de sesión. Es la pantalla de entrada de la app.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private Button btnLogin, btnIrRegistro;
    private ProgressBar progreso;

    private AuthViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        UiUtils.aplicarInsets(findViewById(R.id.root));

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnIrRegistro = findViewById(R.id.btnIrRegistro);
        progreso = findViewById(R.id.progreso);

        setupObservers();
        setupListeners();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Si ya hay una sesión guardada, se salta el login
        if (viewModel.getUsuarioActual() != null) {
            irAPrincipal();
        }
    }

    private void setupObservers() {
        viewModel.getAutenticado().observe(this, ok -> {
            if (Boolean.TRUE.equals(ok)) irAPrincipal();
        });

        viewModel.getCargando().observe(this, cargando -> {
            boolean ocupado = Boolean.TRUE.equals(cargando);
            progreso.setVisibility(ocupado ? View.VISIBLE : View.GONE);
            btnLogin.setEnabled(!ocupado);
            btnIrRegistro.setEnabled(!ocupado);
        });

        viewModel.getMensaje().observe(this, texto -> {
            if (texto != null) {
                Toast.makeText(this, texto, Toast.LENGTH_LONG).show();
                viewModel.mensajeMostrado();
            }
        });
    }

    private void setupListeners() {
        btnLogin.setOnClickListener(v -> intentarLogin());

        // El botón "Listo" del teclado también inicia sesión
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                intentarLogin();
                return true;
            }
            return false;
        });

        btnIrRegistro.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void intentarLogin() {
        String email = textoDe(etEmail);
        String password = textoDe(etPassword);

        String errorEmail = viewModel.validarEmail(email);
        String errorPassword = viewModel.validarPassword(password);
        tilEmail.setError(errorEmail);
        tilPassword.setError(errorPassword);

        if (errorEmail == null && errorPassword == null) {
            if (!UiUtils.hayConexion(this)) {
                Toast.makeText(this, R.string.sin_conexion, Toast.LENGTH_LONG).show();
                return;
            }
            viewModel.iniciarSesion(email, password);
        }
    }

    private String textoDe(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString();
    }

    private void irAPrincipal() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
