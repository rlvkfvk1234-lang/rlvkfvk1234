package com.kimwansu.pipespec

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import java.util.Locale
import kotlin.math.abs

/**
 * 1.0.4 앱 전역 상태 — 언어(ko/en/hi) · 단위(mm·kg ↔ in·lb) · 규격계(JIS/KS ↔ ASME/ANSI).
 * MainActivity 상단 버튼에서 바꾸며, 계산기(CalcPanel)·도면(BlueprintView)도 이 상태를 따른다.
 */
object AppState {
    var lang: String = "ko"        // ko | en | hi
    var metric: Boolean = true     // true = mm·kg, false = in·lb
    var standard: String = "JIS"   // JIS | ASME
}

/** 3개 국어 문자열 조회 — 수동 전환한 언어의 리소스(values/ · values-en/ · values-hi/)를 읽는다. */
object Loc {
    const val KO = "ko"
    const val EN = "en"
    const val HI = "hi"

    private var appContext: Context? = null
    private var cachedRes: Resources? = null
    private var cachedLang: String = ""

    fun init(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    /** 기기 시스템 언어 감지: hi* → हिन्दी, ko* → 한국어, 그 외 → English */
    fun detect(locale: Locale): String {
        val l = locale.language.lowercase(Locale.US)
        return when {
            l.startsWith("hi") -> HI
            l.startsWith("ko") -> KO
            else -> EN
        }
    }

    fun normalize(lang: String): String = when (lang) {
        EN -> EN
        HI -> HI
        else -> KO
    }

    fun set(lang: String) {
        AppState.lang = normalize(lang)
        cachedRes = null
    }

    fun locale(): Locale = when (AppState.lang) {
        EN -> Locale.forLanguageTag("en")
        HI -> Locale.forLanguageTag("hi")
        else -> Locale.forLanguageTag("ko")
    }

    private fun resources(): Resources {
        val cached = cachedRes
        if (cached != null && cachedLang == AppState.lang) return cached
        val base = appContext ?: throw IllegalStateException("Loc.init() not called")
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(locale())
        cfg.setLayoutDirection(locale())
        val r = base.createConfigurationContext(cfg).resources
        cachedRes = r
        cachedLang = AppState.lang
        return r
    }

    fun s(@StringRes id: Int): String = resources().getString(id)

    fun f(@StringRes id: Int, vararg args: Any): String = resources().getString(id, *args)
}

/**
 * 단위 변환·표시.
 *  - 1 in = 25.4 mm (정확)
 *  - 1 kg/m = 0.671968975 lb/ft
 *  - 1 kg = 2.2046226218 lb (1 kgf = 2.2046226218 lbf)
 *  - 1 m² = 10.763910417 ft², 1 m³ = 35.31466672 ft³, 1 m = 3.280839895 ft
 * 내부 계산은 항상 mm·kg·m 로 하고, 표시할 때만 AppState.metric 에 따라 변환한다.
 */
object Units {
    const val MM_PER_IN = 25.4
    const val KGM_TO_LBFT = 0.671968975
    const val KG_TO_LB = 2.2046226218
    const val M2_TO_FT2 = 10.763910417
    const val M3_TO_FT3 = 35.31466672
    const val M_TO_FT = 3.280839895

    val metric: Boolean get() = AppState.metric

    fun mmToIn(mm: Double): Double = mm / MM_PER_IN
    fun inToMm(v: Double): Double = v * MM_PER_IN
    fun kgMToLbFt(v: Double): Double = v * KGM_TO_LBFT
    fun kgToLb(v: Double): Double = v * KG_TO_LB
    fun m2ToFt2(v: Double): Double = v * M2_TO_FT2
    fun m3ToFt3(v: Double): Double = v * M3_TO_FT3
    fun mToFt(v: Double): Double = v * M_TO_FT
    fun ftToM(v: Double): Double = v / M_TO_FT

    /** 도면·치수에 넘길 값: 현재 단위 기준(mm 또는 in) */
    fun conv(mm: Double): Double = if (metric) mm else mmToIn(mm)

    /** 인치 표기: 1 이상은 소수 둘째자리 이상(4.50, 1.125), 1 미만은 셋째자리(0.109, 0.840) */
    fun inStr(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "-"
        val a = abs(v)
        var t = String.format(Locale.US, "%.3f", v)
        if (t.contains('.')) {
            if (a >= 1.0) {
                while (t.endsWith("0") && t.substringAfter('.').length > 2) t = t.dropLast(1)
            }
            t = t.trimEnd('.')
        }
        return t
    }

    /** 길이(mm 입력) → 현재 단위 문자열 ("114.3 mm" 또는 "4.50 in") */
    fun len(mm: Double): String =
        if (metric) "${BlueprintView.fmt(mm)} mm" else "${inStr(mmToIn(mm))} in"

    /** 길이(mm 입력) → 현재 단위 + 괄호 병기 */
    fun len2(mm: Double): String =
        if (metric) "${BlueprintView.fmt(mm)} mm (${inStr(mmToIn(mm))} in)"
        else "${inStr(mmToIn(mm))} in (${BlueprintView.fmt(mm)} mm)"

    /** 무게 숫자 포맷 (100↑ 정수, 10↑ 1자리, 1↑ 2자리, 그 미만 3자리) */
    fun fmtW(w: Double): String = when {
        w.isNaN() || w.isInfinite() -> "-"
        w >= 100.0 -> String.format(Locale.US, "%.0f", w)
        w >= 10.0 -> String.format(Locale.US, "%.1f", w)
        w >= 1.0 -> String.format(Locale.US, "%.2f", w).trimEnd('0').trimEnd('.')
        else -> String.format(Locale.US, "%.3f", w)
    }

    /** 단위중량(kg/m 입력) → 현재 단위 */
    fun kgM(w: Double): String =
        if (metric) "${fmtW(w)} kg/m" else "${fmtW(kgMToLbFt(w))} lb/ft"

    /** 단위중량(kg/m 입력) → 현재 단위 + 괄호 병기 */
    fun kgM2(w: Double): String =
        if (metric) "${fmtW(w)} kg/m (${fmtW(kgMToLbFt(w))} lb/ft)"
        else "${fmtW(kgMToLbFt(w))} lb/ft (${fmtW(w)} kg/m)"

    /** 중량(kg 입력) → 현재 단위 */
    fun mass(kg: Double): String =
        if (metric) "${fmtW(kg)} kg" else "${fmtW(kgToLb(kg))} lb"

    /** 힘(kgf 입력) → 현재 단위 문자열 (숫자는 fmtTrim 결과를 넘겨받는다) */
    fun forceStr(valueFormatted: String, isMetric: Boolean = metric): String =
        if (isMetric) "$valueFormatted kgf" else "$valueFormatted lbf"

    /**
     * 입력 필드 문자열을 현재 단위 → 내부 단위로 변환해 파싱.
     * isLen: mm ↔ in, isMassLen: kg/m ↔ lb/ft (필드 자체는 kg/m·lb/ft), isMeter: m ↔ ft
     */
    fun parseLen(text: String): Double? {
        val v = text.trim().toDoubleOrNull() ?: return null
        return if (metric) v else inToMm(v)
    }

    /** 내부 단위(mm 등) → 입력 필드 표시 문자열 */
    fun fieldLen(mm: Double): String = if (metric) trim3(mm) else trim3(mmToIn(mm))
    fun fieldM(m: Double): String = if (metric) trim3(m) else trim3(mToFt(m))
    fun fieldKgM(v: Double): String = if (metric) trim3(v) else trim3(kgMToLbFt(v))

    fun trim3(v: Double): String {
        val s = String.format(Locale.US, "%.3f", v)
        return if (s.contains('.')) s.trimEnd('0').trimEnd('.') else s
    }

    /** 입력 필드에 표시할 길이 단위 기호 */
    fun lenUnit(): String = Loc.s(if (metric) R.string.unit_mm else R.string.unit_in)
    fun meterUnit(): String = Loc.s(if (metric) R.string.unit_m else R.string.unit_ft)
}
