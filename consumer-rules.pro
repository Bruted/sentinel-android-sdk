# The JS bridge methods are invoked reflectively by the WebView at runtime,
# so keep the @JavascriptInterface members from being stripped/renamed.
-keepclassmembers class com.redeyed.captcha.** {
    @android.webkit.JavascriptInterface <methods>;
}
