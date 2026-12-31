package com.example.lyricsoverlay

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

// Backup of everything the app keeps: listened songs, saved lyrics, album posters, and settings.
object DataBackup {
    const val PICK = 4711
    private const val VERSION = 58
    private const val APP = "gunga lyrics"

    fun userName(c: Context): String = Style.prefs(c).getString("user_name", "").orEmpty().ifBlank { "user" }

    fun fileName(c: Context): String = "gunga lyrics all data of ${userName(c)}.zip"

    fun write(c: Context, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            val root = JSONObject()
            root.put("app", APP)
            root.put("version", VERSION)
            root.put("user", userName(c))
            root.put("history", History.load(c))
            val settings = JSONObject()
            for ((k, v) in Style.prefs(c).all) {
                val o = JSONObject()
                when (v) {
                    is Boolean -> o.put("type", "Boolean").put("value", v)
                    is Int -> o.put("type", "Int").put("value", v)
                    is Long -> o.put("type", "Long").put("value", v)
                    is Float -> o.put("type", "Float").put("value", v.toDouble())
                    is String -> o.put("type", "String").put("value", v)
                    is Set<*> -> o.put("type", "Set").put("value", JSONArray(v.map { it.toString() }))
                    else -> o.put("type", "skip")
                }
                if (o.optString("type") != "skip") settings.put(k, o)
            }
            root.put("settings", settings)
            zip.putNextEntry(ZipEntry("data.json"))
            zip.write(root.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            addDir(zip, File(c.filesDir, "lyrics"), "lyrics/")
            addDir(zip, File(c.filesDir, "posters"), "posters/")
        }
    }

    private fun addDir(zip: ZipOutputStream, dir: File, prefix: String) {
        dir.listFiles()?.forEach { f ->
            if (f.isFile) {
                zip.putNextEntry(ZipEntry(prefix + f.name))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    // Saves to Downloads with the name "gunga lyrics all data of <name>.zip".
    fun download(a: Activity) {
        val name = fileName(a)
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                val resolver = a.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("no file")
                val out = resolver.openOutputStream(uri) ?: throw IllegalStateException("no stream")
                out.use { write(a, it) }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                val dir = a.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: a.filesDir
                File(dir, name).outputStream().use { write(a, it) }
            }
            Toast.makeText(a, "Saved to Downloads: $name", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(a, "Could not save the file", Toast.LENGTH_LONG).show()
        }
    }

    // Opens the file manager so you can pick a backup.
    fun pickFile(a: Activity) {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        a.startActivityForResult(i, PICK)
    }

    // Merges a backup into this phone. Songs are merged. Saved lyrics and posters are added where missing.
    // Settings are applied only on a fresh install, so the current setup is never overwritten.
    fun restoreFrom(c: Context, uri: Uri): String {
        val fresh = History.load(c).length() == 0 && (File(c.filesDir, "lyrics").list()?.isEmpty() ?: true)
        var json: String? = null
        var added = 0
        val opened = c.contentResolver.openInputStream(uri) ?: return "Could not open the file"
        opened.use { raw ->
            ZipInputStream(raw).use { zin ->
                var e = zin.nextEntry
                while (e != null) {
                    val n = e.name
                    if (n == "data.json") {
                        json = zin.readBytes().toString(Charsets.UTF_8)
                    } else if ((n.startsWith("lyrics/") || n.startsWith("posters/")) && !n.contains("..")) {
                        val target = File(c.filesDir, n)
                        target.parentFile?.mkdirs()
                        if (!target.exists()) {
                            target.outputStream().use { zin.copyTo(it) }
                            added++
                        }
                    }
                    zin.closeEntry()
                    e = zin.nextEntry
                }
            }
        }
        val text = json ?: return "This file is not a Gunga Lyrics backup"
        val root = try { JSONObject(text) } catch (ex: Exception) { return "This file is not a Gunga Lyrics backup" }
        if (root.optString("app") != APP) return "This file is not a Gunga Lyrics backup"

        val merged = mergeHistory(History.load(c), root.optJSONArray("history") ?: JSONArray())
        c.getSharedPreferences("history", Context.MODE_PRIVATE).edit().putString("list", merged.toString()).apply()
        if (fresh) applySettings(c, root.optJSONObject("settings"))
        return "Restored ${merged.length()} songs and $added saved files" + if (fresh) " and your settings" else ""
    }

    // One entry per song (title + artist). When a song is in both, the newer listen wins.
    private fun mergeHistory(a: JSONArray, b: JSONArray): JSONArray {
        val map = LinkedHashMap<String, JSONObject>()
        fun add(arr: JSONArray) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val k = (o.optString("t") + "|" + o.optString("a")).lowercase()
                val old = map[k]
                if (old == null || o.optLong("ts") > old.optLong("ts")) map[k] = o
            }
        }
        add(a)
        add(b)
        return JSONArray(map.values.sortedByDescending { it.optLong("ts") }.take(200))
    }

    private fun applySettings(c: Context, s: JSONObject?) {
        if (s == null) return
        val e = Style.prefs(c).edit()
        val keys = s.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (k == "user_name") continue
            val o = s.optJSONObject(k) ?: continue
            when (o.optString("type")) {
                "Boolean" -> e.putBoolean(k, o.optBoolean("value"))
                "Int" -> e.putInt(k, o.optInt("value"))
                "Long" -> e.putLong(k, o.optLong("value"))
                "Float" -> e.putFloat(k, o.optDouble("value").toFloat())
                "String" -> e.putString(k, o.optString("value"))
                "Set" -> {
                    val arr = o.optJSONArray("value") ?: JSONArray()
                    val set = HashSet<String>()
                    for (i in 0 until arr.length()) set.add(arr.optString(i))
                    e.putStringSet(k, set)
                }
            }
        }
        e.apply()
    }
}
