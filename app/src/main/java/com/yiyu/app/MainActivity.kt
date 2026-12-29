package com.yiyu.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.WindowCompat
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.remind.TradeAlertManager
import com.yiyu.app.ui.navigation.MatchDetailRoute

class MainActivity : ComponentActivity() {
    private val externalMatchRoute = mutableStateOf<MatchDetailRoute?>(null)
    private val externalTradeTab = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        externalMatchRoute.value = parseRouteFromIntent(intent)
        externalTradeTab.value = parseTradeTabFromIntent(intent)
        val app = application as HuJrsApp
        setContent {
            AppRoot(repo = app.repository, externalMatchRoute = externalMatchRoute, externalTradeTab = externalTradeTab)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseRouteFromIntent(intent)?.let { externalMatchRoute.value = it }
        parseTradeTabFromIntent(intent)?.let { externalTradeTab.value = it }
    }

    private fun parseTradeTabFromIntent(i: Intent?): Int? {
        val v = i?.getIntExtra(TradeAlertManager.EXTRA_OPEN_TRADE_TAB, -1) ?: -1
        return if (v in 0..2) v else null
    }

    private fun parseRouteFromIntent(i: Intent?): MatchDetailRoute? {
        val raw = i?.getStringExtra(MatchReminderManager.EXTRA_ROUTE_JSON) ?: return null
        return MatchReminderManager.decodeRoute(raw)
    }
}
