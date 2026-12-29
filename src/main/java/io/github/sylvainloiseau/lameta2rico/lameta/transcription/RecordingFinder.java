package io.github.sylvainloiseau.lameta2rico.lameta.transcription;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.github.sylvainloiseau.lameta2rico.lameta.model.DocumentFile;

/**
 * Which recordings of the same folder have the base name of a file? Names are compared without
 * case nor accents; the first line that finds something wins:
 * <ol>
 *   <li>the two base names ({@code 131109_03.eaf}, {@code 131109_03.WAV});</li>
 *   <li>that of the file without its known endings ({@code S3_transcr_v2.docx}, {@code S3.wav});</li>
 *   <li>the same, and that of the recording without the role {@code _Source} that Lameta gives
 *       ({@code S1_Transcription.eaf}, {@code S1_Source.wav}).</li>
 * </ol>
 * A final number is never taken for an ending: {@code 131109_03.eaf} does not transcribe
 * {@code 131109.wav}. FieldArchive accepts it in its {@code RecordingFinder}, because there the
 * user confirms.
 */
final class RecordingFinder {

    /** @param hasLanguageCode whether a language code was removed from the name to find them */
    record FoundRecordings(List<DocumentFile> recordings, boolean hasLanguageCode) {
    }

    /** A base name to search for, and whether a language code was removed to get it. */
    private record PossibleBaseName(String baseName, boolean hasLanguageCode) {
    }

    private static final String SOURCE_ROLE = "_source";
    /** Written by SayMore after the whole name of the recording: {@code S3.wav.annotations.eaf}. */
    private static final String ANNOTATIONS_ENDING = ".annotations";
    private static final Pattern LAST_PART = Pattern.compile("^(.+?)[\\s._\\-(\\[]+([\\p{L}\\p{M}\\p{N}]+)[)\\]]?$");
    private static final Pattern VERSION = Pattern.compile("v\\d+|final|draft");

    private final List<DocumentFile> recordings;

    /** @param files the documents of one folder */
    RecordingFinder(List<DocumentFile> files) {
        this.recordings = files.stream().filter(file -> TranscriptionVocabulary.isRecording(file.fileName())).toList();
    }

    /** @return empty when no recording has the name of the file; several when they share it ({@code S3.wav}, {@code S3.mp4}) */
    Optional<FoundRecordings> findRecordingsOf(DocumentFile file) {
        if (recordings.isEmpty() || recordings.contains(file)) {
            return Optional.empty();
        }
        List<PossibleBaseName> possibleBaseNames = possibleBaseNamesOf(file.normalizedFileName());
        for (boolean isSourceRoleRemoved : new boolean[] {false, true}) {
            for (PossibleBaseName possibleBaseName : possibleBaseNames) {
                String searchedName = FileNames.fold(possibleBaseName.baseName());
                List<DocumentFile> found = recordings.stream()
                        .filter(recording -> FileNames.fold(isSourceRoleRemoved ? nameWithoutSourceRole(recording)
                                : FileNames.baseNameOf(recording.normalizedFileName())).equals(searchedName))
                        .toList();
                if (!found.isEmpty()) {
                    return Optional.of(new FoundRecordings(found, possibleBaseName.hasLanguageCode()));
                }
            }
        }
        return Optional.empty();
    }

    /** {@code S1_Source.wav} → {@code S1}; the base name when it has no role. */
    static String nameWithoutSourceRole(DocumentFile recording) {
        String baseName = FileNames.baseNameOf(recording.normalizedFileName());
        boolean hasSourceRole = baseName.length() > SOURCE_ROLE.length() && baseName.toLowerCase(Locale.ROOT).endsWith(SOURCE_ROLE);
        return hasSourceRole ? baseName.substring(0, baseName.length() - SOURCE_ROLE.length()) : baseName;
    }

    /** The base name, then without each known ending: {@code S3_transcr_v2} → {@code S3_transcr}, {@code S3}. */
    private static List<PossibleBaseName> possibleBaseNamesOf(String fileName) {
        List<PossibleBaseName> possibleBaseNames = new ArrayList<>();
        Optional<PossibleBaseName> possibleBaseName = Optional.of(new PossibleBaseName(FileNames.baseNameOf(fileName), false));
        while (possibleBaseName.isPresent()) {
            possibleBaseNames.add(possibleBaseName.get());
            possibleBaseName = withoutLastKnownEnding(possibleBaseName.get());
        }
        return possibleBaseNames;
    }

    private static Optional<PossibleBaseName> withoutLastKnownEnding(PossibleBaseName longerName) {
        String baseName = longerName.baseName();
        if (baseName.length() > ANNOTATIONS_ENDING.length() && baseName.toLowerCase(Locale.ROOT).endsWith(ANNOTATIONS_ENDING)) {
            return Optional.of(new PossibleBaseName(baseName.substring(0, baseName.length() - ANNOTATIONS_ENDING.length()),
                    longerName.hasLanguageCode()));
        }
        if (TranscriptionVocabulary.isRecording(baseName)) {
            return Optional.of(new PossibleBaseName(FileNames.baseNameOf(baseName), longerName.hasLanguageCode()));
        }
        Matcher lastPart = LAST_PART.matcher(baseName);
        if (!lastPart.matches()) {
            return Optional.empty();
        }
        String ending = lastPart.group(2).toLowerCase(Locale.ROOT);
        boolean isLanguageCode = TranscriptionVocabulary.isLanguageCode(ending);
        if (!isLanguageCode && !VERSION.matcher(ending).matches() && !TranscriptionVocabulary.isTranscriptionWord(ending)) {
            return Optional.empty();
        }
        return Optional.of(new PossibleBaseName(lastPart.group(1), longerName.hasLanguageCode() || isLanguageCode));
    }
}
