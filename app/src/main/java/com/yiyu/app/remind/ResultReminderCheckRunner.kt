package com.yiyu.app.remind

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.yiyu.app.MainActivity
import com.yiyu.app.R
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.ui.liquidglass.AccentPresets
import com.yiyu.app.ui.navigation.MatchDetailRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

object ResultReminderCheckRunner {
    data class ForegroundCheckOutcome(val checked: Int, val finished: Int)

    private val mutex = Mutex()

    @Volatile
    private var lastAutoAtMs: Long = 0L

    suspend fun runForegroundCheck(context: Context, manual: Boolean = false): ForegroundCheckOutcome =
        withContext(Dispatchers.IO) {
            if (!mutex.tryLock()) return@withContext ForegroundCheckOutcome(0, 0)
            try {
                val startNow = System.currentTimeMillis()
                if (!manual && startNow - lastAutoAtMs < 60_000L) {
                    return@withContext ForegroundCheckOutcome(0, 0)
                }
                if (!manual) lastAutoAtMs = startNow
                val app = context.applicationContext as? com.yiyu.app.HuJrsApp
                    ?: return@withContext ForegroundCheckOutcome(0, 0)
                val repo = app.repository
                val store = repo.settingsStore
                var checked = 0
                var finished = 0
                val targets = MatchResultReminderLogic.selectForegroundCheckItems(
                    MatchResultReminderManager.storedItems(store),
                    System.currentTimeMillis(),
                    manual,
                    5,
                )
                for (cand in targets) {
                    val nowMs = System.currentTimeMillis()
                    val fresh = MatchResultReminderManager.storedItems(store).firstOrNull { it.id == cand.id } ?: continue
                    if (nowMs >= fresh.expireAtMs) {
                        MatchResultReminderManager.removeStored(store, fresh.id)
                        continue
                    }
                    val route = MatchReminderManager.decodeRoute(fresh.routeJson)
                    if (route == null) {
                        MatchResultReminderManager.removeStored(store, fresh.id)
                        continue
                    }
                    checked++
                    val snap = try {
                        withTimeoutOrNull(14_000L) {
                            queryScore(repo, route)
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Exception) {
                        null
                    }
                    if (snap != null) {
                        if (MatchResultReminderManager.storedItems(store).none { it.id == fresh.id }) continue
                        MatchResultReminderManager.removeStored(store, fresh.id)
                        postResultNotification(context.applicationContext, fresh, route, snap)
                        finished++
                    } else {
                        if (MatchResultReminderManager.storedItems(store).none { it.id == fresh.id }) continue
                        val next = MatchResultReminderLogic.nextCheckAtMs(System.currentTimeMillis(), fresh.expireAtMs)
                        if (next != null) {
                            MatchResultReminderManager.schedule(context.applicationContext, store, fresh.copy(triggerAtMs = next))
                        } else {
                            MatchResultReminderManager.removeStored(store, fresh.id)
                        }
                    }
                }
                ForegroundCheckOutcome(checked, finished)
            } finally {
                mutex.unlock()
            }
        }

    private suspend fun queryScore(repo: AppRepository, route: MatchDetailRoute): MatchResultReminderLogic.ResultScoreSnapshot? {
        if (route.isNba || route.leaguePath == "basketball/nba") {
            val merged = coroutineScope {
                val deferred = listOf(0, -1, 1).map { off ->
                    async {
                        try {
                            repo.loadNbaScoreboardEventsForResultCheck(MatchResultReminderLogic.etDateKeyOf(route.startTimeMs, off))
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (e: Exception) {
                            emptyList()
                        }
                    }
                }
                deferred.map { it.await() }.flatten().distinctBy { it.eventId }
            }
            return MatchResultReminderLogic.findFinishedNbaScore(
                merged,
                route.eventId,
                route.startTimeMs,
                route.homeName,
                route.awayName,
            )
        }
        val m = try {
            repo.findScheduledMatchForReminder(route.matchId, route.leaguePath)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            null
        }
        if (m == null || m.status != MatchStatus.FINISHED) return null
        val hs = m.home.score
        val ascore = m.away.score
        if (hs != null && ascore != null) {
            return MatchResultReminderLogic.ResultScoreSnapshot(hs, ascore, m.homeLinescores, m.awayLinescores)
        }
        return null
    }

    private suspend fun postResultNotification(
        context: Context,
        item: MatchResultReminderItem,
        route: MatchDetailRoute,
        snap: MatchResultReminderLogic.ResultScoreSnapshot,
    ) {
        val store = (context.applicationContext as? com.yiyu.app.HuJrsApp)?.repository?.settingsStore
        val content = MatchResultReminderLogic.buildContent(
            homeName = item.homeName.ifBlank { route.homeName },
            awayName = item.awayName.ifBlank { route.awayName },
            leagueLabel = route.leagueName.ifBlank { route.leagueIntro },
            homeScore = snap.home,
            awayScore = snap.away,
            homeLines = snap.homeLines,
            awayLines = snap.awayLines,
        )
        val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val granted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (enabled && granted) {
            MatchResultReminderManager.ensureChannel(context)
            val updatedRoute = route.copy(
                status = MatchStatus.FINISHED.name,
                statusDesc = "已结束",
                homeScore = snap.home,
                awayScore = snap.away,
                liveStageText = null,
                homeLinescores = snap.homeLines,
                awayLinescores = snap.awayLines,
            )
            val notifyId = item.id.hashCode()
            val tapIntent = PendingIntent.getActivity(
                context,
                notifyId,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(MatchReminderManager.EXTRA_ROUTE_JSON, MatchReminderManager.encodeRoute(updatedRoute))
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val largeIcon = runCatching {
                NotificationBadgeBitmap.loadCompositeBadge(context, route.homeLogo, route.awayLogo)
            }.getOrNull()
            val accentIdx = store?.settings?.value?.accentIndex ?: 0
            val accentColorInt = AccentPresets.getOrNull(accentIdx)?.hexLong?.toInt() ?: 0xFFF04444.toInt()

            val builder = NotificationCompat.Builder(context, MatchResultReminderManager.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_small)
                .setColor(accentColorInt)
                .setContentTitle(content.title)
                .setContentText(content.contentText)
                .setSubText(content.subText)
                .setShowWhen(false)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content.bigText).setSummaryText(content.summaryText))
                .setContentIntent(tapIntent)
            if (largeIcon != null) builder.setLargeIcon(largeIcon)
            runCatching {
                (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(item.id.hashCode(), builder.build())
            }
        }
    }
}
