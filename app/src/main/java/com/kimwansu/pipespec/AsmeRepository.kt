package com.kimwansu.pipespec

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * ASME/ANSI 규격 데이터 (assets/asme_data.json) — 1.0.4 신규.
 *  - ASME B36.10M (탄소강) / B36.19M (스테인리스) 배관 NPS 1/2 ~ 24
 *  - ASME B16.9 엘보 90° LR / 45° LR / 90° SR
 *  - ASME B16.5 Class 150 / 300 플랜지
 *  - ASME B18.2.2 중육각너트 맞변(AF)
 * 기존 pipespec_data.json(JIS/KS)은 수정하지 않고 그대로 둔다.
 */
object AsmeRepository {

    data class Wall(val tIn: Double, val tMm: Double, val wKgM: Double, val wLbFt: Double)
    data class Pipe(
        val nps: String, val odIn: Double, val odMm: Double,
        val cs: Map<String, Wall>, val ss: Map<String, Wall>
    )
    data class Elbow(
        val nps: String, val odIn: Double, val odMm: Double,
        val lr90In: Double, val lr90Mm: Double,
        val lr45In: Double, val lr45Mm: Double,
        val sr90In: Double?, val sr90Mm: Double?
    )
    data class Flange(
        val nps: String,
        val odIn: Double, val odMm: Double,
        val pcdIn: Double, val pcdMm: Double,
        val n: Int,
        val bolt: String, val boltIn: Double, val boltMm: Double,
        val holeIn: Double, val holeMm: Double,
        val tfIn: Double, val tfMm: Double
    )
    data class Wrench(val af: String, val afIn: Double, val afMm: Double)

    var loaded = false
        private set

    var npsList: List<String> = emptyList()
        private set
    var csSchedules: List<String> = emptyList()
        private set
    var ssSchedules: List<String> = emptyList()
        private set
    var pipes: List<Pipe> = emptyList()
        private set
    var elbows: List<Elbow> = emptyList()
        private set
    var flange150: List<Flange> = emptyList()
        private set
    var flange300: List<Flange> = emptyList()
        private set
    var wrench: Map<String, Wrench> = emptyMap()
        private set

    fun load(context: Context) {
        if (loaded) return
        val text = context.applicationContext.assets.open("asme_data.json").bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        npsList = strings(root.getJSONArray("nps"))
        csSchedules = strings(root.getJSONArray("csSchedules"))
        ssSchedules = strings(root.getJSONArray("ssSchedules"))
        pipes = root.getJSONArray("pipes").let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Pipe(
                    o.getString("nps"), o.getDouble("odIn"), o.getDouble("odMm"),
                    walls(o.getJSONObject("cs")), walls(o.getJSONObject("ss"))
                )
            }
        }
        elbows = root.getJSONArray("elbows").let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Elbow(
                    o.getString("nps"), o.getDouble("odIn"), o.getDouble("odMm"),
                    o.getDouble("lr90In"), o.getDouble("lr90Mm"),
                    o.getDouble("lr45In"), o.getDouble("lr45Mm"),
                    opt(o, "sr90In"), opt(o, "sr90Mm")
                )
            }
        }
        val fl = root.getJSONObject("flanges")
        flange150 = flanges(fl.getJSONArray("150"))
        flange300 = flanges(fl.getJSONArray("300"))
        val wr = root.getJSONObject("wrench")
        wrench = wr.keys().asSequence().associateWith { k ->
            val o = wr.getJSONObject(k)
            Wrench(o.getString("af"), o.getDouble("afIn"), o.getDouble("afMm"))
        }
        loaded = true
    }

    private fun strings(a: JSONArray): List<String> = (0 until a.length()).map { a.getString(it) }

    private fun walls(o: JSONObject): Map<String, Wall> =
        o.keys().asSequence().associateWith { k ->
            val w = o.getJSONObject(k)
            Wall(w.getDouble("tIn"), w.getDouble("tMm"), w.getDouble("wKgM"), w.getDouble("wLbFt"))
        }

    private fun flanges(a: JSONArray): List<Flange> = (0 until a.length()).map { i ->
        val o = a.getJSONObject(i)
        Flange(
            o.getString("nps"),
            o.getDouble("odIn"), o.getDouble("odMm"),
            o.getDouble("pcdIn"), o.getDouble("pcdMm"),
            o.getInt("n"),
            o.getString("bolt"), o.getDouble("boltIn"), o.getDouble("boltMm"),
            o.getDouble("holeIn"), o.getDouble("holeMm"),
            o.getDouble("tfIn"), o.getDouble("tfMm")
        )
    }

    private fun opt(o: JSONObject, key: String): Double? =
        if (o.has(key) && !o.isNull(key)) o.getDouble(key) else null

    fun pipe(idx: Int): Pipe? = pipes.getOrNull(idx)
    fun elbow(idx: Int): Elbow? = elbows.getOrNull(idx)
    fun nps(idx: Int): String = npsList.getOrNull(idx) ?: ""
    fun idxOf(nps: String): Int = npsList.indexOf(nps).let { if (it < 0) 0 else it }
    fun flange(cls: String, idx: Int): Flange? =
        (if (cls == "300") flange300 else flange150).getOrNull(idx)

    fun wallOf(p: Pipe, group: String, sch: String): Wall? =
        if (group == "SS") p.ss[sch] else p.cs[sch]

    fun odOfNps(nps: String): Double? = pipes.firstOrNull { it.nps == nps }?.odMm
}
