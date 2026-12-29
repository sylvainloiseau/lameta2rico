package io.github.sylvainloiseau.lameta2rico.lameta.transcription;

import java.text.Normalizer;
import java.util.Locale;

/** The parts of a file name, and the form in which two names are compared. */
final class FileNames {

    private FileNames() {
    }

    /** The extension in lower case, without its dot; "" when there is none. */
    static String extensionOf(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return lastDot <= 0 ? "" : fileName.substring(lastDot + 1).toLowerCase(Locale.ROOT);
    }

    /** The file name without its extension. */
    static String baseNameOf(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return lastDot <= 0 ? fileName : fileName.substring(0, lastDot);
    }

    /** In lower case and without accents. */
    static String fold(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }
}
