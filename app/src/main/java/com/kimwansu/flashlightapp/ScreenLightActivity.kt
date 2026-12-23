package com.kimwansu.flashlightapp

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * 화면 조명: 화면 밝기를 100%(1.0f)로 올리고 하얀(또는 따뜻한) 불빛을 화면 가득 비춘다.
 * - 시스템 밝기 설정은 건드리지 않고 이 창의 밝기만 1.0f로 올린다(나가면 자동으로 원래대로).
 * - 종료 시 창 밝기/화면 켜짐 유지를 원래 값으로 되돌린다.
 */
class ScreenLightActivity : AppCompatActivity() {

    private lateinit var root: View
    private lateinit var controlsBar: LinearLayout
    private lateinit var whiteButton: TextView
    private lateinit var warmButton: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var warmMode = false // 기본: 순백색
    private var controlsVisible = true
    private var originalBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE

    private val autoHide = Runnable { setControlsVisible(false) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_screen_light)

        root = findViewById(R.id.screenLightRoot)
        controlsBar = findViewById(R.id.lightControls)
        whiteButton = findViewById(R.id.btnWhite)
        warmButton = findViewById(R.id.btnWarm)

        // 원래 창 밝기를 기억해 두고 최대 밝기(1.0f)로 올린다.
        originalBrightness = window.attributes.screenBrightness
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val attrs = window.attributes
        attrs.screenBrightness = 1.0f
        window.attributes = attrs

        WindowCompat.setDecorFitsSystemWindows(window, false)
        applySystemBarInsets()
        hideSystemBars()

        root.setOnClickListener { setControlsVisible(!controlsVisible) }
        whiteButton.setOnClickListener {
            warmMode = false
            applyColor()
            restartAutoHide()
        }
        warmButton.setOnClickListener {
            warmMode = true
            applyColor()
            restartAutoHide()
        }
        findViewById<View>(R.id.btnClose).setOnClickListener { finish() }

        applyColor()
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        setControlsVisible(true)
        restartAutoHide()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onDestroy() {
        handler.removeCallbacks(autoHide)
        // 창 밝기와 화면 켜짐 유지를 원래대로 되돌린다.
        val attrs = window.attributes
        attrs.screenBrightness = originalBrightness
        window.attributes = attrs
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onDestroy()
    }

    /**
     * 시스템 바(스와이프로 잠깐 나타날 때 포함)와 디스플레이 컷아웃 인셋만큼 여백을 줘서
     * 하단 조절 버튼이 내비게이션 바·컷아웃에 가리지 않게 한다.
     */
    private fun applySystemBarInsets() {
        val baseLeft = root.paddingLeft
        val baseTop = root.paddingTop
        val baseRight = root.paddingRight
        val baseBottom = root.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, windowInsets ->
            val bars = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            root.setPadding(
                baseLeft + bars.left,
                baseTop + bars.top,
                baseRight + bars.right,
                baseBottom + bars.bottom
            )
            windowInsets
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun hideSystemBars() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun applyColor() {
        // 순백색(#FFFFFF) / 밝은 따뜻한 흰색(#FFF4DC)
        root.setBackgroundColor(if (warmMode) 0xFFFFF4DC.toInt() else 0xFFFFFFFF.toInt())
        warmButton.isSelected = warmMode
        whiteButton.isSelected = !warmMode
    }

    private fun setControlsVisible(visible: Boolean) {
        controlsVisible = visible
        controlsBar.animate().cancel()
        if (visible) {
            controlsBar.visibility = View.VISIBLE
            controlsBar.animate().alpha(1f).setDuration(180L).start()
            restartAutoHide()
        } else {
            handler.removeCallbacks(autoHide)
            controlsBar.animate().alpha(0f).setDuration(180L)
                .withEndAction { controlsBar.visibility = View.GONE }
                .start()
        }
    }

    private fun restartAutoHide() {
        handler.removeCallbacks(autoHide)
        handler.postDelayed(autoHide, 4000L)
    }
}
