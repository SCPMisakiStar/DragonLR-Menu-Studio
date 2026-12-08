package com.scpmisakistar.dragonlrmenustudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

private data class StudioElement(
    val id: String,
    val kind: String,
    var label: String,
    var x: Float,
    var y: Float
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DragonStudioApp(
            onSave = { name, elements -> saveProject(name, elements) },
            onLoad = { loadProject() }
        ) }
    }

    private fun saveProject(name: String, elements: List<StudioElement>) {
        val root = JSONObject().put("format", "dragonlr-menu").put("version", 1).put("project", name)
        val array = JSONArray()
        elements.forEach { item ->
            array.put(JSONObject()
                .put("id", item.id).put("type", item.kind).put("text", item.label)
                .put("x", item.x).put("y", item.y))
        }
        root.put("elements", array)
        File(filesDir, "dragonlr-menu-project.json").writeText(root.toString(2))
    }

    private fun loadProject(): Pair<String, List<StudioElement>>? = runCatching {
        val root = JSONObject(File(filesDir, "dragonlr-menu-project.json").readText())
        val array = root.getJSONArray("elements")
        val items = (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            StudioElement(obj.getString("id"), obj.getString("type"), obj.getString("text"),
                obj.getDouble("x").toFloat(), obj.getDouble("y").toFloat())
        }
        root.optString("project", "Mi primer menú") to items
    }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DragonStudioApp(
    onSave: (String, List<StudioElement>) -> Unit,
    onLoad: () -> Pair<String, List<StudioElement>>?
) {
    val elements = remember { mutableStateListOf<StudioElement>() }
    var projectName by remember { mutableStateOf("Mi primer menú") }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Crea un elemento para comenzar") }
    val selected = elements.firstOrNull { it.id == selectedId }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF78A9FF), background = Color(0xFF10131A),
        surface = Color(0xFF1A202B)
    )) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Column {
                        Text("DragonLR Menu Studio", fontWeight = FontWeight.Bold)
                        Text("Editor visual · Versión 0.1.0", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } },
                    actions = {
                        IconButton(onClick = {
                            onSave(projectName, elements.toList())
                            status = "Proyecto guardado en el dispositivo"
                        }) { Icon(Icons.Default.Save, contentDescription = "Guardar proyecto") }
                    }
                )
            },
            bottomBar = {
                Surface(tonalElevation = 3.dp) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(status, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            onLoad()?.let { (name, loaded) ->
                                projectName = name
                                elements.clear()
                                elements.addAll(loaded)
                                selectedId = null
                                status = "Proyecto cargado"
                            } ?: run { status = "Todavía no hay un proyecto guardado" }
                        }) { Text("Abrir") }
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = projectName, onValueChange = { projectName = it },
                    label = { Text("Nombre del proyecto") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val item = StudioElement(java.util.UUID.randomUUID().toString(), "button", "Nuevo botón", 24f, 24f)
                        elements.add(item); selectedId = item.id; status = "Botón añadido: arrástralo en el lienzo"
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Add, contentDescription = null); Spacer(Modifier.width(5.dp)); Text("Botón")
                    }
                    OutlinedButton(onClick = {
                        val item = StudioElement(java.util.UUID.randomUUID().toString(), "text", "Texto nuevo", 30f, 100f)
                        elements.add(item); selectedId = item.id; status = "Texto añadido al lienzo"
                    }, modifier = Modifier.weight(1f)) { Text("Añadir texto") }
                }

                Text("LIENZO DE DISEÑO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                BoxWithConstraints(
                    Modifier.fillMaxWidth().weight(1f)
                        .background(Color(0xFF0B0E14), RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF354052), RoundedCornerShape(14.dp))
                ) {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val maxW = with(density) { maxWidth.toPx() }
                    val maxH = with(density) { maxHeight.toPx() }
                    elements.forEach { element ->
                        val isSelected = element.id == selectedId
                        Box(
                            Modifier.offset { IntOffset(element.x.roundToInt(), element.y.roundToInt()) }
                                .pointerInput(element.id) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        element.x = (element.x + drag.x).coerceIn(0f, (maxW - 130f).coerceAtLeast(0f))
                                        element.y = (element.y + drag.y).coerceIn(0f, (maxH - 54f).coerceAtLeast(0f))
                                    }
                                }
                                .then(if (isSelected) Modifier.border(2.dp, Color(0xFF78A9FF), RoundedCornerShape(9.dp)) else Modifier)
                                .background(if (element.kind == "button") Color(0xFF263D63) else Color(0xFF242A35), RoundedCornerShape(9.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            TextButton(onClick = { selectedId = element.id }) {
                                Text(element.label, color = Color.White, maxLines = 1)
                            }
                        }
                    }
                    if (elements.isEmpty()) {
                        Text("Añade un botón o texto y arrástralo aquí",
                            color = Color(0xFF8994A6), modifier = Modifier.align(Alignment.Center))
                    }
                }

                Text("PROPIEDADES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                if (selected != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = selected.label,
                            onValueChange = { selected.label = it },
                            label = { Text("Texto del elemento") },
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                        TextButton(onClick = {
                            elements.removeAll { it.id == selected.id }; selectedId = null
                            status = "Elemento eliminado"
                        }) { Text("Eliminar") }
                    }
                } else {
                    Text("Selecciona un elemento del lienzo para editar su texto.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            }
        }
    }
}
