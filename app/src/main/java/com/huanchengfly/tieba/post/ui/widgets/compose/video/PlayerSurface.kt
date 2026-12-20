package com.huanchengfly.tieba.post.ui.widgets.compose.video

import android.view.LayoutInflater
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import com.huanchengfly.tieba.post.R

@Composable
fun PlayerSurface(
    modifier: Modifier = Modifier,
    onPlayerViewAvailable: (PlayerView) -> Unit = {}
) {
    AndroidView(
        factory = { context ->
            // Phase 361: inflate instead of constructing so
            // app:surface_type="texture_view" applies (Media3
            // reads it in the constructor; there is no setter).
            // TextureView composites in the window, so the
            // backdrop recording layer can sample it safely,
            // unlike the default SurfaceView.
            val playerView = LayoutInflater.from(context)
                .inflate(R.layout.player_view_texture, null) as PlayerView
            playerView.apply {
                useController = false
                onPlayerViewAvailable(this)
            }
        },
        modifier = modifier
    )
}
