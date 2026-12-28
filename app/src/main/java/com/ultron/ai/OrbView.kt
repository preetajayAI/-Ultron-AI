package com.ultron.ai

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*

/** लाल अल्ट्रॉन ऑर्ब: चमकता कोर, जालीदार गोला, घूमती सुनहरी रिंग */
class OrbView(context: Context) : View(context) {
    /** 0 = शांत, 1 = सुन/बोल रहा है */
    var energy = 0f
    private var level = 0f
    private var t = 0f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        level += (energy - level) * 0.08f
        t += 0.012f + level * 0.03f
        val cx = width / 2f
        val cy = height / 2f
        val s = min(width, height) / 2f
        val pulse = 1f + sin(t * 6) * (0.015f + level * 0.05f)
        val r = s * 0.55f * pulse

        // बाहरी चमक
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(cx, cy, s,
            intArrayOf(0xCCFF3B30.toInt(), 0x55B0121B, 0x00000000),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, s, p)
        p.shader = null

        // घूमता हुआ 3D जालीदार गोला
        val pts = Array(60) { i ->
            val y = 1f - 2f * (i + 0.5f) / 60
            val rad = sqrt(1f - y * y)
            val a = i * 2.39996f + t
            floatArrayOf(cos(a) * rad, y, sin(a) * rad)
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.006f
        p.color = 0x88FF8A80.toInt()
        for (i in pts.indices) for (j in i + 1 until pts.size) {
            val a = pts[i]; val b = pts[j]
            val d = (a[0]-b[0]).pow(2) + (a[1]-b[1]).pow(2) + (a[2]-b[2]).pow(2)
            if (d < 0.2f) c.drawLine(cx + a[0]*r, cy + a[1]*r, cx + b[0]*r, cy + b[1]*r, p)
        }
        p.style = Paint.Style.FILL
        p.color = 0xFFFFD0C8.toInt()
        for (a in pts) c.drawCircle(cx + a[0]*r, cy + a[1]*r, s * 0.008f * (a[2] + 2), p)

        // सुनहरी रिंग और उन पर घूमते बिंदु
        listOf(-32f, 32f, 0f, 90f).forEachIndexed { i, tilt ->
            c.save()
            c.rotate(tilt + sin(t + i) * 6, cx, cy)
            val w = s * 0.82f
            val h = s * (if (i == 3) 0.6f else 0.24f)
            p.style = Paint.Style.STROKE
            p.strokeWidth = s * 0.014f
            p.color = if (i == 2) 0x99FF8A65.toInt() else 0xEEFFB74D.toInt()
            c.drawOval(cx - w, cy - h, cx + w, cy + h, p)
            val a = t * (2 + i * 0.4f) + i * 1.7f
            p.style = Paint.Style.FILL
            p.color = Color.WHITE
            c.drawCircle(cx + cos(a) * w, cy + sin(a) * h, s * 0.03f, p)
            c.restore()
        }

        // कोर
        p.shader = RadialGradient(cx, cy, s * 0.22f * pulse,
            intArrayOf(Color.WHITE, 0xFFFF5A45.toInt(), 0x00FF0000),
            floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, s * 0.22f * pulse, p)
        p.shader = null
        postInvalidateOnAnimation()
    }
}
