# Mis Tareas (Android + Firebase)

Aplicación Android en Java para gestionar una lista de tareas personal.
Usa **Cloud Firestore** (base de datos en la nube) y **Firebase Authentication** (correo y contraseña).
Cada usuario ve y modifica únicamente sus propias tareas.

## Funciones
- Registro, inicio y cierre de sesión con correo y contraseña.
- CRUD de tareas: crear, ver (lista en tiempo real), editar, marcar como hecha y eliminar.
- Cada tarea tiene: título, descripción, prioridad (Alta/Media/Baja), estado (completada) y fecha de creación.
- Validaciones de formularios y mensajes de resultado.
- Reglas de seguridad de Firestore (`firestore.rules`).

## Arquitectura (MVVM)
```
ui/          LoginActivity, RegisterActivity, MainActivity, TareaAdapter   (pantallas)
viewmodel/   AuthViewModel, TareaViewModel                                 (validaciones y estado)
repositorio/ AuthRepositorio, TareaRepositorio                             (acceso a Firebase)
model/       Tarea                                                         (documento de Firestore)
```

## Cómo ejecutarla
1. Crear un proyecto en [Firebase Console](https://console.firebase.google.com) y registrar la app Android con el paquete `com.devst.appfirebase`.
2. Descargar `google-services.json` y dejarlo en `app/`.
3. Activar **Authentication > Método de acceso > Correo electrónico/contraseña**.
4. Crear la base de datos **Cloud Firestore** y pegar el contenido de `firestore.rules` en la pestaña *Reglas*.
5. Abrir el proyecto en Android Studio, sincronizar Gradle y ejecutar (minSdk 31).
