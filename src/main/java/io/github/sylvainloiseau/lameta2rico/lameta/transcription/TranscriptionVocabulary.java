package io.github.sylvainloiseau.lameta2rico.lameta.transcription;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.Set;

/**
 * The extensions, words and codes found in the names of recordings and transcriptions.
 *
 * <p>The same lists are in FieldArchive ({@code MediaKind}, {@code TranscriptionVocabulary} and
 * {@code RecordingFinder}): a change here is to be made there too.
 */
final class TranscriptionVocabulary {

    private static final Set<String> RECORDING_EXTENSIONS = Set.of(
            // audio
            "wav", "bwf", "rf64", "mp3", "m4a", "aac", "flac", "ogg", "oga", "opus", "wma", "aif", "aiff", "aifc", "amr", "ac3",
            // video
            "mp4", "m4v", "mov", "avi", "mkv", "webm", "mts", "m2ts", "mpg", "mpeg", "wmv", "mxf", "dv", "3gp", "ogv", "vob",
            "flv", "braw", "r3d");

    private static final List<String> TRANSCRIPTION_WORDS = readTranscriptionWords();
    private static final Set<String> LANGUAGE_CODES = readLanguageCodes();

    private TranscriptionVocabulary() {
    }

    /** Whether the file is an audio or video recording, from its extension. */
    static boolean isRecording(String fileName) {
        return RECORDING_EXTENSIONS.contains(FileNames.extensionOf(fileName));
    }

    /** Whether a word means "transcription", ignoring case and accents. */
    static boolean isTranscriptionWord(String word) {
        String foldedWord = FileNames.fold(word);
        return TRANSCRIPTION_WORDS.stream().anyMatch(foldedWord::startsWith);
    }

    /** ISO 639 codes of two or three letters, in lower case. */
    static boolean isLanguageCode(String word) {
        return LANGUAGE_CODES.contains(word);
    }

    private static List<String> readTranscriptionWords() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                TranscriptionVocabulary.class.getResourceAsStream("/transcription/transcription-words.txt")), StandardCharsets.UTF_8))) {
            return reader.lines().map(String::strip).filter(line -> !line.isEmpty() && !line.startsWith("#")).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Set<String> readLanguageCodes() {
        Set<String> languageCodes = new HashSet<>();
        for (String languageCode : Locale.getISOLanguages()) {
            languageCodes.add(languageCode);
            try {
                languageCodes.add(Locale.forLanguageTag(languageCode).getISO3Language());
            } catch (MissingResourceException e) {
                // the two-letter code is enough
            }
        }
        return Set.copyOf(languageCodes);
    }
}
