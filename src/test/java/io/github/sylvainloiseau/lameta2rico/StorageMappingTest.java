package io.github.sylvainloiseau.lameta2rico;

import static io.github.sylvainloiseau.lameta2rico.TestProjects.iri;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.Value;
import org.eclipse.rdf4j.model.util.Models;
import org.eclipse.rdf4j.model.util.Values;
import org.eclipse.rdf4j.model.vocabulary.DCTERMS;
import org.eclipse.rdf4j.model.vocabulary.RDF;
import org.eclipse.rdf4j.model.vocabulary.RDFS;
import org.eclipse.rdf4j.model.vocabulary.XSD;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.cnrs.lacito.ricimporterplugin.ConverterOptions;
import io.github.sylvainloiseau.lameta2rico.vocabulary.PREMIS;
import io.github.sylvainloiseau.lameta2rico.vocabulary.RICO;
import io.github.sylvainloiseau.lameta2rico.vocabulary.RelSubType;

/** Files and folders in PREMIS (plan {@code premis-files-and-names.md}, §2). */
class StorageMappingTest {

    private static final IRI PROJECT = iri("/project/Test");
    private static final IRI PROJECT_LOCATION = iri("/storageLocation");
    private static final IRI DEFINED_FOLDER = Values.iri("http://example.org/archive/StorageLocation/1f0c");

    @TempDir
    Path tmp;

    private static Model convertIntoDefinedFolder(Path project, String definedFolderIri) {
        return new Lameta2RicoConverter(project, ConverterOptions.builder(TestProjects.BASE)
                .set("definedFolderIri", definedFolderIri).build()).toModel();
    }

    private static void rename(Path file, String newName) throws IOException {
        Files.move(file, file.resolveSibling(newName));
    }

    @Test
    void anInstantiationIncludesItsFileWhichIsStoredAtItsLocation() {
        Model m = TestProjects.convert("Test");
        IRI instantiation = iri("/person/John%20Doe/documents/instantiation/John%20Doe_Consent.txt");
        IRI file = iri("/file/People/John%20Doe/John%20Doe_Consent.txt");
        IRI location = iri("/storageLocation/People/John%20Doe/John%20Doe_Consent.txt");
        assertThat(m.filter(instantiation, RDF.TYPE, null).objects()).containsExactlyInAnyOrder(RICO.Instantiation, PREMIS.Representation);
        assertThat(m.filter(instantiation, RelSubType.includes, null).objects()).containsExactly(file);
        assertThat(m.filter(instantiation, RICO.identifier, null)).as("the path is no longer an identifier").isEmpty();
        assertThat(m.filter(file, RDF.TYPE, null).objects()).containsExactly(PREMIS.File);
        assertThat(m.filter(file, PREMIS.originalName, null).objects()).containsExactly(Values.literal("John Doe_Consent.txt"));
        assertThat(m.filter(file, PREMIS.size, null).objects()).containsExactly(Values.literal("11", XSD.NON_NEGATIVE_INTEGER));
        assertThat(m.filter(file, PREMIS.storedAt, null).objects()).containsExactly(location);
        assertThat(m.filter(location, RDF.TYPE, null).objects()).containsExactly(PREMIS.StorageLocation);
        assertThat(m.filter(location, RDF.VALUE, null).objects()).containsExactly(Values.literal("People/John Doe/John Doe_Consent.txt"));
        assertThat(m.filter(location, DCTERMS.IS_PART_OF, null).objects()).containsExactly(PROJECT_LOCATION);
    }

    @Test
    void everyFolderIsLinkedToItsLocation() {
        Model m = TestProjects.convert("Test");
        assertThat(m.filter(PROJECT, DCTERMS.RELATION, null).objects()).containsExactly(PROJECT_LOCATION);
        assertThat(m.filter(PROJECT_LOCATION, RDFS.LABEL, null).objects()).containsExactly(Values.literal("Test"));
        for (String folder : List.of("Sessions", "People", "DescriptionDocuments", "OtherDocuments")) {
            assertThat(m.contains(iri("/project/Test/" + folder), DCTERMS.RELATION, iri("/storageLocation/" + folder))).as(folder).isTrue();
        }
        assertThat(m.contains(iri("/session/Session4"), DCTERMS.RELATION, iri("/storageLocation/Sessions/Session4"))).isTrue();
        assertThat(m.contains(iri("/person/John%20Doe/documents"), DCTERMS.RELATION, iri("/storageLocation/People/John%20Doe"))).isTrue();
        assertThat(m.contains(iri("/storageLocation/People/John%20Doe"), RDF.VALUE, Values.literal("People/John Doe"))).isTrue();
        assertThat(m.filter(null, DCTERMS.RELATION, null)).hasSize(12);
    }

    @Test
    void aDefinedFolderIsOnlyReferredTo() {
        Model own = TestProjects.convert("Test");
        Model m = convertIntoDefinedFolder(TestProjects.project("Test"), DEFINED_FOLDER.stringValue());
        assertThat(m).hasSize(own.size() - 2); // the type and the name of its own location
        assertThat(m.contains(DEFINED_FOLDER, null, null)).isFalse();
        assertThat(m.contains(PROJECT, DCTERMS.RELATION, DEFINED_FOLDER)).isTrue();
        assertThat(m.filter(null, DCTERMS.IS_PART_OF, null).objects()).containsExactly(DEFINED_FOLDER);
        assertThat(m.filter(null, RDF.TYPE, PREMIS.File).subjects()).isEqualTo(own.filter(null, RDF.TYPE, PREMIS.File).subjects());
        assertThat(m.contains(PROJECT_LOCATION, null, null)).isFalse();
        assertThat(m.contains(null, null, PROJECT_LOCATION)).isFalse();
    }

    @Test
    void anInvalidDefinedFolderIsRefusedAndABlankOneIsNone() {
        Path project = TestProjects.project("Test");
        for (String invalidIri : List.of("not an iri", "relative/path")) {
            assertThatThrownBy(() -> convertIntoDefinedFolder(project, invalidIri))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("definedFolderIri").hasMessageContaining(invalidIri);
        }
        assertThat(Models.isomorphic(convertIntoDefinedFolder(project, " "), TestProjects.convert("Test"))).isTrue();
    }

    @Test
    void pathsKeepEverySpecialCharacterAndAreInNfc() throws IOException {
        Path project = TestProjects.copy("Test", tmp);
        Path other = project.resolve("OtherDocuments");
        Files.writeString(other.resolve("50% of #1 +more.txt"), "x");
        Files.writeString(other.resolve("E\u0301te\u0301.txt"), "x");
        Files.writeString(other.resolve(" idees.txt"), "x");
        Model m = TestProjects.converter(project).toModel();
        assertThat(m.contains(iri("/storageLocation/OtherDocuments/50%25%20of%20%231%20%2Bmore.txt"), RDF.VALUE,
                Values.literal("OtherDocuments/50% of #1 +more.txt"))).isTrue();
        IRI nfcFile = iri("/file/OtherDocuments/%C3%89t%C3%A9.txt");
        assertThat(m.contains(nfcFile, PREMIS.originalName, Values.literal("\u00C9t\u00E9.txt"))).isTrue();
        assertThat(m.contains(iri("/file/OtherDocuments/%20idees.txt"), PREMIS.originalName, Values.literal(" idees.txt"))).isTrue();
        assertThat(m.contains(iri("/file/OtherDocuments/idees.txt"), PREMIS.originalName, Values.literal("idees.txt"))).isTrue();
    }

    @Test
    void theGraphDoesNotDependOnWhereTheProjectIs() {
        Path here = TestProjects.copy("Test", tmp.resolve("here"));
        Path elsewhere = TestProjects.copy("Test", tmp.resolve("elsewhere"));
        Model m = TestProjects.converter(here).toModel();
        assertThat(Models.isomorphic(m, TestProjects.converter(elsewhere).toModel())).isTrue();
        assertThat(Stream.concat(m.subjects().stream(), m.objects().stream()).map(Value::stringValue))
                .noneMatch(text -> text.contains(tmp.getFileName().toString()));
    }

    @Test
    void aMissingDirectoryKeepsItsRecordSetWithoutLocation() throws IOException {
        Path project = TestProjects.copy("Test", tmp);
        try (Stream<Path> files = Files.walk(project.resolve("Sessions"))) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(file);
            }
        }
        Model m = TestProjects.converter(project).toModel();
        IRI sessions = iri("/project/Test/Sessions");
        assertThat(m.contains(sessions, RDF.TYPE, RICO.RecordSet)).isTrue();
        assertThat(m.contains(sessions, DCTERMS.RELATION, null)).isFalse();
        assertThat(m.contains(iri("/storageLocation/Sessions"), null, null)).isFalse();
    }

    @Test
    void aProjectWithoutTitleHasTheNameOfItsDirectory() throws IOException {
        Path project = TestProjects.copy("Test", tmp);
        Path sprj = project.resolve("Test.sprj");
        String content = Files.readString(sprj);
        Files.writeString(sprj, content.replaceAll("<Title[^>]*>[^<]*</Title>", ""));
        assertThat(Files.readString(sprj)).isNotEqualTo(content);
        rename(sprj, "Tuwari.sprj");
        rename(project, "Tuwari");
        Model m = TestProjects.converter(tmp.resolve("Tuwari")).toModel();
        assertThat(m.filter(iri("/project/Tuwari"), RICO.name, null).objects())
                .containsExactly(Values.literal("Tuwari (lameta application project)"));
        assertThat(m.filter(PROJECT_LOCATION, RDFS.LABEL, null).objects()).isEqualTo(Set.of(Values.literal("Tuwari")));
    }
}
