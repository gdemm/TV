package com.fongmi.android.tv.player.mpv;

import androidx.annotation.Nullable;
import androidx.media3.mpvplayer.MpvPlayer;

import com.fongmi.android.tv.R;
import com.fongmi.android.tv.setting.OutputSetting;
import com.fongmi.android.tv.setting.OutputSetting.Anime4kMode;
import com.fongmi.android.tv.utils.ResUtil;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

/**
 * Degraded Anime4K: the bundled mpv AAR has no script client
 * (openScript / runScriptBinding / script-data listeners), so the
 * upstream Lua-shader pipeline cannot run in this build. Turning the
 * mode off always succeeds and persists; turning it on reports the
 * script as unavailable instead of silently pretending it applied.
 */
final class MpvAnime4k {

    private static final String SCRIPT = "tv_anime4k";

    MpvAnime4k(MpvPlayer player) {
    }

    static boolean isBinding(String name) {
        return name.startsWith(SCRIPT + "/");
    }

    void restore() {
    }

    @Nullable
    ListenableFuture<Void> getChange() {
        return null;
    }

    ListenableFuture<Void> setMode(Anime4kMode mode) {
        if (mode == Anime4kMode.OFF) {
            OutputSetting.putMpvAnime4kMode(mode);
            return Futures.immediateVoidFuture();
        }
        return Futures.immediateFailedFuture(
                new IllegalStateException(ResUtil.getString(R.string.mpv_script_unavailable)));
    }

    void release() {
    }
}
