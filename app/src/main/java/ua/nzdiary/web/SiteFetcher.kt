package ua.nzdiary.web

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.json.JSONTokener
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Результат читання сторінки: адреса, HTML і всі посилання на ній. */
data class PageDump(val href: String, val html: String, val links: List<String>)

/**
 * Працює з сайтом nz.ua через WebView, як браузер: використовує ті самі cookies,
 * що й вхід на сайті, і читає HTML уже відрендереної сторінки.
 */
object SiteFetcher {
    const val SITE = "https://nz.ua/"

    private const val JS_READ_PAGE = """
        (function(){
          var d = document.documentElement;
          var links = [];
          document.querySelectorAll('a[href]').forEach(function(a){
            links.push((a.innerText || '').trim().slice(0, 60) + ' | ' + a.href);
          });
          return JSON.stringify({href: location.href, html: d ? d.outerHTML : '', links: links});
        })()
    """

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
        CookieManager.getInstance().setAcceptCookie(true)
    }

    /** Читає сторінку. До двох спроб: перше завантаження буває порожнім. */
    suspend fun fetchPage(url: String): PageDump {
        var lastError: Exception? = null
        repeat(2) {
            try {
                return withTimeout(30_000) { loadOnce(url) }
            } catch (e: Exception) {
                lastError = e
                delay(1500)
            }
        }
        throw lastError ?: Exception("невідома помилка")
    }

    private suspend fun loadOnce(url: String): PageDump = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine<PageDump> { cont ->
            val web = WebView(appContext)
            web.settings.javaScriptEnabled = true
            web.settings.domStorageEnabled = true
            var loadError: String? = null

            web.webViewClient = object : WebViewClient() {
                override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                    if (request?.isForMainFrame == true) {
                        loadError = error?.description?.toString()
                    }
                }

                override fun onPageFinished(view: WebView?, pageUrl: String?) {
                    // about:blank приходить раніше за справжню сторінку, пропускаємо його.
                    if (pageUrl == null || pageUrl == "about:blank") return

                    if (pageUrl.startsWith("chrome-error")) {
                        if (cont.isActive) {
                            cont.resumeWithException(
                                Exception("сторінка не відкрилась (${loadError ?: "помилка"}), адреса: $url")
                            )
                        }
                        web.destroy()
                        return
                    }

                    web.evaluateJavascript(JS_READ_PAGE) { raw ->
                        try {
                            val payload = JSONTokener(raw).nextValue()
                            if (payload !is String) throw Exception("JS не повернув даних")
                            val obj = JSONObject(payload)
                            val html = obj.optString("html")
                            val href = obj.optString("href")
                            val arr = obj.optJSONArray("links")
                            val links = if (arr == null) emptyList() else List(arr.length()) { arr.optString(it) }
                            if (html.isEmpty()) throw Exception("порожня сторінка: $href")
                            if (cont.isActive) cont.resume(PageDump(href, html, links))
                        } catch (e: Exception) {
                            if (cont.isActive) cont.resumeWithException(e)
                        } finally {
                            web.destroy()
                        }
                    }
                }
            }

            cont.invokeOnCancellation {
                web.stopLoading()
                web.destroy()
            }
            web.loadUrl(url)
        }
    }
}

/** Адреса кабінету після входу: звідси читаємо оцінки, щоденник і розклад. */
object SiteSession {
    @Volatile
    var cabinetUrl: String = SiteFetcher.SITE
}
