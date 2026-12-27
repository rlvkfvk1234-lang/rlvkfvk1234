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
import java.util.Locale

/**
 * 「현장 계산기」 4종 UI (1.0.4: 3개 국어 · mm/in·kg/lb 단위 · ASME/ANSI 연동).
 *  - ① 📐 오프셋·절단길이
 *  - ② 🔩 플랜지 볼트·스패너
 *  - ③ 🏗️ 양중·샤클 허용하중(WLL)
 *  - ④ 💧 용접 인치수(Inch-Dia) & 보온 물량
 */
class CalcPanel(
    private val act: AppCompatActivity,
    private val container: LinearLayout,
    private val onStdChanged: () -> Unit = {}
) {

    private val dp: Float get() = act.resources.displayMetrics.density
    private var tab = 0
    private val tabViews = ArrayList<TextView>()
    private lateinit var content: LinearLayout

    // ---- ① 오프셋 상태
    private var offSize = 100
    private var offNps = 3
    private var offAngleMode = 0          // 0=45°, 1=90°, 2=임의
    private var offAngleCustom = "30"
    private var offTypeLong = true
    private var offInputMode = 0          // 0=단차 S, 1=중심~중심 D
    private var offInput = "300"          // 현재 단위(mm 또는 in) 기준 표시값
    private lateinit var offDiagram: BlueprintView
    private lateinit var offResultBox: LinearLayout
    private lateinit var offCompareBox: LinearLayout

    // ---- ② 볼트 상태
    private var boltK = "10K"
    private var boltClass = "150"
    private var boltSize = 100
    private var boltNps = 3

    // ---- ③ 양중 상태
    private var liftFam = "SPP"
    private var liftSch = "Sch 40"
    private var liftSize = 100
    private var liftNps = 3
    private var liftMat = 0
    private var liftOd = "114.3"
    private var liftT = "4.5"
    private var liftLen = "6"
    private var liftAngle = 60
    private lateinit var liftResultBox: LinearLayout

    // ---- ④ 용접·보온 상태
    private var weldSize = 100
    private var weldNps = 3
    private var weldQty = "1"
    private val weldEntries = ArrayList<Triple<String, Double, String>>()   // (라벨, 인치값, 수량표시)
    private var insSize = 100
    private var insNps = 3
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
    private fun s(id: Int): String = Loc.s(id)
    private fun f(id: Int, vararg a: Any): String = Loc.f(id, *a)
    private fun isAsme(): Boolean = AppState.standard == "ASME"

    private fun topMarginParams(topDp: Float): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).also {
            it.topMargin = px(topDp)
        }

    /** 언어 전환 시 계산기 전체를 현재 언어로 다시 그린다 (선택 상태 유지). */
    fun rebuildAll() {
        tabViews.clear()
        buildFrame()
    }

    /** 단위 토글 시 입력 필드의 숫자를 mm↔in, m↔ft 로 바꾼 뒤 다시 그린다. */
    fun onUnitChanged() {
        val toMetric = AppState.metric
        offInput = convField(offInput, toMetric, Units.MM_PER_IN)
        liftOd = convField(liftOd, toMetric, Units.MM_PER_IN)
        liftT = convField(liftT, toMetric, Units.MM_PER_IN)
        liftLen = convField(liftLen, toMetric, Units.M_TO_FT)
        insOd = convField(insOd, toMetric, Units.MM_PER_IN)
        insThick = convField(insThick, toMetric, Units.MM_PER_IN)
        insLen = convField(insLen, toMetric, Units.M_TO_FT)
        render()
    }

    private fun convField(text: String, toMetric: Boolean, factor: Double): String {
        val v = text.trim().toDoubleOrNull() ?: return text
        val r = if (toMetric) v * factor else v / factor
        return Units.trim3(r)
    }

    private fun buildFrame() {
        container.removeAllViews()
        val row = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL }
        val labels = listOf(
            s(R.string.calc_tab_offset), s(R.string.calc_tab_bolt),
            s(R.string.calc_tab_lift), s(R.string.calc_tab_weld)
        )
        labels.forEachIndexed { i, label ->
            val tv = TextView(act).apply {
                text = label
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
        labels.forEachIndexed { i, label ->
            val tv = TextView(act).apply {
                text = label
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

    /** 공통 규격계 전환 칩 (JIS/KS ↔ ASME/ANSI) — 규격 조회 화면과 같은 AppState.standard 를 쓴다. */
    private fun stdChipRow(): HorizontalScrollView {
        val labels = listOf(s(R.string.std_jis), s(R.string.std_asme))
        val asme = isAsme()
        return chipRow(labels, { (it == 1) == asme }) { idx ->
            val v = if (idx == 0) "JIS" else "ASME"
            if (AppState.standard != v) {
                AppState.standard = v
                onStdChanged()
                render()
            }
        }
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
        row.addView(lv, LinearLayout.LayoutParams(px(132f), LinearLayout.LayoutParams.WRAP_CONTENT))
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

    private fun typeName(long: Boolean): String = Loc.s(if (long) R.string.type_long else R.string.type_short)

    private fun npsLabel(idx: Int): String = "${AsmeRepository.nps(idx)}\""

    private fun areaStr(m2: Double, dec: Int = 3): String {
        val v = if (AppState.metric) m2 else Units.m2ToFt2(m2)
        val u = if (AppState.metric) "m²" else "ft²"
        return "${CalcLogic.fmtTrim(v, dec)} $u"
    }

    private fun volStr(m3: Double, dec: Int = 4): String {
        val v = if (AppState.metric) m3 else Units.m3ToFt3(m3)
        val u = if (AppState.metric) "m³" else "ft³"
        return "${CalcLogic.fmtTrim(v, dec)} $u"
    }

    private fun numStr(mm: Double, dec: Int = 1): String {
        val v = if (AppState.metric) mm else Units.mmToIn(mm)
        return CalcLogic.fmtTrim(v, dec)
    }

    private fun numStr2(mm: Double): String {
        val v = if (AppState.metric) mm else Units.mmToIn(mm)
        return CalcLogic.fmtTrim(v, 2)
    }

    // ============================================================ ① 오프셋·절단길이
    private fun currentOffsetAngle(): Double? = when (offAngleMode) {
        0 -> 45.0
        1 -> 90.0
        else -> offAngleCustom.trim().toDoubleOrNull()
    }

    private fun elbowH(angleDeg: Double, longType: Boolean): Double? =
        if (isAsme()) CalcLogic.elbowCenterToEndAsme(offNps, angleDeg, longType)
        else CalcLogic.elbowCenterToEnd(offSize, angleDeg, longType)

    private fun offsetCalc(angleDeg: Double, longType: Boolean, inputIsOffset: Boolean, inputMm: Double): CalcLogic.OffsetResult? =
        if (isAsme()) CalcLogic.offsetAsme(offNps, angleDeg, longType, inputIsOffset, inputMm)
        else CalcLogic.offset(offSize, angleDeg, longType, inputIsOffset, inputMm)

    private fun offsetSizeDesc(): String {
        return if (isAsme()) {
            val p = AsmeRepository.pipe(offNps)
            f(R.string.off_selected_asme, AsmeRepository.nps(offNps), Units.len(p?.odMm ?: 0.0))
        } else {
            f(R.string.off_selected_jis, "$offSize", PipeRepository.steelB(offSize), Units.len(PipeRepository.steelOd(offSize)))
        }
    }

    private fun buildOffset() {
        val asme = isAsme()
        val c0 = card(0)
        c0.addView(titleView(s(R.string.calc_offset_title)))
        c0.addView(descView(s(R.string.calc_offset_desc)))
        c0.addView(stdChipRow())

        c0.addView(sectionLabel(s(R.string.sec_size)))
        if (asme) {
            val idxs = AsmeRepository.npsList.indices.toList()
            c0.addView(chipRow(idxs.map { npsLabel(it) }, { idxs[it] == offNps }) { idx ->
                offNps = idxs[idx]; render()
            })
        } else {
            val sizes = PipeRepository.steelSizes.map { it.a }
            c0.addView(chipRow(sizes.map { "$it A" }, { sizes[it] == offSize }) { idx ->
                offSize = sizes[idx]; render()
            })
        }
        c0.addView(descView(offsetSizeDesc()))

        c0.addView(sectionLabel(s(R.string.sec_elbow_angle)))
        c0.addView(chipRow(listOf("45°", "90°", s(R.string.opt_custom_angle)), { it == offAngleMode }) { idx ->
            offAngleMode = idx; render()
        })
        if (offAngleMode == 2) {
            c0.addView(numberField(
                f(R.string.off_angle_field, CalcLogic.OFFSET_ANGLE_MIN.toInt().toString(), CalcLogic.OFFSET_ANGLE_MAX.toInt().toString()),
                offAngleCustom, "30"
            ) {
                offAngleCustom = it; updateOffsetResults()
            })
        }

        c0.addView(sectionLabel(s(R.string.sec_elbow_type)))
        c0.addView(chipRow(listOf(s(R.string.type_long), s(R.string.type_short)), { (it == 0) == offTypeLong }) { idx ->
            offTypeLong = idx == 0; render()
        })

        c0.addView(sectionLabel(s(R.string.sec_input_mode)))
        c0.addView(chipRow(listOf(s(R.string.opt_offset_input_s), s(R.string.opt_offset_input_d)), { it == offInputMode }) { idx ->
            offInputMode = idx; render()
        })
        c0.addView(numberField(
            if (offInputMode == 0) f(R.string.off_field_s, Units.lenUnit()) else f(R.string.off_field_d, Units.lenUnit()),
            offInput, Units.lenUnit()
        ) {
            offInput = it; updateOffsetResults()
        })
        content.addView(c0)

        val cd = card(8)
        cd.addView(titleView(s(R.string.off_diagram_title)))
        offDiagram = BlueprintView(act)
        cd.addView(offDiagram, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(232f)))
        cd.addView(descView(s(R.string.off_diagram_desc)))
        content.addView(cd)

        val cr = card(8)
        cr.addView(titleView(s(R.string.off_result_title)))
        offResultBox = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        cr.addView(offResultBox)
        content.addView(cr)

        val cc = card(8)
        cc.addView(titleView(s(R.string.off_cmp_title)))
        offCompareBox = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        cc.addView(offCompareBox)
        content.addView(cc)

        content.addView(noticeView(s(R.string.notice_offset)), topMarginParams(8f))
        content.addView(descView(s(R.string.off_footnote)), topMarginParams(4f))
        updateOffsetResults()
    }

    private fun offsetSizeLabelForMsg(): String =
        if (isAsme()) "NPS ${AsmeRepository.nps(offNps)}\"" else "${offSize}A"

    private fun updateOffsetResults() {
        val resBox = offResultBox
        val cmpBox = offCompareBox
        resBox.removeAllViews()
        cmpBox.removeAllViews()
        val dia = offDiagram
        val angle = currentOffsetAngle()
        val inputMm = Units.parseLen(offInput)
        val angleOk = angle != null && angle >= CalcLogic.OFFSET_ANGLE_MIN && angle <= CalcLogic.OFFSET_ANGLE_MAX
        val inputOk = inputMm != null && inputMm > 0.0
        val unit = Units.lenUnit()

        if (!angleOk) {
            resBox.addView(descView(f(R.string.off_err_angle, CalcLogic.OFFSET_ANGLE_MIN.toInt().toString(), CalcLogic.OFFSET_ANGLE_MAX.toInt().toString())))
            dia.setDiagram(Diagram(mode = DiagramMode.NONE, noSpecMsg = f(R.string.off_none_angle, CalcLogic.OFFSET_ANGLE_MIN.toInt().toString(), CalcLogic.OFFSET_ANGLE_MAX.toInt().toString())))
        } else if (!inputOk) {
            resBox.addView(descView(f(R.string.off_err_input, if (offInputMode == 0) s(R.string.opt_offset_input_s) else s(R.string.opt_offset_input_d), unit)))
            dia.setDiagram(Diagram(mode = DiagramMode.NONE, noSpecMsg = f(R.string.off_none_input, unit)))
        } else {
            val ang = angle!!
            val inMm = inputMm!!
            val sel = offsetCalc(ang, offTypeLong, offInputMode == 0, inMm)
            val typeName = typeName(offTypeLong)
            if (sel == null) {
                val msg = if (isAsme()) f(R.string.off_no_elbow_asme, AsmeRepository.nps(offNps), fmtAngle(ang), typeName)
                else f(R.string.off_no_elbow_jis, "$offSize", fmtAngle(ang), typeName)
                resBox.addView(descView(msg))
                dia.setDiagram(Diagram(mode = DiagramMode.NONE, noSpecMsg = msg))
            } else if (sel.cutLength <= 0.0) {
                resBox.addView(rowsCard(listOf(
                    s(R.string.row_size) to offsetSizeDesc(),
                    s(R.string.off_row_elbow) to f(R.string.off_row_elbow_val, fmtAngle(ang), typeName, Units.len(sel.h)),
                    s(R.string.off_row_diag) to Units.len(sel.diagD),
                    s(R.string.off_row_deduct) to f(R.string.off_row_deduct_val, Units.len(sel.h), Units.len(sel.deduct2H)),
                    s(R.string.off_row_cut) to f(R.string.off_cut_impossible_val, Units.len(sel.cutLength))
                ), highlightIndex = 4))
                resBox.addView(descView(f(R.string.off_cut_impossible_desc, numStr(sel.deduct2H), numStr(sel.diagD))))
                dia.setDiagram(Diagram(mode = DiagramMode.NONE, noSpecMsg = f(R.string.off_none_cut, numStr(sel.deduct2H), numStr(sel.diagD))))
            } else {
                val rows = listOf(
                    s(R.string.row_size) to offsetSizeDesc(),
                    s(R.string.off_row_elbow) to f(R.string.off_row_elbow_val, fmtAngle(ang), typeName, Units.len(sel.h)),
                    s(R.string.off_row_offset) to Units.len(sel.offsetS),
                    s(R.string.off_row_diag_eq) to Units.len(sel.diagD),
                    s(R.string.off_row_deduct) to f(R.string.off_row_deduct_val, Units.len(sel.h), Units.len(sel.deduct2H)),
                    s(R.string.off_row_cut) to Units.len(sel.cutLength)
                )
                resBox.addView(rowsCard(rows, highlightIndex = rows.size - 1))
                val op = if (offInputMode == 0) "÷ sin" else "× sin"
                val inDisp = if (AppState.metric) CalcLogic.fmtTrim(inMm, 3) else CalcLogic.fmtTrim(Units.mmToIn(inMm), 3)
                resBox.addView(descView(f(R.string.off_formula_desc, inDisp, op, fmtAngle(ang), numStr2(sel.diagD), numStr2(sel.deduct2H), numStr2(sel.cutLength))))
                val note = f(R.string.off_note_diagram, fmtAngle(ang), typeName, Units.len(sel.h), Units.len(sel.deduct2H), Units.len(sel.cutLength))
                dia.setDiagram(Diagram(
                    mode = DiagramMode.OFFSET, a = ang,
                    b = Units.conv(sel.offsetS), c = Units.conv(sel.diagD),
                    d1 = Units.conv(sel.h), d2 = Units.conv(sel.cutLength), note = note
                ))
            }
        }

        // 롱(L) vs 숏(S) 비교 카드
        if (angleOk && inputOk) {
            val ang = angle!!
            val inMm = inputMm!!
            val base = offsetCalc(ang, true, offInputMode == 0, inMm)
            if (base != null) {
                val longH = elbowH(ang, true)
                val shortH = elbowH(ang, false)
                val lCut = longH?.let { base.diagD - 2.0 * it }
                val sCut = shortH?.let { base.diagD - 2.0 * it }
                cmpBox.addView(descView(f(R.string.off_cmp_diag, Units.len(base.diagD))))
                val noSpec = s(R.string.no_spec_title)
                val crows = listOf(
                    f(R.string.off_cmp_h, unit) to "${longH?.let { Units.len(it) } ?: noSpec} / ${shortH?.let { Units.len(it) } ?: noSpec}",
                    f(R.string.off_cmp_2h, unit) to "${longH?.let { Units.len(2.0 * it) } ?: noSpec} / ${shortH?.let { Units.len(2.0 * it) } ?: noSpec}",
                    f(R.string.off_cmp_cut, unit) to "${lCut?.let { Units.len(it) } ?: noSpec} / ${sCut?.let { Units.len(it) } ?: noSpec}"
                )
                cmpBox.addView(rowsCard(crows))
                when {
                    lCut != null && sCut != null -> {
                        val msg = StringBuilder()
                        msg.append(f(R.string.off_cmp_short_longer, Units.len(sCut - lCut)))
                        if (lCut <= 0.0) msg.append(s(R.string.off_cmp_long_impossible))
                        if (sCut <= 0.0) msg.append(s(R.string.off_cmp_short_impossible))
                        cmpBox.addView(descView(msg.toString()))
                    }
                    shortH == null && longH != null ->
                        cmpBox.addView(descView(if (isAsme()) f(R.string.off_cmp_no_short_asme, AsmeRepository.nps(offNps), fmtAngle(ang))
                        else f(R.string.off_cmp_no_short, "$offSize", fmtAngle(ang))))
                    longH == null && shortH == null ->
                        cmpBox.addView(descView(f(R.string.off_cmp_no_both, offsetSizeLabelForMsg(), fmtAngle(ang))))
                }
            } else {
                cmpBox.addView(descView(s(R.string.off_cmp_none)))
            }
        } else {
            cmpBox.addView(descView(s(R.string.off_cmp_need_input)))
        }
    }

    // ============================================================ ② 플랜지 볼트·스패너
    private fun buildBolt() {
        val asme = isAsme()
        val sizes = PipeRepository.steelSizes.map { it.a }
        val c0 = card(0)
        c0.addView(titleView(s(R.string.calc_bolt_title)))
        c0.addView(descView(if (asme) s(R.string.calc_bolt_desc_asme) else s(R.string.calc_bolt_desc)))
        c0.addView(stdChipRow())

        if (asme) {
            val cls = listOf("150", "300")
            c0.addView(sectionLabel(s(R.string.bolt_class_asme)))
            c0.addView(chipRow(cls.map { f(R.string.flange_class_n, it) }, { cls[it] == boltClass }) { idx ->
                boltClass = cls[idx]; render()
            })
            c0.addView(sectionLabel(s(R.string.sec_size)))
            val idxs = AsmeRepository.npsList.indices.toList()
            c0.addView(chipRow(idxs.map { npsLabel(it) }, { idxs[it] == boltNps }) { idx ->
                boltNps = idxs[idx]; render()
            })
        } else {
            val kList = listOf("5K", "10K", "20K")
            c0.addView(sectionLabel(s(R.string.bolt_class_jis)))
            c0.addView(chipRow(kList, { kList[it] == boltK }) { idx -> boltK = kList[idx]; render() })
            c0.addView(sectionLabel(s(R.string.sec_size)))
            c0.addView(chipRow(sizes.map { "$it A" }, { sizes[it] == boltSize }) { idx -> boltSize = sizes[idx]; render() })
        }
        content.addView(c0)

        if (asme) {
            buildBoltAsmeCards()
        } else {
            buildBoltJisCards()
        }

        content.addView(noticeView(s(R.string.notice_torque)), topMarginParams(8f))
    }

    private fun buildBoltJisCards() {
        val row = PipeRepository.flanges[boltK]?.get(boltSize)
        val c1 = card(8)
        c1.addView(titleView(f(R.string.bolt_info_title, "$boltSize", boltK)))
        if (row == null) {
            c1.addView(descView(s(R.string.bolt_no_spec)))
            content.addView(c1)
            return
        }
        val nom = CalcLogic.boltNominal(row.bolt)
        val wr = CalcLogic.wrench(row.bolt)
        val boltDia = nom.removePrefix("M").toDoubleOrNull()
        val rows = mutableListOf<Pair<String, String>>()
        rows.add(s(R.string.row_flange) to f(R.string.bolt_flange_info, "$boltSize", PipeRepository.steelB(boltSize), boltK))
        rows.add(s(R.string.row_standard) to "JIS B 2220:2012")
        rows.add(s(R.string.row_bolt_size) to row.bolt)
        rows.add(s(R.string.row_bolt_count) to f(R.string.bolt_count_val, row.n))
        rows.add(s(R.string.row_bolt_holes) to f(R.string.bolt_hole_fmt, Units.len(row.h), row.n))
        rows.add(s(R.string.bolt_wrench_body) to (wr?.let { Units.len(it.first.toDouble()) } ?: "-"))
        rows.add(s(R.string.bolt_wrench_annex) to (wr?.let {
            if (it.second == it.first) f(R.string.same_value, Units.len(it.second.toDouble())) else Units.len(it.second.toDouble())
        } ?: "-"))
        if (boltDia != null) rows.add(s(R.string.bolt_clearance) to Units.len(row.h - boltDia))
        rows.add(s(R.string.row_pcd_c) to "Ø" + Units.len(row.c))
        rows.add(s(R.string.row_od_d) to "Ø" + Units.len(row.d))
        rows.add(s(R.string.row_thickness_t) to Units.len(row.t))
        c1.addView(rowsCard(rows))
        c1.addView(descView(s(R.string.bolt_wrench_desc)))
        content.addView(c1)

        val c2 = card(8)
        c2.addView(titleView(s(R.string.bolt_table_jis_title)))
        val wkeys = CalcLogic.wrenchS.keys.toList()
        val trows = ArrayList<Pair<String, String>>()
        for (m in wkeys) {
            val pair = CalcLogic.wrenchS[m] ?: continue
            val iso = pair.first
            val annex = pair.second
            trows.add(m to if (iso == annex) f(R.string.same_value, Units.len(iso.toDouble())) else f(R.string.bolt_wrench_both, Units.len(iso.toDouble()), Units.len(annex.toDouble())))
        }
        c2.addView(rowsCard(trows, highlightIndex = wkeys.indexOf(nom)))
        c2.addView(descView(s(R.string.bolt_table_jis_desc)))
        content.addView(c2)
    }

    private fun buildBoltAsmeCards() {
        val nps = AsmeRepository.nps(boltNps)
        val fl = AsmeRepository.flange(boltClass, boltNps)
        val c1 = card(8)
        c1.addView(titleView(f(R.string.bolt_info_title_asme, nps, boltClass)))
        if (fl == null) {
            c1.addView(descView(s(R.string.bolt_no_spec_asme)))
            content.addView(c1)
            return
        }
        val nut = AsmeRepository.wrench[fl.bolt]
        val rows = mutableListOf<Pair<String, String>>()
        rows.add(s(R.string.row_flange) to f(R.string.bolt_flange_info_asme, nps, boltClass))
        rows.add(s(R.string.row_standard) to "ASME B16.5 Class $boltClass")
        rows.add(s(R.string.row_bolt_dia) to f(R.string.bolt_dia_val, fl.bolt, Units.len2(fl.boltMm)))
        rows.add(s(R.string.row_bolt_count) to f(R.string.bolt_count_val, fl.n))
        rows.add(s(R.string.row_bolt_holes) to f(R.string.bolt_hole_fmt, Units.len(fl.holeMm), fl.n))
        rows.add(s(R.string.row_pcd_c) to "Ø" + Units.len2(fl.pcdMm))
        rows.add(s(R.string.row_od_d) to "Ø" + Units.len2(fl.odMm))
        rows.add(s(R.string.row_flange_thick) to Units.len2(fl.tfMm))
        if (nut != null) rows.add(s(R.string.row_nut_af) to f(R.string.nut_af_val, nut.af, Units.len2(nut.afMm)))
        c1.addView(rowsCard(rows))
        c1.addView(descView(s(R.string.bolt_wrench_desc_asme)))
        content.addView(c1)

        val c2 = card(8)
        c2.addView(titleView(s(R.string.bolt_table_asme_title)))
        val trows = ArrayList<Pair<String, String>>()
        var hi = -1
        AsmeRepository.wrench.forEach { (k, w) ->
            if (k == fl.bolt) hi = trows.size
            trows.add("${k}\"" to f(R.string.nut_af_val, w.af, Units.len2(w.afMm)))
        }
        c2.addView(rowsCard(trows, highlightIndex = hi))
        c2.addView(descView(s(R.string.bolt_table_asme_desc)))
        content.addView(c2)
    }

    // ============================================================ ③ 양중·샤클 WLL
    private fun liftAsmeGroup(): String = if (liftFam == "ASME_SS") "SS" else "CS"

    private fun liftSizes(): List<Int> = when (liftFam) {
        "SPP" -> PipeRepository.spp.keys.sorted()
        "SGP" -> PipeRepository.sgp.keys.sorted()
        "STPG" -> PipeRepository.stpg[liftSch]?.keys?.sorted() ?: emptyList()
        "STS" -> PipeRepository.sts[liftSch]?.keys?.sorted() ?: emptyList()
        else -> AsmeRepository.npsList.indices.toList()
    }

    private fun liftSelected(): Int = if (liftFam.startsWith("ASME")) liftNps else liftSize

    private fun liftSelect(v: Int) {
        if (liftFam.startsWith("ASME")) { liftNps = v } else { liftSize = v }
    }

    private fun liftSchedules(): List<String> = when (liftFam) {
        "STPG" -> listOf("Sch 10", "Sch 20", "Sch 40", "Sch 80")
        "STS" -> listOf("Sch 5S", "Sch 10S", "Sch 20S", "Sch 40", "Sch 80")
        "ASME_CS" -> AsmeRepository.csSchedules
        "ASME_SS" -> AsmeRepository.ssSchedules
        else -> emptyList()
    }

    private fun liftOdMm(): Double {
        return if (liftFam.startsWith("ASME")) AsmeRepository.pipe(liftNps)?.odMm ?: 0.0
        else PipeRepository.steelOd(liftSize)
    }

    private fun liftThicknessMm(): Double? = when (liftFam) {
        "SPP" -> PipeRepository.spp[liftSize]
        "SGP" -> PipeRepository.sgp[liftSize]
        "STPG" -> PipeRepository.stpg[liftSch]?.get(liftSize)
        "STS" -> PipeRepository.sts[liftSch]?.get(liftSize)
        else -> AsmeRepository.pipe(liftNps)?.let { AsmeRepository.wallOf(it, liftAsmeGroup(), liftSch) }?.tMm
    }

    private fun syncLiftFromSpec() {
        val sizes = liftSizes()
        if (sizes.isNotEmpty() && !sizes.contains(liftSelected())) {
            liftSelect(PipeRepository.nearestSize(sizes, liftSelected()))
        }
        val od = liftOdMm()
        val t = liftThicknessMm()
        if (od > 0.0) liftOd = Units.fieldLen(od)
        if (t != null) liftT = Units.fieldLen(t)
    }

    private fun liftFamLabel(fam: String): String = when (fam) {
        "ASME_CS" -> s(R.string.grp_asme_cs)
        "ASME_SS" -> s(R.string.grp_asme_ss)
        else -> fam
    }

    private fun liftSizeLabel(): String =
        if (liftFam.startsWith("ASME")) "NPS ${npsLabel(liftNps)}" else "${liftSize}A (${PipeRepository.steelB(liftSize)})"

    private fun matName(i: Int): String = when (i) {
        0 -> s(R.string.mat_cs)
        1 -> "SUS304"
        else -> "SUS316"
    }

    private fun buildLifting() {
        val c0 = card(0)
        c0.addView(titleView(s(R.string.calc_lift_title)))
        c0.addView(descView(s(R.string.calc_lift_desc)))
        c0.addView(stdChipRow())

        c0.addView(sectionLabel(s(R.string.lift_sec_pipe)))
        val fams = listOf("SPP", "SGP", "STPG", "STS", "ASME_CS", "ASME_SS")
        c0.addView(chipRow(fams.map { liftFamLabel(it) }, { fams[it] == liftFam }) { idx ->
            liftFam = fams[idx]
            if (liftFam == "SPP" || liftFam == "SGP" || liftFam == "STPG" || liftFam == "ASME_CS") liftMat = 0
            if (liftFam == "STS") liftMat = 1
            if (liftFam == "ASME_SS") liftMat = 1
            if (liftFam == "STPG" && !PipeRepository.stpg.containsKey(liftSch)) liftSch = "Sch 40"
            if (liftFam == "STS" && !PipeRepository.sts.containsKey(liftSch)) liftSch = "Sch 40"
            if (liftFam == "ASME_CS" && !AsmeRepository.csSchedules.contains(liftSch)) liftSch = "Sch 40"
            if (liftFam == "ASME_SS" && !AsmeRepository.ssSchedules.contains(liftSch)) liftSch = "Sch 40S"
            syncLiftFromSpec()
            render()
        })
        val schs = liftSchedules()
        if (schs.isNotEmpty()) {
            c0.addView(chipRow(schs, { schs[it] == liftSch }) { idx ->
                liftSch = schs[idx]
                syncLiftFromSpec()
                render()
            })
        }
        val lsizes = liftSizes()
        if (lsizes.isNotEmpty()) {
            val sel = liftSelected()
            c0.addView(chipRow(lsizes.map { if (liftFam.startsWith("ASME")) npsLabel(it) else "$it A" }, { lsizes[it] == sel }) { idx ->
                liftSelect(lsizes[idx])
                syncLiftFromSpec()
                render()
            })
        }
        val schLabel = if (schs.isNotEmpty()) " $liftSch" else ""
        c0.addView(descView(f(R.string.lift_selected, liftFamLabel(liftFam) + schLabel, liftSizeLabel(), Units.len(liftOdMm()))))

        c0.addView(sectionLabel(s(R.string.lift_sec_material)))
        val mats = CalcLogic.materials
        c0.addView(chipRow(mats.mapIndexed { i, m -> "${matName(i)} ${BlueprintView.fmt(m.rho)}" }, { it == liftMat }) { idx ->
            liftMat = idx; render()
        })
        c0.addView(numberField(f(R.string.lift_od_label, Units.lenUnit()), liftOd, "114.3") { liftOd = it; updateLiftingResults() })
        c0.addView(numberField(f(R.string.lift_t_label, Units.lenUnit()), liftT, "4.5") { liftT = it; updateLiftingResults() })
        c0.addView(numberField(f(R.string.lift_len_label, Units.meterUnit()), liftLen, "6") { liftLen = it; updateLiftingResults() })

        c0.addView(sectionLabel(s(R.string.lift_sec_angle)))
        val angles = listOf(30, 60, 90, 120)
        c0.addView(chipRow(angles.map { "$it°" }, { angles[it] == liftAngle }) { idx ->
            liftAngle = angles[idx]; render()
        })
        content.addView(c0)

        val c1 = card(8)
        c1.addView(titleView(s(R.string.off_result_title)))
        liftResultBox = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        c1.addView(liftResultBox)
        content.addView(c1)

        content.addView(noticeView(s(R.string.notice_lifting)), topMarginParams(8f))
        content.addView(descView(f(R.string.lift_footnote, CalcLogic.fmtTrim(CalcLogic.SHACKLE_MARGIN, 2))), topMarginParams(4f))
        updateLiftingResults()
    }

    private fun updateLiftingResults() {
        val box = liftResultBox
        box.removeAllViews()
        val od = Units.parseLen(liftOd)
        val t = Units.parseLen(liftT)
        val lenRaw = liftLen.trim().toDoubleOrNull()
        val len = if (lenRaw == null) null else if (AppState.metric) lenRaw else Units.ftToM(lenRaw)
        if (od == null || t == null || len == null || od <= 0.0 || t <= 0.0 || od - 2.0 * t <= 0.0 || len <= 0.0) {
            box.addView(descView(s(R.string.lift_err_input)))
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
        val lenDisp = if (AppState.metric) "${CalcLogic.fmtTrim(len, 3)} m" else "${CalcLogic.fmtTrim(Units.mToFt(len), 3)} ft"
        val kgfStr = CalcLogic.fmtTrim(tension, 1)
        val reqStr = CalcLogic.fmtTrim(reqWll, 1)
        val tonDisp = CalcLogic.fmtTrim(reqWll / 1000.0, 3)
        val rows = listOf(
            s(R.string.lift_row_mat) to f(R.string.lift_row_mat_val, matName(liftMat), BlueprintView.fmt(mat.rho)),
            s(R.string.lift_row_od_t) to f(R.string.lift_row_od_t_val, Units.len(od), Units.len(t)),
            s(R.string.lift_row_id) to "Ø" + Units.len(id),
            s(R.string.row_unit_weight) to Units.kgM2(w),
            f(R.string.lift_row_total, lenDisp) to f(R.string.lift_row_total_val, Units.mass(total), CalcLogic.fmtTrim(total / 1000.0, 3)),
            f(R.string.lift_row_angle, liftAngle.toString()) to f(R.string.lift_row_angle_val, liftAngle.toString()),
            s(R.string.lift_row_factor) to f(R.string.lift_row_factor_val, CalcLogic.fmtTrim(factor, 3)),
            s(R.string.lift_row_tension) to Units.forceStr(kgfStr),
            s(R.string.lift_row_req_wll) to f(R.string.lift_row_req_wll_val, Units.forceStr(reqStr), tonDisp),
            s(R.string.lift_row_shackle) to (rec?.let { f(R.string.lift_row_shackle_val, CalcLogic.fmtTrim(it.second, 2), it.first) } ?: s(R.string.lift_row_shackle_over))
        )
        box.addView(rowsCard(rows, highlightIndex = rows.size - 1))
        val risk = CalcLogic.slingRisk(angle)
        val badge = when (risk) {
            CalcLogic.SlingRisk.OK -> Triple(f(R.string.lift_badge_ok, liftAngle.toString()), R.color.ok_bg, R.color.ok_text)
            CalcLogic.SlingRisk.CAUTION -> Triple(f(R.string.lift_badge_caution, liftAngle.toString()), R.color.warn_bg, R.color.warn_text)
            CalcLogic.SlingRisk.DANGER -> Triple(f(R.string.lift_badge_danger, liftAngle.toString()), R.color.danger_bg, R.color.danger_text)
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
    private fun weldInch(a: Int, nps: Int): Double =
        if (isAsme()) CalcLogic.npsInch(AsmeRepository.nps(nps)) ?: 0.0
        else CalcLogic.bToInch(PipeRepository.steelB(a)) ?: 0.0

    private fun buildWeldInsulation() {
        val asme = isAsme()
        val sizes = PipeRepository.steelSizes.map { it.a }
        val idxs = AsmeRepository.npsList.indices.toList()
        val curWeld = if (asme) weldNps else weldSize
        val curIns = if (asme) insNps else insSize

        // ---- 용접 인치수 카드
        val c0 = card(0)
        c0.addView(titleView(s(R.string.calc_weld_title)))
        c0.addView(descView(s(R.string.calc_weld_desc)))
        c0.addView(stdChipRow())
        c0.addView(sectionLabel(s(R.string.weld_sec_size)))
        if (asme) {
            c0.addView(chipRow(idxs.map { npsLabel(it) }, { idxs[it] == weldNps }) { idx ->
                weldNps = idxs[idx]; render()
            })
        } else {
            c0.addView(chipRow(sizes.map { "$it A" }, { sizes[it] == weldSize }) { idx ->
                weldSize = sizes[idx]; render()
            })
        }
        val bStr = PipeRepository.steelB(weldSize)
        val bIn = weldInch(weldSize, weldNps)
        c0.addView(descView(if (asme) f(R.string.weld_selected_asme, AsmeRepository.nps(weldNps), CalcLogic.fmtTrim(bIn, 2))
        else f(R.string.weld_selected_jis, "$weldSize", bStr.removeSuffix("B"), CalcLogic.fmtTrim(bIn, 2))))
        c0.addView(numberField(s(R.string.weld_qty_label), weldQty, "1", allowDecimal = false) { weldQty = it })
        val addBtn = TextView(act).apply {
            text = s(R.string.weld_add_btn)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(color(R.color.blue_dark))
            setBackgroundResource(R.drawable.bg_nav_btn)
            setOnClickListener {
                val q = weldQty.trim().toIntOrNull()
                if (q == null || q <= 0) {
                    Toast.makeText(act, s(R.string.weld_toast_qty), Toast.LENGTH_SHORT).show()
                } else {
                    val label = if (asme) AsmeRepository.nps(weldNps) else "${weldSize}A (${bStr.removeSuffix("B")}B)"
                    weldEntries.add(Triple(label, bIn, "$q"))
                    weldQty = "1"
                    render()
                }
            }
        }
        c0.addView(addBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(44f)).also { it.topMargin = px(6f) })

        if (weldEntries.isEmpty()) {
            c0.addView(descView(s(R.string.weld_empty)))
        } else {
            c0.addView(sectionLabel(s(R.string.weld_sec_entries)))
            weldEntries.forEachIndexed { i, entry ->
                val label = entry.first
                val inch = entry.second
                val q = entry.third
                val qInt = q.toIntOrNull() ?: 0
                val r = LinearLayout(act).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, px(4f), 0, px(4f))
                }
                val tv = TextView(act).apply {
                    text = if (asme) f(R.string.weld_entry_asme, label, q, CalcLogic.fmtTrim(inch * qInt, 2))
                    else f(R.string.weld_entry_jis, label, q, CalcLogic.fmtTrim(inch * qInt, 2))
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(color(R.color.navy))
                }
                r.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                val del = TextView(act).apply {
                    text = s(R.string.weld_del)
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
        var total = 0.0
        for (e in weldEntries) {
            val q = e.third.toIntOrNull() ?: 0
            total += e.second * q
        }
        val totalView = TextView(act).apply {
            text = f(R.string.weld_total, CalcLogic.fmtTrim(total, 2))
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(color(R.color.blue_dark))
            setPadding(0, px(10f), 0, px(2f))
        }
        c0.addView(totalView)
        if (weldEntries.isNotEmpty()) {
            val reset = TextView(act).apply {
                text = s(R.string.weld_reset)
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
        c0.addView(descView(s(R.string.weld_rules)))
        content.addView(c0)

        // ---- 보온 물량 카드
        val c1 = card(8)
        c1.addView(titleView(s(R.string.calc_ins_title)))
        c1.addView(descView(s(R.string.calc_ins_desc)))
        c1.addView(sectionLabel(s(R.string.ins_sec_size)))
        if (asme) {
            c1.addView(chipRow(idxs.map { npsLabel(it) }, { idxs[it] == insNps }) { idx ->
                insNps = idxs[idx]
                insOd = Units.fieldLen(AsmeRepository.pipe(insNps)?.odMm ?: 0.0)
                render()
            })
        } else {
            c1.addView(chipRow(sizes.map { "$it A" }, { sizes[it] == insSize }) { idx ->
                insSize = sizes[idx]
                insOd = Units.fieldLen(PipeRepository.steelOd(insSize))
                render()
            })
        }
        c1.addView(numberField(f(R.string.ins_od_label, Units.lenUnit()), insOd, "114.3") { insOd = it; updateInsResults() })
        c1.addView(numberField(f(R.string.ins_thick_label, Units.lenUnit()), insThick, "50") { insThick = it; updateInsResults() })
        c1.addView(numberField(f(R.string.ins_len_label, Units.meterUnit()), insLen, "10") { insLen = it; updateInsResults() })
        insResultBox = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        c1.addView(insResultBox, topMarginParams(4f))
        c1.addView(descView(s(R.string.ins_formula_desc)))
        content.addView(c1)
        updateInsResults()
    }

    private fun updateInsResults() {
        val box = insResultBox
        box.removeAllViews()
        val od = Units.parseLen(insOd)
        val th = Units.parseLen(insThick)
        val lenRaw = insLen.trim().toDoubleOrNull()
        val len = if (lenRaw == null) null else if (AppState.metric) lenRaw else Units.ftToM(lenRaw)
        if (od == null || th == null || len == null) {
            box.addView(descView(s(R.string.ins_err_input)))
            return
        }
        val r = CalcLogic.insulation(od, th, len)
        if (r == null) {
            box.addView(descView(s(R.string.ins_err_input)))
            return
        }
        val lenDisp = if (AppState.metric) "${CalcLogic.fmtTrim(len, 3)} m" else "${CalcLogic.fmtTrim(Units.mToFt(len), 3)} ft"
        val perLen = if (AppState.metric) areaStr(r.outerAreaM2 / len, 3) + "/m" else areaStr(r.outerAreaM2 / len, 3) + "/ft"
        val rows = listOf(
            s(R.string.ins_row_od) to Units.len(r.insOd),
            s(R.string.ins_row_area) to areaStr(r.outerAreaM2, 3),
            s(R.string.ins_row_unit_area) to perLen,
            s(R.string.ins_row_vol) to volStr(r.insVolumeM3, 4) + " (${CalcLogic.fmtTrim(r.insVolumeM3 * 1000.0, 1)} L)",
            s(R.string.ins_row_cyl) to volStr(r.outerCylVolumeM3, 4)
        )
        box.addView(rowsCard(rows))
        box.addView(descView(f(R.string.ins_len_echo, lenDisp)))
    }
}
