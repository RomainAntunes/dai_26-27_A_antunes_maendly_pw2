package ch.heigvd.commands;

import ch.heigvd.client.ClientState;
import ch.heigvd.client.Reply;
import ch.heigvd.protocol.Protocol;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import picocli.CommandLine;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.Writer;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.concurrent.Callable;

/**
 * The player's terminal. The main thread reads the server and prints what it says, while a second
 * thread reads the keyboard, so the player can type help or quit while waiting for the opponent.
 */
@CommandLine.Command(name = "client", description = "Start the client.")
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PACKAGE)
public class Client implements Callable<Integer> {

    @CommandLine.Option(names = {"-H", "--host"}, description = "Host of the server.")
    private String host = Protocol.DEFAULT_HOST;

    @CommandLine.Option(names = {"-p", "--port"}, description = "Port of the server.")
    private int port = Protocol.DEFAULT_PORT;

    @CommandLine.Option(names = "--no-board", description = "Show the raw BOARD line instead of the ASCII board.")
    private boolean rawBoard = false;

    private InputStream keyboard = System.in;

    private PrintStream console = System.out;

    /**
     * Connects to the server, then shows what the server sends until the connection closes.
     *
     * @return 0 when the game ended normally, 1 if the server cannot be reached or the connection is lost
     */
    @Override
    public Integer call() {
        ClientState state = new ClientState(rawBoard);
        Socket socket = connect();
        if (socket == null) {
            return 1;
        }

        try (socket;
             BufferedReader fromServer = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), Protocol.ENCODING));
             Writer toServer = new BufferedWriter(
                     new OutputStreamWriter(socket.getOutputStream(), Protocol.ENCODING))) {
            console.println("Connected to " + host + ":" + port + ". Type help to see the commands.");
            console.println("Enter your name:");
            Thread.ofPlatform().daemon().name("keyboard").start(() -> readKeyboard(socket, toServer, state));

            String line;
            while ((line = fromServer.readLine()) != null) {
                console.println(state.onServerLine(line));
            }
        } catch (IOException e) {
            // The connection broke: reported below if the game was not over
        }

        // The server closes the connection at the end of the game, any other close is a lost connection
        if (!state.isEnded()) {
            console.println("Lost the connection to the server.");
            return 1;
        }
        return 0;
    }

    // Returns null, after telling the user why, if the server cannot be reached
    private Socket connect() {
        try {
            return new Socket(host, port);
        } catch (UnknownHostException e) {
            console.println("Unknown host \"" + host + "\", check the --host option.");
        } catch (IOException e) {
            console.println("Cannot reach the server at " + host + ":" + port + ". Is it running?");
        }
        return null;
    }

    // Runs in its own thread: reads the commands of the user and sends them to the server
    private void readKeyboard(Socket socket, Writer toServer, ClientState state) {
        BufferedReader reader = new BufferedReader(new InputStreamReader(keyboard, Protocol.ENCODING));
        String input;

        try {
            while (!state.isEnded() && (input = reader.readLine()) != null) {
                handle(state.onUserInput(input), toServer);
            }
            // End of input (Ctrl+D) leaves the game like quit
            if (!state.isEnded()) {
                handle(state.quit(), toServer);
            }
            // Tells the server we are done. It closes the connection, which ends the main loop.
            socket.shutdownOutput();
        } catch (IOException e) {
            // The connection is already closed, the main thread reports it
        }
    }

    // Shows the text for the user and sends the line for the server, when there is one
    private void handle(Reply reply, Writer toServer) throws IOException {
        if (reply.toUser() != null) {
            console.println(reply.toUser());
        }
        if (reply.toServer() != null) {
            toServer.write(reply.toServer() + Protocol.END_OF_LINE);
            toServer.flush();
        }
    }
}
