package com.huanchengfly.tieba.post.ui.widgets.compose.video

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Player.STATE_IDLE
import androidx.media3.common.Player.STATE_READY
import androidx.media3.common.VideoSize
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import com.huanchengfly.tieba.post.ui.widgets.compose.video.util.FlowDebouncer
import com.huanchengfly.tieba.post.ui.widgets.compose.video.util.set
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

interface OnFullScreenModeChangedListener {
    /**
     * Phase 717: fullscreen is a standalone page, not a
     * state flip inside the inline player. The listener
     * handles the transition itself (navigate to the
     * fullscreen page / pop back) and returns true; the
     * controller then leaves its isFullScreen state
     * untouched. Returning false keeps the old
     * flip-the-state behaviour.
     */
    fun onFullScreenModeChanged(isFullScreen: Boolean): Boolean
}

internal class DefaultVideoPlayerController(
    private val context: Context,
    private val initialState: VideoPlayerState,
    private val coroutineScope: CoroutineScope,
    private val fullScreenModeChangedListener: OnFullScreenModeChangedListener? = null
) : VideoPlayerController {
    private val released = AtomicBoolean(false)

    private val _state = MutableStateFlow(initialState)
    override val state: StateFlow<VideoPlayerState>
        get() = _state.asStateFlow()

    /**
     * Some properties in initial state are not applicable until player is ready.
     * These are kept in this container. Once the player is ready for the first time,
     * they are applied and removed.
     */
    private var initialStateRunner: (() -> Unit)? = {
        exoPlayer.seekTo(initialState.currentPosition)
    }

    fun <T> currentState(filter: (VideoPlayerState) -> T): T {
        return filter(_state.value)
    }

    @Composable
    fun collect(): State<VideoPlayerState> {
        return _state.collectAsStateWithLifecycle()
    }

    @SuppressLint("StateFlowValueCalledInComposition")
    @Composable
    fun <T> collect(filter: VideoPlayerState.() -> T): State<T> {
        return remember(filter) {
            // Phase 638: the 250ms position poll copies the
            // whole state; without distinct, every filtered
            // collector (controlsVisible, isPlaying, ...)
            // re-emits 4x/s even when its slice never changed.
            _state.map { it.filter() }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(
            initialValue = _state.value.filter()
        )
    }

    var videoPlayerBackgroundColor: Int = DefaultVideoPlayerBackgroundColor.value.toInt()
        set(value) {
            field = value
            playerView?.setBackgroundColor(value)
        }

    private lateinit var source: VideoPlayerSource
    private var playerView: PlayerView? = null

    private var updateDurationAndPositionJob: Job? = null
    private var autoHideControllerJob: Job? = null

    private val playerListener = object : Player.Listener {
        @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (PlaybackState.of(playbackState) == PlaybackState.READY) {
                initialStateRunner = initialStateRunner?.let {
                    it.invoke()
                    null
                }

                startPositionPolling()
            }

            _state.set {
                copy(
                    playbackState = PlaybackState.of(playbackState),
                    startedPlay = playbackState != STATE_IDLE,
                    // Recovered (retry / new source): drop the
                    // error overlay once data flows again.
                    hasError = hasError &&
                        PlaybackState.of(playbackState) == PlaybackState.IDLE
                )
            }
        }

        // Phase 637: without this, an expired link / offline /
        // decode failure left a frozen cover or endless spinner
        // with no way out but leaving the thread. Surface the
        // error so the UI can offer tap-to-retry.
        override fun onPlayerError(error: PlaybackException) {
            Log.w("VideoPlayerController", "playback error", error)
            _state.set { copy(hasError = true, isPlaying = false) }
            showControls(autoHide = false)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            _state.set {
                copy(isPlaying = playWhenReady)
            }
            if (playWhenReady) {
                startPositionPolling()
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _state.set {
                copy(videoSize = videoSize.width.toFloat() to videoSize.height.toFloat())
            }
        }
    }

    /**
     * Internal exoPlayer instance
     */
    private var _exoPlayer: ExoPlayer? = null
    private val exoPlayer: ExoPlayer
        get() = _exoPlayer ?: createExoPlayer().also { _exoPlayer = it }

    private fun createExoPlayer() = ExoPlayer.Builder(context)
        // Phase 637: request audio focus like the voice player
        // does, so other apps' audio pauses/ducks us and we
        // pause when headphones are unplugged.
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()
        .apply {
            playWhenReady = initialState.isPlaying
            addListener(playerListener)
        }

    /**
     * Not so efficient way of showing preview in video slider.
     */
    private var _previewExoPlayer: ExoPlayer? = null
    private val previewExoPlayer: ExoPlayer
        get() = _previewExoPlayer
            ?: createPreviewExoPlayer().also { _previewExoPlayer = it }

    private fun createPreviewExoPlayer() = ExoPlayer.Builder(context)
        .build()
        .apply {
            playWhenReady = false
        }

    private val previewSeekDebouncer = FlowDebouncer<Long>(200L)

    init {
        exoPlayer.playWhenReady = initialState.isPlaying

        coroutineScope.launch {
            previewSeekDebouncer.collect { position ->
                ensurePreviewExoPlayer().seekTo(position)
            }
        }
    }

    fun initialize() {
        Log.i("VideoPlayerController", "$this initialize")
        val currentState = _state.value
        exoPlayer.playWhenReady = currentState.isPlaying
        initialStateRunner = {
            exoPlayer.seekTo(currentState.currentPosition)
        }
        if (this::source.isInitialized) {
            setSource(source)
        }
        playerView?.let { playerViewAvailable(it) }
        released.set(false)
    }

    /**
     * A flag to indicate whether source is already set and waiting for
     * playerView to become available.
     */
    private val waitPlayerViewToPrepare = AtomicBoolean(false)

    override fun play() {
        // Phase 637: after an error the player sits in IDLE;
        // flipping playWhenReady alone never recovers, so a
        // play tap doubles as retry.
        if (_state.value.hasError) {
            retry()
            return
        }
        _state.set { copy(startedPlay = true) }
        if (exoPlayer.playbackState == STATE_ENDED) {
            exoPlayer.seekTo(0)
        }
        exoPlayer.playWhenReady = true
         coroutineScope.launch {
            delay(200)
            hideControls()
        }
    }

    override fun pause() {
        exoPlayer.playWhenReady = false
        showControls(false)
    }

    // Phase 637: re-prepare from the same source and play.
    // Position is kept where the player still knows it.
    fun retry() {
        _state.set { copy(hasError = false, startedPlay = true) }
        if (this::source.isInitialized && playerView != null) {
            prepare()
        } else if (this::source.isInitialized) {
            waitPlayerViewToPrepare.set(true)
        }
        exoPlayer.playWhenReady = true
        coroutineScope.launch {
            delay(200)
            hideControls()
        }
    }

    // Phase 637: backgrounding / screen-off pause. Only acts
    // when actually playing (or about to), and never creates
    // the player just to pause it.
    fun pauseIfPlaying() {
        if (_exoPlayer?.playWhenReady == true) {
            pause()
        }
    }

    override fun togglePlaying() {
        if (exoPlayer.isPlaying) pause()
        else play()
    }

    override fun quickSeekForward() {
        if (_state.value.quickSeekAction.direction != QuickSeekDirection.None) {
            // Currently animating
            return
        }
        val target = (exoPlayer.currentPosition + 10_000).coerceAtMost(exoPlayer.duration)
        exoPlayer.seekTo(target)
        updateDurationAndPosition()
        _state.set { copy(quickSeekAction = QuickSeekAction.forward()) }
    }

    override fun quickSeekRewind() {
        if (_state.value.quickSeekAction.direction != QuickSeekDirection.None) {
            // Currently animating
            return
        }
        val target = (exoPlayer.currentPosition - 10_000).coerceAtLeast(0)
        exoPlayer.seekTo(target)
        updateDurationAndPosition()
        _state.set { copy(quickSeekAction = QuickSeekAction.rewind()) }
    }

    override fun seekTo(position: Long) {
        exoPlayer.seekTo(position)
        updateDurationAndPosition()
    }

    // Phase 636: cover updates after creation (see
    // rememberVideoPlayerController).
    fun setThumbnail(thumbnailUrl: String?) {
        _state.set { copy(thumbnailUrl = thumbnailUrl) }
    }

    override fun setSource(source: VideoPlayerSource) {
        this.source = source
        _state.set { copy(hasError = false) }
        if (playerView == null) {
            waitPlayerViewToPrepare.set(true)
        } else {
            prepare()
        }
    }

    fun enableGestures(isEnabled: Boolean) {
        _state.set { copy(gesturesEnabled = isEnabled) }
    }

    fun enableControls(enabled: Boolean) {
        _state.set { copy(controlsEnabled = enabled) }
    }

    fun showControls(autoHide: Boolean = true) {
        _state.set { copy(controlsVisible = true) }
        if (autoHide) {
            autoHideControls()
        } else {
            cancelAutoHideControls()
        }
    }

    private fun cancelAutoHideControls() {
        Log.i("VideoPlayerController", "cancelAutoHideControls")
        autoHideControllerJob?.cancel()
    }

    private fun autoHideControls() {
        cancelAutoHideControls()
        Log.i("VideoPlayerController", "autoHideControls")
        autoHideControllerJob = coroutineScope.launch {
            delay(3000)
            hideControls()
        }
    }

    fun hideControls() {
        _state.set { copy(controlsVisible = false) }
    }

    fun setDraggingProgress(draggingProgress: DraggingProgress?) {
        _state.set { copy(draggingProgress = draggingProgress) }
    }

    fun setQuickSeekAction(quickSeekAction: QuickSeekAction) {
        _state.set { copy(quickSeekAction = quickSeekAction) }
    }

    // Phase 638: poll position only while it can move
    // (playing or buffering with playWhenReady). Paused /
    // ended / idle positions are static and seek/quick-seek
    // already refresh once, so the loop exits after one
    // final update instead of waking 4x/s forever. Restarted
    // on READY and on playWhenReady turning true.
    private fun startPositionPolling() {
        updateDurationAndPositionJob?.cancel()
        updateDurationAndPositionJob = coroutineScope.launch {
            while (this.isActive) {
                updateDurationAndPosition()
                val player = _exoPlayer ?: break
                if (!player.playWhenReady ||
                    player.playbackState == STATE_ENDED ||
                    player.playbackState == STATE_IDLE
                ) {
                    break
                }
                delay(250)
            }
        }
    }

    private fun updateDurationAndPosition() {
        // Nullable access so a late poll/seek after release
        // cannot resurrect a player just to read positions.
        val player = _exoPlayer ?: return
        if (player.playbackState == STATE_READY || player.playbackState == STATE_ENDED) {
            _state.set {
                copy(
                    duration = player.duration.coerceAtLeast(0),
                    currentPosition = player.currentPosition.coerceAtLeast(0),
                    secondaryProgress = player.bufferedPosition.coerceAtLeast(0),
                    isPlaying = player.isPlaying
                )
            }
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun createVideoSource(): MediaSource {
        val dataSourceFactory: DataSource.Factory = DefaultDataSource.Factory(context)

        return when (val source = source) {
            is VideoPlayerSource.Raw -> {
                ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(
                        MediaItem.fromUri(
                            RawResourceDataSource.buildRawResourceUri(
                                source.resId
                            )
                        )
                    )
            }

            is VideoPlayerSource.Network -> {
                ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(source.url))
            }
        }
    }

    private fun prepare() {
        exoPlayer.setMediaSource(createVideoSource())
        exoPlayer.prepare()
        // Phase 638: the preview player used to be created
        // and prepared here too, so every video card spun up
        // two ExoPlayers and pulled the stream twice just
        // for the seek-bar thumbnail. Now it is only created
        // on first drag (ensurePreviewExoPlayer); if it
        // already exists, keep it on the current source so
        // a source swap (636) does not preview the old video.
        _previewExoPlayer?.let { preview ->
            preview.setMediaSource(createVideoSource())
            preview.prepare()
        }
    }

    // Phase 638: create + prepare the preview player on
    // first actual use (dragging the seek bar).
    private fun ensurePreviewExoPlayer(): ExoPlayer {
        val existed = _previewExoPlayer != null
        val preview = previewExoPlayer
        if (!existed && this::source.isInitialized) {
            preview.setMediaSource(createVideoSource())
            preview.prepare()
        }
        return preview
    }

    fun playerViewAvailable(playerView: PlayerView) {
        this.playerView = playerView
        playerView.player = exoPlayer
        playerView.setBackgroundColor(videoPlayerBackgroundColor)

        if (waitPlayerViewToPrepare.compareAndSet(true, false)) {
            prepare()
        }
    }

    fun previewPlayerViewAvailable(playerView: PlayerView) {
        playerView.player = ensurePreviewExoPlayer()
    }

    fun previewSeekTo(position: Long) {
        // Phase 638: first drag creates the preview player;
        // start preparing now so the 200ms seek debounce
        // overlaps its buffering instead of stacking after it.
        ensurePreviewExoPlayer()
        // position is very accurate. Thumbnail doesn't have to be.
        // Roll to the nearest "even" integer.
        val seconds = position.toInt() / 1000
        val nearestEven = (seconds - seconds.rem(2)).toLong()
        coroutineScope.launch {
            previewSeekDebouncer.put(nearestEven * 1000)
        }
    }

    override fun reset() {
        _exoPlayer?.stop()
        _previewExoPlayer?.stop()
    }

    override fun release() {
        Log.i("VideoPlayerController", "$this is release. is released $released")
        if (released.compareAndSet(false, true)) {
            updateDurationAndPositionJob?.cancel()
            // Nullable access: never create a player (least
            // of all the lazy preview one) just to release it.
            _exoPlayer?.release()
            _previewExoPlayer?.release()
            _exoPlayer = null
            _previewExoPlayer = null
        }
    }

    override fun supportFullScreen(): Boolean {
        return fullScreenModeChangedListener != null
    }

    override fun toggleFullScreen() {
        require(fullScreenModeChangedListener != null) { "Full screen mode is not supported" }
        val target = !currentState { it.isFullScreen }
        val handled = fullScreenModeChangedListener.onFullScreenModeChanged(target)
        if (!handled) {
            _state.set { copy(isFullScreen = target) }
        }
    }

    // Phase 717: live position / playing state for the
    // inline <-> fullscreen-page handoff. The polled
    // state can lag up to 250ms, so read the player
    // directly when it exists.
    fun currentPositionMs(): Long =
        _exoPlayer?.currentPosition?.coerceAtLeast(0)
            ?: _state.value.currentPosition

    fun isPlayingNow(): Boolean =
        _exoPlayer?.playWhenReady ?: _state.value.isPlaying

    fun videoSizeNow(): Pair<Float, Float> = _state.value.videoSize

    /**
     * Phase 717: resume from the fullscreen page's final
     * state. Works in either order against initialize():
     * the state copy makes initialize()'s seek runner
     * land on [positionMs], and if the player is already
     * ready we seek immediately as well. The runner also
     * covers a player that only becomes ready later.
     */
    fun resumeAt(positionMs: Long, play: Boolean) {
        _state.set {
            copy(
                currentPosition = positionMs,
                isPlaying = play,
                startedPlay = true,
            )
        }
        initialStateRunner = {
            exoPlayer.seekTo(positionMs)
        }
        val player = _exoPlayer
        if (player != null &&
            (player.playbackState == STATE_READY ||
                player.playbackState == STATE_ENDED)
        ) {
            player.seekTo(positionMs)
            initialStateRunner = null
        }
        exoPlayer.playWhenReady = play
        if (play) {
            startPositionPolling()
        }
    }
}

val DefaultVideoPlayerBackgroundColor = Color.Black