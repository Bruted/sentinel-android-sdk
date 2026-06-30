# Redeyed Sentinel — Android CAPTCHA SDK

Render the **Redeyed Sentinel** CAPTCHA inside a native Android `WebView` and
get the verification token back in Kotlin. Works in both XML layouts and
Jetpack Compose.

> **Free to use — but you need keys.** Create a Sentinel **site key** (public,
> safe to ship) and a secret **API key** (server-only) in the
> [Redeyed Lab](https://redeyed.com/lab). The SDK only renders the widget and
> returns a token; **verification happens on your server.**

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

Then add the dependency (replace `TAG` with a released Git tag, e.g. `1.0.0`):

```gradle
implementation 'com.github.redeyed:sentinel-android-sdk:TAG'
```

### Option B — Maven (after `./gradlew publish`)

```gradle
implementation 'com.redeyed:captcha:1.0.0'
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
        widget  = "behavioral",   // optional
        theme   = "auto",          // optional
        scheme  = "default"        // optional
        // baseUrl defaults to https://redeyed.com
    )
)
```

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

The app must **never** hold your secret API key. After you receive the token,
POST it from your backend:

```
POST {baseUrl}/api/v1/verify          (default baseUrl: https://redeyed.com)
Headers:
    X-Api-Key: <YOUR SECRET API KEY>
    Content-Type: application/json
Body:
    { "site_key": "redeyed-web", "token": "<token from the SDK>" }
```

The verification **succeeds** when the response has
`data.success === true` (or `success === true`). Only then should you treat the
user as human.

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

## License

MIT © 2026 Redeyed. See [LICENSE](LICENSE).
