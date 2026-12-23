package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.MailGuardUiState
import com.example.ui.MailGuardViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EmailDetailScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.ModelScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.theme.MailGuardColors
import com.example.ui.theme.MailGuardTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MailGuardViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = state.darkThemeOverride ?: systemDark

            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(Unit) {
                viewModel.snackbarEvents.collect { msg ->
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = msg,
                        duration = SnackbarDuration.Short
                    )
                }
            }

            MailGuardTheme(darkTheme = isDark) {
                MailGuardApp(
                    state = state,
                    isDark = isDark,
                    snackbarHostState = snackbarHostState,
                    viewModel = viewModel
                )
            }
        }
    }
}

private data class NavItem(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItem(AppTab.DASHBOARD, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavItem(AppTab.INBOX, Icons.Rounded.MarkEmailRead, Icons.Outlined.MarkEmailRead),
    NavItem(AppTab.SCAN, Icons.Rounded.Radar, Icons.Outlined.Radar),
    NavItem(AppTab.MODEL, Icons.Rounded.Psychology, Icons.Outlined.Psychology)
)

@Composable
private fun MailGuardApp(
    state: MailGuardUiState,
    isDark: Boolean,
    snackbarHostState: SnackbarHostState,
    viewModel: MailGuardViewModel
) {
    val selectedEmail = state.selectedEmail

    // Back from secondary tabs returns to Dashboard
    BackHandler(enabled = selectedEmail == null && state.activeTab != AppTab.DASHBOARD) {
        viewModel.selectTab(AppTab.DASHBOARD)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            },
            bottomBar = {
                if (!useRail && selectedEmail == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        selected = selected,
                                        badgeCount = if (item.tab == AppTab.INBOX) state.spamCount else 0
                                    )
                                },
                                label = { Text(item.tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MailGuardColors.semantic.textMuted,
                                    unselectedTextColor = MailGuardColors.semantic.textMuted
                                ),
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase(Locale.US)}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && selectedEmail == null) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        selected = selected,
                                        badgeCount = if (item.tab == AppTab.INBOX) state.spamCount else 0
                                    )
                                },
                                label = { Text(item.tab.label) },
                                modifier = Modifier.testTag("rail_${item.tab.name.lowercase(Locale.US)}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (!state.isReady) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    } else if (selectedEmail != null) {
                        EmailDetailScreen(
                            email = selectedEmail,
                            classification = state.selectedClassification,
                            onBack = viewModel::closeEmailDetail,
                            onFeedback = { markSpam ->
                                viewModel.submitEmailFeedback(selectedEmail.id, markSpam)
                            },
                            onDelete = { viewModel.deleteEmail(selectedEmail.id) }
                        )
                    } else {
                        AnimatedContent(
                            targetState = state.activeTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
                            },
                            label = "tab_switch"
                        ) { tab ->
                            when (tab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    state = state,
                                    isDark = isDark,
                                    onToggleTheme = { viewModel.toggleDarkTheme(isDark) },
                                    onOpenInbox = { viewModel.selectTab(AppTab.INBOX) },
                                    onOpenScan = { viewModel.selectTab(AppTab.SCAN) },
                                    onOpenModel = { viewModel.selectTab(AppTab.MODEL) }
                                )

                                AppTab.INBOX -> InboxScreen(
                                    state = state,
                                    onQueryChange = viewModel::setInboxQuery,
                                    onFilterChange = viewModel::setInboxFilter,
                                    onEmailClick = viewModel::openEmailDetail,
                                    onQuickFeedback = viewModel::submitEmailFeedback
                                )

                                AppTab.SCAN -> ScanScreen(
                                    state = state,
                                    presets = viewModel.presets,
                                    onSenderChange = viewModel::updateScanSender,
                                    onSubjectChange = viewModel::updateScanSubject,
                                    onBodyChange = viewModel::updateScanBody,
                                    onApplyPreset = viewModel::applyScanPreset,
                                    onAnalyze = viewModel::analyzeCustomEmail,
                                    onClear = viewModel::clearScanner,
                                    onSave = viewModel::saveScannedEmail
                                )

                                AppTab.MODEL -> ModelScreen(
                                    state = state,
                                    onThresholdChange = viewModel::updateThreshold,
                                    onRetrain = viewModel::retrainFullModel,
                                    onReset = viewModel::resetToBaseline,
                                    onTokenFilterChange = viewModel::setTokenFilter,
                                    onTokenQueryChange = viewModel::setTokenQuery
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabIcon(
    item: NavItem,
    selected: Boolean,
    badgeCount: Int
) {
    val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MailGuardColors.semantic.spam,
                    contentColor = androidx.compose.ui.graphics.Color.White
                ) {
                    Text("$badgeCount")
                }
            }
        ) {
            Icon(imageVector = iconVector, contentDescription = item.tab.label)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = item.tab.label)
    }
}
