package androidx.media3.ui;

import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;
import androidx.media3.common.text.Cue;

import java.util.List;
import java.util.function.Consumer;

/**
 * Compatibility shim: an extra {@link SubtitleView} layered over a
 * {@link PlayerView}'s overlay frame, used for live-translated
 * captions that must not disturb the player's own subtitle view.
 * Implemented with public PlayerView APIs only: bind() creates the
 * view inside getOverlayFrameLayout() and runs the initializer once;
 * unbind() removes it. Cues set before bind are kept and applied on
 * bind.
 */
public final class SubtitleViewOverlay {

    private final Consumer<SubtitleView> initializer;
    @Nullable
    private PlayerView playerView;
    @Nullable
    private SubtitleView subtitleView;
    private List<Cue> cues = List.of();

    public SubtitleViewOverlay(Consumer<SubtitleView> initializer) {
        this.initializer = initializer;
    }

    public void bind(@Nullable PlayerView view) {
        if (view == playerView) return;
        unbind(playerView);
        playerView = view;
        if (view == null) return;
        subtitleView = new SubtitleView(view.getContext());
        initializer.accept(subtitleView);
        subtitleView.setCues(cues);
        view.getOverlayFrameLayout().addView(subtitleView,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
    }

    public void unbind(@Nullable PlayerView view) {
        if (view != null && view != playerView) return;
        if (subtitleView != null && subtitleView.getParent() instanceof ViewGroup parent) {
            parent.removeView(subtitleView);
        }
        subtitleView = null;
        playerView = null;
    }

    @Nullable
    public SubtitleView getSubtitleView() {
        return subtitleView;
    }

    public void setCues(List<Cue> cues) {
        this.cues = cues == null ? List.of() : cues;
        if (subtitleView != null) subtitleView.setCues(this.cues);
    }
}
