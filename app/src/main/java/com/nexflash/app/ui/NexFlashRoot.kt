@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.nexflash.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexflash.app.adb.Device
import com.nexflash.app.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NexFlashRoot(vm: MainViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("ADB", "Fastboot", "Consola")
    val manageFiles = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.refreshAllFilesAccess()
    }
    val readFiles = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.refreshAllFilesAccess()
    }

    fun requestAllFiles() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val uri = Uri.parse("package:${context.packageName}")
            runCatching { manageFiles.launch(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, uri)) }
                .onFailure { manageFiles.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
        } else {
            readFiles.launch(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("NexFlash", style = MaterialTheme.typography.titleMedium) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    actions = {
                        AccentMenu(selected = s.accent, onSelect = vm::setAccent)
                        IconButton(onClick = vm::refresh, enabled = !s.busy) {
                            Icon(Icons.Default.Refresh, "Refrescar")
                        }
                    }
                )
                PrimaryTabRow(
                    selectedTabIndex = tab,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(positions[tab]),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                ) {
                    tabs.forEachIndexed { i, t ->
                        Tab(
                            selected = tab == i,
                            onClick = { tab = i },
                            text = { Text(t, style = MaterialTheme.typography.labelLarge) },
                            selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                            unselectedContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding()) {
            if (s.busy) LinearProgressIndicator(
                Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onPrimary,
                trackColor = MaterialTheme.colorScheme.primary
            )
            StatusRow(s, vm) { requestAllFiles() }
            when (tab) {
                0 -> AdbTab(s, vm)
                1 -> FastbootTab(s, vm)
                2 -> ConsoleTab(s, vm)
            }
        }
    }
}

@Composable
fun AccentMenu(selected: Int, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Default.Palette, "Acento") }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp)
        ) {
            Accent.entries.forEachIndexed { i, a ->
                DropdownMenuItem(
                    text = { Text(a.label, style = MaterialTheme.typography.bodyMedium) },
                    onClick = { onSelect(i); open = false },
                    leadingIcon = { if (i == selected) Icon(Icons.Default.Check, null) }
                )
            }
        }
    }
}

@Composable
fun M3Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

@Composable
fun PillContent(text: String, icon: ImageVector) {
    Icon(icon, null, Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
fun M3Pill(
    text: String,
    icon: ImageVector,
    enabled: Boolean = true,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    val padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    if (filled) {
        FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.heightIn(min = 44.dp),
            shape = shape,
            contentPadding = padding,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) { PillContent(text, icon) }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.heightIn(min = 44.dp),
            shape = shape,
            contentPadding = padding,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f),
                contentColor = MaterialTheme.colorScheme.primary
            )
        ) { PillContent(text, icon) }
    }
}

@Composable
fun StatusChip(text: String, icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
fun StatusRow(s: UiState, vm: MainViewModel, onRequestAllFiles: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatusChip(s.status, Icons.Default.Info)
        StatusChip("ADB ${s.adbDevices.size}", Icons.Default.Usb)
        StatusChip("FB ${s.fbDevices.size}", Icons.Default.FlashOn)
        Spacer(Modifier.weight(1f))
        if (s.busy) {
            M3Pill("Detener", Icons.Default.Stop) { vm.cancel() }
        } else {
            M3Pill(
                if (s.allFilesAccess) "Archivos" else "Activar archivos",
                Icons.Default.Folder,
                filled = s.allFilesAccess,
                onClick = onRequestAllFiles
            )
        }
    }
}

@Composable
fun DevicePicker(devices: List<Device>, selected: String?, onSelect: (String) -> Unit, label: String) {
    var exp by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = it }) {
        OutlinedTextField(
            value = selected ?: "Sin dispositivos",
            onValueChange = {},
            readOnly = true,
            label = { Text(label, style = MaterialTheme.typography.bodySmall) },
            textStyle = MaterialTheme.typography.bodyMedium,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(exp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        )
        ExposedDropdownMenu(
            expanded = exp,
            onDismissRequest = { exp = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            devices.forEach { d ->
                DropdownMenuItem(
                    text = { Text("${d.serial}  [${d.state}] ${d.detail}", style = MaterialTheme.typography.bodySmall) },
                    onClick = { onSelect(d.serial); exp = false }
                )
            }
        }
    }
}

private fun initialBrowserDir(): File {
    val candidates = listOf(File("/storage/emulated/0"), Environment.getExternalStorageDirectory(), File("/sdcard"))
    return candidates.firstOrNull { it.isDirectory } ?: File("/")
}

@Composable
fun FileBrowserDialog(onDismiss: () -> Unit, onPick: (File) -> Unit) {
    var current by remember { mutableStateOf(initialBrowserDir().absolutePath) }
    var tick by remember { mutableIntStateOf(0) }
    var entries by remember { mutableStateOf<List<File>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(current, tick) {
        loading = true
        val dir = File(current)
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                dir.listFiles()
                    ?.asSequence()
                    ?.filter { it.isDirectory || it.canRead() }
                    ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                    ?.take(400)
                    ?.toList()
                    ?: emptyList()
            }.getOrElse { emptyList() }
        }
        entries = loaded
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Explorar archivos", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(current, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3Pill("Atrás", Icons.Default.KeyboardArrowUp, File(current).parentFile != null) {
                        current = File(current).parentFile!!.absolutePath
                    }
                    M3Pill("Actualizar", Icons.Default.Refresh) { tick++ }
                }
                when {
                    loading -> LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
                    entries.isEmpty() -> Text(
                        "Sin archivos visibles. Activa el acceso a todos los archivos.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    else -> {
                        Text("Mostrando ${entries.size} elementos", style = MaterialTheme.typography.labelSmall)
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                            items(entries, key = { it.absolutePath }) { file ->
                                ListItem(
                                    headlineContent = { Text(file.name, style = MaterialTheme.typography.bodyMedium) },
                                    supportingContent = {
                                        Text(
                                            if (file.isDirectory) "Carpeta" else "${file.length() / (1024 * 1024)} MB",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    leadingContent = {
                                        Icon(if (file.isDirectory) Icons.Default.Folder else Icons.Default.Description, null)
                                    },
                                    modifier = Modifier.clickable {
                                        if (file.isDirectory) current = file.absolutePath else onPick(file)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun AdbTab(s: UiState, vm: MainViewModel) {
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? -> uri?.let(vm::sideload) }
    var browser by remember { mutableStateOf<((File) -> Unit)?>(null) }
    browser?.let { pick ->
        FileBrowserDialog(onDismiss = { browser = null }, onPick = { file -> pick(file); browser = null })
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            M3Card {
                SectionTitle("Conexión")
                Text("Conecta por OTG y autoriza la depuración USB.", style = MaterialTheme.typography.bodySmall)
                DevicePicker(s.adbDevices, s.selectedAdb, vm::selectAdb, "Dispositivo ADB")
            }
        }
        item {
            M3Card {
                SectionTitle("Acciones rápidas")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3Pill("Devices", Icons.Default.Usb, !s.busy) { vm.runAdb(listOf("devices", "-l")) }
                    M3Pill("Reconectar", Icons.Default.Cable, !s.busy) { vm.resetUsb() }
                    M3Pill("Modelo", Icons.Default.Phone, !s.busy) { vm.runAdb(listOf("shell", "getprop", "ro.product.model")) }
                    M3Pill("Reboot", Icons.Default.RestartAlt, !s.busy) { vm.runAdb(listOf("reboot")) }
                    M3Pill("Recovery", Icons.Default.Healing, !s.busy) { vm.runAdb(listOf("reboot", "recovery")) }
                    M3Pill("Bootloader", Icons.Default.Build, !s.busy) { vm.runAdb(listOf("reboot", "bootloader")) }
                    M3Pill("Sideload mode", Icons.Default.SystemUpdate, !s.busy) { vm.runAdb(listOf("reboot", "sideload")) }
                }
            }
        }
        item {
            M3Card {
                SectionTitle("Sideload")
                Text("Abre el ZIP desde cualquier carpeta; si el sistema da una ruta real, NexFlash la usa sin copiar el archivo.", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3Pill("Explorar ZIP", Icons.Default.FolderOpen, !s.busy, true) { browser = { file -> vm.sideloadFile(file) } }
                    M3Pill("Selector del sistema", Icons.Default.FolderZip, !s.busy) {
                        zipPicker.launch(arrayOf("application/zip", "*/*"))
                    }
                }
            }
        }
        item { CmdCard("Comando ADB", "shell ls /sdcard", !s.busy) { vm.runRaw("adb $it") } }
        item { LogCard(s.log, vm::clearLog) }
    }
}

@Composable
fun FastbootTab(s: UiState, vm: MainViewModel) {
    var partition by remember { mutableStateOf("boot") }
    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { vm.flash(partition, it) }
    }
    val vbmetaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { vm.flashVbmetaDisable(it) }
    }
    var browser by remember { mutableStateOf<((File) -> Unit)?>(null) }
    browser?.let { pick ->
        FileBrowserDialog(onDismiss = { browser = null }, onPick = { file -> pick(file); browser = null })
    }
    val partitions = listOf("boot", "init_boot", "recovery", "vendor_boot", "dtbo", "vbmeta", "system", "vendor", "product", "super", "userdata")
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            M3Card {
                SectionTitle("Conexión")
                Text("Flashea en modo fastboot con el dispositivo seleccionado.", style = MaterialTheme.typography.bodySmall)
                DevicePicker(s.fbDevices, s.selectedFb, vm::selectFb, "Dispositivo Fastboot")
            }
        }
        item {
            M3Card {
                SectionTitle("Acciones rápidas")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3Pill("Devices", Icons.Default.Usb, !s.busy) { vm.runFastboot(listOf("devices", "-l")) }
                    M3Pill("Reconectar", Icons.Default.Cable, !s.busy) { vm.resetUsb() }
                    M3Pill("Getvar all", Icons.Default.Info, !s.busy) { vm.runFastboot(listOf("getvar", "all")) }
                    M3Pill("Reboot", Icons.Default.RestartAlt, !s.busy) { vm.runFastboot(listOf("reboot")) }
                    M3Pill("Bootloader", Icons.Default.Build, !s.busy) { vm.runFastboot(listOf("reboot-bootloader")) }
                    M3Pill("Recovery", Icons.Default.Healing, !s.busy) { vm.runFastboot(listOf("reboot", "recovery")) }
                }
            }
        }
        item {
            M3Card {
                SectionTitle("Partición")
                Text("Seleccionada: $partition", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    partitions.forEach { p ->
                        M3Pill(p, if (partition == p) Icons.Default.Check else Icons.Default.Circle, true, partition == p) { partition = p }
                    }
                }
            }
        }
        item {
            M3Card {
                SectionTitle("Flashear")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    M3Pill("Explorar IMG", Icons.Default.FolderOpen, !s.busy, true) { browser = { file -> vm.flash(partition, file) } }
                    M3Pill("Selector IMG", Icons.Default.FlashOn, !s.busy) { imgPicker.launch(arrayOf("application/octet-stream", "*/*")) }
                    M3Pill("Erase", Icons.Default.DeleteForever, !s.busy && partition.isNotBlank()) {
                        vm.runFastboot(listOf("erase", partition))
                    }
                    M3Pill("vbmeta archivo", Icons.Default.GppBad, !s.busy) { browser = { file -> vm.flashVbmetaFile(file) } }
                    M3Pill("vbmeta selector", Icons.Default.Security, !s.busy) {
                        vbmetaPicker.launch(arrayOf("application/octet-stream", "*/*"))
                    }
                }
            }
        }
        item { CmdCard("Comando Fastboot", "getvar all", !s.busy) { vm.runRaw("fastboot $it") } }
        item { LogCard(s.log, vm::clearLog) }
    }
}

@Composable
fun ConsoleTab(s: UiState, vm: MainViewModel) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        M3Card {
            SectionTitle("Consola")
            var cmd by remember { mutableStateOf("") }
            OutlinedTextField(
                value = cmd,
                onValueChange = { cmd = it },
                label = { Text("Comando (adb/fastboot/...)", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedLabelColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                M3Pill("Ejecutar", Icons.Default.PlayArrow, !s.busy && cmd.isNotBlank(), true) { vm.runRaw(cmd) }
                M3Pill("Limpiar", Icons.Default.Delete) { vm.clearLog() }
            }
        }
        LogCard(s.log, vm::clearLog, Modifier.weight(1f))
    }
}

@Composable
fun CmdCard(title: String, hint: String, enabled: Boolean, onRun: (String) -> Unit) {
    M3Card {
        SectionTitle(title)
        var value by remember { mutableStateOf("") }
        OutlinedTextField(
            value = value,
            onValueChange = { value = it },
            label = { Text(hint, style = MaterialTheme.typography.bodySmall) },
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        )
        M3Pill("Ejecutar", Icons.Default.PlayArrow, enabled && value.isNotBlank(), true) { onRun(value) }
    }
}

@Composable
fun LogCard(log: List<String>, onClear: () -> Unit, modifier: Modifier = Modifier) {
    val scroll = rememberScrollState()
    val text = remember(log) { log.joinToString("\n") }
    LaunchedEffect(text) { scroll.scrollTo(scroll.maxValue) }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Log")
                M3Pill("Limpiar", Icons.Default.Delete) { onClear() }
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Box(Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 340.dp).padding(12.dp).verticalScroll(scroll)) {
                    Text(text.ifBlank { "Sin salida." }, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
