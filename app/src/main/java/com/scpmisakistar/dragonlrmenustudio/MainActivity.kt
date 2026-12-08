package com.scpmisakistar.dragonlrmenustudio

import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

private class StudioElement(
    val id: String,
    val kind: String,
    label: String,
    x: Float,
    y: Float,
    imageUri: String? = null,
    fontPath: String? = null,
    fontSize: Float = 22f,
    colorHex: String = "#FFFFFF",
    groupId: String? = null,
    frames: List<String> = emptyList(),
    width: Float = 180f,
    height: Float = 56f,
    layerName: String = label,
    visible: Boolean = true,
    locked: Boolean = false,
    folderName: String? = null,
    maskPoints: List<MaskPoint> = emptyList(),
    maskInverted: Boolean = false,
    hitboxes: List<StudioHitbox> = emptyList()
) {
    var label by mutableStateOf(label)
    var x by mutableFloatStateOf(x)
    var y by mutableFloatStateOf(y)
    var imageUri by mutableStateOf(imageUri)
    var fontPath by mutableStateOf(fontPath)
    var fontSize by mutableFloatStateOf(fontSize)
    var colorHex by mutableStateOf(colorHex)
    var groupId by mutableStateOf(groupId)
    var frames by mutableStateOf(frames)
    var width by mutableFloatStateOf(width)
    var height by mutableFloatStateOf(height)
    var layerName by mutableStateOf(layerName)
    var visible by mutableStateOf(visible)
    var locked by mutableStateOf(locked)
    var folderName by mutableStateOf(folderName)
    var maskPoints by mutableStateOf(maskPoints)
    var maskInverted by mutableStateOf(maskInverted)
    var hitboxes by mutableStateOf(hitboxes)
}

private fun StudioElement.editorMetadataJson(): JSONObject {
    val points = JSONArray()
    maskPoints.forEach { point ->
        points.put(JSONObject().put("x", point.x).put("y", point.y)
            .put("inX", point.inX).put("inY", point.inY)
            .put("outX", point.outX).put("outY", point.outY))
    }
    val boxes = JSONArray()
    hitboxes.forEach { box ->
        boxes.put(JSONObject().put("x", box.x).put("y", box.y)
            .put("width", box.width).put("height", box.height))
    }
    return JSONObject().put("layerName", layerName).put("visible", visible)
        .put("locked", locked).put("folderName", folderName)
        .put("maskPoints", points).put("maskInverted", maskInverted)
        .put("hitboxes", boxes)
}

class MainActivity : ComponentActivity() {
    private var imageCallback: ((String) -> Unit)? = null
    private var fontCallback: ((String) -> Unit)? = null
    private var exportPayload: Triple<String, Int, List<StudioElement>>? = null

    private val imagePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            runCatching { contentResolver.takePersistableUriPermission(it, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            imageCallback?.invoke(it.toString())
        }
    }
    private val fontPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { selected ->
            runCatching {
                val folder = File(filesDir, "fonts").apply { mkdirs() }
                val file = File(folder, "font_${System.currentTimeMillis()}.ttf")
                contentResolver.openInputStream(selected)?.use { input -> file.outputStream().use(input::copyTo) }
                fontCallback?.invoke(file.absolutePath)
            }
        }
    }

    private val exportPicker = registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) exportPayload?.let { exportProject(uri, it.first, it.second, it.third) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        applyImmersiveMode()
        setContent {
            DragonStudioApp(
                onSave = { name, fps, elements -> saveProject(name, fps, elements) },
                onLoad = { loadProject() },
                onPickImage = { callback -> imageCallback = callback; imagePicker.launch(arrayOf("image/*")) },
                onPickFont = { callback -> fontCallback = callback; fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream")) },
                onExport = { name, projectFps, items ->
                    exportPayload = Triple(name, projectFps, items)
                    exportPicker.launch("DragonLR_Menu_Export.zip")
                }
            )
        }
    }

    private fun applyImmersiveMode() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveMode()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveMode()
    }

    private fun saveProject(name: String, fps: Int, elements: List<StudioElement>) {
        val root = JSONObject().put("format", "dragonlr-menu").put("version", 4)
            .put("project", name).put("fps", fps)
        val array = JSONArray()
        elements.forEach { item ->
            val frames = JSONArray().also { list -> item.frames.forEach(list::put) }
            array.put(JSONObject().put("id", item.id).put("type", item.kind).put("text", item.label)
                .put("x", item.x).put("y", item.y).put("imageUri", item.imageUri)
                .put("fontPath", item.fontPath).put("fontSize", item.fontSize)
                .put("color", item.colorHex).put("groupId", item.groupId).put("frames", frames)
                .put("width", item.width).put("height", item.height).put("editor", item.editorMetadataJson()))
        }
        root.put("elements", array)
        File(filesDir, "dragonlr-menu-project.json").writeText(root.toString(2))
    }

    private fun exportProject(uri: Uri, name: String, fps: Int, elements: List<StudioElement>) {
        runCatching {
            contentResolver.openOutputStream(uri)?.use { output ->
                ZipOutputStream(output).use { zip ->
                    val root = JSONObject().put("format", "dragonlr-menu").put("version", 4)
                        .put("project", name).put("fps", fps)
                    val array = JSONArray()
                    elements.forEach { item ->
                        val framePaths = JSONArray()
                        val sources = item.frames.ifEmpty { listOfNotNull(item.imageUri) }
                        sources.forEachIndexed { index, source ->
                            val entryPath = "assets/images/${item.id}_${index}.bin"
                            contentResolver.openInputStream(Uri.parse(source))?.use { input ->
                                zip.putNextEntry(ZipEntry(entryPath))
                                input.copyTo(zip)
                                zip.closeEntry()
                                framePaths.put(entryPath)
                            }
                        }
                        var fontPath: String? = null
                        item.fontPath?.let { source ->
                            val file = File(source)
                            if (file.exists()) {
                                fontPath = "assets/fonts/${item.id}_${file.name}"
                                zip.putNextEntry(ZipEntry(fontPath))
                                file.inputStream().use { it.copyTo(zip) }
                                zip.closeEntry()
                            }
                        }
                        array.put(JSONObject().put("id", item.id).put("type", item.kind).put("text", item.label)
                            .put("x", item.x).put("y", item.y).put("imageUri", framePaths.optString(0).takeIf { it.isNotBlank() })
                            .put("fontPath", fontPath).put("fontSize", item.fontSize).put("color", item.colorHex)
                            .put("groupId", item.groupId).put("frames", framePaths).put("width", item.width).put("height", item.height)
                            .put("editor", item.editorMetadataJson()))
                    }
                    root.put("elements", array)
                    zip.putNextEntry(ZipEntry("project.json"))
                    zip.write(root.toString(2).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                    zip.putNextEntry(ZipEntry("README.txt"))
                    zip.write("DragonLR Menu Studio export. project.json uses relative assets paths.\n".toByteArray())
                    zip.closeEntry()
                }
            } ?: error("No se pudo abrir el archivo de destino")
            android.widget.Toast.makeText(this, "Proyecto exportado", android.widget.Toast.LENGTH_SHORT).show()
        }.onFailure {
            android.widget.Toast.makeText(this, "Error al exportar: ${it.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun loadProject(): Triple<String, Int, List<StudioElement>>? = runCatching {
        val root = JSONObject(File(filesDir, "dragonlr-menu-project.json").readText())
        val array = root.getJSONArray("elements")
        val items = (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            val framesJson = obj.optJSONArray("frames") ?: JSONArray()
            val frames = (0 until framesJson.length()).map { framesJson.getString(it) }
            val kind = obj.getString("type")
            val editor = obj.optJSONObject("editor") ?: JSONObject()
            val maskJson = editor.optJSONArray("maskPoints") ?: JSONArray()
            val maskPoints = (0 until maskJson.length()).map { index ->
                val point = maskJson.getJSONObject(index)
                val px = point.optDouble("x", 0.0).toFloat()
                val py = point.optDouble("y", 0.0).toFloat()
                MaskPoint(px, py, point.optDouble("inX", px.toDouble()).toFloat(),
                    point.optDouble("inY", py.toDouble()).toFloat(),
                    point.optDouble("outX", px.toDouble()).toFloat(),
                    point.optDouble("outY", py.toDouble()).toFloat())
            }
            val boxesJson = editor.optJSONArray("hitboxes") ?: JSONArray()
            val hitboxes = (0 until boxesJson.length()).map { index ->
                val box = boxesJson.getJSONObject(index)
                StudioHitbox(box.optDouble("x", 0.0).toFloat(), box.optDouble("y", 0.0).toFloat(),
                    box.optDouble("width", 100.0).toFloat(), box.optDouble("height", 50.0).toFloat())
            }
            StudioElement(
                obj.getString("id"), kind, obj.optString("text"),
                obj.optDouble("x", 20.0).toFloat(), obj.optDouble("y", 20.0).toFloat(),
                obj.optString("imageUri").takeIf(String::isNotBlank),
                obj.optString("fontPath").takeIf(String::isNotBlank),
                obj.optDouble("fontSize", 22.0).toFloat(), obj.optString("color", "#FFFFFF"),
                obj.optString("groupId").takeIf(String::isNotBlank), frames,
                obj.optDouble("width", if (kind == "image") 140.0 else 180.0).toFloat(),
                obj.optDouble("height", if (kind == "image") 90.0 else 56.0).toFloat(),
                layerName = editor.optString("layerName", obj.optString("text")),
                visible = editor.optBoolean("visible", true),
                locked = editor.optBoolean("locked", false),
                folderName = editor.optString("folderName").takeIf(String::isNotBlank),
                maskPoints = maskPoints,
                maskInverted = editor.optBoolean("maskInverted", false),
                hitboxes = hitboxes
            )
        }
        Triple(root.optString("project", "Mi primer menú"), root.optInt("fps", 12), items)
    }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DragonStudioApp(
    onSave: (String, Int, List<StudioElement>) -> Unit,
    onLoad: () -> Triple<String, Int, List<StudioElement>>?,
    onPickImage: (((String) -> Unit) -> Unit),
    onPickFont: (((String) -> Unit) -> Unit),
    onExport: (String, Int, List<StudioElement>) -> Unit
) {
    val elements = remember { mutableStateListOf<StudioElement>() }
    var projectName by remember { mutableStateOf("Mi primer menú") }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Lienzo horizontal listo") }
    var fps by remember { mutableIntStateOf(12) }
    var showGrid by remember { mutableStateOf(true) }
    var snapToGrid by remember { mutableStateOf(true) }
    var canvasFullscreen by remember { mutableStateOf(false) }
    var deleteMode by remember { mutableStateOf(false) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var maskEditMode by remember { mutableStateOf(false) }
    var showHitboxes by remember { mutableStateOf(true) }
    val selectedIds = remember { mutableStateListOf<String>() }
    var zoom by remember { mutableFloatStateOf(1f) }
    var showLeftDock by remember { mutableStateOf(true) }
    var showInspector by remember { mutableStateOf(true) }
    val undoStack = remember { mutableStateListOf<List<StudioElement>>() }
    val redoStack = remember { mutableStateListOf<List<StudioElement>>() }
    var canvasWidthPx by remember { mutableFloatStateOf(0f) }
    var canvasHeightPx by remember { mutableFloatStateOf(0f) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val selected = elements.firstOrNull { it.id == selectedId }
    fun cloneElement(e: StudioElement) = StudioElement(
        e.id, e.kind, e.label, e.x, e.y, e.imageUri, e.fontPath, e.fontSize, e.colorHex,
        e.groupId, e.frames.toList(), e.width, e.height, e.layerName, e.visible, e.locked,
        e.folderName, e.maskPoints.toList(), e.maskInverted, e.hitboxes.toList()
    )
    fun recordUndo() {
        undoStack.add(elements.map(::cloneElement))
        if (undoStack.size > 40) undoStack.removeAt(0)
        redoStack.clear()
    }
    fun undo() {
        if (undoStack.isNotEmpty()) {
            redoStack.add(elements.map(::cloneElement))
            val state=undoStack.removeAt(undoStack.lastIndex)
            elements.clear(); elements.addAll(state); selectedIds.clear(); selectedId=null; status="Deshacer"
        }
    }
    fun redo() {
        if (redoStack.isNotEmpty()) {
            undoStack.add(elements.map(::cloneElement))
            val state=redoStack.removeAt(redoStack.lastIndex)
            elements.clear(); elements.addAll(state); selectedIds.clear(); selectedId=null; status="Rehacer"
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF78A9FF), background = Color(0xFF10131A),
        surface = Color(0xFF1A202B), onSurface = Color(0xFFE9EEF7)
    )) {
        Scaffold(
            bottomBar = {
                if (!canvasFullscreen) Surface(tonalElevation = 3.dp) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(status, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.weight(1f))
                        Text("${elements.size} elementos · 16:9", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding).padding(if (canvasFullscreen) 0.dp else 5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (!canvasFullscreen && showLeftDock) Card(Modifier.width(150.dp).fillMaxHeight(), colors=CardDefaults.cardColors(containerColor=Color(0xFF171D27))) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(6.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text("DRAGONLR",fontSize=11.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                        OutlinedTextField(projectName,{projectName=it},label={Text("Proyecto")},singleLine=true,
                            modifier=Modifier.fillMaxWidth(),textStyle=MaterialTheme.typography.bodySmall)
                        Row {
                            TextButton(onClick = {
                                val loaded = onLoad()
                                if (loaded != null) {
                                    projectName = loaded.first
                                    fps = loaded.second.coerceIn(1, 60)
                                    elements.clear()
                                    elements.addAll(loaded.third)
                                    selectedId = null
                                    selectedIds.clear()
                                    status = "Proyecto cargado"
                                } else {
                                    status = "No hay proyecto guardado"
                                }
                            }) { Text("Abrir", fontSize = 10.sp) }
                            TextButton(onClick={onSave(projectName,fps,elements.toList());status="Guardado"}){Text("Guardar",fontSize=10.sp)}
                            TextButton(onClick={onExport(projectName,fps,elements.toList())}){Text("ZIP",fontSize=10.sp)}
                        }
                        Row {
                            TextButton(onClick={undo()},enabled=undoStack.isNotEmpty()){Text("↶",fontSize=16.sp)}
                            TextButton(onClick={redo()},enabled=redoStack.isNotEmpty()){Text("↷",fontSize=16.sp)}
                            FilterChip(selected=deleteMode,onClick={deleteMode=!deleteMode;selectedId=null;selectedIds.clear();status=if(deleteMode)"Modo borrar desactivado" else "Toca un elemento para borrarlo"},label={Text(if(deleteMode)"Cancelar borrar" else "Borrar elemento",fontSize=9.sp)},modifier=Modifier.height(30.dp))
                        }
                        Divider(color=Color(0xFF343D4B))
                        Text("NODOS",fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,fontWeight=FontWeight.Bold)
                        OutlinedButton(onClick={recordUndo();val e=StudioElement(java.util.UUID.randomUUID().toString(),"button","NUEVO BOTÓN",24f,24f);elements.add(e);selectedId=e.id;selectedIds.clear();selectedIds.add(e.id)},modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(3.dp)){Text("+ Botón",fontSize=10.sp)}
                        OutlinedButton(onClick={recordUndo();val e=StudioElement(java.util.UUID.randomUUID().toString(),"text","Texto nuevo",30f,90f,width=220f,height=52f);elements.add(e);selectedId=e.id;selectedIds.clear();selectedIds.add(e.id)},modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(3.dp)){Text("+ Texto",fontSize=10.sp)}
                        OutlinedButton(onClick={onPickImage{uri->recordUndo();val e=StudioElement(java.util.UUID.randomUUID().toString(),"image","Imagen",40f,40f,imageUri=uri,frames=listOf(uri),width=140f,height=90f);elements.add(e);selectedId=e.id;selectedIds.clear();selectedIds.add(e.id)}},modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(3.dp)){Text("+ Imagen",fontSize=10.sp)}
                        Divider(color=Color(0xFF343D4B))
                        Text("ESCENA / CAPAS",fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,fontWeight=FontWeight.Bold)
                        elements.indices.reversed().forEach { index ->
                            val node = elements[index]
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { recordUndo(); node.visible = !node.visible }, modifier = Modifier.size(26.dp)) {
                                    Icon(if (node.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (node.visible) "Ocultar capa" else "Mostrar capa",
                                        modifier = Modifier.size(15.dp), tint = if (node.visible) MaterialTheme.colorScheme.onSurface else Color.Gray)
                                }
                                IconButton(onClick = { recordUndo(); node.locked = !node.locked }, modifier = Modifier.size(26.dp)) {
                                    Icon(if (node.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                        contentDescription = if (node.locked) "Desbloquear capa" else "Bloquear capa", modifier = Modifier.size(15.dp))
                                }
                                TextButton(onClick = {
                                    if (deleteMode) {
                                        recordUndo(); elements.remove(node); selectedIds.remove(node.id)
                                        if (selectedId == node.id) selectedId = null
                                        status = "Capa eliminada"; deleteMode = false
                                    } else {
                                        selectedId = node.id
                                        if (multiSelectMode) {
                                            if (node.id in selectedIds) selectedIds.remove(node.id) else selectedIds.add(node.id)
                                        } else { selectedIds.clear(); selectedIds.add(node.id) }
                                    }
                                }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp)) {
                                    val folderPrefix = node.folderName?.let { "$it / " } ?: ""
                                    Text((if (node.id == selectedId) "▸ " else "  ") + folderPrefix + node.layerName,
                                        fontSize = 9.sp, maxLines = 1,
                                        color = if (node.id == selectedId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                }
                                IconButton(onClick = {
                                    if (index < elements.lastIndex) { recordUndo(); elements.removeAt(index); elements.add(index + 1, node) }
                                }, enabled = index < elements.lastIndex, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Default.KeyboardArrowUp, "Subir capa", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = {
                                    if (index > 0) { recordUndo(); elements.removeAt(index); elements.add(index - 1, node) }
                                }, enabled = index > 0, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Default.KeyboardArrowDown, "Bajar capa", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        OutlinedButton(onClick = {
                            if (selectedIds.size < 2) status = "Selecciona al menos dos capas con Multi"
                            else {
                                recordUndo()
                                val folder = "Grupo ${elements.mapNotNull { it.folderName }.distinct().size + 1}"
                                elements.filter { it.id in selectedIds }.forEach { it.folderName = folder }
                                status = "Capas agrupadas en $folder"
                            }
                        }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(3.dp)) { Text("Agrupar selección", fontSize = 10.sp) }
                        OutlinedButton(onClick = {
                            selected?.let { node -> recordUndo(); node.folderName = null; status = "Capa retirada de la carpeta" }
                        }, enabled = selected?.folderName != null, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(3.dp)) { Text("Desagrupar capa", fontSize = 10.sp) }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!canvasFullscreen) Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                        FilterChip(selected=showGrid,onClick={showGrid=!showGrid},label={Text("Grid",fontSize=9.sp)},modifier=Modifier.height(27.dp))
                        FilterChip(selected=snapToGrid,onClick={snapToGrid=!snapToGrid},label={Text("Snap",fontSize=9.sp)},modifier=Modifier.height(27.dp))
                        FilterChip(selected=multiSelectMode,onClick={multiSelectMode=!multiSelectMode;selectedIds.clear();selectedId=null},label={Text("Multi",fontSize=9.sp)},modifier=Modifier.height(27.dp))
                        FilterChip(selected=showHitboxes,onClick={showHitboxes=!showHitboxes},label={Text("Hitboxes",fontSize=9.sp)},modifier=Modifier.height(27.dp))
                        TextButton(onClick={showLeftDock=!showLeftDock},contentPadding=PaddingValues(2.dp)){Text("Escena",fontSize=9.sp)}
                        TextButton(onClick={showInspector=!showInspector},contentPadding=PaddingValues(2.dp)){Text("Inspector",fontSize=9.sp)}
                        Text("Zoom",fontSize=9.sp)
                        Slider(value=zoom,onValueChange={zoom=it},valueRange=0.5f..1.5f,modifier=Modifier.width(100.dp))
                        Text("${(zoom*100).roundToInt()}%",fontSize=9.sp)
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick={canvasFullscreen=true},modifier=Modifier.size(30.dp)){Icon(Icons.Default.Fullscreen,"Pantalla completa",modifier=Modifier.size(17.dp))}
                    }

                    BoxWithConstraints(
                        (if(canvasFullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth().weight(1f).aspectRatio(16f / 9f))
                            .graphicsLayer(scaleX=if(canvasFullscreen)1f else zoom,scaleY=if(canvasFullscreen)1f else zoom)
                            .background(Color(0xFF080B11), RoundedCornerShape(if(canvasFullscreen)0.dp else 10.dp))
                            .border(1.dp, Color(0xFF354052), RoundedCornerShape(10.dp))
                    ) {
                        val density = androidx.compose.ui.platform.LocalDensity.current
                        val maxW = with(density) { maxWidth.toPx() }
                        val maxH = with(density) { maxHeight.toPx() }
                        LaunchedEffect(maxW, maxH) { canvasWidthPx = maxW; canvasHeightPx = maxH }
                        if (showGrid) {
                            Canvas(Modifier.fillMaxSize()) {
                                val step = 24.dp.toPx()
                                var x = 0f
                                while (x <= size.width) {
                                    drawLine(Color(0xFF1B2635), Offset(x, 0f), Offset(x, size.height), 1f)
                                    x += step
                                }
                                var y = 0f
                                while (y <= size.height) {
                                    drawLine(Color(0xFF1B2635), Offset(0f, y), Offset(size.width, y), 1f)
                                    y += step
                                }
                            }
                        }
                        elements.filter { it.visible }.forEach { element ->
                            var frameIndex by remember(element.id) { mutableIntStateOf(0) }
                            LaunchedEffect(element.id, element.frames, fps) {
                                if (element.frames.size > 1) {
                                    while (true) {
                                        delay(1000L / fps.coerceIn(1, 60))
                                        frameIndex = (frameIndex + 1) % element.frames.size
                                    }
                                } else frameIndex = 0
                            }
                            val isSelected = element.id == selectedId
                            Box(
                                Modifier.offset { IntOffset(element.x.roundToInt(), element.y.roundToInt()) }
                                    .size(width = element.width.dp, height = element.height.dp)
                                    .pointerInput(element.id, maxW, maxH, snapToGrid, deleteMode, element.locked, maskEditMode) {
                                        if (!element.locked && !maskEditMode) detectDragGestures(
                                            onDragStart = {
                                                if(deleteMode) return@detectDragGestures
                                                recordUndo()
                                                if (multiSelectMode) {
                                                    if (element.id in selectedIds) selectedIds.remove(element.id) else selectedIds.add(element.id)
                                                    selectedId = element.id
                                                } else {
                                                    selectedIds.clear(); selectedIds.add(element.id); selectedId = element.id
                                                }
                                            },
                                            onDragEnd = {
                                                if (snapToGrid) {
                                                    val groupId = element.groupId
                                                    elements.filter { it.id == element.id || (groupId != null && it.groupId == groupId) }
                                                        .forEach { peer ->
                                                            peer.x = (peer.x / 24f).roundToInt() * 24f
                                                            peer.y = (peer.y / 24f).roundToInt() * 24f
                                                        }
                                                }
                                            }
                                        ) { change, drag ->
                                            if(deleteMode) return@detectDragGestures
                                            change.consume()
                                            val groupId = element.groupId
                                            val movingIds = if (multiSelectMode && selectedIds.isNotEmpty()) selectedIds.toSet() else setOf(element.id)
                                            elements.filter { it.id in movingIds || (groupId != null && it.groupId == groupId) }
                                                .forEach { peer ->
                                                    peer.x = (peer.x + drag.x).coerceIn(0f, (maxW - peer.width).coerceAtLeast(0f))
                                                    peer.y = (peer.y + drag.y).coerceIn(0f, (maxH - peer.height).coerceAtLeast(0f))
                                                }
                                        }
                                    }
                                    .then(if (isSelected) Modifier.border(2.dp, Color(0xFF78A9FF), RoundedCornerShape(8.dp)) else Modifier)
                                    .background(if (element.kind == "button") Color(0xFF263D63) else Color(0xFF202938), RoundedCornerShape(8.dp))
                                    .padding(if (element.kind == "image") 4.dp else 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (element.kind == "image") {
                                    val preview = element.frames.getOrNull(frameIndex) ?: element.imageUri
                                    AsyncImage(model = preview?.let(Uri::parse), contentDescription = element.label,
                                        modifier = Modifier.fillMaxSize().clip(PolygonMaskShape(element.maskPoints, element.maskInverted)))
                                    if (maskEditMode && isSelected) {
                                        var activeHandle by remember(element.id) { mutableStateOf<Pair<Int, Int>?>(null) }
                                        Canvas(Modifier.fillMaxSize()
                                            .pointerInput(element.id) {
                                                detectTapGestures { point ->
                                                    val px = (point.x / size.width).coerceIn(0f, 1f)
                                                    val py = (point.y / size.height).coerceIn(0f, 1f)
                                                    val added = MaskPoint(px, py, (px - 0.04f).coerceIn(0f, 1f), py,
                                                        (px + 0.04f).coerceIn(0f, 1f), py)
                                                    element.maskPoints = element.maskPoints + added
                                                }
                                            }
                                            .pointerInput(element.id, element.maskPoints) {
                                                detectDragGestures(
                                                    onDragStart = { point ->
                                                        var best: Pair<Int, Int>? = null
                                                        var bestDistance = 28f * 28f
                                                        element.maskPoints.forEachIndexed { index, vertex ->
                                                            listOf(
                                                                Triple(0, vertex.x, vertex.y),
                                                                Triple(1, vertex.inX, vertex.inY),
                                                                Triple(2, vertex.outX, vertex.outY)
                                                            ).forEach { (handle, hx, hy) ->
                                                                val dx = point.x - hx * size.width
                                                                val dy = point.y - hy * size.height
                                                                val distance = dx * dx + dy * dy
                                                                if (distance < bestDistance) { bestDistance = distance; best = index to handle }
                                                            }
                                                        }
                                                        activeHandle = best
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val target = activeHandle ?: return@detectDragGestures
                                                        val index = target.first
                                                        val handle = target.second
                                                        val current = element.maskPoints.getOrNull(index) ?: return@detectDragGestures
                                                        val oldX = if (handle == 0) current.x else if (handle == 1) current.inX else current.outX
                                                        val oldY = if (handle == 0) current.y else if (handle == 1) current.inY else current.outY
                                                        val nx = (oldX + dragAmount.x / size.width).coerceIn(0f, 1f)
                                                        val ny = (oldY + dragAmount.y / size.height).coerceIn(0f, 1f)
                                                        val updated = when (handle) {
                                                            0 -> current.copy(x = nx, y = ny)
                                                            1 -> current.copy(inX = nx, inY = ny)
                                                            else -> current.copy(outX = nx, outY = ny)
                                                        }
                                                        element.maskPoints = element.maskPoints.toMutableList().also { it[index] = updated }
                                                    },
                                                    onDragEnd = { activeHandle = null }
                                                )
                                            }
                                        ) {
                                            val points = element.maskPoints
                                            if (points.size >= 2) {
                                                val path = Path().apply {
                                                    moveTo(points.first().x * size.width, points.first().y * size.height)
                                                    points.indices.forEach { index ->
                                                        val current = points[index]
                                                        val next = points[(index + 1) % points.size]
                                                        cubicTo(current.outX * size.width, current.outY * size.height,
                                                            next.inX * size.width, next.inY * size.height,
                                                            next.x * size.width, next.y * size.height)
                                                    }
                                                }
                                                drawPath(path, Color(0xFF80CBC4), style = Stroke(width = 2.dp.toPx()))
                                            }
                                            points.forEach { point ->
                                                drawLine(Color(0xFFFFCA28), Offset(point.x * size.width, point.y * size.height),
                                                    Offset(point.inX * size.width, point.inY * size.height), 1.dp.toPx())
                                                drawLine(Color(0xFFFFCA28), Offset(point.x * size.width, point.y * size.height),
                                                    Offset(point.outX * size.width, point.outY * size.height), 1.dp.toPx())
                                                drawCircle(Color(0xFF80CBC4), 5.dp.toPx(), Offset(point.x * size.width, point.y * size.height))
                                                drawCircle(Color(0xFFFFCA28), 3.dp.toPx(), Offset(point.inX * size.width, point.inY * size.height))
                                                drawCircle(Color(0xFFFFCA28), 3.dp.toPx(), Offset(point.outX * size.width, point.outY * size.height))
                                            }
                                        }
                                    }
                                } else {
                                    val textColor = runCatching { Color(android.graphics.Color.parseColor(element.colorHex)) }.getOrDefault(Color.White)
                                    val family = remember(element.fontPath) {
                                        element.fontPath?.let { path -> runCatching { FontFamily(Typeface.createFromFile(path)) }.getOrNull() }
                                    }
                                    Text(element.label, color = textColor, fontSize = element.fontSize.sp,
                                        fontFamily = family, maxLines = 3)
                                }
                                if (showHitboxes && element.hitboxes.isNotEmpty()) {
                                    Canvas(Modifier.fillMaxSize()) {
                                        element.hitboxes.forEach { box ->
                                            drawRect(Color(0xFFFFB74D),
                                                topLeft = Offset(box.x.dp.toPx(), box.y.dp.toPx()),
                                                size = androidx.compose.ui.geometry.Size(box.width.dp.toPx(), box.height.dp.toPx()),
                                                style = Stroke(width = 2.dp.toPx()))
                                        }
                                    }
                                }
                            }
                        }
                        if (elements.isEmpty()) Text("Añade botones, textos o imágenes. Arrástralos libremente.",
                            color = Color(0xFF8994A6), modifier = Modifier.align(Alignment.Center))
                        if (canvasFullscreen) {
                            FilledIconButton(onClick = { canvasFullscreen = false },
                                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(48.dp)) {
                                Icon(Icons.Default.FullscreenExit, contentDescription = "Volver al editor")
                            }
                        }
                    }
                    if (!canvasFullscreen) Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ANIMACIÓN", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text("FPS: $fps", fontSize = 12.sp)
                        Slider(value = fps.toFloat(), onValueChange = { fps = it.roundToInt().coerceIn(1, 60) },
                            valueRange = 1f..60f, modifier = Modifier.width(170.dp))
                        Text("Fotogramas en el inspector", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (!canvasFullscreen && showInspector) Card(Modifier.width(220.dp).fillMaxHeight(), colors = CardDefaults.cardColors(containerColor = Color(0xFF171D27))) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("INSPECTOR", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        if (multiSelectMode && selectedIds.size > 1) {
                            Text("${selectedIds.size} nodos seleccionados",fontSize=10.sp,color=MaterialTheme.colorScheme.primary)
                            OutlinedButton(onClick={recordUndo();elements.removeAll{it.id in selectedIds};selectedIds.clear();selectedId=null;status="Selección eliminada"},
                                modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(3.dp)){Text("Eliminar selección",fontSize=10.sp)}
                        }
                        if (selected == null) {
                            Text("Selecciona un nodo para editar.", fontSize = 11.sp)
                        } else {
                            Text(selected.kind.uppercase(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedTextField(selected.layerName, { selected.layerName = it }, label = { Text("Nombre de capa") },
                                singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !selected.locked)
                            if (selected.kind != "image") {
                                OutlinedTextField(selected.label, { selected.label = it }, label = { Text("Texto") },
                                    singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !selected.locked)
                            }
                            Text("Ancho: ${selected.width.roundToInt()} dp", fontSize = 12.sp)
                            OutlinedTextField(
                                value = selected.width.roundToInt().toString(),
                                onValueChange = { value -> value.toIntOrNull()?.let { selected.width = it.coerceIn(1, 1000).toFloat() } },
                                label = { Text("Ancho (1–1000 dp)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                            )
                            Slider(value = selected.width.coerceIn(1f, 1000f), onValueChange = { selected.width = it.coerceIn(1f, 1000f) }, valueRange = 1f..1000f)
                            Text("Alto: ${selected.height.roundToInt()} dp", fontSize = 12.sp)
                            OutlinedTextField(
                                value = selected.height.roundToInt().toString(),
                                onValueChange = { value -> value.toIntOrNull()?.let { selected.height = it.coerceIn(1, 1000).toFloat() } },
                                label = { Text("Alto (1–1000 dp)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                            )
                            Slider(value = selected.height.coerceIn(1f, 1000f), onValueChange = { selected.height = it.coerceIn(1f, 1000f) }, valueRange = 1f..1000f)
                            if (selected.kind != "image") {
                                OutlinedTextField(selected.colorHex, { selected.colorHex = it },
                                    label = { Text("Color (HEX)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Text("Tamaño de texto: ${selected.fontSize.roundToInt()} sp", fontSize = 12.sp)
                                Slider(value = selected.fontSize, onValueChange = { selected.fontSize = it }, valueRange = 10f..64f)
                                OutlinedButton(onClick = {
                                    onPickFont { path -> selected.fontPath = path; status = "Fuente importada" }
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (selected.fontPath == null) "Importar fuente TTF/OTF" else "Cambiar fuente")
                                }
                            }
                            if (selected.kind == "image") {
                                FilterChip(selected = maskEditMode, onClick = { maskEditMode = !maskEditMode; status = if (maskEditMode) "Toca para añadir puntos; arrastra anclas y manejadores" else "Edición de máscara cerrada" },
                                    label = { Text(if (maskEditMode) "Terminar máscara" else "Editar máscara Bézier") })
                                Text("Máscara: ${selected.maskPoints.size} puntos", fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(onClick = { selected.maskInverted = !selected.maskInverted },
                                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) {
                                        Text(if (selected.maskInverted) "Invertida" else "Invertir", fontSize = 10.sp)
                                    }
                                    OutlinedButton(onClick = { selected.maskPoints = emptyList(); selected.maskInverted = false },
                                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) { Text("Limpiar", fontSize = 10.sp) }
                                }
                                if (maskEditMode) Text("Toca la imagen para añadir puntos. Arrastra los puntos turquesa o sus manejadores amarillos para ajustar curvas.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Fotogramas: ${selected.frames.size}", fontSize = 12.sp)
                                OutlinedButton(onClick = {
                                    onPickImage { uri ->
                                        selected.frames = selected.frames + uri
                                        status = "Fotograma añadido a la animación"
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("＋ Añadir fotograma") }
                                OutlinedButton(onClick = {
                                    if (selected.frames.isNotEmpty()) {
                                        selected.frames = selected.frames.dropLast(1)
                                        status = "Último fotograma eliminado"
                                    }
                                }, enabled = selected.frames.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                                    Text("Quitar último fotograma")
                                }
                            }
                            run {
                                Divider()
                                Text("HITBOXES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                OutlinedButton(onClick = {
                                    selected.hitboxes = selected.hitboxes + StudioHitbox(0f, 0f, selected.width, selected.height)
                                    status = "Hitbox añadida"
                                }, modifier = Modifier.fillMaxWidth()) { Text("＋ Añadir hitbox") }
                                OutlinedButton(onClick = {
                                    if (selected.hitboxes.isNotEmpty()) selected.hitboxes = selected.hitboxes.dropLast(1)
                                }, enabled = selected.hitboxes.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Quitar última hitbox") }
                                selected.hitboxes.forEachIndexed { index, hitbox ->
                                    Text("Hitbox ${index + 1}", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        OutlinedTextField(hitbox.x.toInt().toString(), { value -> value.toFloatOrNull()?.let { selected.hitboxes = selected.hitboxes.toMutableList().also { list -> list[index] = list[index].copy(x = it) } } },
                                            label = { Text("X") }, singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(hitbox.y.toInt().toString(), { value -> value.toFloatOrNull()?.let { selected.hitboxes = selected.hitboxes.toMutableList().also { list -> list[index] = list[index].copy(y = it) } } },
                                            label = { Text("Y") }, singleLine = true, modifier = Modifier.weight(1f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        OutlinedTextField(hitbox.width.toInt().toString(), { value -> value.toFloatOrNull()?.let { selected.hitboxes = selected.hitboxes.toMutableList().also { list -> list[index] = list[index].copy(width = it.coerceAtLeast(1f)) } } },
                                            label = { Text("Ancho") }, singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(hitbox.height.toInt().toString(), { value -> value.toFloatOrNull()?.let { selected.hitboxes = selected.hitboxes.toMutableList().also { list -> list[index] = list[index].copy(height = it.coerceAtLeast(1f)) } } },
                                            label = { Text("Alto") }, singleLine = true, modifier = Modifier.weight(1f))
                                    }
                                }
                                OutlinedTextField(selected.folderName.orEmpty(), { selected.folderName = it.takeIf(String::isNotBlank) },
                                    label = { Text("Carpeta de capa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = {
                                    val copy = StudioElement(
                                        java.util.UUID.randomUUID().toString(), selected.kind, selected.label + " copia",
                                        selected.x + 24f, selected.y + 24f, selected.imageUri, selected.fontPath,
                                        selected.fontSize, selected.colorHex, null, selected.frames,
                                        selected.width, selected.height, selected.layerName + " copia",
                                        selected.visible, false, selected.folderName, selected.maskPoints.toList(),
                                        selected.maskInverted, selected.hitboxes.toList()
                                    )
                                    elements.add(copy); selectedId = copy.id; status = "Elemento duplicado"
                                }, modifier = Modifier.weight(1f)) { Text("Duplicar") }
                                OutlinedButton(onClick = {
                                    val index = elements.indexOfFirst { it.id == selected.id }
                                    if (index >= 0 && index < elements.lastIndex) {
                                        elements.removeAt(index); elements.add(selected)
                                        status = "Capa al frente"
                                    }
                                }, modifier = Modifier.weight(1f)) { Text("Al frente") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = {
                                    val index = elements.indexOfFirst { it.id == selected.id }
                                    if (index > 0) {
                                        elements.removeAt(index); elements.add(0, selected)
                                        status = "Capa al fondo"
                                    }
                                }, modifier = Modifier.weight(1f)) { Text("Al fondo") }
                                OutlinedButton(onClick = {
                                    selected.x = ((canvasWidthPx - with(density) { selected.width.dp.toPx() }) / 2f).coerceAtLeast(0f)
                                    selected.y = ((canvasHeightPx - with(density) { selected.height.dp.toPx() }) / 2f).coerceAtLeast(0f)
                                    status = "Elemento centrado en el lienzo"
                                }, modifier = Modifier.weight(1f)) { Text("Centrar") }
                            }
                            OutlinedButton(onClick = {
                                recordUndo()
                                val other = elements.firstOrNull { it.id != selected.id }
                                if (other == null) status = "Añade otro elemento para crear un grupo"
                                else {
                                    val group = selected.groupId ?: other.groupId ?: java.util.UUID.randomUUID().toString()
                                    selected.groupId = group; other.groupId = group
                                    status = "Elementos vinculados: se moverán juntos"
                                }
                            }, modifier = Modifier.fillMaxWidth()) { Text("Vincular con otro elemento") }
                            if (selected.folderName != null) {
                                Text("Carpeta: ${selected.folderName}", color = Color(0xFF83D6A2), fontSize = 11.sp)
                                TextButton(onClick = { selected.folderName = null; status = "Capa retirada de la carpeta" }) { Text("Desagrupar carpeta") }
                            }
                            if (selected.groupId != null) {
                                Text("Grupo vinculado", color = Color(0xFF83D6A2), fontSize = 11.sp)
                                TextButton(onClick = { selected.groupId = null; status = "Elemento separado del grupo" }) { Text("Desvincular") }
                            }
                            OutlinedButton(onClick = {
                                elements.removeAll { it.id == selected.id }; selectedId = null
                                status = "Elemento eliminado"
                            }, modifier = Modifier.fillMaxWidth()) { Text("Eliminar elemento") }
                        }
                    }
                }
            }
        }
    }
}
