package app.plainwright.design.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.plainwright.design.R
import app.plainwright.design.data.Kind as File
import app.plainwright.design.model.Design
import app.plainwright.design.model.Large
import app.plainwright.design.model.pixels
import app.plainwright.design.model.sizes

/** What a design is made into; [all] makes a picture of every page. [clear] leaves the background out, which only a PNG can do. */
data class Export(val kind: File, val large: Large, val clear: Boolean, val all: Boolean = false)

/** Asks for the kind of file and its size, and then whether to keep it or hand it on. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(design: Design, pages: Int, many: Boolean, onClose: () -> Unit, onSave: (Export) -> Unit, onShare: (Export) -> Unit) {
    var kind by rememberSaveable { mutableStateOf(File.PNG) }
    var large by rememberSaveable { mutableStateOf(Large.NORMAL) }
    var clear by rememberSaveable { mutableStateOf(false) }
    var all by rememberSaveable { mutableStateOf(true) }
    val export = Export(kind, large, clear && kind == File.PNG, all && many && pages > 1 && kind != File.PDF)
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text(stringResource(R.string.export), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                File.entries.forEach { FilterChip(kind == it, onClick = { kind = it }, label = { Text(it.name) }) }
            }
            Text(
                stringResource(when (kind) { File.PNG -> R.string.png_note; File.JPG -> R.string.jpg_note; File.PDF -> R.string.pdf_note }),
                Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium,
            )
            if (kind != File.PDF) {
                FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    design.sizes().forEach { l ->
                        val (w, h) = design.pixels(l)
                        FilterChip(large == l, onClick = { large = l }, label = {
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Text(stringResource(when (l) { Large.SMALL -> R.string.small; Large.NORMAL -> R.string.normal; Large.DOUBLE -> R.string.double_size }), fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.pixels, w, h), style = MaterialTheme.typography.bodySmall)
                            }
                        })
                    }
                }
            }
            if (pages > 1 && kind == File.PDF) Text(stringResource(R.string.pdf_pages, pages), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyLarge)
            else if (pages > 1 && many) Row(
                Modifier.fillMaxWidth().toggleable(all, role = Role.Switch, onValueChange = { all = it }).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.all_pages, pages), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(all, onCheckedChange = null)
            }
            // A page without a background is see-through as it is.
            if (kind == File.PNG && design.background ushr 24 == 255) Row(
                Modifier.fillMaxWidth().toggleable(clear, role = Role.Switch, onValueChange = { clear = it }).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.without_background), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(clear, onCheckedChange = null)
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { onShare(export) }, Modifier.weight(1f).height(52.dp)) {
                    Icon(Icons.Outlined.Share, null, Modifier.padding(end = 8.dp))
                    Text(stringResource(R.string.share), fontWeight = FontWeight.Bold)
                }
                Button(onClick = { onSave(export) }, Modifier.weight(1f).height(52.dp)) { Text(stringResource(R.string.save), fontWeight = FontWeight.Bold) }
            }
        }
    }
}
