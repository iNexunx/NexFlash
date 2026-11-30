package com.nexflash.app.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.Reader
import java.util.concurrent.TimeUnit

data class CmdResult(val code: Int, val out: String, val err: String)

object Shell {
    suspend fun run(
        ctx: Context,
        cmd: List<String>,
        timeoutSec: Long = 120,
        onLine: ((String) -> Unit)? = null,
        onStart: ((Process) -> Unit)? = null,
    ): CmdResult = withContext(Dispatchers.IO) {
        val env = Bootstrap.env(ctx)
        val pb = ProcessBuilder(cmd)
        pb.directory(File(env["HOME"]!!))
        val e = pb.environment()
        e.putAll(env)
        val merged = onLine != null
        pb.redirectErrorStream(merged)
        val p = pb.start()
        onStart?.invoke(p)
        val out = StringBuilder()
        val err = StringBuilder()
        val outThread = reader(p.inputStream.bufferedReader(), out, onLine)
        val errThread = if (merged) null else reader(p.errorStream.bufferedReader(), err, null)
        outThread.start()
        errThread?.start()
        val done = p.waitFor(timeoutSec, TimeUnit.SECONDS)
        if (!done) {
            p.destroyForcibly()
            outThread.join(1000)
            errThread?.join(1000)
            val timeout = "Timeout"
            onLine?.invoke(timeout)
            return@withContext CmdResult(124, out.toString().trim(), (err.toString() + "\n" + timeout).trim())
        }
        outThread.join(5000)
        errThread?.join(5000)
        CmdResult(p.exitValue(), out.toString().trim(), err.toString().trim())
    }

    private fun reader(source: Reader, sink: StringBuilder, onLine: ((String) -> Unit)?): Thread = Thread {
        val pending = StringBuilder()
        val buffer = CharArray(4096)
        source.use { r ->
            while (true) {
                val read = r.read(buffer)
                if (read <= 0) break
                for (i in 0 until read) {
                    val c = buffer[i]
                    if (c == '\n' || c == '\r') flushLine(pending, sink, onLine) else pending.append(c)
                }
            }
        }
        flushLine(pending, sink, onLine)
    }

    private fun flushLine(pending: StringBuilder, sink: StringBuilder, onLine: ((String) -> Unit)?) {
        val line = pending.toString().trim()
        pending.setLength(0)
        if (line.isEmpty()) return
        synchronized(sink) { sink.append(line).append('\n') }
        onLine?.invoke(line)
    }

    fun adb(ctx: Context, args: List<String>, serial: String?) = buildList {
        add(Bootstrap.bin(ctx, "adb").absolutePath)
        if (!serial.isNullOrBlank()) { add("-s"); add(serial) }
        addAll(args)
    }

    fun fastboot(ctx: Context, args: List<String>, serial: String?) = buildList {
        add(Bootstrap.bin(ctx, "fastboot").absolutePath)
        if (!serial.isNullOrBlank()) { add("-s"); add(serial) }
        addAll(args)
    }
}
