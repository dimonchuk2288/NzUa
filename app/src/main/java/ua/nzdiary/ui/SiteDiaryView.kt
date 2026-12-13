package ua.nzdiary.ui

import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import ua.nzdiary.web.SiteFetcher

/**
 * Вбудований сайт nz.ua у WebView, у тій самій сесії, що й вхід.
 * Android не відкриває http:// (cleartext заборонено), тому переходи на http
 * перенаправляємо на https-головну, а не показуємо помилку.
 */
@Composable
fun SiteDiaryView(modifier: Modifier, onUrlChanged: (String) -> Unit) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true

                var redirectedToHome = false

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val u = request?.url?.toString() ?: return false
                        if (u.startsWith("http://nz.ua") && !redirectedToHome) {
                            redirectedToHome = true
                            view?.loadUrl(SiteFetcher.SITE)
                            return true
                        }
                        return false
                    }

                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        if (url != null && url.startsWith("http://nz.ua") && !redirectedToHome) {
                            redirectedToHome = true
                            view?.stopLoading()
                            view?.loadUrl(SiteFetcher.SITE)
                        }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        redirectedToHome = false
                        url?.let(onUrlChanged)
                    }
                }

                loadUrl(SiteFetcher.SITE)
            }
        }
    )
}
