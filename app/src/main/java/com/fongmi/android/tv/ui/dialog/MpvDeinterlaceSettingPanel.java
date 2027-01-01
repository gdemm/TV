package com.fongmi.android.tv.ui.dialog;

import android.view.View;

import androidx.media3.mpvplayer.MpvPlayer;

import com.fongmi.android.tv.databinding.ViewDeinterlaceBinding;

/**
 * Degraded panel: the bundled mpv AAR has no deinterlacing switch
 * (supportsDeinterlacing / setDeinterlacingEnabled), so the row stays
 * hidden for mpv in this build. Exo deinterlacing is handled by
 * VideoSettingPanel directly.
 */
final class MpvDeinterlaceSettingPanel {

    private final ViewDeinterlaceBinding binding;

    MpvDeinterlaceSettingPanel(ViewDeinterlaceBinding binding, MpvPlayer player) {
        this.binding = binding;
    }

    void bind() {
        binding.getRoot().setVisibility(View.GONE);
    }

    void release() {
        binding.deinterlaceToggle.setOnClickListener(null);
        binding.getRoot().setVisibility(View.GONE);
    }

    void update() {
        binding.getRoot().setVisibility(View.GONE);
    }

    boolean isUpdatePending() {
        return false;
    }

    void setResetting(boolean resetting) {
    }
}
