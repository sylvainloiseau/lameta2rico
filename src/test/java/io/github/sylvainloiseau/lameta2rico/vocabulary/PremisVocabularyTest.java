package io.github.sylvainloiseau.lameta2rico.vocabulary;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.vocabulary.OWL;
import org.eclipse.rdf4j.model.vocabulary.RDF;
import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.rio.Rio;
import org.junit.jupiter.api.Test;

public class PremisVocabularyTest {

    /** The PREMIS 3 ontology, as published by the Library of Congress. */
    public static Model loadPremis() throws IOException {
        try (InputStream in = PremisVocabularyTest.class.getResourceAsStream("/ontologies/premis.rdf")) {
            return Rio.parse(in, PREMIS.NAMESPACE, RDFFormat.RDFXML);
        }
    }

    @Test
    void everyConstantIsDeclaredInPremis() throws IOException {
        Model ontology = loadPremis();
        for (IRI type : List.of(PREMIS.File, PREMIS.Representation, PREMIS.StorageLocation)) {
            assertThat(ontology.contains(type, RDF.TYPE, OWL.CLASS)).as("%s is a class of PREMIS 3", type).isTrue();
        }
        Set<IRI> propertyTypes = Set.of(OWL.OBJECTPROPERTY, OWL.DATATYPEPROPERTY);
        for (IRI property : List.of(PREMIS.originalName, PREMIS.size, PREMIS.storedAt)) {
            assertThat(ontology.filter(property, RDF.TYPE, null).objects())
                    .as("%s is a property of PREMIS 3", property).anyMatch(propertyTypes::contains);
        }
    }
}
