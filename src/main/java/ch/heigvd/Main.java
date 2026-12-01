package ch.heigvd;

import ch.heigvd.commands.Client;
import ch.heigvd.commands.Server;
import picocli.CommandLine;

/**
 * Entry point of the application: reads the command line and runs the server or the client.
 */
@CommandLine.Command(
        name = "dai-pw2",
        description = "Connect 4 in the terminal.",
        versionProvider = Main.VersionProvider.class,
        showDefaultValues = true,
        subcommands = {
                Server.class,
                Client.class
        },
        scope = CommandLine.ScopeType.INHERIT,
        mixinStandardHelpOptions = true
)
public class Main implements Runnable {

    @CommandLine.Spec
    private CommandLine.Model.CommandSpec spec;

    /**
     * Runs when no command is given: picocli shows an error and the usage.
     */
    @Override
    public void run() {
        throw new CommandLine.ParameterException(spec.commandLine(), "Missing required subcommand");
    }

    /**
     * Reads the version from the jar manifest, so it always matches pom.xml.
     */
    // https://picocli.info/#_dynamic_version_information
    static class VersionProvider implements CommandLine.IVersionProvider {

        /**
         * Reads the version of the jar.
         *
         * @return the name and the version, or "dev" when the application does not run from the jar
         */
        @Override
        public String[] getVersion() {
            String version = Main.class.getPackage().getImplementationVersion();

            if (version == null) {
                version = "dev";
            }
            return new String[]{"dai-pw2 " + version};
        }
    }

    /**
     * Starts the application and exits with the code of the command.
     *
     * @param args the command and its options, for example server --port 5555
     */
    public static void main(String[] args) {
        int exitCode = new CommandLine(new Main()).execute(args);
        System.exit(exitCode);
    }
}
