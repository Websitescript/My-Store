package com.appstore.hub

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DriveFile(val id: String, val name: String, val modified: String, val size: Long)

data class AppVersion(val version: String, val file: DriveFile)

data class StoreApp(
    val key: String,
    val title: String,
    val version: String,
    val apk: DriveFile,
    val iconId: String?,
    val descId: String?,
    val versions: List<AppVersion>,
)

object Versions {
    fun compare(a: String, b: String): Int {
        val x = a.split('.').map { it.toIntOrNull() ?: 0 }
        val y = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
            if (d != 0) return d
        }
        return 0
    }
}

object Drive {
    private val folderRegex = Regex("""(?:folders/|[?&]id=)([A-Za-z0-9_-]{10,})""")
    private val bareId = Regex("""[A-Za-z0-9_-]{20,}""")
    private val vTok = Regex("""(?:^|[_\- ]+)[vV](\d+(?:\.\d+)*)(?=$|[_\- ])""")
    private val dotTok = Regex("""(?:^|[_\- ]+)(\d+(?:\.\d+)+)(?=$|[_\- ])""")
    private val imageExt = setOf("png", "jpg", "jpeg", "webp")

    private class Cand(val title: String, val version: String, val file: DriveFile)

    fun folderId(link: String): String? {
        val t = link.trim()
        if (t.isEmpty() || t.startsWith("PASTE")) return null
        return folderRegex.find(t)?.groupValues?.get(1) ?: t.takeIf { bareId.matches(it) }
    }

    private fun parse(base: String): Pair<String, String> {
        val m = vTok.find(base) ?: dotTok.find(base) ?: return base to ""
        val before = base.substring(0, m.range.first)
        val after = base.substring(m.range.last + 1).trimStart('_', '-', ' ')
        val name = listOf(before, after).filter { it.isNotBlank() }.joinToString(" ")
        return name to m.groupValues[1]
    }

    private fun norm(s: String) = s.lowercase().replace(Regex("""[_\-\s]+"""), " ").trim()

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        return c
    }

    private fun fail(c: HttpURLConnection): Nothing {
        val err = c.errorStream?.bufferedReader()?.readText().orEmpty()
        val msg = runCatching { JSONObject(err).getJSONObject("error").getString("message") }.getOrNull()
        throw Exception(msg ?: "HTTP ${c.responseCode}")
    }

    private fun get(url: String): String {
        val c = open(url)
        try {
            if (c.responseCode != 200) fail(c)
            return c.inputStream.bufferedReader().readText()
        } finally {
            c.disconnect()
        }
    }

    private fun media(id: String, key: String) =
        "https://www.googleapis.com/drive/v3/files/$id?alt=media&key=$key"

    fun list(folder: String, key: String): List<StoreApp> {
        val files = mutableListOf<DriveFile>()
        var token: String? = null
        do {
            val q = URLEncoder.encode("'$folder' in parents and trashed = false", "UTF-8")
            val f = URLEncoder.encode("nextPageToken,files(id,name,modifiedTime,size)", "UTF-8")
            var url = "https://www.googleapis.com/drive/v3/files?q=$q&fields=$f&pageSize=1000&key=$key"
            if (token != null) url += "&pageToken=" + URLEncoder.encode(token, "UTF-8")
            val json = JSONObject(get(url))
            val arr = json.optJSONArray("files")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    files.add(
                        DriveFile(
                            o.getString("id"),
                            o.getString("name"),
                            o.optString("modifiedTime"),
                            o.optString("size", "0").toLongOrNull() ?: 0L,
                        )
                    )
                }
            }
            token = json.optString("nextPageToken").ifEmpty { null }
        } while (token != null)

        val cands = HashMap<String, MutableList<Cand>>()
        val icons = HashMap<String, String>()
        val texts = HashMap<String, String>()
        for (f in files) {
            val dot = f.name.lastIndexOf('.')
            if (dot < 0) continue
            val base = f.name.substring(0, dot)
            val ext = f.name.substring(dot + 1).lowercase()
            val (name, ver) = parse(base)
            val k = norm(name)
            when {
                ext == "apk" ->
                    cands.getOrPut(k) { mutableListOf() }.add(Cand(name.replace('_', ' ').trim(), ver, f))
                ext in imageExt -> icons[k] = f.id
                ext == "txt" -> texts[k] = f.id
            }
        }
        return cands.map { (k, list) ->
            val sorted = list.sortedWith(
                Comparator { a, b ->
                    val c = Versions.compare(b.version, a.version)
                    if (c != 0) c else b.file.modified.compareTo(a.file.modified)
                }
            )
            val top = sorted.first()
            StoreApp(
                k, top.title, top.version, top.file, icons[k], texts[k],
                sorted.map { AppVersion(it.version, it.file) },
            )
        }.sortedBy { it.title.lowercase() }
    }

    fun text(id: String, key: String): String = get(media(id, key)).take(1500)

    fun bitmap(id: String, key: String): Bitmap? {
        val c = open(media(id, key))
        try {
            if (c.responseCode != 200) return null
            val bytes = c.inputStream.readBytes()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var s = 1
            while (bounds.outWidth / (s * 2) >= 256) s *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = s }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } finally {
            c.disconnect()
        }
    }

    fun download(id: String, key: String, dest: File, size: Long, onProgress: (Float) -> Unit) {
        val c = open(media(id, key))
        c.readTimeout = 60000
        try {
            if (c.responseCode != 200) fail(c)
            val total = if (size > 0) size else c.contentLengthLong
            c.inputStream.use { input ->
                dest.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    var last = 0f
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0) {
                            val p = (done.toFloat() / total).coerceAtMost(1f)
                            if (p - last >= 0.01f) {
                                last = p
                                onProgress(p)
                            }
                        }
                    }
                }
            }
        } finally {
            c.disconnect()
        }
    }
}
