package androidx.media3.mpvplayer;

/**
 * Compatibility shim: handle for a loaded mpv Lua script. The bundled
 * mpv AAR has no script client API, so no instance is ever created in
 * this build (MpvScriptSession reports scripts unavailable); the type
 * exists so the session code keeps its shape.
 */
public final class MpvScriptClient implements AutoCloseable {

    private boolean loaded;

    MpvScriptClient(boolean loaded) {
        this.loaded = loaded;
    }

    public boolean isLoaded() {
        return loaded;
    }

    @Override
    public void close() {
        loaded = false;
    }
}
