package com.devst.appfirebase.repositorio;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;

/**
 * Repositorio de autenticación: la única clase que habla con Firebase Authentication.
 * Firebase guarda y protege las contraseñas; la app nunca las almacena.
 */
public class AuthRepositorio {

    public interface Resultado {
        void onExito();
        void onError(String mensaje);
    }

    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    // Usuario conectado (null si no hay sesión). Firebase recuerda la sesión entre aperturas.
    public FirebaseUser getUsuarioActual() {
        return auth.getCurrentUser();
    }

    // REGISTRO: crea la cuenta con correo y contraseña. Si sale bien, queda con la sesión iniciada.
    public void registrar(String email, String password, Resultado resultado) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(r -> resultado.onExito())
                .addOnFailureListener(e -> resultado.onError(traducirError(e)));
    }

    // LOGIN
    public void iniciarSesion(String email, String password, Resultado resultado) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(r -> resultado.onExito())
                .addOnFailureListener(e -> resultado.onError(traducirError(e)));
    }

    // LOGOUT
    public void cerrarSesion() {
        auth.signOut();
    }

    // Convierte las excepciones de Firebase en mensajes entendibles para el usuario
    private String traducirError(Exception e) {
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return "La contraseña es muy débil (mínimo 6 caracteres)";
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "Ya existe una cuenta con ese correo";
        }
        if (e instanceof FirebaseAuthInvalidUserException
                || e instanceof FirebaseAuthInvalidCredentialsException) {
            return "Correo o contraseña incorrectos";
        }
        if (e instanceof FirebaseNetworkException) {
            return "Sin conexión a internet";
        }
        return "Error: " + e.getMessage();
    }
}
