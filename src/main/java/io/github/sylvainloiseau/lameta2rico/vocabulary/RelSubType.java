package io.github.sylvainloiseau.lameta2rico.vocabulary;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Namespace;
import org.eclipse.rdf4j.model.impl.SimpleNamespace;
import org.eclipse.rdf4j.model.util.Values;

/**
 * Relationships between PREMIS objects, from the list {@code relationshipSubType} of the Library
 * of Congress. PREMIS uses them as properties; they are not part of the ontology itself.
 */
public final class RelSubType {

    public static final String NAMESPACE = "http://id.loc.gov/vocabulary/preservation/relationshipSubType/";
    public static final String PREFIX = "relSubType";
    public static final Namespace NS = new SimpleNamespace(PREFIX, NAMESPACE);

    /** "includes": a representation includes a file. */
    public static final IRI includes = Values.iri(NAMESPACE, "inc");

    private RelSubType() {
    }
}
