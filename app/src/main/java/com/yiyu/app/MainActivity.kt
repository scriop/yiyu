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
import com.yiyu.app.ui.navigation.MatchDetailRoute

class MainActivity : ComponentActivity() {
    private val externalMatchRoute = mutableStateOf<MatchDetailRoute?>(null)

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
        val app = application as HuJrsApp
        setContent {
            AppRoot(repo = app.repository, externalMatchRoute = externalMatchRoute)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseRouteFromIntent(intent)?.let { externalMatchRoute.value = it }
    }

    private fun parseRouteFromIntent(i: Intent?): MatchDetailRoute? {
        val raw = i?.getStringExtra(MatchReminderManager.EXTRA_ROUTE_JSON) ?: return null
        return MatchReminderManager.decodeRoute(raw)
    }
}
