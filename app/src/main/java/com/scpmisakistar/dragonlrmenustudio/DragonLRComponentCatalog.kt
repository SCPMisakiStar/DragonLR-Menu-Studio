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
                DragonCodeRange("include/menu/menu_a.h", "181–213", "Estructura MainMenu: cursor, lista, cantidad de elementos y estado."),
                DragonCodeRange("include/menu/menu_a.h", "98–106, 143–144", "API de clips Flash para avanzar, dibujar, cambiar textura/UV, visibilidad, alfa y color."),
                DragonCodeRange("docs/port/menus.md", "20–68", "Explica cómo se construyen las placas nativas, etiquetas, iconos y opciones.")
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
            id = "story-mode",
            title = "Modo historia",
            description = "Selección de sagas, lista de episodios, resultados y guardado. Cada pantalla tiene su propio ciclo de dibujo y entrada.",
            status = "Menús nativos · varios módulos del overlay",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_b_d.c", "142–339", "Inicialización de la selección de saga."),
                DragonCodeRange("src/menu/menu_b_d.c", "353–735", "Dibujo, actualización y controles de selección."),
                DragonCodeRange("src/menu/menu_c_c.c", "176–524", "Pantalla de resultados: dibujo, estado y entrada."),
                DragonCodeRange("src/menu/menu_c_d.c", "21–114", "Flujo de guardado del modo historia.")
            )
        ),
        DragonComponentReference(
            id = "character-select",
            title = "Selección de personajes",
            description = "Selección de personaje, forma, escenario y música. Incluye carga asíncrona de retratos y fondos.",
            status = "Menú nativo · película Flash y recursos cargados por separado",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_c_e.c", "391–784", "Inicialización y carga de recursos."),
                DragonCodeRange("src/menu/menu_c_e.c", "982–1391", "Dibujo de la selección."),
                DragonCodeRange("src/menu/menu_c_e.c", "1392–2215", "Actualización y controles."),
                DragonCodeRange("src/menu/menu_c_e.c", "2216–2364", "Ciclo de ejecución y transición.")
            )
        ),
        DragonComponentReference(
            id = "team-select",
            title = "Selección de equipos",
            description = "Selección de varios luchadores, coste DP, orden de equipo y escenario.",
            status = "Menú nativo · comparte recursos y selección de personaje",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_e_b.c", "470–910", "Inicialización, lista de equipo y recursos."),
                DragonCodeRange("src/menu/menu_e_b.c", "911–1406", "Dibujo de la pantalla."),
                DragonCodeRange("src/menu/menu_e_b.c", "1407–2228", "Actualización y controles."),
                DragonCodeRange("src/menu/menu_e_b.c", "2229–2354", "Ciclo de ejecución.")
            )
        ),
        DragonComponentReference(
            id = "duel-menu",
            title = "Menú de versus",
            description = "Configuración del combate versus: reglas, opciones y valores previos al selector de personajes.",
            status = "Menú nativo · configuración de combate",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_g_c.c", "194–340", "Inicialización."),
                DragonCodeRange("src/menu/menu_g_c.c", "341–571", "Dibujo y transiciones de placas."),
                DragonCodeRange("src/menu/menu_g_c.c", "572–991", "Actualización, controles y confirmación."),
                DragonCodeRange("src/menu/menu_g_c.c", "992–1046", "Ciclo de ejecución.")
            )
        ),
        DragonComponentReference(
            id = "training-menu",
            title = "Menú de entrenamiento",
            description = "Clases y lecciones, lista desplazable, cursores, placas e iconos de progreso.",
            status = "Menú nativo · navegación de listas",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_h_d.c", "106–328", "Dibujo de placas, listas, recorte y flechas."),
                DragonCodeRange("src/menu/menu_h_d.c", "653–769", "Inicialización y recursos."),
                DragonCodeRange("src/menu/menu_h_d.c", "770–958", "Actualización y estado."),
                DragonCodeRange("src/menu/menu_h_d.c", "959–1352", "Controles, salida y ciclo de ejecución.")
            )
        ),
        DragonComponentReference(
            id = "tournament-menu",
            title = "Menú de torneo",
            description = "Selección de torneo, invitaciones, secuencia de avance y entrada a combates.",
            status = "Menú nativo · modo Dragon World Tour",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_j_b.c", "57–173", "Inicialización y recursos."),
                DragonCodeRange("src/menu/menu_j_b.c", "174–342", "Dibujo y transiciones."),
                DragonCodeRange("src/menu/menu_j_b.c", "343–801", "Actualización, controles y secuencias."),
                DragonCodeRange("src/menu/menu_j_b.c", "802–862", "Ciclo de ejecución.")
            )
        ),
        DragonComponentReference(
            id = "shop",
            title = "Tienda",
            description = "Lista de artículos, estados de disponibilidad, selección de compra, ventanas y guía.",
            status = "Menú nativo · Evolution Z",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_v_d.c", "141–403", "Inicialización, recursos y estado de tienda."),
                DragonCodeRange("src/menu/menu_v_d.c", "404–749", "Dibujo de listas, ventanas y placas."),
                DragonCodeRange("src/menu/menu_v_d.c", "750–1298", "Actualización, entrada y secuencias."),
                DragonCodeRange("src/menu/menu_v_d.c", "1299–1352", "Ciclo de ejecución.")
            )
        ),
        DragonComponentReference(
            id = "options",
            title = "Opciones",
            description = "Pantalla de ajustes, selección de valores, controles y presentación de texto inferior.",
            status = "Menú nativo · modo 62",
            ranges = listOf(
                DragonCodeRange("src/menu/menu_x_c.c", "34–213", "Inicialización y lectura de entrada."),
                DragonCodeRange("src/menu/menu_x_c.c", "1310–1978", "Dibujo de la pantalla de opciones."),
                DragonCodeRange("src/menu/menu_x_c.c", "1979–2244", "Placas, marcas y textos de opciones.")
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
