# Expense Android

Proyecto Android nativo en Kotlin para agregar un widget a la pantalla de inicio.

## Comportamiento

- El widget abre un formulario rapido.
- El formulario pide monto y descripcion.
- La fecha se usa automaticamente como la fecha actual.
- El gasto se envia a la API existente usando el token de Firebase.

## Abrir el proyecto

1. Instala Android Studio con Android SDK.
2. Abre Android Studio.
3. Selecciona **Open** y elige esta carpeta:
   `expense-android`
4. Espera a que Gradle sincronice el proyecto.
5. Ejecuta la app en un emulador o dispositivo.

## Configurar Firebase

La app usa el mismo proyecto Firebase que el frontend.

1. Abre Firebase Console > Project settings > Your apps.
2. Agrega una app Android con el package name:
   `com.expense.android`
3. Descarga `google-services.json`.
4. Copia el archivo en:
   `expense-android/app/google-services.json`

Sin este archivo no podras iniciar sesion desde Android.

## Configurar la API

La URL predeterminada esta en `app/build.gradle.kts`:

```kotlin
buildConfigField("String", "API_BASE_URL", "\"https://expense-theta-smoky.vercel.app/v1/\"")
```

Cambia esa URL si el backend usa otro dominio.

## Agregar el widget

1. Instala y abre la app una vez.
2. Inicia sesion.
3. Mantén presionado un espacio vacio en la pantalla de inicio.
4. Selecciona **Widgets**.
5. Busca **Gastos**.
6. Arrastra el widget a la pantalla.

Al tocarlo se abre el formulario rapido para registrar el gasto.

## APK automático

El proyecto incluye un workflow de GitHub Actions que compila un APK de
debug en cada push a `main`, pull request y ejecución manual.

Para descargarlo:

1. Abre la pestaña **Actions** del repositorio.
2. Selecciona una ejecución de **Android APK**.
3. Baja a **Artifacts** y descarga `expense-android-debug`.
