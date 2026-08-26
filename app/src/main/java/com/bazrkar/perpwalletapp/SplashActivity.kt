package com.bazrkar.perpwalletapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

class SplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            VideoSplashScreen(
                onFinish = {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
            )
        }
    }
}

@Composable
fun VideoSplashScreen(onFinish: () -> Unit) {

    val context = androidx.compose.ui.platform.LocalContext.current

    // ویدیو داخل raw
    val videoUri = Uri.parse("android.resource://${context.packageName}/${R.raw.splash}")

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val player = ExoPlayer.Builder(ctx).build().apply {
                    val mediaItem = MediaItem.fromUri(videoUri)
                    setMediaItem(mediaItem)
                    prepare()
                    playWhenReady = true
                }

                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                }
            }
        )
    }

    // وقتی ویدیو تمام شد → وارد main شو
    LaunchedEffect(Unit) {
        delay(4800)  // طول ویدیو تو
        onFinish()
    }
}
