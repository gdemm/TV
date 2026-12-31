package androidx.media3.mpvplayer;

import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Compatibility shim: reads selected options back out of the user's
 * mpv.conf. Only {@code sub-fonts-dir} is needed (external subtitle
 * font directory); parsing follows mpv.conf syntax loosely: one
 * {@code key=value} per line, {@code #} comments, optional leading
 * dashes on keys, surrounding quotes stripped. Relative paths
 * resolve against the config directory. Missing/unreadable config
 * yields null, matching "not configured".
 */
public final class MpvConfigFileInspector {

    private final File configDirectory;

    public MpvConfigFileInspector(File configDirectory) {
        this.configDirectory = configDirectory;
    }

    @Nullable
    public File readSubtitleFontsDirectory() {
        String value = readOption("sub-fonts-dir");
        if (value == null || value.isEmpty()) return null;
        File dir = new File(value);
        return dir.isAbsolute() ? dir : new File(configDirectory, value);
    }

    @Nullable
    private String readOption(String key) {
        File conf = new File(configDirectory, "mpv.conf");
        if (!conf.isFile()) return null;
        try {
            String result = null;
            for (String rawLine : Files.readAllLines(conf.toPath(), StandardCharsets.UTF_8)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#") || line.startsWith("[")) continue;
                int eq = line.indexOf('=');
                if (eq < 0) continue;
                String name = line.substring(0, eq).trim().replaceFirst("^-+", "");
                if (!name.equals(key)) continue;
                String value = line.substring(eq + 1).trim();
                if (value.length() >= 2
                        && ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                result = value;
            }
            return result;
        } catch (IOException | SecurityException e) {
            return null;
        }
    }
}
