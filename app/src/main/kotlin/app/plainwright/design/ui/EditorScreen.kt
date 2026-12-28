package app.plainwright.design.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PhotoFilter
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.plainwright.design.R
import app.plainwright.design.data.Exports
import app.plainwright.design.data.Kind as File
import app.plainwright.design.draw.Fonts
import app.plainwright.design.draw.Painter
import app.plainwright.design.model.Design
import app.plainwright.design.model.Face
import app.plainwright.design.model.Figure
import app.plainwright.design.model.Item
import app.plainwright.design.model.Kind
import app.plainwright.design.model.Large
import app.plainwright.design.model.Look
import app.plainwright.design.model.MOST_PAGES
import app.plainwright.design.model.Mood
import app.plainwright.design.model.Side
import app.plainwright.design.model.Style
import app.plainwright.design.model.hex
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** What the row above the tools is showing. */
private enum class Panel { SHAPES, COLOUR, FACES, BACKGROUND, FRAME, LOGOS, STYLES, EFFECTS, LETTERS, PHOTO, DRAW }

/** What the colour picker is open for. */
private enum class Picking { ITEM, ITEM_SECOND, GROUND, GROUND_SECOND, EDGE, BEHIND, PEN }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(state: DesignState, model: DesignViewModel, bar: SnackbarHostState) {
    val design = state.design
    val item = state.item
    val brand by model.brand.collectAsStateWithLifecycle()
    var picking by rememberSaveable(design.id) { mutableStateOf<Picking?>(null) }
    // While a slider moves, the thing as it is becoming; it counts as one change when the slider is let go.
    var sliding by remember(design.id) { mutableStateOf<Item?>(null) }
    var penColour by rememberSaveable { mutableIntStateOf(Item.INK) }
    var penThick by rememberSaveable { mutableFloatStateOf(0.012f) }
    var marker by rememberSaveable { mutableStateOf(false) }
    var styling by rememberSaveable(design.id) { mutableStateOf(false) }
    var panel by rememberSaveable(design.id) { mutableStateOf<Panel?>(null) }
    // The text being written: 0 for a new one, else the id of the one being changed.
    var writing by rememberSaveable(design.id) { mutableStateOf<Int?>(null) }
    var renaming by rememberSaveable(design.id) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    // A panel that belongs to a picked thing goes with it.
    LaunchedEffect(state.picked) { if (panel != Panel.DRAW) panel = null }
    BackHandler {
        when {
            panel != null -> panel = null
            item != null -> model.pick(null)
            else -> model.close()
        }
    }
    var layers by rememberSaveable(design.id) { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { model.addPhoto(it) } }
    // The place in the page that a photo is being picked for.
    var place by rememberSaveable(design.id) { mutableStateOf<Int?>(null) }
    val replace = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { model.addPhoto(it, design.item(place)) } }
    val fill = { i: Item -> place = i.id; replace.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val font = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { u -> item?.let { model.addFont(u, it) } } }
    // What is being saved while someone picks a place for it.
    var large by rememberSaveable(design.id) { mutableStateOf(Large.NORMAL) }
    var clear by rememberSaveable(design.id) { mutableStateOf(false) }
    val png = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(File.PNG.type)) { uri -> uri?.let { model.toPlace(Export(File.PNG, large, clear), it) } }
    val jpg = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(File.JPG.type)) { uri -> uri?.let { model.toPlace(Export(File.JPG, large, false), it) } }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(File.PDF.type)) { uri -> uri?.let { model.toPlace(Export(File.PDF, large, false), it) } }
    val gallery = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val change = stringResource(R.string.rename)
                    Text(
                        design.name, Modifier.clickable(onClickLabel = change) { renaming = true }.padding(vertical = 12.dp),
                        style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = { IconButton(onClick = model::close) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                actions = {
                    IconButton(onClick = model::undo, enabled = state.designs.canUndo) { Icon(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.undo)) }
                    IconButton(onClick = model::redo, enabled = state.designs.canRedo) { Icon(Icons.AutoMirrored.Filled.Redo, stringResource(R.string.redo)) }
                    Button(onClick = { saving = true }, Modifier.padding(horizontal = 8.dp), enabled = !state.working) { Text(stringResource(R.string.export), fontWeight = FontWeight.Bold) }
                },
            )
        },
        snackbarHost = { SnackbarHost(bar) },
    ) { padding ->
        Split(
            Modifier.fillMaxSize().padding(padding),
            picture = {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
                    val pen = Pen(penColour, if (marker) 0.45f else 1f, if (marker) penThick * 2.5f else penThick).takeIf { panel == Panel.DRAW }
                    PageView(
                        sliding?.takeIf { it.id == state.picked }?.let(design::with) ?: design, if (pen == null) state.picked else null, stringResource(R.string.page_of, design.name, design.items.size), photo = { model.photo(design.id, it) },
                        onPick = model::pick, onChange = model::set, onEdit = { if (it.kind == Kind.PHOTO) fill(it) else writing = it.id },
                        pen = pen, onLine = { line -> pen?.let { model.addLine(line, it) } },
                    )
                    if (state.working) LinearProgressIndicator(Modifier.align(Alignment.TopCenter).fillMaxWidth())
                    if (item == null && panel != Panel.DRAW) Pages(state, model, Modifier.align(Alignment.BottomCenter))
                }
            },
            tools = { wide ->
                when (panel) {
                    Panel.SHAPES -> Strip {
                        Figure.entries.forEach { figure ->
                            FilterChip(false, onClick = { panel = null; model.addShape(figure, FIRST_SHAPE) }, label = { Text(stringResource(FIGURES.getValue(figure))) })
                        }
                    }
                    Panel.COLOUR -> item?.let { i -> Column {
                        Colours(i.colour, brand.colours, onOwn = { picking = Picking.ITEM }) { model.set(i.copy(colour = it)) }
                        Blend(i.colour, i.second, i.turn, brand.colours, onOwn = { picking = Picking.ITEM_SECOND }, onTurn = { model.set(i.copy(turn = it)) }) { model.set(i.copy(second = it)) }
                    } }
                    Panel.DRAW -> Column {
                        Strip {
                            FilterChip(!marker, onClick = { marker = false }, label = { Text(stringResource(R.string.pen)) })
                            FilterChip(marker, onClick = { marker = true }, label = { Text(stringResource(R.string.marker)) })
                            TextButton(onClick = { panel = null; model.pick(null) }) { Text(stringResource(R.string.done), fontWeight = FontWeight.Bold) }
                        }
                        Slide(stringResource(R.string.thickness), penThick, 0.003f..0.05f, onDone = {}) { penThick = it }
                        Colours(penColour, brand.colours, onOwn = { picking = Picking.PEN }) { penColour = it }
                    }
                    Panel.EFFECTS -> item?.let { i ->
                        val now = sliding ?: i
                        val slide = { next: Item -> sliding = Painter.fitted(next) }
                        val done = { sliding?.let(model::set); sliding = null }
                        Column(Modifier.heightIn(max = 230.dp).verticalScroll(rememberScrollState()).padding(top = 8.dp)) {
                            Slide(stringResource(R.string.see_through), 1 - now.solid, 0f..0.95f, done) { slide(now.copy(solid = 1 - it)) }
                            Slide(stringResource(R.string.shadow), now.shadow, 0f..1f, done) { slide(now.copy(shadow = it)) }
                            Slide(stringResource(R.string.outline), now.outline, 0f..1f, done) { slide(now.copy(outline = it)) }
                            if (now.outline > 0f) Colours(i.edge, brand.colours, onOwn = { picking = Picking.EDGE }) { model.set(i.copy(edge = it)) }
                        }
                    }
                    Panel.LETTERS -> item?.let { i ->
                        val now = sliding ?: i
                        val done = { sliding?.let(model::set); sliding = null }
                        Column(Modifier.heightIn(max = 230.dp).verticalScroll(rememberScrollState()).padding(top = 8.dp)) {
                            Slide(stringResource(R.string.bend), now.bend, -1f..1f, done) { by ->
                                // Straight again near the middle, as wide as its words.
                                val straight = kotlin.math.abs(by) < 0.04f
                                sliding = if (straight) Painter.snug(now.copy(bend = 0f), design.width * 0.86f) else Painter.fitted(now.copy(bend = by))
                            }
                            Slide(stringResource(R.string.letter_space), now.spacing, -0.08f..0.6f, done) { sliding = Painter.fitted(now.copy(spacing = if (kotlin.math.abs(it) < 0.015f) 0f else it)) }
                            // A bent line is only one, but the slider stays, or the page would jump while a finger is on the other one.
                            Slide(stringResource(R.string.line_space), now.leading, 0.7f..2f, done, enabled = now.bend == 0f) { sliding = Painter.fitted(now.copy(leading = it)) }
                            Text(stringResource(R.string.behind), Modifier.padding(start = 20.dp, top = 4.dp), style = MaterialTheme.typography.bodyMedium)
                            Colours(i.behind, brand.colours, clear = true, onOwn = { picking = Picking.BEHIND }) { model.set(i.copy(behind = it)) }
                        }
                    }
                    Panel.PHOTO -> item?.let { i ->
                        val now = sliding ?: i
                        val look = now.look
                        val done = { sliding?.let(model::set); sliding = null }
                        val slide = { next: Look -> sliding = now.copy(look = next) }
                        Column(Modifier.heightIn(max = 230.dp).verticalScroll(rememberScrollState())) {
                            Strip {
                                FilterChip(look.flip, onClick = { model.set(i.copy(look = i.look.copy(flip = !i.look.flip))) }, label = { Text(stringResource(R.string.mirror)) })
                                Mood.entries.forEach { mood -> FilterChip(look.mood == mood, onClick = { model.set(i.copy(look = i.look.copy(mood = mood))) }, label = { Text(stringResource(MOODS.getValue(mood))) }) }
                            }
                            Slide(stringResource(R.string.light), look.light, -1f..1f, done) { slide(look.copy(light = it)) }
                            Slide(stringResource(R.string.contrast), look.contrast, -1f..1f, done) { slide(look.copy(contrast = it)) }
                            Slide(stringResource(R.string.colour), look.colour, -1f..1f, done) { slide(look.copy(colour = it)) }
                            Slide(stringResource(R.string.closer), look.zoom, 1f..4f, done) { slide(look.copy(zoom = it)) }
                            Slide(stringResource(R.string.sideways), look.across, -1f..1f, done) { slide(look.copy(across = it)) }
                            Slide(stringResource(R.string.up_down), look.down, -1f..1f, done) { slide(look.copy(down = it)) }
                        }
                    }
                    Panel.BACKGROUND -> Column {
                        Colours(design.background, brand.colours, clear = true, onOwn = { picking = Picking.GROUND }) { colour -> model.change { it.copy(background = colour, second = if (colour == 0) 0 else it.second) } }
                        if (design.background != 0) Blend(design.background, design.second, design.turn, brand.colours, onOwn = { picking = Picking.GROUND_SECOND }, onTurn = { t -> model.change { it.copy(turn = t) } }) { colour -> model.change { it.copy(second = colour) } }
                    }
                    Panel.LOGOS -> Strip {
                        brand.logos.forEach { name ->
                            val picture by produceState<ImageBitmap?>(null, name) { value = model.logo(name)?.asImageBitmap() }
                            val spoken = stringResource(R.string.logo)
                            Box(Modifier.size(56.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)).clickable { panel = null; model.useLogo(name) }.semantics { contentDescription = spoken }.padding(6.dp)) {
                                picture?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                            }
                        }
                    }
                    Panel.STYLES -> item?.let { i ->
                        Strip {
                            FilterChip(false, onClick = { styling = true }, label = { Text(stringResource(R.string.save_style)) })
                            brand.styles.forEach { s -> FilterChip(false, onClick = { model.set(s.on(i, design.width)) }, label = { Text(s.name, fontFamily = remember(s) { FontFamily(Fonts.get(s.font) ?: Painter.typeface(s.face)) }) }) }
                        }
                    }
                    Panel.FACES -> item?.let { i ->
                        val own = remember(i.font) { Fonts.all() }
                        Strip {
                            FilterChip(false, onClick = { font.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "application/vnd.ms-opentype", "application/octet-stream")) }, label = { Text(stringResource(R.string.add_font)) })
                            own.forEach { name -> FilterChip(i.font == name, onClick = { model.set(i.copy(font = name)) }, label = { Text(Fonts.title(name), fontFamily = remember(name) { Fonts.get(name)?.let { FontFamily(it) } }) }) }
                            Face.entries.forEach { face -> FilterChip(i.font.isEmpty() && i.face == face, onClick = { model.set(i.copy(face = face, font = "")) }, label = { Text(stringResource(FACES.getValue(face)), fontFamily = remember(face) { FontFamily(Painter.typeface(face)) }) }) }
                        }
                    }
                    Panel.FRAME -> item?.let { i ->
                        Strip { (Figure.entries - Figure.LINE).forEach { f -> FilterChip(i.figure == f, onClick = { model.set(i.copy(figure = f)) }, label = { Text(stringResource(FIGURES.getValue(f))) }) } }
                    }
                    null -> {}
                }
                HorizontalDivider()
                val buttons = @Composable {
                    val toggle = { p: Panel -> panel = if (panel == p) null else p }
                    if (item == null || panel == Panel.DRAW) {
                        Tool(Icons.Default.TextFields, R.string.text) { writing = 0 }
                        Tool(Icons.Default.Category, R.string.shape, on = panel == Panel.SHAPES) { toggle(Panel.SHAPES) }
                        Tool(Icons.Default.AddPhotoAlternate, R.string.photo) { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        Tool(Icons.Default.Draw, R.string.draw, on = panel == Panel.DRAW) { model.pick(null); toggle(Panel.DRAW) }
                        if (brand.logos.isNotEmpty()) Tool(Icons.Default.Verified, R.string.logo, on = panel == Panel.LOGOS) { toggle(Panel.LOGOS) }
                        Tool(Icons.Default.FormatColorFill, R.string.background, on = panel == Panel.BACKGROUND) { toggle(Panel.BACKGROUND) }
                        Tool(Icons.Default.Layers, R.string.layers, enabled = design.items.isNotEmpty()) { layers = true }
                    } else {
                        if (item.kind == Kind.TEXT) {
                            Tool(Icons.Outlined.Edit, R.string.edit) { writing = item.id }
                            Tool(Icons.Default.TextFormat, R.string.letters, on = panel == Panel.FACES) { toggle(Panel.FACES) }
                            Tool(Icons.Default.Style, R.string.styles, on = panel == Panel.STYLES) { toggle(Panel.STYLES) }
                            Tool(Icons.Default.FormatLineSpacing, R.string.spacing, on = panel == Panel.LETTERS) { toggle(Panel.LETTERS) }
                        }
                        if (item.kind == Kind.PHOTO) {
                            Tool(Icons.Default.AddPhotoAlternate, R.string.replace) { fill(item) }
                            if (item.photo.isNotEmpty()) Tool(Icons.Default.PhotoFilter, R.string.adjust, on = panel == Panel.PHOTO) { toggle(Panel.PHOTO) }
                            Tool(Icons.Default.Category, R.string.shape, on = panel == Panel.FRAME) { toggle(Panel.FRAME) }
                        }
                        if (item.kind != Kind.PHOTO) Tool(Icons.Default.Palette, R.string.colour, on = panel == Panel.COLOUR) { toggle(Panel.COLOUR) }
                        Tool(Icons.Default.AutoAwesome, R.string.effects, on = panel == Panel.EFFECTS) { toggle(Panel.EFFECTS) }
                        if (item.kind == Kind.TEXT) {
                            Tool(Icons.Default.FormatBold, R.string.bold, on = item.bold) { model.set(item.copy(bold = !item.bold)) }
                            Tool(Icons.Default.FormatItalic, R.string.italic, on = item.italic) { model.set(item.copy(italic = !item.italic)) }
                            Tool(SIDES.getValue(item.side), R.string.align) { model.set(item.copy(side = Side.entries[(item.side.ordinal + 1) % Side.entries.size])) }
                        }
                        Tool(Icons.Default.ContentCopy, R.string.duplicate) { model.duplicateItem(item) }
                        Tool(Icons.Default.FlipToFront, R.string.forward, enabled = design.items.last().id != item.id) { model.change { it.moved(item.id, up = true) } }
                        Tool(Icons.Default.FlipToBack, R.string.backward, enabled = design.items.first().id != item.id) { model.change { it.moved(item.id, up = false) } }
                        Tool(Icons.Outlined.Delete, R.string.delete) { model.remove(item) }
                    }
                }
                if (wide) FlowRow(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(8.dp)) { buttons() }
                else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) { buttons() }
            },
        )
    }
    picking?.let { what ->
        val old = when (what) {
            Picking.ITEM -> item?.colour
            Picking.ITEM_SECOND -> item?.second
            Picking.GROUND -> design.background
            Picking.GROUND_SECOND -> design.second
            Picking.EDGE -> item?.edge
            Picking.BEHIND -> item?.behind
            Picking.PEN -> penColour
        }
        ColourPicker(old?.takeIf { it != 0 } ?: Item.INK, onClose = { picking = null }) { c ->
            picking = null
            // Kept, so that the same colour is there for the next thing.
            model.changeBrand { it.with(c) }
            when (what) {
                Picking.ITEM -> item?.let { model.set(it.copy(colour = c)) }
                Picking.ITEM_SECOND -> item?.let { model.set(it.copy(second = c)) }
                Picking.GROUND -> model.change { it.copy(background = c) }
                Picking.GROUND_SECOND -> model.change { it.copy(second = c) }
                Picking.EDGE -> item?.let { model.set(it.copy(edge = c)) }
                Picking.BEHIND -> item?.let { model.set(it.copy(behind = c)) }
                Picking.PEN -> penColour = c
            }
        }
    }
    if (styling && item != null) TextDialog(stringResource(R.string.save_style), "", lines = false, onClose = { styling = false }) { name ->
        styling = false
        if (name.isNotBlank()) model.changeBrand { it.with(Style.of(name.trim().take(24), item, design.width)) }
    }
    if (saving) ExportSheet(design, state.whole.pages, gallery, onClose = { saving = false }, onShare = { saving = false; model.share(it) }, onSave = { export ->
        saving = false
        large = export.large
        clear = export.clear
        val name = Exports.fileName(design.name, export.kind)
        when {
            export.kind == File.PDF -> pdf.launch(name)
            gallery -> model.toGallery(export)
            export.kind == File.PNG -> png.launch(name)
            else -> jpg.launch(name)
        }
    })
    if (layers) LayersSheet(design, state.picked, onPick = { model.pick(it); layers = false }, onMove = { id, up -> model.change { it.moved(id, up) } }, onLock = { i -> model.change { it.with(i.copy(locked = !i.locked)) } }, onClose = { layers = false })
    writing?.let { id ->
        val old = design.item(id)
        TextDialog(stringResource(if (old == null) R.string.new_text else R.string.edit_text), old?.text.orEmpty(), lines = true, onClose = { writing = null }) { text ->
            writing = null
            when {
                old == null -> if (text.isNotBlank()) model.addText(text)
                text.isBlank() -> model.remove(old)
                else -> model.set(old.copy(text = text))
            }
        }
    }
    if (renaming) TextDialog(stringResource(R.string.rename), design.name, lines = false, onClose = { renaming = false }) { renaming = false; model.rename(it) }
}

/** The picture over its tools, or beside them when the phone lies on its side. */
@Composable
private fun Split(modifier: Modifier, picture: @Composable () -> Unit, tools: @Composable ColumnScope.(wide: Boolean) -> Unit) = BoxWithConstraints(modifier) {
    if (maxWidth > maxHeight) Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight()) { picture() }
        Column(Modifier.width(minOf(400.dp, this@BoxWithConstraints.maxWidth * 0.48f)).fillMaxHeight()) { tools(true) }
    } else Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) { picture() }
        tools(false)
    }
}

/** Which page is out, the way to the others, and a menu to add, copy, move and delete them. */
@Composable
private fun Pages(state: DesignState, model: DesignViewModel, modifier: Modifier = Modifier) {
    var menu by remember { mutableStateOf(false) }
    val n = state.whole.pages
    Surface(modifier.padding(bottom = 6.dp), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), shadowElevation = 2.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (n > 1) IconButton(onClick = { model.turnTo(state.page - 1) }, enabled = state.page > 0) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.page_before)) }
            Box {
                TextButton(onClick = { menu = true }) { Text(if (n > 1) stringResource(R.string.page_number, state.page + 1, n) else stringResource(R.string.add_page), color = MaterialTheme.colorScheme.onSurface) }
                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                    val choice = @Composable { text: Int, on: Boolean, action: () -> Unit -> DropdownMenuItem(text = { Text(stringResource(text)) }, enabled = on, onClick = { menu = false; action() }) }
                    choice(R.string.new_page, n < MOST_PAGES) { model.addPage(copy = false) }
                    choice(R.string.copy_page, n < MOST_PAGES) { model.addPage(copy = true) }
                    if (n > 1) {
                        choice(R.string.page_earlier, state.page > 0) { model.movePage(-1) }
                        choice(R.string.page_later, state.page < n - 1) { model.movePage(1) }
                        choice(R.string.delete_page, true) { model.removePage() }
                    }
                }
            }
            if (n > 1) IconButton(onClick = { model.turnTo(state.page + 1) }, enabled = state.page < n - 1) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.page_after)) }
        }
    }
}

/** Everything on the page, the topmost first, for things that lie under others and are hard to reach with a finger. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LayersSheet(design: Design, picked: Int?, onPick: (Int) -> Unit, onMove: (Int, Boolean) -> Unit, onLock: (Item) -> Unit, onClose: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose) {
        LazyColumn(Modifier.navigationBarsPadding()) {
            item { Text(stringResource(R.string.layers), Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            items(design.items.asReversed(), key = Item::id) { item ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(item.id) }.background(if (item.id == picked) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent).padding(start = 24.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(when (item.kind) { Kind.TEXT -> Icons.Default.TextFields; Kind.SHAPE -> Icons.Default.Category; Kind.PHOTO -> Icons.Default.Photo; Kind.DRAWING -> Icons.Default.Draw }, null, tint = if (item.kind == Kind.PHOTO) MaterialTheme.colorScheme.onSurface else Color(item.colour).takeIf { item.kind == Kind.SHAPE } ?: MaterialTheme.colorScheme.onSurface)
                    val name = when (item.kind) {
                        Kind.TEXT -> item.text.replace('\n', ' ')
                        Kind.SHAPE -> stringResource(FIGURES.getValue(item.figure))
                        Kind.PHOTO -> stringResource(R.string.photo)
                        Kind.DRAWING -> stringResource(R.string.drawing)
                    }
                    Text(name, Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 14.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { onLock(item) }) { Icon(if (item.locked) Icons.Default.Lock else Icons.Outlined.LockOpen, stringResource(if (item.locked) R.string.unlock else R.string.lock)) }
                    IconButton(onClick = { onMove(item.id, true) }, enabled = design.items.last().id != item.id) { Icon(Icons.Default.KeyboardArrowUp, stringResource(R.string.forward)) }
                    IconButton(onClick = { onMove(item.id, false) }, enabled = design.items.first().id != item.id) { Icon(Icons.Default.KeyboardArrowDown, stringResource(R.string.backward)) }
                }
            }
        }
    }
}

@Composable
private fun Strip(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().height(64.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}

@Composable
private fun Colours(chosen: Int, own: List<Int>, clear: Boolean = false, onOwn: () -> Unit, onPick: (Int) -> Unit) = Strip {
    val none = stringResource(R.string.clear)
    if (clear) FilterChip(chosen == 0, onClick = { onPick(0) }, label = { Text(none) })
    FilterChip(false, onClick = onOwn, label = { Text(stringResource(R.string.own_colour)) })
    (own.map { it to null } + COLOURS.filter { it.first !in own }).forEach { (colour, name) ->
        val spoken = name?.let { stringResource(it) } ?: hex(colour)
        Box(
            Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.RadioButton) { onPick(colour) }.semantics { contentDescription = spoken; selected = colour == chosen }
                .border(if (colour == chosen) 3.dp else 0.dp, if (colour == chosen) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                .padding(6.dp).background(Color(colour), CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
        )
    }
}

/** A slider with its name in front, for one of the panels. */
@Composable
private fun Slide(name: String, value: Float, range: ClosedFloatingPointRange<Float>, onDone: () -> Unit, enabled: Boolean = true, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.width(96.dp), style = MaterialTheme.typography.bodyMedium)
        // A drag that starts at the side of the screen is for the slider, not for Back.
        Slider(value.coerceIn(range), onChange, Modifier.weight(1f).height(40.dp).systemGestureExclusion().semantics { contentDescription = name }, enabled = enabled, valueRange = range, onValueChangeFinished = onDone)
    }
}

/** A second colour for something that has [first], and which way the one goes over into the other. */
@Composable
private fun Blend(first: Int, second: Int, turn: Int, own: List<Int>, onOwn: () -> Unit, onTurn: (Int) -> Unit, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.second_colour), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        if (second != 0) {
            Box(Modifier.size(36.dp).clip(MaterialTheme.shapes.small).background(Brush.linearGradient(listOf(Color(first), Color(second)), Offset.Zero, when (turn) { 0 -> Offset(0f, Float.POSITIVE_INFINITY); 90 -> Offset(Float.POSITIVE_INFINITY, 0f); else -> Offset.Infinite })))
            TextButton(onClick = { onTurn(if (turn >= 90) 0 else turn + 45) }) { Text(stringResource(R.string.turn)) }
        }
    }
    Colours(second, own, clear = true, onOwn = onOwn, onPick = onPick)
}

@Composable
private fun Tool(icon: ImageVector, text: Int, on: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.semantics { selected = on }) {
        val tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = tint)
            Text(stringResource(text), color = tint, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun TextDialog(title: String, text: String, lines: Boolean, onClose: () -> Unit, onDone: (String) -> Unit) {
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value, onValueChange = { value = it }, Modifier.fillMaxWidth().focusRequester(focus), singleLine = !lines, maxLines = 6,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        },
        confirmButton = { TextButton(onClick = { onDone(value.text) }) { Text(stringResource(R.string.done)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    )
}

private const val FIRST_SHAPE = 0xFF7C3AED.toInt()

private val COLOURS = listOf(
    0xFFFFFFFF.toInt() to R.string.white, 0xFFF2EEE6.toInt() to R.string.cream, 0xFF9CA3AF.toInt() to R.string.grey, 0xFF374151.toInt() to R.string.dark_grey,
    Item.INK to R.string.black, 0xFFDC2626.toInt() to R.string.red, 0xFFEA580C.toInt() to R.string.orange, 0xFFF59E0B.toInt() to R.string.amber,
    0xFFFDE047.toInt() to R.string.yellow, 0xFF65A30D.toInt() to R.string.green, 0xFF166534.toInt() to R.string.dark_green, 0xFF0D9488.toInt() to R.string.teal,
    0xFF38BDF8.toInt() to R.string.light_blue, 0xFF2563EB.toInt() to R.string.blue, 0xFF1E3A8A.toInt() to R.string.dark_blue, FIRST_SHAPE to R.string.violet,
    0xFFC026D3.toInt() to R.string.purple, 0xFFDB2777.toInt() to R.string.pink, 0xFFFBCFE8.toInt() to R.string.light_pink, 0xFF92603A.toInt() to R.string.brown,
)

private val FIGURES = mapOf(
    Figure.RECTANGLE to R.string.rectangle, Figure.ROUNDED to R.string.rounded, Figure.OVAL to R.string.oval,
    Figure.TRIANGLE to R.string.triangle, Figure.STAR to R.string.star, Figure.LINE to R.string.line, Figure.HEART to R.string.heart, Figure.DIAMOND to R.string.diamond,
    Figure.HEXAGON to R.string.hexagon, Figure.PILL to R.string.pill, Figure.ARROW to R.string.arrow, Figure.BUBBLE to R.string.bubble, Figure.BURST to R.string.burst, Figure.CROSS to R.string.cross,
)

private val MOODS = mapOf(
    Mood.NONE to R.string.clear, Mood.VIVID to R.string.vivid, Mood.WARM to R.string.warm, Mood.COOL to R.string.cool,
    Mood.FADED to R.string.faded, Mood.SEPIA to R.string.sepia, Mood.MONO to R.string.mono_look,
)

private val FACES = mapOf(
    Face.SANS to R.string.sans, Face.SERIF to R.string.serif, Face.NARROW to R.string.narrow,
    Face.MONO to R.string.mono, Face.CASUAL to R.string.casual, Face.SCRIPT to R.string.script,
)

private val SIDES = mapOf(Side.LEFT to Icons.AutoMirrored.Filled.FormatAlignLeft, Side.MIDDLE to Icons.Default.FormatAlignCenter, Side.RIGHT to Icons.AutoMirrored.Filled.FormatAlignRight)
