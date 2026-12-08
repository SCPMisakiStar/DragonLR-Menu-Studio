package com.scpmisakistar.dragonlrmenustudio

internal data class DragonCodeRange(
    val file: String,
    val lines: String,
    val purpose: String
)

internal data class DragonComponentReference(
    val id: String,
    val title: String,
    val description: String,
    val status: String,
    val ranges: List<DragonCodeRange>
)

/**
 * Verified navigation references for DragonLR branch Optimization.
 * Source snapshot: bb9eaad706b8867fce87bdcdacc969be4f32d196.
 * These are source references, not executable patches: the game does not yet load Studio exports.
 */
internal object DragonLRComponentCatalog {
    const val SOURCE_BRANCH = "Optimization"
    const val SOURCE_COMMIT = "bb9eaad706b8867fce87bdcdacc969be4f32d196"

    val components = listOf(
        DragonComponentReference(
            id = "main-menu",
            title = "Menú principal",
            description = "Lista circular de opciones, placas visibles, cursor, iconos, etiquetas, ventana de mensajes y selección. Es el objetivo principal para estudiar la estructura real de los botones.",
            status = "Menú nativo del juego · película Flash y texturas del archivo DBZP.BIN",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_a.c", "109–263", "Carga recursos, crea la lista de opciones y configura ventanas."),
                DragonCodeRange("src/menu/menu_a.c", "283–438", "Dibuja placas, iconos, fondo y elementos visibles."),
                DragonCodeRange("src/menu/menu_a.c", "450–486", "Actualiza el estado y resuelve la opción seleccionada."),
                DragonCodeRange("src/menu/menu_a.c", "487–616", "Procesa la navegación y la confirmación del usuario."),
                DragonCodeRange("include/menu/menu_a.h", "170–225", "Estructura MainMenu: cursor, lista, cantidad de elementos y estado.")
            )
        ),
        DragonComponentReference(
            id = "title-screen",
            title = "Pantalla de título",
            description = "Pantalla inicial con sus opciones, animaciones, selección y flujo de tarjeta de memoria.",
            status = "Menú nativo del juego · película Flash",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_a_c.c", "56–182", "Inicialización, recursos y dibujo."),
                DragonCodeRange("src/menu/menu_a_c.c", "201–325", "Actualización, navegación, confirmación y flujo de guardado."),
                DragonCodeRange("include/menu/menu_a.h", "225–270", "Estructura y estado de Title.")
            )
        ),
        DragonComponentReference(
            id = "mode-menu",
            title = "Submenús de modo",
            description = "Pantalla que presenta las opciones de un modo de juego, la imagen asociada, el personaje guía y la selección.",
            status = "Menú nativo del juego · comparte la infraestructura Flash",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_a_d.c", "29–122", "Resolución de textos e imágenes de cada opción."),
                DragonCodeRange("src/menu/menu_a_d.c", "123–430", "Inicialización de recursos y dibujo del submenú."),
                DragonCodeRange("src/menu/menu_a_d.c", "441–564", "Actualización y lectura de controles."),
                DragonCodeRange("src/menu/menu_a_d.c", "565–718", "Pasos de actualización y ciclo principal.")
            )
        ),
        DragonComponentReference(
            id = "menu-dispatcher",
            title = "Navegación entre menús",
            description = "Despachador central que decide qué pantalla se ejecuta según gProgress->mode. Permite identificar el destino real de cada opción.",
            status = "Infraestructura de navegación · no es un elemento visual",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_a_b.c", "1–60", "Punteros de archivos y documentación de los modos."),
                DragonCodeRange("src/menu/menu_a_b.c", "61–260", "Progress_Main y despacho de pantallas."),
                DragonCodeRange("include/menu/menu_a.h", "45–90", "Campos mode, mainMenuItem, subMenu y subMenuItem.")
            )
        ),
        DragonComponentReference(
            id = "shared-windows",
            title = "Ventanas compartidas",
            description = "Ventana superior de icono/título y ventana inferior de mensajes. Son partes compartidas por varios menús y no deben duplicarse como botones.",
            status = "Componentes visuales compartidos",
            ranges = listOf(
                DragonCodeRange("src/battle/view_a_c.c", "24–89", "IconWin: inicialización, apertura, dibujo y selección de icono."),
                DragonCodeRange("src/battle/view_a_b.c", "30–167", "MsgWin: inicialización, dibujo, texto y parámetros de caja."),
                DragonCodeRange("docs/port/menus.md", "20–38", "Explica películas Flash, texturas y las dos ventanas compartidas.")
            )
        ),
        DragonComponentReference(
            id = "port-screen-kit",
            title = "Kit de pantallas personalizadas",
            description = "API de dibujo con imágenes, texto, paneles, botones, formas y coordenadas 512×448. Es la ruta más directa para una futura integración de diseños nuevos, pero solo está activa en el port PC bajo PORT.",
            status = "Solo port PC · no corresponde al menú nativo de PS2",
            ranges = listOf(
                DragonCodeRange("include/menu/port_screen.h", "1–80", "Declaraciones Ps_* y modo de pantalla personalizado 80."),
                DragonCodeRange("src/menu/port_screen.c", "153–289", "Escalado de página, sprites, iconos y paneles."),
                DragonCodeRange("src/menu/port_screen.c", "330–609", "Formas, texto, botones y prompts."),
                DragonCodeRange("src/menu/port_screen.c", "623–645", "Despacho de las pantallas personalizadas.")
            )
        ),
        DragonComponentReference(
            id = "battle-hud",
            title = "HUD de combate",
            description = "Indicadores de salud, ki, temporizador, avisos, combos y prompts. Se documenta por separado porque no forma parte del menú principal.",
            status = "Interfaz durante el combate · subsistema independiente",
            ranges = listOf(
                DragonCodeRange("src/battle/hud_a.c", "160–330", "Actualización/dibujo de nodos y controles de visibilidad."),
                DragonCodeRange("src/battle/hud_a.c", "349–599", "Actualización de estado y ciclo de dibujo del HUD."),
                DragonCodeRange("src/battle/hud_b.c", "131–1169", "Lógica de barras, iconos, retratos y dibujo de gauges.")
            )
        )
    )
}
