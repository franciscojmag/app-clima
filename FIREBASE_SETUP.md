# Configuración de Firebase

La app ya contiene el flujo de autenticación por correo/contraseña y el diario en Cloud Firestore. Para conectar el backend del equipo:

1. En Firebase Console, crea o abre el proyecto compartido y agrega una app Android con el ID `com.example.clima`.
2. Descarga `google-services.json` y colócalo en la carpeta `app/` (junto a `app/build.gradle.kts`). No lo pongas dentro de `src/`.
3. En **Authentication → Sign-in method**, habilita **Correo electrónico/contraseña** y **Anónimo** para permitir el acceso como invitado.
4. En **Firestore Database**, crea la base de datos y publica las reglas del archivo `firestore.rules`.
5. En Android Studio, pulsa **Sync Project with Gradle Files** y ejecuta la app.

Los documentos se guardan en `users/{uid}/visits/{documentId}`. Las reglas limitan lectura y escritura al UID autenticado. No habilites reglas públicas para resolver errores de permisos.
