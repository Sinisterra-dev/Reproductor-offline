# Luma — reproductor de música local

Luma es una aplicación Android nativa para descubrir y reproducir archivos de audio locales. La biblioteca se consulta mediante MediaStore; la reproducción usa Media3 en un servicio con sesión multimedia para continuar en segundo plano. Favoritos, listas, historial y el criterio de ordenación se guardan localmente con Room.

La aplicación no solicita permiso de Internet ni ofrece streaming. La reproducción de cada formato depende de los decodificadores disponibles en el dispositivo.

## Requisitos

- Android Studio con JDK 17.
- Android SDK 36.
- Gradle descarga las dependencias AndroidX al compilar por primera vez.

## Compilar y probar

Desde la raíz del proyecto:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.

En el primer inicio, permite el acceso a audio para que Luma pueda escanear la biblioteca local. En Android 13 o posterior se utiliza `READ_MEDIA_AUDIO`; en versiones anteriores se utiliza `READ_EXTERNAL_STORAGE`. La notificación de reproducción permite seguir controlando la sesión desde el sistema y la pantalla de bloqueo.