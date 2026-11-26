package com.zmod.ad5x.control.ui.components

import android.webkit.WebView
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun CameraPreview(url: String, modifier: Modifier = Modifier) {
    // `key` recreates the WebView only when the URL really changes. Loading MJPEG in
    // `update` would reload the stream on every recomposition (poll) and cause ANR.
    key(url) {
        AndroidView(
            modifier = modifier.fillMaxWidth().height(260.dp)
                .border(1.dp, Color.DarkGray, RoundedCornerShape(12.dp)),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = false
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    setBackgroundColor(android.graphics.Color.BLACK)
                    loadUrl(url)
                }
            },
        )
    }
}
