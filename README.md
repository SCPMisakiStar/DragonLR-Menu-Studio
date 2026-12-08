# DragonLR Menu Studio

Editor visual Android independiente para crear diseños de menús destinados a DragonLR.

## Estado: 0.1.0 — base inicial

Incluye:
- Aplicación Android nativa con Jetpack Compose.
- Lienzo táctil con elementos arrastrables.
- Creación de botones y textos.
- Edición del texto de un elemento seleccionado.
- Guardado y apertura local de un proyecto JSON.
- Workflow de GitHub Actions para generar un APK de depuración.

## Compilar

Requiere JDK 17, Android SDK 35 y Gradle 8.9.

```bash
gradle :app:assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## Formato inicial de proyecto

El archivo JSON usa el identificador de formato `dragonlr-menu` y versión 1. La integración con DragonLR Optimization todavía está pendiente; esta primera versión guarda proyectos locales y no modifica el juego.

## Próximas etapas

1. Importación de imágenes y fuentes.
2. Vinculación de textos e imágenes en grupos.
3. Línea de tiempo de animación por fotogramas.
4. Catálogo de acciones compatibles con DragonLR.
5. Exportación ZIP e integración con Launcher y overlay SELECT + START.
