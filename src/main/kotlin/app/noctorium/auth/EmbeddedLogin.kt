package app.noctorium.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.cef.CefApp
import org.cef.CefClient
import org.cef.browser.CefBrowser
import org.cef.callback.CefCookieVisitor
import org.cef.browser.CefFrame
import org.cef.handler.CefLifeSpanHandlerAdapter
import org.cef.handler.CefLoadHandler
import org.cef.handler.CefLoadHandlerAdapter
import org.cef.handler.CefRequestHandlerAdapter
import org.cef.handler.CefResourceRequestHandlerAdapter
import org.cef.misc.BoolRef
import org.cef.network.CefCookie
import org.cef.network.CefCookieManager
import org.cef.network.CefRequest
import java.awt.Component
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit


/**
 * Has [browser] draw on an opaque surface whatever window it is put in. X11 refuses Chromium its window inside a
 * see-through one, whose colours are laid out differently, and the page stays empty. JCEF makes the canvas itself and
 * offers no way to choose it, so it is swapped before it is first shown.
 */
internal fun giveOpaqueCanvas(browser: CefBrowser) {
    val field = browser.javaClass.getDeclaredField("canvas_").apply { isAccessible = true }
    val panel = browser.uiComponent as java.awt.Container
    val canvas = object : java.awt.Canvas() {
        override fun getGraphicsConfiguration(): java.awt.GraphicsConfiguration? = super.getGraphicsConfiguration()?.device?.defaultConfiguration
    }
    panel.remove(field.get(browser) as java.awt.Component)
    panel.add(canvas, java.awt.BorderLayout.CENTER)
    field.set(browser, canvas)
}

/**
 * Where an embedded browser may go by itself, which files its pages get to load, what becomes of a link out of there,
 * and of a page that did not load.
 */
class BrowserFence(val within: (String) -> Boolean, val loads: (String) -> Boolean, val outside: (String) -> Unit, val failed: () -> Unit)

/**
 * Hosts a provider's own sign-in page inside Noctorium using embedded Chromium.
 *
 * The listener types their password into the provider's real page, never into a Noctorium form, and the session
 * that results lives in this browser's own cookie store rather than in the system browser. That store is then
 * exported once as a cookie file for yt-dlp, and for the session-signed API calls Noctorium makes.
 *
 * Chromium ships inside Noctorium rather than being fetched on demand, so [start] only has to unpack it the first
 * time and needs no network at all. Progress is still reported because unpacking is not instant.
 */
class EmbeddedBrowserSession(private val installDir: Path) {
    private var app: CefApp? = null
    private var client: CefClient? = null
    private var browser: CefBrowser? = null

    val isRunning: Boolean get() = browser != null

    /**
     * Builds Chromium if needed and returns the AWT component to embed. [onPageLoaded] fires with each URL the
     * browser settles on, which is how the caller notices that sign-in has completed.
     *
     * With [fence], the browser keeps to the addresses it lets through, and a link the listener presses to anywhere
     * else is handed to it.
     */
    suspend fun start(
        url: String,
        onProgress: (String) -> Unit,
        onPageLoaded: (String) -> Unit,
        fence: BrowserFence? = null,
    ): Component = withContext(Dispatchers.IO) {
        // Through [CefRuntime], because Chromium is process-wide and the browser that writes to SoundCloud
        // needs the cookie store this sign-in is about to fill.
        val cefApp = CefRuntime.app(installDir, onProgress)
        app = cefApp
        val cefClient = cefApp.createClient()
        client = cefClient
        cefClient.addLoadHandler(object : CefLoadHandlerAdapter() {
            override fun onLoadingStateChange(
                target: CefBrowser?,
                isLoading: Boolean,
                canGoBack: Boolean,
                canGoForward: Boolean,
            ) {
                if (!isLoading) target?.url?.let(onPageLoaded)
            }

            override fun onLoadError(target: CefBrowser?, frame: CefFrame?, code: CefLoadHandler.ErrorCode?, text: String?, url: String?) {
                // A page left for another one before it was done is called aborted, and nothing went wrong.
                if (frame?.isMain == true && code != CefLoadHandler.ErrorCode.ERR_ABORTED) fence?.failed?.invoke()
            }
        })
        if (fence != null) {
            val resources = object : CefResourceRequestHandlerAdapter() {
                override fun onBeforeResourceLoad(target: CefBrowser?, frame: CefFrame?, request: CefRequest?): Boolean = request?.url?.let(fence.loads) == false
            }
            cefClient.addRequestHandler(object : CefRequestHandlerAdapter() {
                override fun onBeforeBrowse(target: CefBrowser?, frame: CefFrame?, request: CefRequest?, pressed: Boolean, redirect: Boolean): Boolean {
                    val to = request?.url
                    if (frame?.isMain != true || to == null || fence.within(to)) return false
                    if (pressed) fence.outside(to)
                    return true
                }

                override fun getResourceRequestHandler(target: CefBrowser?, frame: CefFrame?, request: CefRequest?, navigation: Boolean, download: Boolean, initiator: String?, noDefault: BoolRef?) = resources
            })
            cefClient.addLifeSpanHandler(object : CefLifeSpanHandlerAdapter() {
                // shortcut: JCEF does not say whether a press asked for the window, so a page opening one by itself
                // reaches the listener's browser too; ask for the press here once JCEF passes it on.
                override fun onBeforePopup(target: CefBrowser?, frame: CefFrame?, to: String?, name: String?): Boolean {
                    if (to != null) if (fence.within(to)) target?.loadURL(to) else if (to.startsWith("https://")) fence.outside(to)
                    return true
                }
            })
        }
        val cefBrowser = cefClient.createBrowser(url, false, false)
        if (System.getProperty("os.name") == "Linux") giveOpaqueCanvas(cefBrowser)
        browser = cefBrowser
        cefBrowser.uiComponent
    }

    fun currentUrl(): String? = browser?.url

    /** Runs [script] in the page that is open. */
    fun run(script: String) {
        browser?.let { it.executeJavaScript(script, it.url, 0) }
    }

    /** Draws the page smaller or larger: 0 is its own size, and each step is a fifth. */
    fun zoom(level: Double) {
        browser?.zoomLevel = level
    }

    /**
     * What this Chromium calls itself: its standard user agent, which carries only the major version, as
     * every Chromium's has since the user agent was reduced. Kept with a YouTube session so the requests
     * that use it later say what the sign-in said.
     */
    fun userAgent(): String? = app?.version?.CHROME_VERSION_MAJOR?.takeIf { it > 0 }?.let { major ->
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Safari/537.36"
    }

    fun navigate(url: String) {
        browser?.loadURL(url)
    }

    /** Reads the cookie store for one site. Returns an empty list if Chromium does not answer in time. */
    fun harvestCookies(url: String, timeoutMillis: Long = 8_000): List<HarvestedCookie> {
        val manager = CefCookieManager.getGlobalManager() ?: return emptyList()
        val collected = mutableListOf<HarvestedCookie>()
        val done = CountDownLatch(1)
        val visitor = object : CefCookieVisitor {
            override fun visit(cookie: CefCookie?, count: Int, total: Int, delete: BoolRef?): Boolean {
                if (cookie != null && !cookie.name.isNullOrBlank()) {
                    collected += HarvestedCookie(
                        domain = cookie.domain.orEmpty(),
                        path = cookie.path.orEmpty().ifBlank { "/" },
                        name = cookie.name,
                        value = cookie.value.orEmpty(),
                        secure = cookie.secure,
                        expiresEpochSeconds = cookie.expires?.time?.div(1_000) ?: 0,
                    )
                }
                if (count >= total - 1) done.countDown()
                return true
            }
        }
        val accepted = manager.visitUrlCookies(url, true, visitor)
        if (!accepted) return emptyList()
        done.await(timeoutMillis, TimeUnit.MILLISECONDS)
        return collected.toList()
    }

    /**
     * Forgets the stored session for these addresses.
     *
     * The cookie store is on disk and outlives the application, which is what makes signing in stick. It is
     * also what makes signing in again impossible: pressing sign-in while a dead session is still in the
     * store sends the provider a session it recognises, so it skips the login form and returns straight to
     * the signed-in page. Nothing is typed, nothing new is issued, and the same dead cookies are harvested
     * again. Clearing first is what turns the button back into a login.
     */
    fun clearCookies(urls: List<String>): Boolean {
        val manager = CefCookieManager.getGlobalManager() ?: return false
        var cleared = false
        urls.forEach { url ->
            // An empty name means every cookie matching the address, including the ones set on the parent
            // domain, which is where the signing cookies for both providers actually live.
            runCatching { manager.deleteCookies(url, "") }.onSuccess { cleared = true }
        }
        return cleared
    }

    fun dispose() {
        val closing = browser
        val disposing = client
        browser = null
        client = null
        // Off the caller's thread. Closing a CEF browser pumps Chromium's own message loop, and doing that
        // on the thread drawing the interface freezes the very window that is trying to go away — which
        // looks exactly like a close button that does nothing.
        Thread({
            runCatching { closing?.close(true) }
            runCatching { disposing?.dispose() }
        }, "noctorium-cef-dispose").apply { isDaemon = true }.start()
        // CefApp itself is process-wide and intentionally left alive; disposing it prevents a second sign-in
        // within the same run.
    }
}
