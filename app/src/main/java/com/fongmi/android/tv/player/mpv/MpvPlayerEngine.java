package com.fongmi.android.tv.player.mpv;

import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.media3.common.C;
import androidx.media3.common.DecoderMode;
import androidx.media3.common.DiscMenuController;
import androidx.media3.common.DolbyVisionOutputPolicy;
import androidx.media3.common.Format;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.text.SubtitleSelection.PrimaryResult;
import androidx.media3.common.Tracks;
import androidx.media3.common.audio.BufferedPlaybackPcmCapture;
import androidx.media3.common.audio.PlaybackPcmCapture;
import androidx.media3.common.text.CueGroup;
import androidx.media3.common.text.SubtitleContent;
import androidx.media3.common.text.SubtitleOffsets;
import androidx.media3.common.text.SubtitleSelectionState;
import androidx.media3.common.util.Consumer;
import androidx.media3.exoplayer.text.SubtitleTrackInfo;
import androidx.media3.mpvplayer.MpvPlayer;
import androidx.media3.mpvplayer.VideoOutputOption;
import androidx.media3.mpvplayer.MpvPlayerConfig;

import com.fongmi.android.tv.App;
import com.fongmi.android.tv.R;
import com.fongmi.android.tv.player.audio.AudioSubtitleTranslation;
import com.fongmi.android.tv.player.audio.RealtimeAudioTranslation;
import com.fongmi.android.tv.player.effect.PlayerEffect;
import com.fongmi.android.tv.player.engine.PlayerEngine;
import com.fongmi.android.tv.player.exo.ExoMediaSourceFactory;
import com.fongmi.android.tv.player.media.MediaItemFactory;
import com.fongmi.android.tv.player.media.PlaySpec;
import com.fongmi.android.tv.server.LogSession;
import com.fongmi.android.tv.setting.OutputSetting;
import com.fongmi.android.tv.setting.OutputSetting.Anime4kMode;
import com.fongmi.android.tv.setting.SubtitleSetting;
import com.fongmi.android.tv.utils.UrlUtil;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;

import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

import okhttp3.WebSocket;

public class MpvPlayerEngine implements PlayerEngine, Player.Listener {

    private final MpvErrorMessageProvider provider;
    private final MpvPlayerEffect effect;
    private final MpvScriptSession scripts;
    private final MpvAnime4k anime4k;
    private final MpvPlayer player;
    private final AudioSubtitleTranslation audioTranslation;
    private final String proxyUrl;
    private final int preloadSeconds;
    private final boolean gpuNext;
    private final boolean vulkan;
    private final boolean directVideoOutput;
    private final boolean audioPassThrough;
    private final int dolbyVisionOutputPolicy;
    private final DecoderMode videoDecoderMode;
    @Nullable private TrackSelectionOverride requestedSecondarySelection;
    private final Runnable updateLog = this::updateLogLevel;
    private final Runnable logListener = () -> App.post(updateLog);
    @Nullable private Runnable audioOutputListener;

    public MpvPlayerEngine(Player.Listener listener) {
        this(listener, RealtimeAudioTranslation::openSocket);
    }

    MpvPlayerEngine(Player.Listener listener, WebSocket.Factory translationSocket) {
        List<MpvScripts.Item> scriptItems = MpvUtil.readScripts();
        this.proxyUrl = UrlUtil.getProxyPrefix();
        this.preloadSeconds = MpvUtil.getPreloadSeconds();
        int motionFps = OutputSetting.getMotionFps();
        boolean vulkanSupported = MpvUtil.isVulkanSupported();
        this.gpuNext = OutputSetting.isMpvGpuNext();
        this.vulkan = OutputSetting.isMpvVulkan();
        this.directVideoOutput = OutputSetting.isMpvDirectVideoOutput();
        this.audioPassThrough = OutputSetting.isAudioPassThrough();
        this.dolbyVisionOutputPolicy = OutputSetting.getDolbyVisionOutputPolicy();
        this.videoDecoderMode = com.fongmi.android.tv.setting.PlayerSetting
                .getDecoderMode(com.fongmi.android.tv.setting.PlayerSetting.ENGINE_MPV, C.TRACK_TYPE_VIDEO);
        MpvPlayerConfig config = MpvUtil.buildConfig(gpuNext, vulkan, preloadSeconds, proxyUrl, motionFps, vulkanSupported);
        this.player = MpvUtil.buildPlayer(listener, config);
        // Bundled mpv AAR has no media-uri resolver, disc data-source
        // provider, SABR track source or PCM capture tap; proxy URIs
        // are resolved by MediaItemFactory, ISO/DRM/SABR route to Exo,
        // and realtime audio translation reports PCM unavailable.
        this.audioTranslation = new AudioSubtitleTranslation(player, new BufferedPlaybackPcmCapture(PlaybackPcmCapture.UNAVAILABLE), translationSocket, this::getAudioTranslationOutputError);
        this.scripts = new MpvScriptSession(player, scriptItems);
        this.anime4k = new MpvAnime4k(player);
        this.provider = new MpvErrorMessageProvider();
        this.effect = new MpvPlayerEffect(player);
        this.player.setAudioOutputListener(this::onAudioOutputChanged);
        this.player.addListener(this);
        applySecondarySubtitleMode(SubtitleSetting.getSecondaryMode());
        LogSession.get().addListener(logListener);
        updateLogLevel();
    }

    private void updateLogLevel() {
        // Bundled mpv AAR has no verbose-logging toggle.
    }

    public static boolean isAvailable() {
        return MpvUtil.isAvailable();
    }

    @Override
    public Type getType() {
        return Type.MPV;
    }

    @Override
    public boolean needsRebuild() {
        // Output options are build-time config in the bundled AAR, so
        // any change since construction requires a rebuild to apply.
        if (preloadSeconds != MpvUtil.getPreloadSeconds() || !proxyUrl.equals(UrlUtil.getProxyPrefix())) return true;
        if (directVideoOutput != OutputSetting.isMpvDirectVideoOutput()) return true;
        if (gpuNext != OutputSetting.isMpvGpuNext() || vulkan != OutputSetting.isMpvVulkan()) return true;
        if (audioPassThrough != OutputSetting.isAudioPassThrough()) return true;
        if (dolbyVisionOutputPolicy != OutputSetting.getDolbyVisionOutputPolicy()) return true;
        return videoDecoderMode != com.fongmi.android.tv.setting.PlayerSetting
                .getDecoderMode(com.fongmi.android.tv.setting.PlayerSetting.ENGINE_MPV, C.TRACK_TYPE_VIDEO);
    }

    @Override
    public ListenableFuture<Boolean> setDolbyVisionOutputPolicy(@DolbyVisionOutputPolicy.Mode int policy) {
        // Applied on next engine rebuild (needsRebuild); not reloaded now.
        return Futures.immediateFuture(false);
    }

    @Override
    public ListenableFuture<Void> setAudioPassThrough(boolean enabled) {
        // Applied on next engine rebuild (needsRebuild).
        return Futures.immediateVoidFuture();
    }

    @Nullable
    public Boolean getPendingVideoOutput(VideoOutputOption option) {
        return null;
    }

    public ListenableFuture<Void> setVideoOutput(VideoOutputOption option, boolean enabled) {
        onVideoOutputApplied(option, enabled);
        return Futures.immediateVoidFuture();
    }

    private void onVideoOutputApplied(VideoOutputOption option, boolean enabled) {
        switch (option) {
            case GPU_NEXT -> OutputSetting.putMpvGpuNext(enabled);
            case VULKAN -> OutputSetting.putMpvVulkan(enabled);
            case DIRECT_MEDIACODEC -> OutputSetting.putMpvDirectVideoOutput(enabled);
        }
        effect.applyVideoEffect();
    }

    public ListenableFuture<Void> setAnime4k(Anime4kMode mode) {
        return anime4k.setMode(mode);
    }

    @Nullable
    public ListenableFuture<Void> getAnime4kChange() {
        return anime4k.getChange();
    }

    @Override
    public Player getPlayer() {
        return player;
    }

    @Override
    public DiscMenuController getDiscMenuController() {
        // Bundled mpv AAR is not a disc-menu controller.
        return null;
    }

    @Override
    public int getAudioChannelCount() {
        return player.getAudioChannelCount();
    }

    @Override
    public void setAudioOutputListener(@Nullable Runnable listener) {
        audioOutputListener = listener;
    }

    private void onAudioOutputChanged() {
        effect.applyAudioEffect();
        audioTranslation.onOutputChanged();
        if (audioOutputListener != null) audioOutputListener.run();
    }

    @Override
    public AudioSubtitleTranslation getAudioSubtitleTranslation() {
        return audioTranslation;
    }

    @Override
    public int getAudioSubtitleTranslationError() {
        int error = getAudioTranslationOutputError();
        return error == AudioSubtitleTranslation.OUTPUT_PENDING ? R.string.audio_translation_pcm : error;
    }

    private int getAudioTranslationOutputError() {
        return AudioSubtitleTranslation.getOutputError(PlaybackPcmCapture.UNAVAILABLE.getStatus());
    }

    @Override
    public PlayerEffect getEffect() {
        return effect;
    }

    @Override
    public void release() {
        audioTranslation.stop();
        LogSession.get().removeListener(logListener);
        App.removeCallbacks(updateLog);
        anime4k.release();
        scripts.release();
        player.removeListener(this);
        player.setAudioOutputListener(null);
        player.release();
    }

    @Override
    public void applySubtitleStyle() {
        MpvUtil.applySubtitleStyle(player);
    }

    @Override
    public void setSubtitleOutputVisibility(boolean primaryVisible, boolean secondaryVisible) {
        // Bundled mpv AAR cannot toggle subtitle output visibility.
    }

    public boolean runScript(MpvScripts.Item item) {
        return scripts.run(item);
    }

    public MpvScriptSession.Status getScriptStatus(String id) {
        return scripts.status(id);
    }

    public List<String> getScriptBindings() throws JSONException {
        return scripts.bindings();
    }

    public void reloadScripts(boolean reloadStartupScripts, String reloadButtonId) {
        scripts.reload(MpvUtil.readScripts(), reloadStartupScripts, reloadButtonId);
    }

    @Override
    public SubtitleSelectionState getSubtitleSelectionState() {
        List<TrackSelectionOverride> selected = new ArrayList<>();
        List<TrackSelectionOverride> candidates = new ArrayList<>();
        for (Tracks.Group group : player.getCurrentTracks().getGroups()) {
            if (group.getType() != C.TRACK_TYPE_TEXT) continue;
            for (int i = 0; i < group.length; i++) {
                TrackSelectionOverride override = new TrackSelectionOverride(group.getMediaTrackGroup(), i);
                if (group.isTrackSelected(i)) selected.add(override);
                else candidates.add(override);
            }
        }
        TrackSelectionOverride primary = selected.isEmpty() ? null : selected.get(0);
        TrackSelectionOverride activeSecondary = selected.size() > 1 ? selected.get(1) : null;
        if (activeSecondary != null) candidates.remove(activeSecondary);
        boolean promoted = requestedSecondarySelection != null
                && requestedSecondarySelection.equals(primary);
        return new SubtitleSelectionState(primary, activeSecondary,
                requestedSecondarySelection, candidates, promoted);
    }

    @Override
    public SubtitleContent getSubtitleContent(TrackSelectionOverride selection) {
        return SubtitleContent.UNSUPPORTED;
    }

    @Override
    public SubtitleOffsets getSubtitleOffsets() {
        return SubtitleOffsets.ZERO;
    }

    @Override
    public void setSubtitleOffsets(SubtitleOffsets offsets) {
        // Bundled mpv AAR has no subtitle-offset API.
    }

    @Override
    public boolean supportsSubtitleOffsets() {
        return false;
    }

    @Override
    public void setSubtitleContentEnabled(boolean enabled) {
    }

    @Override
    public boolean supportsSubtitleTranscript() {
        return false;
    }

    @Override
    public boolean canRetrySubtitleContent(Format format) {
        return false;
    }

    @Override
    public void retrySubtitleContent(Format format) {
    }

    @Override
    public PrimaryResult setPrimarySubtitleSelection(TrackSelectionOverride selection) {
        if (selection == null) return PrimaryResult.NOT_APPLIED;
        TrackSelectionOverride promoted = selection.equals(requestedSecondarySelection)
                ? selection : null;
        if (promoted != null) requestedSecondarySelection = null;
        player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, selection.trackIndices.isEmpty())
                .setOverrideForType(selection)
                .build());
        return new PrimaryResult(true, promoted);
    }

    @Override
    public void setSecondarySubtitleSelection(@Nullable TrackSelectionOverride selection) {
        // Recorded for selection state; the bundled AAR cannot render
        // a secondary subtitle track on request.
        requestedSecondarySelection = selection;
        applySubtitleStyle();
    }

    @Override
    public void restoreSecondarySubtitleSelection(@Nullable TrackSelectionOverride selection) {
        requestedSecondarySelection = selection;
    }

    @Override
    public void prepareForNewMedia() {
        applySecondarySubtitleMode(SubtitleSetting.getSecondaryMode());
    }

    @Nullable
    @Override
    public SubtitleTrackInfo getSubtitleTrackInfo(TrackSelectionOverride selection) {
        return null;
    }

    @Override
    public SubtitleTrackInfo.LiveOutput getSubtitleLiveOutput(TrackSelectionOverride selection) {
        return SubtitleTrackInfo.LiveOutput.NONE;
    }

    @Override
    public Runnable observeSubtitleText(TrackSelectionOverride selection, Consumer<String> listener) {
        Player.Listener cueListener = new Player.Listener() {
            @Override
            public void onCues(@NonNull CueGroup cueGroup) {
                StringBuilder text = new StringBuilder();
                for (androidx.media3.common.text.Cue cue : cueGroup.cues) {
                    if (cue.text == null) continue;
                    if (text.length() > 0) text.append('\n');
                    text.append(cue.text);
                }
                listener.accept(text.toString());
            }
        };
        player.addListener(cueListener);
        return () -> player.removeListener(cueListener);
    }

    @Override
    public long getCurrentSubtitleEndTimeUs(TrackSelectionOverride selection, String text) {
        return C.TIME_UNSET;
    }

    @Override
    public Runnable observeBitmapSubtitleOutput(TrackSelectionOverride selection, Consumer<CueGroup> listener) {
        return () -> {
        };
    }

    @Nullable
    @Override
    public Uri getExternalSubtitleUri(TrackSelectionOverride selection) {
        return null;
    }

    @Override
    public void setEnding(long endingMs) {
        // No end-trim in the bundled AAR; PlayerManager watches position.
    }

    @Override
    public boolean isEndingManaged() {
        return false;
    }

    @Override
    public long getOriginalDurationMs() {
        return C.TIME_UNSET;
    }


    @Override
    public List<DecoderMode> getAvailableDecoderModes(@C.TrackType int trackType) {
        return androidx.media3.mpvplayer.MpvDecoderMode.getSupportedModes(trackType);
    }

    @Override
    @Nullable
    public DecoderMode getDecoderMode(@C.TrackType int trackType) {
        return com.fongmi.android.tv.setting.PlayerSetting.getDecoderMode(
                com.fongmi.android.tv.setting.PlayerSetting.ENGINE_MPV, trackType);
    }

    @Override
    public void setDecoderMode(@C.TrackType int trackType, DecoderMode mode) {
        // Persisted by PlayerManager; applied on next engine rebuild
        // (video) via the config hardware-decode option.
    }

    @Override
    public List<String> getDecoderNames(@C.TrackType int trackType) {
        return List.of();
    }

    @Override
    public void setPreferredDecoderName(@C.TrackType int trackType, String name) {
    }

    @Override
    public boolean canRetryAfterDecoderNameChange(@Nullable PlaybackException error, @C.TrackType int trackType) {
        return false;
    }

    @Override
    public boolean canRetryAfterDecoderChange(@Nullable PlaybackException error, @C.TrackType int trackType, DecoderMode mode) {
        return false;
    }

    @Override
    public void onTracksChanged(@NonNull Tracks tracks) {
        effect.applyVideoEffect();
        if (tracks.isTypeSelected(C.TRACK_TYPE_VIDEO)) anime4k.restore();
    }

    public static boolean supportsDrm(PlaySpec spec) {
        // Bundled mpv AAR has no DRM; PlayerEngineFactory routes DRM to Exo.
        return false;
    }

    @Override
    public boolean setMediaItem(PlaySpec spec, long startPositionMs) {
        effect.applyVideoEffect();
        effect.clearAudioEffect();
        player.setMediaItem(MediaItemFactory.from(spec), startPositionMs);
        setEnding(spec.getEnding());
        return true;
    }

    @Override
    public boolean canReuseForPreload() {
        return !needsRebuild();
    }

    @Override
    public boolean preload(PlaySpec spec, long startPositionMs, Runnable onError) {
        // No file prefetch in the bundled AAR.
        return false;
    }

    @Override
    public boolean updatePreloadedStartPosition(long positionMs) {
        return false;
    }

    @Override
    public void updatePreloadedEnding(long endingMs) {
    }

    @Override
    public void clearPreload() {
    }

    @Override
    public void stopForEpisodeTransition() {
        player.stop();
    }

    @Override
    public void stop() {
        player.stop();
    }

    @Override
    public String getErrorMessage(PlaybackException e) {
        return provider.get(e);
    }

    @Override
    public ErrorAction handleError(PlaybackException e) {
        return ErrorAction.FATAL;
    }

    private void applySecondarySubtitleMode(int mode) {
        // Secondary mode is carried in MpvSubtitleOptions (buildConfig /
        // applySubtitleStyle); nothing to toggle on the player itself.
        if (mode == SubtitleSetting.SECONDARY_MODE_OFF) requestedSecondarySelection = null;
    }
}
