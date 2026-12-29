package io.github.sylvainloiseau.lameta2rico.lameta.transcription;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Is this file a transcription, and of which format? The first rule that applies wins: the
 * extension of a transcription tool or of subtitles; the content, for an extension with other
 * uses; a word meaning "transcription" in the name of a document. The other files, among them
 * the companion files of ELAN ({@code .pfsx}, {@code .etf}, {@code .eaf.001}), are not
 * transcriptions.
 */
final class TranscriptionFileRecognizer {

    private static final Logger LOG = LoggerFactory.getLogger(TranscriptionFileRecognizer.class);

    private static final Map<String, TranscriptionFormat> FORMAT_BY_OWN_EXTENSION = Map.ofEntries(
            Map.entry("eaf", TranscriptionFormat.ELAN),
            Map.entry("textgrid", TranscriptionFormat.PRAAT),
            Map.entry("flextext", TranscriptionFormat.FLEX),
            Map.entry("trs", TranscriptionFormat.TRANSCRIBER),
            Map.entry("cha", TranscriptionFormat.CLAN),
            Map.entry("exb", TranscriptionFormat.EXMARALDA),
            Map.entry("exs", TranscriptionFormat.EXMARALDA),
            Map.entry("srt", TranscriptionFormat.SRT),
            Map.entry("vtt", TranscriptionFormat.WEBVTT),
            Map.entry("sbv", TranscriptionFormat.SBV),
            Map.entry("ass", TranscriptionFormat.ASS),
            Map.entry("ttml", TranscriptionFormat.TTML));

    private static final Map<String, TranscriptionFormat> FORMAT_BY_DOCUMENT_EXTENSION = Map.ofEntries(
            Map.entry("doc", TranscriptionFormat.WORD),
            Map.entry("docx", TranscriptionFormat.WORD),
            Map.entry("xls", TranscriptionFormat.EXCEL),
            Map.entry("xlsx", TranscriptionFormat.EXCEL),
            Map.entry("odt", TranscriptionFormat.OPEN_DOCUMENT),
            Map.entry("ods", TranscriptionFormat.OPEN_DOCUMENT),
            Map.entry("pdf", TranscriptionFormat.PDF),
            Map.entry("rtf", TranscriptionFormat.RTF),
            Map.entry("csv", TranscriptionFormat.CSV),
            Map.entry("txt", TranscriptionFormat.PLAIN_TEXT));

    private static final int READ_BYTE_COUNT = 64 * 1024;

    private static final Pattern PANGLOSS = Pattern.compile("<(TEXT|WORDLIST)[\\s>].*<AUDIO[\\s/>]", Pattern.DOTALL);
    private static final Pattern TEI_OF_SPEECH =
            Pattern.compile("<TEI[\\s>].*<(recording|recordingStmt|u|annotationBlock)[\\s/>]", Pattern.DOTALL);
    private static final Pattern TOOLBOX =
            Pattern.compile("\\A\\s*\\\\_sh\\b.*^\\\\(tx|ref)\\b", Pattern.DOTALL | Pattern.MULTILINE);
    private static final Pattern SPEECH_RECOGNITION_JSON = Pattern.compile(
            "\\{[^{}]*\"(start|from|start_time)\"\\s*:[^{}]*\"(end|to|end_time)\"\\s*:[^{}]*\"(text|word)\"\\s*:", Pattern.DOTALL);
    private static final Pattern SPEECH_RECOGNITION_TSV = Pattern.compile("\\Astart\\tend\\ttext\\b");

    private TranscriptionFileRecognizer() {
    }

    /** @return the format of the transcription, empty when the file is not one */
    static Optional<TranscriptionFormat> recognize(Path file) {
        String fileName = file.getFileName().toString();
        if (fileName.startsWith("~$")) { // left by an open Office document
            return Optional.empty();
        }
        String extension = FileNames.extensionOf(fileName);
        return Optional.ofNullable(FORMAT_BY_OWN_EXTENSION.get(extension))
                .or(() -> formatFromContent(file, extension))
                .or(() -> hasTranscriptionWord(fileName)
                        ? Optional.ofNullable(FORMAT_BY_DOCUMENT_EXTENSION.get(extension)) : Optional.empty());
    }

    private static boolean hasTranscriptionWord(String fileName) {
        return Pattern.compile("[^\\p{L}\\p{M}]+").splitAsStream(FileNames.baseNameOf(fileName))
                .anyMatch(word -> !word.isEmpty() && TranscriptionVocabulary.isTranscriptionWord(word));
    }

    /** For the extensions that have other uses; a file that cannot be read is judged by its name. */
    private static Optional<TranscriptionFormat> formatFromContent(Path file, String extension) {
        try {
            return switch (extension) {
                case "xml" -> {
                    String beginning = readBeginning(file);
                    yield PANGLOSS.matcher(beginning).find() ? Optional.of(TranscriptionFormat.PANGLOSS)
                            : when(TEI_OF_SPEECH, beginning, TranscriptionFormat.TEI);
                }
                case "txt", "sfm" -> when(TOOLBOX, readBeginning(file), TranscriptionFormat.TOOLBOX);
                case "json" -> when(SPEECH_RECOGNITION_JSON, readBeginning(file), TranscriptionFormat.JSON);
                case "tsv" -> when(SPEECH_RECOGNITION_TSV, readBeginning(file), TranscriptionFormat.TSV);
                default -> Optional.empty();
            };
        } catch (IOException e) {
            LOG.warn("Cannot read {} to know whether it is a transcription: {}", file, e.toString());
            return Optional.empty();
        }
    }

    private static Optional<TranscriptionFormat> when(Pattern pattern, String content, TranscriptionFormat format) {
        return pattern.matcher(content).find() ? Optional.of(format) : Optional.empty();
    }

    private static String readBeginning(Path file) throws IOException {
        byte[] beginning;
        try (InputStream content = Files.newInputStream(file)) {
            beginning = content.readNBytes(READ_BYTE_COUNT);
        }
        return new String(beginning, charsetOf(beginning)).replaceFirst("^\\uFEFF", "");
    }

    /** UTF-16 is recognised by its byte order mark; everything searched for is in ASCII. */
    private static Charset charsetOf(byte[] beginning) {
        boolean isUtf16 = beginning.length >= 2 && (beginning[0] == (byte) 0xFE && beginning[1] == (byte) 0xFF
                || beginning[0] == (byte) 0xFF && beginning[1] == (byte) 0xFE);
        return isUtf16 ? StandardCharsets.UTF_16 : StandardCharsets.UTF_8;
    }
}
