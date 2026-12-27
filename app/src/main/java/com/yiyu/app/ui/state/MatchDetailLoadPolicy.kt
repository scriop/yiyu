package com.yiyu.app.ui.state

fun initialSummaryLoading(summarySeeded: Boolean, hasEspnSource: Boolean): Boolean =
    !summarySeeded && hasEspnSource

fun initialInsightsReady(isNba: Boolean, leadersSeeded: Boolean, profilesSeeded: Boolean, last5Count: Int): Boolean =
    !isNba || leadersSeeded || profilesSeeded || last5Count > 0

fun shouldReplaceLast5Games(cachedCount: Int, fetchedCount: Int): Boolean = fetchedCount > 0 || cachedCount == 0

fun shouldReplaceLeadersOrProfiles(hasCachedContent: Boolean, fetchedHasContent: Boolean): Boolean =
    fetchedHasContent || !hasCachedContent
