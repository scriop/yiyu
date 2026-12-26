package com.yiyu.app.remind

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import coil3.BitmapImage
import coil3.Image
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot
import kotlin.math.min

object NotificationBadgeBitmap {
    const val CANVAS = 192
    const val BADGE_R = 44f
    const val HOME_CX = 62f
    const val HOME_CY = 62f
    const val AWAY_CX = 130f
    const val AWAY_CY = 130f

    const val SINGLE_CX = 96f
    const val SINGLE_CY = 96f
    const val SINGLE_R = 74f

    private const val RING_STROKE = 2.5f
    private const val LOGO_INSET = 6f
    private const val LOGO_TIMEOUT_MS = 2_000L

    fun centerDistance(): Float = hypot(AWAY_CX - HOME_CX, AWAY_CY - HOME_CY)

    fun maxOuterRadiusFromCenter(): Float = maxOf(
        hypot(HOME_CX - CANVAS / 2f, HOME_CY - CANVAS / 2f) + BADGE_R,
        hypot(AWAY_CX - CANVAS / 2f, AWAY_CY - CANVAS / 2f) + BADGE_R,
    )

    fun badgesDoNotOverlap(): Boolean = centerDistance() >= 2f * BADGE_R

    fun allInsideInscribedCircle(): Boolean = maxOuterRadiusFromCenter() <= CANVAS / 2f

    fun singleBadgeInsideSafeCircle(): Boolean =
        SINGLE_R <= CANVAS / 2f && hypot(SINGLE_CX - CANVAS / 2f, SINGLE_CY - CANVAS / 2f) + SINGLE_R <= CANVAS / 2f

    fun logoFitRect(cx: Float, cy: Float, innerR: Float, imgW: Int, imgH: Int): FloatArray {
        val box = 2f * innerR
        val w = imgW.coerceAtLeast(1).toFloat()
        val h = imgH.coerceAtLeast(1).toFloat()
        val scale = min(box / w, box / h)
        val dw = w * scale
        val dh = h * scale
        val left = cx - dw / 2f
        val top = cy - dh / 2f
        return floatArrayOf(left, top, left + dw, top + dh)
    }

    fun normalizeLogoUrl(raw: String?): String? {
        val s = raw?.trim().orEmpty()
        return when {
            s.startsWith("http://") -> "https://" + s.removePrefix("http://")
            s.startsWith("https://") -> s
            else -> null
        }
    }

    suspend fun loadCompositeBadge(context: Context, homeUrl: String?, awayUrl: String?): Bitmap? {
        val hu = normalizeLogoUrl(homeUrl)
        val au = normalizeLogoUrl(awayUrl)
        if (hu == null && au == null) return null
        val appContext = context.applicationContext
        val pair: Pair<Image?, Image?> = withTimeoutOrNull(LOGO_TIMEOUT_MS) {
            coroutineScope {
                val dh = async { hu?.let { loadOne(appContext, it) } }
                val da = async { au?.let { loadOne(appContext, it) } }
                dh.await() to da.await()
            }
        } ?: Pair<Image?, Image?>(null, null)
        val homeImg = pair.first
        val awayImg = pair.second
        if (homeImg == null && awayImg == null) return null

        val bm = Bitmap.createBitmap(CANVAS, CANVAS, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bm)
        if (homeImg != null && awayImg != null) {
            drawBadge(canvas, homeImg, HOME_CX, HOME_CY, BADGE_R)
            drawBadge(canvas, awayImg, AWAY_CX, AWAY_CY, BADGE_R)
        } else {
            drawBadge(canvas, homeImg ?: awayImg!!, SINGLE_CX, SINGLE_CY, SINGLE_R)
        }
        return bm
    }

    private suspend fun loadOne(context: Context, url: String): Image? {
        return try {
            val result = SingletonImageLoader.get(context).execute(
                ImageRequest.Builder(context).data(url).size(256).build()
            )
            (result as? SuccessResult)?.image
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    private fun drawBadge(canvas: Canvas, image: Image, cx: Float, cy: Float, r: Float) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDE3EC")
            style = Paint.Style.STROKE
            strokeWidth = RING_STROKE
        }
        val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawCircle(cx, cy, r, fillPaint)

        val innerR = r - LOGO_INSET
        val fit = logoFitRect(cx, cy, innerR, image.width, image.height)
        val clipPath = Path().apply { addCircle(cx, cy, innerR, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)
        if (image is BitmapImage) {
            canvas.drawBitmap(image.bitmap, null, RectF(fit[0], fit[1], fit[2], fit[3]), logoPaint)
        } else if (image.width > 0 && image.height > 0) {
            canvas.translate(fit[0], fit[1])
            canvas.scale((fit[2] - fit[0]) / image.width, (fit[3] - fit[1]) / image.height)
            image.draw(canvas)
        }
        canvas.restore()

        canvas.drawCircle(cx, cy, r - RING_STROKE / 2f, ringPaint)
    }
}
