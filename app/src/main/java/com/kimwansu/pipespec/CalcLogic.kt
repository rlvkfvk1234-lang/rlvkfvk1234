package com.kimwansu.pipespec

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * 1.0.3 현장 계산기 4종의 순수 계산 로직 (Android UI 의존 없음).
 *  - ① 오프셋·절단길이: JIS B 2311/2312 엘보 표값(롱/숏, 45°/90°) 연동
 *  - ② 플랜지 볼트·스패너: JIS B 2220 5K/10K/20K + KS B 1002/1012 대변 s
 *  - ③ 양중·샤클 WLL: 재질 비중(CS 7.85 / SUS304 7.93 / SUS316 7.98) + 2점 줄걸이 장력
 *  - ④ 용접 인치수(Inch-Dia) & 보온 물량
 */
object CalcLogic {

    // ============================================================ ① 오프셋·절단길이
    const val OFFSET_ANGLE_MIN = 10.0
    const val OFFSET_ANGLE_MAX = 90.0

    data class OffsetResult(
        val angleDeg: Double,
        val h: Double,          // 엘보 중심~끝 H (mm)
        val offsetS: Double,    // 단차 S (mm)
        val diagD: Double,      // 대각 중심~중심 D (mm)
        val deduct2H: Double,   // 엘보 2개 공제 2H (mm)
        val cutLength: Double   // 실제 파이프 절단 길이 = D − 2H (mm)
    )

    /**
     * 엘보 중심~끝 H(mm).
     *  - 45° → JIS B 2311/2312 표값 (hL / hS)
     *  - 90° → JIS B 2311/2312 표값 (fL / fS)
     *  - 임의 각도 → R · tan(θ/2), R은 90° 중심~끝(=곡률반경) 표값 (fL / fS)
     * 표에 없는 조합(예: 15A·20A 숏 90°, 15~32A 숏 45°)은 null.
     */
    fun elbowCenterToEnd(a: Int, angleDeg: Double, longType: Boolean): Double? {
        val e = PipeRepository.elbows[a] ?: return null
        val r = if (longType) e.fL else e.fS
        val h45 = if (longType) e.hL else e.hS
        return when {
            abs(angleDeg - 45.0) < 1e-6 -> h45
            abs(angleDeg - 90.0) < 1e-6 -> r
            angleDeg >= OFFSET_ANGLE_MIN && angleDeg <= OFFSET_ANGLE_MAX && r != null ->
                r * tan(Math.toRadians(angleDeg / 2.0))
            else -> null
        }
    }

    /**
     * inputIsOffset=true → inputMm은 단차 S, false → 대각 중심~중심 D.
     * D = S / sin θ,  cut = D − 2H. (표시는 소수 첫째 자리 반올림, 계산은 원값 사용)
     */
    fun offset(a: Int, angleDeg: Double, longType: Boolean, inputIsOffset: Boolean, inputMm: Double): OffsetResult? {
        if (inputMm <= 0.0 || angleDeg < OFFSET_ANGLE_MIN || angleDeg > OFFSET_ANGLE_MAX) return null
        val h = elbowCenterToEnd(a, angleDeg, longType) ?: return null
        val rad = Math.toRadians(angleDeg)
        val offsetS: Double
        val diagD: Double
        if (inputIsOffset) {
            offsetS = inputMm
            diagD = inputMm / sin(rad)
        } else {
            diagD = inputMm
            offsetS = inputMm * sin(rad)
        }
        return OffsetResult(angleDeg, h, offsetS, diagD, 2.0 * h, diagD - 2.0 * h)
    }

    // ============================================================ ② 플랜지 볼트·스패너
    /**
     * KS B 1002(6각 볼트)·KS B 1012(6각 너트) 대변 s(mm).
     *  first  = 본체 (ISO 4014/4017·ISO 4032 계열)
     *  second = 부속서 (구 JIS·DIN 계열, 국내 철물점·볼트상 시중 유통)
     * 출처: KS B 1002:2001 본체·부속서 표, KS B 1012 본체·부속서 표, JIS B 1180:2014.
     */
    val wrenchS: Map<String, Pair<Int, Int>> = linkedMapOf(
        "M10" to (16 to 17),
        "M12" to (18 to 19),
        "M14" to (21 to 22),
        "M16" to (24 to 24),
        "M18" to (27 to 27),
        "M20" to (30 to 30),
        "M22" to (34 to 32),
        "M24" to (36 to 36),
        "M27" to (41 to 41),
        "M30" to (46 to 46),
        "M33" to (50 to 50),
        "M36" to (55 to 55)
    )

    /** "M30×3" → "M30" (가늘나사 피치 표기 제거) */
    fun boltNominal(bolt: String): String = bolt.substringBefore("×").trim()

    fun wrench(bolt: String): Pair<Int, Int>? = wrenchS[boltNominal(bolt)]

    // ============================================================ ③ 양중·샤클 WLL
    data class Material(val name: String, val rho: Double)

    /** 비중 ρ (g/cm³) — 탄소강 7.85, SUS304 7.93, SUS316 7.98 */
    val materials: List<Material> = listOf(
        Material("CS", 7.85),
        Material("SUS304", 7.93),
        Material("SUS316", 7.98)
    )

    /** 단위중량 kg/m = ρ × π/4 × (OD² − ID²) / 1000,  ID = OD − 2t */
    fun unitWeightKgPerM(rho: Double, od: Double, t: Double): Double {
        if (od <= 0.0 || t <= 0.0) return 0.0
        val id = od - 2.0 * t
        if (id <= 0.0) return 0.0
        return rho * (PI / 4.0) * (od * od - id * id) / 1000.0
    }

    /** 2점 양중 1줄당 장력 계수 k = 1 / (2·cos(θ/2)) — 90°=0.7071, 120°=1.000 */
    fun slingFactor(includedAngleDeg: Double): Double {
        if (includedAngleDeg <= 0.0 || includedAngleDeg >= 180.0) return 0.0
        return 1.0 / (2.0 * cos(Math.toRadians(includedAngleDeg / 2.0)))
    }

    /** 1줄당 장력(kgf) = W(kg) × k */
    fun slingTension(weightKg: Double, includedAngleDeg: Double): Double {
        if (weightKg <= 0.0) return 0.0
        return weightKg * slingFactor(includedAngleDeg)
    }

    enum class SlingRisk { OK, CAUTION, DANGER }

    /** 사잇각 90° 초과 주의, 120° 이상 위험 */
    fun slingRisk(includedAngleDeg: Double): SlingRisk = when {
        includedAngleDeg >= 120.0 -> SlingRisk.DANGER
        includedAngleDeg > 90.0 -> SlingRisk.CAUTION
        else -> SlingRisk.OK
    }

    /** Crosby G-209 / G-2130 앵커 샤클 표준 WLL 등급 (t) — 3/16" ~ 2-1/2" */
    val shackleGrades: List<Pair<String, Double>> = listOf(
        "3/16\"" to 0.33,
        "1/4\"" to 0.5,
        "5/16\"" to 0.75,
        "3/8\"" to 1.0,
        "7/16\"" to 1.5,
        "1/2\"" to 2.0,
        "5/8\"" to 3.25,
        "3/4\"" to 4.75,
        "7/8\"" to 6.5,
        "1\"" to 8.5,
        "1-1/8\"" to 9.5,
        "1-1/4\"" to 12.0,
        "1-3/8\"" to 13.5,
        "1-1/2\"" to 17.0,
        "1-3/4\"" to 25.0,
        "2\"" to 35.0,
        "2-1/2\"" to 55.0
    )

    /** 참고 여유율: 필요 최소 WLL = 1줄당 장력 × 1.5 (50% 여유) */
    const val SHACKLE_MARGIN = 1.5

    /** 1줄당 장력(kgf) → 필요 최소 WLL(t) 이상인 가장 작은 표준 등급 */
    fun recommendShackle(tensionKgf: Double): Pair<String, Double>? {
        if (tensionKgf <= 0.0) return null
        val requiredT = tensionKgf * SHACKLE_MARGIN / 1000.0
        return shackleGrades.firstOrNull { it.second + 1e-9 >= requiredT }
    }

    // ============================================================ ④ 용접 인치수 & 보온
    /** "1 1/4B" → 1.25, "4B" → 4.0, "1/2B" → 0.5 */
    fun bToInch(b: String): Double? {
        val s = b.trim().removeSuffix("B").trim()
        if (s.isEmpty()) return null
        val parts = s.split(" ")
        return try {
            when (parts.size) {
                1 -> fracOrNum(parts[0])
                2 -> parts[0].toDouble() + (fracOrNum(parts[1]) ?: return null)
                else -> null
            }
        } catch (_: NumberFormatException) {
            null
        }
    }

    private fun fracOrNum(s: String): Double? {
        if (s.contains("/")) {
            val f = s.split("/")
            if (f.size != 2) return null
            return f[0].toDouble() / f[1].toDouble()
        }
        return s.toDouble()
    }

    /** 총 Inch-Dia = Σ (B 인치 × 개소 수) */
    fun inchDiaTotal(entries: List<Pair<Int, Int>>): Double =
        entries.sumOf { (a, qty) -> (bToInch(PipeRepository.steelB(a)) ?: 0.0) * qty }

    data class InsulationResult(
        val insOd: Double,             // 보온 외경 = OD + 2t (mm)
        val outerAreaM2: Double,       // 보온 외표면적 = π × 보온외경 × 길이 (m²)
        val insVolumeM3: Double,       // 보온재 체적 = π/4 × (보온외경² − OD²) × 길이 (m³)
        val outerCylVolumeM3: Double   // 보온 외경 기준 원통 체적 = π/4 × 보온외경² × 길이 (m³)
    )

    fun insulation(pipeOd: Double, thick: Double, lengthM: Double): InsulationResult? {
        if (pipeOd <= 0.0 || thick <= 0.0 || lengthM <= 0.0) return null
        val d = pipeOd + 2.0 * thick
        val area = PI * (d / 1000.0) * lengthM
        val insVol = (PI / 4.0) * (d * d - pipeOd * pipeOd) / 1.0e6 * lengthM
        val outerVol = (PI / 4.0) * (d / 1000.0) * (d / 1000.0) * lengthM
        return InsulationResult(d, area, insVol, outerVol)
    }

    // ============================================================ 1.0.4 ASME 연동 (B16.9 엘보)
    /**
     * ASME B16.9 엘보 중심~끝 H(mm). npsIdx = AsmeRepository.npsList 인덱스.
     *  - 90° → 90° LR(A) 또는 90° SR(A) 표값
     *  - 45° → 45° LR(B) 표값 (B16.9에는 45° 숏 엘보가 없다 → null)
     *  - 임의 각도 → R·tan(θ/2), R은 90° 중심~끝 표값 (LR = 1.5·NPS)
     */
    fun elbowCenterToEndAsme(npsIdx: Int, angleDeg: Double, longType: Boolean): Double? {
        val e = AsmeRepository.elbows.getOrNull(npsIdx) ?: return null
        val r90 = if (longType) e.lr90Mm else e.sr90Mm
        return when {
            abs(angleDeg - 45.0) < 1e-6 -> if (longType) e.lr45Mm else null
            abs(angleDeg - 90.0) < 1e-6 -> r90
            angleDeg >= OFFSET_ANGLE_MIN && angleDeg <= OFFSET_ANGLE_MAX && r90 != null ->
                r90 * tan(Math.toRadians(angleDeg / 2.0))
            else -> null
        }
    }

    /** ASME B16.9 오프셋 계산 — JIS offset() 과 같은 공식, 엘보 표만 ASME. */
    fun offsetAsme(npsIdx: Int, angleDeg: Double, longType: Boolean, inputIsOffset: Boolean, inputMm: Double): OffsetResult? {
        if (inputMm <= 0.0 || angleDeg < OFFSET_ANGLE_MIN || angleDeg > OFFSET_ANGLE_MAX) return null
        val h = elbowCenterToEndAsme(npsIdx, angleDeg, longType) ?: return null
        val rad = Math.toRadians(angleDeg)
        val offsetS: Double
        val diagD: Double
        if (inputIsOffset) {
            offsetS = inputMm
            diagD = inputMm / sin(rad)
        } else {
            diagD = inputMm
            offsetS = inputMm * sin(rad)
        }
        return OffsetResult(angleDeg, h, offsetS, diagD, 2.0 * h, diagD - 2.0 * h)
    }

    /** NPS 문자열("1-1/4", "1/2", "4") → 인치 값 (1.25, 0.5, 4.0) */
    fun npsInch(nps: String): Double? {
        val s = nps.trim().removeSuffix("\"")
        if (s.isEmpty()) return null
        return try {
            if (s.contains("-")) {
                val p = s.split("-")
                if (p.size != 2) return null
                p[0].toDouble() + (fracOrNum(p[1]) ?: return null)
            } else fracOrNum(s)
        } catch (_: NumberFormatException) {
            null
        }
    }

    // ============================================================ 표시용 숫자 포맷
    /** 소수 첫째 자리 반올림 고정 표시 (예: 424.3) */
    fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)

    /** 소수 둘째 자리 반올림 고정 표시 (예: 424.26) */
    fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)

    /** 소수 maxDecimals 자리 반올림 후 끝자리 0 제거 (예: 20, 1.5, 2.25) */
    fun fmtTrim(v: Double, maxDecimals: Int): String {
        val s = String.format(Locale.US, "%.${maxDecimals}f", v)
        return if (s.contains('.')) s.trimEnd('0').trimEnd('.') else s
    }

    /** 단위중량·중량 표시 (100↑ 정수, 10↑ 1자리, 1↑ 2자리, 그 미만 3자리) */
    fun fmtWeight(w: Double): String = when {
        w >= 100.0 -> String.format(Locale.US, "%.0f", w)
        w >= 10.0 -> String.format(Locale.US, "%.1f", w)
        w >= 1.0 -> String.format(Locale.US, "%.2f", w).trimEnd('0').trimEnd('.')
        else -> String.format(Locale.US, "%.3f", w)
    }
}
