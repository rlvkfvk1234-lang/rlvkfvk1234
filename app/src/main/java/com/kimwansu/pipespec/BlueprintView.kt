package com.kimwansu.pipespec

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 배관 규격 벡터 CAD 도면 뷰.
 * 논리 좌표계 1000×760 을 화면 크기에 맞춰 비율 유지로 그린다.
 */
class BlueprintView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    enum class DiagramMode {
        NONE, PIPE, ELBOW90, ELBOW45, ELBOW180, TEE, REDUCER_CONC, REDUCER_ECC,
        CAP, FLANGE, PVC_ELBOW90, PVC_ELBOW45, PVC_TEE, PVC_SOCKET,
        SW_ELBOW90, SW_ELBOW45, SW_TEE, SW_SOCKET,
        OFFSET
    }

    /**
     * 모드별 필드 의미
     *  PIPE/PVC_PIPE : d1=OD, d2=ID, t=두께
     *  ELBOW90       : d1=외경, a=F/H(중심~끝), rMm=곡률반경(mm; 0이면 a)
     *  ELBOW45       : d1=외경, a=H, rMm=곡률반경(mm; 0이면 a/tan22.5)
     *  ELBOW180      : d1=외경, a=P, b=K, rMm=P/2
     *  TEE           : d1=주관외경, d3=가지외경, a=C, b=M
     *  REDUCER_*     : d1=큰쪽외경, d2=작은쪽외경, a=H, b=편심량 E
     *  CAP           : d1=외경, a=E
     *  FLANGE        : d1=외경 D, d2=PCD C, d3=관외경, h=볼트구멍 h, t=두께 t, n=볼트수
     *  PVC_ELBOW90/45: d1=외경 D, a=H, b=소켓깊이 l, c=소켓입구내경 d1
     *  PVC_TEE       : d1=외경 D, a=H, b=소켓깊이 l, c=소켓입구내경
     *  PVC_SOCKET    : d1=외경 D, a=전장 L, b=소켓깊이 l, c=소켓입구내경, e=파이프끝 간격 Z
     *  SW_ELBOW90/45 : d1=소켓외경 O, d2=소켓내경 S, a=G/H, b=소켓깊이(최소), c=카탈로그 중심~끝 L, rMm
     *  SW_TEE        : d1=소켓외경 O, d2=소켓내경 S, a=G, b=소켓깊이, c=L
     *  SW_SOCKET     : d1=외경 O, d2=소켓내경 S, a=전장 L, b=소켓깊이(최소), c=바닥간거리 E
     *  OFFSET        : a=엘보 각도(°), b=단차 S(mm), c=대각 중심~중심 D(mm), d1=엘보 중심~끝 H(mm), d2=절단 길이(mm), note=하단 설명
     */
    data class Diagram(
        val mode: DiagramMode = DiagramMode.NONE,
        val d1: Double = 0.0,
        val d2: Double = 0.0,
        val d3: Double = 0.0,
        val a: Double = 0.0,
        val b: Double = 0.0,
        val c: Double = 0.0,
        val e: Double = 0.0,
        val h: Double = 0.0,
        val t: Double = 0.0,
        val n: Int = 0,
        val rMm: Double = 0.0,
        val note: String = "",
        val noSpecMsg: String = ""
    )

    private var dia: Diagram = Diagram()

    // ---- Paint
    private val pObject = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0B4FB3.toInt(); style = Paint.Style.STROKE; strokeWidth = 5f
        strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
    }
    private val pFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFDCEBFF.toInt(); style = Paint.Style.FILL
    }
    private val pFillWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; style = Paint.Style.FILL
    }
    private val pDim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF00695C.toInt(); style = Paint.Style.STROKE; strokeWidth = 2.8f
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val pDimFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF00695C.toInt(); style = Paint.Style.FILL
    }
    private val pExt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x9900695C.toInt(); style = Paint.Style.STROKE; strokeWidth = 2f
    }
    private val pCenter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF51657D.toInt(); style = Paint.Style.STROKE; strokeWidth = 2.2f
        pathEffect = DashPathEffect(floatArrayOf(24f, 9f, 5f, 9f), 0f)
    }
    private val pGrid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFEAF1FA.toInt(); style = Paint.Style.STROKE; strokeWidth = 1f
    }
    private val pGridMajor = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFDCE7F5.toInt(); style = Paint.Style.STROKE; strokeWidth = 1.4f
    }
    private val pText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0B1F3A.toInt(); textSize = 38f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val pTextSmall = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF51657D.toInt(); textSize = 30f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    private val pTextDim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF00695C.toInt(); textSize = 36f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val pTextWarn = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF8A4B00.toInt(); textSize = 44f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val pHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 9f
        strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
    }

    fun setDiagram(d: Diagram) {
        dia = d
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val scale = min(w / 1000f, h / 760f)
        val ox = (w - 1000f * scale) / 2f
        val oy = (h - 760f * scale) / 2f
        canvas.save()
        canvas.translate(ox, oy)
        canvas.scale(scale, scale)
        drawGrid(canvas)
        text(canvas, if (AppState.metric) "mm" else "in", 980f, 48f, pTextSmall, Paint.Align.RIGHT)

        val d = dia
        when (d.mode) {
            DiagramMode.NONE -> drawNoSpec(canvas, d.noSpecMsg.ifEmpty { Loc.s(com.kimwansu.pipespec.R.string.bp_no_spec_default) })
            DiagramMode.PIPE -> drawPipeSection(canvas, d.d1, d.d2, d.t, d.note)
            DiagramMode.ELBOW90, DiagramMode.PVC_ELBOW90, DiagramMode.SW_ELBOW90 -> {
                val r = if (d.rMm > 0.0) d.rMm else d.a
                drawElbow90(canvas, d.d1, d.a, r, "F", d.b, d.c)
            }
            DiagramMode.ELBOW45, DiagramMode.PVC_ELBOW45, DiagramMode.SW_ELBOW45 -> {
                val t = Math.tan(Math.toRadians(22.5))
                val r = if (d.rMm > 0.0) d.rMm else (d.a / t)
                drawElbow45(canvas, d.d1, d.a, r, "H", d.b, d.c)
            }
            DiagramMode.ELBOW180 -> drawElbow180(canvas, d.d1, d.a, d.b, d.a / 2.0)
            DiagramMode.TEE, DiagramMode.PVC_TEE, DiagramMode.SW_TEE -> {
                drawTee(canvas, d.d1, if (d.d3 > 0.0) d.d3 else d.d1, d.a, d.b,
                    if (d.mode == DiagramMode.TEE) "C" else if (d.mode == DiagramMode.PVC_TEE) "H" else "G")
            }
            DiagramMode.REDUCER_CONC -> drawReducer(canvas, d.d1, d.d2, d.a, false, 0.0)
            DiagramMode.REDUCER_ECC -> drawReducer(canvas, d.d1, d.d2, d.a, true, d.b)
            DiagramMode.CAP -> drawCap(canvas, d.d1, d.a)
            DiagramMode.FLANGE -> drawFlange(canvas, d.d1, d.d2, d.d3, d.h, d.t, d.n)
            DiagramMode.PVC_SOCKET -> drawStraightSocket(canvas, d.d1, d.d2, d.a, d.b, d.e, true)
            DiagramMode.SW_SOCKET -> drawStraightSocket(canvas, d.d1, d.d2, d.a, d.b, d.c, false)
            DiagramMode.OFFSET -> drawOffset(canvas, d)
        }
        canvas.restore()
    }

    // ================================================================ 공통 유틸
    private fun drawGrid(c: Canvas) {
        var x = 0f
        var i = 0
        while (x <= 1000f) {
            c.drawLine(x, 0f, x, 760f, if (i % 4 == 0) pGridMajor else pGrid)
            x += 50f; i++
        }
        var y = 0f; i = 0
        while (y <= 760f) {
            c.drawLine(0f, y, 1000f, y, if (i % 4 == 0) pGridMajor else pGrid)
            y += 50f; i++
        }
    }

    private fun text(c: Canvas, s: String, x: Float, y: Float, p: Paint, align: Paint.Align = Paint.Align.CENTER, rot: Float = 0f) {
        p.textAlign = align
        if (rot != 0f) c.save()
        if (rot != 0f) c.rotate(rot, x, y)
        pHalo.textSize = p.textSize
        pHalo.textAlign = p.textAlign
        c.drawText(s, x, y, pHalo)
        c.drawText(s, x, y, p)
        if (rot != 0f) c.restore()
    }

    private fun arrow(c: Canvas, x: Float, y: Float, angleDeg: Float) {
        val a = Math.toRadians(angleDeg.toDouble())
        val len = 18f
        val w = Math.toRadians(15.0)
        val p = Path()
        p.moveTo(x, y)
        p.lineTo((x - len * cos(a - w)).toFloat(), (y - len * sin(a - w)).toFloat())
        p.lineTo((x - len * cos(a + w)).toFloat(), (y - len * sin(a + w)).toFloat())
        p.close()
        c.drawPath(p, pDimFill)
    }

    private fun dimH(c: Canvas, x1: Float, x2: Float, y: Float, label: String, extY1: Float? = null, extY2: Float? = null, textAbove: Boolean = true) {
        if (extY1 != null) c.drawLine(x1, extY1, x1, y + if (extY1 < y) 12f else -12f, pExt)
        if (extY2 != null) c.drawLine(x2, extY2, x2, y + if (extY2 < y) 12f else -12f, pExt)
        c.drawLine(x1, y, x2, y, pDim)
        arrow(c, x1, y, 180f)
        arrow(c, x2, y, 0f)
        val ty = if (textAbove) y - 14f else y + 44f
        text(c, label, (x1 + x2) / 2f, ty, pTextDim)
    }

    private fun dimV(c: Canvas, yTop: Float, yBot: Float, x: Float, label: String, extX1: Float? = null, extX2: Float? = null) {
        if (extX1 != null) c.drawLine(extX1, yTop, x + if (extX1 < x) 12f else -12f, yTop, pExt)
        if (extX2 != null) c.drawLine(extX2, yBot, x + if (extX2 < x) 12f else -12f, yBot, pExt)
        c.drawLine(x, yTop, x, yBot, pDim)
        arrow(c, x, yTop, -90f)
        arrow(c, x, yBot, 90f)
        text(c, label, x - 14f, (yTop + yBot) / 2f, pTextDim, Paint.Align.CENTER, -90f)
    }

    /** 좁은 간격(두께 등) — 화살표를 바깥에서 안쪽으로 */
    private fun dimSmallH(c: Canvas, x1: Float, x2: Float, y: Float, label: String) {
        c.drawLine(x1 - 52f, y, x1, y, pDim)
        c.drawLine(x2, y, x2 + 52f, y, pDim)
        c.drawLine(x1, y, x2, y, pDim)
        arrow(c, x1, y, 0f)
        arrow(c, x2, y, 180f)
        text(c, label, x2 + 64f, y + 13f, pTextDim, Paint.Align.LEFT)
    }

    private fun circlePath(cx: Float, cy: Float, r: Float): Path =
        Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }

    private fun drawNoSpec(c: Canvas, msg: String) {
        val cx = 500f
        text(c, Loc.s(com.kimwansu.pipespec.R.string.no_spec_title), cx, 330f, pTextWarn)
        val lines = msg.split("\n")
        var y = 400f
        for (line in lines) {
            text(c, line, cx, y, pTextSmall)
            y += 52f
        }
    }

    // ================================================================ 1. 강관 / PVC 단면
    private fun drawPipeSection(c: Canvas, od: Double, id: Double, t: Double, note: String) {
        if (od <= 0.0 || id <= 0.0) return
        val cx = 500f; val cy = 370f
        val rO = 205f
        val rI = (rO * (id / od)).toFloat()

        c.drawCircle(cx, cy, rO, pFill)
        c.drawCircle(cx, cy, rI, pFillWhite)
        c.drawCircle(cx, cy, rO, pObject)
        c.drawCircle(cx, cy, rI, pObject)

        c.drawLine(cx - rO - 55f, cy, cx + rO + 55f, cy, pCenter)
        c.drawLine(cx, cy - rO - 55f, cx, cy + rO + 55f, pCenter)

        // 외경 OD
        dimH(c, cx - rO, cx + rO, 92f, "ØOD ${fmt(od)}", cy, cy)
        // 내경 ID — 지름 치수선을 원의 수평 지름 위에 두고, 라벨은 파란 원(내경) 안쪽에
        // 들어가도록 원 크기 대비 글자 크기를 자동 축소한다. (1.0.3: 원 테두리 겹침 0건)
        val idLabel = "ØID ${fmt(id)}"
        val baseTs = pTextDim.textSize
        val topGap = 18f
        val haloPad = 6f
        var ts = baseTs
        var guard = 0
        while (guard < 60) {
            val halfW = pTextDim.measureText(idLabel) * (ts / baseTs) / 2f
            val topDy = topGap + 0.82f * ts + haloPad
            val need = sqrt(halfW * halfW + topDy * topDy)
            if (need <= rI - haloPad || ts <= 20f) break
            ts = maxOf(20f, ts * 0.92f)
            guard++
        }
        c.drawLine(cx - rI, cy, cx + rI, cy, pDim)
        arrow(c, cx - rI, cy, 180f)
        arrow(c, cx + rI, cy, 0f)
        pTextDim.textSize = ts
        text(c, idLabel, cx, cy - topGap, pTextDim)
        pTextDim.textSize = baseTs
        // 두께 t
        dimSmallH(c, cx + rI, cx + rO, 505f, "t ${fmt(t)}")

        // 단면 해칭 느낌의 점선 (내부 빈 공간)
        val inner = Paint(pCenter)
        inner.pathEffect = DashPathEffect(floatArrayOf(14f, 12f), 0f)
        c.drawCircle(cx, cy, rI, inner)

        if (note.isNotEmpty()) {
            text(c, note, cx, 705f, pText)
        }
    }

    // ================================================================ 2. 90° 엘보
    private fun drawElbow90(c: Canvas, od: Double, f: Double, rMm: Double, dimLabel: String, b: Double, cv: Double) {
        if (od <= 0.0 || rMm <= 0.0) return
        val R = 295f
        val half = (R * (od / 2.0) / rMm).toFloat().coerceIn(30f, 175f)
        val Ro = R + half
        val Ri = R - half
        val cx = 640f; val cy = 570f

        val path = Path()
        val rectO = RectF(cx - Ro, cy - Ro, cx + Ro, cy + Ro)
        val rectI = RectF(cx - Ri, cy - Ri, cx + Ri, cy + Ri)
        path.arcTo(rectO, 180f, 90f, true)
        path.arcTo(rectI, 270f, -90f, false)
        path.close()
        c.drawPath(path, pFill)
        c.drawPath(path, pObject)

        // 중심선 (호 + 반지름선)
        val cl = Path().apply { arcTo(RectF(cx - R, cy - R, cx + R, cy + R), 180f, 90f, true) }
        c.drawPath(cl, pCenter)
        c.drawLine(cx, cy, cx - R, cy, pCenter)
        c.drawLine(cx, cy, cx, cy - R, pCenter)
        c.drawCircle(cx, cy, 5f, pDimFill)

        // F = 중심(두 중심선 교점)에서 끝까지
        dimH(c, cx - R, cx, cy - R, "$dimLabel ${fmt(f)}", cy - R, cy - R)
        dimV(c, cy - R, cy, cx - R, "$dimLabel ${fmt(f)}", cx - R, cx - R)

        // OD (위쪽 끝 단면)
        dimV(c, cy - Ro, cy - Ri, cx + 62f, "ØD ${fmt(od)}", cx, cx)

        // 소켓 깊이 보조 표기 (SW/PVC)
        if (b > 0.0) {
            text(c, Loc.f(com.kimwansu.pipespec.R.string.bp_socket_depth, fmt(b)), 820f, 690f, pTextSmall, Paint.Align.CENTER)
        }
    }

    // ================================================================ 3. 45° 엘보
    private fun drawElbow45(c: Canvas, od: Double, h: Double, rMm: Double, dimLabel: String, b: Double, cv: Double) {
        if (od <= 0.0 || rMm <= 0.0) return
        val R = 285f
        val half = (R * (od / 2.0) / rMm).toFloat().coerceIn(28f, 175f)
        val Ro = R + half
        val Ri = R - half
        val cx = 320f; val cy = 300f

        val c45 = Math.cos(Math.toRadians(45.0)).toFloat()
        val path = Path()
        val rectO = RectF(cx - Ro, cy - Ro, cx + Ro, cy + Ro)
        val rectI = RectF(cx - Ri, cy - Ri, cx + Ri, cy + Ri)
        path.arcTo(rectO, 0f, 45f, true)
        path.lineTo(cx + Ri * c45, cy + Ri * c45)
        path.arcTo(rectI, 45f, -45f, false)
        path.close()
        c.drawPath(path, pFill)
        c.drawPath(path, pObject)

        // 중심선
        val ox = cx + R
        val oy = cy + R * Math.tan(Math.toRadians(22.5)).toFloat()
        val p1x = cx + R; val p1y = cy
        val p2x = cx + R * c45; val p2y = cy + R * c45
        val cl = Path().apply { arcTo(RectF(cx - R, cy - R, cx + R, cy + R), 0f, 45f, true) }
        c.drawPath(cl, pCenter)
        c.drawLine(cx, cy, p1x, p1y, pCenter)
        c.drawLine(cx, cy, p2x, p2y, pCenter)
        c.drawLine(p1x, p1y, ox, oy, pCenter)
        c.drawLine(p2x, p2y, ox, oy, pCenter)
        c.drawCircle(ox, oy, 5f, pDimFill)

        // H (수직)
        dimV(c, p1y, oy, ox - 76f, "$dimLabel ${fmt(h)}", p1x, ox)
        // H (45° 축 방향)
        val nx = 0.7071f; val ny = 0.7071f
        val off = 64f
        val o2x = ox + nx * off; val o2y = oy + ny * off
        val p2x2 = p2x + nx * off; val p2y2 = p2y + ny * off
        c.drawLine(ox, oy, o2x, o2y, pExt)
        c.drawLine(p2x, p2y, p2x2, p2y2, pExt)
        c.drawLine(o2x, o2y, p2x2, p2y2, pDim)
        arrow(c, o2x, o2y, -45f)
        arrow(c, p2x2, p2y2, 135f)
        text(c, "$dimLabel ${fmt(h)}", (o2x + p2x2) / 2f + 12f, (o2y + p2y2) / 2f + 10f, pTextDim)

        // OD (오른쪽 끝 단면)
        dimH(c, cx + Ri, cx + Ro, cy - 78f, "ØD ${fmt(od)}", cy, cy)

        if (b > 0.0) {
            text(c, Loc.f(com.kimwansu.pipespec.R.string.bp_socket_depth, fmt(b)), 800f, 690f, pTextSmall, Paint.Align.CENTER)
        }
    }

    // ================================================================ 4. 180° 엘보
    private fun drawElbow180(c: Canvas, od: Double, p: Double, k: Double, rMm: Double) {
        if (od <= 0.0 || rMm <= 0.0) return
        val R = 245f
        val half = (R * (od / 2.0) / rMm).toFloat().coerceIn(30f, 150f)
        val Ro = R + half
        val Ri = R - half
        val cx = 500f; val cy = 545f

        val path = Path()
        val rectO = RectF(cx - Ro, cy - Ro, cx + Ro, cy + Ro)
        val rectI = RectF(cx - Ri, cy - Ri, cx + Ri, cy + Ri)
        path.moveTo(cx - Ro, cy)
        path.arcTo(rectO, 180f, 180f, false)
        path.lineTo(cx + Ri, cy)
        path.arcTo(rectI, 0f, -180f, false)
        path.close()
        c.drawPath(path, pFill)
        c.drawPath(path, pObject)

        val cl = Path().apply {
            moveTo(cx - R, cy)
            arcTo(RectF(cx - R, cy - R, cx + R, cy + R), 180f, 180f, false)
        }
        c.drawPath(cl, pCenter)
        c.drawLine(cx, cy, cx, cy + 70f, pCenter)
        c.drawLine(cx - R, cy, cx - R, cy + 36f, pCenter)
        c.drawLine(cx + R, cy, cx + R, cy + 36f, pCenter)

        dimH(c, cx - R, cx + R, cy - Ro - 58f, "P ${fmt(p)}", cy, cy)
        dimV(c, cy - Ro, cy, cx - Ro - 62f, "K ${fmt(k)}", cx, cx - Ro)
        dimH(c, cx + Ri, cx + Ro, cy + 52f, "ØD ${fmt(od)}", cy, cy, textAbove = false)
    }

    // ================================================================ 5. 티
    private fun drawTee(c: Canvas, d1: Double, d2: Double, a: Double, b: Double, labelA: String) {
        if (d1 <= 0.0) return
        val cx = 500f; val cy = 470f
        val halfH1 = 104f
        val dRatio = if (d2 > 0.0) (d2 / d1).coerceIn(0.3, 1.0) else 1.0
        val halfH2 = (halfH1 * dRatio).toFloat()
        val left = 190f; val right = 810f
        val topY = 205f
        val runTop = cy - halfH1
        val runBot = cy + halfH1
        val bx = cx - halfH2
        val bx2 = cx + halfH2
        val rr = min(42f, halfH2 * 0.6f)

        val path = Path()
        path.moveTo(left, runTop)
        path.lineTo(bx - rr, runTop)
        path.quadTo(bx, runTop, bx, runTop - rr)
        path.lineTo(bx, topY)
        path.lineTo(bx2, topY)
        path.lineTo(bx2, runTop - rr)
        path.quadTo(bx2, runTop, bx2 + rr, runTop)
        path.lineTo(right, runTop)
        path.lineTo(right, runBot)
        path.lineTo(left, runBot)
        path.close()
        c.drawPath(path, pFill)
        c.drawPath(path, pObject)

        c.drawLine(left - 55f, cy, right + 55f, cy, pCenter)
        c.drawLine(cx, topY - 55f, cx, runBot + 55f, pCenter)

        val aLabel = fmt(a)
        dimH(c, left, cx, runBot + 62f, "$labelA $aLabel", runBot, runBot)
        dimH(c, cx, right, runBot + 62f, "$labelA $aLabel", runBot, runBot)
        dimH(c, left, right, runBot + 122f, "$labelA+$labelA ${fmt(a * 2)}", runBot, runBot)
        dimV(c, topY, cy, right + 66f, "M ${fmt(b)}", cx + halfH2, right)

        if (d2 > 0.0 && abs(d2 - d1) > 0.001) {
            dimH(c, cx - halfH2, cx + halfH2, topY - 62f, "ØD2 ${fmt(d2)}", topY, topY)
            dimV(c, runTop, runBot, left - 62f, "ØD1 ${fmt(d1)}", left, left)
        } else {
            dimH(c, cx - halfH2, cx + halfH2, topY - 62f, "ØD ${fmt(d1)}", topY, topY)
        }
    }

    // ================================================================ 6. 레듀샤
    private fun drawReducer(c: Canvas, d1: Double, d2: Double, h: Double, eccentric: Boolean, e: Double) {
        if (d1 <= 0.0 || d2 <= 0.0) return
        val left = 180f; val right = 800f
        val cy = 400f
        val h1 = 260f
        val h2 = (h1 * (d2 / d1)).toFloat().coerceIn(40f, 260f)
        val top1 = cy - h1 / 2f
        val bot1 = cy + h1 / 2f
        val stubL = 265f; val stubR = 715f

        val path = Path()
        if (!eccentric) {
            val top2 = cy - h2 / 2f
            val bot2 = cy + h2 / 2f
            path.moveTo(left, top1)
            path.lineTo(stubL, top1)
            path.lineTo(stubR, top2)
            path.lineTo(right, top2)
            path.lineTo(right, bot2)
            path.lineTo(stubR, bot2)
            path.lineTo(stubL, bot1)
            path.lineTo(left, bot1)
            path.close()
            c.drawLine(left - 55f, cy, right + 55f, cy, pCenter)
            text(c, Loc.s(com.kimwansu.pipespec.R.string.bp_concentric), 500f, 695f, pTextSmall)
        } else {
            // 편심: 바닥을 일직선으로 맞춘 형상 (FOB)
            val top2 = bot1 - h2
            path.moveTo(left, top1)
            path.lineTo(stubL, top1)
            path.lineTo(stubR, top2)
            path.lineTo(right, top2)
            path.lineTo(right, bot1)
            path.lineTo(left, bot1)
            path.close()
            val cy2 = bot1 - h2 / 2f
            c.drawLine(left - 55f, cy, right + 55f, cy, pCenter)
            c.drawLine(stubR - 30f, cy2, right + 55f, cy2, pCenter)
            // E 표시
            val ex = 640f
            c.drawLine(ex, cy, ex, cy2, pDim)
            arrow(c, ex, cy, -90f)
            arrow(c, ex, cy2, 90f)
            text(c, Loc.f(com.kimwansu.pipespec.R.string.bp_eccentricity, fmt(e), if (AppState.metric) "mm" else "in"), 500f, 712f, pTextDim)
        }
        c.drawPath(path, pFill)
        c.drawPath(path, pObject)

        dimH(c, left, right, 120f, "H ${fmt(h)}", top1, if (eccentric) bot1 - h2 else cy - h2 / 2f)
        dimV(c, top1, bot1, 100f, "ØD1 ${fmt(d1)}", left, left)
        val d2Top = if (eccentric) bot1 - h2 else cy - h2 / 2f
        val d2Bot = if (eccentric) bot1 else cy + h2 / 2f
        dimV(c, d2Top, d2Bot, 878f, "ØD2 ${fmt(d2)}", right, right)
    }

    // ================================================================ 7. 캡
    private fun drawCap(c: Canvas, od: Double, e: Double) {
        if (od <= 0.0) return
        val cy = 395f
        val dh = 235f
        val left = 210f
        val endX = 660f
        val tipX = 790f
        val top = cy - dh / 2f
        val bot = cy + dh / 2f

        val path = Path()
        path.moveTo(left, top)
        path.lineTo(endX, top)
        path.cubicTo(tipX - 30f, top, tipX + 10f, cy - 45f, tipX, cy)
        path.cubicTo(tipX + 10f, cy + 45f, tipX - 30f, bot, endX, bot)
        path.lineTo(left, bot)
        path.close()
        c.drawPath(path, pFill)
        c.drawPath(path, pObject)

        // 속이 빈 캡 내부 점선
        val inner = Path()
        val ins = 26f
        inner.moveTo(left, top + ins)
        inner.lineTo(endX - 10f, top + ins)
        inner.cubicTo(tipX - 70f, top + ins, tipX - 32f, cy - 32f, tipX - 34f, cy)
        inner.cubicTo(tipX - 32f, cy + 32f, tipX - 70f, bot - ins, endX - 10f, bot - ins)
        inner.lineTo(left, bot - ins)
        val pin = Paint(pCenter)
        pin.pathEffect = DashPathEffect(floatArrayOf(16f, 12f), 0f)
        c.drawPath(inner, pin)

        c.drawLine(left - 50f, cy, tipX + 40f, cy, pCenter)
        dimH(c, left, tipX, 128f, "E ${fmt(e)}", top, cy)
        dimV(c, top, bot, 108f, "ØD ${fmt(od)}", left, left)
    }

    // ================================================================ 8. 플랜지
    private fun drawFlange(c: Canvas, dOuter: Double, pcd: Double, pipeOd: Double, hole: Double, thick: Double, n: Int) {
        if (dOuter <= 0.0 || pcd <= 0.0) return
        val cx = 335f; val cy = 385f
        val R = 190f
        val Rc = (R * (pcd / dOuter)).toFloat()
        val rb = (R * (pipeOd / dOuter)).toFloat().coerceIn(22f, R - 12f)
        val rh = (R * (hole / dOuter)).toFloat().coerceIn(4f, 22f)

        c.drawCircle(cx, cy, R, pFill)
        c.drawCircle(cx, cy, R, pObject)
        c.drawCircle(cx, cy, rb, pFillWhite)
        c.drawCircle(cx, cy, rb, pObject)

        // PCD 중심선 원
        val pcdPaint = Paint(pCenter)
        pcdPaint.pathEffect = DashPathEffect(floatArrayOf(14f, 8f), 0f)
        c.drawCircle(cx, cy, Rc, pcdPaint)

        // 볼트 구멍
        val count = if (n > 0) n else 4
        val start = if (count == 4) 45.0 else -90.0
        for (k in 0 until count) {
            val ang = Math.toRadians(start + k * 360.0 / count)
            val hx = cx + Rc * cos(ang).toFloat()
            val hy = cy + Rc * sin(ang).toFloat()
            c.drawCircle(hx, hy, rh, pFillWhite)
            c.drawCircle(hx, hy, rh, pObject)
        }

        c.drawLine(cx - R - 25f, cy, cx + R + 25f, cy, pCenter)
        c.drawLine(cx, cy - R - 25f, cx, cy + R + 25f, pCenter)

        // 외경 D
        dimV(c, cy - R, cy + R, 80f, "D ${fmt(dOuter)}", cx - R, cx - R)
        // PCD C
        dimH(c, cx - Rc, cx + Rc, 648f, "C ${fmt(pcd)}", cy, cy)
        // 볼트 구멍 호출
        val callout = "$count-Ø${fmt(hole)}"
        c.drawLine(cx + Rc * 0.707f, cy - Rc * 0.707f, cx + R + 55f, cy - R - 20f, pDim)
        text(c, callout, cx + R + 70f, cy - R - 10f, pTextDim, Paint.Align.LEFT)

        // 측면도 (두께 t)
        val sx = 700f
        val halfD = 185f
        val tpx = (halfD * 2f * (thick / dOuter)).toFloat().coerceIn(16f, 80f)
        c.drawRect(sx, cy - halfD, sx + tpx, cy + halfD, pFill)
        c.drawRect(sx, cy - halfD, sx + tpx, cy + halfD, pObject)
        c.drawLine(sx - 25f, cy, sx + tpx + 25f, cy, pCenter)
        val midX = sx + tpx / 2f
        c.drawLine(sx, 150f, sx + tpx, 150f, pDim)
        arrow(c, sx, 150f, 180f)
        arrow(c, sx + tpx, 150f, 0f)
        c.drawLine(sx, 150f, sx, cy - halfD, pExt)
        c.drawLine(sx + tpx, 150f, sx + tpx, cy - halfD, pExt)
        text(c, "t ${fmt(thick)}", midX, 132f, pTextDim)
        text(c, Loc.s(com.kimwansu.pipespec.R.string.bp_side_view), midX, cy + halfD + 40f, pTextSmall)
    }

    // ================================================================ 9. PVC TS 소켓 / SW 카플링 (직선 소켓)
    private fun drawStraightSocket(c: Canvas, outerD: Double, socketBore: Double, length: Double, depth: Double, gapOrE: Double, isPvc: Boolean) {
        if (outerD <= 0.0 || length <= 0.0) return
        val cy = 385f
        val x1 = 190f; val x2 = 810f
        val halfH = (300f * outerD / length).toFloat().coerceIn(70f, 150f)
        val top = cy - halfH; val bot = cy + halfH

        c.drawRect(x1, top, x2, bot, pFill)
        c.drawRect(x1, top, x2, bot, pObject)

        val halfS = (halfH * (socketBore / outerD)).toFloat().coerceIn(30f, halfH - 14f)
        val dTop = cy - halfS; val dBot = cy + halfS
        val depPx = ((x2 - x1) * (depth / length)).toFloat().coerceIn(20f, (x2 - x1) / 2f - 10f)
        val innerPaint = Paint(pCenter)
        innerPaint.pathEffect = DashPathEffect(floatArrayOf(16f, 10f), 0f)
        // 왼쪽 소켓
        c.drawLine(x1, dTop, x1 + depPx, dTop, innerPaint)
        c.drawLine(x1, dBot, x1 + depPx, dBot, innerPaint)
        c.drawLine(x1 + depPx, dTop, x1 + depPx, dBot, innerPaint)
        // 오른쪽 소켓
        c.drawLine(x2, dTop, x2 - depPx, dTop, innerPaint)
        c.drawLine(x2, dBot, x2 - depPx, dBot, innerPaint)
        c.drawLine(x2 - depPx, dTop, x2 - depPx, dBot, innerPaint)

        c.drawLine(x1 - 50f, cy, x2 + 50f, cy, pCenter)

        dimH(c, x1, x2, 142f, "L ${fmt(length)}", top, top)
        dimV(c, top, bot, 112f, "Ø${if (isPvc) "D" else "O"} ${fmt(outerD)}", x1, x1)
        dimH(c, x1, x1 + depPx, top - 58f, "${if (isPvc) "l" else "C"} ${fmt(depth)}", top, top)
        if (gapOrE > 0.0) {
            val gx1 = x1 + depPx
            val gx2 = x2 - depPx
            dimH(c, gx1, gx2, bot + 72f, "${if (isPvc) "Z" else "E"} ${fmt(gapOrE)}", dBot, dBot, textAbove = false)
        }
    }

    // ================================================================ 10. 오프셋 (엘보 2개 + 절단 파이프)
    private fun drawOffset(c: Canvas, d: Diagram) {
        val angle = d.a
        val sMm = d.b
        val dMm = d.c
        val hMm = d.d1
        val cutMm = d.d2
        if (angle <= 1.0 || angle > 90.0001 || sMm <= 0.0 || dMm <= 0.0 || hMm <= 0.0 || cutMm <= 0.0) return
        val th = Math.toRadians(angle)
        val sinT = sin(th)
        val cosT = cos(th)
        val halfTan = Math.tan(Math.toRadians(angle / 2.0))
        if (halfTan <= 1e-6 || sinT <= 1e-6) return

        val runMm = if (angle > 89.5) 0.0 else sMm * cosT / sinT
        var scale = minOf(285.0 / sMm, 430.0 / (2.0 * hMm))
        if (runMm > 1e-6) scale = minOf(scale, 400.0 / runMm)
        if (scale <= 0.0) return

        val risePx = (sMm * scale).toFloat()
        val runPx = (runMm * scale).toFloat()
        val hPx = (hMm * scale).toFloat()
        val rPx = (hPx / halfTan).toFloat()
        if (rPx < 2f) return

        val leftX = 70f
        val rightX = 890f
        val seg = (rightX - leftX - runPx) / 2f
        val x1 = leftX + seg
        val x2 = x1 + runPx
        val yLow = 620f
        val yHigh = yLow - risePx

        val dx = x2 - x1
        val dy = yHigh - yLow
        val len = sqrt(dx * dx + dy * dy)
        if (len < 4f) return
        val ux = dx / len
        val uy = dy / len

        // 엘보 1: 아래 수평(−1,0) → 대각 u
        val t1ax = x1 - hPx; val t1ay = yLow
        val t1bx = x1 + ux * hPx; val t1by = yLow + uy * hPx
        val b1len = sqrt((ux - 1f) * (ux - 1f) + uy * uy)
        if (b1len < 1e-4f) return
        val c1d = rPx / cos(Math.toRadians(angle / 2.0)).toFloat()
        val c1x = x1 + (ux - 1f) / b1len * c1d
        val c1y = yLow + uy / b1len * c1d
        val a1 = Math.toDegrees(Math.atan2((t1ay - c1y).toDouble(), (t1ax - c1x).toDouble())).toFloat()

        // 엘보 2: 대각 u → 위 수평(1,0)
        val t2ax = x2 - ux * hPx; val t2ay = yHigh - uy * hPx
        val t2bx = x2 + hPx
        val b2len = sqrt((1f - ux) * (1f - ux) + uy * uy)
        if (b2len < 1e-4f) return
        val c2x = x2 + (1f - ux) / b2len * c1d
        val c2y = yHigh + (-uy) / b2len * c1d
        val a2 = Math.toDegrees(Math.atan2((t2ay - c2y).toDouble(), (t2ax - c2x).toDouble())).toFloat()

        val path = Path()
        path.moveTo(leftX, yLow)
        path.lineTo(t1ax, t1ay)
        path.arcTo(RectF(c1x - rPx, c1y - rPx, c1x + rPx, c1y + rPx), a1, -angle.toFloat(), false)
        path.lineTo(t2ax, t2ay)
        path.arcTo(RectF(c2x - rPx, c2y - rPx, c2x + rPx, c2y + rPx), a2, angle.toFloat(), false)
        path.lineTo(rightX, yHigh)

        val pBandOut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0B4FB3.toInt(); style = Paint.Style.STROKE; strokeWidth = 46f
            strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.BUTT
        }
        val pBandIn = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFDCEBFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 36f
            strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.BUTT
        }
        c.drawPath(path, pBandOut)
        c.drawPath(path, pBandIn)

        // 실제 절단 파이프 구간 강조 (엘보 1 끝 ~ 엘보 2 시작)
        val pCut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFE2A0.toInt(); style = Paint.Style.STROKE; strokeWidth = 24f; strokeCap = Paint.Cap.BUTT
        }
        c.drawLine(t1bx, t1by, t2ax, t2ay, pCut)
        // 중심선
        c.drawPath(path, pCenter)

        // 법선 (대각 오른쪽 아래)
        val nx = -uy
        val ny = ux
        val angDeg = Math.toDegrees(Math.atan2(uy.toDouble(), ux.toDouble())).toFloat()

        // D (대각 중심~중심)
        val off = 62f
        val p1dx = x1 + nx * off; val p1dy = yLow + ny * off
        val p2dx = x2 + nx * off; val p2dy = yHigh + ny * off
        c.drawLine(x1, yLow, p1dx + nx * 12f, p1dy + ny * 12f, pExt)
        c.drawLine(x2, yHigh, p2dx + nx * 12f, p2dy + ny * 12f, pExt)
        c.drawLine(p1dx, p1dy, p2dx, p2dy, pDim)
        arrow(c, p1dx, p1dy, angDeg + 180f)
        arrow(c, p2dx, p2dy, angDeg)
        text(c, "D ${fmt(dMm)}", (p1dx + p2dx) / 2f + nx * 36f, (p1dy + p2dy) / 2f + ny * 36f, pTextDim, Paint.Align.CENTER, angDeg)

        // 절단 길이 라벨 (대각 안쪽)
        text(c, Loc.f(com.kimwansu.pipespec.R.string.bp_cut, fmt(cutMm)), (t1bx + t2ax) / 2f - nx * 48f, (t1by + t2ay) / 2f - ny * 48f, pTextDim, Paint.Align.CENTER, angDeg)

        // H (엘보 중심~끝)
        text(c, "H ${fmt(hMm)}", t1ax, yLow + 56f, pTextSmall)
        text(c, "H ${fmt(hMm)}", t2bx, yHigh - 38f, pTextSmall)

        // S (단차) — 오른쪽 수직 치수
        val sDimX = 936f
        c.drawLine(x2, yLow, sDimX + 12f, yLow, pExt)
        c.drawLine(rightX, yHigh, sDimX + 12f, yHigh, pExt)
        c.drawLine(sDimX, yHigh, sDimX, yLow, pDim)
        arrow(c, sDimX, yHigh, -90f)
        arrow(c, sDimX, yLow, 90f)
        text(c, "S ${fmt(sMm)}", sDimX - 14f, (yHigh + yLow) / 2f, pTextDim, Paint.Align.CENTER, -90f)

        // 하단 설명 (길면 자동 축소)
        if (d.note.isNotEmpty()) {
            val base = pTextSmall.textSize
            val w = pTextSmall.measureText(d.note)
            if (w > 940f) pTextSmall.textSize = base * 940f / w
            text(c, d.note, 500f, 738f, pTextSmall)
            pTextSmall.textSize = base
        }
    }

    companion object {
        fun fmt(v: Double): String {
            if (v.isNaN() || v.isInfinite()) return "-"
            val r1 = Math.round(v * 10.0) / 10.0
            if (abs(r1 - v) < 0.005) {
                return if (abs(r1 - Math.round(r1).toDouble()) < 0.01) {
                    Math.round(r1).toString()
                } else {
                    String.format(Locale.US, "%.1f", r1)
                }
            }
            val r2 = Math.round(v * 100.0) / 100.0
            if (abs(r2 - v) < 0.006) return String.format(Locale.US, "%.2f", r2)
            return String.format(Locale.US, "%.3f", v)
        }
    }
}
