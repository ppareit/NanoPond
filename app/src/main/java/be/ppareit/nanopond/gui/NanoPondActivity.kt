package be.ppareit.nanopond.gui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import be.ppareit.android.openRawTextFile
import be.ppareit.nanopond.R
import be.ppareit.nanopond.core.NanoPond
import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

class NanoPondActivity : ComponentActivity() {

    internal val viewModel: NanoPondViewModel by viewModels()

    /** Size in pixels of the area the pond is drawn in, or null before the view exists. */
    internal val pondDrawableSize: Pair<Int, Int>?
        get() = nanoPondView?.let { it.width to it.height }

    /** The view rendering the pond, or null until the composition has created it. */
    private var nanoPondView by mutableStateOf<NanoPondView?>(null)

    public override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.AppTheme)
        super.onCreate(savedInstanceState)
        val dark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ) { dark },
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ) { dark }
        )

        setContent {
            NanoPondApp()
        }
    }

    @Composable
    private fun NanoPondApp() {
        NanoPondTheme {
            val drawers = rememberTwoSidedDrawerState()
            var editorTarget by remember { mutableStateOf<CellEditorTarget?>(null) }
            var activeDialog by remember { mutableStateOf<AppDialog?>(null) }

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
                                editorTarget = CellEditorTarget(x, y, viewModel.cellGenomeHex(x, y))
                            }
                        },
                        onToggleReport = drawers::toggleLeft,
                        onToggleDetail = drawers::toggleRight,
                        resetEnabled = viewModel.canReset,
                        onReset = { activeDialog = AppDialog.ResetConfirmation },
                        onHelp = { activeDialog = AppDialog.Help },
                        onFeedback = ::sendFeedback,
                        onAbout = { activeDialog = AppDialog.About }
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
            when (activeDialog) {
                AppDialog.Help -> HelpDialog(onDismiss = { activeDialog = null })
                AppDialog.About -> AboutDialog(onDismiss = { activeDialog = null })
                AppDialog.ResetConfirmation -> ResetConfirmationDialog(
                    onConfirm = {
                        activeDialog = null
                        viewModel.resetPond()
                    },
                    onDismiss = { activeDialog = null }
                )
                null -> Unit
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
            drawerContainerColor = MaterialTheme.colorScheme.surface,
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
            key(pond) {
                AndroidView(
                    factory = { context ->
                        NanoPondView(context, pond).also { view ->
                            nanoPondView = view
                            view.setMode(renderMode(viewModel.isRunning))
                            view.post { view.invalidate() }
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
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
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
        resetEnabled: Boolean,
        onReset: () -> Unit,
        onHelp: () -> Unit,
        onFeedback: () -> Unit,
        onAbout: () -> Unit
    ) {
        var menuExpanded by remember { mutableStateOf(false) }

        val title: @Composable () -> Unit = { Text(stringResource(R.string.app_name)) }
        val colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            scrolledContainerColor = MaterialTheme.colorScheme.primaryContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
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
                        text = { Text(stringResource(R.string.reset_title)) },
                        enabled = resetEnabled,
                        onClick = {
                            menuExpanded = false
                            onReset()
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
    }
}

private data class CellEditorTarget(val x: Int, val y: Int, val hex: String)

internal enum class AppDialog { Help, About, ResetConfirmation }

@Composable
private fun ResetConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reset_dialog_title)) },
        text = { Text(stringResource(R.string.reset_dialog_message)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag(RESET_CONFIRM_TAG)
            ) {
                Text(stringResource(R.string.reset_title))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        }
    )
}

@Composable
private fun HelpDialog(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val html = remember(context, dark) {
        try {
            val source = context.resources.openRawTextFile(R.raw.help).toString()
            val foreground = if (dark) "#E8F1F4" else "#172126"
            val background = if (dark) "#0B1A22" else "#F9FBFB"
            val link = if (dark) "#8DCEEE" else "#0F4B6B"
            "<style>html,body{background:$background;color:$foreground;font-family:sans-serif}" +
                "a{color:$link}body{padding:8px}</style>$source"
        } catch (_: IOException) {
            "<p>Help is unavailable.</p>"
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.help_title)) },
        text = {
            AndroidView(
                factory = { WebView(it).apply { webViewClient = WebViewClient() } },
                update = { it.loadDataWithBaseURL(null, html, "text/html", "utf-8", null) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 560.dp)
                    .testTag(HELP_CONTENT_TAG)
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } },
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val message = stringResource(R.string.about_dlg_message)
    val email = "pieter.pareit@gmail.com"
    val annotated = buildAnnotatedString {
        val start = message.indexOf(email)
        if (start < 0) append(message) else {
            append(message.substring(0, start))
            pushStringAnnotation(tag = "email", annotation = "mailto:$email")
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)) {
                append(email)
            }
            pop()
            append(message.substring(start + email.length))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about_dlg_title)) },
        text = {
            ClickableText(
                text = annotated,
                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.verticalScroll(rememberScrollState()).testTag(ABOUT_CONTENT_TAG),
                onClick = { offset ->
                    annotated.getStringAnnotations("email", offset, offset).firstOrNull()
                        ?.let { uriHandler.openUri(it.item) }
                }
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } },
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface
    )
}

internal const val HELP_CONTENT_TAG = "help_content"
internal const val ABOUT_CONTENT_TAG = "about_content"
internal const val RESET_CONFIRM_TAG = "reset_confirm"
