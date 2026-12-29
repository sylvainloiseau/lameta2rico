package io.github.sylvainloiseau.lameta2rico.lameta.transcription;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.sylvainloiseau.lameta2rico.lameta.model.DocumentFile;
import io.github.sylvainloiseau.lameta2rico.lameta.transcription.RecordingFinder.FoundRecordings;

/**
 * Finds the transcriptions among the documents of a folder: a file with the base name of a
 * recording ({@link RecordingFinder}), in a form used for transcriptions
 * ({@link TranscriptionFileRecognizer}). A file is opened only when it has a recording and its
 * name is not enough.
 */
public final class TranscriptionFinder {

    private TranscriptionFinder() {
    }

    /** @param files the documents of one folder */
    public static Map<DocumentFile, Transcription> transcriptionsAmong(List<DocumentFile> files) {
        RecordingFinder recordingFinder = new RecordingFinder(files);
        Map<DocumentFile, Transcription> transcriptions = new LinkedHashMap<>();
        Map<String, Integer> transcriptionCountByName = new HashMap<>();
        for (DocumentFile file : files) {
            Optional<FoundRecordings> foundRecordings = recordingFinder.findRecordingsOf(file);
            if (foundRecordings.isEmpty()) {
                continue;
            }
            TranscriptionFileRecognizer.recognize(file.file()).ifPresent(format -> {
                Transcription transcription = transcriptionOf(foundRecordings.get(), format);
                transcriptions.put(file, transcription);
                transcriptionCountByName.merge(transcription.name(), 1, Integer::sum);
            });
        }
        transcriptions.replaceAll((file, transcription) -> transcriptionCountByName.get(transcription.name()) == 1 ? transcription
                : new Transcription(transcription.name() + " (" + file.normalizedFileName() + ")", transcription.recordings(),
                        transcription.mayBeATranslation()));
        return transcriptions;
    }

    private static Transcription transcriptionOf(FoundRecordings found, TranscriptionFormat format) {
        boolean mayBeATranslation = format.isSubtitles() && found.hasLanguageCode();
        String recordingName = RecordingFinder.nameWithoutSourceRole(found.recordings().get(0));
        return new Transcription(format.label() + (mayBeATranslation ? " subtitles of " : " transcription of ") + recordingName,
                found.recordings(), mayBeATranslation);
    }
}
