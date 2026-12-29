package io.github.sylvainloiseau.lameta2rico.rico;

import java.text.Normalizer;

/**
 * Names of the record sets made from the folders of a Lameta project. They say where the record
 * set comes from: beside the entities of other sources, "People" or "John Doe" would be ambiguous.
 * A session keeps its own title.
 */
final class RecordSetNames {

    private RecordSetNames() {
    }

    /** @param title title of the project, else the name of its directory */
    static String ofProject(String title) {
        return normalized(title) + " (lameta application project)";
    }

    /** {@code Sessions}, {@code People}, {@code DescriptionDocuments} and {@code OtherDocuments}. */
    static String ofProjectFolder(String dirName) {
        return dirName + " (lameta application)";
    }

    /** The documents of a person; the {@code rico:Person} keeps its name. */
    static String ofPersonFolder(String dirName) {
        return normalized(dirName) + " (lameta application people directory)";
    }

    /** In Unicode NFC: on macOS, an accent of a directory name can be a character of its own. */
    static String normalized(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFC);
    }
}
