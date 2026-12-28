package app.plainwright.design.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.plainwright.design.R
import app.plainwright.design.draw.Fonts
import app.plainwright.design.draw.Painter
import app.plainwright.design.model.hex
import kotlinx.coroutines.launch

/** What someone uses on everything they make. It shows up in the editor by itself. */
@Composable
fun BrandScreen(model: DesignViewModel, modifier: Modifier = Modifier) {
    val brand by model.brand.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Pair<Int, () -> Unit>?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(model::addLogo) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(stringResource(R.string.brand_note), style = MaterialTheme.typography.bodyLarge)
        Part(R.string.brand_colours) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                brand.colours.forEach { c ->
                    val spoken = stringResource(R.string.remove_colour, hex(c))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(64.dp).clip(MaterialTheme.shapes.medium).background(Color(c)).border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium).clickable(onClickLabel = spoken) { deleting = R.string.delete_colour to { model.changeBrand { it.copy(colours = it.colours - c) } } })
                        Text(hex(c), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Add(R.string.add_colour, 64.dp) { picking = true }
            }
        }
        Part(R.string.brand_logos) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                brand.logos.forEach { name ->
                    val picture by produceState<ImageBitmap?>(null, name) { value = model.logo(name)?.asImageBitmap() }
                    val spoken = stringResource(R.string.remove_logo)
                    // Half light and half dark behind it, so that a white logo shows as well as a black one.
                    Box(
                        Modifier.size(104.dp).clip(MaterialTheme.shapes.medium).background(Brush.horizontalGradient(0.5f to Color(0xFFF2EEE6), 0.5f to Color(0xFF6B655B))).clickable(onClickLabel = spoken) { deleting = R.string.delete_logo to { model.changeBrand { it.copy(logos = it.logos - name) } } },
                        contentAlignment = Alignment.Center,
                    ) { picture?.let { Image(it, stringResource(R.string.logo), Modifier.padding(10.dp).fillMaxSize(), contentScale = ContentScale.Fit) } }
                }
                Add(R.string.add_logo, 104.dp) { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            }
        }
        Part(R.string.brand_styles) {
            if (brand.styles.isEmpty()) Text(stringResource(R.string.styles_note), style = MaterialTheme.typography.bodyMedium)
            brand.styles.forEach { s ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        s.name, Modifier.weight(1f).clip(MaterialTheme.shapes.small).background(if (Color(s.colour).luminance() > 0.45f) Color(0xFF26231E) else Color(0xFFF7F4EC)).padding(horizontal = 14.dp, vertical = 10.dp),
                        color = Color(s.colour), fontSize = 24.sp, fontFamily = remember(s) { FontFamily(Fonts.get(s.font) ?: Painter.typeface(s.face)) },
                        fontWeight = if (s.bold) FontWeight.Bold else FontWeight.Normal, fontStyle = if (s.italic) FontStyle.Italic else FontStyle.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    IconButton(onClick = { deleting = R.string.delete_style to { model.changeBrand { it.copy(styles = it.styles - s) } } }) { Icon(Icons.Outlined.Delete, stringResource(R.string.remove_style, s.name)) }
                }
            }
        }
    }
    if (picking) ColourPicker(brand.colours.firstOrNull() ?: 0, onClose = { picking = false }) { c -> picking = false; model.changeBrand { it.with(c) } }
    deleting?.let { (title, action) ->
        AlertDialog(
            onDismissRequest = { deleting = null }, title = { Text(stringResource(title)) }, text = { Text(stringResource(R.string.brand_delete_note)) },
            confirmButton = { TextButton(onClick = { deleting = null; action() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun Part(title: Int, content: @Composable ColumnScope.() -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    content()
}

@Composable
private fun Add(name: Int, side: Dp, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(side).clip(MaterialTheme.shapes.medium).border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium).clickable(onClick = onClick), contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, null) }
        Text(stringResource(name), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall)
    }
}
