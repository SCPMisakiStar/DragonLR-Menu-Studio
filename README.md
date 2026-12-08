# DragonLR Menu Studio

Editor visual Android independiente para diseñar menús destinados a DragonLR.

## Versión 0.2.0

- Orientación horizontal forzada para trabajar en formato panorámico.
- Lienzo táctil con botones, textos e imágenes arrastrables.
- Importación de imágenes mediante el selector de archivos Android.
- Importación de fuentes TTF/OTF para textos.
- Inspector de texto: contenido, color HEX y tamaño.
- Vinculación básica de dos elementos: al arrastrar uno, se mueve el grupo.
- Línea de tiempo inicial con control de 1 a 60 FPS.
- Imágenes con varios fotogramas y previsualización animada.
- Guardado local del proyecto en JSON, versión de formato 2.

## Compilar

Requiere JDK 17, Android SDK 35 y Gradle 8.9.

```bash
gradle --no-daemon :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Compatibilidad con DragonLR

Esta versión es un editor independiente. Todavía no exporta un paquete de recursos listo para cargar en DragonLR Optimization; el formato de integración se definirá y probará en una siguiente fase. Los URI de imágenes guardados son referencias del dispositivo donde se creó el proyecto, por lo que el empaquetado portable de recursos también queda pendiente.

## Próximas mejoras

1. Empaquetado ZIP portable con imágenes y fuentes.
2. Edición de grupos y alineación con guías.
3. Fotogramas individuales, duración y curvas de animación.
4. Catálogo de acciones reales de DragonLR.
5. Exportación e integración con Launcher y overlay SELECT + START.
