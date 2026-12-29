package io.github.sylvainloiseau.lameta2rico.lameta.transcription;

import java.util.List;

import io.github.sylvainloiseau.lameta2rico.lameta.model.DocumentFile;

/**
 * A file recognised as the transcription of recordings of its folder.
 *
 * @param name               {@code "Elan transcription of S3"}; two transcriptions of a folder never have the same one
 * @param recordings         the recordings with its base name, at least one
 * @param mayBeATranslation  for subtitles with a language code ({@code S3.fr.srt})
 */
public record Transcription(String name, List<DocumentFile> recordings, boolean mayBeATranslation) {
}
