package com.devst.appfirebase.viewmodel;

import android.util.Patterns;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.devst.appfirebase.repositorio.AuthRepositorio;
import com.google.firebase.auth.FirebaseUser;

/**
 * ViewModel de las pantallas de Login y Registro (y del cierre de sesión).
 */
public class AuthViewModel extends ViewModel {

    private static final int PASSWORD_MIN = 6; // mínimo que exige Firebase Authentication

    private final AuthRepositorio repositorio = new AuthRepositorio();

    private final MutableLiveData<Boolean> autenticado = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<String> mensaje = new MutableLiveData<>();

    // --- Getters para que la Vista "observe" ---

    public LiveData<Boolean> getAutenticado() { return autenticado; }

    public LiveData<Boolean> getCargando() { return cargando; }

    public LiveData<String> getMensaje() { return mensaje; }

    public void mensajeMostrado() { mensaje.setValue(null); }

    // --- Sesión ---

    public FirebaseUser getUsuarioActual() {
        return repositorio.getUsuarioActual();
    }

    public void cerrarSesion() {
        repositorio.cerrarSesion();
    }

    // --- Validaciones (devuelven el texto del error o null si está bien) ---

    public String validarEmail(String email) {
        if (email == null || email.trim().isEmpty()) return "El correo es obligatorio";
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) return "Correo no válido";
        return null;
    }

    public String validarPassword(String password) {
        if (password == null || password.isEmpty()) return "La contraseña es obligatoria";
        if (password.length() < PASSWORD_MIN) return "Mínimo " + PASSWORD_MIN + " caracteres";
        return null;
    }

    public String validarConfirmacion(String password, String confirmacion) {
        if (confirmacion == null || confirmacion.isEmpty()) return "Repite la contraseña";
        if (!confirmacion.equals(password)) return "Las contraseñas no coinciden";
        return null;
    }

    // --- Acciones que llama la Vista ---

    public void iniciarSesion(String email, String password) {
        cargando.setValue(true);
        repositorio.iniciarSesion(email.trim(), password, resultado());
    }

    public void registrar(String email, String password) {
        cargando.setValue(true);
        repositorio.registrar(email.trim(), password, resultado());
    }

    private AuthRepositorio.Resultado resultado() {
        return new AuthRepositorio.Resultado() {
            @Override
            public void onExito() {
                cargando.postValue(false);
                autenticado.postValue(true);
            }

            @Override
            public void onError(String texto) {
                cargando.postValue(false);
                mensaje.postValue(texto);
            }
        };
    }
}
