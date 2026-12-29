# lameta2rico

Converts a [SayMore/Lameta](https://github.com/onset/lameta) project directory into an RDF graph
that uses [RiC-O 1.0.2](https://www.ica.org/standards/RiC/ontology) (Records in Contexts). This
is the Java port of `parse_lameta.py` from rdf4lfd: the ad hoc `lameta:` vocabulary is replaced
by RiC-O, and the output goes through Eclipse RDF4J.

The converter implements the [ricimporterplugin](https://github.com/sylvainloiseau/ricImporterPlugin)
API (`RdfConverter`/`RdfConverterProvider`, name `"lameta"`, input kind `DIRECTORY`). It can therefore be used from the
command line, as a library, or loaded straight into an RDF4J triplestore.

## Install

The library is on Maven Central:

```xml
<dependency>
  <groupId>io.github.sylvainloiseau</groupId>
  <artifactId>lameta2rico</artifactId>
  <version>0.0.2</version>
</dependency>
```

The command-line tool, a single jar with its dependencies (`lameta2rico-<version>-cli.jar`,
Java 17), is attached to each [GitHub release](https://github.com/sylvainloiseau/lameta2rico/releases).

## Build

Requires Java 17+ and Maven.

```
mvn verify      # build + tests; produces target/lameta2rico-<version>-cli.jar (executable)
```

## Command line

```
java -jar target/lameta2rico-0.1.0-SNAPSHOT-cli.jar [-f FORMAT] [-p PREFIX]
     [--include-contact-info] [--unmapped=description|drop] [--defined-folder IRI]
     PROJECT_DIR OUTPUT_FILE
```

- **Format**: `-f` (`rdfxml`, `turtle`, `ntriples`, `nquads`, `trig`, `trix`, `n3`, `jsonld`,
  `rdfjson`, `binary`, or an RDF4J format name or MIME type). Otherwise it is taken from the
  output file extension (`.rdf`/`.xml`/`.owl`, `.ttl`, `.nt`, `.nq`, `.trig`, `.trix`, `.n3`,
  `.jsonld`, `.rj`, `.brf`). Otherwise RDF/XML.
- **`-p`**: corpus URI prefix used to mint IRIs, e.g. `http://tuwari.huma-num.fr/corpus/tuwari`.
  Defaults to `urn:lameta2rico:<project dir name>`, with a warning.
- **`--include-contact-info`**: also export people's `howToContact` field (personal data; off
  by default).
- **`--unmapped`**: fields with no RiC-O equivalent (custom fields, parents' languages,
  education…) become `rico:generalDescription "<label>: <value>"` (`description`, the default)
  or are left out (`drop`).
- **`--defined-folder`**: IRI of the `premis:StorageLocation` that already stands for the project
  directory in your data (see *Files* below). By default a new one is described.

Exit codes: 0 success, 1 conversion error, 2 usage error. The output file is written
atomically, so a failed run never leaves a partial file.

```
java -jar target/lameta2rico-0.1.0-SNAPSHOT-cli.jar -p http://tuwari.huma-num.fr/corpus/tuwari \
     ~/Lameta/Tuwari tuwari.ttl
```

## Library

```java
RdfConverter converter = RdfConverters.get("lameta").create(
        Path.of("/data/Lameta/Tuwari"),
        ConverterOptions.builder("http://tuwari.huma-num.fr/corpus/tuwari")
                .set("unmapped", "drop")          // optional; also includeContactInfo, definedFolderIri
                .build());
// or: new Lameta2RicoConverter(dir, options)

Model model = converter.toModel();                                    // in memory
RdfOutput.write(converter, Path.of("tuwari.ttl"), RDFFormat.TURTLE);  // to a file
RepositoryLoader.replaceGraph(repository, converter);                 // into an RDF4J repository:
                                                                      // replaces the project's named graph atomically
converter.convert(anyRdfHandler);                                     // any RDF4J sink
```

When used as a library, the RDF4J writer modules and picocli are optional dependencies: add
the `rdf4j-rio-*` modules for the formats you write. `RepositoryLoader` needs
`rdf4j-repository-api`, which an application with a triplestore already has.

## Output model (summary)

| Lameta | RiC-O |
|---|---|
| Project (`.sprj`) | `rico:RecordSet` (`ric-rst:Fonds`) named "*title* (lameta application project)", with record sets (`ric-rst:Series`) for `Sessions`, `People`, `DescriptionDocuments`, `OtherDocuments`, named "Sessions (lameta application)"… |
| Session folder | `rico:RecordSet` (`ric-rst:File`) that `rico:documents` a `rico:Activity` (the recording event) |
| Person | `rico:Person` + a `rico:RecordSet` of their documents (`rico:hasOrHadMainSubject`), named "*directory* (lameta application people directory)" |
| File (+ `.meta`) | `rico:Record` + `rico:Instantiation` (`rico:hasOrHadDigitalInstantiation`), which includes a `premis:File` with its name, size and storage location |
| Transcription of a recording | its `rico:Record` is linked to that of the recording with `rico:hasGeneticLinkToRecordResource`, and named "Elan transcription of S3" |
| Contributor | `rico:CreationRelation` (`relationHasSource` / `relationHasTarget` / `creationWithRole`); `rico:hasCreator` for author-like roles |
| Languages, genres, places, roles, keywords… | shared nodes: `rico:Language`, `rico:ActivityType`, `rico:Place`, `rico:RoleType`, `rico:Concept`… |

Every entity is named with `rico:name`.

The full field-by-field mapping, the IRI scheme and the open modelling questions are in
[`.claude/plan/lameta2rdf-java-port.md`](.claude/plan/lameta2rdf-java-port.md); files,
transcriptions and names are in
[`.claude/plan/premis-files-and-names.md`](.claude/plan/premis-files-and-names.md).

### Files

Files and folders are described with [PREMIS 3](http://www.loc.gov/premis/rdf/v3/):

```turtle
<…/instantiation/S3.wav> a rico:Instantiation , premis:Representation ;
    relSubType:inc <{prefix}/file/Sessions/S3/S3.wav> .
<{prefix}/file/Sessions/S3/S3.wav> a premis:File ;
    premis:originalName "S3.wav" ; premis:size "1048576"^^xsd:nonNegativeInteger ;
    premis:storedAt <{prefix}/storageLocation/Sessions/S3/S3.wav> .
<{prefix}/storageLocation/Sessions/S3/S3.wav> a premis:StorageLocation ;
    rdf:value "Sessions/S3/S3.wav" ;                  # relative to the project directory
    dcterms:isPartOf <{prefix}/storageLocation> .     # the project directory
```

- A record set made from a folder is linked to the storage location of this folder with
  `dcterms:relation`.
- The absolute path of the project is never written: it changes with the computer, and can hold a
  user name.
- `<{prefix}/storageLocation>` stands for the project directory. With `--defined-folder` (option
  `definedFolderIri`), everything is part of the given storage location instead, and nothing is
  said about it. [FieldArchive](https://github.com/sylvainloiseau/FieldArchive) uses it to import a
  project into one of its defined folders.

### Transcriptions

A file is the transcription of an audio or video file **of the same folder** when both have the same
base name, ignoring case and accents:

- `S3.eaf`, `S3.wav.annotations.eaf`, `S3_transcription.docx` or `S3_v2.TextGrid` for `S3.wav`;
  `S1_Transcription.eaf` for `S1_Source.wav`. A final number is part of the name: `S3_02.eaf` is not
  the transcription of `S3.wav`.
- and when it is in the format of a transcription tool (ELAN, Praat, FLEx, Transcriber, CLAN,
  EXMARaLDA, Pangloss, Toolbox, TEI, speech recognition), in a subtitle format, or a document whose
  name has a word that means "transcription".

Subtitles with a language code (`S3.fr.srt`) may be a translation: they are linked to the recording,
but not typed as a transcription.

Differences from the Python converter:
- Contributors and participants are linked to the people of the `People` folder (matched by code, then by name).
- Files without a `.meta` file are included.
- A `.sprj`/`.session`/`.person` file whose name does not match its folder is still found, if it is the only one.
- Empty `.meta` files are ignored, with a warning.
- Hidden files (editor swap files) are skipped.

## Releasing

Push a tag `vX.Y.Z`. `.github/workflows/release.yml` then publishes version `X.Y.Z` to Maven
Central and attaches the CLI jar to the GitHub release. The workflow lists the repository
secrets it needs.

## License

MIT.
