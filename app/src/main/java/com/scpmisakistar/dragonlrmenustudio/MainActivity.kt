package com.scpmisakistar.dragonlrmenustudio

import android.graphics.Typeface
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Path as NativePath
import android.graphics.Canvas as NativeCanvas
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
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

private fun Boolean?.orFalse(): Boolean = this ?: false

private class StudioLayer(val id: String, name: String, visible: Boolean = true, locked: Boolean = false, opacity: Float = 1f) {
    var name by mutableStateOf(name)
    var visible by mutableStateOf(visible)
    var locked by mutableStateOf(locked)
    var opacity by mutableFloatStateOf(opacity.coerceIn(0f, 1f))
}

private data class ExportPayload(val name: String, val fps: Int, val elements: List<StudioElement>, val layers: List<StudioLayer>)
private data class StudioProject(val name: String, val fps: Int, val elements: List<StudioElement>, val layers: List<StudioLayer>)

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
    hitboxes: List<StudioHitbox> = emptyList(),
    layerId: String = "layer-default",
    frameIndex: Int = 0,
    dragonComponentId: String? = null
) {
    var layerId by mutableStateOf(layerId)
    var frameIndex by mutableIntStateOf(frameIndex)
    var dragonComponentId by mutableStateOf(dragonComponentId)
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
    private var exportPayload: ExportPayload? = null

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
        if (uri != null) exportPayload?.let { exportProject(uri, it.name, it.fps, it.elements, it.layers) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        applyImmersiveMode()
        setContent {
            DragonStudioApp(
                onSave = { name, fps, elements, layers -> saveProject(name, fps, elements, layers) },
                onLoad = { loadProject() },
                onPickImage = { callback -> imageCallback = callback; imagePicker.launch(arrayOf("image/*")) },
                onPickFont = { callback -> fontCallback = callback; fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream")) },
                onExport = { name, projectFps, items, layers ->
                    exportPayload = ExportPayload(name, projectFps, items, layers)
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

    private fun saveProject(name: String, fps: Int, elements: List<StudioElement>, layers: List<StudioLayer>) {
        val root = JSONObject().put("format", "dragonlr-menu").put("version", 5)
            .put("project", name).put("fps", fps)
        root.put("layers", JSONArray().also { arr -> layers.forEach { arr.put(JSONObject().put("id",it.id).put("name",it.name).put("visible",it.visible).put("locked",it.locked).put("opacity",it.opacity)) } })
        val array = JSONArray()
        elements.forEach { item ->
            val frames = JSONArray().also { list -> item.frames.forEach(list::put) }
            array.put(JSONObject().put("id", item.id).put("type", item.kind).put("text", item.label)
                .put("x", item.x).put("y", item.y).put("imageUri", item.imageUri)
                .put("fontPath", item.fontPath).put("fontSize", item.fontSize)
                .put("color", item.colorHex).put("groupId", item.groupId).put("frames", frames)
                .put("width", item.width).put("height", item.height).put("layerId", item.layerId).put("frameIndex", item.frameIndex)
                .put("dragonComponentId", item.dragonComponentId).put("editor", item.editorMetadataJson()))
        }
        root.put("elements", array)
        File(filesDir, "dragonlr-menu-project.json").writeText(root.toString(2))
    }

    private fun exportProject(uri: Uri, name: String, fps: Int, elements: List<StudioElement>, layers: List<StudioLayer>) {
        runCatching {
            contentResolver.openOutputStream(uri)?.use { output ->
                ZipOutputStream(output).use { zip ->
                    val root = JSONObject().put("format", "dragonlr-menu").put("version", 5)
                        .put("project", name).put("fps", fps)
                    root.put("layers", JSONArray().also { arr -> layers.forEach { arr.put(JSONObject().put("id",it.id).put("name",it.name).put("visible",it.visible).put("locked",it.locked).put("opacity",it.opacity)) } })
                    val array = JSONArray()
                    val dragonBindings = JSONArray()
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
                            .put("layerId", item.layerId).put("frameIndex", item.frameIndex)
                            .put("dragonComponentId", item.dragonComponentId).put("editor", item.editorMetadataJson()))
                        item.dragonComponentId?.let { componentId ->
                            val assetPaths = JSONArray()
                            for (pathIndex in 0 until framePaths.length()) assetPaths.put(framePaths.getString(pathIndex))
                            dragonBindings.put(JSONObject()
                                .put("componentId", componentId)
                                .put("elementId", item.id)
                                .put("elementType", item.kind)
                                .put("label", item.label)
                                .put("assetPaths", assetPaths)
                                .put("x", item.x).put("y", item.y)
                                .put("width", item.width).put("height", item.height)
                                .put("fontSize", item.fontSize).put("color", item.colorHex)
                                .put("sourceFile", DragonLRComponentCatalog.components.firstOrNull { it.id == componentId }?.ranges?.firstOrNull()?.file))
                        }
                    }
                    root.put("elements", array)
                    val manifest = JSONObject()
                        .put("format", "dragonlr-menu-studio-bindings")
                        .put("version", 1)
                        .put("project", name)
                        .put("sourceRepository", "SCPMisakiStar/DragonLR")
                        .put("sourceBranch", DragonLRComponentCatalog.SOURCE_BRANCH)
                        .put("sourceCommit", DragonLRComponentCatalog.SOURCE_COMMIT)
                        .put("integrationStatus", "reference-only; game runtime does not load this manifest yet")
                        .put("bindings", dragonBindings)
                    zip.putNextEntry(ZipEntry("dragonlr/manifest.json"))
                    zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                    zip.putNextEntry(ZipEntry("project.json"))
                    zip.write(root.toString(2).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                    zip.putNextEntry(ZipEntry("README.txt"))
                    zip.write(("DragonLR Menu Studio export. project.json uses relative assets paths.\n" +
                        "dragonlr/manifest.json maps Studio elements to verified DragonLR source components.\n" +
                        "This manifest is descriptive; DragonLR does not load it at runtime yet.\n").toByteArray())
                    zip.closeEntry()
                }
            } ?: error("No se pudo abrir el archivo de destino")
            android.widget.Toast.makeText(this, "Proyecto exportado", android.widget.Toast.LENGTH_SHORT).show()
        }.onFailure {
            android.widget.Toast.makeText(this, "Error al exportar: ${it.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun loadProject(): StudioProject? = runCatching {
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
                hitboxes = hitboxes,
                layerId = obj.optString("layerId", "layer-default"),
                frameIndex = obj.optInt("frameIndex", 0),
                dragonComponentId = obj.optString("dragonComponentId").takeIf(String::isNotBlank)
            )
        }
        val layerJson = root.optJSONArray("layers") ?: JSONArray()
        val loadedLayers = (0 until layerJson.length()).map { index ->
            val item = layerJson.getJSONObject(index)
            StudioLayer(item.optString("id", "layer-$index"), item.optString("name", "Capa ${index + 1}"),
                item.optBoolean("visible", true), item.optBoolean("locked", false), item.optDouble("opacity", 1.0).toFloat())
        }.toMutableList()
        if (loadedLayers.isEmpty()) {
            val ids = items.map { it.layerId }.distinct()
            if (ids.isEmpty()) loadedLayers.add(StudioLayer("layer-default", "Capa 1"))
            else ids.forEachIndexed { index, id -> loadedLayers.add(StudioLayer(id, "Capa ${index + 1}")) }
        }
        StudioProject(root.optString("project", "Mi primer menú"), root.optInt("fps", 12), items, loadedLayers)
    }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DragonStudioApp(
    onSave: (String, Int, List<StudioElement>, List<StudioLayer>) -> Unit,
    onLoad: () -> StudioProject?,
    onPickImage: (((String) -> Unit) -> Unit),
    onPickFont: (((String) -> Unit) -> Unit),
    onExport: (String, Int, List<StudioElement>, List<StudioLayer>) -> Unit
) {
    val elements = remember { mutableStateListOf<StudioElement>() }
    val layers = remember { mutableStateListOf(StudioLayer("layer-default", "Capa 1")) }
    var activeLayerId by remember { mutableStateOf("layer-default") }
    val mergeLayerIds = remember { mutableStateListOf<String>() }
    var animationPlaying by remember { mutableStateOf(true) }
    var projectName by remember { mutableStateOf("Mi primer menú") }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Lienzo horizontal listo") }
    var fps by remember { mutableIntStateOf(12) }
    var leftPanel by remember { mutableStateOf("Proyecto") }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    var inspectorPanel by remember { mutableStateOf("Objeto") }
    var inspectorMenuExpanded by remember { mutableStateOf(false) }
    var selectedDragonRefId by remember { mutableStateOf("main-menu") }
    var showGrid by remember { mutableStateOf(true) }
    var snapToGrid by remember { mutableStateOf(true) }
    var canvasFullscreen by remember { mutableStateOf(false) }
    var deleteMode by remember { mutableStateOf(false) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var maskEditMode by remember { mutableStateOf(false) }
    var showHitboxes by remember { mutableStateOf(true) }
    val selectedIds = remember { mutableStateListOf<String>() }
    val undoStack = remember { mutableStateListOf<List<StudioElement>>() }
    val redoStack = remember { mutableStateListOf<List<StudioElement>>() }
    var canvasWidthPx by remember { mutableFloatStateOf(0f) }
    var canvasHeightPx by remember { mutableFloatStateOf(0f) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val selected = elements.firstOrNull { it.id == selectedId }
    fun cloneElement(e: StudioElement) = StudioElement(
        e.id, e.kind, e.label, e.x, e.y, e.imageUri, e.fontPath, e.fontSize, e.colorHex,
        e.groupId, e.frames.toList(), e.width, e.height, e.layerName, e.visible, e.locked,
        e.folderName, e.maskPoints.toList(), e.maskInverted, e.hitboxes.toList(), layerId = e.layerId,
        frameIndex = e.frameIndex, dragonComponentId = e.dragonComponentId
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
            Box(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize().padding(padding).padding(if (canvasFullscreen) 0.dp else 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!canvasFullscreen) Card(Modifier.width(128.dp).fillMaxHeight(), colors=CardDefaults.cardColors(containerColor=Color(0xFF171D27))) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(5.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.fillMaxWidth()) {
                            TextButton(onClick = { leftMenuExpanded = true }, modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(2.dp)) {
                                Text("☰ $leftPanel", fontSize = 10.sp, maxLines = 1)
                            }
                            DropdownMenu(expanded = leftMenuExpanded, onDismissRequest = { leftMenuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Proyecto y nodos") }, onClick = {
                                    leftPanel = "Proyecto"; leftMenuExpanded = false
                                }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp))
                                DropdownMenuItem(text = { Text("Capas") }, onClick = {
                                    leftPanel = "Capas"; leftMenuExpanded = false
                                }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp))
                            }
                        }
                        if (leftPanel == "Proyecto") {
                        Text("DRAGONLR",fontSize=11.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                        OutlinedTextField(projectName,{projectName=it},label={Text("Proyecto")},singleLine=true,
                            modifier=Modifier.fillMaxWidth().height(48.dp),textStyle=MaterialTheme.typography.bodySmall)
                        Row {
                            TextButton(onClick = {
                                val loaded = onLoad()
                                if (loaded != null) {
                                    projectName = loaded.name
                                    fps = loaded.fps.coerceIn(1, 60)
                                    elements.clear()
                                    elements.addAll(loaded.elements)
                                    layers.clear()
                                    layers.addAll(loaded.layers)
                                    activeLayerId = layers.first().id
                                    selectedId = null
                                    selectedIds.clear()
                                    mergeLayerIds.clear()
                                    status = "Proyecto cargado"
                                } else {
                                    status = "No hay proyecto guardado"
                                }
                            }) { Text("Abrir", fontSize = 10.sp) }
                            TextButton(onClick={onSave(projectName,fps,elements.toList(),layers.toList());status="Guardado"}){Text("Guardar",fontSize=10.sp)}
                            TextButton(onClick={onExport(projectName,fps,elements.toList(),layers.toList())}){Text("ZIP",fontSize=10.sp)}
                        }
                        Row {
                            TextButton(onClick={undo()},enabled=undoStack.isNotEmpty()){Text("↶",fontSize=16.sp)}
                            TextButton(onClick={redo()},enabled=redoStack.isNotEmpty()){Text("↷",fontSize=16.sp)}
                            FilterChip(selected=deleteMode,onClick={deleteMode=!deleteMode;selectedId=null;selectedIds.clear();status=if(deleteMode)"Modo borrar desactivado" else "Toca un elemento para borrarlo"},label={Text(if(deleteMode)"Cancelar borrar" else "Borrar elemento",fontSize=9.sp)},modifier=Modifier.height(30.dp))
                        }
                        Divider(color=Color(0xFF343D4B))
                        Text("NODOS",fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,fontWeight=FontWeight.Bold)
                        OutlinedButton(onClick={recordUndo();val e=StudioElement(java.util.UUID.randomUUID().toString(),"button","NUEVO BOTÓN",24f,24f,layerId=activeLayerId);elements.add(e);selectedId=e.id;selectedIds.clear();selectedIds.add(e.id)},modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(3.dp)){Text("+ Botón",fontSize=10.sp)}
                        OutlinedButton(onClick={recordUndo();val e=StudioElement(java.util.UUID.randomUUID().toString(),"text","Texto nuevo",30f,90f,width=220f,height=52f,layerId=activeLayerId);elements.add(e);selectedId=e.id;selectedIds.clear();selectedIds.add(e.id)},modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(3.dp)){Text("+ Texto",fontSize=10.sp)}
                        OutlinedButton(onClick={onPickImage{uri->recordUndo();val e=StudioElement(java.util.UUID.randomUUID().toString(),"image","Imagen",40f,40f,imageUri=uri,frames=listOf(uri),width=140f,height=90f,layerId=activeLayerId);elements.add(e);selectedId=e.id;selectedIds.clear();selectedIds.add(e.id)}},modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(3.dp)){Text("+ Imagen",fontSize=10.sp)}
                        Divider(color=Color(0xFF343D4B))
                        }
                        if (leftPanel == "Capas") {
                        Text("CAPAS",fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,fontWeight=FontWeight.Bold)
                        OutlinedButton(onClick = {
                            val id = java.util.UUID.randomUUID().toString()
                            layers.add(StudioLayer(id, "Capa ${layers.size + 1}"))
                            activeLayerId = id
                            status = "Nueva capa creada"
                        }, modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(3.dp)){Text("+ Nueva capa",fontSize=10.sp)}
                        layers.indices.reversed().forEach { index ->
                            val layer = layers[index]
                            val count = elements.count { it.layerId == layer.id }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = layer.id in mergeLayerIds,
                                    onCheckedChange = { checked -> if (checked) { if (layer.id !in mergeLayerIds) mergeLayerIds.add(layer.id) } else mergeLayerIds.remove(layer.id) },
                                    modifier = Modifier.size(28.dp))
                                IconButton(onClick = { layer.visible = !layer.visible }, modifier = Modifier.size(26.dp)) {
                                    Icon(if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff, "Visibilidad", modifier = Modifier.size(15.dp))
                                }
                                IconButton(onClick = { layer.locked = !layer.locked }, modifier = Modifier.size(26.dp)) {
                                    Icon(if (layer.locked) Icons.Default.Lock else Icons.Default.LockOpen, "Bloqueo", modifier = Modifier.size(15.dp))
                                }
                                TextButton(onClick = { activeLayerId = layer.id; status = "Capa activa: ${layer.name}" },
                                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) {
                                    Text((if (activeLayerId == layer.id) "▸ " else "") + layer.name + " · " + count, fontSize=9.sp, maxLines=1)
                                }
                                IconButton(onClick = { if(index < layers.lastIndex) { layers.removeAt(index); layers.add(index+1,layer) } },
                                    enabled=index < layers.lastIndex, modifier=Modifier.size(24.dp)) { Icon(Icons.Default.KeyboardArrowUp,"Subir",modifier=Modifier.size(16.dp)) }
                                IconButton(onClick = { if(index > 0) { layers.removeAt(index); layers.add(index-1,layer) } },
                                    enabled=index > 0, modifier=Modifier.size(24.dp)) { Icon(Icons.Default.KeyboardArrowDown,"Bajar",modifier=Modifier.size(16.dp)) }
                            }
                            if (activeLayerId == layer.id) {
                                OutlinedTextField(layer.name,{layer.name=it},label={Text("Nombre de capa")},singleLine=true,
                                    modifier=Modifier.fillMaxWidth().height(48.dp),textStyle=MaterialTheme.typography.bodySmall)
                                Text("Opacidad ${(layer.opacity*100).roundToInt()}%",fontSize=9.sp)
                                Slider(value=layer.opacity,onValueChange={layer.opacity=it},valueRange=0f..1f)
                            }
                        }
                        Text("FUSIÓN DE CAPAS",fontSize=9.sp,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
                        Text("Seleccionadas: ${mergeLayerIds.size}. Marca solo las capas que quieras unir.",fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = {
                            val chosen = layers.filter { it.id in mergeLayerIds }
                            if (chosen.size < 2) {
                                status = "Selecciona al menos dos capas para fusionar"
                            } else if (chosen.any { !it.visible }) {
                                status = "Activa la visibilidad de todas las capas seleccionadas antes de fusionar"
                            } else if (chosen.map { layers.indexOf(it) }.sorted().zipWithNext().any { (a, b) -> b != a + 1 }) {
                                status = "Selecciona capas contiguas para conservar el orden visual"
                            } else if (canvasWidthPx < 1f || canvasHeightPx < 1f) {
                                status = "El lienzo todavía no está listo"
                            } else {
                                runCatching {
                                    val bitmap = Bitmap.createBitmap(canvasWidthPx.roundToInt().coerceAtLeast(1),
                                        canvasHeightPx.roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                                    val nativeCanvas = NativeCanvas(bitmap)
                                    val densityScale = density.density
                                    chosen.forEach { sourceLayer ->
                                        elements.filter { it.layerId == sourceLayer.id && it.visible }.forEach { item ->
                                            val alpha = (sourceLayer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
                                            val left = item.x
                                            val top = item.y
                                            val w = item.width * densityScale
                                            val h = item.height * densityScale
                                            val radius = 8f * densityScale
                                            val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                                color = if (item.kind == "button") android.graphics.Color.rgb(38, 61, 99)
                                                    else android.graphics.Color.rgb(32, 41, 56)
                                                this.alpha = alpha
                                                style = Paint.Style.FILL
                                            }
                                            nativeCanvas.drawRoundRect(RectF(left, top, left + w, top + h), radius, radius, backgroundPaint)
                                            if (item.kind == "image") {
                                                val source = item.frames.getOrNull(item.frameIndex.coerceIn(0, (item.frames.size - 1).coerceAtLeast(0)))
                                                    ?: item.imageUri
                                                val decoded = source?.let { uri ->
                                                    context.contentResolver.openInputStream(Uri.parse(uri))?.use { input -> BitmapFactory.decodeStream(input) }
                                                }
                                                if (decoded != null) {
                                                    val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.alpha = alpha }
                                                    val inset = 4f * densityScale
                                                    val imageRect = RectF(left + inset, top + inset, left + w - inset, top + h - inset)
                                                    nativeCanvas.save()
                                                    if (item.maskPoints.size >= 3) {
                                                        val maskPath = NativePath().apply {
                                                            if (item.maskInverted) fillType = NativePath.FillType.EVEN_ODD
                                                            val points = item.maskPoints
                                                            if (item.maskInverted) addRect(imageRect, NativePath.Direction.CW)
                                                            moveTo(imageRect.left + points.first().x * imageRect.width(),
                                                                imageRect.top + points.first().y * imageRect.height())
                                                            points.indices.forEach { pointIndex ->
                                                                val current = points[pointIndex]
                                                                val next = points[(pointIndex + 1) % points.size]
                                                                cubicTo(
                                                                    imageRect.left + current.outX * imageRect.width(),
                                                                    imageRect.top + current.outY * imageRect.height(),
                                                                    imageRect.left + next.inX * imageRect.width(),
                                                                    imageRect.top + next.inY * imageRect.height(),
                                                                    imageRect.left + next.x * imageRect.width(),
                                                                    imageRect.top + next.y * imageRect.height()
                                                                )
                                                            }
                                                            close()
                                                        }
                                                        if (item.maskInverted) nativeCanvas.clipOutPath(maskPath) else nativeCanvas.clipPath(maskPath)
                                                    }
                                                    nativeCanvas.drawBitmap(decoded, null, imageRect, imagePaint)
                                                    nativeCanvas.restore()
                                                    decoded.recycle()
                                                }
                                            } else {
                                                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                                    color = runCatching { android.graphics.Color.parseColor(item.colorHex) }.getOrDefault(android.graphics.Color.WHITE)
                                                    this.alpha = alpha
                                                    textSize = item.fontSize * densityScale
                                                    textAlign = Paint.Align.CENTER
                                                    typeface = item.fontPath?.let { runCatching { Typeface.createFromFile(it) }.getOrNull() }
                                                        ?: Typeface.DEFAULT
                                                }
                                                val availableWidth = (w - 14f * densityScale).coerceAtLeast(1f)
                                                val words = item.label.split(Regex("\\s+"))
                                                val lines = mutableListOf<String>()
                                                var line = ""
                                                words.forEach { word ->
                                                    val candidate = if (line.isEmpty()) word else "$line $word"
                                                    if (line.isNotEmpty() && textPaint.measureText(candidate) > availableWidth) {
                                                        lines.add(line); line = word
                                                    } else line = candidate
                                                }
                                                if (line.isNotEmpty()) lines.add(line)
                                                val lineHeight = textPaint.textSize * 1.15f
                                                val startY = top + h / 2f - (lines.size - 1) * lineHeight / 2f
                                                lines.forEachIndexed { lineIndex, text ->
                                                    nativeCanvas.drawText(text, left + w / 2f, startY + lineIndex * lineHeight, textPaint)
                                                }
                                            }
                                        }
                                    }
                                    val folder = File(context.filesDir, "merged_layers").apply { mkdirs() }
                                    val output = File(folder, "merged_${System.currentTimeMillis()}.png")
                                    output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                    bitmap.recycle()
                                    val target = chosen.maxBy { layers.indexOf(it) }
                                    val chosenIds = chosen.map { it.id }.toSet()
                                    val merged = StudioElement(
                                        java.util.UUID.randomUUID().toString(), "image", "Fusión de capas",
                                        0f, 0f, imageUri = Uri.fromFile(output).toString(),
                                        frames = listOf(Uri.fromFile(output).toString()),
                                        width = (canvasWidthPx / density.density).coerceAtLeast(1f),
                                        height = (canvasHeightPx / density.density).coerceAtLeast(1f),
                                        layerId = target.id
                                    )
                                    elements.filter { it.layerId in chosenIds && !it.visible }.forEach { it.layerId = target.id }
                                    elements.removeAll { it.layerId in chosenIds && it.visible }
                                    elements.add(merged)
                                    layers.removeAll { it.id in chosenIds && it.id != target.id }
                                    target.name = "Fusión (${chosen.size} capas)"
                                    target.visible = true
                                    target.locked = false
                                    target.opacity = 1f
                                    activeLayerId = target.id
                                    selectedId = merged.id
                                    selectedIds.clear()
                                    selectedIds.add(merged.id)
                                    mergeLayerIds.clear()
                                    status = "Fusionadas ${chosen.size} capas en una imagen. Los originales ya no son editables por separado."
                                }.onFailure { error ->
                                    status = "No se pudo fusionar: ${error.message ?: "error desconocido"}"
                                }
                            }
                        }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(3.dp),
                            enabled = mergeLayerIds.size >= 2) {
                            Text("Fusionar capas seleccionadas", fontSize = 10.sp)
                        }
                        Text("ELEMENTOS DE ESTA CAPA",fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,fontWeight=FontWeight.Bold)
                        elements.filter { it.layerId == activeLayerId }.forEach { node ->
                            TextButton(onClick={selectedId=node.id;selectedIds.clear();selectedIds.add(node.id)},modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(2.dp)) {
                                Text((if(node.id==selectedId)"▸ " else "")+node.label,fontSize=9.sp,maxLines=1)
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
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!canvasFullscreen) Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                        FilterChip(selected=showGrid,onClick={showGrid=!showGrid},label={Text("Grid",fontSize=9.sp)},modifier=Modifier.height(27.dp))
                        FilterChip(selected=snapToGrid,onClick={snapToGrid=!snapToGrid},label={Text("Snap",fontSize=9.sp)},modifier=Modifier.height(27.dp))
                        FilterChip(selected=multiSelectMode,onClick={multiSelectMode=!multiSelectMode;selectedIds.clear();selectedId=null},label={Text("Multi",fontSize=9.sp)},modifier=Modifier.height(27.dp))
                        FilterChip(selected=showHitboxes,onClick={showHitboxes=!showHitboxes},label={Text("Hitboxes",fontSize=9.sp)},modifier=Modifier.height(27.dp))
                        Spacer(Modifier.weight(1f))
                    }

                    BoxWithConstraints(
                        (if(canvasFullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth().weight(1f).aspectRatio(16f / 9f))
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
                        layers.flatMap { layer -> if (layer.visible) elements.filter { it.visible && it.layerId == layer.id } else emptyList() }.forEach { element ->
                            LaunchedEffect(element.id, element.frames, fps, animationPlaying) {
                                if (element.frames.size > 1 && animationPlaying) {
                                    while (true) {
                                        delay(1000L / fps.coerceIn(1, 60))
                                        element.frameIndex = (element.frameIndex + 1) % element.frames.size
                                    }
                                } else if (element.frames.size <= 1) element.frameIndex = 0
                            }
                            val textBaseWidth = remember(element.id) { element.width.coerceAtLeast(1f) }
                            val textBaseHeight = remember(element.id) { element.height.coerceAtLeast(1f) }
                            val isSelected = element.id == selectedId
                            Box(
                                Modifier.offset { IntOffset(element.x.roundToInt(), element.y.roundToInt()) }
                                    .graphicsLayer(alpha = layers.firstOrNull { it.id == element.layerId }?.opacity ?: 1f)
                                    .size(width = element.width.dp, height = element.height.dp)
                                    .pointerInput(element.id, maxW, maxH, snapToGrid, deleteMode, element.locked, maskEditMode) {
                                        if (!element.locked && layers.firstOrNull { it.id == element.layerId }?.locked != true && !maskEditMode) detectDragGestures(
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
                                    val preview = element.frames.getOrNull(element.frameIndex.coerceIn(0, (element.frames.size - 1).coerceAtLeast(0))) ?: element.imageUri
                                    AsyncImage(model = preview?.let(Uri::parse), contentDescription = element.label,
                                        contentScale = ContentScale.FillBounds,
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
                                        fontFamily = family, maxLines = 3,
                                        modifier = Modifier.wrapContentSize(unbounded = true).graphicsLayer {
                                            scaleX = (element.width / textBaseWidth).coerceIn(0.05f, 20f)
                                            scaleY = (element.height / textBaseHeight).coerceIn(0.05f, 20f)
                                        })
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

                            if (isSelected && !maskEditMode && !deleteMode && !multiSelectMode &&
                                !element.locked && layers.firstOrNull { it.id == element.layerId }?.locked != true) {
                                val handles = listOf(
                                    Triple(Alignment.TopStart, "top-left", (-6).dp to (-6).dp),
                                    Triple(Alignment.TopCenter, "top", 0.dp to (-6).dp),
                                    Triple(Alignment.TopEnd, "top-right", (-6).dp to (-6).dp),
                                    Triple(Alignment.CenterStart, "left", (-6).dp to 0.dp),
                                    Triple(Alignment.CenterEnd, "right", (-6).dp to 0.dp),
                                    Triple(Alignment.BottomStart, "bottom-left", (-6).dp to (-6).dp),
                                    Triple(Alignment.BottomCenter, "bottom", 0.dp to (-6).dp),
                                    Triple(Alignment.BottomEnd, "bottom-right", (-6).dp to (-6).dp)
                                )
                                handles.forEach { (alignment, edge, handleOffset) ->
                                    Box(
                                        Modifier.align(alignment)
                                            .offset(x = handleOffset.first, y = handleOffset.second)
                                            .size(12.dp)
                                            .zIndex(20f)
                                            .background(Color(0xFF2F80ED), RoundedCornerShape(2.dp))
                                            .border(1.dp, Color.White, RoundedCornerShape(2.dp))
                                            .pointerInput(element.id, edge, density.density) {
                                                detectDragGestures(
                                                    onDragStart = { recordUndo() },
                                                    onDrag = { change, drag ->
                                                        change.consume()
                                                        val dx = drag.x / density.density
                                                        val dy = drag.y / density.density
                                                        if (edge in listOf("left", "top-left", "bottom-left")) {
                                                            val oldWidth = element.width
                                                            element.width = (oldWidth - dx).coerceAtLeast(16f)
                                                            element.x += (oldWidth - element.width) * density.density
                                                        }
                                                        if (edge in listOf("right", "top-right", "bottom-right")) {
                                                            element.width = (element.width + dx).coerceAtLeast(16f)
                                                        }
                                                        if (edge in listOf("top", "top-left", "top-right")) {
                                                            val oldHeight = element.height
                                                            element.height = (oldHeight - dy).coerceAtLeast(16f)
                                                            element.y += (oldHeight - element.height) * density.density
                                                        }
                                                        if (edge in listOf("bottom", "bottom-left", "bottom-right")) {
                                                            element.height = (element.height + dy).coerceAtLeast(16f)
                                                        }
                                                    }
                                                )
                                            }
                                    )
                                }
                            }
                            }

                        }
                        if (elements.isEmpty()) Text("Añade botones, textos o imágenes. Arrástralos libremente.",
                            color = Color(0xFF8994A6), modifier = Modifier.align(Alignment.Center))
                    }

                }

                if (!canvasFullscreen) Card(Modifier.width(172.dp).fillMaxHeight(), colors = CardDefaults.cardColors(containerColor = Color(0xFF171D27))) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth()) {
                            TextButton(onClick = { inspectorMenuExpanded = true }, modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(2.dp)) {
                                Text("☰ $inspectorPanel", fontSize = 10.sp, maxLines = 1)
                            }
                            DropdownMenu(expanded = inspectorMenuExpanded, onDismissRequest = { inspectorMenuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Objeto y texto") }, onClick = {
                                    inspectorPanel = "Objeto"; inspectorMenuExpanded = false
                                }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp))
                                DropdownMenuItem(text = { Text("Animaciones") }, onClick = {
                                    inspectorPanel = "Animación"; inspectorMenuExpanded = false
                                }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp))
                                DropdownMenuItem(text = { Text("Avanzado") }, onClick = {
                                    inspectorPanel = "Avanzado"; inspectorMenuExpanded = false
                                }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp))
                                DropdownMenuItem(text = { Text("DragonLR") }, onClick = {
                                    inspectorPanel = "DragonLR"; inspectorMenuExpanded = false
                                }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp))
                            }
                        }
                        if (inspectorPanel == "DragonLR") {
                            Text("CATÁLOGO DRAGONLR", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary)
                            Text("ASIGNACIÓN DEL ELEMENTO", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary)
                            if (selected == null) {
                                Text("Selecciona un elemento del lienzo para vincularlo con un componente real.",
                                    fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Text("Elemento: ${selected!!.layerName}", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("ID: ${selected!!.id.take(12)}", fontSize = 8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Asignado: ${selected!!.dragonComponentId?.let { id -> DragonLRComponentCatalog.components.firstOrNull { it.id == id }?.title ?: id } ?: "Sin asignar"}",
                                    fontSize = 8.sp, color = if (selected!!.dragonComponentId == null) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF83D6A2))
                                OutlinedButton(
                                    onClick = { selected!!.dragonComponentId = selectedDragonRefId; status = "Vinculado a ${DragonLRComponentCatalog.components.firstOrNull { it.id == selectedDragonRefId }?.title ?: selectedDragonRefId}" },
                                    enabled = !selected!!.locked,
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp)
                                ) { Text("Asignar componente seleccionado", fontSize = 8.sp) }
                                if (selected!!.dragonComponentId != null) {
                                    TextButton(onClick = { selected!!.dragonComponentId = null; status = "Asignación DragonLR retirada" },
                                        modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(2.dp)) {
                                        Text("Quitar asignación", fontSize = 8.sp)
                                    }
                                }
                            }
                            Divider(color = Color(0xFF343D4B))
                            Text("Rama ${DragonLRComponentCatalog.SOURCE_BRANCH}", fontSize = 9.sp)
                            Text("Commit ${DragonLRComponentCatalog.SOURCE_COMMIT.take(7)}", fontSize = 8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            DragonLRComponentCatalog.components.forEach { component ->
                                OutlinedButton(
                                    onClick = { selectedDragonRefId = component.id },
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (selectedDragonRefId == component.id) Color(0xFF263B59) else Color.Transparent
                                    )
                                ) {
                                    Text(component.title, fontSize = 9.sp, maxLines = 2)
                                }
                            }
                            val reference = DragonLRComponentCatalog.components.firstOrNull { it.id == selectedDragonRefId }
                            if (reference != null) {
                                Divider(color = Color(0xFF343D4B))
                                Text(reference.title, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(reference.description, fontSize = 9.sp, lineHeight = 12.sp)
                                Text(reference.status, fontSize = 8.sp, color = Color(0xFFE4B86A), lineHeight = 11.sp)
                                reference.ranges.forEach { range ->
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(range.file, fontSize = 8.sp, color = MaterialTheme.colorScheme.primary)
                                        Text("Líneas ${range.lines}", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        Text(range.purpose, fontSize = 8.sp, lineHeight = 10.sp)
                                    }
                                    Divider(color = Color(0xFF343D4B))
                                }
                            }
                            Text("Referencias de lectura; el juego aún no carga los ZIP del Studio. No se modifica su lógica ni sus archivos.", 
                                fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 10.sp)
                        }
                        if (inspectorPanel != "DragonLR" && multiSelectMode && selectedIds.size > 1) {
                            Text("${selectedIds.size} nodos seleccionados",fontSize=10.sp,color=MaterialTheme.colorScheme.primary)
                            OutlinedButton(onClick={recordUndo();elements.removeAll{it.id in selectedIds};selectedIds.clear();selectedId=null;status="Selección eliminada"},
                                modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(3.dp)){Text("Eliminar selección",fontSize=10.sp)}
                        }
                        if (inspectorPanel != "DragonLR" && selected == null) {
                            Text("Selecciona un nodo para editar.", fontSize = 11.sp)
                        } else if (inspectorPanel != "DragonLR") {
                            if (inspectorPanel == "Objeto") {
                            Text(selected!!.kind.uppercase(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(onClick = { selected!!.layerId = activeLayerId; status = "Elemento movido a ${layers.firstOrNull { it.id == activeLayerId }?.name ?: "capa activa"}" },
                                modifier = Modifier.fillMaxWidth(), enabled = !layers.firstOrNull { it.id == selected!!.layerId }?.locked.orFalse()) { Text("Mover a capa activa") }
                            OutlinedTextField(selected!!.layerName, { selected!!.layerName = it }, label = { Text("Nombre del elemento") },
                                singleLine = true, modifier = Modifier.fillMaxWidth().height(48.dp), enabled = !selected!!.locked)
                            if (selected!!.kind != "image") {
                                OutlinedTextField(selected!!.label, { selected!!.label = it }, label = { Text("Texto") },
                                    singleLine = true, modifier = Modifier.fillMaxWidth().height(48.dp), enabled = !selected!!.locked)
                            }
                            Text("Ancho: ${selected!!.width.roundToInt()} dp", fontSize = 12.sp)
                            OutlinedTextField(
                                value = selected!!.width.roundToInt().toString(),
                                onValueChange = { value -> value.toIntOrNull()?.let { selected!!.width = it.coerceIn(1, 1000).toFloat() } },
                                label = { Text("Ancho (1–1000 dp)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                            )
                            Slider(value = selected!!.width.coerceIn(1f, 1000f), onValueChange = { selected!!.width = it.coerceIn(1f, 1000f) }, valueRange = 1f..1000f)
                            Text("Alto: ${selected!!.height.roundToInt()} dp", fontSize = 12.sp)
                            OutlinedTextField(
                                value = selected!!.height.roundToInt().toString(),
                                onValueChange = { value -> value.toIntOrNull()?.let { selected!!.height = it.coerceIn(1, 1000).toFloat() } },
                                label = { Text("Alto (1–1000 dp)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                            )
                            Slider(value = selected!!.height.coerceIn(1f, 1000f), onValueChange = { selected!!.height = it.coerceIn(1f, 1000f) }, valueRange = 1f..1000f)
                            if (selected!!.kind != "image") {
                                OutlinedTextField(selected!!.colorHex, { selected!!.colorHex = it },
                                    label = { Text("Color (HEX)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Text("Tamaño de texto: ${selected!!.fontSize.roundToInt()} sp", fontSize = 12.sp)
                                Slider(value = selected!!.fontSize, onValueChange = { selected!!.fontSize = it }, valueRange = 10f..64f)
                                OutlinedButton(onClick = {
                                    onPickFont { path -> selected!!.fontPath = path; status = "Fuente importada" }
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (selected!!.fontPath == null) "Importar fuente TTF/OTF" else "Cambiar fuente")
                                }
                            }
                            }
                            if (inspectorPanel == "Animación" && selected!!.kind == "image") {
                                FilterChip(selected = maskEditMode, onClick = { maskEditMode = !maskEditMode; status = if (maskEditMode) "Toca para añadir puntos; arrastra anclas y manejadores" else "Edición de máscara cerrada" },
                                    label = { Text(if (maskEditMode) "Terminar máscara" else "Editar máscara Bézier") })
                                Text("Máscara: ${selected!!.maskPoints.size} puntos", fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(onClick = { selected!!.maskInverted = !selected!!.maskInverted },
                                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) {
                                        Text(if (selected!!.maskInverted) "Invertida" else "Invertir", fontSize = 10.sp)
                                    }
                                    OutlinedButton(onClick = { selected!!.maskPoints = emptyList(); selected!!.maskInverted = false },
                                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) { Text("Limpiar", fontSize = 10.sp) }
                                }
                                if (maskEditMode) Text("Toca la imagen para añadir puntos. Arrastra los puntos turquesa o sus manejadores amarillos para ajustar curvas.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Fotograma: ${if (selected!!.frames.isEmpty()) 0 else selected!!.frameIndex + 1} / ${selected!!.frames.size}", fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(onClick = { animationPlaying = false; selected!!.frameIndex = (selected!!.frameIndex - 1).coerceAtLeast(0) },
                                        enabled = selected!!.frames.size > 1 && selected!!.frameIndex > 0,
                                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) { Text("◀ Anterior", fontSize = 9.sp) }
                                    OutlinedButton(onClick = { animationPlaying = !animationPlaying },
                                        enabled = selected!!.frames.size > 1,
                                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) {
                                        Text(if (animationPlaying) "Pausar" else "Reproducir", fontSize = 9.sp)
                                    }
                                    OutlinedButton(onClick = { animationPlaying = false; selected!!.frameIndex = (selected!!.frameIndex + 1).coerceAtMost(selected!!.frames.lastIndex) },
                                        enabled = selected!!.frames.size > 1 && selected!!.frameIndex < selected!!.frames.lastIndex,
                                        modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) { Text("Siguiente ▶", fontSize = 9.sp) }
                                }
                                if (selected!!.frames.size > 1) {
                                    Slider(value = selected!!.frameIndex.coerceIn(0, selected!!.frames.lastIndex).toFloat(),
                                        onValueChange = { value -> animationPlaying = false; selected!!.frameIndex = value.roundToInt().coerceIn(0, selected!!.frames.lastIndex) },
                                        valueRange = 0f..selected!!.frames.lastIndex.toFloat(),
                                        steps = (selected!!.frames.size - 2).coerceAtLeast(0))
                                }
                                OutlinedButton(onClick = {
                                    onPickImage { uri ->
                                        selected!!.frames = selected!!.frames + uri
                                        selected!!.frameIndex = selected!!.frames.lastIndex
                                        status = "Fotograma añadido a la animación"
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("＋ Añadir fotograma") }
                                OutlinedButton(onClick = {
                                    if (selected!!.frames.isNotEmpty()) {
                                        selected!!.frames = selected!!.frames.dropLast(1)
                                        selected!!.frameIndex = selected!!.frameIndex.coerceIn(0, (selected!!.frames.size - 1).coerceAtLeast(0))
                                        status = "Último fotograma eliminado"
                                    }
                                }, enabled = selected!!.frames.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                                    Text("Quitar último fotograma")
                                }
                            }
                            }
                            if (inspectorPanel == "Avanzado") {
                            run {
                                Divider()
                                Text("HITBOXES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                OutlinedButton(onClick = {
                                    selected!!.hitboxes = selected!!.hitboxes + StudioHitbox(0f, 0f, selected!!.width, selected!!.height)
                                    status = "Hitbox añadida"
                                }, modifier = Modifier.fillMaxWidth()) { Text("＋ Añadir hitbox") }
                                OutlinedButton(onClick = {
                                    if (selected!!.hitboxes.isNotEmpty()) selected!!.hitboxes = selected!!.hitboxes.dropLast(1)
                                }, enabled = selected!!.hitboxes.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Quitar última hitbox") }
                                selected!!.hitboxes.forEachIndexed { index, hitbox ->
                                    Text("Hitbox ${index + 1}", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        OutlinedTextField(hitbox.x.toInt().toString(), { value -> value.toFloatOrNull()?.let { selected!!.hitboxes = selected!!.hitboxes.toMutableList().also { list -> list[index] = list[index].copy(x = it) } } },
                                            label = { Text("X") }, singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(hitbox.y.toInt().toString(), { value -> value.toFloatOrNull()?.let { selected!!.hitboxes = selected!!.hitboxes.toMutableList().also { list -> list[index] = list[index].copy(y = it) } } },
                                            label = { Text("Y") }, singleLine = true, modifier = Modifier.weight(1f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        OutlinedTextField(hitbox.width.toInt().toString(), { value -> value.toFloatOrNull()?.let { selected!!.hitboxes = selected!!.hitboxes.toMutableList().also { list -> list[index] = list[index].copy(width = it.coerceAtLeast(1f)) } } },
                                            label = { Text("Ancho") }, singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(hitbox.height.toInt().toString(), { value -> value.toFloatOrNull()?.let { selected!!.hitboxes = selected!!.hitboxes.toMutableList().also { list -> list[index] = list[index].copy(height = it.coerceAtLeast(1f)) } } },
                                            label = { Text("Alto") }, singleLine = true, modifier = Modifier.weight(1f))
                                    }
                                }
                                OutlinedTextField(selected!!.folderName.orEmpty(), { selected!!.folderName = it.takeIf(String::isNotBlank) },
                                    label = { Text("Carpeta de capa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            }
                            if (inspectorPanel == "Objeto") {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = {
                                    val copy = StudioElement(
                                        java.util.UUID.randomUUID().toString(), selected!!.kind, selected!!.label + " copia",
                                        selected!!.x + 24f, selected!!.y + 24f, selected!!.imageUri, selected!!.fontPath,
                                        selected!!.fontSize, selected!!.colorHex, null, selected!!.frames,
                                        selected!!.width, selected!!.height, selected!!.layerName + " copia",
                                        selected!!.visible, false, selected!!.folderName, selected!!.maskPoints.toList(),
                                        selected!!.maskInverted, selected!!.hitboxes.toList(), layerId = selected!!.layerId
                                    )
                                    elements.add(copy); selectedId = copy.id; status = "Elemento duplicado"
                                }, modifier = Modifier.weight(1f)) { Text("Duplicar") }
                                OutlinedButton(onClick = {
                                    val index = elements.indexOfFirst { it.id == selected!!.id }
                                    if (index >= 0 && index < elements.lastIndex) {
                                        elements.removeAt(index); elements.add(selected!!)
                                        status = "Capa al frente"
                                    }
                                }, modifier = Modifier.weight(1f)) { Text("Al frente") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = {
                                    val index = elements.indexOfFirst { it.id == selected!!.id }
                                    if (index > 0) {
                                        elements.removeAt(index); elements.add(0, selected!!)
                                        status = "Capa al fondo"
                                    }
                                }, modifier = Modifier.weight(1f)) { Text("Al fondo") }
                                OutlinedButton(onClick = {
                                    selected!!.x = ((canvasWidthPx - with(density) { selected!!.width.dp.toPx() }) / 2f).coerceAtLeast(0f)
                                    selected!!.y = ((canvasHeightPx - with(density) { selected!!.height.dp.toPx() }) / 2f).coerceAtLeast(0f)
                                    status = "Elemento centrado en el lienzo"
                                }, modifier = Modifier.weight(1f)) { Text("Centrar") }
                            }
                            OutlinedButton(onClick = {
                                recordUndo()
                                val other = elements.firstOrNull { it.id != selected!!.id }
                                if (other == null) status = "Añade otro elemento para crear un grupo"
                                else {
                                    val group = selected!!.groupId ?: other.groupId ?: java.util.UUID.randomUUID().toString()
                                    selected!!.groupId = group; other.groupId = group
                                    status = "Elementos vinculados: se moverán juntos"
                                }
                            }, modifier = Modifier.fillMaxWidth()) { Text("Vincular con otro elemento") }
                            selected?.let { current ->
                                if (current.folderName != null) {
                                    Text("Carpeta: ${current.folderName}", color = Color(0xFF83D6A2), fontSize = 11.sp)
                                    TextButton(onClick = { current.folderName = null; status = "Capa retirada de la carpeta" }) { Text("Desagrupar carpeta") }
                                }
                                if (current.groupId != null) {
                                    Text("Grupo vinculado", color = Color(0xFF83D6A2), fontSize = 11.sp)
                                    TextButton(onClick = { current.groupId = null; status = "Elemento separado del grupo" }) { Text("Desvincular") }
                                }
                            }
                            OutlinedButton(onClick = {
                                elements.removeAll { it.id == selected!!.id }; selectedId = null
                                status = "Elemento eliminado"
                            }, modifier = Modifier.fillMaxWidth()) { Text("Eliminar elemento") }
                            }
                        }
                        if (inspectorPanel == "Animación") {
                            Text("Velocidad de reproducción: $fps FPS", fontSize = 11.sp)
                            Slider(value = fps.toFloat(), onValueChange = { fps = it.roundToInt().coerceIn(1, 60) },
                                valueRange = 1f..60f)
                            if (selected == null) Text("Selecciona una imagen animada para editar sus fotogramas.",
                                fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Box(Modifier.fillMaxSize()) {
                FilledIconButton(
                    onClick = { canvasFullscreen = !canvasFullscreen },
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(48.dp).zIndex(10f)
                ) {
                    Icon(
                        if (canvasFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = if (canvasFullscreen) "Volver al editor" else "Expandir a pantalla completa"
                    )
                }
            }
        }
    }
}
