# DragonLR Menu Studio

Editor visual Android independiente para diseñar interfaces 2D destinadas a DragonLR.

## Versión 0.4.0

- Orientación horizontal y espacio de trabajo panorámico.
- Lienzo táctil con botones, textos e imágenes arrastrables.
- Importación de imágenes y fuentes TTF/OTF.
- Inspector para editar texto, color HEX, tamaño de fuente y dimensiones.
- Redimensionamiento de cada elemento desde el inspector.
- Duplicar elementos y cambiar su orden de capas (frente/fondo).
- Centrado rápido de elementos.
- Cuadrícula visual opcional y ajuste a cuadrícula al soltar elementos.
- Agrupación básica para mover elementos vinculados.
- Línea de tiempo inicial con control de 1 a 60 FPS.
- Añadir y quitar fotogramas de imágenes animadas.
- Guardado local en JSON, formato de proyecto versión 3; puede abrir proyectos anteriores y asigna dimensiones predeterminadas cuando no existen.

## Compilar

Requiere JDK 17, Android SDK 35 y Gradle 8.9.

```bash
gradle --no-daemon :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Compatibilidad con DragonLR

Esta versión sigue siendo un editor independiente. Todavía no exporta un paquete portable listo para cargar en DragonLR Optimization ni se conecta al runtime del juego. Las imágenes se guardan como URI del dispositivo y las fuentes se guardan en el almacenamiento privado de la aplicación; el empaquetado de recursos para transferir proyectos entre dispositivos será una fase posterior.

El formato JSON del editor no debe confundirse con un formato de configuración ya soportado por DragonLR. La integración con Launcher y overlay SELECT + START requiere implementar y probar el cargador correspondiente en el juego.

## Siguientes etapas

1. Exportación/importación de proyectos con recursos en un ZIP portable.
2. Selección múltiple y administración de grupos.
3. Línea de tiempo por elemento con duración por fotograma.
4. Catálogo de acciones comprobadas en DragonLR Optimization.
5. Integración controlada con Launcher y overlay SELECT + START.


### Editor 0.4.0

- Interfaz horizontal reorganizada con dock de escena a la izquierda, lienzo 16:9 centrado e inspector a la derecha.
- Paneles de escena e inspector plegables.
- Selección múltiple básica, lista de nodos/capas y zoom del lienzo.
- Historial básico de deshacer/rehacer para operaciones estructurales y desplazamientos.
- Exportación ZIP con `project.json`, fuentes e imágenes empaquetadas en rutas relativas.
- Modo inmersivo y pantalla completa.
