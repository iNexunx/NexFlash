package com.nexflash.app.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexflash.app.adb.Device
import com.nexflash.app.adb.DeviceRepo
import com.nexflash.app.adb.UsbBridge
import com.nexflash.app.util.Bootstrap
import com.nexflash.app.util.CmdResult
import com.nexflash.app.util.Shell
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class UiState(
    val adbDevices: List<Device> = emptyList(),
    val fbDevices: List<Device> = emptyList(),
    val selectedAdb: String? = null,
    val selectedFb: String? = null,
    val log: List<String> = listOf("NexFlash listo."),
    val busy: Boolean = false,
    val accent: Int = 0,
    val allFilesAccess: Boolean = false,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx get() = getApplication<Application>()
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()
    private val bridge = UsbBridge(ctx)

    init {
        refreshAllFilesAccess()
        viewModelScope.launch {
            Bootstrap.ensure(ctx)
            bridge.start()
            refreshNow()
        }
    }

    override fun onCleared() { bridge.stop(); super.onCleared() }

    fun setAccent(i: Int) = _state.update { it.copy(accent = i) }

    fun refreshAllFilesAccess() {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
        _state.update { it.copy(allFilesAccess = granted) }
    }

    fun refresh() = viewModelScope.launch { refreshNow() }

    private suspend fun refreshNow() {
        _state.update { it.copy(busy = true) }
        val adbScan = runCatching { DeviceRepo.listAdb(ctx) }.getOrDefault(DeviceRepo.Scan(emptyList(), "", "scan failed", 1))
        val fbScan = runCatching { DeviceRepo.listFastboot(ctx) }.getOrDefault(DeviceRepo.Scan(emptyList(), "", "scan failed", 1))
        val adb = adbScan.devices
        val fb = fbScan.devices
        _state.update { s ->
            s.copy(adbDevices = adb, fbDevices = fb,
                selectedAdb = s.selectedAdb?.takeIf { id -> adb.any { it.serial == id } } ?: adb.firstOrNull()?.serial,
                selectedFb = s.selectedFb?.takeIf { id -> fb.any { it.serial == id } } ?: fb.firstOrNull()?.serial,
                busy = false)
        }
        log("[refresh] adb=${adb.size} fastboot=${fb.size}")
        val usb = runCatching { DeviceRepo.usbHostDevices(ctx) }.getOrDefault(emptyList())
        log("[usb-host] ${usb.size} device(s)")
        usb.forEach { log("  $it") }
        if (adbScan.err.isNotBlank()) log("[adb err] ${adbScan.err}")
        if (fbScan.err.isNotBlank()) log("[fastboot err] ${fbScan.err}")
    }

    fun resetUsb() = viewModelScope.launch {
        _state.update { it.copy(busy = true) }
        log("[usb] reiniciando bridge/conexiones...")
        runCatching { bridge.restart() }.onFailure { log("[usb err] ${it.message}") }
        runCatching { Shell.run(ctx, Shell.adb(ctx, listOf("kill-server"), null), onLine = ::log) }
        delay(600)
        _state.update { it.copy(busy = false) }
        refreshNow()
    }

    fun selectAdb(s: String) = _state.update { it.copy(selectedAdb = s) }
    fun selectFb(s: String) = _state.update { it.copy(selectedFb = s) }

    fun runAdb(args: List<String>) = exec(Shell.adb(ctx, args, state.value.selectedAdb))
    fun runFastboot(args: List<String>) = exec(Shell.fastboot(ctx, args, state.value.selectedFb))
    fun runRaw(cmd: String) = viewModelScope.launch {
        _state.update { it.copy(busy = true) }
        log("$ $cmd")
        val r = runCatching {
            Shell.run(ctx, listOf(Bootstrap.bin(ctx, "bash").absolutePath, "-lc", cmd), 180, onLine = ::log)
        }.getOrElse { CmdResult(1, "", it.message ?: "error") }
        if (r.err.isNotBlank()) log("ERR: ${r.err}")
        log("[exit ${r.code}]")
        _state.update { it.copy(busy = false) }
        refreshNow()
    }

    private fun exec(cmd: List<String>) = viewModelScope.launch { execNow(cmd) }

    private suspend fun execNow(cmd: List<String>) {
        _state.update { it.copy(busy = true) }
        log("$ " + cmd.joinToString(" "))
        val r = runCatching { Shell.run(ctx, cmd, onLine = ::log) }
            .getOrElse { CmdResult(1, "", it.message ?: "error") }
        if (r.err.isNotBlank()) log("ERR: ${r.err}")
        log("[exit ${r.code}]")
        _state.update { it.copy(busy = false) }
        refreshNow()
    }

    fun sideload(uri: Uri) = viewModelScope.launch {
        val f = copyUri(uri, "sideload.zip") ?: return@launch
        sideloadNow(f)
    }

    fun sideloadFile(file: File) = exec(Shell.adb(ctx, listOf("sideload", file.absolutePath), state.value.selectedAdb))

    private suspend fun sideloadNow(file: File) = execNow(Shell.adb(ctx, listOf("sideload", file.absolutePath), state.value.selectedAdb))

    fun flash(partition: String, uri: Uri) = viewModelScope.launch {
        val ext = (uri.lastPathSegment ?: "img").substringAfterLast('.', "img")
        val f = copyUri(uri, "flash.$ext") ?: return@launch
        flashNow(partition, f)
    }

    fun flash(partition: String, file: File) = exec(Shell.fastboot(ctx, listOf("flash", partition, file.absolutePath), state.value.selectedFb))

    private suspend fun flashNow(partition: String, file: File) = execNow(Shell.fastboot(ctx, listOf("flash", partition, file.absolutePath), state.value.selectedFb))

    fun flashVbmetaDisable(uri: Uri) = viewModelScope.launch {
        val f = copyUri(uri, "vbmeta.img") ?: return@launch
        flashVbmetaNow(f)
    }

    fun flashVbmetaFile(file: File) = exec(
        Shell.fastboot(ctx, listOf("--disable-verity", "--disable-verification", "flash", "vbmeta", file.absolutePath), state.value.selectedFb)
    )

    private suspend fun flashVbmetaNow(file: File) = execNow(
        Shell.fastboot(ctx, listOf("--disable-verity", "--disable-verification", "flash", "vbmeta", file.absolutePath), state.value.selectedFb)
    )

    private suspend fun copyUri(uri: Uri, name: String): File? = runCatching {
        val f = File(ctx.cacheDir, name)
        ctx.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } } ?: return null
        f
    }.onFailure { log("ERR: ${it.message}") }.getOrNull()

    fun clearLog() = _state.update { it.copy(log = emptyList()) }

    private fun log(s: String) {
        if (s.isBlank()) return
        _state.update { state ->
            val lines = s.replace("\r\n", "\n").split("\n").filter { it.isNotBlank() }
            val next = state.log + lines
            state.copy(log = if (next.size > 500) next.takeLast(500) else next)
        }
    }
}
