package app.plainwright.design.draw

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/** Letters people add from font files of their own. They are copied into the app, so a design keeps them when the file is moved. */
object Fonts {
    private var folder: File? = null
    private val ready = ConcurrentHashMap<String, Typeface>()

    /** Tells where they are kept; once, before anything is drawn. */
    fun from(context: Context) {
        folder = File(context.filesDir, "fonts")
    }

    /** The file names, in order. */
    fun all(): List<String> = folder?.listFiles().orEmpty().map(File::getName).sortedBy(String::lowercase)

    /** What to call one: its file name without the ending. */
    fun title(name: String): String = name.substringBeforeLast('.').replace('_', ' ')

    /** Null when the file is gone or can't be read; the design is then drawn with the phone's own letters. */
    fun get(name: String): Typeface? = ready[name] ?: read(File(folder ?: return null, name))?.also { ready[name] = it }

    /** Copies a font file in. Returns its name here. Throws an [IOException] when it isn't a font. */
    fun add(context: Context, uri: Uri, shown: String): String {
        val to = (folder ?: throw IOException("Not ready")).apply { mkdirs() }
        val name = shown.replace(Regex("[^\\p{L}\\p{N} ._-]"), "").trim().trimStart('.').take(80).ifEmpty { "Font.ttf" }
        val new = File.createTempFile("font", null, context.cacheDir)
        try {
            (context.contentResolver.openInputStream(uri) ?: throw IOException("Nothing there")).use { from -> new.outputStream().use(from::copyTo) }
            if (read(new) == null) throw IOException("Not a font")
            new.copyTo(File(to, name), overwrite = true)
            ready.remove(name)
            return name
        } finally {
            new.delete()
        }
    }

    private fun read(file: File): Typeface? = if (file.isFile) runCatching { Typeface.Builder(file).build() }.getOrNull() else null
}
