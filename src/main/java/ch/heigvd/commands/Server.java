package ch.heigvd.commands;

import ch.heigvd.protocol.Protocol;
import picocli.CommandLine;

import java.util.concurrent.Callable;

@CommandLine.Command(name = "server", description = "Start the server.")
public class Server implements Callable<Integer> {

    @CommandLine.Option(names = {"-p", "--port"}, description = "Port to listen on.")
    private int port = Protocol.DEFAULT_PORT;

    @Override
    public Integer call() {
        System.out.println("Server starting on port " + port + ".");
        return 0;
    }
}
