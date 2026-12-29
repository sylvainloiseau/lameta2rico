package io.github.sylvainloiseau.lameta2rico.lameta.model;

import java.nio.file.Path;
import java.util.Optional;
import java.util.OptionalLong;

import io.github.sylvainloiseau.lameta2rico.lameta.xml.XmlElement;

/**
 * A document of a Lameta project (media file, consent form, description document...) with its
 * optional {@code .meta} sidecar.
 *
 * @param file         absolute path of the document
 * @param relativePath path relative to the project root, with {@code /} separators, in Unicode NFC
 * @param sizeInBytes  size of the document, empty when it cannot be read
 * @param meta         content of {@code <file>.meta}, if present
 */
public record DocumentFile(Path file, String relativePath, OptionalLong sizeInBytes, Optional<XmlElement> meta) {

    /** The name as the file system gives it: on macOS, an accent can be a character of its own. */
    public String fileName() {
        return file.getFileName().toString();
    }

    /** The name in Unicode NFC, as in {@link #relativePath}. */
    public String normalizedFileName() {
        return relativePath.substring(relativePath.lastIndexOf('/') + 1);
    }
}
