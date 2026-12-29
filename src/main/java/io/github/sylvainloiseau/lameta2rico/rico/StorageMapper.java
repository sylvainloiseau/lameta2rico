package io.github.sylvainloiseau.lameta2rico.rico;

import java.util.Optional;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.vocabulary.DCTERMS;
import org.eclipse.rdf4j.model.vocabulary.RDF;
import org.eclipse.rdf4j.model.vocabulary.RDFS;

import io.github.sylvainloiseau.lameta2rico.lameta.model.DocumentFile;
import io.github.sylvainloiseau.lameta2rico.vocabulary.PREMIS;
import io.github.sylvainloiseau.lameta2rico.vocabulary.RelSubType;

/**
 * Where the files and folders of the project are, in PREMIS. A path is relative to the project
 * directory, whose own absolute path is never written: it changes with the computer and can hold
 * a user name.
 */
final class StorageMapper {

    private final ConversionContext ctx;
    private final IRI projectLocation;
    private final boolean isProjectLocationGiven;

    /** @param givenProjectLocation the storage location that already stands for the project directory, if any */
    StorageMapper(ConversionContext ctx, Optional<IRI> givenProjectLocation) {
        this.ctx = ctx;
        this.projectLocation = givenProjectLocation.orElseGet(ctx.uris::storageLocation);
        this.isProjectLocationGiven = givenProjectLocation.isPresent();
    }

    /**
     * Links the project to its directory. A given location is only referred to: it is described
     * by the application it comes from.
     */
    void mapProjectDirectory(IRI projectRecordSet, String directoryName) {
        ctx.sink.add(projectRecordSet, DCTERMS.RELATION, projectLocation);
        if (!isProjectLocationGiven) {
            ctx.sink.type(projectLocation, PREMIS.StorageLocation);
            ctx.sink.literal(projectLocation, RDFS.LABEL, RecordSetNames.normalized(directoryName));
        }
    }

    /** Links the record set made from a folder to the storage location of this folder. */
    void mapFolder(IRI recordSet, String relativePath) {
        ctx.sink.add(recordSet, DCTERMS.RELATION, storageLocation(relativePath));
    }

    /** The instantiation includes the file; it is never the file itself. */
    void mapFile(IRI instantiation, DocumentFile document) {
        IRI file = ctx.uris.file(document.relativePath());
        ctx.sink.type(instantiation, PREMIS.Representation);
        ctx.sink.add(instantiation, RelSubType.includes, file);
        ctx.sink.type(file, PREMIS.File);
        ctx.sink.path(file, PREMIS.originalName, document.normalizedFileName());
        document.sizeInBytes().ifPresent(size -> ctx.sink.nonNegativeInteger(file, PREMIS.size, size));
        ctx.sink.add(file, PREMIS.storedAt, storageLocation(document.relativePath()));
    }

    private IRI storageLocation(String relativePath) {
        IRI location = ctx.uris.storageLocation(relativePath);
        ctx.sink.type(location, PREMIS.StorageLocation);
        ctx.sink.path(location, RDF.VALUE, relativePath);
        ctx.sink.add(location, DCTERMS.IS_PART_OF, projectLocation);
        return location;
    }
}
