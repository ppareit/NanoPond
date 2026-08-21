package be.ppareit.nanopond.gui

import android.app.AlertDialog
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.text.util.Linkify
import android.view.View
import android.webkit.WebView
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import be.ppareit.android.openRawTextFile
import be.ppareit.nanopond.DetailListAdapter
import be.ppareit.nanopond.R
import be.ppareit.nanopond.ReportListAdapter
import be.ppareit.nanopond.core.NanoPond
import be.ppareit.nanopond.core.isValidGenomeHex
import net.vrallev.android.cat.Cat
import java.io.IOException

class NanoPondActivity : ComponentActivity() {

    private val viewModel: NanoPondViewModel by viewModels()

    val nanoPond: NanoPond get() = viewModel.nanoPond

    private var nanoPondView: NanoPondView? = null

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
            var pondView by remember { mutableStateOf<NanoPondView?>(null) }

            Scaffold(
                topBar = {
                    AppBar(
                        reportOpen = drawers.isLeftOpen,
                        detailOpen = drawers.isRightOpen,
                        isRunning = viewModel.isRunning,
                        onToggleRun = {
                            viewModel.toggleRunning()
                            pondView?.setMode(renderMode(viewModel.isRunning))
                        },
                        onEdit = { createEditCellDialog()?.show() },
                        onToggleReport = drawers::toggleLeft,
                        onToggleDetail = drawers::toggleRight,
                        onHelp = ::showHelpDialog,
                        onFeedback = ::sendFeedback,
                        onAbout = ::showAboutDialog
                    )
                },
                containerColor = Color.Black
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .padding(
                            top = paddingValues.calculateTopPadding(),
                            bottom = paddingValues.calculateBottomPadding()
                        )
                ) {
                    TwoSidedModalDrawer(
                        state = drawers,
                        drawerWidth = PANEL_WIDTH,
                        drawerContainerColor = PANEL_COLOR,
                        scrimColor = SCRIM_COLOR,
                        contentModifier = Modifier.testTag(POND_TAG),
                        leftDrawerContent = {
                            DrawerPanelContent(
                                title = stringResource(R.string.report)
                            ) {
                                AndroidView(
                                    factory = { context ->
                                        ListView(context).apply {
                                            adapter = ReportListAdapter(
                                                this@NanoPondActivity,
                                                nanoPond
                                            )
                                        }
                                    },
                                    onRelease = { listView ->
                                        (listView.adapter as? ReportListAdapter)?.stop()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        },
                        rightDrawerContent = {
                            DrawerPanelContent(
                                title = stringResource(R.string.detail)
                            ) {
                                val currentPondView = pondView
                                if (currentPondView != null) {
                                    AndroidView(
                                        factory = { context ->
                                            ListView(context).apply {
                                                adapter = DetailListAdapter(
                                                    this@NanoPondActivity,
                                                    currentPondView,
                                                    nanoPond
                                                )
                                            }
                                        },
                                        onRelease = { listView ->
                                            (listView.adapter as? DetailListAdapter)?.stop()
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    ) {
                        AndroidView(
                            factory = { context ->
                                val view = NanoPondView(context, nanoPond)
                                nanoPondView = view
                                pondView = view
                                view.setMode(renderMode(viewModel.isRunning))
                                view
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

    private fun createEditCellDialog(): Dialog? {
        Cat.d("Creating the edit cell dialog")
        val view = nanoPondView
        if (view == null || !view.isCellActive) {
            Toast.makeText(this, R.string.no_cell_active_msg, Toast.LENGTH_LONG).show()
            return null
        }
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.editcell)
        dialog.setTitle(R.string.edit_title)
        val hexaText = dialog.findViewById<TextView>(R.id.hexa_edit)
        val okButton = dialog.findViewById<Button>(R.id.ok)
        val activeX = view.activeCellCol
        val activeY = view.activeCellRow
        val activeCell = nanoPond.pond[activeX][activeY]
        hexaText.text = activeCell.hexa
        hexaText.addTextChangedListener(object : TextWatcher {
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                okButton.isEnabled = isValidGenomeHex(s)
            }

            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}

            override fun afterTextChanged(s: Editable) {}
        })
        okButton.setOnClickListener {
            activeCell.setGenome(hexaText.text.toString())
            dialog.dismiss()
        }
        return dialog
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
        const val POND_TAG = "pond"

        private val PANEL_WIDTH = 280.dp
        private val BRAND_COLOR = Color(0xFF0F4B6B)
        private val PANEL_COLOR = Color(0xDD1F2933)
        private val SCRIM_COLOR = Color(0x99000000)
    }
}
