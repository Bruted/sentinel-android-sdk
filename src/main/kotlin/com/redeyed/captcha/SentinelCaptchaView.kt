package com.redeyed.captcha

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout

/**
 * A self-contained view that renders the Redeyed **Sentinel** CAPTCHA widget
 * inside a [WebView] and hands the resulting verification token back to your
 * app through [onToken].
 *
 * ### What it does
 * 1. Builds a tiny inline HTML document that loads `{baseUrl}/sentinel.js` and
 *    a `<div class="sentinel-captcha" data-sitekey="…">` element.
 * 2. Listens (in the page) for the bubbling `sentinel:solved` CustomEvent and,
 *    as a fallback, for the injected hidden `sentinel-token` input.
 * 3. Bridges the token to native via an `@JavascriptInterface` named
 *    **`Sentinel`** → [onToken].
 *
 * ### What it does NOT do
 * It deliberately performs **no verification**. Send the token to *your own
 * server*, which calls `POST {baseUrl}/sentinel/siteverify` with a JSON body of
 * `{ "secret": "<SECRET KEY>", "response": "<token>" }` (optional `"remoteip"`).
 * The Secret Key must never live in the app.
 *
 * ### XML usage
 * ```xml
 * <com.redeyed.captcha.SentinelCaptchaView
 *     android:id="@+id/captcha"
 *     android:layout_width="match_parent"
 *     android:layout_height="wrap_content" />
 * ```
 * ```kotlin
 * findViewById<SentinelCaptchaView>(R.id.captcha).apply {
 *     onToken = { token -> /* POST token to your server */ }
 *     onError = { msg -> /* surface error */ }
 *     siteKey = "redeyed-web"   // triggers a (re)load
 * }
 * ```
 *
 * ### Jetpack Compose usage
 * ```kotlin
 * AndroidView(factory = { ctx ->
 *     SentinelCaptchaView(ctx).apply {
 *         onToken = onToken
 *         siteKey = "redeyed-web"
 *     }
 * })
 * ```
 */
class SentinelCaptchaView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val webView: WebView = WebView(context)

    /** Invoked on the UI thread with the verification token once solved. */
    var onToken: ((String) -> Unit)? = null

    /** Invoked on the UI thread when the widget fails to load. */
    var onError: ((String) -> Unit)? = null

    // When true, property setters stage changes without reloading. Used so
    // configure() applies several values and reloads exactly once.
    private var suspendReload = false

    /** Public Sentinel site key. Setting a new value reloads the widget. */
    var siteKey: String = ""
        set(value) {
            field = value
            reload()
        }

    /** Optional widget type → `data-widget`. Reloads when changed. */
    var widget: String? = null
        set(value) { field = value; reload() }

    /** Optional theme → `data-theme`. Reloads when changed. */
    var theme: String? = null
        set(value) { field = value; reload() }

    /** Optional colour scheme → `data-scheme`. Reloads when changed. */
    var scheme: String? = null
        set(value) { field = value; reload() }

    /** Optional challenge difficulty → `data-difficulty`. Reloads when changed. */
    var difficulty: String? = null
        set(value) { field = value; reload() }

    /**
     * Optional verification step count (1..7) → `data-widget-steps`. Paid plans
     * only, and a floor rather than a ceiling. Reloads when changed.
     */
    var widgetSteps: Int? = null
        set(value) { field = value; reload() }

    /** Optional widget width (e.g. "full", "100%", "340px") → `data-width`. Reloads when changed. */
    var width: String? = null
        set(value) { field = value; reload() }

    /** Origin serving `sentinel.js`. Reloads when changed. */
    var baseUrl: String = SentinelCaptcha.DEFAULT_BASE_URL
        set(value) { field = value; reload() }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setUp() {
        webView.settings.apply {
            javaScriptEnabled = true        // sentinel.js requires JS
            domStorageEnabled = true        // widget may use DOM storage
            loadWithOverviewMode = true
            useWideViewPort = true
        }
        webView.setBackgroundColor(android.graphics.Color.TRANSPARENT)

        // Bridge: the page calls Sentinel.onToken(token).
        webView.addJavascriptInterface(JsBridge(), "Sentinel")

        // Surface hard load failures (no network, bad host, etc.).
        webView.webViewClient = object : WebViewClient() {
            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                // Only report failures for the main document, not sub-resources.
                if (request?.isForMainFrame == true) {
                    post { onError?.invoke(error?.description?.toString() ?: "Failed to load widget.") }
                }
            }
        }

        addView(
            webView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
        )
    }

    init {
        setUp()
    }

    /** Configure the whole widget from a [SentinelCaptcha] in one call. */
    fun configure(config: SentinelCaptcha) {
        // Stage every value with reloads suspended, then reload exactly once.
        suspendReload = true
        try {
            widget = config.widget
            theme = config.theme
            scheme = config.scheme
            difficulty = config.difficulty
            widgetSteps = config.widgetSteps
            width = config.width
            baseUrl = config.baseUrl
            siteKey = config.siteKey
        } finally {
            suspendReload = false
        }
        reload()
    }

    /** Manually rebuild and reload the widget HTML. */
    fun reload() {
        if (suspendReload) return
        if (siteKey.isBlank()) return // nothing to render yet
        val html = buildHtml(siteKey)
        // baseUrl as the document base so relative URLs in sentinel.js resolve
        // against the right origin.
        webView.loadDataWithBaseURL(baseUrl, html, "text/html", "utf-8", null)
    }

    /** Build the inline HTML document hosting the widget. */
    private fun buildHtml(key: String): String {
        val dataAttrs = buildString {
            append(" data-sitekey=\"").append(escapeHtmlAttr(key)).append('"')
            widget?.let { append(" data-widget=\"").append(escapeHtmlAttr(it)).append('"') }
            theme?.let { append(" data-theme=\"").append(escapeHtmlAttr(it)).append('"') }
            scheme?.let { append(" data-scheme=\"").append(escapeHtmlAttr(it)).append('"') }
            difficulty?.let { append(" data-difficulty=\"").append(escapeHtmlAttr(it)).append('"') }
            widgetSteps?.let { append(" data-widget-steps=\"").append(escapeHtmlAttr(it.toString())).append('"') }
            width?.let { append(" data-width=\"").append(escapeHtmlAttr(it)).append('"') }
        }
        val scriptSrc = escapeHtmlAttr("$baseUrl/sentinel.js")

        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
              <style>
                html,body{margin:0;padding:0;background:transparent;}
                .wrap{display:flex;justify-content:center;padding:8px;}
              </style>
            </head>
            <body>
              <div class="wrap">
                <div class="sentinel-captcha"$dataAttrs></div>
              </div>
              <script src="$scriptSrc" async></script>
              <script>
                (function () {
                  var sent = false;
                  function emit(token) {
                    if (sent || !token) return;
                    sent = true;
                    try { Sentinel.onToken(String(token)); } catch (e) {}
                  }
                  // Primary path: the bubbling CustomEvent.
                  document.addEventListener('sentinel:solved', function (e) {
                    emit(e && e.detail && e.detail.token);
                  }, true);
                  // Fallback path: poll the injected hidden input.
                  var poll = setInterval(function () {
                    var el = document.querySelector('input[name="sentinel-token"], #sentinel-token, .sentinel-token');
                    if (el && el.value) { emit(el.value); clearInterval(poll); }
                  }, 400);
                })();
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    /** Minimal, safe HTML attribute escaping for values placed in "…". */
    private fun escapeHtmlAttr(value: String): String =
        value.replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

    /** Releases the WebView. Call from your Activity/Fragment onDestroy. */
    fun destroy() {
        removeView(webView)
        webView.destroy()
    }

    /** JS → native bridge exposed to the page as `Sentinel`. */
    private inner class JsBridge {
        @JavascriptInterface
        fun onToken(token: String) {
            // JS interface methods run on a binder thread → hop to the UI thread.
            post { onToken?.invoke(token) }
        }
    }
}
