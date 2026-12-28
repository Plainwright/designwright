package app.plainwright.design.ui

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.plainwright.design.R
import app.plainwright.design.model.Design
import app.plainwright.design.model.Format
import app.plainwright.design.model.Purpose
import app.plainwright.design.model.SIDES
import app.plainwright.design.model.TEMPLATES
import app.plainwright.design.model.Template
import kotlinx.coroutines.launch

private val NAMES = mapOf(
    Format.SQUARE to R.string.square, Format.PORTRAIT to R.string.portrait, Format.STORY to R.string.story, Format.A4 to R.string.poster,
    Format.FLYER to R.string.flyer, Format.CARD to R.string.card, Format.BUSINESS to R.string.business_card, Format.A4_WIDE to R.string.certificate,
    Format.SLIDE to R.string.slide, Format.LOGO to R.string.logo, Format.WALLPAPER to R.string.wallpaper,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(model: DesignViewModel, bar: SnackbarHostState, onAbout: () -> Unit) {
    val designs by model.shelved.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var deleting by remember { mutableStateOf<Design?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.ExtraBold) },
                actions = { TextButton(onClick = onAbout) { Text(stringResource(R.string.about)) } },
            )
        },
        bottomBar = {
            // In DesignWright's own violet; the theme's second colour is for other things.
            val colours = NavigationBarItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.primary, selectedIconColor = MaterialTheme.colorScheme.onPrimary, selectedTextColor = MaterialTheme.colorScheme.onSurface,
            )
            NavigationBar {
                NavigationBarItem(tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.AddBox, null) }, label = { Text(stringResource(R.string.create)) }, colors = colours)
                NavigationBarItem(tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.Folder, null) }, label = { Text(stringResource(R.string.your_designs)) }, colors = colours)
                NavigationBarItem(tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.Palette, null) }, label = { Text(stringResource(R.string.your_brand)) }, colors = colours)
            }
        },
        snackbarHost = { SnackbarHost(bar) },
    ) { padding ->
        if (tab == 2) BrandScreen(model, Modifier.padding(padding))
        else if (tab == 1) LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp), modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (designs?.isEmpty() == true) item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.no_designs), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge) }
            items(designs.orEmpty(), key = Design::id) { design ->
                val copy = stringResource(R.string.copy_of, design.name)
                Card(design, model, onOpen = { model.open(design) }, onCopy = { model.duplicate(design, copy) }, onDelete = { deleting = design })
            }
        } else Create(model, Modifier.padding(padding))
    }
    deleting?.let { design ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_title, design.name)) },
            text = { Text(stringResource(R.string.delete_body)) },
            confirmButton = { TextButton(onClick = { model.delete(design); deleting = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun Title(text: String) = Text(text, Modifier.padding(bottom = 10.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

/** Where a design starts: with an empty page, a photo or a template. */
@Composable
private fun Create(model: DesignViewModel, modifier: Modifier = Modifier) {
    var purpose by rememberSaveable { mutableStateOf<Purpose?>(null) }
    var sizing by rememberSaveable { mutableStateOf(false) }
    val untitled = stringResource(R.string.design)
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { model.createFrom(it, untitled) } }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(150.dp), modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 16.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalItemSpacing = 12.dp,
    ) {
        item(span = StaggeredGridItemSpan.FullLine) {
            Column {
                Title(stringResource(R.string.new_design))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { Start(Icons.Default.AddPhotoAlternate, stringResource(R.string.from_photo)) { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } }
                    items(NAMES.keys.toList()) { format ->
                        val name = stringResource(NAMES.getValue(format))
                        NewCard(format, name) { model.create(format, name) }
                    }
                    item { Start(Icons.Default.AspectRatio, stringResource(R.string.own_size)) { sizing = true } }
                }
            }
        }
        item(span = StaggeredGridItemSpan.FullLine) {
            Column(Modifier.padding(top = 8.dp)) {
                Title(stringResource(R.string.templates))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(purpose == null, onClick = { purpose = null }, label = { Text(stringResource(R.string.all)) })
                    Purpose.entries.forEach { p -> FilterChip(purpose == p, onClick = { purpose = p }, label = { Text(stringResource(p.title)) }) }
                }
            }
        }
        items(TEMPLATES.filter { purpose == null || it.purpose == purpose }, key = Template::id) { template ->
            val name = stringResource(template.title)
            val picture by produceState<ImageBitmap?>(null, template.id) { value = model.sample(template)?.asImageBitmap() }
            Column(Modifier.clip(MaterialTheme.shapes.medium).clickable { model.create(template, name) }) {
                Box(Modifier.fillMaxWidth().aspectRatio(template.format.width.toFloat() / template.format.height).background(if (template.background == 0) Color.White else Color(template.background)).border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))) {
                    picture?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                }
                Text(name, Modifier.padding(vertical = 6.dp, horizontal = 2.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
    if (sizing) SizeDialog(onClose = { sizing = false }) { w, h -> sizing = false; model.create(Format.CUSTOM, untitled, w, h) }
}

@Composable
private fun SizeDialog(onClose: () -> Unit, onDone: (Int, Int) -> Unit) {
    var width by rememberSaveable { mutableStateOf("1200") }
    var height by rememberSaveable { mutableStateOf("800") }
    val w = width.toIntOrNull()?.takeIf { it in SIDES }
    val h = height.toIntOrNull()?.takeIf { it in SIDES }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.own_size)) },
        text = {
            Column {
                Text(stringResource(R.string.size_note, SIDES.first, SIDES.last), Modifier.padding(bottom = 12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val digits = KeyboardOptions(keyboardType = KeyboardType.Number)
                    OutlinedTextField(width, onValueChange = { width = it.filter(Char::isDigit).take(4) }, Modifier.weight(1f), label = { Text(stringResource(R.string.width)) }, isError = w == null, singleLine = true, keyboardOptions = digits)
                    OutlinedTextField(height, onValueChange = { height = it.filter(Char::isDigit).take(4) }, Modifier.weight(1f), label = { Text(stringResource(R.string.height)) }, isError = h == null, singleLine = true, keyboardOptions = digits)
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (w != null && h != null) onDone(w, h) }, enabled = w != null && h != null) { Text(stringResource(R.string.create)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    )
}

/** A way to start that isn't a page size. */
@Composable
private fun Start(icon: ImageVector, name: String, onClick: () -> Unit) {
    Column(Modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onClick).padding(4.dp).width(104.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(96.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(76.dp).background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.large), contentAlignment = Alignment.Center) { Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimary) }
        }
        Text(name, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A small empty page of the right shape. */
@Composable
private fun NewCard(format: Format, name: String, onClick: () -> Unit) {
    Column(Modifier.clip(MaterialTheme.shapes.medium).clickable(onClickLabel = stringResource(R.string.new_design), onClick = onClick).padding(4.dp).width(104.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(96.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val shape = format.width.toFloat() / format.height
            Box(
                Modifier.then(if (shape < 1) Modifier.height(92.dp) else Modifier.width(92.dp)).aspectRatio(shape, matchHeightConstraintsFirst = shape < 1)
                    .background(MaterialTheme.colorScheme.surfaceContainer).border(2.dp, MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) { Text("+", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface) }
        }
        Text(name, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Card(design: Design, model: DesignViewModel, onOpen: () -> Unit, onCopy: () -> Unit, onDelete: () -> Unit) {
    val picture by produceState<ImageBitmap?>(null, design.id, design.changedAt) { value = model.thumbnail(design)?.asImageBitmap() }
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainer).clickable(onClick = onOpen)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(12.dp), contentAlignment = Alignment.Center) {
            picture?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(design.name, Modifier.weight(1f).padding(start = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, stringResource(R.string.more_for, design.name)) }
                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.duplicate)) }, onClick = { menu = false; onCopy() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.delete)) }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}
