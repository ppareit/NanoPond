package be.ppareit.nanopond.gui

import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.util.Linkify
import android.view.View
import android.webkit.WebView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import be.ppareit.android.openRawTextFile
import be.ppareit.nanopond.R
import be.ppareit.nanopond.core.NanoPond
import be.ppareit.nanopond.core.toGenomeHex
import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

class NanoPondActivity : ComponentActivity() {

    private val viewModel: NanoPondViewModel by viewModels()

    val nanoPond: NanoPond get() = viewModel.nanoPond

    /** Size in pixels of the area the pond is drawn in, or null before the view exists. */
    internal val pondDrawableSize: Pair<Int, Int>?
        get() = nanoPondView?.let { it.width to it.height }

    /** The view rendering the pond, or null until the composition has created it. */
    private var nanoPondView by mutableStateOf<NanoPondView?>(null)

    public override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.AppTheme)
        super.onCreate(savedInstanceState)

        setContent {
            NanoPondApp()
        }
    }

    @Composable
    private fun NanoPondApp() {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = BRAND_COLOR,
                secondary = Color(0xFFFFD166),
                surface = Color(0xFF15201F),
                background = Color.Black
            )
        ) {
            val drawers = rememberTwoSidedDrawerState()
            var editorTarget by remember { mutableStateOf<CellEditorTarget?>(null) }

            Scaffold(
                topBar = {
                    AppBar(
                        reportOpen = drawers.isLeftOpen,
                        detailOpen = drawers.isRightOpen,
                        isRunning = viewModel.isRunning,
                        onToggleRun = {
                            viewModel.toggleRunning()
                            nanoPondView?.setMode(renderMode(viewModel.isRunning))
                        },
                        onEdit = {
                            val view = nanoPondView
                            if (view == null || !view.isCellActive) {
                                Toast.makeText(this, R.string.no_cell_active_msg, Toast.LENGTH_LONG).show()
                            } else {
                                val x = view.activeCellCol
                                val y = view.activeCellRow
                                editorTarget = CellEditorTarget(x, y, nanoPond.pond[x][y].genome.copyOf().toGenomeHex())
                            }
                        },
                        onToggleReport = drawers::toggleLeft,
                        onToggleDetail = drawers::toggleRight,
                        onHelp = ::showHelpDialog,
                        onFeedback = ::sendFeedback,
                        onAbout = ::showAboutDialog
                    )
                },
                containerColor = Color.Black
            ) { paddingValues ->
                // pond is sized from the area it is drawn in, so we wait with creation till drawn
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .padding(
                            top = paddingValues.calculateTopPadding(),
                            bottom = paddingValues.calculateBottomPadding()
                        )
                        .testTag(POND_TAG)
                ) {
                    val widthPx = constraints.maxWidth
                    val heightPx = constraints.maxHeight
                    val density = LocalDensity.current.density
                    // here we initialize the pond, once width, height and density have settled!
                    LaunchedEffect(widthPx, heightPx, density) {
                        delay(POND_SIZE_SETTLE_MS)
                        viewModel.initializePond(widthPx, heightPx, density)
                    }

                    // if Pond is initialized, we can render it
                    viewModel.initializedPond?.let { pond ->
                        PondContent(pond = pond, drawers = drawers)
                    }
                }
            }
            editorTarget?.let { target ->
                CellEditorDialog(
                    initialHex = target.hex,
                    cellsAround = { viewModel.cellsAround(target.x, target.y) },
                    isRunning = viewModel.isRunning,
                    onToggleRun = {
                        viewModel.toggleRunning()
                        nanoPondView?.setMode(renderMode(viewModel.isRunning))
                    },
                    onDismiss = { editorTarget = null },
                    onSave = { genome ->
                        viewModel.saveCellGenome(target.x, target.y, genome)
                        editorTarget = null
                    }
                )
            }
        }
    }

    @Composable
    private fun PondContent(
        pond: NanoPond,
        drawers: TwoSidedDrawerState
    ) {
        TwoSidedModalDrawer(
            state = drawers,
            leftDrawerModifier = Modifier.panelWidth(),
            rightDrawerModifier = Modifier.panelWidth(),
            drawerContainerColor = PANEL_COLOR,
            leftDrawerContent = {
                DrawerPanelContent(title = stringResource(R.string.report)) {
                    ReportPanel(nanoPond = pond, modifier = Modifier.fillMaxSize())
                }
            },
            rightDrawerContent = {
                DrawerPanelContent(title = stringResource(R.string.detail)) {
                    nanoPondView?.let { view ->
                        DetailPanel(
                            nanoPond = pond,
                            pondView = view,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        ) {
            AndroidView(
                factory = { context ->
                    NanoPondView(context, pond).also { view ->
                        nanoPondView = view
                        view.setMode(renderMode(viewModel.isRunning))
                    }
                },
                onRelease = { view ->
                    view.setMode(NanoPondView.State.PAUSED)
                    if (nanoPondView === view) nanoPondView = null
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    @Composable
    private fun DrawerPanelContent(
        title: String,
        content: @Composable () -> Unit
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BRAND_COLOR)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun AppBar(
        reportOpen: Boolean,
        detailOpen: Boolean,
        isRunning: Boolean,
        onToggleRun: () -> Unit,
        onEdit: () -> Unit,
        onToggleReport: () -> Unit,
        onToggleDetail: () -> Unit,
        onHelp: () -> Unit,
        onFeedback: () -> Unit,
        onAbout: () -> Unit
    ) {
        var menuExpanded by remember { mutableStateOf(false) }

        val title: @Composable () -> Unit = { Text(stringResource(R.string.app_name)) }
        val colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color(0xEE101817),
            scrolledContainerColor = Color.Unspecified,
            navigationIconContentColor = Color.Unspecified,
            titleContentColor = Color.White,
            actionIconContentColor = Color.White
        )
        val actions: @Composable RowScope.() -> Unit = {
            IconButton(onClick = onToggleRun) {
                Icon(
                    painter = painterResource(
                        if (isRunning) R.drawable.ic_pause_24 else R.drawable.ic_play_arrow_24
                    ),
                    contentDescription = stringResource(
                        if (isRunning) R.string.pause_title else R.string.run_title
                    )
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit_24),
                    contentDescription = stringResource(R.string.edit_title)
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert_24),
                        contentDescription = stringResource(R.string.more_options_title)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(toggleLabel(stringResource(R.string.report), reportOpen)) },
                        onClick = {
                            menuExpanded = false
                            onToggleReport()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(toggleLabel(stringResource(R.string.detail), detailOpen)) },
                        onClick = {
                            menuExpanded = false
                            onToggleDetail()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.help_title)) },
                        onClick = {
                            menuExpanded = false
                            onHelp()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.feedback_title)) },
                        onClick = {
                            menuExpanded = false
                            onFeedback()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.about_title)) },
                        onClick = {
                            menuExpanded = false
                            onAbout()
                        }
                    )
                }
            }
        }

        BoxWithConstraints {
            if (maxWidth >= 600.dp) {
                // wide screen, centered title reads well
                CenterAlignedTopAppBar(title = title, colors = colors, actions = actions)
            } else {
                // narrow screen, too cramped to center title
                TopAppBar(title = title, colors = colors, actions = actions)
            }
        }
    }

    private fun toggleLabel(label: String, checked: Boolean): String {
        return if (checked) "Hide $label" else "Show $label"
    }

    private fun showHelpDialog() {
        try {
            val message = resources.openRawTextFile(R.raw.help)
            val webView = WebView(this)
            webView.loadDataWithBaseURL(
                null,
                message.toString(),
                "text/html",
                "utf-8",
                null
            )
            AlertDialog.Builder(this)
                .setTitle(R.string.help_title)
                .setView(webView)
                .setPositiveButton(getText(android.R.string.ok), null)
                .show()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    private fun sendFeedback() {
        val to = "pieter.pareit@gmail.com"
        val subject = "Nanopond feedback"
        val message = ("Device: " + Build.MODEL + "\nAndroid version: "
                + Build.VERSION.RELEASE + "\nFeedback: \n")
        val email = Intent(Intent.ACTION_SEND)
        email.putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
        email.putExtra(Intent.EXTRA_SUBJECT, subject)
        email.putExtra(Intent.EXTRA_TEXT, message)
        email.type = "message/rfc822"
        try {
            startActivity(email)
        } catch (exception: ActivityNotFoundException) {
            Toast.makeText(this, R.string.unable_to_start_mail_client, Toast.LENGTH_LONG).show()
        }
    }

    private fun showAboutDialog() {
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.about_dlg_title)
            .setMessage(R.string.about_dlg_message)
            .setPositiveButton(getText(android.R.string.ok), null)
            .create()
        dialog.show()
        Linkify.addLinks(
            dialog.findViewById<View>(android.R.id.message) as TextView,
            Linkify.WEB_URLS or Linkify.EMAIL_ADDRESSES
        )
    }

    override fun onPause() {
        nanoPondView?.setMode(NanoPondView.State.PAUSED)
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        nanoPondView?.setMode(renderMode(viewModel.isRunning))
    }

    private fun renderMode(running: Boolean) =
        if (running) NanoPondView.State.RUNNING else NanoPondView.State.PAUSED

    companion object {
        /** How long the pond area must keep its size before the pond is built for it. */
        private val POND_SIZE_SETTLE_MS = 250.milliseconds

        const val POND_TAG = "pond"


        // Sizes a panel to its content, but bounded, to control long hex strings
        private fun Modifier.panelWidth() = this
            .widthIn(min = PANEL_MIN_WIDTH, max = PANEL_MAX_WIDTH)
            .width(IntrinsicSize.Max)

        private val PANEL_MIN_WIDTH = 160.dp
        private val PANEL_MAX_WIDTH = 320.dp
        private val BRAND_COLOR = Color(0xFF0F4B6B)
        private val PANEL_COLOR = Color(0xDD1F2933)
    }
}

private data class CellEditorTarget(val x: Int, val y: Int, val hex: String)
