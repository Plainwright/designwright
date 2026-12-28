package app.plainwright.design.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.plainwright.design.R
import app.plainwright.design.data.Drawer
import app.plainwright.design.data.Exports
import app.plainwright.design.data.Kind
import app.plainwright.design.data.Shelf
import app.plainwright.design.draw.Fonts
import app.plainwright.design.draw.Painter
import app.plainwright.design.model.Brand
import app.plainwright.design.model.Design
import app.plainwright.design.model.Drawn
import app.plainwright.design.model.Figure
import app.plainwright.design.model.Format
import app.plainwright.design.model.History
import app.plainwright.design.model.Item
import app.plainwright.design.model.Kind as What
import app.plainwright.design.model.SIDES
import app.plainwright.design.model.Template
import app.plainwright.design.model.drawnOn
import app.plainwright.design.model.scale
import java.io.IOException
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The open design, what is picked on it, and whether something is being written. */
data class DesignState(val designs: History<Design>, val picked: Int? = null, val working: Boolean = false, private val at: Int = 0) {
    /** All of it. */
    val whole: Design get() = designs.now

    /** Which page is out; an undo may have taken the last ones away. */
    val page: Int get() = at.coerceIn(0, whole.pages - 1)

    /** The page that is out. */
    val design: Design get() = whole.page(page)
    val item: Item? get() = design.item(picked)
}

sealed interface Event {
    data class Message(val text: Int, val picture: Uri? = null) : Event
    data class Share(val intent: Intent) : Event
}

class DesignViewModel(private val app: Application, private val handle: SavedStateHandle) : AndroidViewModel(app) {
    private val shelf = Shelf(app)
    private val flow = MutableStateFlow<DesignState?>(null)
    val state: StateFlow<DesignState?> = flow
    private val list = MutableStateFlow<List<Design>?>(null)

    /** All designs; null until they were read. */
    val shelved: StateFlow<List<Design>?> = list
    private val channel = Channel<Event>(Channel.BUFFERED)
    val events = channel.receiveAsFlow()
    private val writing = Mutex()
    private val shelving = Mutex()
    private val drawer = Drawer(app)
    private val brands = MutableStateFlow(Brand())
    val brand: StateFlow<Brand> = brands

    /** Each design as it was last read or written. */
    private val onShelf = ConcurrentHashMap<String, Design>()

    /** Photos at the size of the screen, by design and file name. */
    private val photos = object : LruCache<String, Bitmap>(96 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    init {
        Fonts.from(app)
        viewModelScope.launch { shelving.withLock { brands.value = withContext(Dispatchers.IO) { drawer.read() } } }
        viewModelScope.launch {
            // Android may have closed the app in the background; the design comes back.
            handle.get<String>(OPEN)?.let { id -> withContext(Dispatchers.IO) { shelf.read(id) }?.let(::open) }
            refresh()
        }
    }

    private suspend fun refresh() {
        list.value = withContext(Dispatchers.IO) { shelf.all() }
    }

    private fun free(label: String): String {
        val taken = list.value.orEmpty().map(Design::name).toSet()
        return generateSequence(1) { it + 1 }.map { if (it == 1) label else "$label $it" }.first { it !in taken }
    }

    /** An empty page. [width] and [height] are only for a size of someone's own. */
    fun create(format: Format, label: String, width: Int = 0, height: Int = 0) = show(Design(UUID.randomUUID().toString(), free(label), format, wide = width, high = height))

    fun create(template: Template, label: String) = show(template.design(UUID.randomUUID().toString(), free(label), Painter::fitted))

    /** A page of the shape of a photo, with the photo on it. A design that was open is put away first. */
    fun createFrom(uri: Uri, label: String) {
        if (flow.value != null) close()
        viewModelScope.launch {
            val id = UUID.randomUUID().toString()
            val kept = attempt { shelf.keep(id, uri) } ?: return@launch channel.send(Event.Message(R.string.cant_open))
            val (name, shape) = kept
            // Known names first, so that two designs don't share one.
            list.filterNotNull().first()
            val width = if (shape >= 1) LONG else (LONG * shape).roundToInt().coerceAtLeast(SIDES.first)
            val height = if (shape >= 1) (LONG / shape).roundToInt().coerceAtLeast(SIDES.first) else LONG
            show(Design(id, free(label), Format.CUSTOM, items = listOf(Item(1, What.PHOTO, width / 2f, height / 2f, width.toFloat(), height.toFloat(), photo = name)), wide = width, high = height))
            store()
        }
    }

    /** Reads a font file in, and gives its letters to [item]. */
    fun addFont(uri: Uri, item: Item) {
        viewModelScope.launch {
            val shown = withContext(Dispatchers.IO) { runCatching { app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull() }
            val name = attempt { Fonts.add(app, uri, shown ?: "Font.ttf") }
            if (name == null) channel.send(Event.Message(R.string.not_a_font))
            else flow.value?.design?.item(item.id)?.let { set(it.copy(font = name)) }
        }
    }

    fun open(design: Design) {
        onShelf[design.id] = design
        show(design)
    }

    private fun show(design: Design) {
        handle[OPEN] = design.id
        flow.value = DesignState(History(design))
    }

    fun close() {
        val now = flow.value ?: return
        val design = now.whole
        handle.remove<String>(OPEN)
        flow.value = null
        viewModelScope.launch {
            // A new page that was left empty isn't kept, and neither is a template someone only looked at.
            val new = list.value.orEmpty().none { it.id == design.id }
            val nothing = new && (design.pages == 1 && design.items.isEmpty() && design.background == -1 || onShelf[design.id] == null && !now.designs.canUndo)
            if (nothing) withContext(Dispatchers.IO) { writing.withLock { shelf.delete(design.id) } }
            else {
                save(design)
                withContext(Dispatchers.IO) { shelf.tidy(design) }
            }
            refresh()
        }
    }

    fun delete(design: Design) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { writing.withLock { shelf.delete(design.id) } }
            refresh()
        }
    }

    fun duplicate(design: Design, name: String) {
        viewModelScope.launch {
            if (attempt { shelf.copy(design, UUID.randomUUID().toString(), name) } == null) channel.send(Event.Message(R.string.cant_save))
            refresh()
        }
    }

    fun rename(name: String) = name.trim().take(60).let { if (it.isNotEmpty()) change { d -> d.copy(name = it) } }

    fun pick(id: Int?) = flow.update { it?.copy(picked = id) }

    /** One finished change. It is written at once, so nothing is lost when the app is closed. */
    fun change(edit: (Design) -> Design) {
        flow.update { it?.copy(designs = it.designs.then(it.whole.withPage(it.page, edit(it.design)))) }
        store()
    }

    fun turnTo(page: Int) = flow.update { it?.copy(at = page, picked = null) }

    fun addPage(copy: Boolean) {
        val now = flow.value ?: return
        flow.update { it?.copy(designs = it.designs.then(it.whole.addPage(now.page, copy)), at = now.page + 1, picked = null) }
        store()
    }

    fun removePage() {
        flow.update { it?.copy(designs = it.designs.then(it.whole.removePage(it.page)), picked = null) }
        store()
    }

    fun movePage(by: Int) {
        flow.update { it?.copy(designs = it.designs.then(it.whole.movePage(it.page, it.page + by)), at = (it.page + by).coerceIn(0, it.whole.pages - 1), picked = null) }
        store()
    }

    fun changeBrand(edit: (Brand) -> Brand) {
        viewModelScope.launch {
            val done = attempt { shelving.withLock { edit(brands.value).also { drawer.write(it); brands.value = it } } }
            if (done == null) channel.send(Event.Message(R.string.cant_save))
        }
    }

    fun addLogo(uri: Uri) {
        viewModelScope.launch {
            val name = attempt { drawer.keep(uri) } ?: return@launch channel.send(Event.Message(R.string.cant_open))
            changeBrand { it.copy(logos = it.logos + name) }
        }
    }

    suspend fun logo(name: String): Bitmap? = withContext(Dispatchers.IO) { "brand/$name".let { key -> photos[key] ?: runCatching { drawer.picture(name, 300) }.getOrNull()?.also { photos.put(key, it) } } }

    /** Puts a logo on the page, as large as logos mostly are. */
    fun useLogo(name: String) = addPhoto(Uri.fromFile(drawer.logo(name)), share = 0.3f)

    /** One more line of a drawing: onto the one that is picked, if it fits there, or a new one. */
    fun addLine(line: Drawn, pen: Pen) {
        val now = flow.value ?: return
        var id = 0
        change { d -> d.drawnOn(now.picked, line, pen.colour, pen.solid).let { (design, new) -> id = new; design } }
        pick(id)
    }

    fun set(item: Item) = change { it.with(Painter.fitted(item)) }

    fun undo() { flow.update { it?.copy(designs = it.designs.undo()) }; store() }

    fun redo() { flow.update { it?.copy(designs = it.designs.redo()) }; store() }

    fun addText(text: String) {
        val d = flow.value?.design ?: return
        val size = d.width / 11f
        add(Painter.snug(Item(d.nextId(), What.TEXT, d.width / 2f, d.height / 2f, 1f, 1f, text = text, size = size, bold = true), d.width * 0.86f))
    }

    fun addShape(figure: Figure, colour: Int) {
        val d = flow.value?.design ?: return
        val side = min(d.width, d.height) * 0.4f
        val height = if (figure == Figure.LINE) side * 0.03f else side
        add(Item(d.nextId(), What.SHAPE, d.width / 2f, d.height / 2f, side, height, colour = colour, figure = figure))
    }

    /** Puts a photo on the page, or into [place], which keeps its size and shape. */
    fun addPhoto(uri: Uri, place: Item? = null, share: Float = 0.7f) {
        val d = flow.value?.design ?: return
        viewModelScope.launch {
            val kept = attempt { shelf.keep(d.id, uri) }
            val now = flow.value?.design
            if (kept == null) channel.send(Event.Message(R.string.cant_open))
            else if (now?.id == d.id) {
                val (name, shape) = kept
                val old = now.item(place?.id)
                if (old != null) return@launch set(old.copy(photo = name))
                val fit = min(d.width * share, d.height * share * shape)
                add(Item(now.nextId(), What.PHOTO, d.width / 2f, d.height / 2f, fit, fit / shape, photo = name))
            }
        }
    }

    private fun add(item: Item) {
        change { it.with(item) }
        pick(item.id)
    }

    fun duplicateItem(item: Item) {
        val d = flow.value?.design ?: return
        val step = d.width * 0.04f
        add(item.copy(id = d.nextId(), x = item.x + step, y = item.y + step))
    }

    fun remove(item: Item) {
        change { it.without(item.id) }
        pick(null)
    }

    /** A photo of a design for the screen, read once and then remembered; null when its file is gone. */
    fun photo(design: String, name: String, side: Int = SCREEN): Bitmap? = "$design/$name/$side".let { key ->
        photos[key] ?: runCatching { shelf.photo(design, name, side) }.getOrNull()?.also { photos.put(key, it) }
    }

    /** A template, small. */
    suspend fun sample(template: Template): Bitmap? = withContext(Dispatchers.IO) {
        val key = "template/${template.id}"
        photos[key] ?: runCatching {
            val design = template.design("", "", Painter::fitted)
            Painter.picture(design, SAMPLE.toFloat() / maxOf(design.width, design.height)) { null }
        }.getOrNull()?.also { photos.put(key, it) }
    }

    /** The small picture on the home screen. */
    suspend fun thumbnail(design: Design): Bitmap? = withContext(Dispatchers.IO) {
        val key = "${design.id}@${design.changedAt}"
        photos[key] ?: runCatching {
            Painter.picture(design, THUMBNAIL.toFloat() / maxOf(design.width, design.height)) { photo(design.id, it, THUMBNAIL) }
        }.getOrNull()?.also { photos.put(key, it) }
    }

    /** The pages a picture is made of each: the one that is out, or all of them. */
    private fun DesignState.pictures(export: Export): List<Design> = if (export.all) (0 until whole.pages).map(whole::page) else listOf(design)

    fun toGallery(export: Export) = export { now ->
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) throw IOException("Needs a place")
        val pages = now.pictures(export)
        val uris = pages.mapIndexed { i, page -> Exports.toGallery(app, if (pages.size > 1) "${now.whole.name} ${i + 1}" else now.whole.name, export.kind) { write(page, export, it) } }
        Event.Message(R.string.saved_gallery, uris.first())
    }

    /** A PDF always holds every page; a picture is of the one that is out. */
    fun toPlace(export: Export, uri: Uri) = export { now ->
        Exports.toPlace(app, uri) { write(if (export.kind == Kind.PDF) now.whole else now.design, export, it) }
        Event.Message(R.string.saved)
    }

    fun share(export: Export) = export { now ->
        val pages = if (export.kind == Kind.PDF) listOf(now.whole) else now.pictures(export)
        Event.Share(
            if (pages.size == 1) Exports.share(app, now.whole.name, export.kind) { write(pages[0], export, it) }
            else Exports.share(app, now.whole.name, export.kind, pages.size) { i, to -> write(pages[i], export, to) },
        )
    }

    private fun export(make: (DesignState) -> Event) {
        val now = flow.value ?: return
        if (now.working) return
        flow.update { it?.copy(working = true) }
        viewModelScope.launch {
            val event = attempt { make(now) }
            flow.update { it?.copy(working = false) }
            channel.send(event ?: Event.Message(R.string.cant_save))
        }
    }

    private fun write(whole: Design, export: Export, to: OutputStream) {
        val kind = export.kind
        // Places still waiting for a photo are only for the screen.
        fun List<Item>.ready() = filterNot { it.kind == What.PHOTO && it.photo.isEmpty() }
        val design = whole.copy(items = whole.items.ready(), rest = whole.rest.map { it.copy(items = it.items.ready()) })
        // Read again at their best for this, and let go of straight after.
        val sharp = HashMap<String, Bitmap?>()
        val photo = { name: String -> sharp.getOrPut(name) { runCatching { shelf.photo(design.id, name, SHARP) }.getOrNull() } }
        if (kind == Kind.PDF) return Painter.pdf(design, to, photo)
        // A JPG has no see-through parts: they come out white, as on paper.
        val page = when {
            kind == Kind.JPG && design.background ushr 24 != 255 -> design.copy(background = -1)
            export.clear -> design.copy(background = 0)
            else -> design
        }
        val picture = Painter.picture(page, design.scale(export.large), photo)
        val done = picture.compress(if (kind == Kind.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 95, to)
        picture.recycle()
        if (!done) throw IOException("Couldn't write the picture")
    }

    private fun store() {
        val design = flow.value?.whole ?: return
        viewModelScope.launch { save(design) }
    }

    /** In order, one at a time, and only when something changed since the last time. */
    private suspend fun save(design: Design) {
        val done = attempt {
            writing.withLock {
                if (onShelf[design.id]?.copy(changedAt = 0) != design.copy(changedAt = 0)) {
                    val new = design.copy(changedAt = System.currentTimeMillis())
                    shelf.write(new)
                    onShelf[design.id] = new
                }
            }
        }
        if (done == null) channel.send(Event.Message(R.string.cant_save))
    }

    private suspend fun <T> attempt(block: suspend () -> T): T? = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private companion object {
        const val OPEN = "open"
        const val SCREEN = 1600
        const val SHARP = 4096
        const val THUMBNAIL = 480
        const val SAMPLE = 420

        /** The longer side of a page made from a photo. */
        const val LONG = 2000
    }
}
