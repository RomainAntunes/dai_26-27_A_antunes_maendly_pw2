package ch.heigvd.commands;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class ClientTest {

    private static final String EMPTY_BOARD = "......./......./......./......./......./.......";

    private final ExecutorService threads = Executors.newCachedThreadPool();
    private final Keyboard keyboard = new Keyboard();
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private final PrintStream console = new PrintStream(output, true, StandardCharsets.UTF_8);
    private ServerSocket server;

    @BeforeEach
    void openServer() throws IOException {
        server = new ServerSocket(0);
    }

    @AfterEach
    void cleanUp() throws IOException {
        server.close();
        threads.shutdownNow();
    }

    @Test
    void fullGame() throws Exception {
        Future<?> fakeServer = serve(connection -> {
            assertEquals("JOIN alice", connection.read());
            connection.send("WAIT");
            connection.send("START RED");
            connection.send("BOARD " + EMPTY_BOARD);
            connection.send("YOUR_TURN");
            assertEquals("PLAY 4", connection.read());
            connection.send("BOARD ......./......./......./......./......./...R...");
            connection.send("WIN");
        });
        keyboard.type("alice");

        Future<Integer> client = runClient();
        waitForOutput("Your turn");
        keyboard.type("play 4");

        assertEquals(0, client.get(5, TimeUnit.SECONDS));
        fakeServer.get(5, TimeUnit.SECONDS);
        assertTrue(text().contains("Enter your name:"));
        assertTrue(text().contains("Waiting for an opponent..."));
        assertTrue(text().contains("Game started, you are X (RED), your opponent is O (YELLOW). You play first."));
        assertTrue(text().contains("| . . . X . . . |"));
        assertTrue(text().contains("You won! 4 in a row."));
    }

    @Test
    void noBoardShowsTheRawBoardLine() throws Exception {
        Future<?> fakeServer = serve(connection -> {
            assertEquals("JOIN alice", connection.read());
            connection.send("START RED");
            connection.send("BOARD " + EMPTY_BOARD);
            connection.send("YOUR_TURN");
            assertEquals("PLAY 4", connection.read());
            connection.send("BOARD ......./......./......./......./......./...R...");
            connection.send("WIN");
        });
        keyboard.type("alice");

        Future<Integer> client = runClient(true);
        waitForOutput("Your turn");
        keyboard.type("play 4");

        assertEquals(0, client.get(5, TimeUnit.SECONDS));
        fakeServer.get(5, TimeUnit.SECONDS);
        assertTrue(text().contains("BOARD ......./......./......./......./......./...R..."));
        assertFalse(text().contains("+---------------+"));
    }

    @Test
    void quitSendsQuit() throws Exception {
        Future<?> fakeServer = serve(connection -> {
            assertEquals("JOIN alice", connection.read());
            assertEquals("QUIT", connection.read());
            assertNull(connection.read());
        });
        keyboard.type("alice");
        keyboard.type("quit");

        assertEquals(0, runClient().get(5, TimeUnit.SECONDS));
        fakeServer.get(5, TimeUnit.SECONDS);
        assertTrue(text().contains("Bye."));
    }

    @Test
    void endOfKeyboardInputQuits() throws Exception {
        Future<?> fakeServer = serve(connection -> {
            assertEquals("JOIN alice", connection.read());
            assertEquals("QUIT", connection.read());
        });
        keyboard.type("alice");
        keyboard.close();

        assertEquals(0, runClient().get(5, TimeUnit.SECONDS));
        fakeServer.get(5, TimeUnit.SECONDS);
    }

    @Test
    void serverClosingDuringTheGameIsReported() throws Exception {
        serve(connection -> {
            assertEquals("JOIN alice", connection.read());
            connection.send("WAIT");
        });
        keyboard.type("alice");

        assertEquals(1, runClient().get(5, TimeUnit.SECONDS));
        assertTrue(text().contains("Lost the connection to the server."));
    }

    @Test
    void unreachableServerIsReported() throws Exception {
        int port = server.getLocalPort();
        server.close();

        assertEquals(1, runClient().get(5, TimeUnit.SECONDS));
        assertTrue(text().contains("Cannot reach the server at localhost:" + port + ". Is it running?"));
    }

    private Future<Integer> runClient() {
        return runClient(false);
    }

    private Future<Integer> runClient(boolean rawBoard) {
        Client client = new Client("localhost", server.getLocalPort(), rawBoard, keyboard, console);
        return threads.submit(client::call);
    }

    // Accepts one client, runs the script, then closes the connection
    private Future<?> serve(Script script) {
        return threads.submit(() -> {
            try (Socket socket = server.accept()) {
                script.run(new Connection(socket));
            }
            return null;
        });
    }

    private void waitForOutput(String expected) throws InterruptedException {
        for (int i = 0; i < 500; i++) {
            if (text().contains(expected)) {
                return;
            }
            Thread.sleep(10);
        }
        fail("The client never printed \"" + expected + "\". Output:\n" + text());
    }

    private String text() {
        return output.toString(StandardCharsets.UTF_8);
    }

    private interface Script {
        void run(Connection connection) throws IOException;
    }

    private static final class Connection {

        private final BufferedReader in;
        private final BufferedWriter out;

        Connection(Socket socket) throws IOException {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        }

        String read() throws IOException {
            return in.readLine();
        }

        void send(String line) throws IOException {
            out.write(line + "\n");
            out.flush();
        }
    }

    /**
     * A keyboard the test types on. Reading blocks until a line is typed, like a real user.
     */
    private static final class Keyboard extends InputStream {

        private static final byte[] END = new byte[0];

        private final BlockingQueue<byte[]> lines = new LinkedBlockingQueue<>();
        private byte[] current = new byte[0];
        private int position = 0;

        void type(String line) {
            lines.add((line + "\n").getBytes(StandardCharsets.UTF_8));
        }

        // Like Ctrl+D in a terminal
        @Override
        public void close() {
            lines.add(END);
        }

        @Override
        public int read() {
            byte[] one = new byte[1];
            return read(one, 0, 1) == -1 ? -1 : one[0] & 0xff;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) {
            if (position == current.length) {
                try {
                    current = lines.take();
                } catch (InterruptedException e) {
                    return -1;
                }
                position = 0;
                if (current == END) {
                    lines.add(END);
                    return -1;
                }
            }
            int count = Math.min(length, current.length - position);
            System.arraycopy(current, position, buffer, offset, count);
            position += count;
            return count;
        }
    }
}
