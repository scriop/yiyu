package com.yiyu.app

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.shapes.RoundedRectangle
import com.yiyu.app.data.AppRepository
import com.yiyu.app.ui.MainShell
import com.yiyu.app.ui.components.UpdateController
import com.yiyu.app.ui.components.UpdateDialogHost
import com.yiyu.app.ui.legal.LegalCopy
import com.yiyu.app.ui.liquidglass.LiquidGlassTheme
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.navigation.AboutRoute
import com.yiyu.app.ui.navigation.AppearanceRoute
import com.yiyu.app.ui.navigation.BoardFeedRoute
import com.yiyu.app.ui.navigation.DataSourcesRoute
import com.yiyu.app.ui.navigation.LegalDetailRoute
import com.yiyu.app.ui.navigation.LoginRoute
import com.yiyu.app.ui.navigation.MainShellRoute
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.navigation.PlayerDetailRoute
import com.yiyu.app.ui.navigation.TeamDetailRoute
import com.yiyu.app.ui.navigation.SearchRoute
import com.yiyu.app.ui.navigation.TeamFilterRoute
import com.yiyu.app.ui.navigation.ThreadRoute
import com.yiyu.app.ui.screens.AboutScreen
import com.yiyu.app.ui.screens.AppearanceScreen
import com.yiyu.app.ui.screens.BoardFeedScreen
import com.yiyu.app.ui.screens.DataSourcesScreen
import com.yiyu.app.ui.screens.LegalDetailScreen
import com.yiyu.app.ui.screens.LoginPlaceholderScreen
import com.yiyu.app.ui.screens.MatchDetailScreen
import com.yiyu.app.ui.screens.PlayerDetailScreen
import com.yiyu.app.ui.screens.TeamDetailScreen
import com.yiyu.app.ui.screens.SearchScreen
import com.yiyu.app.ui.screens.ThreadDetailScreen
import com.yiyu.app.ui.screens.TeamFilterScreen
import com.yiyu.app.ui.state.BoardFeedViewModel
import com.yiyu.app.ui.state.MatchDetailViewModel
import com.yiyu.app.ui.state.PlayerDetailViewModel
import com.yiyu.app.ui.state.TeamDetailViewModel
import com.yiyu.app.ui.state.SearchViewModel
import com.yiyu.app.ui.state.SimpleVmFactory
import com.yiyu.app.ui.state.ThreadDetailViewModel
import com.yiyu.app.ui.state.TeamFilterViewModel

@Composable
fun AppRoot(repo: AppRepository) {
    val settings by repo.settingsStore.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LiquidGlassTheme(
        themeMode = settings.themeMode,
        accentIndex = settings.accentIndex,
        glassLevel = settings.glassLevel,
        motionReduced = settings.motionReduced,
    ) {
        val colors = LiquidTheme.colors
        val bgBackdrop = rememberLayerBackdrop()
        val backStack = rememberNavBackStack(MainShellRoute)
        val pop: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
        val reduceMotion = settings.motionReduced
        val updateScope = rememberCoroutineScope()
        val updateController = remember { UpdateController(context.applicationContext, repo.settingsStore, updateScope) }
        SideEffect {
            updateController.attachActivity(context as? Activity)
        }
        var autoUpdateTriggered by remember { mutableStateOf(false) }

        LaunchedEffect(settings.disclaimerAccepted) {
            if (settings.disclaimerAccepted && settings.autoCheckUpdate && !autoUpdateTriggered) {
                autoUpdateTriggered = true
                updateController.autoCheckColdStart()
            }
        }
        LaunchedEffect(updateController.notice) {
            val msg = updateController.notice ?: return@LaunchedEffect
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            updateController.consumeNotice()
        }


        Box(modifier = Modifier.fillMaxSize()) {
            AuroraLayer(
                backdrop = bgBackdrop,
                accent = colors.accent,
                isDark = colors.isDark,
                bgBase = colors.bgBase,
                motionReduced = settings.motionReduced,
            )

            CompositionLocalProvider(LocalContentBackdrop provides bgBackdrop) {
                if (settings.disclaimerAccepted) {
                    Box(Modifier.fillMaxSize()) {
                        NavDisplay(
                            backStack = backStack,
                            onBack = pop,
                            sizeTransform = null,
                            transitionSpec = {
                                if (reduceMotion) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val spec = tween<androidx.compose.ui.unit.IntOffset>(
                                        durationMillis = 350,
                                        easing = CubicBezierEasing(0.32f, 0.72f, 0.0f, 1f),
                                    )
                                    slideInHorizontally(
                                        initialOffsetX = { it },
                                        animationSpec = spec,
                                    ) togetherWith slideOutHorizontally(
                                        targetOffsetX = { (-it * 0.25f).toInt() },
                                        animationSpec = spec,
                                    )
                                }
                            },
                            popTransitionSpec = {
                                if (reduceMotion) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val spec = tween<androidx.compose.ui.unit.IntOffset>(
                                        durationMillis = 350,
                                        easing = CubicBezierEasing(0.32f, 0.72f, 0.0f, 1f),
                                    )
                                    slideInHorizontally(
                                        initialOffsetX = { (-it * 0.25f).toInt() },
                                        animationSpec = spec,
                                    ) togetherWith slideOutHorizontally(
                                        targetOffsetX = { it },
                                        animationSpec = spec,
                                    )
                                }
                            },
                            predictivePopTransitionSpec = { _ ->
                                if (reduceMotion) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val spec = tween<androidx.compose.ui.unit.IntOffset>(
                                        durationMillis = 220,
                                        easing = FastOutSlowInEasing,
                                    )
                                    slideInHorizontally(
                                        initialOffsetX = { (-it * 0.25f).toInt() },
                                        animationSpec = spec,
                                    ) togetherWith slideOutHorizontally(
                                        targetOffsetX = { it },
                                        animationSpec = spec,
                                    )
                                }
                            },
                            entryProvider = entryProvider<NavKey> {
                                entry<MainShellRoute> {
                                    MainShell(
                                        repo = repo,
                                        settingsStore = repo.settingsStore,
                                        onOpenThread = { tid -> backStack.add(ThreadRoute(tid)) },
                                        onOpenMatch = { route -> backStack.add(route) },
                                        onOpenSearch = { backStack.add(SearchRoute) },
                                        onOpenBoard = { url, name -> backStack.add(BoardFeedRoute(url, name)) },
                                        onOpenAppearance = { backStack.add(AppearanceRoute) },
                                        onOpenAbout = { backStack.add(AboutRoute) },
                                        onOpenLogin = { backStack.add(LoginRoute) },
                                        onOpenMatchFilter = { backStack.add(TeamFilterRoute) },
                                        onOpenPlayer = { pid -> backStack.add(PlayerDetailRoute(pid)) },
                                        onOpenTeam = { r -> backStack.add(TeamDetailRoute(r.espnTeamId, r.nameCn, r.logoUrl)) },
                                    )
                                }

                                entry<ThreadRoute> { key ->
                                    val vm: ThreadDetailViewModel = viewModel(
                                        key = "thread_${key.tid}",
                                        factory = SimpleVmFactory { ThreadDetailViewModel(repo, key.tid) },
                                    )
                                    ThreadDetailScreen(
                                        vm = vm,
                                        initialBoardName = key.boardName,
                                        onBack = pop,
                                    )
                                }

                                entry<TeamFilterRoute> {
                                    val vm: TeamFilterViewModel = viewModel(
                                        key = "team_filter_main",
                                        factory = SimpleVmFactory { TeamFilterViewModel(repo) },
                                    )
                                    TeamFilterScreen(vm = vm, onBack = pop)
                                }

                                entry<MatchDetailRoute> { key ->
                                    val vm: MatchDetailViewModel = viewModel(
                                        key = "md_${key.matchId}_${key.eventId}",
                                        factory = SimpleVmFactory { MatchDetailViewModel(repo, key) },
                                    )
                                    MatchDetailScreen(
                                        route = key,
                                        vm = vm,
                                        onBack = pop,
                                        onOpenPlayer = { pid -> backStack.add(PlayerDetailRoute(pid)) },
                                        onOpenTeam = { box -> backStack.add(TeamDetailRoute(box.teamEspnId, box.teamName, box.teamLogoUrl)) },
                                        onOpenTeamDetail = { r -> backStack.add(r) },
                                        motionReduced = reduceMotion,
                                    )
                                }

                                entry<PlayerDetailRoute> { key ->
                                    val vm: PlayerDetailViewModel = viewModel(
                                        key = "player_${key.athleteId}",
                                        factory = SimpleVmFactory { PlayerDetailViewModel(repo, key.athleteId) },
                                    )
                                    PlayerDetailScreen(
                                        vm = vm,
                                        onBack = pop,
                                        motionReduced = reduceMotion,
                                        onOpenTeam = { r -> backStack.add(r) },
                                        onOpenMatch = { r -> backStack.add(r) },
                                    )
                                }

                                entry<TeamDetailRoute> { key ->
                                    val vm: TeamDetailViewModel = viewModel(
                                        key = "team_${key.espnTeamId}",
                                        factory = SimpleVmFactory { TeamDetailViewModel(repo, key.espnTeamId, key.nameCn, key.logoUrl) },
                                    )
                                    TeamDetailScreen(
                                        vm = vm,
                                        onBack = pop,
                                        onOpenPlayer = { pid -> backStack.add(PlayerDetailRoute(pid)) },
                                        onOpenMatch = { r -> backStack.add(r) },
                                        motionReduced = reduceMotion,
                                    )
                                }

                                entry<BoardFeedRoute> { key ->
                                    val vm: BoardFeedViewModel = viewModel(
                                        key = "board_${key.url}",
                                        factory = SimpleVmFactory { BoardFeedViewModel(repo, key.url) },
                                    )
                                    BoardFeedScreen(
                                        boardName = key.name,
                                        vm = vm,
                                        onOpenThread = { tid, b -> backStack.add(ThreadRoute(tid, b)) },
                                        onBack = pop,
                                    )
                                }

                                entry<SearchRoute> {
                                    val vm: SearchViewModel = viewModel(
                                        key = "global_search",
                                        factory = SimpleVmFactory { SearchViewModel(repo) },
                                    )
                                    SearchScreen(
                                        vm = vm,
                                        onOpenThread = { tid -> backStack.add(ThreadRoute(tid)) },
                                        onBack = pop,
                                    )
                                }

                                entry<AppearanceRoute> {
                                    AppearanceScreen(settingsStore = repo.settingsStore, onBack = pop)
                                }

                                entry<AboutRoute> {
                                    AboutScreen(
                                        onOpenLegal = { title -> backStack.add(LegalDetailRoute(title)) },
                                        onBack = pop,
                                        checkingUpdate = updateController.checking,
                                        autoCheckUpdate = settings.autoCheckUpdate,
                                        onCheckUpdate = { updateController.manualCheck() },
                                        onToggleAutoCheck = { repo.settingsStore.setAutoCheckUpdate(it) },
                                        motionReduced = reduceMotion,
                                        onOpenDataSources = { backStack.add(DataSourcesRoute) },
                                    )
                                }

                                entry<DataSourcesRoute> {
                                    DataSourcesScreen(onBack = pop)
                                }

                                entry<LegalDetailRoute> { key ->
                                    LegalDetailScreen(title = key.title, onBack = pop)
                                }

                                entry<LoginRoute> {
                                    LoginPlaceholderScreen(onBack = pop)
                                }
                            },
                        )
                    }
                }

                if (!settings.disclaimerAccepted) {
                    BackHandler(enabled = true) {
                        (context as? Activity)?.finish()
                    }
                    DisclaimerOverlay(
                        onAccept = { repo.settingsStore.acceptDisclaimer() },
                        onExit = { (context as? Activity)?.finish() },
                    )
                }
            }

            UpdateDialogHost(controller = updateController, motionReduced = settings.motionReduced)
        }
    }
}

@Composable
private fun AuroraLayer(
    backdrop: com.kyant.backdrop.backdrops.LayerBackdrop,
    accent: Color,
    isDark: Boolean,
    bgBase: Color,
    motionReduced: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop)
            .background(color = bgBase),
    )
}

@Composable
private fun DisclaimerOverlay(onAccept: () -> Unit, onExit: () -> Unit) {
    val colors = LiquidTheme.colors
    val dialogShape = remember { RoundedRectangle(28.dp) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.30f)),
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .safeDrawingPadding()
                .fillMaxWidth()
                .padding(horizontal = 26.dp)
                .drawBackdrop(
                    backdrop = LocalContentBackdrop.current!!,
                    shape = { dialogShape },
                    effects = {
                        vibrancy()
                        blur(22.dp.toPx())
                        lens(10.dp.toPx(), 20.dp.toPx(), chromaticAberration = false)
                    },
                    onDrawSurface = {
                        drawRect(
                            color = if (colors.isDark) Color(28, 32, 46).copy(alpha = 0.90f) else Color(250, 251, 255).copy(alpha = 0.92f),
                        )
                    },
                )
                .padding(22.dp),
        ) {
            BasicText(
                LegalCopy.FIRST_LAUNCH_TITLE,
                style = TextStyle(color = colors.text1, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
            Spacer(Modifier.height(14.dp))
            BasicText(
                LegalCopy.FIRST_LAUNCH_BODY,
                style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(colors.innerFillStrong)
                        .clickable(role = Role.Button, onClick = onExit),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("退出", style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                }
                Box(
                    modifier = Modifier
                        .weight(1.5f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(colors.accent)
                        .clickable(role = Role.Button, onClick = onAccept),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("同意并继续", style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                }
            }
        }
    }
}
