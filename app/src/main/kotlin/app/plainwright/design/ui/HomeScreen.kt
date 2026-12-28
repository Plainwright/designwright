package app.plainwright.design.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.plainwright.design.R
import app.plainwright.design.model.Design
import app.plainwright.design.model.Format

private val NAMES = mapOf(
    Format.SQUARE to R.string.square, Format.PORTRAIT to R.string.portrait, Format.STORY to R.string.story, Format.A4 to R.string.poster,
    Format.A4_WIDE to R.string.certificate, Format.CARD to R.string.card, Format.SLIDE to R.string.slide,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(model: DesignViewModel, bar: SnackbarHostState, onAbout: () -> Unit) {
    val designs by model.shelved.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<Design?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.ExtraBold) },
                actions = { TextButton(onClick = onAbout) { Text(stringResource(R.string.about)) } },
            )
        },
        snackbarHost = { SnackbarHost(bar) },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp), modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Title(stringResource(R.string.new_design))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(Format.entries) { format ->
                            val name = stringResource(NAMES.getValue(format))
                            NewCard(format, name) { model.create(format, name) }
                        }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 8.dp)) {
                    Title(stringResource(R.string.your_designs))
                    if (designs?.isEmpty() == true) Text(stringResource(R.string.no_designs), style = MaterialTheme.typography.bodyLarge)
                }
            }
            items(designs.orEmpty(), key = Design::id) { design ->
                val copy = stringResource(R.string.copy_of, design.name)
                Card(design, model, onOpen = { model.open(design) }, onCopy = { model.duplicate(design, copy) }, onDelete = { deleting = design })
            }
        }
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
