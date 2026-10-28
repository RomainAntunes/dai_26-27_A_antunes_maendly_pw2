package ch.heigvd;

import ch.heigvd.commands.Client;
import ch.heigvd.commands.Server;
import picocli.CommandLine;

@CommandLine.Command(
        name = "dai-pw2",
        description = "Connect 4 in the terminal.",
        version = "1.0",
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

    @Override
    public void run() {
        throw new CommandLine.ParameterException(spec.commandLine(), "Missing required subcommand");
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new Main()).execute(args);
        System.exit(exitCode);
    }
}
