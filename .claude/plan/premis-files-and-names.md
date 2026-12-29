# Plan: files in PREMIS, transcriptions and names (release 0.0.2)

Status: **steps 1 to 5 of §9 implemented** (2026-12-29), on the local branches `premis-files` of `lameta2rico` and
`lameta-defined-folder` of FieldArchive. Remaining: merge, tag `v0.0.2` and the version in FieldArchive (§8).

Two things were added in FieldArchive during the implementation: a file associated by hand before the sync was indeed shown
twice, which is corrected (§7.5); and the report of the last import (`app:lastImport`) gives the name of the folder and
relative paths, so that the absolute path is written with the folder only (§7.2).

Changes in the plugin and in FieldArchive, then a release:

1. The path of each file is written in the form that the *Files* page of FieldArchive reads: `premis:File`,
   `premis:Representation`, `premis:StorageLocation` (§2).
2. A transcription with the same base name as a recording is linked to the Record of that recording, and named after its
   application or format: "Elan transcription of S3" (§3).
3. `rico:name` instead of `rico:title` (§4.1).
4. New names for the record sets of the project, of its four folders and of each person (§4.2).
5. In FieldArchive, the directory of the lameta project is no longer typed: the user chooses a *defined folder*, or
   creates one. The plugin receives its IRI, and the files of lameta are part of that folder (§2.4, §7).
6. Version `0.0.2` is released with the tag `v0.0.2`, then used by FieldArchive (§8).

The RDF model comes from §2.2, §2.4 and §2.7 of `FieldArchive/.claude/plans/files-page.md`, and the recognition of
transcriptions from its §3.8. The first plan of the plugin is `lameta2rdf-java-port.md`; this one replaces its rows on
`FileUrl`, `FileType` and `rico:title`.

## 1. Where the plugin stands

- Each file gives a `rico:Record` and a `rico:Instantiation`, both with `rico:title "<file name>"`. The path is the
  `rico:identifier` of the Instantiation (`DocumentMapper`).
- **A transcription therefore already has a Record of its own.** Only the link to the recording is missing, and most of
  the time the form type: `S1_Transcription.txt` gets the type "Transcription" from its name, `S1.eaf` gets none.
- `rico:title` is written in five places: `DocumentMapper` (Record and Instantiation), `SessionMapper`, `PersonMapper`,
  `ProjectMapper` (the project, and its folders).
- The 65 tests pass. `Models.isomorphic` compares the whole graph of the sample `Test` with `expected/Test.ttl`, which
  will change a lot.
- FieldArchive uses the snapshot of 2026-10-17. Since then, `src` has only changed in the command line.

**No existing IRI changes.** What users have added in FieldArchive to the entities of a lameta source, and their data
matching links, stay attached after the next sync.

## 2. Files and folders in PREMIS

### 2.1 What is written

```turtle
# {folder} is the defined folder chosen in FieldArchive, for example <{project prefix}/StorageLocation/1f0c…> (§2.4).
# The plugin only refers to it: its type, its name and its path are already in FieldArchive.

# a file
<…/instantiation/131109_03.WAV> a rico:Instantiation , premis:Representation ;
    rico:name "131109_03.WAV" ;
    rico:isOrWasDigitalInstantiationOf <…/record/131109_03.WAV> ;
    relSubType:inc <{base}/file/Sessions/Session1/131109_03.WAV> .

<{base}/file/Sessions/Session1/131109_03.WAV> a premis:File ;
    premis:originalName "131109_03.WAV" ;
    premis:size "1048576"^^xsd:nonNegativeInteger ;                # in bytes
    premis:storedAt <{base}/storageLocation/Sessions/Session1/131109_03.WAV> .

<{base}/storageLocation/Sessions/Session1/131109_03.WAV> a premis:StorageLocation ;
    rdf:value "Sessions/Session1/131109_03.WAV" ;
    dcterms:isPartOf {folder} .

# a folder
<{base}/session/Session1> a rico:RecordSet ;
    dcterms:relation <{base}/storageLocation/Sessions/Session1> .
<{base}/storageLocation/Sessions/Session1> a premis:StorageLocation ;
    rdf:value "Sessions/Session1" ;
    dcterms:isPartOf {folder} .

# the project
<{base}/project/Test2> a rico:RecordSet ;
    dcterms:relation {folder} .
```

`{base}` is the base IRI of the import, not a directory.

| Prefix | Namespace |
|---|---|
| `premis` | `http://www.loc.gov/premis/rdf/v3/` |
| `relSubType` | `http://id.loc.gov/vocabulary/preservation/relationshipSubType/` |
| `dcterms` | `http://purl.org/dc/terms/` |

### 2.2 Rules

- **The Instantiation is never a `premis:File`**: it includes it (`relSubType:inc`). One Instantiation per file, as now.
- **`rico:identifier` no longer holds the path**, and nothing replaces it on the Instantiation. The identifiers of
  sessions, people, languages and the grant are unchanged.
- **`premis:size`** is the size in bytes at the time of the import, in the form that FieldArchive writes itself.
  FieldArchive compares it with the file on the disk to notice a change; the next sync writes the new size. A size that
  cannot be read is left out, with a warning.
- **No absolute path is written**: it can reveal a user name, and a source can be shared.
- **Every folder that has a RecordSet is linked to its storage location** with `dcterms:relation`: the project (to
  `{folder}` itself), `Sessions`, `People`, `DescriptionDocuments`, `OtherDocuments`, each session and each
  person. A `Sessions` or `People` directory missing on the disk still gets its RecordSet, as now, but no location.
- `.meta`, `.session`, `.person` and `.sprj` files, hidden files and subfolders are left out, as now.

### 2.3 IRIs and paths

- `{base}/file/{path}` and `{base}/storageLocation/{path}`, each segment of the path percent-encoded, the `/` kept.
- They depend only on the base IRI and the relative path, so that **they are the same at every import**, also when another
  folder is chosen for the source: only `dcterms:isPartOf` changes then.
- Paths, `premis:originalName` and these new IRIs are in Unicode **NFC**: macOS can return `É` as two characters, and
  FieldArchive compares in NFC. The IRIs of Records and Instantiations keep the file name as the system gives it, because
  changing them would detach what users have added.
- `UriFactory.encode` strips the spaces around a segment. The new IRIs must not, or `" a.txt"` and `"a.txt"` would be
  the same file.
- Known limit: two lameta projects converted with the **same base IRI** would share the IRIs of files with the same
  relative path, as their people and sessions do today. FieldArchive gives each data source its own base IRI by default.

### 2.4 The folder of the project

In the model of FieldArchive, a *defined folder* **is itself a `premis:StorageLocation`**, the one that the others are part
of. `dcterms:isPartOf` therefore points to a StorageLocation in both cases; what changes is **whose** it is: a folder that
the user has chosen, named and located, instead of a second one made by the plugin for the same directory.

- **New option `definedFolderIri`** of the plugin, passed like the others in `ConverterOptions`. The plugin API does not
  change, so `ricimporterplugin` needs no release. The input stays the path of the directory: the plugin has to read it.
- **The plugin writes nothing about this folder**: no type, name or path, only links to it. Otherwise its name would exist
  twice, and the data matching, which compares the entities described in several sources, would count the folder among them.
- **Without the option** (command line, other applications), the plugin has no folder to refer to. It then writes its own:
  `<{base}/storageLocation> a premis:StorageLocation ; rdfs:label "Test2"`, with the name of the directory. FieldArchive
  shows such a folder as *to locate*. The command line gets `--defined-folder IRI`.
- A value that is not an absolute IRI is refused before anything is read.
- **The folder must be the root of the lameta project**, the directory of its `.sprj` file, since the relative paths start
  there. A lameta project inside a larger defined folder gets a defined folder of its own: FieldArchive already recognises
  a file seen through two folders.

## 3. Transcriptions

### 3.1 What is written

```turtle
<…/record/131109_03.eaf> a rico:Record ;
    rico:name "Elan transcription of 131109_03" ;
    rico:hasDocumentaryFormType <{base}/documentaryFormType/Transcription> ;
    rico:hasGeneticLinkToRecordResource <…/record/131109_03.WAV> .
```

- The property is symmetric: it is written once, from the transcription to the recording. The form type says which of the
  two is the transcription.
- **Several recordings with the same base name** (`S3.wav`, `S3.mp4`): one link to each, since lameta gives each file its
  Record.
- **Several transcriptions of one recording** (`S3.eaf`, `S3.TextGrid`): one Record each. FieldArchive would group them
  in one Record, but in lameta each file has its own `.meta` with its own contributors.
- **Form type**: "Transcription", in place of the type that the plugin deduces from the name today. `S1_Source.eaf` is
  otherwise a "Source", like the recording, and in the folder `S1`, `S1_Source.wav.annotations.eaf` is a
  "Source.wav.annotations".
- A transcription for which no recording is found is written as now: its file name, the form type deduced from its name,
  and no link.

### 3.2 The heuristic

It is that of FieldArchive, with one important difference: **FieldArchive suggests and the user confirms, the plugin
writes directly.** Only the rules that are safe without a confirmation are kept.

**Which recording?** An audio or video file **of the same folder**, whose base name is the same, ignoring case and accents.
The first line that finds something wins:

| Compared | Example |
|---|---|
| 1. The two base names | `131109_03.eaf` and `131109_03.WAV` |
| 2. That of the transcription, without its known endings | `S3.wav.annotations.eaf`, `S3_transcr.docx`, `S3_v2.eaf`, `S3.fr.srt` and `S3.wav` |
| 3. The same, and that of the recording without `_Source` | `S1_Transcription.eaf` and `S1_Source.wav` |

- Known endings: `.annotations`, the extension of a recording, a word meaning "transcription", a language code, `v2`,
  `final`, `draft`.
- **A final number or date is not removed**, unlike in FieldArchive: `131109_03.eaf` would otherwise be linked to
  `131109.wav`, a different recording. Names like `131109_03` are those of our own samples.
- Line 3 is new: `<session>_Source` and `<session>_Transcription` are the names that lameta itself gives.

**Is it a transcription?** Asked only for the files that have a recording by the rules above:

| Rule | Files |
|---|---|
| Never | `.pfsx`, `.etf`, `.eaf.001`, `~$…`, `.bak` |
| Extension of a transcription tool | `.eaf`, `.TextGrid`, `.flextext`, `.trs`, `.cha`, `.exb`, `.exs` |
| Content of the first 64 KB | `.xml` (Pangloss, TEI of speech), `.txt` and `.sfm` (Toolbox), `.json` and `.tsv` (speech recognition) |
| Subtitles | `.srt`, `.vtt`, `.sbv`, `.ass`, `.ttml`. With a language code (`S3.fr.srt`), they may be a translation: the link is written, not the form type |
| Word in the name of a document | `transcr…`, `transkr…`, `trascr…`… in a `.docx`, `.odt`, `.pdf`, `.txt`, `.xlsx`… |

Not taken from FieldArchive, since you asked for the base name only: the recording named inside the file (the
`MEDIA_DESCRIPTOR` of an `.eaf`), and the only recording of the folder, which is a weak clue.

### 3.3 The name of the Record

**"{application or format} transcription of {recording}"**: `S3.eaf` gives "Elan transcription of S3", and `S3.TextGrid`
"Praat transcription of S3".

| File | Application or format |
|---|---|
| `.eaf` | Elan |
| `.TextGrid` | Praat |
| `.flextext` | FLEx |
| `.trs` | Transcriber |
| `.cha` | CLAN |
| `.exb`, `.exs` | EXMARaLDA |
| `.xml`, by its content | Pangloss, TEI |
| `.txt`, `.sfm`, by their content | Toolbox |
| `.json`, `.tsv`, by their content | JSON, TSV |
| `.srt`, `.vtt`, `.sbv`, `.ass`, `.ttml` | SRT, WebVTT, SBV, ASS, TTML |
| `.doc`, `.docx`; `.xls`, `.xlsx` | Word; Excel |
| `.odt`, `.ods` | OpenDocument |
| `.pdf`, `.rtf`, `.csv`; other `.txt` | PDF, RTF, CSV; Plain text |

- **{recording}** is the base name of the recording, without `_Source`: `S1_Transcription.eaf` beside `S1_Source.wav`
  gives "Elan transcription of S1".
- **Two transcriptions of a folder never have the same name.** `S3.eaf` and `S3_v2.eaf` would both be "Elan transcription
  of S3": each then has its file name in parentheses, "Elan transcription of S3 (S3_v2.eaf)".
- Subtitles with a language code, which may be a translation: "SRT subtitles of S3".
- Only the Record has this name. Its Instantiation keeps the file name, also in `premis:originalName`.

## 4. Names

### 4.1 `rico:name` instead of `rico:title`

In the five places of §1. The constant `RICO.title` is then unused and removed, and a test checks that no `rico:title` is
written. `rico:title` is a sub-property of `rico:name` in RiC-O, so nothing becomes false. FieldArchive reads both, in the
data matching too.

### 4.2 Names of the record sets

| RecordSet | Today | New |
|---|---|---|
| The project | `Test` | `Test (lameta application project)` |
| `Sessions` | `Sessions` | `Sessions (lameta application)` |
| `People` | `People` | `People (lameta application)` |
| Each person's folder | `John Doe` | `John Doe (lameta application people directory)` |
| Each session | `Session 1 Title` | unchanged |
| `DescriptionDocuments` | `DescriptionDocuments` | `DescriptionDocuments (lameta application)` |
| `OtherDocuments` | `OtherDocuments` | `OtherDocuments (lameta application)` |

- The request had no closing quote after `(lameta application people directory)`: read as the text above.
- The name of a person's folder is the name of the directory, as now. The `rico:Person` itself keeps its name, without
  suffix.
- A project without `<Title>` has no name today. It takes the name of its directory, with the suffix.

## 5. Code of the plugin

| File | Change |
|---|---|
| `vocabulary/PREMIS.java`, `vocabulary/RelSubType.java` | New, on the model of `RicRst`. `DCTERMS`, `RDF.VALUE` and `RDFS.LABEL` come from RDF4J |
| `vocabulary/RICO.java` | `+ hasGeneticLinkToRecordResource`, `− title` |
| `rico/UriFactory.java` | `storageLocation()`, `storageLocation(path)`, `file(path)` |
| `rico/StorageMapper.java` | New: the location of a folder or of a file, part of the given folder; the plugin's own root location without the option |
| `Lameta2RicoConverter`, `Lameta2RicoConverterProvider`, `cli/Lameta2RicoCli` | The option `definedFolderIri`, and `--defined-folder` |
| `rico/DocumentMapper.java` | The new form of a file; `mapAll(files, …)`, which replaces the same loop in three mappers and sees the whole folder, as §3 needs |
| `rico/SessionMapper`, `PersonMapper`, `ProjectMapper` | Names, `dcterms:relation`, `mapAll` |
| `rico/RicoGraphBuilder.java` | The three new prefixes |
| `lameta/LametaProjectReader`, `model/Folder`, `model/LametaProject`, `model/DocumentFile` | Relative path of a folder, paths in NFC, size of a file, whether `Sessions` and `People` exist |
| `lameta/transcription/` | New, without RDF: `TranscriptionFileRecognizer`, `RecordingFinder`, `TranscriptionVocabulary`, reduced copies of those of FieldArchive, and the resource `transcription-words.txt`. The recognizer answers with a new `TranscriptionFormat`, which holds the names of §3.3 |

- The lists of extensions and words then exist in both repositories. A comment on each side names the other. The plugin
  does not see those that a user adds in the settings of FieldArchive.
- A file that cannot be read for its content is judged by its name, with a warning: it never stops an import.

## 6. Tests of the plugin

- **`expected/Test.ttl`**: generated again, then **read by hand** before it becomes the reference. Apart from the names, the
  sample must gain exactly 79 triples: 8 for each of its 4 files, 4 for each of its 11 folders, 3 for the root.
  It is converted without `definedFolderIri`.
- **With `definedFolderIri`**: 77 triples instead of 79; every location and the project are linked to that IRI; the IRI is
  never the subject of a triple; the IRIs of files and locations are the same as without it. An invalid IRI is refused.
- **`.gitattributes`**: the sample projects are marked `-text`, so that git does not change their line endings on Windows,
  and with them the sizes expected by the tests.
- **`RicoMappingTest`**: a file, a folder, the root; no `rico:title`; no `rico:identifier` on an Instantiation; the names
  of §4.2.
- **Transcriptions**, on copies of the sample made by `TestProjects.copy`, so that the samples stay those of FieldArchive:
  each line of the two tables of §3.2; two recordings; `131109_03.eaf` beside `131109.wav` (no link); the same names in two
  sessions (no link).
- **Names of transcriptions**: one per line of the table of §3.3; `S3.eaf` and `S3.TextGrid`; `S3.eaf` and `S3_v2.eaf`;
  `S1_Source.eaf` (form type "Transcription"); a transcription without recording (its file name).
- **Paths**: a decomposed `É` gives an NFC path; spaces, `#`, `%` and `?` in names; the same IRIs after the project is
  moved to another directory; **no absolute path anywhere in the graph**.
- **`onlyKnownVocabulariesAreUsed`**: accepts the three new namespaces. The PREMIS terms are checked in
  `premis.rdf`, copied from FieldArchive into the test resources, as RiC-O is.
- A project without `Sessions` directory, and one without `<Title>`.

## 7. FieldArchive: the folder of a lameta source

### 7.1 The form

In *Create Data Source* and *Edit Data Source*, when the chosen plugin declares the option `definedFolderIri`, the text field
of the path is replaced by a drop-down:

```
 Import with              [ lameta — SayMore/Lameta project directory to RiC-O  ▾ ]
 Folder of the project    [ Kakabe — /Volumes/FieldDisk/Kakabe                  ▾ ]  [Import]
                          | Kakabe — /Volumes/FieldDisk/Kakabe                    |
                          | Photos — /Users/me/Photos                             |
                          | ⚠ Old corpus — not available                          |
                          | Create a new folder…                                  |
```

- **Create a new folder…** opens a small dialog: the path, with *Choose…*, and the name, proposed from the directory. The
  folder is created at once, with the default settings, and selected. If a folder has this path already, the dialog
  proposes that one instead.
- A folder *to locate* is in the list: choosing it asks for its path first. An unavailable one cannot be chosen.
- `definedFolderIri` is not shown among the *Importer options*.
- The other plugins and *Sync with an RDF file* keep the text field. A plugin gets the drop-down by declaring the option:
  nothing in FieldArchive tests the name "lameta".
- In a source already imported, choosing another folder offers to import it at once, as choosing another path does today.

### 7.2 The backend

- **The source refers to the folder, not to a path**: `<source> app:definedFolder <folder>` in the metadata graph, in place of
  `app:sourceLocation`. The path is then written in one place only. When the disk moves, the user locates the folder once
  in *Files*, and the next sync follows.
- `CreateExternalDataSourceRequest`, `UpdateDataSourceRequest` and the sync get `definedFolderIri`. `DataSourceDto` gets
  `definedFolderIri` and `definedFolderName`; its `sourceLocation` is then the path of the folder, so that the list, the detail
  panel and the confirmation need no change. `ImporterDto` gets `isDefinedFolderRequired`.
- At each import, `DataSourceService` reads the path of the folder and gives the plugin both: the path as its input, the
  IRI as `definedFolderIri`. It is not stored a second time among the importer options.
- It reads the path with a static method of `DefinedFolderStore`: that class already depends on `DataSourceService`, and the
  other direction would be a cycle.
- Folder unknown, not located or unavailable: the import is refused with a message that names it, and the previous content
  is kept, as for any failed import.

### 7.3 Deleting the folder

- **From the files settings**, nothing to correct: only the path is deleted while something refers to the folder, and
  `app:definedFolder` now counts. The confirmation adds the names of the sources that are imported from it.
- **From the entity editor, a gap has to be closed.** `RdfEntityService` refuses to delete a folder in use, but only looks for
  its use in the internal source. A folder used by lameta alone could be deleted, and its files would disappear from the
  page. It must look in every data source, and in `app:definedFolder`.
- Deleting the data source leaves the folder, which belongs to the user.

### 7.4 Sources already imported

They have a path and no folder. No folder is created without the user:

- *Edit* selects the defined folder that has the same path. Without one, it shows the recorded path with *Create a folder
  from this path*.
- *Sync* from the list opens this form, as it does today for a source without path.
- After this sync, everything is in the new form, and the folder has nothing left to locate.
- The *same path* suggestion remains for the sources not yet synced and for the other plugins.

### 7.5 Tests and documentation

- **`LametaFilesTest`**, rewritten: a folder is created on `Test2`, the source is imported from it, and **every file and folder is
  associated at once**, with no suggestion to accept and nothing to locate. An `.eaf` added beside a recording has its Record
  linked to that of the recording.
- **`DataSourceImportTest`**: the lameta sources are given a folder. New cases: folder moved then synced; another folder
  chosen (same IRIs of files); folder not located; a source that only has a path; a plugin without the option.
- **Deletions** of §7.3, each with a folder used by an external source only.
- **Backup then restore**: the source still knows its folder, and can be synced.
- **Files associated by hand before the change**: after the sync, each file still shows one Instantiation, not two, and
  nothing internal is lost. If not, it is corrected in FieldArchive.
- The form is tried in the application: creation, edition, a new folder, a folder to locate.
- `GLOSSARY.md` (*Path*, *Defined folder*, *Importer options*), `CLAUDE.md` (metadata graph, endpoints, importers),
  `Doc/Manual.md` (importing a lameta project), and §2.7 of `files-page.md`, which refers to this plan.

## 8. Release

What is published on Maven Central can never be replaced: an error found after the tag would need a version 0.0.3.
FieldArchive is therefore finished first, with a jar installed locally as `0.0.2-SNAPSHOT`.

### 8.1 The plugin

1. Branch `premis-files`, tests, documentation:
   - `README.md`: the rows *Project*, *Person* and *File* of the output model, a paragraph on files, one on transcriptions,
     and the option `--defined-folder`. Its installation example says version `0.1.0`, which does not exist on Maven
     Central: `0.0.2`.
   - `lameta2rdf-java-port.md`: a line at the top that refers to this plan.
2. Merge into `main` and push `main`, once FieldArchive works with the local jar.
3. **`git tag v0.0.2 && git push origin v0.0.2`** on that commit. The workflow `release.yml` runs the tests, publishes
   `0.0.2` on Maven Central and creates the GitHub release with the command-line jar. The version comes from the tag: the
   `pom.xml` keeps `0.1.0-SNAPSHOT`. The four secrets it needs are in the repository, and the release of `v0.0.1` took
   12 minutes and a half.
4. Check that the workflow succeeded, that the GitHub release has its jar, and that
   `https://repo1.maven.org/maven2/io/github/sylvainloiseau/lameta2rico/0.0.2/` answers.

### 8.2 FieldArchive

1. **`Backend/pom.xml`: `<lameta2rico.version>0.0.2</lameta2rico.version>`**, once 0.0.2 is on Maven Central. Its comment says
   that the plugin comes from GitHub Packages; it now comes from Maven Central. The same sentence is in `README.md`,
   `CLAUDE.md` and `.github/workflows/release.yml`. The token is still needed for the plugin API, used in version
   `0.1.0-SNAPSHOT`.
2. **`mvn clean package`, not `mvn package`.** Otherwise the old jar stays in `target/ricImporterPlugins` beside the new
   one, and FieldArchive refuses both plugins because they have the same name.
3. All the tests again, with the published version.

## 9. Order

| Step | Where | Done when |
|---|---|---|
| 1. Names (§4) | plugin | the golden file differs only by the names |
| 2. PREMIS and the folder (§2) | plugin | `Test` gains 79 triples, 77 with a folder; no absolute path in the graph |
| 3. Transcriptions (§3) | plugin | the tables of §3.2 and §3.3 are tests |
| 4. The folder of a source (§7.2, §7.3) | FieldArchive, with the local jar | `Test2` imported from a folder: every file is associated |
| 5. The form (§7.1, §7.4) | FieldArchive | tried in the application |
| 6. Documentation, merge, tag `v0.0.2` (§8.1) | plugin | 0.0.2 on Maven Central and on GitHub |
| 7. Version (§8.2) | FieldArchive | its tests pass with `lameta2rico.version` = `0.0.2` |

## 10. Decisions

Your answers of 2026-12-29:

1. **The Record of a transcription is named after its application or format**, "Elan transcription of S3", so that
   `S3.eaf` and `S3.TextGrid` do not have the same name (§3.3).
2. **`DescriptionDocuments` and `OtherDocuments` also get the suffix** `(lameta application)` (§4.2).
3. **The size of the files is written**, with `premis:size` (§2).
4. **The directory of a lameta source is a defined folder of FieldArchive**, chosen or created in the form of the data
   source, and the plugin receives its IRI (§2.4, §7).

Choices made for the fourth, to change if you disagree:

- The defined folder is the root of the lameta project, not a folder above it (§2.4).
- A folder created from the form stays when the import then fails, as it can serve again (§7.1).
