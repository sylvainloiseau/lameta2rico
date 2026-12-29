package io.github.sylvainloiseau.lameta2rico.cli;

import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.concurrent.Callable;

import org.eclipse.rdf4j.rio.RDFFormat;

import io.github.sylvainloiseau.lameta2rico.Lameta2RicoConverter;
import io.github.sylvainloiseau.lameta2rico.rico.UnmappedPolicy;
import fr.cnrs.lacito.ricimporterplugin.ConverterOptions;
import fr.cnrs.lacito.ricimporterplugin.RdfConverter;
import fr.cnrs.lacito.ricimporterplugin.RdfOutput;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * Command line: {@code lameta2rico [-f FORMAT] [-p PREFIX] <project dir> <output file>}.
 * Exit codes: 0 success, 1 conversion error, 2 usage error.
 */
@Command(name = "lameta2rico", mixinStandardHelpOptions = true, versionProvider = Lameta2RicoCli.Version.class,
        description = "Converts a SayMore/Lameta project into a RiC-O RDF graph.",
        footer = {"", "The output format is taken from --format, else from the output file extension "
                + "(.rdf/.xml/.owl, .ttl, .nt, .nq, .trig, .trix, .n3, .jsonld, .rj, .brf), else RDF/XML."})
public final class Lameta2RicoCli implements Callable<Integer> {

    static final int EXIT_CONVERSION_ERROR = 1;

    @Spec
    CommandLine.Model.CommandSpec spec;

    @Parameters(index = "0", paramLabel = "PROJECT_DIR", description = "Root directory of the Lameta project.")
    Path projectDir;

    @Parameters(index = "1", paramLabel = "OUTPUT_FILE", description = "File to write (replaced if it exists).")
    Path output;

    @Option(names = {"-f", "--format"}, paramLabel = "FORMAT",
            description = "rdfxml, turtle, ntriples, nquads, trig, trix, n3, jsonld, rdfjson, binary "
                    + "(or an RDF4J format name or MIME type).")
    String format;

    @Option(names = {"-p", "--prefix"}, paramLabel = "URI",
            description = "Corpus URI prefix for minted IRIs (default: urn:lameta2rico:<project dir name>).")
    String prefix;

    @Option(names = "--include-contact-info", description = "Emit people's howToContact field (personal data).")
    boolean includeContactInfo;

    @Option(names = "--unmapped", paramLabel = "POLICY", defaultValue = "description",
            description = "Fields without RiC-O mapping: description (default) or drop.")
    String unmapped;

    @Option(names = "--defined-folder", paramLabel = "IRI",
            description = "The premis:StorageLocation that already stands for the project directory. "
                    + "By default a new one is described.")
    String definedFolderIri;

    @Override
    public Integer call() {
        PrintWriter err = spec.commandLine().getErr();
        UnmappedPolicy.parse(unmapped); // fail early on a bad value
        String base = prefix;
        if (base == null || base.isBlank()) {
            Path name = projectDir.toAbsolutePath().normalize().getFileName();
            base = "urn:lameta2rico:" + (name == null ? "project" : name);
            err.println("Warning: no --prefix given; using " + base + ". Pass an HTTP prefix for publishable data.");
        }
        ConverterOptions.Builder options = ConverterOptions.builder(base)
                .set(Lameta2RicoConverter.OPTION_INCLUDE_CONTACT_INFO, includeContactInfo)
                .set(Lameta2RicoConverter.OPTION_UNMAPPED, unmapped);
        if (definedFolderIri != null) {
            options.set(Lameta2RicoConverter.OPTION_DEFINED_FOLDER_IRI, definedFolderIri);
        }
        RDFFormat rdfFormat = RdfOutput.resolveFormat(format, output, RDFFormat.RDFXML);
        RdfConverter converter = new Lameta2RicoConverter(projectDir, options.build());
        long count = RdfOutput.write(converter, output, rdfFormat);
        err.println("Wrote " + count + " statements to " + output + " (" + rdfFormat.getName() + ")");
        return 0;
    }

    /** Runs the command and returns its exit code (for tests and embedding). */
    public static int run(PrintWriter out, PrintWriter err, String... args) {
        CommandLine cl = new CommandLine(new Lameta2RicoCli());
        cl.setOut(out);
        cl.setErr(err);
        cl.setExecutionExceptionHandler((ex, commandLine, parseResult) -> {
            commandLine.getErr().println("Error: " + (ex.getMessage() == null ? ex.toString() : ex.getMessage()));
            return EXIT_CONVERSION_ERROR;
        });
        return cl.execute(args);
    }

    /** The version of the jar's manifest ({@code Implementation-Version}), "dev" when run from classes. */
    static final class Version implements CommandLine.IVersionProvider {
        @Override
        public String[] getVersion() {
            String v = Lameta2RicoCli.class.getPackage().getImplementationVersion();
            return new String[] {"lameta2rico " + (v == null ? "dev" : v)};
        }
    }

    public static void main(String[] args) {
        int code = run(new PrintWriter(System.out, true), new PrintWriter(System.err, true), args);
        System.exit(code);
    }
}
