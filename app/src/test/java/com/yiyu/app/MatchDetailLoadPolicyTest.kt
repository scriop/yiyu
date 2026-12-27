package com.yiyu.app

import com.yiyu.app.ui.state.initialInsightsReady
import com.yiyu.app.ui.state.initialSummaryLoading
import com.yiyu.app.ui.state.shouldReplaceLast5Games
import com.yiyu.app.ui.state.shouldReplaceLeadersOrProfiles
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchDetailLoadPolicyTest {

    @Test
    fun seededSummarySkipsLoadingSkeletonEvenWithEspnSource() {
        assertTrue(initialSummaryLoading(summarySeeded = false, hasEspnSource = true))
        assertFalse(initialSummaryLoading(summarySeeded = true, hasEspnSource = true))
        assertFalse(initialSummaryLoading(summarySeeded = false, hasEspnSource = false))
    }

    @Test
    fun insightsReadyImmediatelyWhenAnySeededCacheExistsOrNonNba() {
        assertTrue(initialInsightsReady(isNba = false, leadersSeeded = false, profilesSeeded = false, last5Count = 0))
        assertTrue(initialInsightsReady(isNba = true, leadersSeeded = true, profilesSeeded = false, last5Count = 0))
        assertTrue(initialInsightsReady(isNba = true, leadersSeeded = false, profilesSeeded = true, last5Count = 0))
        assertTrue(initialInsightsReady(isNba = true, leadersSeeded = false, profilesSeeded = false, last5Count = 3))
        assertFalse(initialInsightsReady(isNba = true, leadersSeeded = false, profilesSeeded = false, last5Count = 0))
    }

    @Test
    fun backgroundRefreshNeverWipesExistingCardsOnEmptyResult() {
        assertTrue(shouldReplaceLast5Games(cachedCount = 5, fetchedCount = 5))
        assertFalse(shouldReplaceLast5Games(cachedCount = 5, fetchedCount = 0))
        assertTrue(shouldReplaceLast5Games(cachedCount = 0, fetchedCount = 0))

        assertTrue(shouldReplaceLeadersOrProfiles(hasCachedContent = true, fetchedHasContent = true))
        assertFalse(shouldReplaceLeadersOrProfiles(hasCachedContent = true, fetchedHasContent = false))
        assertTrue(shouldReplaceLeadersOrProfiles(hasCachedContent = false, fetchedHasContent = false))
    }
}
