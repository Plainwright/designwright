package app.plainwright.design.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.net.Uri
import app.plainwright.design.model.Design
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

/** The designs on this phone. Each has a folder with its page as text and copies of its photos, so a photo deleted from the gallery stays in the design. */
class Shelf(context: Context) {
    private val resolver = context.contentResolver
    private val root = File(context.filesDir, "designs")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

    /** All designs, the last changed first. One that can't be read is left where it is and not shown. */
    fun all(): List<Design> = root.listFiles().orEmpty().mapNotNull { read(it.name) }.sortedByDescending(Design::changedAt)

    fun read(id: String): Design? = try {
        json.decodeFromString<Design>(page(id).readText())
    } catch (_: IOException) {
        null
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    /** Writes the page next to the old one first and then puts it in its place, so there is always a whole one. */
    fun write(design: Design) {
        folder(design.id).mkdirs()
        val new = File(folder(design.id), "page.new")
        new.writeText(json.encodeToString(Design.serializer(), design))
        if (!new.renameTo(page(design.id))) throw IOException("Couldn't save the design")
    }

    fun delete(id: String) {
        folder(id).deleteRecursively()
    }

    /** A second design with its own photos. */
    fun copy(design: Design, id: String, name: String): Design {
        folder(design.id).copyRecursively(folder(id), overwrite = true)
        return design.copy(id = id, name = name, changedAt = System.currentTimeMillis()).also(::write)
    }

    /** Keeps a copy of a photo with the design. Returns its file name, and its width over its height. */
    fun keep(id: String, uri: Uri): Pair<String, Float> {
        val name = "photo-${System.currentTimeMillis()}"
        val file = File(folder(id).apply { mkdirs() }, name)
        try {
            (resolver.openInputStream(uri) ?: throw IOException("Nothing there")).use { from -> file.outputStream().use(from::copyTo) }
            val picture = photo(id, name, 256)
            return name to picture.width.toFloat() / picture.height
        } catch (e: IOException) {
            file.delete()
            throw e
        } catch (e: SecurityException) {
            file.delete()
            throw IOException(e)
        }
    }

    /** A photo of a design, upright, its longer side at most [side]. */
    fun photo(id: String, name: String, side: Int): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(folder(id), name))) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        val scale = side.toFloat() / maxOf(info.size.width, info.size.height)
        if (scale < 1) decoder.setTargetSize((info.size.width * scale).roundToInt().coerceAtLeast(1), (info.size.height * scale).roundToInt().coerceAtLeast(1))
    }

    /** Throws away photos no design needs any more: ones that were taken off the page and can't come back with Undo. */
    fun tidy(design: Design) {
        val used = design.items.map { it.photo }.toSet()
        folder(design.id).listFiles().orEmpty().filter { it.name.startsWith("photo-") && it.name !in used }.forEach(File::delete)
    }

    private fun folder(id: String) = File(root, id)

    private fun page(id: String) = File(folder(id), "page.json")
}
