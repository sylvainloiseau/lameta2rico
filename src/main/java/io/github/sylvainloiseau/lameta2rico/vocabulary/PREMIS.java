package io.github.sylvainloiseau.lameta2rico.vocabulary;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Namespace;
import org.eclipse.rdf4j.model.impl.SimpleNamespace;
import org.eclipse.rdf4j.model.util.Values;

/**
 * Terms of the PREMIS 3 ontology used to describe the files of a project and where they are
 * stored. Every constant is checked against {@code ontologies/premis.rdf} by the tests.
 */
public final class PREMIS {

    public static final String NAMESPACE = "http://www.loc.gov/premis/rdf/v3/";
    public static final String PREFIX = "premis";
    public static final Namespace NS = new SimpleNamespace(PREFIX, NAMESPACE);

    public static final IRI File = Values.iri(NAMESPACE, "File");
    public static final IRI Representation = Values.iri(NAMESPACE, "Representation");
    public static final IRI StorageLocation = Values.iri(NAMESPACE, "StorageLocation");

    public static final IRI originalName = Values.iri(NAMESPACE, "originalName");
    public static final IRI size = Values.iri(NAMESPACE, "size");
    public static final IRI storedAt = Values.iri(NAMESPACE, "storedAt");

    private PREMIS() {
    }
}
