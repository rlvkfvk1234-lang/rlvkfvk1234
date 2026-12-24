package com.kimwansu.pipespec

import android.content.Context
import org.json.JSONObject
import kotlin.math.abs

/** 앱 assets/pipespec_data.json 을 한 번만 읽어 규격 데이터를 제공한다. (오프라인 전용) */
object PipeRepository {

    data class SizeInfo(val a: Int, val b: String, val od: Double)
    data class ElbowRow(
        val a: Int, val od: Double,
        val fL: Double?, val fS: Double?,
        val hL: Double?, val hS: Double?,
        val pL: Double?, val pS: Double?,
        val kL: Double?, val kS: Double?
    )
    data class TeeRow(val a: Int, val od: Double, val c: Double)
    data class TeeRedRow(val main: Int, val branch: Int, val d1: Double, val d2: Double, val c: Double, val m: Double)
    data class ReducerRow(val big: Int, val small: Int, val d1: Double, val d2: Double, val h: Double)
    data class CapRow(val a: Int, val od: Double, val e: Double, val e1: Double?, val limit: Double?)
    data class FlangeRow(val a: Int, val odPipe: Double, val d: Double, val c: Double, val n: Int, val h: Double, val t: Double, val bolt: String)
    data class PvcPipeRow(val a: Int, val d: Double, val t: Double, val grade: String)
    data class PvcFitRow(
        val a: Int, val d: Double, val t: Double,
        val h90: Double, val h45: Double?, val hTee: Double,
        val socketL: Double, val socketDepth: Double, val socketBore: Double, val gap: Double, val pipeOd: Double
    )
    data class SwRow(
        val a: Int, val od: Double, val s: Double, val bore: Double, val depth: Double,
        val g90: Double, val h45: Double, val l90: Double, val l45: Double, val o90: Double,
        val couplingL: Double, val couplingE: Double, val couplingO: Double
    )
    data class UboltRow(val a: Int, val thread: String, val r: Double, val h: Double, val e: Double)

    var loaded = false
        private set

    lateinit var steelSizes: List<SizeInfo>
    lateinit var pvcSizes: List<Int>
    lateinit var spp: Map<Int, Double>
    lateinit var sgp: Map<Int, Double>
    lateinit var stpg: Map<String, Map<Int, Double>>
    lateinit var sts: Map<String, Map<Int, Double>>
    lateinit var elbows: Map<Int, ElbowRow>
    lateinit var teesEqual: Map<Int, TeeRow>
    lateinit var teesReducing: List<TeeRedRow>
    lateinit var reducers: List<ReducerRow>
    lateinit var caps: Map<Int, CapRow>
    lateinit var flanges: Map<String, Map<Int, FlangeRow>>
    lateinit var vpD: Map<Int, Double>
    lateinit var vpPn: Map<String, Map<Int, Double>>
    lateinit var vg1: Map<Int, PvcPipeRow>
    lateinit var vg2: Map<Int, PvcPipeRow>
    lateinit var vu: Map<Int, PvcPipeRow>
    lateinit var pvcFit: Map<Int, PvcFitRow>
    lateinit var sw: Map<Int, SwRow>
    lateinit var ubolts: Map<Int, UboltRow>

    fun load(context: Context) {
        if (loaded) return
        val text = context.applicationContext.assets.open("pipespec_data.json").bufferedReader().use { it.readText() }
        val root = JSONObject(text)

        val sa = root.getJSONArray("steelSizes")
        steelSizes = (0 until sa.length()).map {
            val o = sa.getJSONObject(it)
            SizeInfo(o.getInt("a"), o.getString("b"), o.getDouble("od"))
        }
        val pa = root.getJSONArray("pvcSizes")
        pvcSizes = (0 until pa.length()).map { pa.getInt(it) }

        val pipes = root.getJSONObject("pipes")
        spp = doubleMap(pipes.getJSONObject("spp"))
        sgp = doubleMap(pipes.getJSONObject("sgp"))
        stpg = mapOfSchedules(pipes.getJSONObject("stpg"))
        sts = mapOfSchedules(pipes.getJSONObject("sts"))

        elbows = root.getJSONArray("elbows").let { arr ->
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                ElbowRow(
                    o.getInt("a"), o.getDouble("od"),
                    opt(o, "fL"), opt(o, "fS"), opt(o, "hL"), opt(o, "hS"),
                    opt(o, "pL"), opt(o, "pS"), opt(o, "kL"), opt(o, "kS")
                )
            }.associateBy { it.a }
        }
        teesEqual = root.getJSONArray("teesEqual").let { arr ->
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                TeeRow(o.getInt("a"), o.getDouble("od"), o.getDouble("c"))
            }.associateBy { it.a }
        }
        teesReducing = root.getJSONArray("teesReducing").let { arr ->
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                TeeRedRow(o.getInt("main"), o.getInt("branch"), o.getDouble("d1"), o.getDouble("d2"), o.getDouble("c"), o.getDouble("m"))
            }
        }
        reducers = root.getJSONArray("reducers").let { arr ->
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                ReducerRow(o.getInt("big"), o.getInt("small"), o.getDouble("d1"), o.getDouble("d2"), o.getDouble("h"))
            }
        }
        caps = root.getJSONArray("caps").let { arr ->
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                CapRow(o.getInt("a"), o.getDouble("od"), o.getDouble("e"), opt(o, "e1"), opt(o, "limit"))
            }.associateBy { it.a }
        }
        val fl = root.getJSONObject("flanges")
        flanges = fl.keys().asSequence().associateWith { k ->
            val arr = fl.getJSONArray(k)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                FlangeRow(o.getInt("a"), o.getDouble("odPipe"), o.getDouble("d"), o.getDouble("c"),
                    o.getInt("n"), o.getDouble("h"), o.getDouble("t"), o.getString("bolt"))
            }.associateBy { it.a }
        }

        val pvc = root.getJSONObject("pvc")
        vpD = doubleMap(pvc.getJSONObject("VP").getJSONObject("D"))
        vpPn = mapOfSchedules(pvc.getJSONObject("VP").getJSONObject("PN"))
        vg1 = pvcPipeMap(pvc.getJSONObject("VG1"), "KS M 3404 VG1")
        vg2 = pvcPipeMap(pvc.getJSONObject("VG2"), "KS M 3404 VG2")
        vu = pvcPipeMap(pvc.getJSONObject("VU"), "JIS K 6741 VU")
        pvcFit = pvc.getJSONArray("fittings").let { arr ->
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                PvcFitRow(
                    o.getInt("a"), o.getDouble("d"), o.getDouble("t"),
                    o.getDouble("h90"), opt(o, "h45"), o.getDouble("hTee"),
                    o.getDouble("socketL"), o.getDouble("socketDepth"), o.getDouble("socketBore"),
                    o.getDouble("gap"), o.getDouble("pipeOd")
                )
            }.associateBy { it.a }
        }
        sw = root.getJSONArray("sw").let { arr ->
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                SwRow(
                    o.getInt("a"), o.getDouble("od"), o.getDouble("s"), o.getDouble("d"), o.getDouble("depth"),
                    o.getDouble("g90"), o.getDouble("h45"), o.getDouble("l90"), o.getDouble("l45"), o.getDouble("o90"),
                    o.getDouble("couplingL"), o.getDouble("couplingE"), o.getDouble("couplingO")
                )
            }.associateBy { it.a }
        }
        ubolts = root.getJSONArray("ubolts").let { arr ->
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                UboltRow(o.getInt("a"), o.getString("thread"), o.getDouble("r"), o.getDouble("h"), o.getDouble("e"))
            }.associateBy { it.a }
        }
        loaded = true
    }

    private fun opt(o: JSONObject, key: String): Double? =
        if (o.has(key) && !o.isNull(key)) o.getDouble(key) else null

    private fun doubleMap(o: JSONObject): Map<Int, Double> =
        o.keys().asSequence().associate { k -> k.toInt() to o.getDouble(k) }

    private fun mapOfSchedules(o: JSONObject): Map<String, Map<Int, Double>> =
        o.keys().asSequence().associateWith { k -> doubleMap(o.getJSONObject(k)) }

    private fun pvcPipeMap(o: JSONObject, grade: String): Map<Int, PvcPipeRow> =
        o.keys().asSequence().associate { k ->
            val x = o.getJSONObject(k)
            k.toInt() to PvcPipeRow(k.toInt(), x.getDouble("d"), x.getDouble("t"), grade)
        }

    fun steelB(a: Int): String = steelSizes.firstOrNull { it.a == a }?.b ?: ""
    fun steelOd(a: Int): Double = steelSizes.firstOrNull { it.a == a }?.od ?: 0.0
    fun nearestSize(sizes: List<Int>, target: Int): Int {
        if (sizes.isEmpty()) return target
        if (sizes.contains(target)) return target
        return sizes.minByOrNull { abs(it - target) } ?: sizes.first()
    }
}
