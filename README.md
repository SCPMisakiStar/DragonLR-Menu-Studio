# DragonLR Menu Studio

Editor visual Android independiente para diseñar interfaces 2D destinadas a DragonLR.

## Versión 0.5.0

- Interfaz horizontal con lienzo, panel de escena/capas e inspector.
- Creación y edición de botones, textos e imágenes.
- Importación de imágenes JPG/PNG y fuentes TTF/OTF.
- Máscaras visuales no destructivas para imágenes: contorno libre con puntos, manejadores Bézier e inversión de máscara.
- Varias hitboxes independientes por elemento, con posición y dimensiones configurables.
- Panel de capas con nombre editable, visibilidad, bloqueo y orden de apilamiento.
- Agrupación de capas en carpetas y desagrupación.
- Duplicación, eliminación y selección múltiple.
- Cuadrícula, ajuste a cuadrícula, zoom, centrado y pantalla completa.
- Vista previa de secuencias de imágenes con control de 1 a 60 FPS.
- Guardado local y exportación ZIP con recursos y metadatos de editor.
- Formato JSON de proyecto versión 4; la carga conserva compatibilidad con proyectos anteriores.

## Compilar

Requiere JDK 17, Android SDK 35 y Gradle 8.9.

```bash
gradle --no-daemon :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Formato e integración con DragonLR

El JSON y el ZIP conservan máscaras, hitboxes, propiedades de capas y recursos. El ZIP es un paquete portable del editor.

**DragonLR todavía no interpreta este formato directamente.** La integración del cargador y del runtime para Launcher y el overlay SELECT + START debe implementarse y probarse por separado en el repositorio del juego. Esta herramienta no modifica el menú nativo original.

## Controles principales

- En el panel de capas, usa los iconos para mostrar/ocultar o bloquear/desbloquear; las flechas cambian el orden.
- Activa Multi para seleccionar varias capas y agruparlas.
- Selecciona una imagen y activa **Editar máscara Bézier**. Toca para añadir puntos y arrastra los anclajes o manejadores amarillos.
- En Hitboxes, añade una o varias áreas y modifica X, Y, ancho y alto desde el inspector.
- Guarda el proyecto JSON o expórtalo como ZIP para conservar los recursos y metadatos.
