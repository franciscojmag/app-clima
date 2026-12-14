# Clima

Aplicación móvil nativa para Android que permite consultar el pronóstico del tiempo por ciudad o por ubicación actual y guardar lugares en un diario personal en la nube.

El proyecto fue desarrollado en Kotlin con interfaces XML y Firebase. Integra los servicios públicos de [Open-Meteo](https://open-meteo.com/) para geocodificación y pronóstico, y Firebase Authentication y Cloud Firestore para las cuentas y el diario.

## Funciones

- Registro e inicio de sesión con correo y contraseña.
- Acceso como invitado mediante autenticación anónima.
- Restablecimiento de contraseña por correo electrónico.
- Búsqueda de ciudades y consulta de clima por ubicación actual.
- Solicitud de permisos de ubicación en tiempo de ejecución y búsqueda manual como alternativa.
- Temperatura actual, sensación térmica, mínima y máxima del día.
- Pronóstico por hora y navegación entre días.
- Apariencia clara, oscura o automática, con adaptación visual al día y la noche.
- Diario personal de lugares consultados, vinculado a la cuenta autenticada.
- Estados “Por visitar” y “Visitado”, notas, fecha, filtro y confirmación al guardar un lugar repetido.
- Mensajes de carga, validación y error para informar fallos de red, ubicación o autenticación.

## Tecnologías

- Kotlin y Android SDK.
- Layouts XML con `ConstraintLayout` y ViewBinding.
- `Intent` para navegación e intercambio de datos entre actividades.
- Retrofit y Gson para las peticiones REST a Open-Meteo.
- Corrutinas y `lifecycleScope` para trabajar con la red sin bloquear la interfaz.
- Google Play Services Location para obtener la ubicación del dispositivo.
- Firebase Authentication para las sesiones.
- Cloud Firestore para guardar el diario.
- RecyclerView para mostrar el pronóstico horario y los lugares guardados.

## Requisitos

- Android Studio con soporte para el Android Gradle Plugin configurado en el proyecto.
- JDK 11 o compatible con la versión de Gradle usada por el proyecto.
- Un dispositivo o emulador con Android 10 (API 29) o superior.
- Un proyecto Firebase configurado para la aplicación Android con identificador `com.example.clima`.

## Configurar Firebase

1. Crea o abre el proyecto del equipo en [Firebase Console](https://console.firebase.google.com/).
2. Registra una aplicación Android con el identificador `com.example.clima`.
3. Descarga `google-services.json` y colócalo en la carpeta `app/`, junto a `app/build.gradle.kts`.
4. En **Authentication → Método de acceso**, habilita **Correo electrónico/contraseña** y **Anónimo**.
5. Crea una base de datos de **Cloud Firestore**.
6. Publica las reglas del archivo [`firestore.rules`](firestore.rules) en Firestore. Las reglas limitan cada diario al UID autenticado.
7. Sincroniza el proyecto con Gradle en Android Studio.

La aplicación organiza los registros de esta forma:

```text
users/{uid}/visits/{documentId}
```

El archivo `google-services.json` debe corresponder al proyecto Firebase del equipo. No uses reglas públicas para resolver errores de permisos.

## Ejecutar

1. Clona el repositorio y ábrelo en Android Studio.
2. Configura Firebase siguiendo los pasos anteriores.
3. Sincroniza Gradle.
4. Selecciona un dispositivo Android con API 29 o superior y ejecuta la configuración `app`.

También puedes compilar desde la raíz del proyecto:

```bash
./gradlew :app:assembleDebug
```

En Windows:

```powershell
.\gradlew.bat :app:assembleDebug
```

## Estructura del código

```text
app/src/main/java/com/example/clima/
├── adapter/       Adaptadores para listas de clima y visitas
├── data/          Acceso a Cloud Firestore
├── model/         Modelos Kotlin para clima, geocodificación y visitas
├── network/       Clientes Retrofit y endpoints de Open-Meteo
├── util/          Preferencias de apariencia y utilidades
├── AuthActivity.kt
├── MainActivity.kt
└── DiaryActivity.kt

app/src/main/res/layout/   Interfaces XML
firestore.rules            Reglas de seguridad de Firestore
FIREBASE_SETUP.md          Guía breve de configuración de Firebase
```

## Servicios externos

- **Geocoding de Open-Meteo** resuelve el nombre de una ciudad a coordenadas.
- **Forecast de Open-Meteo** obtiene los datos actuales, horarios y diarios para esas coordenadas.
- Para convertir la ubicación del dispositivo a un nombre de lugar, la aplicación usa el geocodificador disponible en Android.
- Open-Meteo se consulta mediante HTTPS y no requiere una clave de API para este uso.

## Permisos

La aplicación solicita acceso a Internet y ubicación aproximada o precisa. La ubicación se solicita durante el uso de la función correspondiente. Si se deniega el permiso o no se obtiene una señal, se puede continuar buscando una ciudad manualmente.

## Estado del proyecto

La configuración de depuración se compiló correctamente con `:app:assembleDebug`. Para usar los servicios de Firebase, cada entorno debe tener el `google-services.json` correcto y las opciones de Authentication y las reglas de Firestore habilitadas en Firebase Console.
