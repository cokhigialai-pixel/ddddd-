package com.vietnamultra.hub

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Message
import android.provider.MediaStore
import android.text.InputType
import android.util.Base64
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.navigation.NavigationView
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.io.File

class MainActivity : AppCompatActivity() {

    companion object {
        const val DEFAULT_SERVER = "srv_viet_nam_ultra_zg29"
        const val HOST = "https://synstack.gg"
        private const val PREFS = "hub"
        private const val QUICK_BASE = 10_000
    }

    private lateinit var drawer: DrawerLayout
    private lateinit var toolbar: MaterialToolbar
    private lateinit var progress: LinearProgressIndicator
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var web: WebView
    private lateinit var errorView: View
    private lateinit var errorText: TextView
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var navView: NavigationView

    private val prefs by lazy { getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    private val serverId: String get() = prefs.getString("server", DEFAULT_SERVER) ?: DEFAULT_SERVER
    private val baseUrl: String get() = "$HOST/owner-hub/server/$serverId"

    private val injectJs by lazy { assets.open("inject.js").bufferedReader().use { it.readText() } }
    private val sections = Sections.all
    private var quickLinks: List<QuickLink> = emptyList()

    @Volatile private var canRefresh = true
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var lastBack = 0L
    private var syncingBottom = false

    private val fileChooser =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            val cb = fileCallback ?: return@registerForActivityResult
            cb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res.resultCode, res.data))
            fileCallback = null
        }

    // ---------------------------------------------------------------- lifecycle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        drawer = findViewById(R.id.drawer)
        toolbar = findViewById(R.id.toolbar)
        progress = findViewById(R.id.progress)
        swipe = findViewById(R.id.swipe)
        web = findViewById(R.id.web)
        errorView = findViewById(R.id.errorView)
        errorText = findViewById(R.id.errorText)
        bottomNav = findViewById(R.id.bottomNav)
        navView = findViewById(R.id.navView)

        setupToolbar()
        setupDrawer()
        setupBottomNav()
        setupWebView()
        setupBack()

        swipe.setColorSchemeColors(getColor(R.color.accent))
        swipe.setProgressBackgroundColorSchemeColor(getColor(R.color.surface_2))
        swipe.setOnChildScrollUpCallback { _, _ -> !canRefresh || web.scrollY > 0 }
        swipe.setOnRefreshListener { web.reload() }

        findViewById<MaterialButton>(R.id.retry).setOnClickListener {
            errorView.visibility = View.GONE
            if (web.url.isNullOrEmpty() || web.url == "about:blank") web.loadUrl(baseUrl) else web.reload()
        }

        val deepLink = intent?.data?.toString()
        when {
            savedInstanceState != null && web.restoreState(savedInstanceState) != null -> Unit
            deepLink != null && deepLink.startsWith("https://") -> web.loadUrl(deepLink)
            else -> web.loadUrl(baseUrl)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.toString()?.let { if (it.startsWith("https://")) web.loadUrl(it) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
        web.onPause()
    }

    override fun onResume() {
        super.onResume()
        web.onResume()
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- UI setup

    private fun setupToolbar() {
        toolbar.inflateMenu(R.menu.toolbar)
        toolbar.setNavigationOnClickListener { drawer.openDrawer(GravityCompat.START) }
        toolbar.setOnMenuItemClickListener { onToolbarItem(it) }
        toolbar.subtitle = "Owner Hub"
    }

    private fun setupDrawer() {
        val menu = navView.menu
        menu.clear()
        var id = 1
        Sections.groups.forEach { group ->
            val sub = menu.addSubMenu(Menu.NONE, Menu.NONE, Menu.NONE, group.title)
            group.items.forEach { s ->
                sub.add(Menu.NONE, id++, Menu.NONE, s.title).setIcon(s.icon).isCheckable = true
            }
        }
        quickLinks = Sections.quickLinks(serverId)
        val q = menu.addSubMenu(Menu.NONE, Menu.NONE, Menu.NONE, "Liên kết & tải xuống")
        quickLinks.forEachIndexed { i, l -> q.add(Menu.NONE, QUICK_BASE + i, Menu.NONE, l.title).setIcon(l.icon) }

        navView.findViewById<TextView>(R.id.headerServer)?.text = serverId

        navView.setNavigationItemSelectedListener { item ->
            drawer.closeDrawer(GravityCompat.START)
            if (item.itemId >= QUICK_BASE) {
                openQuickLink(quickLinks[item.itemId - QUICK_BASE]); false
            } else {
                openSection(sections[item.itemId - 1]); true
            }
        }
    }

    private val bottomHashes = mapOf(
        R.id.bn_home to "",
        R.id.bn_players to "#g=tools&f=admin_players",
        R.id.bn_rcon to "#g=tools&f=server_console",
        R.id.bn_server to "#g=tools&f=corpse_wipe",
    )

    private fun setupBottomNav() {
        bottomNav.setOnItemSelectedListener { item ->
            if (syncingBottom) return@setOnItemSelectedListener true
            if (item.itemId == R.id.bn_more) {
                drawer.openDrawer(GravityCompat.START); false
            } else {
                val hash = bottomHashes[item.itemId] ?: ""
                sections.firstOrNull { it.hash == hash }?.let { openSection(it) } ?: go(hash)
                true
            }
        }
        bottomNav.setOnItemReselectedListener { item ->
            if (item.itemId == R.id.bn_more) drawer.openDrawer(GravityCompat.START)
            else web.evaluateJavascript("window.scrollTo({top:0,behavior:'smooth'})", null)
        }
    }

    private fun setupBack() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    drawer.isDrawerOpen(GravityCompat.START) -> drawer.closeDrawer(GravityCompat.START)
                    web.canGoBack() -> web.goBack()
                    System.currentTimeMillis() - lastBack < 2000 -> finish()
                    else -> {
                        lastBack = System.currentTimeMillis()
                        toast("Bấm Quay lại lần nữa để thoát")
                    }
                }
            }
        })
    }

    // ---------------------------------------------------------------- WebView

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val s = web.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.loadWithOverviewMode = true
        s.useWideViewPort = true
        s.builtInZoomControls = false
        s.setSupportZoom(false)
        s.setSupportMultipleWindows(true)
        s.javaScriptCanOpenWindowsAutomatically = true
        s.mediaPlaybackRequiresUserGesture = false
        s.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        s.textZoom = prefs.getInt("textZoom", 100)
        s.userAgentString = s.userAgentString + " VNUltraHub/1.0"

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(web, true)
        }

        web.isVerticalScrollBarEnabled = false
        web.overScrollMode = View.OVER_SCROLL_NEVER
        web.addJavascriptInterface(Bridge(), "AndroidHub")
        web.webViewClient = HubClient()
        web.webChromeClient = HubChrome()
        web.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            startDownload(url, userAgent, contentDisposition, mimeType)
        }
    }

    /**
     * Mọi trang web đều mở ngay trong app (để đăng nhập Discord / email đi qua các tên miền
     * trung gian như sequencemods.com mà phiên vẫn nằm trong app). Chỉ vài trang dưới đây
     * mới đẩy sang app khác / trình duyệt.
     */
    private fun isExternalOnly(uri: Uri): Boolean {
        val host = uri.host?.lowercase() ?: return false
        fun h(d: String) = host == d || host.endsWith(".$d")
        return h("discord.gg") || h("youtube.com") || h("youtu.be") || h("play.google.com") ||
            h("facebook.com") || h("tiktok.com") || h("vietnamultra.com") ||
            (h("discord.com") && (uri.path ?: "").startsWith("/invite"))
    }

    private fun handleUrl(view: WebView, uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") {
            if (!isExternalOnly(uri)) return false
            openExternal(uri)
            return true
        }
        if (scheme == "intent") {
            // Trang đăng nhập Discord hay cố mở app Discord -> giữ lại trong app bằng link dự phòng
            val parsed = try { Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME) } catch (_: Exception) { null }
            val fallback = parsed?.getStringExtra("browser_fallback_url")
            when {
                fallback != null -> view.loadUrl(fallback)
                parsed != null -> try { startActivity(parsed) } catch (_: Exception) { }
            }
            return true
        }
        if (scheme == "discord") return true // không nhảy sang app Discord giữa lúc đăng nhập
        if (scheme == "blob" || scheme == "data" || scheme == "javascript" || scheme == "about") return false
        openExternal(uri) // mailto:, steam:, ...
        return true
    }

    private inner class HubClient : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
            handleUrl(view, request.url)

        override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
            progress.visibility = View.VISIBLE
            canRefresh = true
        }

        override fun onPageFinished(view: WebView, url: String?) {
            progress.visibility = View.GONE
            swipe.isRefreshing = false
            view.evaluateJavascript(injectJs, null)
            CookieManager.getInstance().flush()
            onRouteChanged(url ?: "", null)
        }

        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
            // SPA đổi hash/route -> đảm bảo CSS vẫn được áp dụng và cập nhật tiêu đề
            view.evaluateJavascript(injectJs, null)
            onRouteChanged(url ?: "", null)
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) {
                swipe.isRefreshing = false
                progress.visibility = View.GONE
                errorText.text = "Kiểm tra mạng rồi thử lại.\n(${error.description})"
                errorView.visibility = View.VISIBLE
            }
        }
    }

    private inner class HubChrome : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
            progress.setProgressCompat(newProgress, true)
            progress.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
            if (newProgress >= 100) swipe.isRefreshing = false
        }

        override fun onShowFileChooser(
            webView: WebView,
            filePathCallback: ValueCallback<Array<Uri>>,
            fileChooserParams: FileChooserParams
        ): Boolean {
            fileCallback?.onReceiveValue(null)
            fileCallback = filePathCallback
            return try {
                fileChooser.launch(fileChooserParams.createIntent())
                true
            } catch (e: ActivityNotFoundException) {
                fileCallback = null
                toast("Không mở được trình chọn file")
                false
            }
        }

        /** window.open / target=_blank: mở trong app nếu là Synstack/Discord, ngoài ra mở trình duyệt. */
        override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
            val popup = WebView(this@MainActivity)
            popup.webViewClient = object : WebViewClient() {
                private var handled = false
                private fun take(v: WebView, url: String?): Boolean {
                    if (handled || url.isNullOrEmpty() || url == "about:blank") return false
                    handled = true
                    val uri = Uri.parse(url)
                    if (!handleUrl(web, uri)) web.loadUrl(url)
                    v.post { v.stopLoading(); v.destroy() }
                    return true
                }
                override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean =
                    take(v, request.url.toString()) || true
                override fun onPageStarted(v: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                    take(v, url)
                }
            }
            val transport = resultMsg.obj as WebView.WebViewTransport
            transport.webView = popup
            resultMsg.sendToTarget()
            return true
        }
    }

    private inner class Bridge {
        @JavascriptInterface
        fun onRoute(url: String, title: String) = runOnUiThread { onRouteChanged(url, title) }

        @JavascriptInterface
        fun setCanRefresh(value: Boolean) { canRefresh = value }

        @JavascriptInterface
        fun toast(msg: String) = runOnUiThread { this@MainActivity.toast(msg) }

        @JavascriptInterface
        fun saveBase64(data: String, mime: String, name: String) {
            val bytes = try { Base64.decode(data, Base64.DEFAULT) } catch (e: Exception) { null }
            runOnUiThread {
                if (bytes == null) toast("File lỗi") else saveBytes(bytes, mime, name.ifBlank { "vnultra_${System.currentTimeMillis()}" })
            }
        }
    }

    // ---------------------------------------------------------------- navigation

    private fun currentHash(url: String): String {
        val i = url.indexOf('#')
        return if (i < 0) "" else url.substring(i).let { if (it == "#") "" else it }
    }

    private fun onRouteChanged(url: String, jsTitle: String?) {
        if (!url.startsWith(HOST)) {
            toolbar.title = Uri.parse(url).host ?: getString(R.string.app_name)
            toolbar.subtitle = null
            return
        }
        val onHub = url.contains("/owner-hub/")
        val hash = if (onHub) currentHash(url) else null
        val match = hash?.let { h -> sections.firstOrNull { it.hash == h } }
            ?: hash?.let { h -> sections.firstOrNull { it.hash.isNotEmpty() && h.startsWith(it.hash) } }

        toolbar.title = when {
            match != null -> match.title
            !jsTitle.isNullOrBlank() -> jsTitle
            onHub -> "Owner Hub"
            else -> "Synstack"
        }
        toolbar.subtitle = if (onHub) "Viet Nam Ultra" else Uri.parse(url).path

        // Đánh dấu mục đang mở trong menu trái
        val idx = match?.let { sections.indexOf(it) } ?: -1
        if (idx >= 0) navView.setCheckedItem(idx + 1)
        else navView.checkedItem?.isChecked = false

        // Đồng bộ thanh dưới
        val bottomId = bottomHashes.entries.firstOrNull { it.value == (hash ?: "#none") }?.key
        syncingBottom = true
        if (bottomId != null) {
            bottomNav.menu.setGroupCheckable(0, true, true)
            bottomNav.selectedItemId = bottomId
        } else {
            bottomNav.menu.setGroupCheckable(0, false, true)
            for (i in 0 until bottomNav.menu.size()) bottomNav.menu.getItem(i).isChecked = false
            bottomNav.menu.setGroupCheckable(0, true, true)
        }
        syncingBottom = false
    }

    private fun openSection(s: Section) {
        toolbar.title = s.title
        go(s.hash)
    }

    private fun go(hash: String) {
        errorView.visibility = View.GONE
        val url = web.url ?: ""
        if (url.startsWith(baseUrl)) {
            val h = hash.replace("'", "\\'")
            web.evaluateJavascript(
                "(function(){if(window.__vnuhub){__vnuhub.go('$h');return 1}return 0})()"
            ) { r -> if (r != "1") web.loadUrl(baseUrl + hash) }
        } else {
            web.loadUrl(baseUrl + hash)
        }
    }

    private fun openQuickLink(l: QuickLink) {
        val full = if (l.path.startsWith("/")) HOST + l.path else l.path
        when {
            l.download -> startDownload(full, web.settings.userAgentString, null, null)
            l.path.startsWith("/") -> web.loadUrl(full)
            else -> openExternal(Uri.parse(full))
        }
    }

    private fun openExternal(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            toast("Không có ứng dụng nào mở được link này")
        }
    }

    // ---------------------------------------------------------------- toolbar actions

    private fun onToolbarItem(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.act_search -> web.evaluateJavascript(
                "(function(){return window.__vnuhub&&__vnuhub.focusSearch()})()"
            ) { r ->
                if (r == "true") {
                    web.requestFocus()
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                    web.postDelayed({ imm.showSoftInput(web, InputMethodManager.SHOW_IMPLICIT) }, 250)
                } else {
                    drawer.openDrawer(GravityCompat.START)
                }
            }
            R.id.act_refresh -> { swipe.isRefreshing = true; web.reload() }
            R.id.act_browser -> web.url?.let { openExternal(Uri.parse(it)) }
            R.id.act_copy -> {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("link", web.url ?: baseUrl))
                toast("Đã sao chép link")
            }
            R.id.act_textsize -> pickTextSize()
            R.id.act_server -> editServerId()
            R.id.act_logout -> confirmLogout()
        }
        return true
    }

    private fun pickTextSize() {
        val labels = arrayOf("Nhỏ (85%)", "Vừa (100%)", "Lớn (115%)", "Rất lớn (130%)")
        val values = intArrayOf(85, 100, 115, 130)
        val cur = values.indexOf(web.settings.textZoom).coerceAtLeast(1)
        MaterialAlertDialogBuilder(this)
            .setTitle("Cỡ chữ")
            .setSingleChoiceItems(labels, cur) { d, which ->
                web.settings.textZoom = values[which]
                prefs.edit().putInt("textZoom", values[which]).apply()
                d.dismiss()
            }
            .show()
    }

    private fun editServerId() {
        val input = EditText(this).apply {
            setText(serverId)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setSingleLine()
        }
        val box = FrameLayout(this).apply {
            val p = (20 * resources.displayMetrics.density).toInt()
            setPadding(p, p / 2, p, 0)
            addView(input, FrameLayout.LayoutParams(-1, -2))
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Server ID")
            .setMessage("Phần cuối của link owner-hub, ví dụ srv_viet_nam_ultra_zg29")
            .setView(box)
            .setPositiveButton("Lưu") { _, _ ->
                val v = input.text.toString().trim().ifEmpty { DEFAULT_SERVER }
                prefs.edit().putString("server", v).apply()
                setupDrawer()
                web.loadUrl(baseUrl)
            }
            .setNeutralButton("Mặc định") { _, _ ->
                prefs.edit().remove("server").apply()
                setupDrawer()
                web.loadUrl(baseUrl)
            }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Đăng xuất?")
            .setMessage("Xoá phiên đăng nhập Synstack trên app này. Bạn sẽ phải đăng nhập lại.")
            .setPositiveButton("Đăng xuất") { _, _ ->
                CookieManager.getInstance().removeAllCookies {
                    CookieManager.getInstance().flush()
                    WebStorage.getInstance().deleteAllData()
                    web.clearCache(true)
                    web.clearHistory()
                    web.loadUrl(baseUrl)
                }
            }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    // ---------------------------------------------------------------- downloads

    private fun startDownload(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
        if (url.startsWith("blob:") || url.startsWith("data:")) {
            val u = url.replace("'", "\\'")
            web.evaluateJavascript("window.__vnuhub&&__vnuhub.saveBlob('$u','')", null)
            return
        }
        try {
            val name = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val req = DownloadManager.Request(Uri.parse(url)).apply {
                CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
                userAgent?.let { addRequestHeader("User-Agent", it) }
                if (!mimeType.isNullOrBlank()) setMimeType(mimeType)
                setTitle(name)
                setDescription("VN Ultra Hub")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
            }
            (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
            toast("Đang tải: $name")
        } catch (e: Exception) {
            openExternal(Uri.parse(url))
        }
    }

    private fun saveBytes(bytes: ByteArray, mime: String, name: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("insert failed")
                contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                toast("Đã lưu vào Tải xuống: $name")
            } else {
                val dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: filesDir
                val f = File(dir, name)
                f.writeBytes(bytes)
                toast("Đã lưu: ${f.absolutePath}")
            }
        } catch (e: Exception) {
            toast("Không lưu được file: ${e.message}")
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
