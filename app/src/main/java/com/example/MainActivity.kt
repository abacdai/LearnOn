package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.srs.ReviewGrade
import com.example.system.AnchorNotificationHelper
import com.example.ui.AnchorMathViewModel
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.OliveAmbientBackground
import com.example.ui.components.SourceCitationSheet
import com.example.ui.screens.BridgeStudyScreen
import com.example.ui.screens.CaptureOcrScreen
import com.example.ui.screens.CardReviewQueueScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsWidgetScreen
import com.example.ui.screens.SourcesScreen
import com.example.ui.screens.WelcomeOnboardingScreen
import com.example.ui.theme.AnchorMathTheme
import com.example.ui.theme.AppCornerShape
import com.example.ui.theme.OliveUmberDark
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextOnOliveSecondary

private enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", "Hôm nay", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BRIDGE("bridge", "3-Cầu", Icons.Filled.AutoStories, Icons.Outlined.AutoStories, "nav_bridge"),
    SOURCES("sources", "Nguồn", Icons.Filled.Layers, Icons.Outlined.Layers, "nav_sources"),
    CAPTURE("capture", "OCR", Icons.Filled.CameraAlt, Icons.Outlined.CameraAlt, "nav_capture"),
    WIDGET("widget", "Pill", Icons.Filled.Widgets, Icons.Outlined.Widgets, "nav_widget")
}

class MainActivity : ComponentActivity() {
    private val viewModel: AnchorMathViewModel by viewModels {
        AnchorMathViewModel.Factory((application as AnchorMathApplication).container.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)
        enableEdgeToEdge()

        handleLaunchIntent(intent)

        setContent {
            AnchorMathTheme {
                AnchorMathApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val showPill = intent?.getBooleanExtra(AnchorNotificationHelper.EXTRA_SHOW_PILL_ON_OPEN, false) == true
        if (showPill) viewModel.triggerFloatingPill(expanded = true)
    }
}

@Composable
private fun AnchorMathApp(viewModel: AnchorMathViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.HOME.route

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ocrState by viewModel.ocrState.collectAsStateWithLifecycle()
    val pendingBatch by viewModel.pendingReviewBatch.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeBridgeSession.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val pillCard by viewModel.pillCard.collectAsStateWithLifecycle()
    val pillExpanded by viewModel.pillExpanded.collectAsStateWithLifecycle()
    val citationCard by viewModel.citationCard.collectAsStateWithLifecycle()

    var showWelcome by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    fun navigateTo(dest: AppDestination) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (showWelcome) {
        WelcomeOnboardingScreen(onGetStarted = { showWelcome = false })
        return
    }

    OliveAmbientBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = OliveUmberDark.copy(alpha = 0.85f),
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                            ) {
                                AppDestination.entries.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = AppDestination.HOME.route,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(AppDestination.HOME.route) {
                                HomeScreen(
                                    uiState = uiState,
                                    onStartBridge = { topic ->
                                        viewModel.startBridgeSession(topic)
                                        navigateTo(AppDestination.BRIDGE)
                                    },
                                    onGoSources = { navigateTo(AppDestination.SOURCES) },
                                    onGoCapture = { navigateTo(AppDestination.CAPTURE) },
                                    onLoadDemoDeck = { viewModel.importDemoDeck(context) },
                                    onOpenPill = { viewModel.triggerFloatingPill(expanded = true) },
                                    onTogglePill = { viewModel.toggleFloatingPillEnabled(it) },
                                    onOpenWelcome = { showWelcome = true },
                                    onOpenCardCitation = { viewModel.openCitation(it) }
                                )
                            }
                            composable(AppDestination.BRIDGE.route) {
                                BridgeStudyScreen(
                                    uiState = uiState,
                                    activeSession = activeSession,
                                    onStartSession = { viewModel.startBridgeSession() },
                                    onGradeCard = { card, grade -> viewModel.gradeCard(context, card, grade) },
                                    onSaveErrorLog = { card, forgot, why, cue -> viewModel.addErrorLog(card, forgot, why, cue) },
                                    onDeleteErrorLog = { viewModel.deleteErrorLog(it) },
                                    onCompleteSession = { viewModel.completeBridgeSession() },
                                    onOpenCitation = { viewModel.openCitation(it) },
                                    onGoSources = { navigateTo(AppDestination.SOURCES) }
                                )
                            }
                            composable(AppDestination.SOURCES.route) {
                                SourcesScreen(
                                    uiState = uiState,
                                    onImportUri = { uri, name -> viewModel.importDocumentToReview(uri, name) },
                                    onLoadDemoDeck = { viewModel.openSampleDocumentReview() },
                                    onDeleteSource = { viewModel.deleteSource(context, it) },
                                    onSaveManualCard = { topic, title, anchor, front, hint, back, trap, ref ->
                                        viewModel.saveManualCard(context, topic, title, anchor, front, hint, back, trap, ref)
                                    },
                                    onOpenCardCitation = { viewModel.openCitation(it) },
                                    onGoBridge = {
                                        viewModel.startBridgeSession()
                                        navigateTo(AppDestination.BRIDGE)
                                    }
                                )
                            }
                            composable(AppDestination.CAPTURE.route) {
                                CaptureOcrScreen(
                                    ocrState = ocrState,
                                    onDecodeUri = { uri -> viewModel.decodeUriToBitmap(context, uri) },
                                    onExtract = { bmp, l, t, r, b, label ->
                                        viewModel.runOcrExtraction(context, bmp, l, t, r, b, label)
                                    },
                                    onResetOcr = { viewModel.resetOcrState() }
                                )
                            }
                            composable(AppDestination.WIDGET.route) {
                                SettingsWidgetScreen(
                                    uiState = uiState,
                                    onToggleLockCard = { viewModel.toggleLockScreenCard(context, it) },
                                    onToggleFloatingPill = { viewModel.toggleFloatingPillEnabled(it) },
                                    onTriggerPillPreview = { viewModel.triggerFloatingPill(expanded = true) },
                                    onTestUnlockNotification = { viewModel.postTestUnlockNotification(context) },
                                    onShowMessage = { viewModel.showBanner(it) }
                                )
                            }
                        }
                    }
                }

                if (!useRail) {
                    FloatingCapsuleBottomBar(
                        currentRoute = currentRoute,
                        onSelect = { navigateTo(it) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }

                val activePill = pillCard
                if (activePill != null && uiState.prefs.floatingPillEnabled) {
                    DynamicIslandPill(
                        card = activePill,
                        expanded = pillExpanded,
                        onToggleExpand = { viewModel.togglePillExpanded() },
                        onDismiss = { viewModel.dismissPill() },
                        onNextCard = { viewModel.nextPillCard() },
                        onAnswerResult = { ok ->
                            viewModel.gradeCard(context, activePill, if (ok) ReviewGrade.DERIVED_CLEAN else ReviewGrade.FORGOT_OR_TRAP)
                        },
                        onOpenCitation = { viewModel.openCitation(it) },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 8.dp)
                    )
                }

                val citCard = citationCard
                if (citCard != null) {
                    SourceCitationSheet(
                        card = citCard,
                        onDismiss = { viewModel.closeCitation() },
                        onSaveEdit = { topic, title, anchor, front, hint, back, trap ->
                            viewModel.updateCardFromReview(context, citCard, topic, title, anchor, front, hint, back, trap)
                        },
                        onDelete = { viewModel.deleteCard(context, citCard.cardId) }
                    )
                }

                val reviewBatch = pendingBatch
                if (reviewBatch != null) {
                    CardReviewQueueScreen(
                        batch = reviewBatch,
                        onToggleDraftSelected = { viewModel.toggleDraftSelected(it) },
                        onUpdateDraft = { viewModel.updatePendingDraft(it) },
                        onConfirmSave = { viewModel.commitReviewBatch(context) },
                        onCancel = { viewModel.cancelReviewBatch() }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingCapsuleBottomBar(
    currentRoute: String,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = AppCornerShape,
        color = SurfaceElevated.copy(alpha = 0.94f),
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 20.dp,
                shape = AppCornerShape,
                ambientColor = PureBlack.copy(alpha = 0.55f),
                spotColor = PureBlack.copy(alpha = 0.65f)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppDestination.entries.forEach { dest ->
                val selected = currentRoute == dest.route
                Box(
                    modifier = Modifier
                        .size(if (selected) 56.dp else 48.dp)
                        .offset(y = if (selected) (-2).dp else 0.dp)
                        .shadow(
                            elevation = if (selected) 10.dp else 0.dp,
                            shape = CircleShape,
                            ambientColor = PeachChampagne.copy(alpha = 0.35f),
                            spotColor = PureBlack.copy(alpha = 0.5f)
                        )
                        .clickable { onSelect(dest) }
                        .testTag(dest.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (selected) PeachChampagne else Color.Transparent,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = if (selected) PureBlack else TextOnOliveSecondary,
                                modifier = Modifier.size(if (selected) 25.dp else 22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
