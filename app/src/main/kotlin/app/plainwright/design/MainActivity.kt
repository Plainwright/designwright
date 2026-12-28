package app.plainwright.design

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.plainwright.common.about.AboutPlainwrightScreen
import app.plainwright.common.theme.PlainwrightColors
import app.plainwright.common.theme.PlainwrightTheme
import app.plainwright.design.ui.DesignViewModel
import app.plainwright.design.ui.EditorScreen
import app.plainwright.design.ui.Event
import app.plainwright.design.ui.HomeScreen

/** DesignWright's colour: violet, with white text on top of it. */
val DesignViolet = Color(0xFF7C3AED)

/** A lighter one for dark mode, where the other is hard to read as text. */
val DesignVioletInTheDark = Color(0xFFA78BFA)

class MainActivity : ComponentActivity() {
    private val model: DesignViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) take(intent)
        setContent {
            PlainwrightTheme(accent = if (isSystemInDarkTheme()) DesignVioletInTheDark else DesignViolet, onAccent = if (isSystemInDarkTheme()) PlainwrightColors.Ink else Color.White) {
                var showAbout by rememberSaveable { mutableStateOf(false) }
                val state by model.state.collectAsStateWithLifecycle()
                val bar = remember { SnackbarHostState() }
                LaunchedEffect(model) {
                    model.events.collect { event ->
                        when (event) {
                            is Event.Share -> startActivity(event.intent)
                            is Event.Message -> {
                                val seen = bar.showSnackbar(getString(event.text), event.picture?.let { getString(R.string.view) }, duration = SnackbarDuration.Short)
                                if (seen == SnackbarResult.ActionPerformed) event.picture?.let { show(this@MainActivity, it) }
                            }
                        }
                    }
                }
                val open = state
                if (showAbout) {
                    BackHandler { showAbout = false }
                    AboutPlainwrightScreen(
                        appName = getString(R.string.app_name),
                        versionName = BuildConfig.VERSION_NAME,
                        repo = "designwright",
                        onBack = { showAbout = false },
                    )
                } else if (open != null) {
                    EditorScreen(open, model, bar)
                } else {
                    HomeScreen(model, bar, onAbout = { showAbout = true })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        take(intent)
    }

    /** A photo shared from another app: it becomes a page of its own. */
    private fun take(intent: Intent) {
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0 || intent.action != Intent.ACTION_SEND) return
        val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        // Only what another app hands over: a file path could point into this app's own folder.
        if (uri?.scheme == "content") model.createFrom(uri, getString(R.string.design))
    }
}

private fun show(context: Context, picture: Uri) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(picture, context.contentResolver.getType(picture)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    } catch (_: ActivityNotFoundException) {
        // No gallery on this phone: the picture is saved all the same.
    }
}
