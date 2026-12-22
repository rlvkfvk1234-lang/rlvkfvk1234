package com.kimwansu.alarmapp

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** 밝고 산뜻한 크림/코랄 팔레트 (어두운 테마 없음). */
object Palette {
    val BG: Int = 0xFFFFFBF2.toInt()
    val CARD: Int = 0xFFFFFFFF.toInt()
    val ACCENT: Int = 0xFFFF5A3C.toInt()
    val ACCENT_SOFT: Int = 0xFFFFE7DE.toInt()
    val TEXT: Int = 0xFF23212B.toInt()
    val TEXT_SUB: Int = 0xFF857F76.toInt()
    val HINT: Int = 0xFFB8B0A4.toInt()
    val SOFT: Int = 0xFFFFF0D9.toInt()
    val CHIP_OFF: Int = 0xFFF1ECE2.toInt()
    val STROKE: Int = 0xFFF0E6D8.toInt()
    val OFF_TRACK: Int = 0xFFD8D2C8.toInt()
    val ON_TRACK: Int = 0xFFFFB8A8.toInt()
    val BANNER: Int = 0xFFFFEFD6.toInt()
    val BANNER_STROKE: Int = 0xFFF5D9A8.toInt()
    val BANNER_TEXT: Int = 0xFF6B4A12.toInt()
    val WHITE: Int = 0xFFFFFFFF.toInt()
    val DIVIDER: Int = 0xFFF1ECE2.toInt()
}

fun Context.dp(dp: Int): Int = (dp * resources.displayMetrics.density + 0.5f).toInt()

fun Context.rounded(color: Int, radiusDp: Int, strokeColor: Int? = null, strokeDp: Int = 0): GradientDrawable {
    val d = GradientDrawable()
    d.shape = GradientDrawable.RECTANGLE
    d.cornerRadius = dp(radiusDp).toFloat()
    d.setColor(color)
    if (strokeColor != null && strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor)
    return d
}

fun Context.ripple(bg: Drawable, rippleColor: Int): Drawable =
    RippleDrawable(ColorStateList.valueOf(rippleColor), bg, null)

fun Context.textView(text: String, sizeSp: Float, color: Int, bold: Boolean = false): TextView {
    val tv = TextView(this)
    tv.text = text
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    tv.setTextColor(color)
    tv.setTypeface(Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL))
    tv.includeFontPadding = false
    return tv
}

/** 가로/세로 여백용 빈 뷰. weight > 0 이면 남는 공간을 차지한다. */
fun Context.spacer(heightDp: Int = 0, weight: Float = 0f): View {
    val v = View(this)
    val p = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        if (heightDp > 0) dp(heightDp) else 0
    )
    if (weight > 0f) p.weight = weight
    v.layoutParams = p
    return v
}

/**
 * targetSdk 35+ 의 엣지투엣지(전체 화면 그리기)에 맞춰 시스템 바·키보드만큼 안쪽 여백을 준다.
 * 밝은 배경이므로 상태바/내비게이션 아이콘도 어둡게 설정한다.
 */
fun applyEdgeToEdge(activity: Activity, root: View) {
    WindowCompat.setDecorFitsSystemWindows(activity.window, false)
    val controller = WindowInsetsControllerCompat(activity.window, activity.window.decorView)
    controller.isAppearanceLightStatusBars = true
    controller.isAppearanceLightNavigationBars = true
    ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
        v.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
        insets
    }
}
