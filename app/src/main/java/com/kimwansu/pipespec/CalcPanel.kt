package com.kimwansu.pipespec

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.kimwansu.pipespec.BlueprintView.Diagram
import com.kimwansu.pipespec.BlueprintView.DiagramMode

/**
 * 1.0.3 「현장 계산기」 4종 UI (프로그램 방식 뷰).
 *  - ① 📐 오프셋·절단길이
 *  - ② 🔩 플랜지 볼트·스패너
 *  - ③ 🏗️ 양중·샤클 허용하중(WLL)
 *  - ④ 💧 용접 인치수(Inch-Dia) & 보온 물량
 */
class CalcPanel(private val act: AppCompatActivity, private val container: LinearLayout) {

    private val dp: Float get() = act.resources.displayMetrics.density
    private var tab = 0
    private val tabViews = ArrayList<TextView>()
    private lateinit var content: LinearLayout

    // ---- ① 오프셋 상태
    private var offSize = 100
    private var offAngleMode = 0          // 0=45°, 1=90°, 2=임의
    private var offAngleCustom = "30"
    private var offTypeLong = true
    private var offInputMode = 0          // 0=단차 S, 1=중심~중심 D
    private var offInput = "300"
    private lateinit var offDiagram: BlueprintView
    private lateinit var offResultBox: LinearLayout
    private lateinit var offCompareBox: LinearLayout

    // ---- ② 볼트 상태
    private var boltK = "10K"
    private var boltSize = 100

    // ---- ③ 양중 상태
    private var liftFam = "SPP"
    private var liftSch = "Sch 40"
    private var liftSize = 100
    private var liftMat = 0
    private var liftOd = "114.3"
    private var liftT = "4.5"
    private var liftLen = "6"
    private var liftAngle = 60
    private lateinit var liftResultBox: LinearLayout

    // ---- ④ 용접·보온 상태
    private var weldSize = 100
    private var weldQty = "1"
    private val weldEntries = ArrayList<Pair<Int, Int>>()
    private var insSize = 100
    private var insOd = "114.3"
    private var insThick = "50"
    private var insLen = "10"
    private lateinit var insResultBox: LinearLayout

    init {
        buildFrame()
    }

    // ============================================================ 공통
    private fun color(id: Int): Int = ContextCompat.getColor(act, id)
    private fun px(v: Float): Int = (v * dp).toInt()

    private fun topMarginParams(topDp: Float): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).also {
            it.topMargin = px(topDp)
        }

    private fun buildFrame() {
        container.removeAllViews()
        val row = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL }
        val labels = listOf("📐\n오프셋·절단", "🔩\n볼트·스패너", "🏗️\n양중·샤클", "💧\n용접·보온")
        labels.forEachIndexed { i, s ->
            val tv = TextView(act).apply {
                text = s
                textSize = 12.5f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextColor(ContextCompat.getColorStateList(act, R.color.sel_tab_text))
                setBackgroundResource(R.drawable.bg_tab)
                isSelected = i == tab
                setOnClickListener {
                    if (tab != i) {
                        tab = i
                        render()
                        act.findViewById<View>(R.id.calcScroll)?.scrollTo(0, 0)
                    }
                }
            }
            val lp = LinearLayout.LayoutParams(0, px(56f), 1f)
            if (i > 0) lp.marginStart = px(4f)
            row.addView(tv, lp)
            tabViews.add(tv)
        }
        container.addView(row)
        content = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        container.addView(content)
        render()
    }

    private fun render() {
        tabViews.forEachIndexed { i, v -> v.isSelected = i == tab }
        content.removeAllViews()
        when (tab) {
            0 -> buildOffset()
            1 -> buildBolt()
            2 -> buildLifting()
            else -> buildWeldInsulation()
        }
    }

    private fun card(topDp: Int = 8): LinearLayout {
        val ll = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            setPadding(px(12f), px(10f), px(12f), px(10f))
        }
        ll.layoutParams = topMarginParams(topDp.toFloat())
        return ll
    }

    private fun titleView(t: String): TextView = TextView(act).apply {
        text = t
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(color(R.color.navy))
    }

    private fun descView(t: String): TextView = TextView(act).apply {
        text = t
        textSize = 12f
        setLineSpacing(px(2f).toFloat(), 1f)
        setTextColor(color(R.color.text_secondary))
        setPadding(0, px(3f), 0, px(2f))
    }

    private fun sectionLabel(t: String): TextView = TextView(act).apply {
        text = t
        textSize = 12.5f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(color(R.color.blue_dark))
        setPadding(0, px(9f), 0, px(3f))
    }

    private fun noticeView(t: String): TextView = TextView(act).apply {
        text = t
        textSize = 12.5f
        setLineSpacing(px(2f).toFloat(), 1f)
        setTextColor(color(R.color.warn_text))
        setBackgroundResource(R.drawable.bg_warn)
        setPadding(px(10f), px(8f), px(10f), px(8f))
    }

    private fun chipRow(labels: List<String>, isChosen: (Int) -> Boolean, onPick: (Int) -> Unit): HorizontalScrollView {
        val sv = HorizontalScrollView(act).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL }
        labels.forEachIndexed { i, s ->
            val tv = TextView(act).apply {
                text = s
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                includeFontPadding = false
                isSelected = isChosen(i)
                setTextColor(ContextCompat.getColorStateList(act, R.color.sel_chip_text))
                setBackgroundResource(R.drawable.bg_chip)
                setPadding(px(12f), 0, px(12f), 0)
                setOnClickListener { onPick(i) }
            }
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, px(38f))
            lp.marginEnd = px(6f)
            row.addView(tv, lp)
        }
        sv.addView(row)
        return sv
    }

    private fun numberField(
        label: String,
        initial: String,
        hint: String,
        allowDecimal: Boolean = true,
        onChanged: (String) -> Unit
    ): LinearLayout {
        val row = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, px(3f), 0, px(3f))
        }
        val lv = TextView(act).apply {
            text = label
            textSize = 13f
            setTextColor(color(R.color.text_secondary))
        }
        row.addView(lv, LinearLayout.LayoutParams(px(118f), LinearLayout.LayoutParams.WRAP_CONTENT))
        val et = EditText(act).apply {
            setText(initial)
            this.hint = hint
            textSize = 16f
            setTextColor(color(R.color.navy))
            setHintTextColor(color(R.color.text_secondary))
            setBackgroundResource(R.drawable.bg_search)
            setPadding(px(10f), px(6f), px(10f), px(6f))
            inputType = if (allowDecimal) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            else InputType.TYPE_CLASS_NUMBER
            maxLines = 1
        }
        et.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                onChanged(s?.toString() ?: "")
            }
        })
        val lp = LinearLayout.LayoutParams(0, px(44f), 1f)
        lp.marginStart = px(6f)
        row.addView(et, lp)
        return row
    }

    private fun rowsCard(rows: List<Pair<String, String>>, highlightIndex: Int = -1): LinearLayout {
        val box = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        rows.forEachIndexed { i, pair ->
            val label = pair.first
            val value = pair.second
            val r = LinearLayout(act).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(px(2f), px(6f), px(2f), px(6f))
            }
            val lv = TextView(act).apply {
                text = label
                textSize = 13.5f
                setTextColor(color(R.color.text_secondary))
            }
            r.addView(lv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            val rv = TextView(act).apply {
                text = value
                textSize = if (i == highlightIndex) 18f else 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (i == highlightIndex) color(R.color.blue_dark) else color(R.color.navy))
                gravity = Gravity.END
                setPadding(px(6f), 0, 0, 0)
            }
            r.addView(rv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            box.addView(r)
            if (i < rows.size - 1) {
                val div = View(act)
                div.setBackgroundColor(color(R.color.line))
                box.addView(div, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1))
            }
        }
        return box
    }

    private fun pill(t: String, bg: Int, fg: Int): TextView = TextView(act).apply {
        text = t
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(fg)
        val d = GradientDrawable()
        d.cornerRadius = px(14f).toFloat()
        d.setColor(bg)
        background = d
        setPadding(px(12f), px(6f), px(12f), px(6f))
    }

    private fun fmtAngle(a: Double): String = CalcLogic.fmtTrim(a, 1)

    // ============================================================ ① 오프셋·절단길이
    private fun currentOffsetAngle(): Double? = when (offAngleMode) {
        0 -> 45.0
        1 -> 90.0
        else -> offAngleCustom.trim().toDoubleOrNull()
    }

    private fun buildOffset() {
        val sizes = PipeRepository.steelSizes.map { it.a }
        val c0 = card(0)
        c0.addView(titleView("📐 오프셋·절단길이 계산기"))
        c0.addView(descView("기존 앱의 JIS B 2311/2312 엘보 표값(45°/90°, 롱/숏)으로 엘보 2개 공제량과 실제 파이프 절단 길이를 계산합니다."))

        c0.addView(sectionLabel("구경 (A/B)"))
        c0.addView(chipRow(sizes.map { "$it A" }, { sizes[it] == offSize }) { idx ->
            offSize = sizes[idx]; render()
        })
        c0.addView(descView("선택: ${offSize}A (${PipeRepository.steelB(offSize)}) · 외경 Ø${BlueprintView.fmt(PipeRepository.steelOd(offSize))} mm"))

        c0.addView(sectionLabel("엘보 각도"))
        c0.addView(chipRow(listOf("45°", "90°", "임의 각도"), { it == offAngleMode }) { idx ->
            offAngleMode = idx; render()
        })
        if (offAngleMode == 2) {
            c0.addView(numberField("각도 (${CalcLogic.OFFSET_ANGLE_MIN.toInt()}~${CalcLogic.OFFSET_ANGLE_MAX.toInt()}°)", offAngleCustom, "예: 30") {
                offAngleCustom = it; updateOffsetResults()
            })
        }

        c0.addView(sectionLabel("엘보 타입 (반드시 선택)"))
        c0.addView(chipRow(listOf("롱(Long)", "숏(Short)"), { (it == 0) == offTypeLong }) { idx ->
            offTypeLong = idx == 0; render()
        })

        c0.addView(sectionLabel("입력 방식"))
        c0.addView(chipRow(listOf("단차 S 입력", "중심~중심 D 입력"), { it == offInputMode }) { idx ->
            offInputMode = idx; render()
        })
        c0.addView(numberField(if (offInputMode == 0) "단차 S (mm)" else "중심~중심 D (mm)", offInput, "mm") {
            offInput = it; updateOffsetResults()
        })
        content.addView(c0)

        val cd = card(8)
        cd.addView(titleView("오프셋 도식"))
        offDiagram = BlueprintView(act)
        cd.addView(offDiagram, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(232f)))
        cd.addView(descView("도식은 이해를 돕기 위한 개략도(치수 비율 반영)입니다. 노란색 구간이 실제로 절단할 파이프 길이입니다."))
        content.addView(cd)

        val cr = card(8)
        cr.addView(titleView("계산 결과"))
        offResultBox = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        cr.addView(offResultBox)
        content.addView(cr)

        val cc = card(8)
        cc.addView(titleView("롱(L) vs 숏(S) 비교"))
        offCompareBox = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        cc.addView(offCompareBox)
        content.addView(cc)

        content.addView(
            noticeView("※ 45°·90° 및 롱(L)/숏(S) 엘보 종류에 따라 치수가 다릅니다. 절단 전 실물 엘보 치수를 반드시 확인하세요."),
            topMarginParams(8f)
        )
        content.addView(
            descView("반올림 규칙: 표시는 소수 첫째 자리 반올림(.05는 올림), 계산은 반올림 전 원값 사용. H는 JIS B 2311/2312 표값(45°=H, 90°=F), 임의 각도는 H = R·tan(θ/2) (R = 90° 중심~끝)."),
            topMarginParams(4f)
        )
        updateOffsetResults()
    }

    private fun updateOffsetResults() {
        val resBox = offResultBox
        val cmpBox = offCompareBox
        resBox.removeAllViews()
        cmpBox.removeAllViews()
        val dia = offDiagram
        val angle = currentOffsetAngle()
        val input = offInput.trim().toDoubleOrNull()
        val a = offSize
        val angleOk = angle != null && angle >= CalcLogic.OFFSET_ANGLE_MIN && angle <= CalcLogic.OFFSET_ANGLE_MAX
        val inputOk = input != null && input > 0.0

        if (!angleOk) {
            resBox.addView(descView("엘보 각도를 ${CalcLogic.OFFSET_ANGLE_MIN.toInt()}°~${CalcLogic.OFFSET_ANGLE_MAX.toInt()}° 사이로 입력하세요."))
            dia.setDiagram(Diagram(mode = DiagramMode.NONE, noSpecMsg = "엘보 각도를 확인하세요.\n(임의 각도 ${CalcLogic.OFFSET_ANGLE_MIN.toInt()}° ~ ${CalcLogic.OFFSET_ANGLE_MAX.toInt()}°)"))
        } else if (!inputOk) {
            resBox.addView(descView("${if (offInputMode == 0) "단차 S" else "중심~중심 D"}를 0보다 큰 값(mm)으로 입력하세요."))
            dia.setDiagram(Diagram(mode = DiagramMode.NONE, noSpecMsg = "입력값을 확인하세요.\n0보다 큰 mm 값을 입력하세요."))
        } else {
            val ang = angle!!
            val inMm = input!!
            val sel = CalcLogic.offset(a, ang, offTypeLong, offInputMode == 0, inMm)
            if (sel == null) {
                val typeName = if (offTypeLong) "롱(Long)" else "숏(Short)"
                resBox.addView(descView("${a}A ${fmtAngle(ang)}° $typeName 엘보는 JIS B 2311/2312 표에 없습니다.\n롱(Long) 엘보를 선택하거나 다른 구경·각도를 선택하세요."))
                dia.setDiagram(Diagram(mode = DiagramMode.NONE, noSpecMsg = "${a}A ${fmtAngle(ang)}° $typeName 엘보 규격이 없습니다.\n다른 타입을 선택하세요."))
            } else if (sel.cutLength <= 0.0) {
                val typeName = if (offTypeLong) "롱(Long)" else "숏(Short)"
                resBox.addView(rowsCard(listOf(
                    "구경" to "${a}A (${PipeRepository.steelB(a)})",
                    "엘보" to "${fmtAngle(ang)}° $typeName · H(중심~끝) ${CalcLogic.fmt1(sel.h)} mm",
                    "대각 중심거리 D" to "${CalcLogic.fmt1(sel.diagD)} mm",
                    "엘보 2개 공제 2H" to "2 × ${CalcLogic.fmt1(sel.h)} = ${CalcLogic.fmt1(sel.deduct2H)} mm",
                    "절단 길이" to "${CalcLogic.fmt1(sel.cutLength)} mm (절단 불가)"
                ), highlightIndex = 4))
                resBox.addView(descView("2H가 D보다 커서 절단 길이가 0 이하입니다. 단차를 키우거나 숏(Short)·다른 각도를 선택하세요."))
                dia.setDiagram(Diagram(mode = DiagramMode.NONE, noSpecMsg = "절단 불가: 2H(${CalcLogic.fmt1(sel.deduct2H)}) > D(${CalcLogic.fmt1(sel.diagD)})\n단차를 키우거나 숏(Short)·다른 각도를 선택하세요."))
            } else {
                val typeName = if (offTypeLong) "롱(Long)" else "숏(Short)"
                val rows = listOf(
                    "구경" to "${a}A (${PipeRepository.steelB(a)})",
                    "엘보" to "${fmtAngle(ang)}° $typeName · H(중심~끝) ${CalcLogic.fmt1(sel.h)} mm",
                    "단차 S" to "${CalcLogic.fmt1(sel.offsetS)} mm",
                    "대각 중심거리 D = S ÷ sin θ" to "${CalcLogic.fmt1(sel.diagD)} mm",
                    "엘보 2개 공제 2H" to "2 × ${CalcLogic.fmt1(sel.h)} = ${CalcLogic.fmt1(sel.deduct2H)} mm",
                    "실제 파이프 절단 길이" to "${CalcLogic.fmt1(sel.cutLength)} mm"
                )
                resBox.addView(rowsCard(rows, highlightIndex = rows.size - 1))
                val op = if (offInputMode == 0) "÷ sin" else "× sin"
                resBox.addView(descView("계산: D = ${CalcLogic.fmtTrim(inMm, 3)} $op ${fmtAngle(ang)}° = ${CalcLogic.fmt2(sel.diagD)} mm · 절단 = D − 2H = ${CalcLogic.fmt2(sel.diagD)} − ${CalcLogic.fmt2(sel.deduct2H)} = ${CalcLogic.fmt2(sel.cutLength)} mm → 표시 ${CalcLogic.fmt1(sel.cutLength)} mm"))
                val note = "${fmtAngle(ang)}° ${if (offTypeLong) "롱" else "숏"} · H ${CalcLogic.fmt1(sel.h)} · 공제 ${CalcLogic.fmt1(sel.deduct2H)} · 절단 ${CalcLogic.fmt1(sel.cutLength)} mm"
                dia.setDiagram(Diagram(mode = DiagramMode.OFFSET, a = ang, b = sel.offsetS, c = sel.diagD, d1 = sel.h, d2 = sel.cutLength, note = note))
            }
        }

        // 롱(L) vs 숏(S) 비교 카드
        if (angleOk && inputOk) {
            val ang = angle!!
            val inMm = input!!
            val base = CalcLogic.offset(a, ang, true, offInputMode == 0, inMm)
            if (base != null) {
                val longH = CalcLogic.elbowCenterToEnd(a, ang, true)
                val shortH = CalcLogic.elbowCenterToEnd(a, ang, false)
                val lCut = longH?.let { base.diagD - 2.0 * it }
                val sCut = shortH?.let { base.diagD - 2.0 * it }
                cmpBox.addView(descView("대각 중심거리 D = ${CalcLogic.fmt1(base.diagD)} mm · 표기: 롱(Long) / 숏(Short)"))
                val crows = listOf(
                    "중심~끝 H (mm)" to "${longH?.let { CalcLogic.fmt1(it) } ?: "규격 없음"} / ${shortH?.let { CalcLogic.fmt1(it) } ?: "규격 없음"}",
                    "엘보 2개 공제 2H (mm)" to "${longH?.let { CalcLogic.fmt1(2.0 * it) } ?: "규격 없음"} / ${shortH?.let { CalcLogic.fmt1(2.0 * it) } ?: "규격 없음"}",
                    "절단 길이 (mm)" to "${lCut?.let { CalcLogic.fmt1(it) } ?: "규격 없음"} / ${sCut?.let { CalcLogic.fmt1(it) } ?: "규격 없음"}"
                )
                cmpBox.addView(rowsCard(crows))
                when {
                    lCut != null && sCut != null -> {
                        val msg = StringBuilder()
                        msg.append("숏(Short) 절단이 롱(Long)보다 ${CalcLogic.fmt1(sCut - lCut)} mm 더 깁니다.")
                        if (lCut <= 0.0) msg.append(" 롱(Long)은 절단 불가(2H > D).")
                        if (sCut <= 0.0) msg.append(" 숏(Short)도 절단 불가(2H > D).")
                        cmpBox.addView(descView(msg.toString()))
                    }
                    shortH == null && longH != null ->
                        cmpBox.addView(descView("${a}A ${fmtAngle(ang)}° 숏(Short) 엘보는 JIS B 2311/2312 표에 규정이 없습니다."))
                    longH == null && shortH == null ->
                        cmpBox.addView(descView("${a}A ${fmtAngle(ang)}° 엘보 규격이 없습니다."))
                }
            } else {
                cmpBox.addView(descView("비교할 엘보 규격이 없습니다."))
            }
        } else {
            cmpBox.addView(descView("각도와 입력값을 올바르게 입력하면 롱(L)·숏(S) 비교값이 표시됩니다."))
        }
    }

    // ============================================================ ② 플랜지 볼트·스패너
    private fun buildBolt() {
        val kList = listOf("5K", "10K", "20K")
        val sizes = PipeRepository.steelSizes.map { it.a }
        val c0 = card(0)
        c0.addView(titleView("🔩 플랜지 볼트·스패너 참고"))
        c0.addView(descView("기존 JIS B 2220 5K/10K/20K 플랜지 규격의 볼트 호칭·개수·구멍과 KS B 1002·1012 육각볼트·너트의 스패너 대변거리(mm)를 보여줍니다."))
        c0.addView(sectionLabel("플랜지 등급 (JIS B 2220:2012)"))
        c0.addView(chipRow(kList, { kList[it] == boltK }) { idx -> boltK = kList[idx]; render() })
        c0.addView(sectionLabel("호칭경"))
        c0.addView(chipRow(sizes.map { "$it A" }, { sizes[it] == boltSize }) { idx -> boltSize = sizes[idx]; render() })
        content.addView(c0)

        val row = PipeRepository.flanges[boltK]?.get(boltSize)
        val c1 = card(8)
        c1.addView(titleView("볼트 정보 · ${boltSize}A $boltK"))
        if (row == null) {
            c1.addView(descView("이 조합은 JIS B 2220:2012 표에 없습니다. 다른 등급·호칭을 선택하세요."))
            content.addView(c1)
            return
        }
        val nom = CalcLogic.boltNominal(row.bolt)
        val wr = CalcLogic.wrench(row.bolt)
        val boltDia = nom.removePrefix("M").toDoubleOrNull()
        val rows = mutableListOf<Pair<String, String>>()
        rows.add("플랜지" to "${boltSize}A (${PipeRepository.steelB(boltSize)}) · $boltK")
        rows.add("기준 규격" to "JIS B 2220:2012")
        rows.add("볼트 호칭" to row.bolt)
        rows.add("볼트 개수" to "${row.n}개")
        rows.add("볼트 구멍" to "Ø${BlueprintView.fmt(row.h)} mm × ${row.n}개")
        rows.add("스패너·복스 대변 — 본체(ISO·KS B 1002/1012)" to (wr?.let { "${it.first} mm" } ?: "-"))
        rows.add("스패너·복스 대변 — 부속서(구 JIS·시중)" to (wr?.let { if (it.second == it.first) "${it.second} mm (동일)" else "${it.second} mm" } ?: "-"))
        if (boltDia != null) rows.add("볼트 구멍 여유 (h − d)" to "${BlueprintView.fmt(row.h - boltDia)} mm")
        rows.add("볼트 원 PCD C" to "Ø${BlueprintView.fmt(row.c)} mm")
        rows.add("플랜지 외경 D" to "Ø${BlueprintView.fmt(row.d)} mm")
        rows.add("플랜지 두께 t" to "${BlueprintView.fmt(row.t)} mm")
        c1.addView(rowsCard(rows))
        c1.addView(descView("스패너 대변은 볼트 머리·너트의 맞변(대변) 거리입니다. M10·M12·M14·M22는 본체(ISO)와 부속서(구 JIS형·시중 유통) 값이 다르므로 실물 볼트 머리·너트 대변을 확인하세요."))
        content.addView(c1)

        val c2 = card(8)
        c2.addView(titleView("스패너 대변 참고표 (KS B 1002 · KS B 1012)"))
        val wkeys = CalcLogic.wrenchS.keys.toList()
        val trows = ArrayList<Pair<String, String>>()
        for (m in wkeys) {
            val pair = CalcLogic.wrenchS[m] ?: continue
            val iso = pair.first
            val annex = pair.second
            trows.add(m to if (iso == annex) "${iso} mm (본체·부속서 동일)" else "본체 ${iso} mm · 부속서 ${annex} mm")
        }
        c2.addView(rowsCard(trows, highlightIndex = wkeys.indexOf(nom)))
        c2.addView(descView("단위 mm. 본체 = KS B 1002·1012 / ISO 4014·4032 계열 · 부속서 = 구 JIS·DIN 계열(국내 철물점·볼트상 시중 유통). 출처: KS B 1002:2001 / KS B 1012 본체·부속서 표, JIS B 1180:2014."))
        content.addView(c2)

        content.addView(
            noticeView("※ 조임 토크는 볼트 재질·윤활·가스켓 사양에 따라 다르므로 현장 설계서·제조사 기준을 따르세요."),
            topMarginParams(8f)
        )
    }

    // ============================================================ ③ 양중·샤클 WLL
    private fun liftSizes(): List<Int> = when (liftFam) {
        "SPP" -> PipeRepository.spp.keys.sorted()
        "SGP" -> PipeRepository.sgp.keys.sorted()
        "STPG" -> PipeRepository.stpg[liftSch]?.keys?.sorted() ?: emptyList()
        else -> PipeRepository.sts[liftSch]?.keys?.sorted() ?: emptyList()
    }

    private fun pipeThickness(fam: String, sch: String, a: Int): Double? = when (fam) {
        "SPP" -> PipeRepository.spp[a]
        "SGP" -> PipeRepository.sgp[a]
        "STPG" -> PipeRepository.stpg[sch]?.get(a)
        else -> PipeRepository.sts[sch]?.get(a)
    }

    private fun syncLiftFromSpec() {
        val sizes = liftSizes()
        if (sizes.isNotEmpty() && !sizes.contains(liftSize)) {
            liftSize = PipeRepository.nearestSize(sizes, liftSize)
        }
        val od = PipeRepository.steelOd(liftSize)
        val t = pipeThickness(liftFam, liftSch, liftSize)
        if (od > 0.0) liftOd = BlueprintView.fmt(od)
        if (t != null) liftT = BlueprintView.fmt(t)
    }

    private fun buildLifting() {
        val c0 = card(0)
        c0.addView(titleView("🏗️ 양중·샤클 허용하중(WLL) 계산기"))
        c0.addView(descView("파이프 재질·외경·두께·길이로 단위중량과 총 중량을 구하고, 2점 양중 줄걸이 사잇각에 따른 1줄당 장력과 참고 샤클 WLL 등급을 계산합니다."))

        c0.addView(sectionLabel("파이프 규격에서 선택 (외경·두께 자동 입력 · 직접 수정 가능)"))
        val fams = listOf("SPP", "SGP", "STPG", "STS")
        c0.addView(chipRow(fams, { fams[it] == liftFam }) { idx ->
            liftFam = fams[idx]
            if (liftFam == "SPP" || liftFam == "SGP" || liftFam == "STPG") liftMat = 0
            if (liftFam == "STS") liftMat = 1
            if (liftFam == "STPG" && !PipeRepository.stpg.containsKey(liftSch)) liftSch = "Sch 40"
            if (liftFam == "STS" && !PipeRepository.sts.containsKey(liftSch)) liftSch = "Sch 40"
            syncLiftFromSpec()
            render()
        })
        if (liftFam == "STPG" || liftFam == "STS") {
            val schs = if (liftFam == "STPG") listOf("Sch 10", "Sch 20", "Sch 40", "Sch 80")
            else listOf("Sch 5S", "Sch 10S", "Sch 20S", "Sch 40", "Sch 80")
            c0.addView(chipRow(schs, { schs[it] == liftSch }) { idx ->
                liftSch = schs[idx]
                syncLiftFromSpec()
                render()
            })
        }
        val lsizes = liftSizes()
        if (lsizes.isNotEmpty()) {
            c0.addView(chipRow(lsizes.map { "$it A" }, { lsizes[it] == liftSize }) { idx ->
                liftSize = lsizes[idx]
                syncLiftFromSpec()
                render()
            })
        }
        val schLabel = if (liftFam == "STPG" || liftFam == "STS") " $liftSch" else ""
        c0.addView(descView("선택: $liftFam$schLabel ${liftSize}A (${PipeRepository.steelB(liftSize)}) · 외경 Ø${BlueprintView.fmt(PipeRepository.steelOd(liftSize))} mm"))

        c0.addView(sectionLabel("재질 · 비중 (g/cm³)"))
        val mats = CalcLogic.materials
        c0.addView(chipRow(mats.map { "${it.name} ${BlueprintView.fmt(it.rho)}" }, { it == liftMat }) { idx ->
            liftMat = idx; render()
        })
        c0.addView(numberField("외경 OD (mm)", liftOd, "예: 114.3") { liftOd = it; updateLiftingResults() })
        c0.addView(numberField("두께 t (mm)", liftT, "예: 4.5") { liftT = it; updateLiftingResults() })
        c0.addView(numberField("길이 (m)", liftLen, "예: 6") { liftLen = it; updateLiftingResults() })

        c0.addView(sectionLabel("2점 양중 사잇각 (두 줄 사이 각)"))
        val angles = listOf(30, 60, 90, 120)
        c0.addView(chipRow(angles.map { "$it°" }, { angles[it] == liftAngle }) { idx ->
            liftAngle = angles[idx]; render()
        })
        content.addView(c0)

        val c1 = card(8)
        c1.addView(titleView("계산 결과"))
        liftResultBox = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        c1.addView(liftResultBox)
        content.addView(c1)

        content.addView(
            noticeView("※ 참고용 계산치입니다. 실제 양중 시 인증 샤클 WLL 각인 및 현장 안전관리자 기준을 따르세요."),
            topMarginParams(8f)
        )
        content.addView(
            descView("단위중량 = ρ × π/4 × (OD² − ID²) / 1000 (kg/m), ID = OD − 2t · 1줄당 장력 T = W / (2·cos(θ/2)), θ는 두 줄 사이 사잇각 · 필요 최소 WLL = T × ${CalcLogic.fmtTrim(CalcLogic.SHACKLE_MARGIN, 2)} (참고 여유율 50%) 이상인 표준 샤클 WLL 등급 추천 · WLL 등급: Crosby G-209/G-2130 카탈로그(0.33~55 t). 사잇각 90° 초과 주의 · 120° 이상 위험."),
            topMarginParams(4f)
        )
        updateLiftingResults()
    }

    private fun updateLiftingResults() {
        val box = liftResultBox
        box.removeAllViews()
        val od = liftOd.trim().toDoubleOrNull()
        val t = liftT.trim().toDoubleOrNull()
        val len = liftLen.trim().toDoubleOrNull()
        if (od == null || t == null || len == null || od <= 0.0 || t <= 0.0 || od - 2.0 * t <= 0.0 || len <= 0.0) {
            box.addView(descView("외경·두께·길이를 올바르게 입력하세요. (외경 > 2 × 두께, 모두 0보다 커야 함)"))
            return
        }
        val mat = CalcLogic.materials[liftMat]
        val id = od - 2.0 * t
        val w = CalcLogic.unitWeightKgPerM(mat.rho, od, t)
        val total = w * len
        val angle = liftAngle.toDouble()
        val factor = CalcLogic.slingFactor(angle)
        val tension = total * factor
        val reqWll = tension * CalcLogic.SHACKLE_MARGIN
        val rec = CalcLogic.recommendShackle(tension)
        val rows = listOf(
            "재질 · 비중" to "${mat.name} · ${BlueprintView.fmt(mat.rho)} g/cm³",
            "외경 × 두께" to "Ø${BlueprintView.fmt(od)} × ${BlueprintView.fmt(t)} mm",
            "내경 ID (OD − 2t)" to "Ø${BlueprintView.fmt(id)} mm",
            "단위중량" to "${CalcLogic.fmtWeight(w)} kg/m",
            "총 중량 W (${BlueprintView.fmt(len)} m)" to "${CalcLogic.fmtWeight(total)} kg (${CalcLogic.fmtTrim(total / 1000.0, 3)} t)",
            "사잇각 θ" to "${liftAngle}°",
            "장력 계수 k = 1 / (2·cos(θ/2))" to "${CalcLogic.fmtTrim(factor, 3)} × W",
            "1줄당 장력 T = W × k" to "${CalcLogic.fmtTrim(tension, 1)} kgf",
            "필요 최소 WLL (T × 1.5 여유율)" to "${CalcLogic.fmtTrim(reqWll, 1)} kgf · ${CalcLogic.fmtTrim(reqWll / 1000.0, 3)} t",
            "참고 샤클 WLL 등급" to (rec?.let { "${CalcLogic.fmtTrim(it.second, 2)} t (${it.first}) 이상" } ?: "표준 등급(55 t) 초과 — 제조사 카탈로그 확인")
        )
        box.addView(rowsCard(rows, highlightIndex = rows.size - 1))
        val risk = CalcLogic.slingRisk(angle)
        val badge = when (risk) {
            CalcLogic.SlingRisk.OK -> Triple("✔ 양호 — 사잇각 ${liftAngle}° (90° 이하)", R.color.ok_bg, R.color.ok_text)
            CalcLogic.SlingRisk.CAUTION -> Triple("⚠ 주의 — 사잇각 ${liftAngle}° (90° 초과)", R.color.warn_bg, R.color.warn_text)
            CalcLogic.SlingRisk.DANGER -> Triple("⛔ 위험 — 사잇각 ${liftAngle}° (120° 이상)", R.color.danger_bg, R.color.danger_text)
        }
        val badgeRow = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, px(8f), 0, px(2f))
        }
        badgeRow.addView(pill(badge.first, color(badge.second), color(badge.third)))
        box.addView(badgeRow)
    }

    // ============================================================ ④ 용접 인치수 & 보온 물량
    private fun buildWeldInsulation() {
        val sizes = PipeRepository.steelSizes.map { it.a }

        // ---- 용접 인치수 카드
        val c0 = card(0)
        c0.addView(titleView("💧 용접 인치수 (Inch-Dia)"))
        c0.addView(descView("관경(B, 인치) × 용접 개소(포인트)를 목록으로 추가해 총 Inch-Dia를 합산합니다. (예: 4B × 5개소 = 20 ID)"))
        c0.addView(sectionLabel("관경 (B/A)"))
        c0.addView(chipRow(sizes.map { "$it A" }, { sizes[it] == weldSize }) { idx ->
            weldSize = sizes[idx]; render()
        })
        val bStr = PipeRepository.steelB(weldSize)
        val bIn = CalcLogic.bToInch(bStr) ?: 0.0
        c0.addView(descView("선택: ${weldSize}A = ${bStr.removeSuffix("B")}B (${CalcLogic.fmtTrim(bIn, 2)} 인치)"))
        c0.addView(numberField("용접 개소 수", weldQty, "1", allowDecimal = false) { weldQty = it })
        val addBtn = TextView(act).apply {
            text = "➕ 목록에 추가"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(color(R.color.blue_dark))
            setBackgroundResource(R.drawable.bg_nav_btn)
            setOnClickListener {
                val q = weldQty.trim().toIntOrNull()
                if (q == null || q <= 0) {
                    Toast.makeText(act, "개소 수를 1 이상 입력하세요", Toast.LENGTH_SHORT).show()
                } else {
                    weldEntries.add(weldSize to q)
                    weldQty = "1"
                    render()
                }
            }
        }
        c0.addView(addBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(44f)).also { it.topMargin = px(6f) })

        if (weldEntries.isEmpty()) {
            c0.addView(descView("아직 추가한 항목이 없습니다. 관경과 개소 수를 입력하고 [목록에 추가]를 누르세요."))
        } else {
            c0.addView(sectionLabel("추가된 항목"))
            weldEntries.forEachIndexed { i, pair ->
                val a = pair.first
                val q = pair.second
                val b = PipeRepository.steelB(a)
                val inch = CalcLogic.bToInch(b) ?: 0.0
                val r = LinearLayout(act).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, px(4f), 0, px(4f))
                }
                val tv = TextView(act).apply {
                    text = "${a}A (${b.removeSuffix("B")}B) × ${q}개소 = ${CalcLogic.fmtTrim(inch * q, 2)} ID"
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(color(R.color.navy))
                }
                r.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                val del = TextView(act).apply {
                    text = "✕ 삭제"
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setTextColor(color(R.color.danger_text))
                    setBackgroundResource(R.drawable.bg_info_alt)
                    setPadding(px(10f), px(6f), px(10f), px(6f))
                    setOnClickListener {
                        if (i < weldEntries.size) weldEntries.removeAt(i)
                        render()
                    }
                }
                r.addView(del)
                c0.addView(r)
            }
        }
        val total = CalcLogic.inchDiaTotal(weldEntries)
        val totalView = TextView(act).apply {
            text = "총 Inch-Dia: ${CalcLogic.fmtTrim(total, 2)} ID"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(color(R.color.blue_dark))
            setPadding(0, px(10f), 0, px(2f))
        }
        c0.addView(totalView)
        if (weldEntries.isNotEmpty()) {
            val reset = TextView(act).apply {
                text = "목록 초기화"
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(color(R.color.danger_text))
                setBackgroundResource(R.drawable.bg_info_alt)
                setPadding(px(12f), px(8f), px(12f), px(8f))
                setOnClickListener {
                    weldEntries.clear()
                    render()
                }
            }
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = px(4f)
            c0.addView(reset, lp)
        }
        c0.addView(descView("계산 규칙: Inch-Dia = 관경(B 인치) × 개소 수 · 15A=0.5B(1/2B), 20A=0.75B(3/4B), 25A=1B, 32A=1.25B(1 1/4B), 40A=1.5B(1 1/2B), 50A=2B, 65A=2.5B, 80A=3B, 90A=3.5B, 100A=4B, 125A=5B, 150A=6B … · 표시: 소수 둘째 자리까지(끝자리 0 생략)."))
        content.addView(c0)

        // ---- 보온 물량 카드
        val c1 = card(8)
        c1.addView(titleView("💧 보온 물량 계산"))
        c1.addView(descView("배관 외경·보온재 두께·배관 길이로 보온 외경, 보온 외표면적(m²), 참고 체적(m³)을 계산합니다."))
        c1.addView(sectionLabel("배관 구경 선택 (외경 자동 입력)"))
        c1.addView(chipRow(sizes.map { "$it A" }, { sizes[it] == insSize }) { idx ->
            insSize = sizes[idx]
            insOd = BlueprintView.fmt(PipeRepository.steelOd(insSize))
            render()
        })
        c1.addView(numberField("배관 외경 OD (mm)", insOd, "예: 114.3") { insOd = it; updateInsResults() })
        c1.addView(numberField("보온재 두께 (mm)", insThick, "예: 50") { insThick = it; updateInsResults() })
        c1.addView(numberField("배관 길이 (m)", insLen, "예: 10") { insLen = it; updateInsResults() })
        insResultBox = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        c1.addView(insResultBox, topMarginParams(4f))
        c1.addView(descView("보온 외경 = OD + 2t · 보온 외표면적 = π × 보온 외경 × 길이 · 보온재 체적 = π/4 × (보온 외경² − OD²) × 길이 · 보온 외경 기준 원통 체적 = π/4 × 보온 외경² × 길이"))
        content.addView(c1)
        updateInsResults()
    }

    private fun updateInsResults() {
        val box = insResultBox
        box.removeAllViews()
        val od = insOd.trim().toDoubleOrNull()
        val th = insThick.trim().toDoubleOrNull()
        val len = insLen.trim().toDoubleOrNull()
        if (od == null || th == null || len == null) {
            box.addView(descView("외경·보온재 두께·길이를 0보다 큰 값으로 입력하세요."))
            return
        }
        val r = CalcLogic.insulation(od, th, len)
        if (r == null) {
            box.addView(descView("외경·보온재 두께·길이를 0보다 큰 값으로 입력하세요."))
            return
        }
        val rows = listOf(
            "보온 외경 (OD + 2t)" to "${BlueprintView.fmt(r.insOd)} mm",
            "보온 외표면적" to "${CalcLogic.fmtTrim(r.outerAreaM2, 3)} m²",
            "단위 길이당 외표면적" to "${CalcLogic.fmtTrim(r.outerAreaM2 / len, 3)} m²/m",
            "보온재 체적 (단면적 × 길이)" to "${CalcLogic.fmtTrim(r.insVolumeM3, 4)} m³ (${CalcLogic.fmtTrim(r.insVolumeM3 * 1000.0, 1)} L)",
            "보온 외경 기준 원통 체적" to "${CalcLogic.fmtTrim(r.outerCylVolumeM3, 4)} m³"
        )
        box.addView(rowsCard(rows))
    }
}
