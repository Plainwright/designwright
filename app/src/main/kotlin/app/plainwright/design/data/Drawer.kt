package app.plainwright.design.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import app.plainwright.design.model.Brand
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.serialization.json.Json

/** Where the [Brand] is kept: its text, and copies of the logos next to it. */
class Drawer(context: Context) {
    private val resolver = context.contentResolver
    private val folder = File(context.filesDir, "brand")
    private val json = Json { ignoreUnknownKeys = true }

    fun read(): Brand = try {
        json.decodeFromString<Brand>(File(folder, "brand.json").readText()).let { b -> b.copy(logos = b.logos.filter { logo(it).isFile }) }
    } catch (_: IOException) {
        Brand()
    } catch (_: IllegalArgumentException) {
        // Also what a broken file ends in.
        Brand()
    }

    fun write(brand: Brand) {
        folder.mkdirs()
        val new = File(folder, "brand.new")
        new.writeText(json.encodeToString(Brand.serializer(), brand))
        if (!new.renameTo(File(folder, "brand.json"))) throw IOException("Couldn't save it")
        folder.listFiles().orEmpty().filter { it.name.startsWith("logo-") && it.name !in brand.logos }.forEach(File::delete)
    }

    fun logo(name: String) = File(folder, name)

    /** Copies a picture in, and returns its name here. Throws when it isn't one. */
    fun keep(uri: Uri): String {
        folder.mkdirs()
        val name = "logo-${System.currentTimeMillis()}"
        val file = logo(name)
        try {
            (resolver.openInputStream(uri) ?: throw IOException("Nothing there")).use { from -> file.outputStream().use(from::copyTo) }
            picture(name, 64)
            return name
        } catch (e: IOException) {
            file.delete()
            throw e
        } catch (e: SecurityException) {
            file.delete()
            throw IOException(e)
        }
    }

    fun picture(name: String, side: Int): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(logo(name))) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val scale = side.toFloat() / maxOf(info.size.width, info.size.height)
        if (scale < 1) decoder.setTargetSize((info.size.width * scale).roundToInt().coerceAtLeast(1), (info.size.height * scale).roundToInt().coerceAtLeast(1))
    }
}
