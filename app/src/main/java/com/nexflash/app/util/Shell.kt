package com.nexflash.app.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

data class CmdResult(val code: Int, val out: String, val err: String)

object Shell {
    suspend fun run(
        ctx: Context,
        cmd: List<String>,
        timeoutSec: Long = 120,
        onLine: ((String) -> Unit)? = null
    ): CmdResult = withContext(Dispatchers.IO) {
        val env = Bootstrap.env(ctx)
        val pb = ProcessBuilder(cmd)
        pb.directory(File(env["HOME"]!!))
        val e = pb.environment()
        e.putAll(env)
        val merged = onLine != null
        pb.redirectErrorStream(merged)
        val p = pb.start()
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

    private fun reader(
        reader: java.io.BufferedReader,
        sink: StringBuilder,
        onLine: ((String) -> Unit)?
    ) = Thread {
        reader.useLines { lines ->
            lines.forEach { line ->
                synchronized(sink) { sink.append(line).append('\n') }
                onLine?.invoke(line)
            }
        }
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
