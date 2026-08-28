package com.redeyed.captcha

/**
 * Immutable configuration for a Sentinel CAPTCHA widget.
 *
 * The **only** required value is the public [siteKey] you create in the
 * Redeyed Lab (https://redeyed.com/lab). The site key is safe to ship inside
 * the app — it is public by design. Your secret **API key is never used in the
 * app**: verification happens on your own server (see the README).
 *
 * @property siteKey  Public Sentinel site key, e.g. "redeyed-web".
 * @property widget   Optional challenge type (e.g. "adaptive", "all",
 *                    "behavioral", "press_hold", "shape_match").
 *                    Maps to the `data-widget` attribute.
 * @property theme    Optional theme (e.g. "auto", "light", "dark").
 *                    Maps to the `data-theme` attribute.
 * @property scheme   Optional colour scheme. Maps to the `data-scheme`
 *                    attribute. One of: "default", "ocean", "forest", "sunset",
 *                    "graphite", "royalty", "ruby", "hacker", "monochrome",
 *                    "midnight", "aurora". ("midnight"/"aurora" are premium and
 *                    the server enforces entitlement.)
 * @property difficulty Optional challenge difficulty ("easy", "medium", "hard",
 *                    "max", or "1".."6"). Maps to the `data-difficulty`
 *                    attribute. Only raises difficulty above the adaptive baseline.
 * @property widgetSteps Optional number of verification steps (1..7). Maps to
 *                    the `data-widget-steps` attribute. Paid plans only, and a
 *                    floor: it raises the step count above the adaptive
 *                    baseline and never lowers it.
 * @property width    Optional widget width (e.g. "full", "100%", "340px").
 *                    Maps to the `data-width` attribute. Emitted only when set.
 * @property baseUrl  Origin that serves `sentinel.js`. Defaults to the
 *                    Redeyed production host. Override only for a custom endpoint.
 */
data class SentinelCaptcha @JvmOverloads constructor(
    val siteKey: String,
    val widget: String? = null,
    val theme: String? = null,
    val scheme: String? = null,
    val difficulty: String? = null,
    val widgetSteps: Int? = null,
    val width: String? = null,
    val baseUrl: String = DEFAULT_BASE_URL,
) {
    init {
        require(siteKey.isNotBlank()) { "Sentinel siteKey must not be blank." }
    }

    companion object {
        /** Default origin for the hosted Sentinel widget. */
        const val DEFAULT_BASE_URL: String = "https://redeyed.com"
    }
}
