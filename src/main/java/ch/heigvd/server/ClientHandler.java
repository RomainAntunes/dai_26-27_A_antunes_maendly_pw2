package ch.heigvd.server;

import ch.heigvd.game.Message;
import ch.heigvd.game.Session;
import ch.heigvd.game.SessionState;
import lombok.RequiredArgsConstructor;
import ch.heigvd.protocol.ClientCommand;
import ch.heigvd.protocol.Protocol;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Handles one client, in its own thread: reads the lines it sends, gives them to its session
 * and sends each answer to its player.
 */
@RequiredArgsConstructor
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final Map<Session, ClientHandler> clients;
    private final Session session;
    private final AtomicInteger connected;

    // The opponent's thread also writes to it
    private volatile BufferedWriter out;

    /**
     * Reads the lines of the client until it quits, its game ends or the connection closes.
     */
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
            clients.put(session, this);

            // readLine() returns null when the client closes the connection
            String line;

            while ((line = in.readLine()) != null) {
                SessionState before = session.getState();
                send(session.handle(line));

                // Valid JOIN: WAIT is sent, now look for an opponent
                if (before == SessionState.NEW && session.getState() == SessionState.WAITING) {
                    send(session.findOpponent());
                }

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
            connected.decrementAndGet();
            clients.remove(session);
            // The client left without QUIT: end its session and warn the opponent
            if (session.getState() != SessionState.ENDED) {
                send(session.handle(ClientCommand.QUIT.name()));
            }
        }
    }

    // Sends each message to its player: this client or its opponent
    private void send(List<Message> messages) {
        for (Message message : messages) {
            ClientHandler client = clients.get(message.to());
            if (client != null) {
                client.write(message.line());
            }
        }
        // The game is over for the opponent too: close its connection.
        // This client closes its own connection when it leaves the loop.
        for (Message message : messages) {
            ClientHandler client = clients.get(message.to());
            if (client != null && client != this && message.to().getState() == SessionState.ENDED) {
                client.close();
            }
        }
    }

    // Called by this thread and by the opponent's thread. Each call to a BufferedWriter
    // method is atomic, so the whole line is written in one call: two lines never mix.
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