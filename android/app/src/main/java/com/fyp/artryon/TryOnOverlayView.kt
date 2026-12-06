package com.fyp.artryon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Draws the selected garment on top of the camera preview.
 *
 * How it stays on the body:
 *  1. Pose landmarks (shoulders, hips, knees, ankles) are smoothed with a One Euro filter.
 *  2. They define a 4-corner quad for the garment (see [buildQuad]).
 *  3. The garment bitmap is bent onto that quad with drawBitmapMesh, so it tilts, scales,
 *     and narrows when you turn - instead of staying a flat sticker.
 *
 * Landmark callbacks arrive on a background thread; drawing happens on the UI thread.
 */
class TryOnOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    /** Called (on a background thread) when the hint text changes. null = hide hint. */
    var onStatus: ((String?) -> Unit)? = null

    @Volatile private var cloth: Cloth? = null
    private var bitmap: Bitmap? = null

    /** TL, TR, BR, BL corners in view pixels: x0,y0,x1,y1,... */
    @Volatile private var quad: FloatArray? = null

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val verts = FloatArray((GRID + 1) * (GRID + 1) * 2)

    private val fx = Array(33) { OneEuroFilter() }
    private val fy = Array(33) { OneEuroFilter() }
    private val pts = Array(33) { PointF() }
    private var lastStatus: String? = "init"

    // ---- UI-thread API -------------------------------------------------------------------

    fun setCloth(c: Cloth, bmp: Bitmap) {
        cloth = c
        bitmap = bmp
        quad = null
        postInvalidate()
    }

    fun reset() {
        resetFilters()
        quad = null
        postInvalidate()
    }

    // ---- Called from the MediaPipe thread -------------------------------------------------

    fun onLandmarks(lms: List<NormalizedLandmark>?, imgW: Int, imgH: Int) {
        val c = cloth ?: return
        val vw = width.toFloat()
        val vh = height.toFloat()
        if (vw == 0f || vh == 0f || imgW == 0 || imgH == 0) return

        if (lms == null || lms.size < 33) {
            resetFilters()
            quad = null
            setStatus("Stand in front of the camera")
            postInvalidate()
            return
        }

        val need = when (c.category) {
            "bottom" -> BOTTOM_IDX
            "dress" -> DRESS_IDX
            else -> TOP_IDX
        }
        if (need.any { lms[it].visibility().orElse(0f) < MIN_VISIBILITY }) {
            resetFilters()
            quad = null
            setStatus(
                if (c.category == "top") "Show your shoulders and hips"
                else "Step back - show your full body"
            )
            postInvalidate()
            return
        }

        // Landmark (normalized) -> view pixels, same as PreviewView's FILL_CENTER scaling.
        val scale = max(vw / imgW, vh / imgH)
        val offX = (vw - imgW * scale) / 2f
        val offY = (vh - imgH * scale) / 2f
        val t = SystemClock.uptimeMillis() / 1000.0
        for (i in need) {
            val x = fx[i].filter(lms[i].x().toDouble(), t)
            val y = fy[i].filter(lms[i].y().toDouble(), t)
            pts[i].set((x * imgW * scale + offX).toFloat(), (y * imgH * scale + offY).toFloat())
        }

        val q = buildQuad(c)
        quad = q
        setStatus(if (q == null) "Hold still..." else null)
        postInvalidate()
    }

    // ---- Geometry -------------------------------------------------------------------------

    private data class Vec(val x: Float, val y: Float) {
        operator fun plus(o: Vec) = Vec(x + o.x, y + o.y)
        operator fun minus(o: Vec) = Vec(x - o.x, y - o.y)
        operator fun times(k: Float) = Vec(x * k, y * k)
        fun len() = sqrt(x * x + y * y)
    }

    private fun v(i: Int) = Vec(pts[i].x, pts[i].y)
    private fun mid(a: Vec, b: Vec) = (a + b) * 0.5f

    /**
     * Garment corners from body landmarks.
     *  top    : shoulders -> hips
     *  bottom : hips      -> ankles
     *  dress  : shoulders -> knees
     * "Across" vectors (left->right on screen) give the width at the top and bottom edge.
     * When you turn sideways the shoulders/hips get closer on screen, so the garment narrows
     * by itself; a minimum width keeps it from collapsing into a line.
     */
    private fun buildQuad(c: Cloth): FloatArray? {
        // Screen-left/right must not depend on MediaPipe's anatomical left/right labels.
        val flip = if (c.category == "bottom") pts[23].x > pts[24].x else pts[11].x > pts[12].x
        fun l(base: Int) = v(if (flip) base + 1 else base)
        fun r(base: Int) = v(if (flip) base else base + 1)

        val topAnchor: Vec
        val botAnchor: Vec
        val topAcross: Vec
        val botAcross: Vec

        when (c.category) {
            "bottom" -> {
                val hip = r(23) - l(23)
                val ank = r(27) - l(27)
                topAnchor = mid(l(23), r(23))
                botAnchor = mid(l(27), r(27))
                topAcross = hip
                botAcross = hip * 0.7f + ank * 0.3f
            }
            "dress" -> {
                val sh = r(11) - l(11)
                val hip = r(23) - l(23)
                topAnchor = mid(l(11), r(11))
                botAnchor = mid(l(25), r(25))
                topAcross = sh
                botAcross = hip * 1.2f
            }
            else -> { // top
                val sh = r(11) - l(11)
                val hip = r(23) - l(23)
                topAnchor = mid(l(11), r(11))
                botAnchor = mid(l(23), r(23))
                topAcross = sh
                botAcross = sh * 0.6f + hip * 0.4f
            }
        }

        val axis = botAnchor - topAnchor
        val axisLen = axis.len()
        if (axisLen < 20f) return null // body too small / too far away

        val minRatio = when (c.category) {
            "bottom" -> 0.08f
            "dress" -> 0.12f
            else -> 0.16f
        }
        val ta = floorAcross(topAcross, axis, axisLen * minRatio)
        val ba = floorAcross(botAcross, axis, axisLen * minRatio)

        val topC = topAnchor - axis * c.topExtend
        val botC = botAnchor + axis * c.bottomExtend
        val half = c.widthScale / 2f

        val tl = topC - ta * half
        val tr = topC + ta * half
        val br = botC + ba * half
        val bl = botC - ba * half
        return floatArrayOf(tl.x, tl.y, tr.x, tr.y, br.x, br.y, bl.x, bl.y)
    }

    private fun floorAcross(across: Vec, axis: Vec, minLen: Float): Vec {
        val len = across.len()
        if (len >= minLen) return across
        return if (len > 1e-3f) {
            across * (minLen / len)
        } else {
            // perfectly sideways: point "right" relative to the body axis
            val axisLen = axis.len()
            Vec(axis.y / axisLen * minLen, -axis.x / axisLen * minLen)
        }
    }

    // ---- Drawing --------------------------------------------------------------------------

    override fun onDraw(canvas: Canvas) {
        val bmp = bitmap ?: return
        val q = quad ?: return

        // Bilinear grid between the 4 corners -> the bitmap follows a trapezoid, not a rectangle.
        var k = 0
        for (j in 0..GRID) {
            val tv = j / GRID.toFloat()
            for (i in 0..GRID) {
                val tu = i / GRID.toFloat()
                val topX = q[0] + (q[2] - q[0]) * tu
                val topY = q[1] + (q[3] - q[1]) * tu
                val botX = q[6] + (q[4] - q[6]) * tu
                val botY = q[7] + (q[5] - q[7]) * tu
                verts[k++] = topX + (botX - topX) * tv
                verts[k++] = topY + (botY - topY) * tv
            }
        }
        canvas.drawBitmapMesh(bmp, GRID, GRID, verts, 0, null, 0, paint)
    }

    // ---- Helpers --------------------------------------------------------------------------

    private fun resetFilters() {
        fx.forEach { it.reset() }
        fy.forEach { it.reset() }
    }

    private fun setStatus(msg: String?) {
        if (msg != lastStatus) {
            lastStatus = msg
            onStatus?.invoke(msg)
        }
    }

    companion object {
        private const val GRID = 12
        private const val MIN_VISIBILITY = 0.4f

        // MediaPipe pose landmark indices: 11/12 shoulders, 23/24 hips, 25/26 knees, 27/28 ankles
        private val TOP_IDX = intArrayOf(11, 12, 23, 24)
        private val BOTTOM_IDX = intArrayOf(23, 24, 27, 28)
        private val DRESS_IDX = intArrayOf(11, 12, 23, 24, 25, 26)
    }
}
