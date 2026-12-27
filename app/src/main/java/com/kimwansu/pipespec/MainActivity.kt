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
import android.widget.PopupMenu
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

class MainActivity : AppCompatActivity() {

    private companion object {
        const val TAB_PIPE = 0
        const val TAB_ELBOW = 1
        const val TAB_FITTING = 2
        const val TAB_FLANGE = 3
        const val PREFS = "pipespec_prefs"
        const val KEY_FAVS = "favs"
        const val KEY_LANG = "lang"
        const val KEY_METRIC = "metric"
        const val KEY_STD = "standard"
    }

    // ---- Views
    private lateinit var root: LinearLayout
    private lateinit var headerTitle: TextView
    private lateinit var headerTagline: TextView
    private lateinit var langBtn: TextView
    private lateinit var unitBtn: TextView
    private lateinit var tabPipe: TextView
    private lateinit var tabElbow: TextView
    private lateinit var tabFitting: TextView
    private lateinit var tabFlange: TextView
    private lateinit var scroll: ScrollView
    private lateinit var stdScroll: HorizontalScrollView
    private lateinit var stdChips: LinearLayout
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
    private lateinit var infoTitleView: TextView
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

    // ---- State (JIS/KS)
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

    // ---- State (ASME/ANSI, 1.0.4)
    private var standard = "JIS"            // JIS | ASME
    private var asmeSize = 3                // NPS 인덱스 (기본 NPS 4)
    private var asmeGroup = "CS"            // CS (B36.10M) | SS (B36.19M)
    private var asmeCsSch = "Sch 40"
    private var asmeSsSch = "Sch 10S"
    private var asmeFlangeClass = "150"     // 150 | 300

    private val dp: Float get() = resources.displayMetrics.density

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)
        Loc.init(applicationContext)
        PipeRepository.load(this)
        AsmeRepository.load(this)
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE)

        // 언어: 저장된 수동 선택 > 기기 시스템 언어 자동 감지 (hi* → hi, ko* → ko, 그 외 → en)
        val savedLang = prefs.getString(KEY_LANG, null)
        val lang = if (savedLang != null) Loc.normalize(savedLang) else Loc.detect(Locale.getDefault())
        Loc.set(lang)
        standard = prefs.getString(KEY_STD, if (lang == Loc.EN) "ASME" else "JIS") ?: "JIS"
        if (standard != "ASME") standard = "JIS"
        AppState.standard = standard
        AppState.metric = prefs.getBoolean(KEY_METRIC, lang != Loc.EN)

        bindViews()
        setupInsets()
        setupHeader()
        setupStdChips()
        setupTabs()
        setupNav()
        setupSearch()
        setupFavoritesButton()
        setupUboltButton()
        calcPanel = CalcPanel(this, calcContent) { syncStandardFromCalc() }
        setupModeBar()
        applyStaticTexts()
        loadBannerAd()
        refresh()
    }

    private fun bindViews() {
        root = findViewById(R.id.root)
        headerTitle = findViewById(R.id.headerTitle)
        headerTagline = findViewById(R.id.headerTagline)
        langBtn = findViewById(R.id.langBtn)
        unitBtn = findViewById(R.id.unitBtn)
        tabPipe = findViewById(R.id.tabPipe)
        tabElbow = findViewById(R.id.tabElbow)
        tabFitting = findViewById(R.id.tabFitting)
        tabFlange = findViewById(R.id.tabFlange)
        scroll = findViewById(R.id.scroll)
        stdScroll = findViewById(R.id.stdScroll)
        stdChips = findViewById(R.id.stdChips)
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
        infoTitleView = findViewById(R.id.infoTitle)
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

    /** 계산기 화면에서 JIS/ASME 칩을 바꿨을 때 규격 조회 화면의 상태를 맞춘다. */
    private fun syncStandardFromCalc() {
        standard = AppState.standard
        prefs.edit().putString(KEY_STD, standard).apply()
        ensureValidState()
        if (::headerTitle.isInitialized) refresh()
    }

    // ================================================================ 언어 · 단위 (1.0.4)
    private fun setupHeader() {
        langBtn.setOnClickListener { showLangMenu() }
        unitBtn.setOnClickListener {
            val next = !AppState.metric
            AppState.metric = next
            prefs.edit().putBoolean(KEY_METRIC, next).apply()
            applyStaticTexts()
            refresh()
            calcPanel.onUnitChanged()
        }
    }

    private fun showLangMenu() {
        val popup = PopupMenu(this, langBtn)
        popup.menu.add(0, 1, 0, Loc.s(R.string.lang_ko))
        popup.menu.add(0, 2, 1, Loc.s(R.string.lang_en))
        popup.menu.add(0, 3, 2, Loc.s(R.string.lang_hi))
        popup.setOnMenuItemClickListener { item ->
            val lang = when (item.itemId) {
                1 -> Loc.KO
                2 -> Loc.EN
                else -> Loc.HI
            }
            if (lang != AppState.lang) applyLanguage(lang)
            true
        }
        popup.show()
    }

    /** 수동 언어 전환 — 앱을 다시 시작하지 않고 문자열·단위·규격 기본값을 즉시 바꾼다. */
    private fun applyLanguage(lang: String) {
        Loc.set(lang)
        prefs.edit().putString(KEY_LANG, lang).apply()
        // 언어 기본값: English → ASME/ANSI + in·lb, 한국어·हिन्दी → JIS/KS + mm·kg
        val defStd = if (lang == Loc.EN) "ASME" else "JIS"
        standard = defStd
        AppState.standard = defStd
        AppState.metric = lang != Loc.EN
        prefs.edit().putString(KEY_STD, standard).putBoolean(KEY_METRIC, AppState.metric).apply()
        sizeQuery = ""
        sizeSearch.setText("")
        applyStaticTexts()
        switchMode(calcScroll.visibility == View.VISIBLE)
        refresh()
        calcPanel.rebuildAll()
    }

    private fun applyStaticTexts() {
        headerTitle.text = Loc.s(R.string.app_name)
        headerTagline.text = Loc.s(R.string.app_tagline)
        langBtn.text = when (AppState.lang) {
            Loc.EN -> Loc.s(R.string.lang_btn_en)
            Loc.HI -> Loc.s(R.string.lang_btn_hi)
            else -> Loc.s(R.string.lang_btn_ko)
        }
        unitBtn.text = Loc.s(if (AppState.metric) R.string.unit_metric else R.string.unit_imperial)
        modeLookup.text = Loc.s(R.string.mode_lookup)
        modeCalc.text = Loc.s(R.string.mode_calc)
        tabPipe.text = Loc.s(R.string.tab_pipe)
        tabElbow.text = Loc.s(R.string.tab_elbow)
        tabFitting.text = Loc.s(R.string.tab_fitting)
        tabFlange.text = Loc.s(R.string.tab_flange)
        sizeSearch.hint = Loc.s(R.string.search_hint)
        btnPrev.contentDescription = Loc.s(R.string.prev_size_desc)
        btnNext.contentDescription = Loc.s(R.string.next_size_desc)
        infoTitleView.text = Loc.s(R.string.info_title)
        rebuildStdChips()
    }

    private fun rebuildStdChips() {
        val items = listOf(Loc.s(R.string.std_jis) to (standard == "JIS"), Loc.s(R.string.std_asme) to (standard == "ASME"))
        fillChips(stdChips, items) { idx ->
            val v = if (idx == 0) "JIS" else "ASME"
            if (standard != v) {
                standard = v
                AppState.standard = v
                prefs.edit().putString(KEY_STD, v).apply()
                uboltVisible = false
                ensureValidState()
                refresh()
            }
        }
    }

    private fun setupStdChips() {
        // 칩은 applyStaticTexts() → rebuildStdChips() 에서 채운다.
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
            stdScroll.visibility = View.GONE
            scroll.visibility = View.GONE
            calcScroll.visibility = View.VISIBLE
            calcScroll.scrollTo(0, 0)
        } else {
            tabBar.visibility = View.VISIBLE
            stdScroll.visibility = View.VISIBLE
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
                showAdMessage(Loc.s(R.string.ad_failed))
            }
        }
        try {
            adView.loadAd(AdRequest.Builder().build())
        } catch (_: Throwable) {
            showAdMessage(Loc.s(R.string.ad_failed))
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

    private fun selectedSize(): Int = if (standard == "ASME") asmeSize else size

    private fun selectSize(v: Int) {
        if (standard == "ASME") { asmeSize = v } else { size = v }
    }

    private fun stepSize(dir: Int) {
        val sizes = filteredSizesForChips(currentSizes())
        if (sizes.isEmpty()) return
        val cur = selectedSize()
        val idx = sizes.indexOf(cur).let { if (it < 0) 0 else it }
        val next = (idx + dir).coerceIn(0, sizes.size - 1)
        if (sizes[next] != cur) {
            selectSize(sizes[next])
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
                    selectSize(list.first())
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

    private fun asmeAllIdx(): List<Int> = AsmeRepository.npsList.indices.toList()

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

    private fun currentSizes(): List<Int> {
        if (standard == "ASME") return asmeAllIdx()
        return when (tab) {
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
    }

    private fun isPvcContext(): Boolean {
        if (standard == "ASME") return false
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
        if (standard == "ASME") {
            return all.filter { v ->
                val nps = AsmeRepository.nps(v).lowercase(Locale.US)
                nps.contains(q) || (q == "${nps}\"") || (q == "${nps}inch")
            }
        }
        return all.filter { a ->
            val b = PipeRepository.steelB(a).lowercase(Locale.US).replace(" ", "")
            a.toString().contains(q) || (b.isNotEmpty() && b.contains(q)) ||
                (q == "${a}a") || (q == "${a}mm") || (q == "${a}파이")
        }
    }

    private fun ensureValidState() {
        if (standard == "ASME") {
            if (asmeSize !in asmeAllIdx()) asmeSize = 3.coerceAtMost(AsmeRepository.npsList.size - 1)
            if (!AsmeRepository.csSchedules.contains(asmeCsSch)) asmeCsSch = AsmeRepository.csSchedules.firstOrNull() ?: "Sch 40"
            if (!AsmeRepository.ssSchedules.contains(asmeSsSch)) asmeSsSch = AsmeRepository.ssSchedules.firstOrNull() ?: "Sch 10S"
            if (asmeFlangeClass != "300") asmeFlangeClass = "150"
            if (tab == TAB_ELBOW && elbowAngle != "45" && elbowAngle != "90") elbowAngle = "90"
            if (elbowType != "숏") elbowType = "롱"
            return
        }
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

    private fun typeLabel(type: String): String =
        if (type == "숏") Loc.s(R.string.type_short) else Loc.s(R.string.type_long)

    private fun fitTypeLabel(type: String): String = when (type) {
        "티" -> Loc.s(R.string.fit_tee)
        "레듀샤" -> Loc.s(R.string.fit_reducer)
        "캡" -> Loc.s(R.string.fit_cap)
        else -> Loc.s(R.string.fit_socket)
    }

    private fun fitSubLabel(sub: String): String = when (sub) {
        "이경" -> Loc.s(R.string.fit_reducing)
        "동심" -> Loc.s(R.string.fit_conc)
        "편심" -> Loc.s(R.string.fit_ecc)
        else -> Loc.s(R.string.fit_equal)
    }

    private fun rebuildGroupChips() {
        val items: List<Pair<String, Boolean>> = when {
            standard == "ASME" -> when (tab) {
                TAB_PIPE -> listOf(
                    Loc.s(R.string.grp_asme_cs) to (asmeGroup == "CS"),
                    Loc.s(R.string.grp_asme_ss) to (asmeGroup == "SS")
                )
                else -> emptyList()
            }
            tab == TAB_PIPE -> listOf(
                "SPP(SGP)" to (pipeGroup == "SPPG"),
                "STPG" to (pipeGroup == "STPG"),
                Loc.s(R.string.grp_sts) to (pipeGroup == "STS"),
                "PVC" to (pipeGroup == "PVC")
            )
            tab == TAB_ELBOW || tab == TAB_FITTING -> {
                val fam = if (tab == TAB_ELBOW) elbowFamily else fitFamily
                listOf(
                    Loc.s(R.string.grp_bw) to (fam == "BW"),
                    Loc.s(R.string.grp_pvcts) to (fam == "PVC"),
                    Loc.s(R.string.grp_sw) to (fam == "SW")
                )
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
            if (standard == "ASME") {
                if (tab == TAB_PIPE) {
                    val g = if (idx == 0) "CS" else "SS"
                    if (asmeGroup != g) {
                        asmeGroup = g
                        refresh()
                    }
                }
                return@fillChips
            }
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
        if (standard == "ASME") {
            rebuildAsmeOptionChips()
            return
        }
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
                    items = opts.map { fitTypeLabel(it) to (fitType == it) }
                    onClick = { idx ->
                        val v = opts[idx]
                        if (fitType != v) {
                            fitType = v
                            fitSub = if (v == "레듀샤") "동심" else "동경"
                            refresh()
                        }
                    }
                }
                else -> {
                    val opts = listOf("티", "소켓")
                    items = opts.map { fitTypeLabel(it) to (fitType == it) }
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
            val opts = listOf(typeLabel("롱"), typeLabel("숏"))
            items = items + opts.mapIndexed { i, s -> s to (elbowType == (if (i == 0) "롱" else "숏")) }
            val base = onClick
            onClick = { idx ->
                if (idx < 3) base(idx) else {
                    val v = if (idx == 3) "롱" else "숏"
                    if (elbowType != v) { elbowType = v; refresh() }
                }
            }
        }
        if (tab == TAB_FITTING && fitFamily == "BW" && (fitType == "티" || fitType == "레듀샤")) {
            val subKeys = if (fitType == "티") listOf("동경", "이경") else listOf("동심", "편심")
            val opts = subKeys.map { fitSubLabel(it) }
            val baseLen = items.size
            items = items + opts.mapIndexed { i, s -> s to (fitSub == subKeys[i]) }
            val base = onClick
            onClick = { idx ->
                if (idx < baseLen) base(idx) else {
                    val v = subKeys[idx - baseLen]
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

    private fun rebuildAsmeOptionChips() {
        var items: List<Pair<String, Boolean>> = emptyList()
        var onClick: (Int) -> Unit = {}
        when (tab) {
            TAB_PIPE -> {
                val opts = if (asmeGroup == "SS") AsmeRepository.ssSchedules else AsmeRepository.csSchedules
                items = opts.map { it to (if (asmeGroup == "SS") asmeSsSch == it else asmeCsSch == it) }
                onClick = { idx ->
                    val v = opts[idx]
                    if (asmeGroup == "SS") { if (asmeSsSch != v) { asmeSsSch = v; refresh() } }
                    else { if (asmeCsSch != v) { asmeCsSch = v; refresh() } }
                }
            }
            TAB_ELBOW -> {
                val angles = listOf("45", "90")
                items = angles.map { "$it°" to (elbowAngle == it) } + listOf(
                    typeLabel("롱") to (elbowType == "롱"),
                    typeLabel("숏") to (elbowType == "숏")
                )
                onClick = { idx ->
                    if (idx < 2) {
                        val v = angles[idx]
                        if (elbowAngle != v) { elbowAngle = v; refresh() }
                    } else {
                        val v = if (idx == 2) "롱" else "숏"
                        if (elbowType != v) { elbowType = v; refresh() }
                    }
                }
            }
            TAB_FLANGE -> {
                val cls = listOf("150", "300")
                items = cls.map { Loc.f(R.string.flange_class_n, it) to (asmeFlangeClass == it) }
                onClick = { idx ->
                    val v = cls[idx]
                    if (asmeFlangeClass != v) { asmeFlangeClass = v; refresh() }
                }
            }
            else -> {}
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
        if (standard == "JIS" && tab == TAB_FITTING && fitFamily == "BW") {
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

    private fun sizeChipLabel(v: Int): String =
        if (standard == "ASME") "${AsmeRepository.nps(v)}\"" else v.toString()

    private fun rebuildSizeChips(available: List<Int>) {
        val list = filteredSizesForChips(available)
        sizeChips.removeAllViews()
        val sel = selectedSize()
        list.forEach { v ->
            val chip = makeChip(sizeChipLabel(v), v == sel) {
                if (selectedSize() != v) {
                    selectSize(v)
                    refresh()
                }
            }
            sizeChips.addView(chip)
        }
        if (list.contains(sel)) {
            // 선택된 칩이 보이도록 스크롤
            sizeScroll.post {
                val idx = list.indexOf(sel)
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
            val key = parts[1]
            val label = labelFromKey(key)
            val tv = makeChip("★ $label", false) {
                applyStateKey(key)
                AppState.standard = standard
                uboltVisible = false
                sizeQuery = ""
                sizeSearch.setText("")
                ensureValidState()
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
        btnFav.text = Loc.s(if (exists) R.string.fav_added else R.string.fav_add)
        btnFav.contentDescription = Loc.s(if (exists) R.string.fav_remove_desc else R.string.fav_add_desc)
    }

    // ================================================================ 상태 문자열 (즐겨찾기)
    private fun stateKey(): String = listOf(
        tab, pipeGroup, sppStd, stpgSch, stsSch, pvcType, pvcPn,
        elbowFamily, elbowAngle, elbowType,
        fitFamily, fitType, fitSub, branchSize, smallSize, flangeK, size,
        standard, asmeSize, asmeGroup, asmeCsSch, asmeSsSch, asmeFlangeClass
    ).joinToString("|")

    private fun applyStateKey(key: String) {
        val p = key.split("|")
        if (p.size < 17) return
        try {
            tab = p[0].toInt(); pipeGroup = p[1]; sppStd = p[2]; stpgSch = p[3]; stsSch = p[4]
            pvcType = p[5]; pvcPn = p[6]; elbowFamily = p[7]; elbowAngle = p[8]; elbowType = p[9]
            fitFamily = p[10]; fitType = p[11]; fitSub = p[12]; branchSize = p[13].toInt()
            smallSize = p[14].toInt(); flangeK = p[15]; size = p[16].toInt()
            if (p.size >= 23) {
                standard = if (p[17] == "ASME") "ASME" else "JIS"
                asmeSize = p[18].toInt(); asmeGroup = p[19]; asmeCsSch = p[20]; asmeSsSch = p[21]; asmeFlangeClass = p[22]
            } else {
                standard = "JIS"
            }
        } catch (_: NumberFormatException) {
            // 무시
        }
    }

    /** 저장된 즐겨찾기 키로 현재 언어의 라벨을 만든다 (1.0.3의 17토큰 키도 그대로 읽는다). */
    private fun labelFromKey(key: String): String {
        val snapTab = tab; val snapPipeGroup = pipeGroup; val snapSpp = sppStd; val snapStpg = stpgSch; val snapSts = stsSch
        val snapPvcType = pvcType; val snapPvcPn = pvcPn; val snapEF = elbowFamily; val snapEA = elbowAngle; val snapET = elbowType
        val snapFF = fitFamily; val snapFT = fitType; val snapFS = fitSub; val snapBS = branchSize; val snapSS = smallSize
        val snapFK = flangeK; val snapSize = size; val snapStd = standard; val snapAS = asmeSize; val snapAG = asmeGroup
        val snapC = asmeCsSch; val snapS = asmeSsSch; val snapFC = asmeFlangeClass
        applyStateKey(key)
        val label = stateLabel()
        tab = snapTab; pipeGroup = snapPipeGroup; sppStd = snapSpp; stpgSch = snapStpg; stsSch = snapSts
        pvcType = snapPvcType; pvcPn = snapPvcPn; elbowFamily = snapEF; elbowAngle = snapEA; elbowType = snapET
        fitFamily = snapFF; fitType = snapFT; fitSub = snapFS; branchSize = snapBS; smallSize = snapSS
        flangeK = snapFK; size = snapSize; standard = snapStd; asmeSize = snapAS; asmeGroup = snapAG
        asmeCsSch = snapC; asmeSsSch = snapS; asmeFlangeClass = snapFC
        return label
    }

    private fun stateLabel(): String {
        if (standard == "ASME") {
            val nps = AsmeRepository.nps(asmeSize)
            return when (tab) {
                TAB_PIPE -> Loc.f(
                    R.string.fav_pipe_asme,
                    Loc.s(if (asmeGroup == "SS") R.string.asme_ss_name else R.string.asme_cs_name),
                    nps, if (asmeGroup == "SS") asmeSsSch else asmeCsSch
                )
                TAB_ELBOW -> Loc.f(R.string.fav_elbow_asme, nps, elbowAngle, typeLabel(elbowType))
                TAB_FITTING -> Loc.f(R.string.fav_fit_asme, nps, Loc.s(R.string.tab_fitting))
                else -> Loc.f(R.string.fav_flange_asme, asmeFlangeClass, nps)
            }
        }
        val sz = if (isPvcContext()) "${size}mm" else "${size}A"
        return when (tab) {
            TAB_PIPE -> when (pipeGroup) {
                "SPPG" -> Loc.f(R.string.fav_pipe_spp, if (sppStd == "KS D 3507") "SPP" else "SGP", sz)
                "STPG" -> Loc.f(R.string.fav_pipe_stpg, "STPG", sz, stpgSch)
                "STS" -> Loc.f(R.string.fav_pipe_sts, "STS", sz, stsSch)
                else -> Loc.f(R.string.fav_pipe_pvc, if (pvcType == "VP") pvcPn else pvcType, sz)
            }
            TAB_ELBOW -> when (elbowFamily) {
                "BW" -> Loc.f(R.string.fav_elbow, sz, elbowAngle, typeLabel(elbowType))
                "PVC" -> Loc.f(R.string.fav_elbow_pvc, "${size}", elbowAngle)
                else -> Loc.f(R.string.fav_elbow_sw, sz, elbowAngle)
            }
            TAB_FITTING -> when (fitFamily) {
                "BW" -> when (fitType) {
                    "티" -> if (fitSub == "이경") Loc.f(R.string.fav_fit_tee_red, "${size}", "${branchSize}")
                    else Loc.f(R.string.fav_fit_tee_eq, sz)
                    "레듀샤" -> Loc.f(R.string.fav_fit_red, fitSubLabel(fitSub), "${size}", "${smallSize}")
                    else -> Loc.f(R.string.fav_fit_cap, sz)
                }
                "PVC" -> Loc.f(R.string.fav_fit_pvc, fitTypeLabel(fitType), "${size}mm")
                else -> Loc.f(R.string.fav_fit_sw, fitTypeLabel(fitType), sz)
            }
            else -> Loc.f(R.string.fav_flange, flangeK, "$size")
        }
    }

    // ================================================================ 화면 갱신
    private fun refresh() {
        tabPipe.isSelected = tab == TAB_PIPE
        tabElbow.isSelected = tab == TAB_ELBOW
        tabFitting.isSelected = tab == TAB_FITTING
        tabFlange.isSelected = tab == TAB_FLANGE
        rebuildStdChips()

        ensureValidState()
        rebuildGroupChips()
        rebuildOptionChips()
        rebuildBranchChips()

        val available = currentSizes()
        rebuildSizeChips(available)
        refreshFavorites()

        if (standard == "ASME") {
            val p = AsmeRepository.pipe(asmeSize)
            if (p != null) sizeLabel.text = Loc.f(R.string.size_label_asme, p.nps, Units.len(p.odMm))
        } else if (isPvcContext()) {
            sizeLabel.text = Loc.f(R.string.size_label_mm, "$size")
        } else {
            sizeLabel.text = Loc.f(R.string.size_label_a, "$size", PipeRepository.steelB(size))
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
        val showButton = standard == "JIS" && tab == TAB_PIPE && pipeGroup != "PVC" && size <= 100 && PipeRepository.ubolts.containsKey(size)
        if (!showButton) {
            btnUbolt.visibility = View.GONE
            uboltCard.visibility = View.GONE
            return
        }
        btnUbolt.visibility = View.VISIBLE
        btnUbolt.isSelected = uboltVisible
        btnUbolt.text = Loc.s(if (uboltVisible) R.string.ubolt_hide else R.string.ubolt_show)
        if (!uboltVisible) {
            uboltCard.visibility = View.GONE
            return
        }
        val u = PipeRepository.ubolts[size] ?: return
        uboltCard.visibility = View.VISIBLE
        uboltRows.removeAllViews()
        val header = TextView(this).apply {
            text = Loc.f(R.string.ubolt_header, "$size", Units.len(PipeRepository.steelOd(size)))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.navy))
            setPadding(0, 0, 0, (6 * dp).toInt())
        }
        uboltRows.addView(header)
        val lines = listOf(
            Loc.f(R.string.ubolt_thread, u.thread),
            Loc.f(R.string.ubolt_r, Units.len(u.r)),
            Loc.f(R.string.ubolt_h, Units.len(u.h)),
            Loc.f(R.string.ubolt_e, Units.len(u.e)),
            Loc.s(R.string.ubolt_note)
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

    private fun noSpec(title: String, subtitle: String, msg: String, source: String, asme: Boolean = standard == "ASME"): UiModel {
        return UiModel(
            title = title,
            subtitle = subtitle,
            diagram = Diagram(mode = DiagramMode.NONE, noSpecMsg = msg),
            rows = listOf(
                Loc.s(R.string.row_status) to Loc.s(R.string.no_spec_title),
                Loc.s(R.string.row_guide) to Loc.s(if (asme) R.string.no_spec_body_asme else R.string.no_spec_body)
            ),
            source = source
        )
    }

    private fun mm(v: Double): String = Units.len(v)

    private fun carbonWeight(od: Double, t: Double): Double = 0.02466 * t * (od - t)
    private fun stsWeight(od: Double, t: Double): Double = 0.02491 * t * (od - t)
    private fun pvcWeight(od: Double, id: Double): Double =
        (PI / 4.0) * (od * od - id * id) * 0.00143

    private fun buildModel(): UiModel {
        if (standard == "ASME") {
            return when (tab) {
                TAB_PIPE -> buildAsmePipeModel()
                TAB_ELBOW -> buildAsmeElbowModel()
                TAB_FITTING -> buildAsmeFittingModel()
                else -> buildAsmeFlangeModel()
            }
        }
        return when (tab) {
            TAB_PIPE -> buildPipeModel()
            TAB_ELBOW -> buildElbowModel()
            TAB_FITTING -> buildFittingModel()
            else -> buildFlangeModel()
        }
    }

    // ================================================================ ASME/ANSI 모델 (1.0.4)
    private fun asmePipeDiagramNote(wKgM: Double): String =
        Loc.f(R.string.note_unit_weight, Units.kgM2(wKgM))

    private fun buildAsmePipeModel(): UiModel {
        val p = AsmeRepository.pipe(asmeSize)
        val nps = AsmeRepository.nps(asmeSize)
        val isSS = asmeGroup == "SS"
        val sch = if (isSS) asmeSsSch else asmeCsSch
        val std = if (isSS) "ASME B36.19M" else "ASME B36.10M"
        val groupName = Loc.s(if (isSS) R.string.asme_ss_name else R.string.asme_cs_name)
        val title = Loc.f(R.string.asme_pipe_title, nps, groupName, sch)
        val subtitle = "$std · $sch"
        if (p == null) return noSpec(title, subtitle, Loc.f(R.string.asme_pipe_no, nps, sch, std), Loc.f(R.string.src_ref, "$std Table 2.1"), asme = true)
        val w = AsmeRepository.wallOf(p, asmeGroup, sch)
            ?: return noSpec(title, subtitle, Loc.f(R.string.asme_pipe_no, nps, sch, std), Loc.f(R.string.src_ref, "$std Table 2.1"), asme = true)
        val idMm = p.odMm - 2.0 * w.tMm
        return UiModel(
            title = title,
            subtitle = subtitle,
            diagram = Diagram(
                mode = DiagramMode.PIPE,
                d1 = Units.conv(p.odMm), d2 = Units.conv(idMm), t = Units.conv(w.tMm),
                note = asmePipeDiagramNote(w.wKgM)
            ),
            rows = listOf(
                Loc.s(R.string.row_nominal) to Loc.f(R.string.asme_nps_val, nps),
                Loc.s(R.string.row_od) to Units.len2(p.odMm),
                Loc.s(R.string.row_wt) to Units.len2(w.tMm),
                Loc.s(R.string.row_id) to Units.len2(idMm),
                Loc.s(R.string.row_unit_weight) to Units.kgM2(w.wKgM),
                Loc.s(R.string.row_standard) to "$std · $sch"
            ),
            source = Loc.f(if (isSS) R.string.asme_pipe_src_ss else R.string.asme_pipe_src_cs) + "\n" + Loc.s(R.string.info_source_drawing)
        )
    }

    private fun buildAsmeElbowModel(): UiModel {
        val e = AsmeRepository.elbow(asmeSize)
        val nps = AsmeRepository.nps(asmeSize)
        val long = elbowType == "롱"
        val typeName = typeLabel(elbowType)
        val title = Loc.f(R.string.asme_elbow_title, nps, elbowAngle, typeName)
        val subtitle = Loc.f(R.string.asme_elbow_sub, typeName)
        val srcRef = Loc.f(R.string.src_ref, "ASME B16.9-2018")
        if (e == null) return noSpec(title, subtitle, Loc.f(R.string.asme_elbow_no, nps), srcRef, asme = true)
        val od = e.odMm
        return when (elbowAngle) {
            "90" -> {
                val h = if (long) e.lr90Mm else e.sr90Mm
                if (h == null) {
                    val msg = if (long) Loc.f(R.string.asme_elbow_no, nps) else Loc.f(R.string.asme_elbow_no_sr90, nps)
                    return noSpec(title, subtitle, msg, Loc.f(R.string.src_ref, "ASME B16.9-2018 Table 6.1-4"), asme = true)
                }
                val table = if (long) "Table 6.1-1 (LR)" else "Table 6.1-4 (SR)"
                UiModel(
                    title, subtitle,
                    Diagram(mode = DiagramMode.ELBOW90, d1 = Units.conv(od), a = Units.conv(h), rMm = Units.conv(h)),
                    listOf(
                        Loc.s(R.string.row_nominal) to Loc.f(R.string.asme_nps_val, nps),
                        Loc.s(R.string.row_od_d) to Units.len2(od),
                        Loc.s(R.string.row_center_end_f) to Units.len2(h),
                        Loc.s(R.string.row_radius_f) to Units.len2(h),
                        Loc.s(R.string.row_standard) to "ASME B16.9-2018 $table"
                    ),
                    Loc.f(R.string.asme_elbow_src90, typeName) + "\n" + Loc.s(R.string.info_source_drawing)
                )
            }
            "45" -> {
                if (!long) return noSpec(title, subtitle, Loc.f(R.string.asme_elbow_no_sr45, nps), Loc.f(R.string.src_ref, "ASME B16.9-2018 Table 6.1-1"), asme = true)
                val h = e.lr45Mm
                val r = e.lr90Mm
                UiModel(
                    title, subtitle,
                    Diagram(mode = DiagramMode.ELBOW45, d1 = Units.conv(od), a = Units.conv(h), rMm = Units.conv(r)),
                    listOf(
                        Loc.s(R.string.row_nominal) to Loc.f(R.string.asme_nps_val, nps),
                        Loc.s(R.string.row_od_d) to Units.len2(od),
                        Loc.s(R.string.row_center_end_h) to Units.len2(h),
                        Loc.s(R.string.row_radius) to Units.len2(r),
                        Loc.s(R.string.row_standard) to "ASME B16.9-2018 Table 6.1-1"
                    ),
                    Loc.f(R.string.asme_elbow_src45, typeName) + "\n" + Loc.s(R.string.info_source_drawing)
                )
            }
            else -> noSpec(title, subtitle, Loc.f(R.string.asme_elbow_no, nps), srcRef, asme = true)
        }
    }

    private fun buildAsmeFittingModel(): UiModel {
        val nps = AsmeRepository.nps(asmeSize)
        val title = Loc.f(R.string.asme_fit_title, nps, fitTypeLabel(fitType))
        val subtitle = "ASME B16.9"
        return noSpec(title, subtitle, Loc.s(R.string.asme_fit_no_msg), Loc.f(R.string.src_ref, "ASME B16.9"), asme = true)
    }

    private fun buildAsmeFlangeModel(): UiModel {
        val nps = AsmeRepository.nps(asmeSize)
        val title = Loc.f(R.string.asme_flange_title, nps, asmeFlangeClass)
        val subtitle = Loc.f(R.string.asme_flange_sub, asmeFlangeClass)
        val f = AsmeRepository.flange(asmeFlangeClass, asmeSize)
            ?: return noSpec(title, subtitle, Loc.f(R.string.asme_flange_no, nps, asmeFlangeClass), Loc.f(R.string.src_ref, "ASME B16.5"), asme = true)
        val pipeOd = AsmeRepository.pipe(asmeSize)?.odMm ?: 0.0
        val wrench = AsmeRepository.wrench[f.bolt]
        val rows = mutableListOf(
            Loc.s(R.string.row_nominal) to Loc.f(R.string.asme_nps_val, nps),
            Loc.s(R.string.row_od_d) to Units.len2(f.odMm),
            Loc.s(R.string.row_pcd_c) to Units.len2(f.pcdMm),
            Loc.s(R.string.row_bolt_count) to Loc.f(R.string.bolt_count_val, f.n),
            Loc.s(R.string.row_bolt_dia) to Loc.f(R.string.bolt_dia_val, f.bolt, Units.len2(f.boltMm)),
            Loc.s(R.string.row_bolt_holes) to Loc.f(R.string.bolt_holes_val, f.n, Units.len2(f.holeMm)),
            Loc.s(R.string.row_flange_thick) to Units.len2(f.tfMm)
        )
        if (wrench != null) {
            rows.add(Loc.s(R.string.row_nut_af) to Loc.f(R.string.nut_af_val, wrench.af, Units.len2(wrench.afMm)))
        }
        rows.add(Loc.s(R.string.row_standard) to "ASME B16.5 Class $asmeFlangeClass")
        return UiModel(
            title, subtitle,
            Diagram(
                mode = DiagramMode.FLANGE,
                d1 = Units.conv(f.odMm), d2 = Units.conv(f.pcdMm), d3 = Units.conv(pipeOd),
                h = Units.conv(f.holeMm), t = Units.conv(f.tfMm), n = f.n
            ),
            rows,
            Loc.f(R.string.asme_flange_src, asmeFlangeClass) + "\n" + Loc.s(R.string.info_source_drawing)
        )
    }

    // ================================================================ JIS/KS 모델
    private fun buildPipeModel(): UiModel {
        val b = PipeRepository.steelB(size)
        return when (pipeGroup) {
            "SPPG" -> {
                val isKs = sppStd == "KS D 3507"
                val std = if (isKs) "KS D 3507 SPP" else "JIS G 3452 SGP"
                val mat = if (isKs) "SPP" else "SGP"
                val title = Loc.f(R.string.pipe_title_spp, "$size", mat)
                val subtitle = "$mat · $std"
                val t = if (isKs) PipeRepository.spp[size] else PipeRepository.sgp[size]
                if (t == null) {
                    val msg = if (!isKs && size == 600) Loc.s(R.string.spp_no_sgp600)
                    else Loc.f(R.string.spp_no_size, "$size", std)
                    return noSpec(title, subtitle, msg, Loc.f(R.string.src_ref, std))
                }
                val od = PipeRepository.steelOd(size)
                val id = od - 2 * t
                val w = carbonWeight(od, t)
                return UiModel(
                    title = title,
                    subtitle = subtitle,
                    diagram = Diagram(mode = DiagramMode.PIPE, d1 = Units.conv(od), d2 = Units.conv(id), t = Units.conv(t), note = asmePipeDiagramNote(w)),
                    rows = listOf(
                        Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", b),
                        Loc.s(R.string.row_od) to mm(od),
                        Loc.s(R.string.row_t) to mm(t),
                        Loc.s(R.string.row_id) to mm(id),
                        Loc.s(R.string.row_unit_weight) to Units.kgM2(w),
                        Loc.s(R.string.row_standard) to std
                    ),
                    source = Loc.s(R.string.info_source_steel) + "\n" + Loc.s(R.string.info_source_drawing)
                )
            }
            "STPG" -> {
                val title = Loc.f(R.string.pipe_title_stpg, "$size", stpgSch)
                val subtitle = "STPG · KS D 3562 / JIS G 3454 · $stpgSch"
                val t = PipeRepository.stpg[stpgSch]?.get(size)
                if (t == null) {
                    return noSpec(title, subtitle, Loc.f(R.string.stpg_no_size, "$size", stpgSch), Loc.f(R.string.src_ref, "JIS G 3454 / KS D 3562"))
                }
                val od = PipeRepository.steelOd(size)
                val id = od - 2 * t
                val w = carbonWeight(od, t)
                return UiModel(
                    title = title,
                    subtitle = subtitle,
                    diagram = Diagram(mode = DiagramMode.PIPE, d1 = Units.conv(od), d2 = Units.conv(id), t = Units.conv(t), note = asmePipeDiagramNote(w)),
                    rows = listOf(
                        Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", b),
                        Loc.s(R.string.row_od) to mm(od),
                        Loc.s(R.string.row_t) to mm(t),
                        Loc.s(R.string.row_id) to mm(id),
                        Loc.s(R.string.row_unit_weight) to Units.kgM2(w),
                        Loc.s(R.string.row_standard) to "JIS G 3454 / KS D 3562 · $stpgSch"
                    ),
                    source = Loc.s(R.string.info_source_steel) + "\n" + Loc.s(R.string.info_source_drawing)
                )
            }
            "STS" -> {
                val title = Loc.f(R.string.pipe_title_sts, "$size", stsSch)
                val subtitle = "STS(SUS) · JIS G 3459 · $stsSch"
                val t = PipeRepository.sts[stsSch]?.get(size)
                if (t == null) {
                    val msg = if (stsSch == "Sch 5S" || stsSch == "Sch 10S" || stsSch == "Sch 20S")
                        Loc.f(R.string.sts_no_small, stsSch)
                    else Loc.f(R.string.sts_no_size, "$size", stsSch)
                    return noSpec(title, subtitle, msg, Loc.f(R.string.src_ref, "JIS G 3459"))
                }
                val od = PipeRepository.steelOd(size)
                val id = od - 2 * t
                val w = stsWeight(od, t)
                return UiModel(
                    title = title,
                    subtitle = subtitle,
                    diagram = Diagram(mode = DiagramMode.PIPE, d1 = Units.conv(od), d2 = Units.conv(id), t = Units.conv(t), note = asmePipeDiagramNote(w)),
                    rows = listOf(
                        Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", b),
                        Loc.s(R.string.row_od) to mm(od),
                        Loc.s(R.string.row_t) to mm(t),
                        Loc.s(R.string.row_id) to mm(id),
                        Loc.s(R.string.row_unit_weight) to Units.kgM2(w),
                        Loc.s(R.string.row_standard) to "JIS G 3459 SUS-TP · $stsSch"
                    ),
                    source = Loc.s(R.string.info_source_sts) + "\n" + Loc.s(R.string.info_source_drawing)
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
                title = "VP $size · $pvcPn"
                subtitle = Loc.f(R.string.pvc_sub_vp, pvcPn)
                if (d <= 0.0 || t <= 0.0) {
                    return noSpec(title, subtitle, Loc.f(R.string.pvc_no_vp, pvcPn, "$size"), Loc.f(R.string.src_ref, "KS M 3401:2021"))
                }
            }
            "VG1" -> {
                val r = PipeRepository.vg1[size]
                    ?: return noSpec("VG1 $size", Loc.s(R.string.pvc_sub_vg1), Loc.f(R.string.pvc_no_grade, "KS M 3404:2009 VG1", "$size"), Loc.f(R.string.src_ref, "KS M 3404:2009"))
                d = r.d; t = r.t
                title = "VG1 $size"
                subtitle = Loc.s(R.string.pvc_sub_vg1)
            }
            "VG2" -> {
                val r = PipeRepository.vg2[size]
                    ?: return noSpec("VG2 $size", Loc.s(R.string.pvc_sub_vg2), Loc.f(R.string.pvc_no_grade, "KS M 3404:2009 VG2", "$size"), Loc.f(R.string.src_ref, "KS M 3404:2009"))
                d = r.d; t = r.t
                title = "VG2 $size"
                subtitle = Loc.s(R.string.pvc_sub_vg2)
            }
            else -> {
                val r = PipeRepository.vu[size]
                    ?: return noSpec("VU $size", Loc.s(R.string.pvc_sub_vu), Loc.f(R.string.pvc_no_grade, "JIS K 6741 VU", "$size"), Loc.f(R.string.src_ref, "JIS K 6741:2016"))
                d = r.d; t = r.t
                title = "VU $size"
                subtitle = Loc.s(R.string.pvc_sub_vu)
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
            Loc.s(R.string.row_nominal) to Loc.f(R.string.size_label_mm, "$size"),
            Loc.s(R.string.row_od) to mm(d),
            Loc.s(R.string.row_t) to mm(t),
            Loc.s(R.string.row_id) to mm(id),
            Loc.s(R.string.row_unit_weight) to Units.kgM2(w),
            Loc.s(R.string.row_standard) to std
        )
        if (pvcType == "VP") rows.add(Loc.s(R.string.row_pressure) to pvcPn)
        return UiModel(
            title = title,
            subtitle = subtitle,
            diagram = Diagram(mode = DiagramMode.PIPE, d1 = Units.conv(d), d2 = Units.conv(id), t = Units.conv(t), note = asmePipeDiagramNote(w)),
            rows = rows,
            source = Loc.s(R.string.info_source_pvc) + "\n" + Loc.s(R.string.info_source_drawing)
        )
    }

    /** 표준 표 번호 표기: 한국어는 원문(表), 영문·힌디는 Table 로 바꾼다. */
    private fun t(s: String): String =
        if (AppState.lang == Loc.KO) s
        else s.replace("表", "Table ").replace(" (KS M 3402 대응)", " (KS M 3402)")

    // ---------------------------------------------------------------- 엘보 (JIS/KS)
    private fun buildElbowModel(): UiModel {
        return when (elbowFamily) {
            "BW" -> {
                val b = PipeRepository.steelB(size)
                val typeName = typeLabel(elbowType)
                val title = Loc.f(R.string.elbow_title, "$size", elbowAngle, typeName)
                val subtitle = Loc.f(R.string.elbow_sub, typeName)
                val e = PipeRepository.elbows[size]
                    ?: return noSpec(title, subtitle, Loc.f(R.string.elbow_no_spec, "$size"), Loc.f(R.string.src_ref, t("JIS B 2311:2015 表7 / JIS B 2312:2015 表10")))
                val long = elbowType == "롱"
                val od = e.od
                return when (elbowAngle) {
                    "90" -> {
                        val f = if (long) e.fL else e.fS
                        if (f == null) return noSpec(title, subtitle, Loc.f(R.string.elbow_no_short90, "$size"), Loc.f(R.string.src_ref, t("JIS B 2312:2015 表10")))
                        UiModel(
                            title, subtitle,
                            Diagram(mode = DiagramMode.ELBOW90, d1 = Units.conv(od), a = Units.conv(f), rMm = Units.conv(f)),
                            listOf(
                                Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", b),
                                Loc.s(R.string.row_od_d) to mm(od),
                                Loc.s(R.string.row_center_end_f) to mm(f),
                                Loc.s(R.string.row_radius_f) to mm(f),
                                Loc.s(R.string.row_standard) to t("JIS B 2311:2015 表7 / B 2312:2015 表10")
                            ),
                            Loc.f(R.string.elbow_src90, typeName) + "\n" + Loc.s(R.string.info_source_drawing)
                        )
                    }
                    "45" -> {
                        val h = if (long) e.hL else e.hS
                        val r = if (long) e.fL else e.fS
                        if (h == null || r == null) return noSpec(title, subtitle, Loc.f(R.string.elbow_no_short45, "$size"), Loc.f(R.string.src_ref, t("JIS B 2312:2015 表10")))
                        UiModel(
                            title, subtitle,
                            Diagram(mode = DiagramMode.ELBOW45, d1 = Units.conv(od), a = Units.conv(h), rMm = Units.conv(r)),
                            listOf(
                                Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", b),
                                Loc.s(R.string.row_od_d) to mm(od),
                                Loc.s(R.string.row_center_end_h) to mm(h),
                                Loc.s(R.string.row_radius) to mm(r),
                                Loc.s(R.string.row_standard) to t("JIS B 2311:2015 表7 / B 2312:2015 表10")
                            ),
                            Loc.f(R.string.elbow_src45, typeName) + "\n" + Loc.s(R.string.info_source_drawing)
                        )
                    }
                    else -> {
                        val p = if (long) e.pL else e.pS
                        val k = if (long) e.kL else e.kS
                        val r = if (long) e.fL else e.fS
                        if (p == null || k == null || r == null) return noSpec(title, subtitle, Loc.f(R.string.elbow_no_180, "$size"), Loc.f(R.string.src_ref, t("JIS B 2312:2015 表10")))
                        UiModel(
                            title, subtitle,
                            Diagram(mode = DiagramMode.ELBOW180, d1 = Units.conv(od), a = Units.conv(p), b = Units.conv(k)),
                            listOf(
                                Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", b),
                                Loc.s(R.string.row_od_d) to mm(od),
                                Loc.s(R.string.row_center_center_p) to mm(p),
                                Loc.s(R.string.row_back_end_k) to mm(k),
                                Loc.s(R.string.row_radius_p2) to mm(p / 2.0),
                                Loc.s(R.string.row_standard) to t("JIS B 2312:2015 表10")
                            ),
                            Loc.f(R.string.elbow_src180, typeName) + "\n" + Loc.s(R.string.info_source_drawing)
                        )
                    }
                }
            }
            "PVC" -> {
                val title = Loc.f(R.string.pvc_elbow_title, "$size", elbowAngle)
                val subtitle = Loc.s(R.string.pvc_elbow_sub)
                val r = PipeRepository.pvcFit[size]
                    ?: return noSpec(title, subtitle, Loc.f(R.string.pvc_elbow_no, "$size"), Loc.f(R.string.src_ref, t("JIS K 6743:2016 表11·表12")))
                return if (elbowAngle == "90") {
                    UiModel(
                        title, subtitle,
                        Diagram(mode = DiagramMode.PVC_ELBOW90, d1 = Units.conv(r.d), a = Units.conv(r.h90), b = Units.conv(r.socketDepth), c = Units.conv(r.socketBore), rMm = Units.conv(r.h90)),
                        listOf(
                            Loc.s(R.string.row_nominal) to Loc.f(R.string.size_label_mm, "$size"),
                            Loc.s(R.string.row_od_d2) to mm(r.d),
                            Loc.s(R.string.row_center_end_h) to mm(r.h90),
                            Loc.s(R.string.row_socket_depth) to mm(r.socketDepth),
                            Loc.s(R.string.row_socket_bore) to mm(r.socketBore),
                            Loc.s(R.string.row_standard) to t("JIS K 6743:2016 表11 (KS M 3402 대응)")
                        ),
                        Loc.s(R.string.pvc_elbow_src90) + "\n" + Loc.s(R.string.info_source_drawing)
                    )
                } else {
                    val h = r.h45
                        ?: return noSpec(title, subtitle, Loc.s(R.string.pvc_elbow_no45), Loc.f(R.string.src_ref, t("JIS K 6743:2016 表12")))
                    UiModel(
                        title, subtitle,
                        Diagram(mode = DiagramMode.PVC_ELBOW45, d1 = Units.conv(r.d), a = Units.conv(h), b = Units.conv(r.socketDepth), c = Units.conv(r.socketBore), rMm = Units.conv(h / 0.41421356)),
                        listOf(
                            Loc.s(R.string.row_nominal) to Loc.f(R.string.size_label_mm, "$size"),
                            Loc.s(R.string.row_od_d2) to mm(r.d),
                            Loc.s(R.string.row_center_end_h) to mm(h),
                            Loc.s(R.string.row_socket_depth) to mm(r.socketDepth),
                            Loc.s(R.string.row_socket_bore) to mm(r.socketBore),
                            Loc.s(R.string.row_standard) to t("JIS K 6743:2016 表12 (KS M 3402 대응)")
                        ),
                        Loc.s(R.string.pvc_elbow_src45) + "\n" + Loc.s(R.string.info_source_drawing)
                    )
                }
            }
            else -> {
                val title = Loc.f(R.string.sw_elbow_title, "$size", elbowAngle)
                val subtitle = Loc.s(R.string.sw_elbow_sub)
                val s = PipeRepository.sw[size]
                    ?: return noSpec(title, subtitle, Loc.f(R.string.sw_elbow_no, "$size"), Loc.f(R.string.src_ref, t("JIS B 2316:2017 表5")))
                return if (elbowAngle == "90") {
                    UiModel(
                        title, subtitle,
                        Diagram(mode = DiagramMode.SW_ELBOW90, d1 = Units.conv(s.o90), d2 = Units.conv(s.s), a = Units.conv(s.g90), b = Units.conv(s.depth), c = Units.conv(s.l90), rMm = Units.conv(s.o90)),
                        listOf(
                            Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", PipeRepository.steelB(size)),
                            Loc.s(R.string.row_applied_od) to mm(s.od),
                            Loc.s(R.string.row_socket_id_s) to mm(s.s),
                            Loc.s(R.string.row_socket_depth_c) to mm(s.depth),
                            Loc.s(R.string.row_center_socket_g) to mm(s.g90),
                            Loc.s(R.string.row_center_end_l_ref) to mm(s.l90),
                            Loc.s(R.string.row_socket_od_o) to mm(s.o90),
                            Loc.s(R.string.row_standard) to t("JIS B 2316:2017 表5 Sch80")
                        ),
                        Loc.s(R.string.sw_src90) + "\n" + Loc.s(R.string.info_source_drawing)
                    )
                } else {
                    UiModel(
                        title, subtitle,
                        Diagram(mode = DiagramMode.SW_ELBOW45, d1 = Units.conv(s.o90), d2 = Units.conv(s.s), a = Units.conv(s.h45), b = Units.conv(s.depth), c = Units.conv(s.l45), rMm = Units.conv(s.o90)),
                        listOf(
                            Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", PipeRepository.steelB(size)),
                            Loc.s(R.string.row_applied_od) to mm(s.od),
                            Loc.s(R.string.row_socket_id_s) to mm(s.s),
                            Loc.s(R.string.row_socket_depth_c) to mm(s.depth),
                            Loc.s(R.string.row_center_socket_h) to mm(s.h45),
                            Loc.s(R.string.row_center_end_l_ref) to mm(s.l45),
                            Loc.s(R.string.row_socket_od_o) to mm(s.o90),
                            Loc.s(R.string.row_standard) to t("JIS B 2316:2017 表5 Sch80")
                        ),
                        Loc.s(R.string.sw_src45) + "\n" + Loc.s(R.string.info_source_drawing)
                    )
                }
            }
        }
    }

    // ---------------------------------------------------------------- 이음쇠 (JIS/KS)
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
            val title = Loc.f(R.string.tee_red_title, "$size", "$branchSize")
            val subtitle = Loc.s(R.string.tee_red_sub)
            val list = PipeRepository.teesReducing.filter { it.main == size }
            if (list.isEmpty()) {
                return noSpec(title, subtitle, Loc.f(R.string.tee_no_red, "$size"), Loc.f(R.string.src_ref, t("JIS B 2312:2015 表14")))
            }
            val row = list.firstOrNull { it.branch == branchSize } ?: list.first()
            return UiModel(
                title = Loc.f(R.string.tee_red_title, "$size", "${row.branch}"),
                subtitle = subtitle,
                diagram = Diagram(mode = DiagramMode.TEE, d1 = Units.conv(row.d1), d3 = Units.conv(row.d2), a = Units.conv(row.c), b = Units.conv(row.m)),
                rows = listOf(
                    Loc.s(R.string.row_nominal) to "${size}×${row.branch}A",
                    Loc.s(R.string.row_main_od) to mm(row.d1),
                    Loc.s(R.string.row_branch_od) to mm(row.d2),
                    Loc.s(R.string.row_center_end_c_main) to mm(row.c),
                    Loc.s(R.string.row_center_end_m_branch) to mm(row.m),
                    Loc.s(R.string.row_c_plus_c) to mm(row.c * 2),
                    Loc.s(R.string.row_standard) to t("JIS B 2312:2015 表14")
                ),
                source = Loc.s(R.string.tee_red_src) + "\n" + Loc.s(R.string.info_source_drawing)
            )
        } else {
            val title = Loc.f(R.string.tee_eq_title, "$size")
            val subtitle = Loc.s(R.string.tee_eq_sub)
            val row = PipeRepository.teesEqual[size]
                ?: return noSpec(title, subtitle, Loc.f(R.string.tee_no_eq, "$size"), Loc.f(R.string.src_ref, t("JIS B 2312:2015 表13")))
            return UiModel(
                title, subtitle,
                Diagram(mode = DiagramMode.TEE, d1 = Units.conv(row.od), d3 = Units.conv(row.od), a = Units.conv(row.c), b = Units.conv(row.c)),
                listOf(
                    Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", b),
                    Loc.s(R.string.row_od_d) to mm(row.od),
                    Loc.s(R.string.row_center_end_cm) to mm(row.c),
                    Loc.s(R.string.row_c_plus_c) to mm(row.c * 2),
                    Loc.s(R.string.row_standard) to t("JIS B 2312:2015 表13")
                ),
                Loc.s(R.string.tee_eq_src) + "\n" + Loc.s(R.string.info_source_drawing)
            )
        }
    }

    private fun buildReducerModel(): UiModel {
        val ecc = fitSub == "편심"
        val subName = fitSubLabel(fitSub)
        val title = Loc.f(R.string.red_title, "$size", "$smallSize", subName)
        val subtitle = Loc.s(R.string.red_sub)
        val list = PipeRepository.reducers.filter { it.big == size }
        if (list.isEmpty()) {
            return noSpec(title, subtitle, Loc.f(R.string.red_no, "$size"), Loc.f(R.string.src_ref, t("JIS B 2312:2015 表12")))
        }
        val row = list.firstOrNull { it.small == smallSize } ?: list.first()
        val e = (row.d1 - row.d2) / 2.0
        val rows = mutableListOf(
            Loc.s(R.string.row_nominal) to "${size}×${row.small}A",
            Loc.s(R.string.row_big_od_d1) to mm(row.d1),
            Loc.s(R.string.row_small_od_d2) to mm(row.d2),
            Loc.s(R.string.row_length_h) to mm(row.h)
        )
        if (ecc) rows.add(Loc.s(R.string.row_ecc_e) to mm(e))
        rows.add(Loc.s(R.string.row_standard) to t("JIS B 2312:2015 表12"))
        return UiModel(
            title = Loc.f(R.string.red_title, "$size", "${row.small}", subName),
            subtitle = subtitle,
            diagram = Diagram(
                mode = if (ecc) DiagramMode.REDUCER_ECC else DiagramMode.REDUCER_CONC,
                d1 = Units.conv(row.d1), d2 = Units.conv(row.d2), a = Units.conv(row.h), b = Units.conv(e)
            ),
            rows = rows,
            source = Loc.f(R.string.red_src, subName, if (ecc) "Eccentric" else "Concentric") + "\n" + Loc.s(R.string.info_source_drawing)
        )
    }

    private fun buildCapModel(): UiModel {
        val b = PipeRepository.steelB(size)
        val title = Loc.f(R.string.cap_title, "$size")
        val subtitle = Loc.s(R.string.cap_sub)
        val row = PipeRepository.caps[size]
            ?: return noSpec(title, subtitle, Loc.f(R.string.cap_no, "$size"), Loc.f(R.string.src_ref, t("JIS B 2312:2015 表11")))
        val rows = mutableListOf(
            Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", b),
            Loc.s(R.string.row_od_d) to mm(row.od),
            Loc.s(R.string.row_length_e) to mm(row.e)
        )
        if (row.e1 != null && row.limit != null) {
            rows.add(Loc.s(R.string.row_length_e1) to mm(row.e1))
            rows.add(Loc.s(R.string.row_limit_t) to mm(row.limit))
        }
        rows.add(Loc.s(R.string.row_standard) to t("JIS B 2312:2015 表11"))
        return UiModel(
            title, subtitle,
            Diagram(mode = DiagramMode.CAP, d1 = Units.conv(row.od), a = Units.conv(row.e), b = Units.conv(row.e1 ?: 0.0)),
            rows,
            Loc.s(R.string.cap_src) + "\n" + Loc.s(R.string.info_source_drawing)
        )
    }

    private fun buildPvcFittingModel(): UiModel {
        val isTee = fitType == "티"
        val title = Loc.f(R.string.pvcf_title, "$size", fitTypeLabel(fitType))
        val subtitle = Loc.s(if (isTee) R.string.pvcf_sub_tee else R.string.pvcf_sub_sock)
        val r = PipeRepository.pvcFit[size]
            ?: return noSpec(title, subtitle, Loc.f(R.string.pvcf_no, "$size", fitTypeLabel(fitType)), Loc.f(R.string.src_ref, "JIS K 6743:2016"))
        return if (isTee) {
            UiModel(
                title, subtitle,
                Diagram(mode = DiagramMode.PVC_TEE, d1 = Units.conv(r.d), d3 = Units.conv(r.d), a = Units.conv(r.hTee), b = Units.conv(r.hTee), c = Units.conv(r.socketBore)),
                listOf(
                    Loc.s(R.string.row_nominal) to Loc.f(R.string.size_label_mm, "$size"),
                    Loc.s(R.string.row_od_d2) to mm(r.d),
                    Loc.s(R.string.row_center_end_h) to mm(r.hTee),
                    Loc.s(R.string.row_socket_depth) to mm(r.socketDepth),
                    Loc.s(R.string.row_socket_bore) to mm(r.socketBore),
                    Loc.s(R.string.row_standard) to t("JIS K 6743:2016 表13")
                ),
                Loc.s(R.string.pvcf_src_tee) + "\n" + Loc.s(R.string.info_source_drawing)
            )
        } else {
            UiModel(
                title, subtitle,
                Diagram(mode = DiagramMode.PVC_SOCKET, d1 = Units.conv(r.d), d2 = Units.conv(r.d), a = Units.conv(r.socketL), b = Units.conv(r.socketDepth), c = Units.conv(r.socketBore), e = Units.conv(r.gap)),
                listOf(
                    Loc.s(R.string.row_nominal) to Loc.f(R.string.size_label_mm, "$size"),
                    Loc.s(R.string.row_od_d2) to mm(r.d),
                    Loc.s(R.string.row_length_l) to mm(r.socketL),
                    Loc.s(R.string.row_socket_depth) to mm(r.socketDepth),
                    Loc.s(R.string.row_socket_bore) to mm(r.socketBore),
                    Loc.s(R.string.row_gap_z) to mm(r.gap),
                    Loc.s(R.string.row_standard) to t("JIS K 6743:2016 表8")
                ),
                Loc.s(R.string.pvcf_src_sock) + "\n" + Loc.s(R.string.info_source_drawing)
            )
        }
    }

    private fun buildSwFittingModel(): UiModel {
        val isTee = fitType == "티"
        val title = Loc.f(R.string.swf_title, "$size", Loc.s(if (isTee) R.string.fit_tee else R.string.fit_coupling))
        val subtitle = Loc.s(if (isTee) R.string.swf_sub_tee else R.string.swf_sub_sock)
        val s = PipeRepository.sw[size]
            ?: return noSpec(title, subtitle, Loc.f(R.string.swf_no, "$size", Loc.s(if (isTee) R.string.fit_tee else R.string.fit_coupling)), Loc.f(R.string.src_ref, "JIS B 2316:2017"))
        return if (isTee) {
            UiModel(
                title, subtitle,
                Diagram(mode = DiagramMode.SW_TEE, d1 = Units.conv(s.o90), d3 = Units.conv(s.o90), d2 = Units.conv(s.s), a = Units.conv(s.g90), b = Units.conv(s.g90), c = Units.conv(s.l90)),
                listOf(
                    Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", PipeRepository.steelB(size)),
                    Loc.s(R.string.row_applied_od) to mm(s.od),
                    Loc.s(R.string.row_socket_id_s) to mm(s.s),
                    Loc.s(R.string.row_socket_depth_c) to mm(s.depth),
                    Loc.s(R.string.row_center_socket_g) to mm(s.g90),
                    Loc.s(R.string.row_center_end_l_ref) to mm(s.l90),
                    Loc.s(R.string.row_socket_od_o) to mm(s.o90),
                    Loc.s(R.string.row_standard) to t("JIS B 2316:2017 表5 Sch80")
                ),
                Loc.s(R.string.sw_src90) + "\n" + Loc.s(R.string.info_source_drawing)
            )
        } else {
            UiModel(
                title, subtitle,
                Diagram(mode = DiagramMode.SW_SOCKET, d1 = Units.conv(s.couplingO), d2 = Units.conv(s.s), a = Units.conv(s.couplingL), b = Units.conv(s.depth), c = Units.conv(s.couplingE)),
                listOf(
                    Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", PipeRepository.steelB(size)),
                    Loc.s(R.string.row_od_o) to mm(s.couplingO),
                    Loc.s(R.string.row_length_l) to mm(s.couplingL),
                    Loc.s(R.string.row_socket_id_s) to mm(s.s),
                    Loc.s(R.string.row_socket_depth_c) to mm(s.depth),
                    Loc.s(R.string.row_coupling_e) to mm(s.couplingE),
                    Loc.s(R.string.row_standard) to t("JIS B 2316:2017 表6 Sch80")
                ),
                Loc.s(R.string.swf_src_sock) + "\n" + Loc.s(R.string.info_source_drawing)
            )
        }
    }

    // ---------------------------------------------------------------- 플랜지 (JIS/KS)
    private fun buildFlangeModel(): UiModel {
        val b = PipeRepository.steelB(size)
        val title = Loc.f(R.string.flange_title, "$size", flangeK)
        val subtitle = Loc.f(R.string.flange_sub, flangeK)
        val row = PipeRepository.flanges[flangeK]?.get(size)
            ?: return noSpec(title, subtitle, Loc.f(R.string.flange_no, "$size", flangeK), Loc.f(R.string.src_ref, "JIS B 2220:2012"))
        return UiModel(
            title, subtitle,
            Diagram(
                mode = DiagramMode.FLANGE,
                d1 = Units.conv(row.d), d2 = Units.conv(row.c), d3 = Units.conv(row.odPipe),
                h = Units.conv(row.h), t = Units.conv(row.t), n = row.n
            ),
            listOf(
                Loc.s(R.string.row_nominal) to Loc.f(R.string.nominal_a_val, "$size", b),
                Loc.s(R.string.row_od_d) to mm(row.d),
                Loc.s(R.string.row_pcd_c) to mm(row.c),
                Loc.s(R.string.row_bolt_holes) to Loc.f(R.string.bolt_holes_val, row.n, mm(row.h)),
                Loc.s(R.string.row_thickness_t) to mm(row.t),
                Loc.s(R.string.row_bolt_size) to row.bolt,
                Loc.s(R.string.row_pipe_od) to mm(row.odPipe),
                Loc.s(R.string.row_standard) to "JIS B 2220:2012 $flangeK"
            ),
            Loc.f(R.string.flange_src, flangeK) + "\n" + Loc.s(R.string.info_source_drawing)
        )
    }
}
