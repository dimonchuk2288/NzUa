package ua.nzdiary.web

import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import org.json.JSONTokener

/**
 * Вхід на сайт nz.ua у WebView: відкриває сайт, знаходить форму входу,
 * вписує логін і пароль і надсилає форму. Пароль нікуди не зберігається.
 */
class SiteLogin(
    private val login: String,
    private val password: String,
    private val onStatus: (String) -> Unit,
    private val onDone: (Boolean, String) -> Unit
) : WebViewClient() {

    private var active = true
    private var driveSteps = 0
    private var submitted = false

    fun start(view: WebView) {
        onStatus("Відкриваю сайт nz.ua...")
        view.loadUrl(SiteFetcher.SITE)
    }

    fun cancel() {
        active = false
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        if (!active || view == null) return
        if (url == null || url == "about:blank" || url.startsWith("chrome-error")) return
        if (!submitted) drive(view)
    }

    private fun drive(view: WebView) {
        if (!active) return
        driveSteps++
        if (driveSteps > 8) {
            finish(false, "Не вдалося знайти форму входу. Увійди вручну у вікні і натисни «Я увійшов вручну».")
            return
        }
        view.evaluateJavascript(driverJs(login, password)) { raw ->
            if (!active) return@evaluateJavascript
            val obj = parseObj(raw)
            when (obj.optString("state")) {
                "submitted" -> {
                    submitted = true
                    onStatus("Надіслано логін і пароль, чекаю відповідь сайту...")
                    view.postDelayed({ checkResult(view) }, 6000L)
                }
                "goto" -> {
                    onStatus("Відкриваю сторінку входу...")
                    view.loadUrl(obj.optString("href"))
                }
                "clicked_entry" -> {
                    onStatus("Відкриваю форму входу...")
                    view.postDelayed({ drive(view) }, 2500L)
                }
                "no_login_field", "no_submit" -> finish(
                    false,
                    "Форма входу відрізняється від очікуваної. Увійди вручну і натисни «Я увійшов вручну»."
                )
                else -> {
                    onStatus("Шукаю вхід на сайті...")
                    view.postDelayed({ drive(view) }, 2000L)
                }
            }
        }
    }

    private fun checkResult(view: WebView) {
        if (!active) return
        view.evaluateJavascript(CHECK_JS) { raw ->
            if (!active) return@evaluateJavascript
            val obj = parseObj(raw)
            if (!obj.optBoolean("pass", false)) {
                SiteSession.cabinetUrl = view.url ?: SiteFetcher.SITE
                finish(true, "Вхід виконано")
            } else {
                val err = obj.optString("err", "")
                finish(
                    false,
                    if (err.isNotEmpty()) "Сайт відповів: $err" else "Вхід не пройшов. Перевір логін і пароль."
                )
            }
        }
    }

    private fun finish(ok: Boolean, message: String) {
        if (!active) return
        active = false
        onDone(ok, message)
    }
}

private fun parseObj(raw: String?): JSONObject = try {
    val payload = JSONTokener(raw).nextValue()
    if (payload is String) JSONObject(payload) else JSONObject()
} catch (e: Exception) {
    JSONObject()
}

/** JS, який знаходить форму входу (або кнопку, що її відкриває) і надсилає її. */
private fun driverJs(login: String, password: String): String {
    val jsLogin = JSONObject.quote(login)
    val jsPass = JSONObject.quote(password)
    return """
        (function(){
          function vis(el){ var r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; }
          function out(o){ return JSON.stringify(o); }
          function setVal(el, v){
            var proto = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
            Object.getOwnPropertyDescriptor(proto, 'value').set.call(el, v);
            el.dispatchEvent(new Event('input', {bubbles: true}));
            el.dispatchEvent(new Event('change', {bubbles: true}));
          }

          var all = Array.prototype.slice.call(document.querySelectorAll('input'));
          var pass = all.filter(function(el){ return el.type === 'password' && vis(el); })[0];

          if (pass) {
            var inputs = all.filter(vis);
            var user = null;
            for (var i = inputs.indexOf(pass) - 1; i >= 0; i--) {
              var t = (inputs[i].type || 'text').toLowerCase();
              if (t === 'text' || t === 'email' || t === 'tel') { user = inputs[i]; break; }
            }
            if (!user) return out({state: 'no_login_field'});

            setVal(user, $jsLogin);
            setVal(pass, $jsPass);

            var scope = pass.form;
            if (!scope) {
              var anc = pass;
              for (var k = 0; k < 6 && anc.parentElement; k++) {
                anc = anc.parentElement;
                if (anc.querySelector('button, input[type=submit]')) { scope = anc; break; }
              }
            }
            scope = scope || document;

            var btn = scope.querySelector('button[type=submit], input[type=submit]');
            if (!btn) {
              btn = Array.prototype.slice.call(scope.querySelectorAll('button')).filter(function(b){
                return /увійти|вхід|login|sign/i.test(b.innerText || b.value || '');
              })[0];
            }
            if (btn) { btn.click(); return out({state: 'submitted'}); }
            if (pass.form) { pass.form.submit(); return out({state: 'submitted'}); }
            pass.dispatchEvent(new KeyboardEvent('keydown', {key: 'Enter', keyCode: 13, bubbles: true}));
            return out({state: 'submitted'});
          }

          var els = Array.prototype.slice.call(document.querySelectorAll('a, button, [role=button]')).filter(vis);
          var entry = els.filter(function(el){
            return /кабінет|увійти|вхід/i.test((el.innerText || '').trim());
          })[0];
          if (entry) {
            if (entry.tagName === 'A' && entry.href && entry.href.indexOf('#') === -1) {
              return out({state: 'goto', href: entry.href});
            }
            entry.click();
            return out({state: 'clicked_entry'});
          }
          return out({state: 'no_form'});
        })()
    """.trimIndent()
}

/** JS, який перевіряє, чи досі видно поле пароля (тобто вхід не пройшов). */
private const val CHECK_JS = """
    (function(){
      function vis(el){ var r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; }
      var pass = Array.prototype.slice.call(document.querySelectorAll('input[type=password]')).some(vis);
      var err = Array.prototype.slice.call(document.querySelectorAll('[class*=error], [class*=alert], [role=alert]'))
        .filter(vis)
        .map(function(e){ return (e.innerText || '').trim(); })
        .filter(Boolean)[0] || '';
      return JSON.stringify({pass: pass, err: err.slice(0, 120)});
    })()
"""
