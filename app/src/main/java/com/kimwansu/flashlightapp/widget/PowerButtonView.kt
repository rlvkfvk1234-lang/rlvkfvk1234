package com.kimwansu.flashlightapp.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator

/**
 * 큰 중앙 전원 버튼.
 * 꺼짐: 짙은 네이비 원판 + 흰 전원 아이콘(고대비)
 * 켜짐: 순백색 원판 + 짙은 아이콘 + 바깥으로 번지는 밝은 백색 빛무리
 */
class PowerButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var isOn = false
    private var glowProgress = 0f
    private var pressProgress = 0f
    private var glowAnimator: ValueAnimator? = null

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val discPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.WHITE
    }
    private val arcRect = RectF()
    private val density = resources.displayMetrics.density

    private val colorOffTop = Color.parseColor("#3C4760")
    private val colorOffBottom = Color.parseColor("#222A3A")
    private val colorOnTop = Color.parseColor("#FFFFFF")
    private val colorOnBottom = Color.parseColor("#E2EAF4")
    private val ringOff = Color.parseColor("#D5DCE6")
    private val ringOn = Color.parseColor("#8FB0D6")
    private val innerRingOff = Color.parseColor("#E3E8EF")
    private val innerRingOn = Color.parseColor("#B9CCE2")
    private val colorIconOn = Color.parseColor("#1E2633")

    // 그리기 중 할당을 피하려고 크기가 정해질 때 한 번만 만든다.
    private var cx = 0f
    private var cy = 0f
    private var baseR = 0f
    private var glowShader: RadialGradient? = null
    private var discShaderOff: LinearGradient? = null
    private var discShaderOn: LinearGradient? = null

    init {
        isClickable = true
        isFocusable = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cx = w / 2f
        cy = h / 2f
        baseR = minOf(w, h) * 0.5f
        if (baseR <= 0f) return
        val maxDiscR = baseR * 0.62f
        glowShader = RadialGradient(
            cx, cy, baseR,
            intArrayOf(
                Color.argb(190, 255, 255, 255),
                Color.argb(110, 225, 238, 255),
                Color.argb(0, 200, 225, 255)
            ),
            floatArrayOf(0.30f, 0.66f, 1f),
            Shader.TileMode.CLAMP
        )
        discShaderOff = LinearGradient(
            cx, cy - maxDiscR, cx, cy + maxDiscR,
            colorOffTop, colorOffBottom, Shader.TileMode.CLAMP
        )
        discShaderOn = LinearGradient(
            cx, cy - maxDiscR, cx, cy + maxDiscR,
            colorOnTop, colorOnBottom, Shader.TileMode.CLAMP
        )
    }

    fun setOn(on: Boolean, animate: Boolean = true) {
        if (isOn == on && glowAnimator?.isRunning != true) {
            glowProgress = if (on) 1f else 0f
            invalidate()
            return
        }
        isOn = on
        glowAnimator?.cancel()
        val target = if (on) 1f else 0f
        if (!animate) {
            glowProgress = target
            invalidate()
            return
        }
        glowAnimator = ValueAnimator.ofFloat(glowProgress, target).apply {
            duration = 260L
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                glowProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (baseR <= 0f) return
        val discR = baseR * 0.62f * (1f - 0.045f * pressProgress)
        val g = glowProgress

        // 켜졌을 때 바깥으로 번지는 밝은 빛무리
        val glow = glowShader
        if (g > 0.01f && glow != null) {
            glowPaint.shader = glow
            glowPaint.alpha = (255f * g).toInt().coerceIn(0, 255)
            canvas.drawCircle(cx, cy, baseR, glowPaint)
            glowPaint.alpha = 255
        }

        // 바깥 고리
        ringPaint.strokeWidth = 5f * density
        ringPaint.color = blend(ringOff, ringOn, g)
        canvas.drawCircle(cx, cy, baseR * 0.80f, ringPaint)

        // 안쪽 고리
        ringPaint.strokeWidth = 1.5f * density
        ringPaint.color = blend(innerRingOff, innerRingOn, g)
        canvas.drawCircle(cx, cy, baseR * 0.70f, ringPaint)

        // 원판: 꺼짐 그라디언트 위에 켜짐 그라디언트를 g 만큼 겹친다
        val offShader = discShaderOff
        val onShader = discShaderOn
        if (offShader != null && onShader != null) {
            discPaint.shader = offShader
            discPaint.alpha = 255
            canvas.drawCircle(cx, cy, discR, discPaint)
            if (g > 0.01f) {
                discPaint.shader = onShader
                discPaint.alpha = (255f * g).toInt().coerceIn(0, 255)
                canvas.drawCircle(cx, cy, discR, discPaint)
                discPaint.alpha = 255
            }
        }

        // 전원 아이콘 (위가 열린 원호 + 세로선) — 켜짐(흰 원판)에서는 짙은 색으로 뒤집는다.
        iconPaint.color = blend(Color.WHITE, colorIconOn, g)
        iconPaint.strokeWidth = discR * 0.115f
        val r = discR * 0.40f
        arcRect.set(cx - r, cy - r, cx + r, cy + r)
        canvas.drawArc(arcRect, -60f, 300f, false, iconPaint)
        canvas.drawLine(cx, cy - r * 1.32f, cx, cy - r * 0.18f, iconPaint)
    }

    private fun blend(c1: Int, c2: Int, t: Float): Int {
        val tt = t.coerceIn(0f, 1f)
        val a = (Color.alpha(c1) + (Color.alpha(c2) - Color.alpha(c1)) * tt).toInt()
        val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * tt).toInt()
        val gr = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * tt).toInt()
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * tt).toInt()
        return Color.argb(a, r, gr, b)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                animatePress(1f)
                return true
            }
            MotionEvent.ACTION_UP -> {
                animatePress(0f)
                if (isEnabled && event.x >= 0f && event.x <= width && event.y >= 0f && event.y <= height) {
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    performClick()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                animatePress(0f)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun animatePress(target: Float) {
        ValueAnimator.ofFloat(pressProgress, target).apply {
            duration = 90L
            addUpdateListener {
                pressProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }
}
