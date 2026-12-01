# Mis Tareas (Android + Firebase + SQLite)

Aplicación Android en Java para gestionar **tareas en la nube** (con prioridad y ubicación GPS) y **notas privadas en el dispositivo** (con foto). Proyecto de la **Prueba Final de Programación Android**.

**Problema que resuelve:** los pendientes se anotan en lugares distintos y se pierden. La app reúne en un solo lugar una lista de tareas disponible en cualquier teléfono (Firestore), notas personales que funcionan sin internet (SQLite) y acciones rápidas para compartir, agendar o ver una tarea en un mapa.

## Capturas

| Login | Tareas | Nueva tarea con ubicación |
|:---:|:---:|:---:|
| ![Login](docs/capturas/01_login.png) | ![Tareas](docs/capturas/02_tareas.png) | ![Nueva tarea](docs/capturas/03_nueva_tarea_ubicacion.png) |

| Mapa | Notas locales | Editor de nota |
|:---:|:---:|:---:|
| ![Mapa](docs/capturas/04_mapa.png) | ![Notas](docs/capturas/05_notas.png) | ![Editor](docs/capturas/06_editor_nota.png) |

## Requisitos de ejecución

| Elemento | Versión |
|---|---|
| Android Gradle Plugin (AGP) | 8.13.0 |
| Gradle | 8.13 |
| compileSdk / targetSdk | 36 |
| minSdk | 29 (Android 10) |
| Java | 11 |
| Android Studio | versión reciente compatible con AGP 8.13 |
| Servicios | Firebase (Authentication + Cloud Firestore), Google Play Services (ubicación), osmdroid 6.1.20 (mapa OpenStreetMap) |

## Cómo ejecutarla

1. Clonar el repositorio y abrirlo en Android Studio. Esperar a que termine **Sync**.
2. Crear un proyecto de **pruebas** en [Firebase Console](https://console.firebase.google.com) y registrar la app Android con el paquete `com.devst.appfirebase`.
3. Descargar `google-services.json` y dejarlo en `app/`. **Comprobar que su `project_id` es el mismo proyecto que se ve en la consola.**
4. Activar **Authentication > Método de acceso > Correo electrónico/contraseña**.
5. Crear **Cloud Firestore** y pegar el contenido de `firestore.rules` en la pestaña *Reglas* > **Publicar**.
6. Ejecutar en un emulador o teléfono con Google Play Services (el mapa necesita internet; no requiere clave de API).

> Usar solo datos de prueba: no se deben subir credenciales privadas ni datos personales reales.

## Cómo generar el APK

- **Depuración:** *Build > Build Bundle(s) / APK(s) > Build APK(s)*. Queda en `app/build/outputs/apk/debug/app-debug.apk`.
- **Por consola:** `./gradlew assembleDebug` (en Windows: `gradlew.bat assembleDebug`).
- El APK se instala copiándolo al teléfono (hay que permitir «instalar apps desconocidas») o con `adb install app-debug.apk`.

## Funcionalidades

- **Autenticación (Firebase Auth):** registro, inicio y cierre de sesión con correo y contraseña. Las pantallas internas redirigen al login si no hay sesión.
- **Tareas (Cloud Firestore):** CRUD completo con lista en tiempo real, prioridad (Alta, Media, Baja), estado y ubicación opcional. Confirmación antes de eliminar.
- **Notas (SQLite):** CRUD completo con categoría (Spinner), importancia (RatingBar) y foto. Los datos persisten al cerrar la app y funcionan sin internet.
- **GPS y mapa:** botón «Usar mi ubicación» (permiso en tiempo de ejecución) y mapa de OpenStreetMap con un marcador por tarea, del color de su prioridad.
- **Hilo en segundo plano:** exportación a CSV con `ExecutorService` y barra de progreso, sin bloquear la interfaz.
- **Sensor de luz:** modo oscuro automático según la luminosidad (se activa desde el menú).
- **Multimedia:** imágenes (cámara y galería) y audio (sonido al completar una tarea).
- **Validaciones:** campos obligatorios, largo mínimo y máximo, formato de correo, contraseñas iguales y títulos duplicados.
- **Seguridad:** reglas de Firestore por usuario, consultas SQLite parametrizadas, `FileProvider` para compartir archivos, permisos en tiempo de ejecución.

## Intents

**Implícitos (7)**

| N° | Intent | Dónde | Uso |
|---|---|---|---|
| 1 | `ACTION_SEND` (text/plain) | `Acciones.compartir` | Compartir una tarea |
| 2 | `ACTION_INSERT` (`CalendarContract.Events`) | `Acciones.agendarEnCalendario` | Agendar una tarea en el calendario |
| 3 | `ACTION_SENDTO` (`mailto:`) | `Acciones.enviarPorCorreo` | Enviar una tarea por correo |
| 4 | `ACTION_VIEW` (`geo:`) | `Acciones.verEnMapa` | Ver la ubicación de una tarea en una app de mapas |
| 5 | `ACTION_SEND` (text/csv, `FileProvider`) | `Acciones.compartirArchivo` | Compartir el CSV exportado |
| 6 | `MediaStore.ACTION_IMAGE_CAPTURE` | `NotaEditorActivity` | Tomar una foto para una nota |
| 7 | `ACTION_GET_CONTENT` (image/*) | `NotaEditorActivity` | Elegir una foto de la galería |

**Explícitos (8 usos)**

| Origen | Destino | Datos (`putExtra`) |
|---|---|---|
| `LoginActivity` | `RegisterActivity` | — |
| `LoginActivity` | `MainActivity` | — |
| `RegisterActivity` | `MainActivity` | — |
| `MainActivity` | `NotasActivity` | — |
| `MainActivity` | `MapaActivity` | títulos, prioridades, latitudes y longitudes |
| `NotasActivity` | `NotaEditorActivity` (nueva) | — |
| `NotasActivity` | `NotaEditorActivity` (editar) | ID de la nota |
| `MainActivity` | `LoginActivity` (cerrar sesión) | flags `NEW_TASK` + `CLEAR_TASK` |

## Pasos de prueba

1. **Navegación:** iniciar sesión, abrir Notas, Editor y Mapa, volver atrás, cerrar sesión.
2. **Validaciones:** probar correo inválido, contraseña corta, título vacío, título repetido y descripción de más de 200 caracteres.
3. **SQLite:** crear una nota con foto, cerrar la app, abrirla y comprobar que sigue; repetir sin internet.
4. **Firestore:** crear, editar, completar y eliminar una tarea y comprobarlo en Firebase Console.
5. **Seguridad y permisos:** entrar con una segunda cuenta (no ve las tareas de la primera), probar el *Rules Playground* de Firebase y negar el permiso de ubicación.
6. **GPS y mapa:** poner una ubicación en el emulador (*Extended controls > Location*), guardarla en una tarea y abrir el mapa.
7. **Hilo y sensor:** exportar a CSV (barra de progreso) y activar el modo oscuro automático.

El detalle de resultados está en el informe de la solución.

## Arquitectura (MVVM)

```
ui/          LoginActivity, RegisterActivity, MainActivity, NotasActivity, NotaEditorActivity,
             MapaActivity, adaptadores, Acciones (Intents), UbicacionHelper (GPS),
             LuzAutomatica (sensor), ExportadorCsv (hilo), ImagenUtils
viewmodel/   AuthViewModel, TareaViewModel, NotaViewModel      (validaciones y estado)
repositorio/ AuthRepositorio, TareaRepositorio (Firestore), NotaRepositorio (SQLite)
model/       Tarea, Nota
```

## Seguridad de Firestore

`firestore.rules` permite leer, crear, editar y eliminar una tarea solo a su dueño (`uid`), valida los campos (título de 3 a 60 caracteres, descripción hasta 200, prioridad, estado y rango de latitud y longitud), impide cambiar el dueño y bloquea todo lo demás.
