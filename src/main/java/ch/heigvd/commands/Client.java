package ch.heigvd.commands;

import ch.heigvd.protocol.Protocol;
import picocli.CommandLine;

import java.util.concurrent.Callable;

@CommandLine.Command(name = "client", description = "Start the client.")
public class Client implements Callable<Integer> {

    @CommandLine.Option(names = {"-H", "--host"}, description = "Host of the server.")
    private String host = Protocol.DEFAULT_HOST;

    @CommandLine.Option(names = {"-p", "--port"}, description = "Port of the server.")
    private int port = Protocol.DEFAULT_PORT;

    @Override
    public Integer call() {
        System.out.println("Client connecting to " + host + ":" + port + ".");
        return 0;
    }
}
