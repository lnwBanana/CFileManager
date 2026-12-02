package com.example.simplefiles

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

enum class SortMode(val label: String) {
    NAME("ชื่อ"), DATE("วันที่แก้ไข"), SIZE("ขนาด")
}

enum class Category(val label: String, val exts: Set<String>) {
    IMAGES("รูปภาพ", setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic")),
    VIDEOS("วิดีโอ", setOf("mp4", "mkv", "avi", "mov", "webm", "3gp")),
    AUDIO("เสียง", setOf("mp3", "m4a", "wav", "flac", "ogg", "aac", "opus")),
    APPS("APP", setOf("apk", "xapk")),
    DOCS("เอกสาร", setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv")),
    ARCHIVES("บีบอัด", setOf("zip", "rar", "7z", "tar", "gz"))
}

data class Clip(val files: List<File>, val cut: Boolean)

val File.ext: String get() = extension.lowercase()

object FileOps {
    val root: File get() = Environment.getExternalStorageDirectory()

    fun list(dir: File, showHidden: Boolean, sort: SortMode): List<File> {
        val all = dir.listFiles()?.filter { showHidden || !it.name.startsWith(".") } ?: emptyList()
        val cmp: Comparator<File> = when (sort) {
            SortMode.NAME -> compareBy<File> { it.name.lowercase() }
            SortMode.DATE -> compareByDescending<File> { it.lastModified() }
            SortMode.SIZE -> compareByDescending<File> { if (it.isFile) it.length() else -1L }
        }
        return all.sortedWith(compareByDescending<File> { it.isDirectory }.then(cmp))
    }

    fun search(dir: File, query: String): List<File> =
        dir.walkTopDown()
            .filter { it != dir && it.name.contains(query, ignoreCase = true) }
            .take(300)
            .toList()

    fun byCategory(cat: Category): List<File> {
        val r = root
        return r.walkTopDown()
            .onEnter { d ->
                d == r || (!d.name.startsWith(".") && !(d.parentFile == r && d.name == "Android"))
            }
            .filter { it.isFile && it.ext in cat.exts }
            .toList()
            .sortedByDescending { it.lastModified() }
            .take(3000)
    }

    fun uniqueTarget(dir: File, name: String): File {
        var t = File(dir, name)
        if (!t.exists()) return t
        val base = t.nameWithoutExtension
        val ext = t.extension.let { if (it.isEmpty()) "" else ".$it" }
        var i = 1
        while (true) {
            t = File(dir, "$base ($i)$ext")
            if (!t.exists()) return t
            i++
        }
    }

    fun copy(src: File, destDir: File): Boolean {
        if (src.isDirectory && destDir.canonicalPath.startsWith(src.canonicalPath)) return false
        return runCatching { src.copyRecursively(uniqueTarget(destDir, src.name)) }.getOrDefault(false)
    }

    fun move(src: File, destDir: File): Boolean {
        if (src.parentFile?.canonicalPath == destDir.canonicalPath) return true
        if (src.isDirectory && destDir.canonicalPath.startsWith(src.canonicalPath)) return false
        val t = uniqueTarget(destDir, src.name)
        return runCatching {
            src.renameTo(t) || (src.copyRecursively(t) && src.deleteRecursively())
        }.getOrDefault(false)
    }

    fun delete(f: File): Boolean = runCatching { f.deleteRecursively() }.getOrDefault(false)

    fun rename(f: File, newName: String): Boolean {
        val t = File(f.parentFile, newName)
        if (t.exists()) return false
        return runCatching { f.renameTo(t) }.getOrDefault(false)
    }

    fun newFolder(parent: File, name: String): Boolean {
        val t = File(parent, name)
        if (t.exists()) return false
        return runCatching { t.mkdirs() }.getOrDefault(false)
    }

    /** returns (total, free) in bytes */
    fun storage(): Pair<Long, Long> {
        val s = StatFs(root.path)
        return Pair(s.blockCountLong * s.blockSizeLong, s.availableBytes)
    }

    fun openFile(ctx: Context, f: File) {
        try {
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.ext) ?: "*/*"
            val i = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            ctx.startActivity(i)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(ctx, "ไม่มีแอปที่เปิดไฟล์นี้ได้", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(ctx, "เปิดไฟล์ไม่ได้: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

fun formatSize(b: Long): String {
    if (b < 1024) return "$b B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var v = b.toDouble()
    var i = -1
    while (v >= 1024 && i < units.lastIndex) {
        v /= 1024
        i++
    }
    return "%.1f %s".format(v, units[i])
}
