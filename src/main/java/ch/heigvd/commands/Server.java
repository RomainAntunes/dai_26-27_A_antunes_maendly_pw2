package ch.heigvd.commands;

import ch.heigvd.game.Message;
import ch.heigvd.game.Session;
import ch.heigvd.game.SessionState;
import ch.heigvd.protocol.ClientCommand;
import ch.heigvd.protocol.Protocol;
import picocli.CommandLine;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@CommandLine.Command(name = "server", description = "Start the server.")
public class Server implements Callable<Integer> {

    // The connected players, shared by all the client threads: a ConcurrentHashMap
    // is safe when several threads add, read and remove players at the same time
    private static final Map<Session, ClientHandler> CLIENTS = new ConcurrentHashMap<>();

    @CommandLine.Option(names = {"-p", "--port"}, description = "Port to listen on.")
    private int port = Protocol.DEFAULT_PORT;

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
                // submit() returns at once: the main thread goes back to accept()
                executor.submit(new ClientHandler(clientSocket));
            }
        } catch (IOException e) {
            System.out.println("[Server] Cannot listen on port " + port + ": " + e.getMessage());
            return 1;
        }
        return 0;
    }

    static class ClientHandler implements Runnable {
        private final Socket socket;
        private final Session session = new Session();
        private BufferedWriter out;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            // The socket comes from the constructor: declaring it in the try closes it at the end
            try (Socket socket = this.socket;
                 BufferedReader in = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), Protocol.ENCODING));
                 BufferedWriter out = new BufferedWriter(
                         new OutputStreamWriter(socket.getOutputStream(), Protocol.ENCODING))) {
                System.out.println(
                        "[Server] Client connected from "
                                + socket.getInetAddress().getHostAddress()
                                + ":"
                                + socket.getPort());
                this.out = out;
                CLIENTS.put(session, this);

                // readLine() returns null when the client closes the connection
                String line;
                while ((line = in.readLine()) != null) {
                    send(session.handle(line));

                    // QUIT or end of the game: the server closes the connection
                    if (session.getState() == SessionState.ENDED) {
                        break;
                    }
                }

                System.out.println("[Server] Client disconnected");
            } catch (IOException e) {
                if (socket.isClosed()) {
                    // Closed by the opponent's thread, at the end of the game
                    System.out.println("[Server] Game over, connection closed");
                } else {
                    System.out.println("[Server] Error with this client: " + e.getMessage());
                }
            } finally {
                CLIENTS.remove(session);
                // The client left without QUIT: end its session and warn the opponent
                if (session.getState() != SessionState.ENDED) {
                    send(session.handle(ClientCommand.QUIT.name()));
                }
            }
        }

        // Sends each message to its player: this client or its opponent
        private void send(List<Message> messages) {
            for (Message message : messages) {
                ClientHandler client = CLIENTS.get(message.to());
                if (client != null) {
                    client.write(message.line());
                }
            }
            // The game is over for the opponent too: close its connection.
            // This client closes its own connection when it leaves the loop.
            for (Message message : messages) {
                ClientHandler client = CLIENTS.get(message.to());
                if (client != null && client != this && message.to().getState() == SessionState.ENDED) {
                    client.close();
                }
            }
        }

        private void write(String line) {
            try {
                // readLine() removes the end of line on the other side
                out.write(line + Protocol.END_OF_LINE);
                out.flush();
            } catch (IOException e) {
                close();
            }
        }

        // Closing the socket makes readLine() fail in the thread of this client, which then stops
        private void close() {
            try {
                socket.close();
            } catch (IOException e) {
                System.out.println("[Server] Cannot close the connection: " + e.getMessage());
            }
        }
    }
}