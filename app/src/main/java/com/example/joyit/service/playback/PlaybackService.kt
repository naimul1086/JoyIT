@file:OptIn(UnstableApi::class, ExperimentalCoroutinesApi::class)

package com.example.joyit.service.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.FlagSet
import androidx.media3.common.Format
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.HeartRating
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Rating
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.joyit.R
import com.example.joyit.core.image.JoyBitmapLoader
import com.example.joyit.data.local.PlayerControlsStore
import com.example.joyit.data.lyrics.OfflineLyricsRepository
import com.example.joyit.domain.model.MediaRef
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.repository.UserDataRepository
import com.example.joyit.feature.widget.JoyMusicWidgetUpdater
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArraySet
import javax.inject.Inject

private const val TAG = "JoyPlayback"
private const val PLAYBACK_CHANNEL_ID = "joyit_playback"
private const val PLAYBACK_CHANNEL_DESC =
    "Media controls for audio playback, notifications, and lock screen"

/**
 * Owns the one and only player. The UI talks to it through a MediaController, so video, background audio,
 * system media notification, and lock-screen controls all share the same session.
 */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject
    lateinit var equalizer: EqualizerManager

    @Inject
    lateinit var vibeManager: AudioVibeManager

    @Inject
    lateinit var voiceBoostManager: VoiceBoostManager

    @Inject
    lateinit var hiResManager: HiResAudioManager

    @Inject
    lateinit var bitPerfectOutputManager: BitPerfectOutputManager

    @Inject
    lateinit var userData: UserDataRepository

    @Inject
    lateinit var lyricsRepository: OfflineLyricsRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val currentRefFlow = MutableStateFlow<MediaRef?>(null)
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var joyPlayer: JoyPlayer? = null
    private var vibeWasApplied = false
    private var wasShowingNotification = false
    private var currentAudioContentType = C.AUDIO_CONTENT_TYPE_MUSIC
    private var lyricsJob: Job? = null
    private var crossfadeJob: Job? = null
    private var crossfadeSeconds = 0
    private var fadeInUntilMs = 0L
    private var fadeInTotalMs = 0L

    private val hideSweepRunnable = Runnable {
        val player = exoPlayer
        if (player == null || !shouldShowNotification(player)) {
            cancelForegroundNotificationOnly()
        }
    }

    private val playerLogger = object : AnalyticsListener {
        override fun onAudioDecoderInitialized(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long,
        ) {
            Log.i(TAG, "Audio decoder in use: $decoderName")
            hiResManager.updateDecoderName(decoderName)
        }

        override fun onAudioInputFormatChanged(
            eventTime: AnalyticsListener.EventTime,
            format: Format,
            decoderReuseEvaluation: DecoderReuseEvaluation?,
        ) {
            val bitDepth = PcmSampleCodec.bitDepth(format.pcmEncoding)
            val isFloat = format.pcmEncoding == C.ENCODING_PCM_FLOAT
            val codecLabel = format.sampleMimeType
                ?.substringAfter('/')
                ?.uppercase()
                ?: "PCM"
            val bitrateKbps = if (format.bitrate > 0) format.bitrate / 1000 else 0
            hiResManager.updateSourceFormat(
                codec = codecLabel,
                sampleRateHz = format.sampleRate.coerceAtLeast(0),
                bitDepth = bitDepth,
                channels = format.channelCount.coerceAtLeast(0),
                bitrateKbps = bitrateKbps,
            )
            bitPerfectOutputManager.updateRequest(
                usbBitPerfectEnabled = hiResManager.state.value.usbBitPerfectEnabled,
                sampleRateHz = format.sampleRate.coerceAtLeast(0),
                bitDepth = bitDepth,
                isFloat = isFloat,
                channels = format.channelCount.coerceAtLeast(2),
            )
        }

        override fun onVideoDecoderInitialized(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long,
        ) {
            Log.i(TAG, "Video decoder in use: $decoderName")
        }

        override fun onAudioSessionIdChanged(
            eventTime: AnalyticsListener.EventTime,
            audioSessionId: Int,
        ) {
            Log.i(TAG, "Audio session id: $audioSessionId")
            equalizer.attach(audioSessionId)
        }
    }

    private val soundListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val player = exoPlayer ?: return
            if (isPlaying) equalizer.attach(player.audioSessionId)
            if (!shouldShowNotification(player)) hidePlaybackNotification()
            JoyMusicWidgetUpdater.updatePlayback(this@PlaybackService, player)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            vibeManager.clearTail()
            if (crossfadeSeconds > 0 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                val dur = (crossfadeSeconds * 850L).coerceIn(1_200L, 6_000L)
                fadeInTotalMs = dur
                fadeInUntilMs = System.currentTimeMillis() + dur
                exoPlayer?.volume = 0f
                if (crossfadeJob?.isActive != true) {
                    updateCrossfadeLoop()
                }
            } else {
                fadeInUntilMs = 0L
                if (crossfadeSeconds <= 0) {
                    exoPlayer?.volume = 1f
                }
            }
            exoPlayer?.let { player ->
                syncCurrentRef(player)
                syncLyricsMetadata(mediaItem)
                syncAudioAttributes(player)
                syncVibeToPlayer(player)
                syncNotificationVisibility(player, forceRefresh = true)
                JoyMusicWidgetUpdater.updatePlayback(this@PlaybackService, player)
            }
        }

        override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) {
            exoPlayer?.let { player ->
                syncAudioAttributes(player)
                syncVibeToPlayer(player)
                syncNotificationVisibility(player, forceRefresh = true)
            }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                    Player.EVENT_TRACKS_CHANGED,
                    Player.EVENT_TRACK_SELECTION_PARAMETERS_CHANGED,
                    Player.EVENT_REPEAT_MODE_CHANGED,
                    Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                )
            ) {
                if (!shouldShowNotification(player)) {
                    hidePlaybackNotification()
                }
                JoyMusicWidgetUpdater.updatePlayback(this@PlaybackService, player)
            }
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(SessionCommand(SessionCommand.COMMAND_CODE_SESSION_SET_RATING))
                .build()
            val playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                .add(Player.COMMAND_SEEK_TO_NEXT)
                .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                .add(Player.COMMAND_SET_REPEAT_MODE)
                .add(Player.COMMAND_SET_SHUFFLE_MODE)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setAvailablePlayerCommands(playerCommands)
                .build()
        }

        override fun onSetRating(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaId: String,
            rating: Rating,
        ): ListenableFuture<SessionResult> = handleSetRating(mediaId, rating)

        override fun onSetRating(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            rating: Rating,
        ): ListenableFuture<SessionResult> =
            handleSetRating(session.player.currentMediaItem?.mediaId, rating)

        override fun onPlaybackResumption(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val player = session.player
            if (player.mediaItemCount > 0) {
                val items = List(player.mediaItemCount) { idx -> player.getMediaItemAt(idx) }
                return Futures.immediateFuture(
                    MediaSession.MediaItemsWithStartPosition(
                        items,
                        player.currentMediaItemIndex.coerceIn(0, items.lastIndex),
                        player.currentPosition.coerceAtLeast(0L),
                    ),
                )
            }
            return super.onPlaybackResumption(session, controller)
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensurePlaybackChannel()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(PLAYBACK_CHANNEL_ID)
                .setChannelName(R.string.playback_channel_name)
                .build()
                .apply {
                    setSmallIcon(R.drawable.ic_audio)
                },
        )
        val hiResPrefs = hiResManager.state.value
        val renderers = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(hiResPrefs.preferFloatOutput || enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(hiResPrefs.preferFloatOutput || enableAudioTrackPlaybackParams)
                .setAudioProcessors(
                    arrayOf(
                        hiResManager.processor,
                        vibeManager.processor,
                        voiceBoostManager.processor,
                    ),
                )
                .build()
        }
            .setExtensionRendererMode(
                if (hiResPrefs.preferFfmpegDecoder) {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                } else {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                },
            )
            .setEnableDecoderFallback(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000,
                50_000,
                200,
                250,
            )
            .build()

        val player = ExoPlayer.Builder(this, renderers)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(10_000)
            .build()

        exoPlayer = player
        hiResManager.setVideoPictureBypass(false)
        vibeManager.setBypassed(false)
        voiceBoostManager.setBypassed(false)
        player.setSeekParameters(SeekParameters.CLOSEST_SYNC)
        player.addAnalyticsListener(playerLogger)
        player.addListener(soundListener)
        equalizer.attach(player.audioSessionId)

        val wrappedPlayer = JoyPlayer(player) {
            syncAudioAttributes(player)
            syncVibeToPlayer(player)
            syncNotificationVisibility(player, forceRefresh = true)
        }
        joyPlayer = wrappedPlayer
        val builder = MediaSession.Builder(this, wrappedPlayer)
            .setCallback(sessionCallback)
            .setBitmapLoader(JoyBitmapLoader(this))
        packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
            builder.setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    launch,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
        }
        mediaSession = builder.build()

        // Keep system media player / lock screen heart icon synced with Room favorites.
        serviceScope.launch {
            currentRefFlow
                .flatMapLatest { ref ->
                    if (ref == null) flowOf(false) else userData.observeIsFavorite(ref)
                }
                .distinctUntilChanged()
                .collect { liked ->
                    joyPlayer?.updateFavorite(liked)
                }
        }

        val initialControls = PlayerControlsStore.ensureLoaded(this)
        player.pauseAtEndOfMediaItems = !initialControls.gaplessEnabled
        crossfadeSeconds = initialControls.crossfadeSeconds
        serviceScope.launch {
            PlayerControlsStore.prefs.collect { prefs ->
                exoPlayer?.pauseAtEndOfMediaItems = !prefs.gaplessEnabled
                crossfadeSeconds = prefs.crossfadeSeconds
                updateCrossfadeLoop()
            }
        }

        bitPerfectOutputManager.start()
        serviceScope.launch {
            vibeManager.state.collect {
                exoPlayer?.let(::syncVibeToPlayer)
            }
        }
        serviceScope.launch {
            hiResManager.state.collect { hiRes ->
                val bitPerfect = hiRes.bitPerfectMode
                vibeManager.setBitPerfectBypass(bitPerfect)
                voiceBoostManager.setBitPerfectBypass(bitPerfect)
                // Suppress legacy platform audiofx whenever Bit-Perfect OR 64-bit Custom EQ is active.
                equalizer.setExternalBypass(bitPerfect || hiRes.eqEnabled)
                val src = hiResManager.audioPath.value
                bitPerfectOutputManager.updateRequest(
                    usbBitPerfectEnabled = hiRes.usbBitPerfectEnabled,
                    sampleRateHz = src.sourceSampleRateHz,
                    bitDepth = src.sourceBitDepth,
                    isFloat = hiRes.preferFloatOutput,
                    channels = src.sourceChannels.coerceAtLeast(2),
                )
            }
        }
        serviceScope.launch {
            bitPerfectOutputManager.routeState.collect { route ->
                hiResManager.updateOutputRoute(route, hiResManager.state.value.preferFloatOutput)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        if (shouldShowNotification(session.player)) {
            mainHandler.removeCallbacks(hideSweepRunnable)
            super.onUpdateNotification(session, startInForegroundRequired)
        } else {
            hidePlaybackNotification()
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        JoyMusicWidgetUpdater.updatePlaybackPaused(this)
        bitPerfectOutputManager.stop()
        crossfadeJob?.cancel()
        exoPlayer?.volume = 1f
        lyricsJob?.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        serviceScope.cancel()
        exoPlayer?.removeListener(soundListener)
        exoPlayer?.removeAnalyticsListener(playerLogger)
        exoPlayer?.let { equalizer.release(it.audioSessionId) }
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        joyPlayer = null
        exoPlayer = null
        super.onDestroy()
    }

    private fun handleSetRating(mediaId: String?, rating: Rating): ListenableFuture<SessionResult> {
        val ref = mediaRefFromId(mediaId) ?: currentRefFlow.value
        if (ref != null) {
            val currentLiked = joyPlayer?.currentFavorite == true
            val desired = (rating as? HeartRating)?.isHeart ?: !currentLiked
            joyPlayer?.updateFavorite(desired)
            serviceScope.launch {
                userData.setFavorite(ref, desired)
            }
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }

    private fun syncCurrentRef(player: Player) {
        currentRefFlow.value = mediaRefFromId(player.currentMediaItem?.mediaId)
    }

    private fun mediaRefFromId(mediaId: String?): MediaRef? {
        val audioId = MediaIds.audioIdOrNull(mediaId)
        if (audioId != null) return MediaRef(MediaType.AUDIO, audioId)
        val videoId = MediaIds.videoIdOrNull(mediaId)
        if (videoId != null) return MediaRef(MediaType.VIDEO, videoId)
        return null
    }

    private fun syncLyricsMetadata(mediaItem: MediaItem?) {
        lyricsJob?.cancel()
        if (mediaItem == null) {
            joyPlayer?.updateLyricsText(null)
            return
        }
        val mediaId = mediaItem.mediaId
        val uri = mediaItem.localConfiguration?.uri?.toString().orEmpty()
        val title = mediaItem.mediaMetadata.title?.toString().orEmpty()
        joyPlayer?.updateLyricsText(null)
        lyricsJob = serviceScope.launch {
            val doc = runCatching {
                lyricsRepository.loadForTrack(mediaId = mediaId, uri = uri, title = title)
            }.getOrNull()
            if (exoPlayer?.currentMediaItem?.mediaId == mediaId) {
                val lyricsBody = doc?.lines
                    ?.joinToString("\n") { it.text }
                    ?.takeIf { it.isNotBlank() }
                joyPlayer?.updateLyricsText(lyricsBody)
            }
        }
    }

    private fun ensurePlaybackChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = nm.getNotificationChannel(PLAYBACK_CHANNEL_ID)
        if (existing != null) {
            if (existing.description != PLAYBACK_CHANNEL_DESC) {
                existing.description = PLAYBACK_CHANNEL_DESC
                nm.createNotificationChannel(existing)
            }
            return
        }
        val channel = NotificationChannel(
            PLAYBACK_CHANNEL_ID,
            getString(R.string.playback_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            description = PLAYBACK_CHANNEL_DESC
        }
        nm.createNotificationChannel(channel)
    }

    private fun syncAudioAttributes(player: ExoPlayer) {
        val current = player.currentMediaItem
        val videoWithPicture = current != null &&
                isVideoItem(current) &&
                !player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_VIDEO)
        val desiredType = if (videoWithPicture) {
            C.AUDIO_CONTENT_TYPE_MOVIE
        } else {
            C.AUDIO_CONTENT_TYPE_MUSIC
        }
        if (desiredType != currentAudioContentType) {
            currentAudioContentType = desiredType
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(desiredType)
                    .build(),
                true,
            )
        }
    }

    private fun syncNotificationVisibility(player: Player, forceRefresh: Boolean) {
        val nowShouldShow = shouldShowNotification(player)
        val changed = nowShouldShow != wasShowingNotification
        wasShowingNotification = nowShouldShow
        if (nowShouldShow) {
            mainHandler.removeCallbacks(hideSweepRunnable)
            if (forceRefresh || changed) {
                joyPlayer?.refreshSessionMetadata()
                mediaSession?.let { session ->
                    onUpdateNotification(session, player.playWhenReady)
                }
            }
        } else {
            if (changed) {
                joyPlayer?.refreshSessionMetadata()
            }
            hidePlaybackNotification()
        }
    }

    private fun shouldShowNotification(player: Player): Boolean {
        val current = player.currentMediaItem ?: return false
        if (player.mediaItemCount == 0) return false
        if (!isVideoItem(current)) return true
        return player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_VIDEO)
    }

    private fun cancelForegroundNotificationOnly() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID)
    }

    private fun hidePlaybackNotification() {
        cancelForegroundNotificationOnly()
        mainHandler.removeCallbacks(hideSweepRunnable)
        mainHandler.post(hideSweepRunnable)
        mainHandler.postDelayed(hideSweepRunnable, 160L)
        mainHandler.postDelayed(hideSweepRunnable, 450L)
    }

    private fun syncVibeToPlayer(player: Player) {
        val current = player.currentMediaItem
        val videoPlayingWithPicture = current != null &&
                isVideoItem(current) &&
                !player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_VIDEO)
        if (videoPlayingWithPicture) {
            hiResManager.setVideoPictureBypass(true)
            vibeManager.setBypassed(true)
            if (vibeWasApplied) {
                player.playbackParameters = PlaybackParameters.DEFAULT
                vibeWasApplied = false
            }
            return
        }
        hiResManager.setVideoPictureBypass(false)
        val vibe = vibeManager.state.value
        vibeManager.setBypassed(false)
        voiceBoostManager.setBypassed(false)
        if (vibe.isActive) {
            player.playbackParameters = PlaybackParameters(vibe.effectiveSpeed, vibe.effectivePitch)
            vibeWasApplied = true
        } else if (vibeWasApplied) {
            player.playbackParameters = PlaybackParameters.DEFAULT
            vibeWasApplied = false
        }
    }

    private fun updateCrossfadeLoop() {
        crossfadeJob?.cancel()
        if (crossfadeSeconds <= 0) {
            fadeInUntilMs = 0L
            exoPlayer?.volume = 1f
            return
        }
        crossfadeJob = serviceScope.launch {
            while (crossfadeSeconds > 0) {
                val player = exoPlayer
                if (player != null && player.isPlaying) {
                    val current = player.currentMediaItem
                    val videoWithPicture = current != null &&
                            isVideoItem(current) &&
                            !player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_VIDEO)
                    if (videoWithPicture) {
                        if (player.volume != 1f) player.volume = 1f
                    } else {
                        val fadeOutWindowMs = crossfadeSeconds * 1_000L
                        val duration = player.duration
                        val pos = player.currentPosition.coerceAtLeast(0L)
                        val remaining = if (duration > 0L && duration != C.TIME_UNSET) duration - pos else Long.MAX_VALUE
                        val canContinue = player.hasNextMediaItem() || player.repeatMode != Player.REPEAT_MODE_OFF

                        val outVol = if (
                            canContinue &&
                            duration > fadeOutWindowMs + 2_000L &&
                            remaining in 0L..fadeOutWindowMs
                        ) {
                            val p = (remaining.toFloat() / fadeOutWindowMs.toFloat()).coerceIn(0f, 1f)
                            p * p
                        } else {
                            1f
                        }

                        val now = System.currentTimeMillis()
                        val inVol = if (now < fadeInUntilMs && fadeInTotalMs > 0L) {
                            val elapsed = (fadeInTotalMs - (fadeInUntilMs - now)).coerceAtLeast(0L)
                            val p = (elapsed.toFloat() / fadeInTotalMs.toFloat()).coerceIn(0f, 1f)
                            1f - (1f - p) * (1f - p)
                        } else {
                            1f
                        }

                        val targetVol = minOf(inVol, outVol).coerceIn(0f, 1f)
                        if (kotlin.math.abs(player.volume - targetVol) > 0.005f) {
                            player.volume = targetVol
                        }
                    }
                } else if (player != null && player.volume != 1f) {
                    player.volume = 1f
                }
                delay(40L)
            }
        }
    }
}

private fun isVideoItem(item: MediaItem): Boolean =
    MediaIds.isVideo(item.mediaId) ||
            item.mediaMetadata.mediaType == MediaMetadata.MEDIA_TYPE_VIDEO

private val QUEUE_COMMANDS = setOf(
    Player.COMMAND_SEEK_TO_NEXT,
    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
    Player.COMMAND_SEEK_TO_PREVIOUS,
    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
)

private class JoyPlayer(
    player: Player,
    private val onTrackSelectionUpdated: () -> Unit,
) : ForwardingPlayer(player) {
    private val listeners = CopyOnWriteArraySet<Player.Listener>()

    @Volatile
    var currentFavorite: Boolean = false
        private set

    @Volatile
    private var currentLyricsText: String? = null

    fun updateFavorite(favorite: Boolean) {
        if (currentFavorite != favorite) {
            currentFavorite = favorite
            refreshSessionMetadata()
        }
    }

    fun updateLyricsText(lyrics: String?) {
        val normalized = lyrics?.takeIf { it.isNotBlank() }
        if (currentLyricsText != normalized) {
            currentLyricsText = normalized
            refreshSessionMetadata()
        }
    }

    override fun setTrackSelectionParameters(parameters: TrackSelectionParameters) {
        super.setTrackSelectionParameters(parameters)
        onTrackSelectionUpdated()
    }

    override fun addListener(listener: Player.Listener) {
        listeners.add(listener)
        super.addListener(listener)
    }

    override fun removeListener(listener: Player.Listener) {
        listeners.remove(listener)
        super.removeListener(listener)
    }

    override fun getAvailableCommands(): Player.Commands {
        val base = super.getAvailableCommands()
        if (mediaItemCount <= 1) return base
        return base.buildUpon()
            .add(Player.COMMAND_SEEK_TO_NEXT)
            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            .build()
    }

    override fun isCommandAvailable(command: Int): Boolean {
        if (mediaItemCount > 1 && command in QUEUE_COMMANDS) return true
        return super.isCommandAvailable(command)
    }

    override fun getMediaMetadata(): MediaMetadata {
        val base = super.getMediaMetadata()
        val current = currentMediaItem ?: return base
        val isVideo = isVideoItem(current)
        val inVideoAudioMode = isVideo &&
                trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_VIDEO)
        if (isVideo && !inVideoAudioMode) return base
        val extras = Bundle(base.extras ?: Bundle()).apply {
            currentLyricsText?.let { lyrics ->
                putString("android.media.metadata.LYRICS", lyrics)
                putString("lyrics", lyrics)
            }
        }
        val builder = base.buildUpon()
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .setUserRating(HeartRating(currentFavorite))
            .setExtras(extras)
        if (base.displayTitle.isNullOrBlank() && !base.title.isNullOrBlank()) {
            builder.setDisplayTitle(base.title)
        }
        if (base.artist.isNullOrBlank()) {
            builder.setArtist(if (inVideoAudioMode) "JoyIT Audio" else "Unknown artist")
        }
        if (base.albumTitle.isNullOrBlank()) {
            builder.setAlbumTitle("JoyIT")
        }
        if (base.artworkUri == null) {
            current.localConfiguration?.uri?.let { builder.setArtworkUri(it) }
        }
        return builder.build()
    }

    fun refreshSessionMetadata() {
        val meta = mediaMetadata
        val events = Player.Events(
            FlagSet.Builder()
                .add(Player.EVENT_MEDIA_METADATA_CHANGED)
                .build(),
        )
        listeners.forEach { listener ->
            listener.onMediaMetadataChanged(meta)
            listener.onEvents(this, events)
        }
    }

    private fun moveInQueue(step: Int) {
        val target = currentMediaItemIndex + step
        if (target in 0 until mediaItemCount) seekTo(target, C.TIME_UNSET)
    }

    override fun seekToNext() {
        if (repeatMode == Player.REPEAT_MODE_ONE) moveInQueue(1) else super.seekToNext()
    }

    override fun seekToNextMediaItem() {
        if (repeatMode == Player.REPEAT_MODE_ONE) moveInQueue(1) else super.seekToNextMediaItem()
    }

    override fun seekToPreviousMediaItem() {
        if (repeatMode == Player.REPEAT_MODE_ONE) moveInQueue(-1) else super.seekToPreviousMediaItem()
    }

    override fun seekToPrevious() {
        if (repeatMode == Player.REPEAT_MODE_ONE) {
            if (currentPosition > maxSeekToPreviousPosition || currentMediaItemIndex == 0) {
                seekTo(currentMediaItemIndex, 0L)
            } else {
                moveInQueue(-1)
            }
        } else {
            super.seekToPrevious()
        }
    }
}