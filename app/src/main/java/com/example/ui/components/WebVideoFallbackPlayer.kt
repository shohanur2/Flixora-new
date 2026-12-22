package com.example.ui.components

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

class WebVideoController {
    internal var webView: WebView? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun eval(script: String) {
        mainHandler.post {
            webView?.evaluateJavascript(script, null)
        }
    }

    fun play() = eval("if(window.__fxv){window.__fxv.play();}")
    fun pause() = eval("if(window.__fxv){window.__fxv.pause();}")
    fun togglePlayPause() = eval("if(window.__fxv){if(window.__fxv.paused)window.__fxv.play();else window.__fxv.pause();}")
    fun seekTo(ms: Long) = eval("if(window.__fxv){window.__fxv.currentTime=${(ms / 1000.0).coerceAtLeast(0.0)};}")
    fun setSpeed(speed: Float) = eval("if(window.__fxv){window.__fxv.playbackRate=${speed.coerceIn(0.5f, 2f)};}")

    fun release() {
        mainHandler.post {
            webView?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.destroy()
                }
            }
            webView = null
        }
    }
}

data class WebVideoState(
    val positionMs: Long,
    val durationMs: Long,
    val bufferedMs: Long,
    val isPlaying: Boolean,
    val isBuffering: Boolean,
    val ended: Boolean,
    val errorCode: Int,
    val errorMessage: String
)

private const val WEB_PLAYER_BASE_URL = "https://movie-box.co/"

private fun buildVideoHtml(videoUrl: String, startPosMs: Long, speed: Float): String {
    val safeUrl = JSONObject.quote(videoUrl)
    val startSec = (startPosMs / 1000.0).coerceAtLeast(0.0)
    val safeSpeed = speed.coerceIn(0.5f, 2f)
    return """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
<meta name="referrer" content="origin"/>
<style>
  html,body{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;}
  video{width:100%;height:100%;object-fit:contain;background:#000;}
</style>
</head>
<body>
<video id="v" referrerpolicy="origin" playsinline webkit-playsinline autoplay preload="auto"></video>
<script>
(function(){
  var v = document.getElementById('v');
  window.__fxv = v;
  var seekedStart = false;
  var lastEmit = 0;

  function emit(force, ended, errCode, errMsg){
    var now = Date.now();
    if(!force && now - lastEmit < 250) return;
    lastEmit = now;
    var pos = isFinite(v.currentTime) ? Math.floor(v.currentTime * 1000) : 0;
    var dur = isFinite(v.duration) && v.duration > 0 ? Math.floor(v.duration * 1000) : 0;
    var buf = 0;
    try {
      if (v.buffered && v.buffered.length > 0) {
        buf = Math.floor(v.buffered.end(v.buffered.length - 1) * 1000);
      }
    } catch(e){}
    var playing = !v.paused && !v.ended && v.readyState >= 2;
    var buffering = v.readyState < 3 && !v.ended && !errCode;
    if (window.FlixoraBridge && window.FlixoraBridge.onState) {
      window.FlixoraBridge.onState(pos, dur, buf, playing, buffering, !!ended, errCode || 0, errMsg || '');
    }
  }

  v.addEventListener('loadedmetadata', function(){
    v.playbackRate = $safeSpeed;
    if (!seekedStart && $startSec > 1.0) {
      seekedStart = true;
      try { v.currentTime = $startSec; } catch(e){}
    }
    emit(true, false, 0, '');
  });
  v.addEventListener('canplay', function(){
    emit(true, false, 0, '');
    var p = v.play();
    if (p && p.catch) p.catch(function(){});
  });
  v.addEventListener('play', function(){ emit(true, false, 0, ''); });
  v.addEventListener('playing', function(){ emit(true, false, 0, ''); });
  v.addEventListener('pause', function(){ emit(true, false, 0, ''); });
  v.addEventListener('waiting', function(){ emit(true, false, 0, ''); });
  v.addEventListener('seeking', function(){ emit(true, false, 0, ''); });
  v.addEventListener('seeked', function(){ emit(true, false, 0, ''); });
  v.addEventListener('timeupdate', function(){ emit(false, false, 0, ''); });
  v.addEventListener('progress', function(){ emit(false, false, 0, ''); });
  v.addEventListener('ended', function(){ emit(true, true, 0, ''); });
  v.addEventListener('error', function(){
    var err = v.error;
    var code = err ? err.code : 4;
    var baseMsg = (err && err.message) ? err.message : ('MediaError ' + code);
    if (window.fetch) {
      fetch($safeUrl, { method: 'GET', headers: { 'Range': 'bytes=0-1' }, referrerPolicy: 'origin' })
        .then(function(r){ emit(true, false, code, 'HTTP ' + r.status + ' (' + baseMsg + ')'); })
        .catch(function(){ emit(true, false, code, baseMsg); });
    } else {
      emit(true, false, code, baseMsg);
    }
  });

  v.src = $safeUrl;
  v.load();
  var p0 = v.play();
  if (p0 && p0.catch) p0.catch(function(){});
  setInterval(function(){ emit(false, v.ended, 0, ''); }, 400);
})();
</script>
</body>
</html>
""".trimIndent()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebVideoFallbackPlayer(
    url: String,
    startPositionMs: Long,
    playbackSpeed: Float,
    controller: WebVideoController,
    onStateUpdate: (WebVideoState) -> Unit,
    modifier: Modifier = Modifier
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val validUrl = remember(url) {
        if (url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)) url else ""
    }

    val bridge = remember(onStateUpdate) {
        object {
            @JavascriptInterface
            fun onState(
                posMs: Long,
                durMs: Long,
                bufferedMs: Long,
                isPlaying: Boolean,
                isBuffering: Boolean,
                ended: Boolean,
                errCode: Int,
                errMsg: String
            ) {
                mainHandler.post {
                    onStateUpdate(
                        WebVideoState(
                            positionMs = posMs.coerceAtLeast(0L),
                            durationMs = durMs.coerceAtLeast(0L),
                            bufferedMs = bufferedMs.coerceAtLeast(0L),
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            ended = ended,
                            errorCode = errCode,
                            errorMessage = errMsg
                        )
                    )
                }
            }
        }
    }

    DisposableEffect(controller) {
        onDispose {
            controller.release()
        }
    }

    var lastLoadedUrl = remember { arrayOf("") }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(android.graphics.Color.BLACK)
                isClickable = false
                isFocusable = false
                isFocusableInTouchMode = false
                settings.apply {
                    javaScriptEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    domStorageEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    userAgentString = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36"
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean = true
                }
                addJavascriptInterface(bridge, "FlixoraBridge")
                controller.webView = this
                if (validUrl.isNotEmpty()) {
                    lastLoadedUrl[0] = validUrl
                    loadDataWithBaseURL(
                        WEB_PLAYER_BASE_URL,
                        buildVideoHtml(validUrl, startPositionMs, playbackSpeed),
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            }
        },
        modifier = modifier
    )

    LaunchedEffect(validUrl) {
        if (validUrl.isNotEmpty() && lastLoadedUrl[0] != validUrl) {
            lastLoadedUrl[0] = validUrl
            controller.webView?.loadDataWithBaseURL(
                WEB_PLAYER_BASE_URL,
                buildVideoHtml(validUrl, startPositionMs, playbackSpeed),
                "text/html",
                "UTF-8",
                null
            )
        }
    }

    LaunchedEffect(playbackSpeed) {
        controller.setSpeed(playbackSpeed)
    }
}
