package io.github.sylvainloiseau.lameta2rico;

import static io.github.sylvainloiseau.lameta2rico.TestProjects.iri;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import io.github.sylvainloiseau.lameta2rico.vocabulary.RICO;

/** Transcriptions linked to their recording and named after it (plan {@code premis-files-and-names.md}, §3). */
class TranscriptionMappingTest {

    private static final String NOT_LINKED = "-";
    private static final String TOOLBOX_TEXT = "\\_sh v3.0  400  Text\n\n\\ref 001\n\\tx word\n";
    private static final String PANGLOSS_TEXT = "<?xml version=\"1.0\"?>\n<TEXT id=\"t\"><HEADER><SOUNDFILE href=\"S3.wav\"/></HEADER><S><AUDIO start=\"0\"/></S></TEXT>";
    private static final String TEI_TEXT = "<TEI xmlns=\"http://www.tei-c.org/ns/1.0\"><text><body><u who=\"A\">word</u></body></text></TEI>";

    @TempDir
    Path tmp;

    private Path project;

    @BeforeEach
    void copyProject() {
        project = TestProjects.copy("Test", tmp);
    }

    /** In {@code Sessions/Session4}, which has no file in the sample. */
    private void addFile(String fileName, String content) throws IOException {
        Files.writeString(project.resolve("Sessions/Session4").resolve(fileName), content);
    }

    private void addFiles(String... fileNames) throws IOException {
        for (String fileName : fileNames) {
            addFile(fileName, "x");
        }
    }

    private static IRI record(String fileName) {
        return iri("/session/Session4/record/" + URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20"));
    }

    private Set<String> values(Model m, String fileName, IRI property) {
        return m.filter(record(fileName), property, null).objects().stream().map(Value::stringValue).collect(Collectors.toSet());
    }

    private String nameOf(Model m, String fileName) {
        return values(m, fileName, RICO.name).stream().collect(Collectors.joining(" | "));
    }

    private Model convert() {
        return TestProjects.converter(project).toModel();
    }

    @ParameterizedTest
    @CsvSource({
            // 1. the two base names
            "S3.eaf,                      S3.wav,         Elan transcription of S3",
            "131109_03.eaf,               131109_03.WAV,  Elan transcription of 131109_03",
            "s3.EAF,                      S3.wav,         Elan transcription of S3",
            "Eté.eaf,                     été.wav,        Elan transcription of été",
            "S1_Source.eaf,               S1_Source.wav,  Elan transcription of S1",
            // 2. that of the transcription without its known endings
            "S3.wav.annotations.eaf,      S3.wav,         Elan transcription of S3",
            "S3.annotations.eaf,          S3.mp3,         Elan transcription of S3",
            "S3_transcr.docx,             S3.wav,         Word transcription of S3",
            "S3-transcription-final.pdf,  S3.wav,         PDF transcription of S3",
            "S3_v2.eaf,                   S3.wav,         Elan transcription of S3",
            "S3_draft.eaf,                S3.wav,         Elan transcription of S3",
            "S3.fr.eaf,                   S3.wav,         Elan transcription of S3",
            // 3. the same, and that of the recording without "_Source"
            "S1_Transcription.eaf,        S1_Source.wav,  Elan transcription of S1",
            "S1.eaf,                      S1_Source.wav,  Elan transcription of S1",
            // another recording, or none
            "131109_03.eaf,               131109.wav,     -",
            "S3_20240512.eaf,             S3.wav,         -",
            "S30.eaf,                     S3.wav,         -",
            "S1_Translation.eaf,          S1_Source.wav,  -",
            "S3.eaf,                      S3.jpg,         -",
    })
    void theRecordingHasTheSameBaseName(String fileName, String recording, String expectedName) throws IOException {
        addFiles(fileName, recording);
        Model m = convert();
        boolean isLinked = !expectedName.equals(NOT_LINKED);
        assertThat(nameOf(m, fileName)).isEqualTo(isLinked ? expectedName : fileName);
        assertThat(values(m, fileName, RICO.hasGeneticLinkToRecordResource))
                .isEqualTo(isLinked ? Set.of(record(recording).stringValue()) : Set.of());
        if (isLinked) {
            assertThat(values(m, fileName, RICO.hasDocumentaryFormType)).containsExactly(iri("/documentaryFormType/Transcription").stringValue());
        }
        assertThat(nameOf(m, recording)).isEqualTo(recording);
        assertThat(values(m, recording, RICO.hasGeneticLinkToRecordResource)).as("the link is written once").isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "S3.eaf, Elan", "S3.TextGrid, Praat", "S3.flextext, FLEx", "S3.trs, Transcriber", "S3.cha, CLAN",
            "S3.exb, EXMARaLDA", "S3.exs, EXMARaLDA",
            "S3.srt, SRT", "S3.vtt, WebVTT", "S3.sbv, SBV", "S3.ass, ASS", "S3.ttml, TTML",
            "S3_transcription.doc, Word", "S3_transcription.docx, Word", "S3_Transkript.xls, Excel", "S3_trascrizione.xlsx, Excel",
            "S3_transcrição.odt, OpenDocument", "S3_transcripción.ods, OpenDocument", "S3_transcript.pdf, PDF",
            "S3_transcription.rtf, RTF", "S3_transcription.csv, CSV", "S3_Transcription.txt, Plain text",
    })
    void theFormatIsInTheName(String fileName, String format) throws IOException {
        addFiles(fileName, "S3.wav");
        assertThat(nameOf(convert(), fileName)).isEqualTo(format + " transcription of S3");
    }

    @Test
    void someExtensionsAreRecognisedByTheContent() throws IOException {
        addFiles("S3.wav", "S4.wav");
        addFile("S3.xml", PANGLOSS_TEXT);
        addFile("S4.xml", TEI_TEXT);
        addFile("S3.txt", TOOLBOX_TEXT);
        addFile("S3.sfm", TOOLBOX_TEXT);
        addFile("S3.json", "{\"segments\": [{\"start\": 0.0, \"end\": 1.5, \"text\": \"word\"}]}");
        addFile("S3.tsv", "start\tend\ttext\n0\t1500\tword\n");
        Model m = convert();
        assertThat(nameOf(m, "S3.xml")).isEqualTo("Pangloss transcription of S3");
        assertThat(nameOf(m, "S4.xml")).isEqualTo("TEI transcription of S4");
        assertThat(nameOf(m, "S3.txt")).isEqualTo("Toolbox transcription of S3 (S3.txt)");
        assertThat(nameOf(m, "S3.sfm")).isEqualTo("Toolbox transcription of S3 (S3.sfm)");
        assertThat(nameOf(m, "S3.json")).isEqualTo("JSON transcription of S3");
        assertThat(nameOf(m, "S3.tsv")).isEqualTo("TSV transcription of S3");
    }

    @ParameterizedTest
    @ValueSource(strings = {"S3.pfsx", "S3.etf", "S3.eaf.001", "S3.eaf.bak", "~$S3_transcription.docx",
            "S3.txt", "S3.xml", "S3.json", "S3.tsv", "S3.pdf", "S3.jpg", "S3"})
    void theOtherFilesOfTheSameNameAreNotTranscriptions(String fileName) throws IOException {
        addFiles(fileName, "S3.wav");
        Model m = convert();
        assertThat(nameOf(m, fileName)).isEqualTo(fileName);
        assertThat(values(m, fileName, RICO.hasGeneticLinkToRecordResource)).isEmpty();
    }

    @Test
    void subtitlesWithALanguageCodeMayBeATranslation() throws IOException {
        addFiles("S3.mp4", "S3.srt", "S3.fr.srt");
        Model m = convert();
        assertThat(nameOf(m, "S3.srt")).isEqualTo("SRT transcription of S3");
        assertThat(nameOf(m, "S3.fr.srt")).isEqualTo("SRT subtitles of S3");
        assertThat(values(m, "S3.fr.srt", RICO.hasGeneticLinkToRecordResource)).containsExactly(record("S3.mp4").stringValue());
        assertThat(values(m, "S3.fr.srt", RICO.hasDocumentaryFormType)).isEmpty();
    }

    @Test
    void severalTranscriptionsOfARecordingHaveDifferentNames() throws IOException {
        addFiles("S3.wav", "S3.eaf", "S3_v2.eaf", "S3.TextGrid");
        Model m = convert();
        assertThat(nameOf(m, "S3.eaf")).isEqualTo("Elan transcription of S3 (S3.eaf)");
        assertThat(nameOf(m, "S3_v2.eaf")).isEqualTo("Elan transcription of S3 (S3_v2.eaf)");
        assertThat(nameOf(m, "S3.TextGrid")).isEqualTo("Praat transcription of S3");
    }

    @Test
    void severalRecordingsOfTheSameNameAreAllLinked() throws IOException {
        addFiles("S3.wav", "S3.mp4", "S3.eaf");
        assertThat(values(convert(), "S3.eaf", RICO.hasGeneticLinkToRecordResource))
                .containsExactlyInAnyOrder(record("S3.wav").stringValue(), record("S3.mp4").stringValue());
    }

    @Test
    void theRecordingIsInTheSameFolder() throws IOException {
        addFiles("S3.eaf");
        Files.writeString(project.resolve("Sessions/Session2_ID/S3.wav"), "x");
        Model m = convert();
        assertThat(nameOf(m, "S3.eaf")).isEqualTo("S3.eaf");
        assertThat(m.filter(null, RICO.hasGeneticLinkToRecordResource, null)).isEmpty();
    }

    @Test
    void theInstantiationKeepsTheFileName() throws IOException {
        addFiles("S3.wav", "S3.eaf");
        assertThat(convert().filter(iri("/session/Session4/instantiation/S3.eaf"), RICO.name, null).objects())
                .extracting(Value::stringValue).containsExactly("S3.eaf");
    }
}
