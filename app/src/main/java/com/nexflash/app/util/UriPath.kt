package com.nexflash.app.util

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import java.io.File

object UriPath {
    fun resolve(ctx: Context, uri: Uri): File? = runCatching {
        when {
            uri.scheme.equals("file", true) -> uri.path?.let(::File)
            DocumentsContract.isDocumentUri(ctx, uri) -> fromDocument(ctx, uri)
            uri.scheme.equals("content", true) -> fromContent(ctx, uri)
            else -> null
        }?.takeIf { it.exists() && it.canRead() }
    }.getOrNull()

    private fun fromDocument(ctx: Context, uri: Uri): File? {
        val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull() ?: return null
        when (uri.authority) {
            "com.android.externalstorage.documents" -> {
                val parts = docId.split(":", limit = 2)
                val type = parts.getOrNull(0) ?: return null
                val path = parts.getOrNull(1) ?: return null
                val root = if (type.equals("primary", true)) "/storage/emulated/0" else "/storage/$type"
                return File(root, path)
            }
            "com.android.providers.downloads.documents" -> {
                if (docId.startsWith("raw:")) return File(docId.removePrefix("raw:"))
                val id = docId.substringAfterLast(':')
                val base = if (docId.startsWith("msf:")) "content://msf" else "content://downloads/public_downloads"
                val target = runCatching { Uri.withAppendedPath(Uri.parse(base), id) }.getOrNull() ?: return null
                return queryData(ctx, target)?.let(::File)
            }
            else -> return null
        }
    }

    private fun fromContent(ctx: Context, uri: Uri): File? {
        queryData(ctx, uri)?.let { return File(it) }
        val name = queryDisplayName(ctx, uri) ?: return null
        return findByName(name)
    }

    private fun queryData(ctx: Context, uri: Uri): String? {
        val projection = arrayOf(MediaStore.Files.FileColumns.DATA)
        ctx.contentResolver.query(uri, projection, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                if (i >= 0) return c.getString(i)
            }
        }
        return null
    }

    private fun queryDisplayName(ctx: Context, uri: Uri): String? {
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (i >= 0) return c.getString(i)
            }
        }
        return null
    }

    private fun findByName(name: String): File? {
        val roots = listOf(
            File("/storage/emulated/0/Download"),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            File("/storage/emulated/0"),
            Environment.getExternalStorageDirectory(),
        )
        return roots.firstNotNullOfOrNull { root ->
            File(root, name).takeIf { it.exists() && it.canRead() }
        }
    }
}
