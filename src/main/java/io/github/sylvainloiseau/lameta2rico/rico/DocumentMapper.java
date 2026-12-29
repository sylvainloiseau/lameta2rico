package io.github.sylvainloiseau.lameta2rico.rico;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.vocabulary.SKOS;

import io.github.sylvainloiseau.lameta2rico.lameta.model.Contribution;
import io.github.sylvainloiseau.lameta2rico.lameta.model.DocumentFile;
import io.github.sylvainloiseau.lameta2rico.lameta.transcription.Transcription;
import io.github.sylvainloiseau.lameta2rico.lameta.transcription.TranscriptionFinder;
import io.github.sylvainloiseau.lameta2rico.lameta.xml.XmlElement;
import io.github.sylvainloiseau.lameta2rico.vocabulary.RICO;

/**
 * A document → {@code rico:Record} + {@code rico:Instantiation}, plus its {@code .meta} (plan §5.2,
 * §5.6). A transcription is named after its recording and linked to it.
 */
final class DocumentMapper {

    private static final String TRANSCRIPTION_ROLE = "Transcription";

    /** File roles Lameta appends to renamed files ({@code <session>_<Role>.<ext>}), longest first. */
    static final List<String> KNOWN_FILE_ROLES = List.of(
            "Source", TRANSCRIPTION_ROLE, "Translation", "Consent", "Careful_Speech", "Oral_Translation", "Annotation")
            .stream().sorted(Comparator.comparingInt(String::length).reversed()).toList();

    private final ConversionContext ctx;
    private final ContributionMapper contributions;

    DocumentMapper(ConversionContext ctx) {
        this.ctx = ctx;
        this.contributions = new ContributionMapper(ctx);
    }

    /**
     * @param documents all the documents of one folder
     * @param container record set including the documents
     * @param dirName   name of the folder holding the documents (for file-type detection)
     * @param languages languages of the content (session languages), may be empty
     * @param describes resource the documents describe (project, for description documents)
     */
    void mapAll(List<DocumentFile> documents, IRI container, String dirName, List<IRI> languages, Optional<IRI> describes) {
        Map<DocumentFile, Transcription> transcriptions = TranscriptionFinder.transcriptionsAmong(documents);
        for (DocumentFile document : documents) {
            map(document, Optional.ofNullable(transcriptions.get(document)), container, dirName, languages, describes);
        }
    }

    private void map(DocumentFile document, Optional<Transcription> transcription, IRI container, String dirName,
            List<IRI> languages, Optional<IRI> describes) {
        String fileName = document.fileName();
        IRI record = ctx.uris.record(container, fileName);
        IRI instantiation = ctx.uris.instantiation(container, fileName);

        ctx.sink.add(container, RICO.includesOrIncluded, record);
        ctx.sink.type(record, RICO.Record);
        ctx.sink.literal(record, RICO.name, transcription.map(Transcription::name).orElse(document.normalizedFileName()));
        ctx.sink.add(record, RICO.hasOrHadDigitalInstantiation, instantiation);

        ctx.sink.type(instantiation, RICO.Instantiation);
        ctx.sink.literal(instantiation, RICO.name, document.normalizedFileName());
        ctx.sink.add(instantiation, RICO.isOrWasDigitalInstantiationOf, record);
        ctx.storage.mapFile(instantiation, document);

        transcription.ifPresent(t -> t.recordings().forEach(recording -> ctx.sink.add(record, RICO.hasGeneticLinkToRecordResource,
                ctx.uris.record(container, recording.fileName()))));
        Optional<String> formType = transcription.isEmpty() ? fileType(fileName, dirName)
                : transcription.filter(t -> !t.mayBeATranslation()).map(t -> TRANSCRIPTION_ROLE);
        formType.ifPresent(type -> ctx.sink.add(record, RICO.hasDocumentaryFormType,
                ctx.vocabulary.term("documentaryFormType", null, type, RICO.DocumentaryFormType)));
        languages.forEach(l -> ctx.sink.add(record, RICO.hasOrHadLanguage, l));
        describes.ifPresent(d -> ctx.sink.add(record, RICO.describesOrDescribed, d));

        document.meta().ifPresent(meta -> mapMeta(record, meta));
    }

    private void mapMeta(IRI record, XmlElement meta) {
        FieldCursor fields = new FieldCursor(meta);
        fields.text("notes").ifPresent(n -> ctx.sink.literal(record, SKOS.NOTE, n));
        fields.consume("contributions");
        contributions.map(record, Contribution.from(meta), Optional.empty());
        fields.child("CustomFields").ifPresent(cf -> ctx.unmapped.handleCustomFields(record, cf));
        ctx.unmapped.handle(record, fields.remaining());
    }

    /**
     * File type from the Lameta naming convention: {@code <dirName>_<Type>.<ext>}, else a known
     * role at the end of the base name ({@code 131123_03_Source.WAV} → {@code Source}).
     */
    static Optional<String> fileType(String fileName, String dirName) {
        int dot = fileName.lastIndexOf('.');
        String base = dot > 0 ? fileName.substring(0, dot) : fileName;
        Matcher m = Pattern.compile("^" + Pattern.quote(dirName) + "_(.+)$").matcher(base);
        if (m.matches()) {
            return Optional.of(m.group(1));
        }
        return KNOWN_FILE_ROLES.stream().filter(role -> base.endsWith("_" + role)).findFirst();
    }
}
