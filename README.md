# Redeyed Sentinel — Android CAPTCHA SDK

Render the **Redeyed Sentinel** CAPTCHA inside a native Android `WebView` and
get the verification token back in Kotlin. Works in both XML layouts and
Jetpack Compose.

> **Free to use — but you need keys.** Create a Sentinel **Site Key** (public,
> safe to ship) and a **Secret Key** (server-only) in the
> [Redeyed Lab](https://redeyed.com/lab) → Sentinel → Sites. The SDK only
> renders the widget and returns a token; **verification happens on your
> server.**

---

## Install

### Option A — JitPack (recommended)

In your **root** `settings.gradle`:

```gradle
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

Then add the dependency (replace `TAG` with a released Git tag, e.g. `1.0.1`):

```gradle
implementation 'com.github.bruted:sentinel-android-sdk:TAG'
```

### Option B — Maven (after `./gradlew publish`)

```gradle
implementation 'com.redeyed:captcha:1.0.1'
```

### Option C — Local module

Copy this folder into your project and add to `settings.gradle`:

```gradle
include ':captcha-android-sdk'
```

```gradle
implementation project(':captcha-android-sdk')
```

The library declares the `INTERNET` permission and requires **minSdk 24**.

---

## Usage (XML)

```xml
<com.redeyed.captcha.SentinelCaptchaView
    android:id="@+id/captcha"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />
```

```kotlin
val captcha = findViewById<SentinelCaptchaView>(R.id.captcha)
captcha.onToken = { token ->
    // Send to YOUR server — never verify in the app.
    sendTokenToServer(token)
}
captcha.onError = { message -> showError(message) }
captcha.siteKey = "redeyed-web"   // assigning the site key loads the widget
```

Or configure everything at once:

```kotlin
captcha.onToken = { token -> sendTokenToServer(token) }
captcha.configure(
    SentinelCaptcha(
        siteKey = "redeyed-web",
        widget     = "behavioral",   // optional
        theme      = "auto",          // optional
        scheme     = "default",       // optional: see schemes below
        difficulty = "medium",        // optional: easy|medium|hard|max or 1-6
        width      = "full"           // optional → data-width (e.g. full|100%|340px)
        // baseUrl defaults to https://redeyed.com
    )
)
```

**Colour schemes** (`scheme` → `data-scheme`): `default`, `ocean`, `forest`,
`sunset`, `graphite`, `royalty`, `ruby`, `hacker`, `monochrome`, `midnight`,
`aurora`. (`midnight` and `aurora` are premium/animated; entitlement is enforced
server-side.)

## Usage (Jetpack Compose)

```kotlin
@Composable
fun Captcha(onToken: (String) -> Unit) {
    AndroidView(
        modifier = Modifier.fillMaxWidth().height(120.dp),
        factory = { ctx ->
            SentinelCaptchaView(ctx).apply {
                this.onToken = onToken
                siteKey = "redeyed-web"
            }
        }
    )
}
```

Call `captcha.destroy()` from your Activity/Fragment `onDestroy()` to release
the WebView.

---

## Server-side verification (required)

The app must **never** hold your Secret Key. After you receive the token,
POST it from your backend:

```
POST {baseUrl}/sentinel/siteverify   (default baseUrl: https://redeyed.com)
Headers:
    Content-Type: application/json
Body:
    { "secret": "<YOUR SECRET KEY>", "response": "<token from the SDK>" }
```

You may also include an optional `"remoteip"` field with the end user's IP. The
verification **succeeds** when the response has `success === true`; the response
also carries `outcome` and `score`. Only then should you treat the user as
human. The Secret Key is shown once in the Redeyed Lab → Sentinel → Sites and
stays server-side.

---

## How it works

The view loads an inline HTML document into the WebView containing:

```html
<script src="{baseUrl}/sentinel.js" async></script>
<div class="sentinel-captcha" data-sitekey="{siteKey}" ...></div>
```

Inside that page it listens for the bubbling `sentinel:solved` CustomEvent
(token in `event.detail.token`), with a fallback that reads the injected hidden
`sentinel-token` input. The token is bridged to native via an
`@JavascriptInterface` named **`Sentinel`** → your `onToken` callback. The site
key is HTML-attribute-escaped before being injected.

## Changelog

### 1.0.1
- Add `width` option (`data-width`) and `midnight`/`aurora` schemes.

## License

MIT © 2026 Redeyed. See [LICENSE](LICENSE).
