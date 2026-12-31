package com.fongmi.android.tv.player.exo;

import androidx.media3.common.Format;
import androidx.media3.common.audio.AudioEffectParameters;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.effect.VideoAdjustmentController;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.audio.ExoAudioEffectController;

import com.fongmi.android.tv.App;
import com.fongmi.android.tv.R;
import com.fongmi.android.tv.player.effect.PlayerEffect;
import com.fongmi.android.tv.player.effect.audio.AudioEffectBands;
import com.fongmi.android.tv.player.effect.audio.AudioEffectConfig;
import com.fongmi.android.tv.player.effect.video.VideoEffectProfile;
import com.fongmi.android.tv.setting.VideoSetting;

public final class ExoPlayerEffect implements PlayerEffect {

    private final ExoAudioEffectController audioEffectController;

    private boolean previewVideoEffect;
    private boolean previewAudioEffect;
    private ExoPlayer player;
    private VideoAdjustmentController videoAdjustmentController;

    public ExoPlayerEffect() {
        this.audioEffectController = new ExoAudioEffectController(App.get());
    }

    public AudioProcessor getAudioProcessor() {
        return audioEffectController.getProcessor();
    }

    public void setPlayer(ExoPlayer player) {
        this.player = player;
        this.videoAdjustmentController = new VideoAdjustmentController(player::setVideoEffects);
    }

    public void release() {
        audioEffectController.release();
    }

    @Override
    public boolean supportsVideoEffect() {
        return !com.fongmi.android.tv.setting.OutputSetting.isTunnelingEnabled();
    }

    @Override
    public int getVideoEffectError() {
        return supportsVideoEffect() ? 0 : R.string.error_video_effect_tunnel;
    }

    @Override
    public void applyVideoEffect() {
        if (supportsVideoEffect()) videoAdjustmentController.setAdjustment(getVideoProfile().toAdjustment(), player.getPlayWhenReady());
        else videoAdjustmentController.clear();
    }

    @Override
    public void previewVideoEffect(boolean original) {
        if (previewVideoEffect == original) return;
        previewVideoEffect = original;
        applyVideoEffect();
    }

    @Override
    public boolean supportsAudioEffect() {
        return !com.fongmi.android.tv.setting.OutputSetting.isAudioPassThrough()
                && !audioEffectController.hasApplyError();
    }

    @Override
    public AudioEffectBands getAudioEffectBands() {
        return AudioEffectBands.STANDARD;
    }

    @Override
    public int getAudioEffectError() {
        if (com.fongmi.android.tv.setting.OutputSetting.isAudioPassThrough()) {
            return R.string.error_audio_effect_passthrough;
        }
        return audioEffectController.hasApplyError() ? R.string.error_audio_effect_apply : 0;
    }

    @Override
    public void applyAudioEffect() {
        boolean support = supportsAudioEffect();
        if (support) applyAudioConfig(getAudioChannelCount());
        else clearAudioEffect();
    }

    public void clearAudioEffect() {
        audioEffectController.release();
    }

    @Override
    public void previewAudioEffect(boolean original) {
        if (previewAudioEffect == original) return;
        previewAudioEffect = original;
        applyAudioEffect();
    }

    @Override
    public boolean supportsSkipSilence() {
        return true;
    }

    @Override
    public void setSkipSilenceEnabled(boolean enabled) {
        player.setSkipSilenceEnabled(enabled);
    }

    private VideoEffectProfile getVideoProfile() {
        return previewVideoEffect ? VideoEffectProfile.off() : VideoSetting.getAppliedProfile();
    }

    private AudioEffectParameters getAudioConfig(int channelCount) {
        return previewAudioEffect ? AudioEffectParameters.DEFAULT : AudioEffectConfig.from(getAudioEffectBands(), channelCount);
    }

    private int getAudioChannelCount() {
        Format format = player.getAudioFormat();
        return format == null ? Format.NO_VALUE : format.channelCount;
    }

    private void applyAudioConfig(int channelCount) {
        if (channelCount == Format.NO_VALUE) return;
        AudioEffectParameters config = getAudioConfig(channelCount);
        audioEffectController.apply(player, config);
    }
}
