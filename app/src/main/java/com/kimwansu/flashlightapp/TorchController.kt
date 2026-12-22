package com.kimwansu.flashlightapp

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi

/**
 * 카메라 플래시(토치) 제어.
 * - Android 6(API 23)+ 의 CameraManager.setTorchMode 는 CAMERA 권한이 필요 없다.
 * - Android 13(API 33)+ 에서 밝기 단계(FLASH_INFO_STRENGTH_MAXIMUM_LEVEL > 1)를 지원하면
 *   turnOnTorchWithStrengthLevel 로 켜고, 지원하지 않으면 setTorchMode 로 내려간다.
 * - 기본 밝기는 항상 최대(maxStrength).
 */
class TorchController(
    private val context: Context,
    private val listener: Listener
) {

    interface Listener {
        fun onTorchStateChanged()
        fun onFlashError(message: String)
    }

    enum class BlinkMode { OFF, SLOW, NORMAL, FAST, SOS }

    private val cameraManager =
        context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val handler = Handler(Looper.getMainLooper())

    val cameraId: String?
    val hasFlash: Boolean
    val maxStrength: Int

    var isActive: Boolean = false
        private set
    var blinkMode: BlinkMode = BlinkMode.OFF
        private set

    /** 현재 밝기 단계(1..maxStrength). 기본값은 최대. */
    var strengthLevel: Int = 1
        private set

    private var hardwareOn = false
    private var strobeRunning = false
    private var strobeIndex = 0
    private var strobeTask: Runnable? = null
    private var lastErrorMessage: String? = null
    private var callbackRegistered = false

    // 하드웨어 콜백 동기화: 빠르게 두 번 누르는 등의 경우 늦게 도착한 콜백이
    // 화면 상태를 잘못 뒤집지 않도록, 조용해진 뒤 한 번만 맞춰 본다.
    private var lastReportedHardwareOn = false
    private val reconcileRunnable = Runnable { reconcileHardwareState() }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id != cameraId) return
            hardwareOn = enabled
            lastReportedHardwareOn = enabled
            if (strobeRunning) return
            scheduleReconcile()
        }

        override fun onTorchModeUnavailable(id: String) {
            if (id != cameraId) return
            handler.removeCallbacks(reconcileRunnable)
            if (strobeRunning || isActive) {
                stopStrobe()
                isActive = false
                blinkMode = BlinkMode.OFF
                hardwareOn = false
                val msg = context.getString(R.string.msg_camera_busy)
                lastErrorMessage = msg
                listener.onFlashError(msg)
                listener.onTorchStateChanged()
            }
        }
    }

    init {
        val info = findFlashCamera()
        cameraId = info?.first
        hasFlash = cameraId != null
        maxStrength = (info?.second ?: 1).coerceAtLeast(1)
        // 밝기는 기본 최대
        strengthLevel = maxStrength
        if (hasFlash) {
            try {
                cameraManager.registerTorchCallback(torchCallback, handler)
                callbackRegistered = true
            } catch (_: Exception) {
            }
        }
    }

    val supportsBrightness: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrength > 1

    private fun findFlashCamera(): Pair<String, Int>? {
        val ids: Array<String> = try {
            cameraManager.cameraIdList
        } catch (_: Exception) {
            return null
        }
        var fallbackId: String? = null
        var fallbackLevel = 1
        for (id in ids) {
            val ch: CameraCharacteristics = try {
                cameraManager.getCameraCharacteristics(id)
            } catch (_: Exception) {
                continue
            }
            val hasTorch = try {
                ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ?: false
            } catch (_: Exception) {
                false
            }
            if (!hasTorch) continue
            val level = maxStrengthOf(ch)
            val facing = try {
                ch.get(CameraCharacteristics.LENS_FACING)
            } catch (_: Exception) {
                null
            }
            if (facing == CameraCharacteristics.LENS_FACING_BACK) return id to level
            if (fallbackId == null) {
                fallbackId = id
                fallbackLevel = level
            }
        }
        return fallbackId?.let { it to fallbackLevel }
    }

    private fun maxStrengthOf(ch: CameraCharacteristics): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            maxStrengthOfApi33(ch)
        } else {
            1
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun maxStrengthOfApi33(ch: CameraCharacteristics): Int {
        return try {
            (ch.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1).coerceAtLeast(1)
        } catch (_: Exception) {
            1
        }
    }

    /** 전원 버튼: 꺼져 있으면 최대 밝기로 켜고, 켜져 있으면 모두 끈다. */
    fun togglePower() {
        if (!hasFlash) {
            listener.onFlashError(context.getString(R.string.msg_no_flash))
            return
        }
        if (isActive) {
            turnOffAll()
        } else {
            lastErrorMessage = null
            blinkMode = BlinkMode.OFF
            if (applyHardware(true, strengthLevel)) {
                isActive = true
                hardwareOn = true
                listener.onTorchStateChanged()
            } else {
                failWith(lastErrorMessage ?: context.getString(R.string.msg_torch_generic_error))
            }
        }
    }

    /** 깜빡임 모드 선택. OFF = 깜빡임 없음(켜져 있으면 계속 켜진 상태 유지). */
    fun setBlinkMode(mode: BlinkMode) {
        if (!hasFlash) {
            listener.onFlashError(context.getString(R.string.msg_no_flash))
            return
        }
        if (mode == BlinkMode.OFF) {
            val wasBlinking = strobeRunning || blinkMode != BlinkMode.OFF
            blinkMode = BlinkMode.OFF
            stopStrobe()
            if (wasBlinking && isActive) {
                lastErrorMessage = null
                if (applyHardware(true, strengthLevel)) {
                    hardwareOn = true
                } else {
                    isActive = false
                    hardwareOn = false
                    failWith(lastErrorMessage ?: context.getString(R.string.msg_torch_generic_error))
                    return
                }
            }
            listener.onTorchStateChanged()
            return
        }
        lastErrorMessage = null
        blinkMode = mode
        isActive = true
        startStrobe(mode)
        listener.onTorchStateChanged()
    }

    fun turnOffAll() {
        stopStrobe()
        if (isActive || hardwareOn) {
            applyHardware(false, strengthLevel)
        }
        isActive = false
        hardwareOn = false
        blinkMode = BlinkMode.OFF
        listener.onTorchStateChanged()
    }

    fun setStrengthLevel(level: Int) {
        val clamped = level.coerceIn(1, maxStrength.coerceAtLeast(1))
        if (clamped == strengthLevel) return
        strengthLevel = clamped
        if (isActive && blinkMode == BlinkMode.OFF) {
            lastErrorMessage = null
            if (!applyHardware(true, strengthLevel)) {
                failWith(lastErrorMessage ?: context.getString(R.string.msg_torch_generic_error))
                return
            }
        }
        listener.onTorchStateChanged()
    }

    /** 앱이 백그라운드로 갈 때: 깜빡임은 반드시 멈춘다(깜빡이는 채로 방치하지 않음). */
    fun onAppBackground() {
        if (strobeRunning || blinkMode != BlinkMode.OFF) {
            stopStrobe()
            if (isActive || hardwareOn) {
                applyHardware(false, strengthLevel)
            }
            isActive = false
            hardwareOn = false
            blinkMode = BlinkMode.OFF
            listener.onTorchStateChanged()
        }
    }

    /** 액티비티가 완전히 파괴될 때: 깜빡임 중지 + 플래시 끄기 + 콜백 해제. */
    fun release() {
        stopStrobe()
        if (isActive || hardwareOn) {
            applyHardware(false, strengthLevel)
        }
        isActive = false
        hardwareOn = false
        blinkMode = BlinkMode.OFF
        if (callbackRegistered) {
            try {
                cameraManager.unregisterTorchCallback(torchCallback)
            } catch (_: Exception) {
            }
            callbackRegistered = false
        }
        handler.removeCallbacksAndMessages(null)
    }

    private fun failWith(message: String) {
        lastErrorMessage = message
        stopStrobe()
        isActive = false
        hardwareOn = false
        blinkMode = BlinkMode.OFF
        listener.onFlashError(message)
        listener.onTorchStateChanged()
        scheduleReconcile()
    }

    private fun scheduleReconcile(delayMs: Long = 650L) {
        handler.removeCallbacks(reconcileRunnable)
        handler.postDelayed(reconcileRunnable, delayMs)
    }

    private fun reconcileHardwareState() {
        if (strobeRunning || !hasFlash) return
        val expectedOn = isActive && blinkMode == BlinkMode.OFF
        if (expectedOn != lastReportedHardwareOn) {
            // 다른 앱이 꺼 버렸거나 켠 상태와 동기화
            isActive = lastReportedHardwareOn
            blinkMode = BlinkMode.OFF
            hardwareOn = lastReportedHardwareOn
            listener.onTorchStateChanged()
        }
    }

    private fun applyHardware(on: Boolean, level: Int): Boolean {
        val id = cameraId ?: run {
            lastErrorMessage = context.getString(R.string.msg_no_flash)
            return false
        }
        return try {
            if (on) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrength > 1) {
                    val lvl = level.coerceIn(1, maxStrength)
                    try {
                        cameraManager.turnOnTorchWithStrengthLevel(id, lvl)
                    } catch (_: IllegalArgumentException) {
                        // 밝기 단계를 지원하지 않는 기기: 일반 토치로 내려간다
                        cameraManager.setTorchMode(id, true)
                    }
                } else {
                    cameraManager.setTorchMode(id, true)
                }
            } else {
                cameraManager.setTorchMode(id, false)
            }
            if (!strobeRunning) scheduleReconcile()
            true
        } catch (e: CameraAccessException) {
            lastErrorMessage = when (e.reason) {
                CameraAccessException.CAMERA_IN_USE, CameraAccessException.MAX_CAMERAS_IN_USE ->
                    context.getString(R.string.msg_camera_busy)
                CameraAccessException.CAMERA_DISABLED ->
                    context.getString(R.string.msg_camera_disabled)
                else -> context.getString(R.string.msg_torch_generic_error)
            }
            false
        } catch (_: SecurityException) {
            lastErrorMessage = context.getString(R.string.msg_camera_blocked)
            false
        } catch (_: Exception) {
            lastErrorMessage = context.getString(R.string.msg_torch_generic_error)
            false
        }
    }

    private fun startStrobe(mode: BlinkMode) {
        stopStrobe()
        strobeRunning = true
        strobeIndex = 0
        val steps = stepsFor(mode)
        val task = object : Runnable {
            override fun run() {
                if (!strobeRunning) return
                val step = steps[strobeIndex % steps.size]
                val ok = applyHardware(step.first, strengthLevel)
                if (!ok) {
                    failWith(lastErrorMessage ?: context.getString(R.string.msg_torch_generic_error))
                    return
                }
                hardwareOn = step.first
                strobeIndex++
                handler.postDelayed(this, step.second)
            }
        }
        strobeTask = task
        handler.post(task)
    }

    private fun stopStrobe() {
        strobeRunning = false
        strobeTask?.let { handler.removeCallbacks(it) }
        strobeTask = null
    }

    private fun stepsFor(mode: BlinkMode): List<Pair<Boolean, Long>> = when (mode) {
        BlinkMode.SLOW -> listOf(true to 500L, false to 500L)
        BlinkMode.NORMAL -> listOf(true to 260L, false to 260L)
        BlinkMode.FAST -> listOf(true to 120L, false to 120L)
        BlinkMode.SOS -> listOf(
            // S: ···
            true to 180L, false to 180L,
            true to 180L, false to 180L,
            true to 180L, false to 480L,
            // O: ———
            true to 520L, false to 180L,
            true to 520L, false to 180L,
            true to 520L, false to 480L,
            // S: ···
            true to 180L, false to 180L,
            true to 180L, false to 180L,
            true to 180L, false to 1500L
        )
        BlinkMode.OFF -> listOf(false to 0L)
    }
}
