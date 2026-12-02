package com.wolnerman.courses

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

object Photos {
    fun dir(ctx: Context): File = File(ctx.filesDir, "photos").also { it.mkdirs() }

    fun file(ctx: Context, name: String): File = File(dir(ctx), name)

    fun saveFromUri(ctx: Context, uri: Uri, preferredName: String? = null): String? {
        val ext = guessExt(ctx, uri, preferredName)
        val name = uniqueName(ctx, preferredName?.substringAfterLast('/')?.substringAfterLast('\\') ?: "photo", ext)
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            file(ctx, name).outputStream().use { input.copyTo(it) }
        } ?: return null
        return name
    }

    fun saveFromFile(ctx: Context, src: File): String? {
        if (!src.exists()) return null
        val ext = src.extension.ifEmpty { "jpg" }
        val name = uniqueName(ctx, src.nameWithoutExtension, ext)
        src.copyTo(file(ctx, name), overwrite = false)
        return name
    }

    fun uniqueName(ctx: Context, base: String, ext: String): String {
        val clean = fold(base).replace(Regex("[^a-z0-9._-]+"), "_").ifEmpty { "photo" }
        val e = ext.trimStart('.').ifEmpty { "jpg" }
        var name = if (clean.endsWith(".$e")) clean else "$clean.$e"
        var i = 2
        while (file(ctx, name).exists()) {
            val stem = name.substringBeforeLast('.')
            name = "$stem-$i.$e"
            i++
        }
        return name
    }

    private fun guessExt(ctx: Context, uri: Uri, preferred: String?): String {
        preferred?.substringAfterLast('.', "")?.takeIf { it.length in 3..4 }?.let { return it }
        val t = ctx.contentResolver.getType(uri) ?: ""
        return when {
            t.contains("png") -> "png"
            t.contains("webp") -> "webp"
            else -> "jpg"
        }
    }

    data class ZipReport(val copied: Int, val skipped: Int, val errors: List<String>)

    fun importZip(ctx: Context, input: InputStream): ZipReport {
        var copied = 0; var skipped = 0
        val errors = mutableListOf<String>()
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val raw = entry.name.substringAfterLast('/').substringAfterLast('\\')
                if (entry.isDirectory || raw.startsWith(".") || !isImageName(raw)) {
                    zip.closeEntry(); entry = zip.nextEntry; continue
                }
                try {
                    val dest = file(ctx, raw)
                    if (dest.exists()) skipped++
                    else {
                        dest.outputStream().use { zip.copyTo(it) }
                        copied++
                    }
                } catch (e: Exception) {
                    errors += "$raw : ${e.message}"
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return ZipReport(copied, skipped, errors)
    }

    fun importNamed(ctx: Context, name: String, input: InputStream): Boolean {
        if (!isImageName(name)) return false
        file(ctx, name).outputStream().use { input.copyTo(it) }
        return true
    }

    fun isImageName(name: String): Boolean {
        val e = name.substringAfterLast('.', "").lowercase()
        return e in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
    }

    fun delete(ctx: Context, name: String?) {
        if (name.isNullOrBlank()) return
        file(ctx, name).delete()
    }
}
