package app.plainwright.design.data

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.io.OutputStream

enum class Kind(val type: String, val ending: String) { PNG("image/png", "png"), JPG("image/jpeg", "jpg"), PDF("application/pdf", "pdf") }

/** Finished files: into the gallery, to a place someone chose, or to the share sheet. */
object Exports {
    const val FOLDER = "DesignWright"

    fun fileName(name: String, kind: Kind) = name.replace(Regex("[\\\\/:*?\"<>|]"), "-").trim().ifEmpty { "Design" } + "." + kind.ending

    /** Pictures/DesignWright. An app needs no permission for pictures of its own, from Android 10 on. */
    @RequiresApi(Build.VERSION_CODES.Q)
    fun toGallery(context: Context, name: String, kind: Kind, write: (OutputStream) -> Unit): Uri {
        val resolver = context.contentResolver
        val about = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName(name, kind))
            put(MediaStore.Images.Media.MIME_TYPE, kind.type)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$FOLDER")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), about) ?: throw IOException("No place for the picture")
        try {
            toPlace(context, uri, write)
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } catch (e: IOException) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    fun toPlace(context: Context, uri: Uri, write: (OutputStream) -> Unit) {
        (context.contentResolver.openOutputStream(uri) ?: throw IOException("Can't write there")).use(write)
    }

    /** Several files at once, each written by [write] with its number. */
    fun share(context: Context, name: String, kind: Kind, count: Int, write: (Int, OutputStream) -> Unit): Intent {
        val folder = File(context.cacheDir, "share").apply { deleteRecursively(); mkdirs() }
        val uris = ArrayList<Uri>()
        for (i in 0 until count) {
            val file = File(folder, fileName("$name ${i + 1}", kind))
            file.outputStream().use { write(i, it) }
            uris += FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        }
        val send = Intent(Intent.ACTION_SEND_MULTIPLE).setType(kind.type).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        return Intent.createChooser(send, null)
    }

    /** The copy is only for sharing; the next one replaces it. */
    fun share(context: Context, name: String, kind: Kind, write: (OutputStream) -> Unit): Intent {
        val folder = File(context.cacheDir, "share").apply { deleteRecursively(); mkdirs() }
        val file = File(folder, fileName(name, kind))
        file.outputStream().use(write)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).setType(kind.type).putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_TITLE, file.name).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        return Intent.createChooser(send, null)
    }
}
