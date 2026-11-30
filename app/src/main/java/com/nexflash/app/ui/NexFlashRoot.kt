@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.nexflash.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexflash.app.adb.Device
import com.nexflash.app.ui.theme.Accent
import com.nexflash.app.ui.theme.NexFlashTheme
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
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("NexFlash") },
                actions = {
                    AccentMenu(selected = s.accent, onSelect = vm::setAccent)
                    IconButton(onClick = vm::refresh, enabled = !s.busy) { Icon(Icons.Default.Refresh, "Refrescar") }
                }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding()) {
            if (s.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            PrimaryTabRow(selectedTabIndex = tab) {
                tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
            }
            when (tab) {
                0 -> AdbTab(s, vm, ::requestAllFiles)
                1 -> FastbootTab(s, vm, ::requestAllFiles)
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
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Accent.entries.forEachIndexed { i, a ->
                DropdownMenuItem(text = { Text(a.label) }, onClick = { onSelect(i); open = false },
                    leadingIcon = { if (i == selected) Icon(Icons.Default.Check, null) })
            }
        }
    }
}

@Composable
fun DevicePicker(devices: List<Device>, selected: String?, onSelect: (String) -> Unit, label: String) {
    var exp by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = it }) {
        OutlinedTextField(value = selected ?: "Sin dispositivos", onValueChange = {}, readOnly = true, label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(exp) },
            modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(24.dp))
        ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
            devices.forEach { d -> DropdownMenuItem(text = { Text("${d.serial}  [${d.state}] ${d.detail}") }, onClick = { onSelect(d.serial); exp = false }) }
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
fun HeroCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    ElevatedCard(shape = RoundedCornerShape(28.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            FilledTonalIconButton(onClick = {}, enabled = false) { Icon(icon, null) }
            Column {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun Pill(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, enabled = enabled, shape = RoundedCornerShape(999.dp), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(text)
    }
}

@Composable
fun PartitionButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    val padding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    if (selected) {
        FilledTonalButton(onClick = onClick, shape = shape, contentPadding = padding) {
            Icon(Icons.Default.Check, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text(text)
        }
    } else {
        OutlinedButton(onClick = onClick, shape = shape, contentPadding = padding) { Text(text) }
    }
}

@Composable
fun AllFilesCard(granted: Boolean, onRequest: () -> Unit) {
    ElevatedCard(shape = RoundedCornerShape(28.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(Icons.Default.Folder, null, Modifier.size(28.dp), MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                SectionTitle("Acceso a todos los archivos")
                Text(
                    if (granted) "Activo. El explorador abre ZIP/IMG directamente desde cualquier carpeta."
                    else "Actívalo para explorar y cargar archivos grandes sin esperar al selector del sistema.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Pill(if (granted) "Activo" else "Activar", if (granted) Icons.Default.Check else Icons.Default.Lock, !granted, onRequest)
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
    val dir = File(current)
    val entries = remember(current, tick) {
        runCatching {
            dir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
        }.getOrElse { emptyList() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Explorar archivos") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(current, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Atrás", Icons.Default.KeyboardArrowUp, dir.parentFile != null) { current = dir.parentFile!!.absolutePath }
                    Pill("Actualizar", Icons.Default.Refresh) { tick++ }
                }
                if (entries.isEmpty()) {
                    Text("Sin archivos visibles. Activa el acceso a todos los archivos.", style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                        items(entries, key = { it.absolutePath }) { file ->
                            ListItem(
                                headlineContent = { Text(file.name) },
                                supportingContent = { Text(if (file.isDirectory) "Carpeta" else "${file.length() / 1024} KB") },
                                leadingContent = { Icon(if (file.isDirectory) Icons.Default.Folder else Icons.Default.Description, null) },
                                modifier = Modifier.clickable {
                                    if (file.isDirectory) current = file.absolutePath else onPick(file)
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun AdbTab(s: UiState, vm: MainViewModel, onRequestAllFiles: () -> Unit) {
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? -> uri?.let(vm::sideload) }
    var browser by remember { mutableStateOf<((File) -> Unit)?>(null) }
    browser?.let { pick ->
        FileBrowserDialog(onDismiss = { browser = null }, onPick = { file -> pick(file); browser = null })
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { HeroCard("ADB", "Conecta por OTG, autoriza depuración USB y controla el dispositivo.", Icons.Default.Usb) }
        item { AllFilesCard(s.allFilesAccess, onRequestAllFiles) }
        item { DevicePicker(s.adbDevices, s.selectedAdb, vm::selectAdb, "Dispositivo ADB") }
        item { SectionTitle("Acciones rápidas") }
        item { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Devices", Icons.Default.Usb, !s.busy) { vm.runAdb(listOf("devices","-l")) }
            Pill("Reconectar USB", Icons.Default.Cable, !s.busy) { vm.resetUsb() }
            Pill("Shell", Icons.Default.Terminal, !s.busy) { vm.runAdb(listOf("shell","getprop","ro.product.model")) }
            Pill("Reboot", Icons.Default.RestartAlt, !s.busy) { vm.runAdb(listOf("reboot")) }
            Pill("Recovery", Icons.Default.Healing, !s.busy) { vm.runAdb(listOf("reboot","recovery")) }
            Pill("Bootloader", Icons.Default.Build, !s.busy) { vm.runAdb(listOf("reboot","bootloader")) }
            Pill("Sideload mode", Icons.Default.SystemUpdate, !s.busy) { vm.runAdb(listOf("reboot","sideload")) }
        } }
        item { ElevatedCard(shape = RoundedCornerShape(28.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("Sideload ZIP / ROM / GApps")
            Text("Selecciona un .zip y NexFlash ejecuta adb sideload.", style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Explorar ZIP", Icons.Default.FolderOpen, !s.busy) { browser = { file -> vm.sideloadFile(file) } }
                Pill("Elegir ZIP y Sideload", Icons.Default.FolderZip, !s.busy) { zipPicker.launch(arrayOf("application/zip","*/*")) }
            }
        } } }
        item { CmdCard("Comando ADB personalizado", "shell ls /sdcard", !s.busy) { vm.runRaw("adb $it") } }
        item { LogCard(s.log, vm::clearLog) }
    }
}

@Composable
fun FastbootTab(s: UiState, vm: MainViewModel, onRequestAllFiles: () -> Unit) {
    var partition by remember { mutableStateOf("boot") }
    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? -> uri?.let { vm.flash(partition, it) } }
    val vbmetaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? -> uri?.let { vm.flashVbmetaDisable(it) } }
    var browser by remember { mutableStateOf<((File) -> Unit)?>(null) }
    browser?.let { pick ->
        FileBrowserDialog(onDismiss = { browser = null }, onPick = { file -> pick(file); browser = null })
    }
    val partitions = listOf("boot","init_boot","recovery","vendor_boot","dtbo","vbmeta","system","vendor","product","super","userdata")
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { HeroCard("Fastboot", "Flashea particiones, consulta variables y gestiona el bootloader.", Icons.Default.FlashOn) }
        item { AllFilesCard(s.allFilesAccess, onRequestAllFiles) }
        item { DevicePicker(s.fbDevices, s.selectedFb, vm::selectFb, "Dispositivo Fastboot") }
        item { SectionTitle("Acciones rápidas") }
        item { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Devices", Icons.Default.Usb, !s.busy) { vm.runFastboot(listOf("devices","-l")) }
            Pill("Reconectar USB", Icons.Default.Cable, !s.busy) { vm.resetUsb() }
            Pill("Getvar all", Icons.Default.Info, !s.busy) { vm.runFastboot(listOf("getvar","all")) }
            Pill("Reboot", Icons.Default.RestartAlt, !s.busy) { vm.runFastboot(listOf("reboot")) }
            Pill("Reboot bootloader", Icons.Default.Build, !s.busy) { vm.runFastboot(listOf("reboot-bootloader")) }
            Pill("Reboot recovery", Icons.Default.Healing, !s.busy) { vm.runFastboot(listOf("reboot","recovery")) }
        } }
        item { ElevatedCard(shape = RoundedCornerShape(28.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("Flash partición")
            Text("Partición seleccionada: $partition", style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                partitions.forEach { p -> PartitionButton(p, partition == p) { partition = p } }
            }
            Spacer(Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Explorar IMG", Icons.Default.FolderOpen, !s.busy && partition.isNotBlank()) { browser = { file -> vm.flash(partition, file) } }
                Pill("Elegir IMG y Flash", Icons.Default.FlashOn, !s.busy && partition.isNotBlank()) { imgPicker.launch(arrayOf("application/octet-stream","*/*")) }
                Pill("Erase", Icons.Default.DeleteForever, !s.busy && partition.isNotBlank()) { vm.runFastboot(listOf("erase", partition)) }
                Pill("vbmeta desde archivo", Icons.Default.GppBad, !s.busy) { browser = { file -> vm.flashVbmetaFile(file) } }
                Pill("Desactivar vbmeta", Icons.Default.Security, !s.busy) { vbmetaPicker.launch(arrayOf("application/octet-stream","*/*")) }
            }
            Text("Para desactivar verificación, selecciona vbmeta.img con el explorador o coloca vbmeta.img en cache y usa comando personalizado.", style = MaterialTheme.typography.bodySmall)
        } } }
        item { CmdCard("Comando Fastboot personalizado", "getvar all", !s.busy) { vm.runRaw("fastboot $it") } }
        item { LogCard(s.log, vm::clearLog) }
    }
}

@Composable
fun ConsoleTab(s: UiState, vm: MainViewModel) {
    var cmd by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(value = cmd, onValueChange = { cmd = it }, label = { Text("Comando (adb/fastboot/...)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Ejecutar", Icons.Default.PlayArrow, !s.busy && cmd.isNotBlank()) { vm.runRaw(cmd) }
            Pill("Limpiar log", Icons.Default.Delete, true) { vm.clearLog() }
        }
        LogCard(s.log, vm::clearLog, Modifier.weight(1f))
    }
}

@Composable
fun CmdCard(title: String, hint: String, enabled: Boolean, onRun: (String) -> Unit) {
    var v by remember { mutableStateOf("") }
    ElevatedCard(shape = RoundedCornerShape(28.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(title)
        OutlinedTextField(value = v, onValueChange = { v = it }, label = { Text(hint) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp))
        Pill("Ejecutar", Icons.Default.PlayArrow, enabled && v.isNotBlank()) { onRun(v) }
    } }
}

@Composable
fun LogCard(log: List<String>, onClear: () -> Unit, modifier: Modifier = Modifier) {
    val scroll = rememberScrollState()
    val text = log.joinToString("\n")
    LaunchedEffect(text.length) { scroll.animateScrollTo(scroll.maxValue) }
    ElevatedCard(modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Log")
                FilledTonalButton(onClick = onClear, shape = RoundedCornerShape(999.dp)) { Text("Limpiar") }
            }
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Box(Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 340.dp).padding(12.dp).verticalScroll(scroll)) {
                    Text(text.ifBlank { "Sin salida." }, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
