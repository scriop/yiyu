package com.yiyu.app.ui.navigation

fun shortcutMainPageIndex(action: String?, disclaimerAccepted: Boolean): Int? =
    if (disclaimerAccepted && action == "match") 1 else null

fun shortcutSecondaryRoute(action: String?, disclaimerAccepted: Boolean): YiyuNavRoute? =
    if (!disclaimerAccepted) null else when (action) {
        "search" -> SearchRoute
        "trade" -> TradeHubRoute()
        "injuries" -> InjuriesHubRoute
        else -> null
    }

fun shortcutSeedStack(action: String?, disclaimerAccepted: Boolean): List<YiyuNavRoute> {
    val top = shortcutSecondaryRoute(action, disclaimerAccepted) ?: return listOf(MainShellRoute)
    return listOf(MainShellRoute, top)
}
