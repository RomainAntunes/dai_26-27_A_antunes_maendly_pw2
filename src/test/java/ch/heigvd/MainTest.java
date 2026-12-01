package ch.heigvd;

import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class MainTest {

    private int run(String... args) {
        CommandLine cli = new CommandLine(new Main());
        cli.setOut(new PrintWriter(new StringWriter()));
        cli.setErr(new PrintWriter(new StringWriter()));
        return cli.execute(args);
    }

    @Test
    void serverHelpSucceeds() {
        assertEquals(0, run("server", "--help"));
    }

    @Test
    void clientHelpSucceeds() {
        assertEquals(0, run("client", "--help"));
    }

    @Test
    void clientNoBoardHelpSucceeds() {
        assertEquals(0, run("client", "--no-board", "--help"));
    }

    @Test
    void versionSucceeds() {
        assertEquals(0, run("--version"));
    }

    @Test
    void missingSubcommandFails() {
        assertNotEquals(0, run());
    }
}
