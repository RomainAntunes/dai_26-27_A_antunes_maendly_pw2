package ch.heigvd.commands;

import ch.heigvd.game.Session;
import ch.heigvd.game.Lobby;
import ch.heigvd.protocol.Protocol;
import ch.heigvd.protocol.ErrorCode;
import ch.heigvd.protocol.ServerCommand;
import ch.heigvd.server.ClientHandler;
import picocli.CommandLine;

import java.io.IOException;
import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The server command: accepts the clients and runs each one in its own virtual thread.
 * When the maximum number of players is connected, new clients are refused.
 */
@CommandLine.Command(name = "server", description = "Start the server.")
public class Server implements Callable<Integer> {

    // The connected players, shared by all the client threads: a ConcurrentHashMap
    // is safe when several threads add, read and remove players at the same time
    private final Map<Session, ClientHandler> clients = new ConcurrentHashMap<>();

    // The names in use and the player waiting for an opponent, shared by all the players
    private final Lobby lobby = new Lobby();

    // Number of connected players: an AtomicInteger, because each client thread
    // decreases it when its client leaves
    private final AtomicInteger connected = new AtomicInteger();

    @CommandLine.Option(names = {"-p", "--port"}, description = "Port to listen on.")
    private int port = Protocol.DEFAULT_PORT;

    /**
     * Listens on the port and accepts the clients until the server stops.
     *
     * @return 0 when the server stops, 1 if it cannot listen on the port
     */
    @Override
    public Integer call() {
        // One virtual thread per client: a client waiting for its turn is blocked on readLine(),
        // and a blocked virtual thread frees its carrier thread for the other clients
        try (ServerSocket serverSocket = new ServerSocket(port);
             ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            System.out.println("[Server] Listening on port " + port);

            while (!serverSocket.isClosed()) {
                // accept() blocks until a client connects, then returns a socket for that client
                Socket clientSocket = serverSocket.accept();

                // incrementAndGet() adds the player and reads the new number in one operation
                if (connected.incrementAndGet() > Protocol.MAX_PLAYERS) {
                    connected.decrementAndGet();
                    refuse(clientSocket);
                    continue;
                }

                // submit() returns at once: the main thread goes back to accept()
                executor.submit(new ClientHandler(clientSocket, clients, new Session(lobby), connected));
            }
        } catch (IOException e) {
            System.out.println("[Server] Cannot listen on port " + port + ": " + e.getMessage());
            return 1;
        }
        return 0;
    }

    // Tells the client that the server is full, then closes the connection
    private static void refuse(Socket clientSocket) {
        try (Socket socket = clientSocket;
             BufferedWriter out = new BufferedWriter(
                     new OutputStreamWriter(socket.getOutputStream(), Protocol.ENCODING))) {
            out.write(ServerCommand.ERROR + " " + ErrorCode.SERVER_FULL + Protocol.END_OF_LINE);
            out.flush();
            System.out.println("[Server] Server full, connection refused");
        } catch (IOException e) {
            System.out.println("[Server] Cannot refuse the client: " + e.getMessage());
        }
    }
}
