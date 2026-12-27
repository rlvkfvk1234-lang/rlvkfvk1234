package com.kimwansu.pipespec

import android.content.SharedPreferences
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.kimwansu.pipespec.BlueprintView.Diagram
import com.kimwansu.pipespec.BlueprintView.DiagramMode
import com.kimwansu.pipespec.BlueprintView.Companion.fmt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private companion object {
        const val TAB_PIPE = 0
        const val TAB_ELBOW = 1
        const val TAB_FITTING = 2
        const val TAB_FLANGE = 3
        const val PREFS = "pipespec_prefs"
        const val KEY_FAVS = "favs"
    }

    // ---- Views
    private lateinit var root: LinearLayout
    private lateinit var tabPipe: TextView
    private lateinit var tabElbow: TextView
    private lateinit var tabFitting: TextView
    private lateinit var tabFlange: TextView
    private lateinit var scroll: ScrollView
    private lateinit var groupScroll: HorizontalScrollView
    private lateinit var groupChips: LinearLayout
    private lateinit var optionScroll: HorizontalScrollView
    private lateinit var optionChips: LinearLayout
    private lateinit var branchScroll: HorizontalScrollView
    private lateinit var branchChips: LinearLayout
    private lateinit var btnPrev: TextView
    private lateinit var btnNext: TextView
    private lateinit var sizeLabel: TextView
    private lateinit var sizeSub: TextView
    private lateinit var sizeSearch: EditText
    private lateinit var sizeScroll: HorizontalScrollView
    private lateinit var sizeChips: LinearLayout
    private lateinit var favScroll: HorizontalScrollView
    private lateinit var favChips: LinearLayout
    private lateinit var drawTitle: TextView
    private lateinit var btnFav: TextView
    private lateinit var blueprint: BlueprintView
    private lateinit var infoRows: LinearLayout
    private lateinit var btnUbolt: TextView
    private lateinit var uboltCard: LinearLayout
    private lateinit var uboltRows: LinearLayout
    private lateinit var infoSource: TextView
    private lateinit var adContainer: LinearLayout
    private lateinit var adFrame: FrameLayout
    // 1.0.3: 상단 모드 전환 (규격 조회 ↔ 현장 계산기)
    private lateinit var tabBar: LinearLayout
    private lateinit var modeLookup: TextView
    private lateinit var modeCalc: TextView
    private lateinit var calcScroll: ScrollView
    private lateinit var calcContent: LinearLayout
    private lateinit var calcPanel: CalcPanel

    private lateinit var prefs: SharedPreferences

    // ---- State
    private var tab = TAB_PIPE
    private var pipeGroup = "SPPG"          // SPPG | STPG | STS | PVC
    private var sppStd = "KS D 3507"        // KS D 3507 | JIS G 3452
    private var stpgSch = "Sch 40"
    private var stsSch = "Sch 40"
    private var pvcType = "VP"              // VP | VG1 | VG2 | VU
    private var pvcPn = "PN 16"
    private var elbowFamily = "BW"          // BW | PVC | SW
    private var elbowAngle = "90"           // 45 | 90 | 180
    private var elbowType = "롱"            // 롱 | 숏
    private var fitFamily = "BW"            // BW | PVC | SW
    private var fitType = "티"              // 티 | 레듀샤 | 캡
    private var fitSub = "동경"             // 동경 | 이경 | 동심 | 편심
    private var branchSize = 0
    private var smallSize = 0
    private var flangeK = "10K"             // 5K | 10K | 20K
    private var size = 100
    private var sizeQuery = ""
    private var uboltVisible = false

    private val dp: Float get() = resources.displayMetrics.density

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)
        PipeRepository.load(this)
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE)

        bindViews()
        setupInsets()
        setupTabs()
        setupNav()
        setupSearch()
        setupFavoritesButton()
        setupUboltButton()
        calcPanel = CalcPanel(this, calcContent)
        setupModeBar()
        loadBannerAd()
        refresh()
    }

    private fun bindViews() {
        root = findViewById(R.id.root)
        tabPipe = findViewById(R.id.tabPipe)
        tabElbow = findViewById(R.id.tabElbow)
        tabFitting = findViewById(R.id.tabFitting)
        tabFlange = findViewById(R.id.tabFlange)
        scroll = findViewById(R.id.scroll)
        groupScroll = findViewById(R.id.groupScroll)
        groupChips = findViewById(R.id.groupChips)
        optionScroll = findViewById(R.id.optionScroll)
        optionChips = findViewById(R.id.optionChips)
        branchScroll = findViewById(R.id.branchScroll)
        branchChips = findViewById(R.id.branchChips)
        btnPrev = findViewById(R.id.btnPrev)
        btnNext = findViewById(R.id.btnNext)
        sizeLabel = findViewById(R.id.sizeLabel)
        sizeSub = findViewById(R.id.sizeSub)
        sizeSearch = findViewById(R.id.sizeSearch)
        sizeScroll = findViewById(R.id.sizeScroll)
        sizeChips = findViewById(R.id.sizeChips)
        favScroll = findViewById(R.id.favScroll)
        favChips = findViewById(R.id.favChips)
        drawTitle = findViewById(R.id.drawTitle)
        btnFav = findViewById(R.id.btnFav)
        blueprint = findViewById(R.id.blueprint)
        infoRows = findViewById(R.id.infoRows)
        btnUbolt = findViewById(R.id.btnUbolt)
        uboltCard = findViewById(R.id.uboltCard)
        uboltRows = findViewById(R.id.uboltRows)
        infoSource = findViewById(R.id.infoSource)
        adContainer = findViewById(R.id.adContainer)
        adFrame = findViewById(R.id.adFrame)
        tabBar = findViewById(R.id.tabBar)
        modeLookup = findViewById(R.id.modeLookup)
        modeCalc = findViewById(R.id.modeCalc)
        calcScroll = findViewById(R.id.calcScroll)
        calcContent = findViewById(R.id.calcContent)
    }

    // ================================================================ 모드 전환 (규격 조회 / 현장 계산기)
    private fun setupModeBar() {
        modeLookup.setOnClickListener { switchMode(false) }
        modeCalc.setOnClickListener { switchMode(true) }
        switchMode(false)
    }

    private fun switchMode(calc: Boolean) {
        modeLookup.isSelected = !calc
        modeCalc.isSelected = calc
        if (calc) {
            tabBar.visibility = View.GONE
            scroll.visibility = View.GONE
            calcScroll.visibility = View.VISIBLE
            calcScroll.scrollTo(0, 0)
        } else {
            tabBar.visibility = View.VISIBLE
            scroll.visibility = View.VISIBLE
            calcScroll.visibility = View.GONE
        }
    }

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true
    }

    // ================================================================ 광고
    private fun loadBannerAd() {
        try {
            MobileAds.initialize(this) {}
        } catch (_: Throwable) {
            // 오프라인/초기화 실패해도 규격 조회는 정상 동작해야 한다.
        }
        val adWidthDp = resources.configuration.screenWidthDp
        val adSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(this, adWidthDp) ?: AdSize.BANNER
        val adView = AdView(this)
        adView.setAdSize(adSize)
        adView.adUnitId = getString(R.string.admob_banner_id)
        adFrame.removeAllViews()
        adFrame.addView(adView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        adView.adListener = object : AdListener() {
            override fun onAdLoaded() {
                // 광고가 로드되면 별도 안내가 필요 없다.
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                showAdMessage(getString(R.string.ad_failed))
            }
        }
        try {
            adView.loadAd(AdRequest.Builder().build())
        } catch (_: Throwable) {
            showAdMessage(getString(R.string.ad_failed))
        }
    }

    private fun showAdMessage(msg: String) {
        adFrame.removeAllViews()
        val tv = TextView(this).apply {
            text = msg
            textSize = 11f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_secondary))
            gravity = Gravity.CENTER
            setPadding((6 * dp).toInt(), (6 * dp).toInt(), (6 * dp).toInt(), (6 * dp).toInt())
        }
        adFrame.addView(tv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
    }

    // ================================================================ 탭
    private fun setupTabs() {
        val tabs = listOf(tabPipe to TAB_PIPE, tabElbow to TAB_ELBOW, tabFitting to TAB_FITTING, tabFlange to TAB_FLANGE)
        for ((v, t) in tabs) {
            v.setOnClickListener {
                if (tab == t) return@setOnClickListener
                tab = t
                if (t == TAB_FITTING) {
                    fitSub = if (fitType == "레듀샤") "동심" else if (fitType == "티") "동경" else fitSub
                }
                sizeQuery = ""
                sizeSearch.setText("")
                refresh()
                scroll.scrollTo(0, 0)
            }
        }
    }

    private fun setupNav() {
        btnPrev.setOnClickListener { stepSize(-1) }
        btnNext.setOnClickListener { stepSize(+1) }
    }

    private fun stepSize(dir: Int) {
        val sizes = filteredSizesForChips(currentSizes())
        if (sizes.isEmpty()) return
        val idx = sizes.indexOf(size).let { if (it < 0) 0 else it }
        val next = (idx + dir).coerceIn(0, sizes.size - 1)
        if (sizes[next] != size) {
            size = sizes[next]
            refresh()
        }
    }

    private fun setupSearch() {
        sizeSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                sizeQuery = s?.toString()?.trim() ?: ""
                rebuildSizeChips(currentSizes())
            }
        })
        sizeSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                val list = filteredSizesForChips(currentSizes())
                if (list.isNotEmpty()) {
                    size = list.first()
                    sizeQuery = ""
                    sizeSearch.setText("")
                    refresh()
                }
                true
            } else false
        }
    }

    private fun setupFavoritesButton() {
        btnFav.setOnClickListener {
            val key = stateKey()
            val label = stateLabel()
            val entry = label + "\u0001" + key
            val cur = prefs.getStringSet(KEY_FAVS, emptySet())?.toMutableSet() ?: mutableSetOf()
            val existing = cur.firstOrNull { it.endsWith("\u0001$key") }
            if (existing != null) {
                cur.remove(existing)
            } else {
                cur.add(entry)
            }
            prefs.edit().putStringSet(KEY_FAVS, cur).apply()
            refreshFavorites()
            updateFavStar()
        }
    }

    private fun setupUboltButton() {
        btnUbolt.setOnClickListener {
            uboltVisible = !uboltVisible
            updateUboltPanel()
        }
    }

    // ================================================================ 크기 / 옵션 목록
    private fun steelSizes(): List<Int> = PipeRepository.steelSizes.map { it.a }
    private fun pvcFittingSizes(): List<Int> = listOf(13, 16, 20, 25, 30, 40, 50, 65, 75, 100, 125, 150)
    private fun swSizes(): List<Int> = PipeRepository.sw.keys.sorted()

    private fun pipeAvailableSizes(): List<Int> = when (pipeGroup) {
        "SPPG" -> if (sppStd == "KS D 3507") PipeRepository.spp.keys.sorted() else PipeRepository.sgp.keys.sorted()
        "STPG" -> PipeRepository.stpg[stpgSch]?.keys?.sorted() ?: emptyList()
        "STS" -> PipeRepository.sts[stsSch]?.keys?.sorted() ?: emptyList()
        else -> when (pvcType) {
            "VP" -> PipeRepository.vpPn[pvcPn]?.keys?.sorted() ?: emptyList()
            "VG1" -> PipeRepository.vg1.keys.sorted()
            "VG2" -> PipeRepository.vg2.keys.sorted()
            else -> PipeRepository.vu.keys.sorted()
        }
    }

    private fun currentSizes(): List<Int> = when (tab) {
        TAB_PIPE -> pipeAvailableSizes()
        TAB_ELBOW -> when (elbowFamily) {
            "BW" -> steelSizes()
            "PVC" -> pvcFittingSizes()
            else -> swSizes()
        }
        TAB_FITTING -> when (fitFamily) {
            "BW" -> steelSizes()
            "PVC" -> pvcFittingSizes()
            else -> swSizes()
        }
        else -> steelSizes()
    }

    private fun isPvcContext(): Boolean {
        return when (tab) {
            TAB_PIPE -> pipeGroup == "PVC"
            TAB_ELBOW -> elbowFamily == "PVC"
            TAB_FITTING -> fitFamily == "PVC"
            else -> false
        }
    }

    private fun filteredSizesForChips(all: List<Int>): List<Int> {
        val q = sizeQuery.trim().lowercase(Locale.US).replace(" ", "")
        if (q.isEmpty()) return all
        return all.filter { a ->
            val b = PipeRepository.steelB(a).lowercase(Locale.US).replace(" ", "")
            a.toString().contains(q) || (b.isNotEmpty() && b.contains(q)) ||
                (q == "${a}a") || (q == "${a}mm") || (q == "${a}파이")
        }
    }

    private fun ensureValidState() {
        // 이경티 / 레듀샤 가지·작은쪽 유효성
        if (tab == TAB_FITTING && fitFamily == "BW") {
            if (fitType == "티" && fitSub == "이경") {
                val list = branchesFor(size)
                if (list.isNotEmpty() && !list.contains(branchSize)) branchSize = list.first()
            } else if (fitType == "레듀샤") {
                val list = smallsFor(size)
                if (list.isNotEmpty() && !list.contains(smallSize)) smallSize = list.first()
            }
        }
        val available = currentSizes()
        if (available.isNotEmpty() && !available.contains(size)) {
            size = PipeRepository.nearestSize(available, size)
        }
    }

    private fun branchesFor(main: Int): List<Int> =
        PipeRepository.teesReducing.filter { it.main == main }.map { it.branch }.sortedDescending()

    private fun smallsFor(big: Int): List<Int> =
        PipeRepository.reducers.filter { it.big == big }.map { it.small }.sortedDescending()

    // ================================================================ 칩 생성
    private fun makeChip(text: String, selected: Boolean, onClick: () -> Unit): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 15f
        tv.typeface = Typeface.DEFAULT_BOLD
        tv.gravity = Gravity.CENTER
        tv.isSelected = selected
        tv.setTextColor(ContextCompat.getColorStateList(this, R.color.sel_chip_text))
        tv.setBackgroundResource(R.drawable.bg_chip)
        tv.setPadding((14 * dp).toInt(), 0, (14 * dp).toInt(), 0)
        tv.includeFontPadding = false
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, (40 * dp).toInt())
        lp.marginEnd = (6 * dp).toInt()
        tv.layoutParams = lp
        tv.setOnClickListener { onClick() }
        return tv
    }

    private fun fillChips(container: LinearLayout, items: List<Pair<String, Boolean>>, onClick: (Int) -> Unit) {
        container.removeAllViews()
        items.forEachIndexed { index, (label, selected) ->
            container.addView(makeChip(label, selected) { onClick(index) })
        }
    }

    private fun rebuildGroupChips() {
        val items: List<Pair<String, Boolean>> = when (tab) {
            TAB_PIPE -> listOf(
                "SPP(SGP)" to (pipeGroup == "SPPG"),
                "STPG" to (pipeGroup == "STPG"),
                "STS(스테인리스)" to (pipeGroup == "STS"),
                "PVC" to (pipeGroup == "PVC")
            )
            TAB_ELBOW, TAB_FITTING -> {
                val fam = if (tab == TAB_ELBOW) elbowFamily else fitFamily
                listOf("강관·STS 맞대기" to (fam == "BW"), "PVC TS" to (fam == "PVC"), "STS 소켓(SW)" to (fam == "SW"))
            }
            else -> emptyList()
        }
        if (items.isEmpty()) {
            groupScroll.visibility = View.GONE
            groupChips.removeAllViews()
            return
        }
        groupScroll.visibility = View.VISIBLE
        fillChips(groupChips, items) { idx ->
            if (tab == TAB_PIPE) {
                val g = listOf("SPPG", "STPG", "STS", "PVC")[idx]
                if (pipeGroup != g) {
                    pipeGroup = g
                    uboltVisible = false
                    refresh()
                }
            } else if (tab == TAB_ELBOW) {
                val fam = listOf("BW", "PVC", "SW")[idx]
                if (elbowFamily != fam) {
                    elbowFamily = fam
                    elbowAngle = if (fam == "BW" && elbowAngle == "180") "180" else if (elbowAngle == "180") "90" else elbowAngle
                    if (fam != "BW") elbowType = "롱"
                    refresh()
                }
            } else {
                val fam = listOf("BW", "PVC", "SW")[idx]
                if (fitFamily != fam) {
                    fitFamily = fam
                    if (fam == "PVC") { fitType = "티"; fitSub = "동경" }
                    if (fam == "SW") { fitType = "티"; fitSub = "동경" }
                    if (fam == "BW" && fitType == "티") fitSub = if (fitSub == "이경") "이경" else "동경"
                    refresh()
                }
            }
        }
    }

    private fun rebuildOptionChips() {
        var items: List<Pair<String, Boolean>> = emptyList()
        var onClick: (Int) -> Unit = {}
        when (tab) {
            TAB_PIPE -> when (pipeGroup) {
                "SPPG" -> {
                    val opts = listOf("KS D 3507", "JIS G 3452")
                    items = opts.map { it to (sppStd == it) }
                    onClick = { idx ->
                        val v = opts[idx]
                        if (sppStd != v) { sppStd = v; refresh() }
                    }
                }
                "STPG" -> {
                    val opts = listOf("Sch 10", "Sch 20", "Sch 40", "Sch 80")
                    items = opts.map { it to (stpgSch == it) }
                    onClick = { idx ->
                        val v = opts[idx]
                        if (stpgSch != v) { stpgSch = v; refresh() }
                    }
                }
                "STS" -> {
                    val opts = listOf("Sch 5S", "Sch 10S", "Sch 20S", "Sch 40", "Sch 80")
                    items = opts.map { it to (stsSch == it) }
                    onClick = { idx ->
                        val v = opts[idx]
                        if (stsSch != v) { stsSch = v; refresh() }
                    }
                }
                "PVC" -> {
                    val opts = listOf("VP", "VG1", "VG2", "VU")
                    items = opts.map { it to (pvcType == it) }
                    onClick = { idx ->
                        val v = opts[idx]
                        if (pvcType != v) {
                            pvcType = v
                            if (v == "VP" && PipeRepository.vpPn[pvcPn]?.containsKey(size) != true) pvcPn = "PN 16"
                            refresh()
                        }
                    }
                }
            }
            TAB_ELBOW -> when (elbowFamily) {
                "BW" -> {
                    val opts = listOf("45°", "90°", "180°")
                    items = opts.map { it to (elbowAngle == it.replace("°", "")) }
                    onClick = { idx ->
                        val v = opts[idx].replace("°", "")
                        if (elbowAngle != v) { elbowAngle = v; refresh() }
                    }
                }
                "PVC" -> {
                    val opts = listOf("90°", "45°")
                    items = opts.map { it to (elbowAngle == it.replace("°", "")) }
                    onClick = { idx ->
                        val v = opts[idx].replace("°", "")
                        if (elbowAngle != v) { elbowAngle = v; refresh() }
                    }
                }
                else -> {
                    val opts = listOf("90°", "45°")
                    items = opts.map { it to (elbowAngle == it.replace("°", "")) }
                    onClick = { idx ->
                        val v = opts[idx].replace("°", "")
                        if (elbowAngle != v) { elbowAngle = v; refresh() }
                    }
                }
            }
            TAB_FITTING -> when (fitFamily) {
                "BW" -> {
                    val opts = listOf("티", "레듀샤", "캡")
                    items = opts.map { it to (fitType == it) }
                    onClick = { idx ->
                        val v = opts[idx]
                        if (fitType != v) {
                            fitType = v
                            fitSub = if (v == "레듀샤") "동심" else "동경"
                            refresh()
                        }
                    }
                }
                "PVC" -> {
                    val opts = listOf("티", "소켓")
                    items = opts.map { it to (fitType == it) }
                    onClick = { idx ->
                        val v = opts[idx]
                        if (fitType != v) { fitType = v; refresh() }
                    }
                }
                else -> {
                    val opts = listOf("티", "소켓")
                    items = opts.map { it to (fitType == it) }
                    onClick = { idx ->
                        val v = opts[idx]
                        if (fitType != v) { fitType = v; refresh() }
                    }
                }
            }
            TAB_FLANGE -> {
                val opts = listOf("5K", "10K", "20K")
                items = opts.map { it to (flangeK == it) }
                onClick = { idx ->
                    val v = opts[idx]
                    if (flangeK != v) { flangeK = v; refresh() }
                }
            }
        }
        // 2단 옵션 (롱/숏, 동경/이경, 동심/편심)
        if (tab == TAB_ELBOW && elbowFamily == "BW") {
            val opts = listOf("롱(Long)", "숏(Short)")
            items = items + opts.map { it to (elbowType == (if (it.startsWith("롱")) "롱" else "숏")) }
            val base = onClick
            onClick = { idx ->
                if (idx < 3) base(idx) else {
                    val v = if (idx == 3) "롱" else "숏"
                    if (elbowType != v) { elbowType = v; refresh() }
                }
            }
        }
        if (tab == TAB_FITTING && fitFamily == "BW" && (fitType == "티" || fitType == "레듀샤")) {
            val opts = if (fitType == "티") listOf("동경(Equal)", "이경(Reducing)") else listOf("동심(Concentric)", "편심(Eccentric)")
            val baseLen = items.size
            items = items + opts.mapIndexed { i, s ->
                val sel = if (fitType == "티") (fitSub == (if (i == 0) "동경" else "이경")) else (fitSub == (if (i == 0) "동심" else "편심"))
                s to sel
            }
            val base = onClick
            onClick = { idx ->
                if (idx < baseLen) base(idx) else {
                    val v = if (fitType == "티") { if (idx == baseLen) "동경" else "이경" } else { if (idx == baseLen) "동심" else "편심" }
                    if (fitSub != v) { fitSub = v; refresh() }
                }
            }
        }
        if (items.isEmpty()) {
            optionScroll.visibility = View.GONE
            optionChips.removeAllViews()
        } else {
            optionScroll.visibility = View.VISIBLE
            fillChips(optionChips, items, onClick)
        }
    }

    private fun rebuildBranchChips() {
        var show = false
        var items: List<Pair<String, Boolean>> = emptyList()
        var onClick: (Int) -> Unit = {}
        if (tab == TAB_FITTING && fitFamily == "BW") {
            if (fitType == "티" && fitSub == "이경") {
                val list = branchesFor(size)
                if (list.isNotEmpty()) {
                    show = true
                    items = list.map { "${size}×${it}A" to (branchSize == it) }
                    onClick = { idx ->
                        val v = list[idx]
                        if (branchSize != v) { branchSize = v; refresh() }
                    }
                }
            } else if (fitType == "레듀샤") {
                val list = smallsFor(size)
                if (list.isNotEmpty()) {
                    show = true
                    items = list.map { "${size}×${it}A" to (smallSize == it) }
                    onClick = { idx ->
                        val v = list[idx]
                        if (smallSize != v) { smallSize = v; refresh() }
                    }
                }
            }
        }
        if (show) {
            branchScroll.visibility = View.VISIBLE
            fillChips(branchChips, items, onClick)
        } else {
            branchScroll.visibility = View.GONE
            branchChips.removeAllViews()
        }
    }

    private fun rebuildSizeChips(available: List<Int>) {
        val list = filteredSizesForChips(available)
        sizeChips.removeAllViews()
        val pvc = isPvcContext()
        list.forEach { a ->
            val label = if (pvc) "$a" else "$a"
            val chip = makeChip(label, a == size) {
                if (size != a) {
                    size = a
                    refresh()
                }
            }
            sizeChips.addView(chip)
        }
        if (list.contains(size)) {
            // 선택된 칩이 보이도록 스크롤
            sizeScroll.post {
                val idx = list.indexOf(size)
                val child = sizeChips.getChildAt(idx)
                if (child != null) sizeScroll.smoothScrollTo(child.left - (80 * dp).toInt(), 0)
            }
        }
    }

    private fun refreshFavorites() {
        val set = prefs.getStringSet(KEY_FAVS, emptySet()) ?: emptySet()
        val entries = set.toList().sorted()
        if (entries.isEmpty()) {
            favScroll.visibility = View.GONE
            favChips.removeAllViews()
            return
        }
        favScroll.visibility = View.VISIBLE
        favChips.removeAllViews()
        for (entry in entries) {
            val parts = entry.split("\u0001")
            if (parts.size != 2) continue
            val label = parts[0]
            val key = parts[1]
            val tv = makeChip("★ $label", false) {
                applyStateKey(key)
                uboltVisible = false
                sizeQuery = ""
                sizeSearch.setText("")
                refresh()
                scroll.scrollTo(0, 0)
            }
            favChips.addView(tv)
        }
    }

    private fun updateFavStar() {
        val cur = prefs.getStringSet(KEY_FAVS, emptySet()) ?: emptySet()
        val key = stateKey()
        val exists = cur.any { it.endsWith("\u0001$key") }
        btnFav.text = getString(if (exists) R.string.fav_added else R.string.fav_add)
        btnFav.contentDescription = getString(if (exists) R.string.fav_remove_desc else R.string.fav_add_desc)
    }

    // ================================================================ 상태 문자열 (즐겨찾기)
    private fun stateKey(): String = listOf(
        tab, pipeGroup, sppStd, stpgSch, stsSch, pvcType, pvcPn,
        elbowFamily, elbowAngle, elbowType,
        fitFamily, fitType, fitSub, branchSize, smallSize, flangeK, size
    ).joinToString("|")

    private fun applyStateKey(key: String) {
        val p = key.split("|")
        if (p.size != 17) return
        try {
            tab = p[0].toInt(); pipeGroup = p[1]; sppStd = p[2]; stpgSch = p[3]; stsSch = p[4]
            pvcType = p[5]; pvcPn = p[6]; elbowFamily = p[7]; elbowAngle = p[8]; elbowType = p[9]
            fitFamily = p[10]; fitType = p[11]; fitSub = p[12]; branchSize = p[13].toInt()
            smallSize = p[14].toInt(); flangeK = p[15]; size = p[16].toInt()
        } catch (_: NumberFormatException) {
            // 무시
        }
    }

    private fun stateLabel(): String {
        val sz = if (isPvcContext()) "${size}mm" else "${size}A"
        return when (tab) {
            TAB_PIPE -> when (pipeGroup) {
                "SPPG" -> "강관 ${if (sppStd == "KS D 3507") "SPP" else "SGP"} $sz"
                "STPG" -> "강관 STPG $sz $stpgSch"
                "STS" -> "강관 STS $sz $stsSch"
                else -> "PVC ${if (pvcType == "VP") "$pvcPn " else "$pvcType "}$sz"
            }
            TAB_ELBOW -> when (elbowFamily) {
                "BW" -> "엘보 $sz ${elbowAngle}° ${elbowType}"
                "PVC" -> "PVC 엘보 ${sz} ${elbowAngle}°"
                else -> "STS 소켓 엘보 $sz ${elbowAngle}°"
            }
            TAB_FITTING -> when (fitFamily) {
                "BW" -> when (fitType) {
                    "티" -> if (fitSub == "이경") "이경티 ${size}×${branchSize}A" else "동경티 $sz"
                    "레듀샤" -> "${fitSub}레듀샤 ${size}×${smallSize}A"
                    else -> "캡 $sz"
                }
                "PVC" -> "PVC $fitType ${size}mm"
                else -> "STS 소켓 $fitType $sz"
            }
            else -> "플랜지 ${flangeK} ${size}A"
        }
    }

    // ================================================================ 화면 갱신
    private fun refresh() {
        tabPipe.isSelected = tab == TAB_PIPE
        tabElbow.isSelected = tab == TAB_ELBOW
        tabFitting.isSelected = tab == TAB_FITTING
        tabFlange.isSelected = tab == TAB_FLANGE

        ensureValidState()
        rebuildGroupChips()
        rebuildOptionChips()
        rebuildBranchChips()

        val available = currentSizes()
        rebuildSizeChips(available)
        refreshFavorites()

        val pvc = isPvcContext()
        if (pvc) {
            sizeLabel.text = "${size} mm"
        } else {
            sizeLabel.text = "${size}A · ${PipeRepository.steelB(size)}"
        }

        val model = buildModel()
        sizeSub.text = model.subtitle
        drawTitle.text = model.title
        blueprint.setDiagram(model.diagram)
        infoSource.text = model.source
        fillInfoRows(model.rows)
        updateUboltPanel()
        updateFavStar()
    }

    private fun fillInfoRows(rows: List<Pair<String, String>>) {
        infoRows.removeAllViews()
        val labelColor = ContextCompat.getColor(this, R.color.text_secondary)
        val valueColor = ContextCompat.getColor(this, R.color.navy)
        rows.forEachIndexed { i, (label, value) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding((4 * dp).toInt(), (7 * dp).toInt(), (4 * dp).toInt(), (7 * dp).toInt())
            }
            val lv = TextView(this).apply {
                text = label
                textSize = 14f
                setTextColor(labelColor)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val rv = TextView(this).apply {
                text = value
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(valueColor)
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            row.addView(lv)
            row.addView(rv)
            infoRows.addView(row)
            if (i < rows.size - 1) {
                val div = View(this)
                div.setBackgroundColor(ContextCompat.getColor(this, R.color.line))
                infoRows.addView(div, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1))
            }
        }
    }

    private fun updateUboltPanel() {
        val showButton = tab == TAB_PIPE && pipeGroup != "PVC" && size <= 100 && PipeRepository.ubolts.containsKey(size)
        if (!showButton) {
            btnUbolt.visibility = View.GONE
            uboltCard.visibility = View.GONE
            return
        }
        btnUbolt.visibility = View.VISIBLE
        btnUbolt.isSelected = uboltVisible
        btnUbolt.text = getString(if (uboltVisible) R.string.ubolt_hide else R.string.ubolt_show)
        if (!uboltVisible) {
            uboltCard.visibility = View.GONE
            return
        }
        val u = PipeRepository.ubolts[size] ?: return
        uboltCard.visibility = View.VISIBLE
        uboltRows.removeAllViews()
        val header = TextView(this).apply {
            text = "SPS U볼트 규격(참고) · ${size}A (관 외경 Ø${fmt(PipeRepository.steelOd(size))})"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.navy))
            setPadding(0, 0, 0, (6 * dp).toInt())
        }
        uboltRows.addView(header)
        val lines = listOf(
            "나사 호칭  ${u.thread}",
            "곡률 R  ${fmt(u.r)} mm",
            "높이 H  ${fmt(u.h)} mm",
            "다리 길이 E  ${fmt(u.e)} mm",
            "※ 제조사·현장 여건에 따라 치수가 다를 수 있습니다."
        )
        for ((i, line) in lines.withIndex()) {
            val tv = TextView(this).apply {
                text = line
                textSize = if (i == lines.lastIndex) 11f else 14f
                setTextColor(ContextCompat.getColor(this@MainActivity, if (i == lines.lastIndex) R.color.text_secondary else R.color.navy))
                setPadding(0, (2 * dp).toInt(), 0, (2 * dp).toInt())
            }
            uboltRows.addView(tv)
        }
    }

    // ================================================================ 모델 계산
    private data class UiModel(
        val title: String,
        val subtitle: String,
        val diagram: Diagram,
        val rows: List<Pair<String, String>>,
        val source: String
    )

    private fun noSpec(title: String, subtitle: String, msg: String, source: String): UiModel {
        return UiModel(
            title = title,
            subtitle = subtitle,
            diagram = Diagram(mode = DiagramMode.NONE, noSpecMsg = msg),
            rows = listOf("상태" to "규격 없음", "안내" to "공식 KS/JIS 규격표에 없는 조합입니다."),
            source = source
        )
    }

    private fun mm(v: Double): String = "${fmt(v)} mm"

    private fun carbonWeight(od: Double, t: Double): Double = 0.02466 * t * (od - t)
    private fun stsWeight(od: Double, t: Double): Double = 0.02491 * t * (od - t)
    private fun pvcWeight(od: Double, id: Double): Double =
        (PI / 4.0) * (od * od - id * id) * 0.00143

    private fun fmtWeight(w: Double): String {
        val s = when {
            w >= 100.0 -> String.format(Locale.US, "%.0f", w)
            w >= 10.0 -> String.format(Locale.US, "%.1f", w)
            w >= 1.0 -> {
                val t = String.format(Locale.US, "%.2f", w)
                t.trimEnd('0').trimEnd('.')
            }
            else -> String.format(Locale.US, "%.3f", w)
        }
        return "$s kg/m"
    }

    private fun buildModel(): UiModel {
        return when (tab) {
            TAB_PIPE -> buildPipeModel()
            TAB_ELBOW -> buildElbowModel()
            TAB_FITTING -> buildFittingModel()
            else -> buildFlangeModel()
        }
    }

    private fun buildPipeModel(): UiModel {
        val b = PipeRepository.steelB(size)
        return when (pipeGroup) {
            "SPPG" -> {
                val isKs = sppStd == "KS D 3507"
                val std = if (isKs) "KS D 3507 SPP" else "JIS G 3452 SGP"
                val mat = if (isKs) "SPP" else "SGP"
                val title = "${size}A · $mat 강관"
                val subtitle = "$mat · $std"
                val t = if (isKs) PipeRepository.spp[size] else PipeRepository.sgp[size]
                if (t == null) {
                    val msg = if (!isKs && size == 600) "JIS G 3452 SGP 규격은 500A까지입니다.\nKS D 3507 SPP를 선택하면 600A 치수를 볼 수 있습니다."
                    else "${size}A는 $std 표에 없습니다."
                    return noSpec(title, subtitle, msg, "기준: $std")
                }
                val od = PipeRepository.steelOd(size)
                val id = od - 2 * t
                val w = carbonWeight(od, t)
                return UiModel(
                    title = title,
                    subtitle = subtitle,
                    diagram = Diagram(mode = DiagramMode.PIPE, d1 = od, d2 = id, t = t, note = "단위중량 ${fmtWeight(if (pipeGroup == "STS") stsWeight(od, t) else carbonWeight(od, t))}"),
                    rows = listOf(
                        "호칭경" to "${size}A (${b})",
                        "외경 OD" to mm(od),
                        "두께 t" to mm(t),
                        "내경 ID" to mm(id),
                        "단위중량" to fmtWeight(w),
                        "기준 규격" to std
                    ),
                    source = getString(R.string.info_source_steel) + "\n" + getString(R.string.info_source_drawing)
                )
            }
            "STPG" -> {
                val title = "${size}A · STPG 강관 (${stpgSch})"
                val subtitle = "STPG · KS D 3562 / JIS G 3454 · $stpgSch"
                val t = PipeRepository.stpg[stpgSch]?.get(size)
                if (t == null) {
                    return noSpec(title, subtitle, "${size}A ${stpgSch}는 JIS G 3454 / KS D 3562 표에 없습니다.\n다른 스케줄을 선택해 주세요.", "기준: JIS G 3454 / KS D 3562")
                }
                val od = PipeRepository.steelOd(size)
                val id = od - 2 * t
                return UiModel(
                    title = title,
                    subtitle = subtitle,
                    diagram = Diagram(mode = DiagramMode.PIPE, d1 = od, d2 = id, t = t, note = "단위중량 ${fmtWeight(if (pipeGroup == "STS") stsWeight(od, t) else carbonWeight(od, t))}"),
                    rows = listOf(
                        "호칭경" to "${size}A (${b})",
                        "외경 OD" to mm(od),
                        "두께 t" to mm(t),
                        "내경 ID" to mm(id),
                        "단위중량" to fmtWeight(carbonWeight(od, t)),
                        "기준 규격" to "JIS G 3454 / KS D 3562 · $stpgSch"
                    ),
                    source = getString(R.string.info_source_steel) + "\n" + getString(R.string.info_source_drawing)
                )
            }
            "STS" -> {
                val title = "${size}A · STS(스테인리스) 강관 (${stsSch})"
                val subtitle = "STS(SUS) · JIS G 3459 · $stsSch"
                val t = PipeRepository.sts[stsSch]?.get(size)
                if (t == null) {
                    val msg = if (stsSch == "Sch 5S" || stsSch == "Sch 10S" || stsSch == "Sch 20S")
                        "JIS G 3459 ${stsSch}는 300A까지 규정되어 있습니다.\n350A 이상은 Sch 40 또는 Sch 80을 선택해 주세요."
                    else "${size}A ${stsSch}는 JIS G 3459 표에 없습니다."
                    return noSpec(title, subtitle, msg, "기준: JIS G 3459")
                }
                val od = PipeRepository.steelOd(size)
                val id = od - 2 * t
                return UiModel(
                    title = title,
                    subtitle = subtitle,
                    diagram = Diagram(mode = DiagramMode.PIPE, d1 = od, d2 = id, t = t, note = "단위중량 ${fmtWeight(if (pipeGroup == "STS") stsWeight(od, t) else carbonWeight(od, t))}"),
                    rows = listOf(
                        "호칭경" to "${size}A (${b})",
                        "외경 OD" to mm(od),
                        "두께 t" to mm(t),
                        "내경 ID" to mm(id),
                        "단위중량" to fmtWeight(stsWeight(od, t)),
                        "기준 규격" to "JIS G 3459 SUS-TP · $stsSch"
                    ),
                    source = getString(R.string.info_source_sts) + "\n" + getString(R.string.info_source_drawing)
                )
            }
            else -> buildPvcPipeModel()
        }
    }

    private fun buildPvcPipeModel(): UiModel {
        val title: String
        val subtitle: String
        val d: Double
        val t: Double
        when (pvcType) {
            "VP" -> {
                d = PipeRepository.vpD[size] ?: 0.0
                t = PipeRepository.vpPn[pvcPn]?.get(size) ?: 0.0
                title = "VP ${size} · $pvcPn"
                subtitle = "PVC 압력용 · KS M 3401:2021 · $pvcPn"
                if (d <= 0.0 || t <= 0.0) {
                    return noSpec(title, subtitle, "KS M 3401:2021 $pvcPn 표에 ${size} 호칭이 없습니다.\n다른 PN 등급이나 호칭을 선택해 주세요.", "기준: KS M 3401:2021")
                }
            }
            "VG1" -> {
                val r = PipeRepository.vg1[size]
                    ?: return noSpec("VG1 $size", "PVC 일반용 · KS M 3404:2009", "KS M 3404:2009 VG1 표에 ${size} 호칭이 없습니다.", "기준: KS M 3404:2009")
                d = r.d; t = r.t
                title = "VG1 $size"
                subtitle = "PVC 일반용(두꺼운 관) · KS M 3404:2009"
            }
            "VG2" -> {
                val r = PipeRepository.vg2[size]
                    ?: return noSpec("VG2 $size", "PVC 일반용 · KS M 3404:2009", "KS M 3404:2009 VG2 표에 ${size} 호칭이 없습니다.", "기준: KS M 3404:2009")
                d = r.d; t = r.t
                title = "VG2 $size"
                subtitle = "PVC 일반용(얇은 관) · KS M 3404:2009"
            }
            else -> {
                val r = PipeRepository.vu[size]
                    ?: return noSpec("VU $size", "PVC 배수용 · JIS K 6741", "JIS K 6741 VU 표에 ${size} 호칭이 없습니다.", "기준: JIS K 6741:2016")
                d = r.d; t = r.t
                title = "VU $size"
                subtitle = "PVC 배수용 · JIS K 6741:2016 (KS에 VU 등급 없음)"
            }
        }
        val id = d - 2 * t
        val w = pvcWeight(d, id)
        val std = when (pvcType) {
            "VP" -> "KS M 3401:2021 VP ($pvcPn)"
            "VG1", "VG2" -> "KS M 3404:2009 $pvcType"
            else -> "JIS K 6741:2016 VU"
        }
        val rows = mutableListOf(
            "호칭경" to "${size} mm",
            "외경 OD" to mm(d),
            "두께 t" to mm(t),
            "내경 ID" to mm(id),
            "단위중량" to fmtWeight(w),
            "기준 규격" to std
        )
        if (pvcType == "VP") rows.add("압력 등급" to pvcPn)
        return UiModel(
            title = title,
            subtitle = subtitle,
            diagram = Diagram(mode = DiagramMode.PIPE, d1 = d, d2 = id, t = t, note = "단위중량 ${fmtWeight(w)}"),
            rows = rows,
            source = getString(R.string.info_source_pvc) + "\n" + getString(R.string.info_source_drawing)
        )
    }

    // ---------------------------------------------------------------- 엘보
    private fun buildElbowModel(): UiModel {
        return when (elbowFamily) {
            "BW" -> {
                val b = PipeRepository.steelB(size)
                val title = "${size}A · ${elbowAngle}° 엘보 (${elbowType})"
                val subtitle = "맞대기 용접 · JIS B 2311 / B 2312 · ${elbowType}"
                val e = PipeRepository.elbows[size]
                    ?: return noSpec(title, subtitle, "${size}A 엘보 규격이 없습니다.", "기준: JIS B 2311:2015 表7 / JIS B 2312:2015 表10")
                val long = elbowType == "롱"
                val od = e.od
                return when (elbowAngle) {
                    "90" -> {
                        val f = if (long) e.fL else e.fS
                        if (f == null) return noSpec(title, subtitle, "${size}A 숏(Short) 90° 엘보는 JIS B 2312 표10에 규정이 없습니다.\n롱(Long)을 선택해 주세요.", "기준: JIS B 2312:2015 表10")
                        UiModel(
                            title, subtitle,
                            Diagram(mode = DiagramMode.ELBOW90, d1 = od, a = f, rMm = f),
                            listOf(
                                "호칭경" to "${size}A (${b})",
                                "외경 ØD" to mm(od),
                                "중심~끝 F" to mm(f),
                                "곡률반경 R (=F)" to mm(f),
                                "기준 규격" to "JIS B 2311:2015 表7 / B 2312:2015 表10"
                            ),
                            "90° ${elbowType} 엘보(90E) · JIS B 2312:2015 表10 / JIS B 2311:2015 表7\n" + getString(R.string.info_source_drawing)
                        )
                    }
                    "45" -> {
                        val h = if (long) e.hL else e.hS
                        val r = if (long) e.fL else e.fS
                        if (h == null || r == null) return noSpec(title, subtitle, "${size}A 숏(Short) 45° 엘보는 JIS B 2312 표10에 규정이 없습니다.\n롱(Long)을 선택해 주세요.", "기준: JIS B 2312:2015 表10")
                        UiModel(
                            title, subtitle,
                            Diagram(mode = DiagramMode.ELBOW45, d1 = od, a = h, rMm = r),
                            listOf(
                                "호칭경" to "${size}A (${b})",
                                "외경 ØD" to mm(od),
                                "중심~끝 H" to mm(h),
                                "곡률반경 R" to mm(r),
                                "기준 규격" to "JIS B 2311:2015 表7 / B 2312:2015 表10"
                            ),
                            "45° ${elbowType} 엘보(45E) · JIS B 2312:2015 表10\n" + getString(R.string.info_source_drawing)
                        )
                    }
                    else -> {
                        val p = if (long) e.pL else e.pS
                        val k = if (long) e.kL else e.kS
                        val r = if (long) e.fL else e.fS
                        if (p == null || k == null || r == null) return noSpec(title, subtitle, "${size}A 180° 엘보는 JIS B 2312:2015 표10에 규정이 없습니다.\n(15A~350A까지 규정)", "기준: JIS B 2312:2015 表10")
                        UiModel(
                            title, subtitle,
                            Diagram(mode = DiagramMode.ELBOW180, d1 = od, a = p, b = k),
                            listOf(
                                "호칭경" to "${size}A (${b})",
                                "외경 ØD" to mm(od),
                                "중심~중심 P" to mm(p),
                                "뒤~끝 K" to mm(k),
                                "곡률반경 R (=P/2)" to mm(p / 2.0),
                                "기준 규격" to "JIS B 2312:2015 表10"
                            ),
                            "180° ${elbowType} 엘보(180E) · JIS B 2312:2015 表10\n" + getString(R.string.info_source_drawing)
                        )
                    }
                }
            }
            "PVC" -> {
                val title = "${size} · PVC TS ${elbowAngle}° 엘보"
                val subtitle = "TS 소켓 접착 · JIS K 6743:2016"
                val r = PipeRepository.pvcFit[size]
                    ?: return noSpec(title, subtitle, "${size} PVC TS 엘보는 JIS K 6743:2016 표에 없습니다.\n(검증된 규격: 13~150)", "기준: JIS K 6743:2016 表11·表12")
                return if (elbowAngle == "90") {
                    UiModel(
                        title, subtitle,
                        Diagram(mode = DiagramMode.PVC_ELBOW90, d1 = r.d, a = r.h90, b = r.socketDepth, c = r.socketBore, rMm = r.h90),
                        listOf(
                            "호칭경" to "${size} mm",
                            "외경 D" to mm(r.d),
                            "중심~끝 H" to mm(r.h90),
                            "소켓 깊이 l" to mm(r.socketDepth),
                            "소켓 입구내경 d1" to mm(r.socketBore),
                            "기준 규격" to "JIS K 6743:2016 表11 (KS M 3402 대응)"
                        ),
                        "PVC TS 90° 엘보 · JIS K 6743:2016 表11·表6 (A형)\n" + getString(R.string.info_source_drawing)
                    )
                } else {
                    val h = r.h45
                        ?: return noSpec(title, subtitle, "65A 45° 엘보는 JIS K 6743:2016 표12에 규정이 없습니다.\n다른 호칭을 선택해 주세요.", "기준: JIS K 6743:2016 表12")
                    UiModel(
                        title, subtitle,
                        Diagram(mode = DiagramMode.PVC_ELBOW45, d1 = r.d, a = h, b = r.socketDepth, c = r.socketBore, rMm = h / 0.41421356),
                        listOf(
                            "호칭경" to "${size} mm",
                            "외경 D" to mm(r.d),
                            "중심~끝 H" to mm(h),
                            "소켓 깊이 l" to mm(r.socketDepth),
                            "소켓 입구내경 d1" to mm(r.socketBore),
                            "기준 규격" to "JIS K 6743:2016 表12 (KS M 3402 대응)"
                        ),
                        "PVC TS 45° 엘보 · JIS K 6743:2016 表12·表6 (A형)\n" + getString(R.string.info_source_drawing)
                    )
                }
            }
            else -> {
                val title = "${size}A · STS 소켓 ${elbowAngle}° 엘보"
                val subtitle = "소켓용접(SW) · JIS B 2316:2017 Sch80"
                val s = PipeRepository.sw[size]
                    ?: return noSpec(title, subtitle, "${size}A 소켓용접 엘보는 JIS B 2316:2017 표5에 없습니다.\n(검증된 규격: 15~80A)", "기준: JIS B 2316:2017 表5")
                return if (elbowAngle == "90") {
                    UiModel(
                        title, subtitle,
                        Diagram(mode = DiagramMode.SW_ELBOW90, d1 = s.o90, d2 = s.s, a = s.g90, b = s.depth, c = s.l90, rMm = s.o90.toDouble()),
                        listOf(
                            "호칭경" to "${size}A (${PipeRepository.steelB(size)})",
                            "적용 강관 OD" to mm(s.od),
                            "소켓 내경 S" to mm(s.s),
                            "소켓 깊이(최소) C" to mm(s.depth),
                            "중심~소켓바닥 G" to mm(s.g90),
                            "중심~끝 L (참고)" to mm(s.l90),
                            "소켓 외경 O" to mm(s.o90),
                            "기준 규격" to "JIS B 2316:2017 表5 Sch80"
                        ),
                        "90° 소켓용접 엘보(SW 90E) · JIS B 2316:2017 表5 (Sch80)\n소켓 깊이 C는 JIS 최소값, 중심~끝 L은 JIS B 2316 Sch80 제조사 카탈로그 값입니다.\n" + getString(R.string.info_source_drawing)
                    )
                } else {
                    UiModel(
                        title, subtitle,
                        Diagram(mode = DiagramMode.SW_ELBOW45, d1 = s.o90, d2 = s.s, a = s.h45, b = s.depth, c = s.l45, rMm = s.o90.toDouble()),
                        listOf(
                            "호칭경" to "${size}A (${PipeRepository.steelB(size)})",
                            "적용 강관 OD" to mm(s.od),
                            "소켓 내경 S" to mm(s.s),
                            "소켓 깊이(최소) C" to mm(s.depth),
                            "중심~소켓바닥 H" to mm(s.h45),
                            "중심~끝 L (참고)" to mm(s.l45),
                            "소켓 외경 O" to mm(s.o90),
                            "기준 규격" to "JIS B 2316:2017 表5 Sch80"
                        ),
                        "45° 소켓용접 엘보(SW 45E) · JIS B 2316:2017 表5 (Sch80)\n소켓 깊이 C는 JIS 최소값, 중심~끝 L은 JIS B 2316 Sch80 제조사 카탈로그 값입니다.\n" + getString(R.string.info_source_drawing)
                    )
                }
            }
        }
    }

    // ---------------------------------------------------------------- 이음쇠
    private fun buildFittingModel(): UiModel {
        return when (fitFamily) {
            "BW" -> when (fitType) {
                "티" -> buildTeeModel()
                "레듀샤" -> buildReducerModel()
                else -> buildCapModel()
            }
            "PVC" -> buildPvcFittingModel()
            else -> buildSwFittingModel()
        }
    }

    private fun buildTeeModel(): UiModel {
        val b = PipeRepository.steelB(size)
        if (fitSub == "이경") {
            val title = "${size}×${branchSize}A · 이경 티"
            val subtitle = "맞대기 용접 · JIS B 2312:2015 表14"
            val list = PipeRepository.teesReducing.filter { it.main == size }
            if (list.isEmpty()) {
                return noSpec(title, subtitle, "${size}A 이경 티는 JIS B 2312:2015 검증표에 없습니다.\n(검증된 규격: 20A~350A)", "기준: JIS B 2312:2015 表14")
            }
            val row = list.firstOrNull { it.branch == branchSize } ?: list.first()
            return UiModel(
                title = "${size}×${row.branch}A · 이경 티",
                subtitle = subtitle,
                diagram = Diagram(mode = DiagramMode.TEE, d1 = row.d1, d3 = row.d2, a = row.c, b = row.m),
                rows = listOf(
                    "호칭경" to "${size}×${row.branch}A",
                    "주관 외경 ØD1" to mm(row.d1),
                    "가지관 외경 ØD2" to mm(row.d2),
                    "중심~끝 C (주관)" to mm(row.c),
                    "중심~끝 M (가지)" to mm(row.m),
                    "C + C" to mm(row.c * 2),
                    "기준 규격" to "JIS B 2312:2015 表14"
                ),
                source = "이경 티(Reducing Tee) · JIS B 2312:2015 表14\n" + getString(R.string.info_source_drawing)
            )
        } else {
            val title = "${size}A · 동경 티"
            val subtitle = "맞대기 용접 · JIS B 2312:2015 表13"
            val row = PipeRepository.teesEqual[size]
                ?: return noSpec(title, subtitle, "${size}A 동경 티 규격이 없습니다.", "기준: JIS B 2312:2015 表13")
            return UiModel(
                title, subtitle,
                Diagram(mode = DiagramMode.TEE, d1 = row.od, d3 = row.od, a = row.c, b = row.c),
                listOf(
                    "호칭경" to "${size}A (${b})",
                    "외경 ØD" to mm(row.od),
                    "중심~끝 C = M" to mm(row.c),
                    "C + C" to mm(row.c * 2),
                    "기준 규격" to "JIS B 2312:2015 表13"
                ),
                "동경 티(Equal Tee) · JIS B 2312:2015 表13 / JIS B 2311:2015 表10\n" + getString(R.string.info_source_drawing)
            )
        }
    }

    private fun buildReducerModel(): UiModel {
        val ecc = fitSub == "편심"
        val title = "${size}×${smallSize}A · ${fitSub} 레듀샤"
        val subtitle = "맞대기 용접 · JIS B 2312:2015 表12"
        val list = PipeRepository.reducers.filter { it.big == size }
        if (list.isEmpty()) {
            return noSpec(title, subtitle, "${size}A 레듀샤는 검증된 JIS B 2312 표12 범위에 없습니다.\n(검증된 규격: 20A~500A)", "기준: JIS B 2312:2015 表12")
        }
        val row = list.firstOrNull { it.small == smallSize } ?: list.first()
        val e = (row.d1 - row.d2) / 2.0
        val rows = mutableListOf(
            "호칭경" to "${size}×${row.small}A",
            "큰쪽 외경 ØD1" to mm(row.d1),
            "작은쪽 외경 ØD2" to mm(row.d2),
            "길이 H" to mm(row.h)
        )
        if (ecc) rows.add("편심량 E = (D1−D2)/2" to mm(e))
        rows.add("기준 규격" to "JIS B 2312:2015 表12")
        return UiModel(
            title = "${size}×${row.small}A · ${fitSub} 레듀샤",
            subtitle = subtitle,
            diagram = Diagram(
                mode = if (ecc) DiagramMode.REDUCER_ECC else DiagramMode.REDUCER_CONC,
                d1 = row.d1, d2 = row.d2, a = row.h, b = e
            ),
            rows = rows,
            source = "${fitSub} 레듀샤(${if (ecc) "Eccentric" else "Concentric"} Reducer) · JIS B 2312:2015 表12\n편심량 E=(D1−D2)/2 계산값\n" + getString(R.string.info_source_drawing)
        )
    }

    private fun buildCapModel(): UiModel {
        val b = PipeRepository.steelB(size)
        val title = "${size}A · 캡"
        val subtitle = "맞대기 용접 · JIS B 2312:2015 表11"
        val row = PipeRepository.caps[size]
            ?: return noSpec(title, subtitle, "${size}A 캡 규격이 없습니다.", "기준: JIS B 2312:2015 表11")
        val rows = mutableListOf(
            "호칭경" to "${size}A (${b})",
            "외경 ØD" to mm(row.od),
            "길이 E (t ≤ 한계)" to mm(row.e)
        )
        if (row.e1 != null && row.limit != null) {
            rows.add("길이 E1 (t > 한계)" to mm(row.e1))
            rows.add("한계 두께" to mm(row.limit))
        }
        rows.add("기준 규격" to "JIS B 2312:2015 表11")
        return UiModel(
            title, subtitle,
            Diagram(mode = DiagramMode.CAP, d1 = row.od, a = row.e, b = row.e1 ?: 0.0),
            rows,
            "캡(Cap) · JIS B 2312:2015 表11 (두께가 한계 두께를 넘으면 E1 적용)\n" + getString(R.string.info_source_drawing)
        )
    }

    private fun buildPvcFittingModel(): UiModel {
        val isTee = fitType == "티"
        val title = "$size · PVC TS $fitType"
        val subtitle = if (isTee) "TS 소켓 · JIS K 6743:2016 表13" else "TS 소켓 · JIS K 6743:2016 表8"
        val r = PipeRepository.pvcFit[size]
            ?: return noSpec(title, subtitle, "$size PVC TS ${fitType}는 JIS K 6743:2016 표에 없습니다.\n(검증된 규격: 13~150)", "기준: JIS K 6743:2016")
        return if (isTee) {
            UiModel(
                title, subtitle,
                Diagram(mode = DiagramMode.PVC_TEE, d1 = r.d, d3 = r.d, a = r.hTee, b = r.hTee, c = r.socketBore),
                listOf(
                    "호칭경" to "$size mm",
                    "외경 D" to mm(r.d),
                    "중심~끝 H" to mm(r.hTee),
                    "소켓 깊이 l" to mm(r.socketDepth),
                    "소켓 입구내경 d1" to mm(r.socketBore),
                    "기준 규격" to "JIS K 6743:2016 表13"
                ),
                "PVC TS 티(Tee) · JIS K 6743:2016 表13·表6 (A형)\n" + getString(R.string.info_source_drawing)
            )
        } else {
            UiModel(
                title, subtitle,
                Diagram(mode = DiagramMode.PVC_SOCKET, d1 = r.d, d2 = r.d, a = r.socketL, b = r.socketDepth, c = r.socketBore, e = r.gap),
                listOf(
                    "호칭경" to "$size mm",
                    "외경 D" to mm(r.d),
                    "전장 L" to mm(r.socketL),
                    "소켓 깊이 l" to mm(r.socketDepth),
                    "소켓 입구내경 d1" to mm(r.socketBore),
                    "파이프 끝 간격 Z" to mm(r.gap),
                    "기준 규격" to "JIS K 6743:2016 表8"
                ),
                "PVC TS 소켓(Socket) · JIS K 6743:2016 表8·表6 (A형)\nZ = L − 2l 계산값\n" + getString(R.string.info_source_drawing)
            )
        }
    }

    private fun buildSwFittingModel(): UiModel {
        val isTee = fitType == "티"
        val title = "${size}A · STS 소켓 ${if (isTee) "티" else "카플링"}"
        val subtitle = if (isTee) "소켓용접(SW) · JIS B 2316:2017 表5 Sch80" else "소켓용접(SW) · JIS B 2316:2017 表6 Sch80"
        val s = PipeRepository.sw[size]
            ?: return noSpec(title, subtitle, "${size}A 소켓용접 ${if (isTee) "티" else "카플링"}은 JIS B 2316:2017 표에 없습니다.\n(검증된 규격: 15~80A)", "기준: JIS B 2316:2017")
        return if (isTee) {
            UiModel(
                title, subtitle,
                Diagram(mode = DiagramMode.SW_TEE, d1 = s.o90, d3 = s.o90, d2 = s.s, a = s.g90, b = s.g90, c = s.l90),
                listOf(
                    "호칭경" to "${size}A (${PipeRepository.steelB(size)})",
                    "적용 강관 OD" to mm(s.od),
                    "소켓 내경 S" to mm(s.s),
                    "소켓 깊이(최소) C" to mm(s.depth),
                    "중심~소켓바닥 G" to mm(s.g90),
                    "중심~끝 L (참고)" to mm(s.l90),
                    "소켓 외경 O" to mm(s.o90),
                    "기준 규격" to "JIS B 2316:2017 表5 Sch80"
                ),
                "소켓용접 티(SW Tee) · JIS B 2316:2017 表5 (Sch80)\n소켓 깊이 C는 JIS 최소값, 중심~끝 L은 JIS B 2316 Sch80 제조사 카탈로그 값입니다.\n" + getString(R.string.info_source_drawing)
            )
        } else {
            UiModel(
                title, subtitle,
                Diagram(mode = DiagramMode.SW_SOCKET, d1 = s.couplingO, d2 = s.s, a = s.couplingL, b = s.depth, c = s.couplingE),
                listOf(
                    "호칭경" to "${size}A (${PipeRepository.steelB(size)})",
                    "외경 O" to mm(s.couplingO),
                    "전장 L" to mm(s.couplingL),
                    "소켓 내경 S" to mm(s.s),
                    "소켓 깊이(최소) C" to mm(s.depth),
                    "소켓 바닥간 거리 E" to mm(s.couplingE),
                    "기준 규격" to "JIS B 2316:2017 表6 Sch80"
                ),
                "소켓용접 카플링(Full Coupling) · JIS B 2316:2017 表6 (Sch80)\n" + getString(R.string.info_source_drawing)
            )
        }
    }

    // ---------------------------------------------------------------- 플랜지
    private fun buildFlangeModel(): UiModel {
        val b = PipeRepository.steelB(size)
        val title = "${size}A · $flangeK 플랜지"
        val subtitle = "JIS B 2220:2012 · $flangeK"
        val row = PipeRepository.flanges[flangeK]?.get(size)
            ?: return noSpec(title, subtitle, "${size}A $flangeK 플랜지는 JIS B 2220:2012 표에 없습니다.", "기준: JIS B 2220:2012")
        return UiModel(
            title, subtitle,
            Diagram(
                mode = DiagramMode.FLANGE,
                d1 = row.d, d2 = row.c, d3 = row.odPipe,
                h = row.h, t = row.t, n = row.n
            ),
            listOf(
                "호칭경" to "${size}A (${b})",
                "외경 D" to mm(row.d),
                "볼트 원 PCD C" to mm(row.c),
                "볼트 구멍" to "${row.n}개 × Ø${fmt(row.h)}",
                "두께 t" to mm(row.t),
                "볼트 호칭" to row.bolt,
                "적용 관 외경" to mm(row.odPipe),
                "기준 규격" to "JIS B 2220:2012 $flangeK"
            ),
            "JIS B 2220:2012 $flangeK 강제관 플랜지 (표14/15/18)\n" + getString(R.string.info_source_drawing)
        )
    }
}
