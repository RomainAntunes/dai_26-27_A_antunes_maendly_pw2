package ch.heigvd.game;

import ch.heigvd.protocol.Color;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest {

    private static final String EMPTY_STATE = "......./......./......./......./......./.......";

    private Session red;
    private Session yellow;
    private Game game;

    @BeforeEach
    void startGame() {
        red = joined("alice");
        yellow = joined("bob");
        game = new Game(red, yellow);
        game.start();
    }

    private static Session joined(String name) {
        Session session = new Session();
        session.handle("JOIN " + name);
        return session;
    }

    // Lines sent to one player, in order
    private static List<String> linesFor(Session player, List<Message> messages) {
        return messages.stream().filter(m -> m.to() == player).map(Message::line).toList();
    }

    @Test
    void startTellsColorsAndRedPlaysFirst() {
        Session first = joined("carol");
        Session second = joined("dave");
        List<Message> messages = new Game(first, second).start();

        assertEquals(List.of("START RED", "BOARD " + EMPTY_STATE, "YOUR_TURN"), linesFor(first, messages));
        assertEquals(List.of("START YELLOW", "BOARD " + EMPTY_STATE), linesFor(second, messages));
        assertEquals(SessionState.IN_GAME, first.getState());
        assertEquals(Color.YELLOW, second.getColor());
    }

    @Test
    void validMoveSendsBoardToBothAndPassesTheTurn() {
        List<Message> messages = red.handle("PLAY 4");
        String board = "BOARD ......./......./......./......./......./...R...";

        assertEquals(List.of(board), linesFor(red, messages));
        assertEquals(List.of(board, "YOUR_TURN"), linesFor(yellow, messages));
        assertEquals(Color.YELLOW, game.getCurrent());
    }

    @Test
    void yellowCannotPlayFirst() {
        assertEquals(List.of("ERROR NOT_YOUR_TURN"), linesFor(yellow, yellow.handle("PLAY 1")));
        assertEquals(Color.RED, game.getCurrent());
    }

    @Test
    void playerCannotPlayTwiceInARow() {
        red.handle("PLAY 1");

        assertEquals(List.of("ERROR NOT_YOUR_TURN"), linesFor(red, red.handle("PLAY 2")));
        assertEquals(1, yellow.handle("PLAY 2").stream().filter(m -> m.line().equals("YOUR_TURN")).count());
    }

    @Test
    void invalidColumnKeepsTheTurn() {
        for (String line : List.of("PLAY 0", "PLAY 8", "PLAY abc", "PLAY", "PLAY  4")) {
            List<Message> messages = red.handle(line);
            assertEquals(List.of("ERROR INVALID_COLUMN"), linesFor(red, messages), line);
            assertTrue(linesFor(yellow, messages).isEmpty(), line);
        }

        assertEquals(Color.RED, game.getCurrent());
        assertEquals("YOUR_TURN", linesFor(yellow, red.handle("PLAY 4")).getLast());
    }

    @Test
    void fullColumnKeepsTheTurn() {
        for (int i = 0; i < 3; i++) {
            red.handle("PLAY 1");
            yellow.handle("PLAY 1");
        }

        assertEquals(List.of("ERROR COLUMN_FULL"), linesFor(red, red.handle("PLAY 1")));
        assertEquals(Color.RED, game.getCurrent());
    }

    @Test
    void winEndsTheGame() {
        for (int i = 0; i < 3; i++) {
            red.handle("PLAY 1");
            yellow.handle("PLAY 2");
        }
        List<Message> messages = red.handle("PLAY 1");

        assertEquals("WIN", linesFor(red, messages).getLast());
        assertEquals("LOSE", linesFor(yellow, messages).getLast());
        assertTrue(game.isFinished());
        assertEquals(SessionState.ENDED, red.getState());
        assertEquals(List.of("ERROR NOT_IN_GAME"), linesFor(yellow, yellow.handle("PLAY 3")));
    }

    @Test
    void quitWarnsTheOpponent() {
        List<Message> messages = yellow.handle("QUIT");

        assertEquals(List.of("OPPONENT_LEFT"), linesFor(red, messages));
        assertTrue(linesFor(yellow, messages).isEmpty());
        assertEquals(List.of("ERROR NOT_IN_GAME"), linesFor(red, red.handle("PLAY 1")));
    }

    @Test
    void unknownMessageDuringGame() {
        assertEquals(List.of("ERROR UNKNOWN_COMMAND"), linesFor(red, red.handle("DROP 1")));
        assertEquals(Color.RED, game.getCurrent());
    }

    @Test
    void joinDuringGame() {
        assertEquals(List.of("ERROR ALREADY_JOINED"), linesFor(red, red.handle("JOIN eve")));
    }

    @Test
    void gamesRunIndependently() {
        Session otherRed = joined("carol");
        Session otherYellow = joined("dave");
        Game other = new Game(otherRed, otherYellow);
        other.start();

        red.handle("PLAY 1");

        assertEquals(Color.YELLOW, game.getCurrent());
        assertEquals(Color.RED, other.getCurrent());
        List<Message> messages = otherRed.handle("PLAY 1");
        assertEquals("BOARD ......./......./......./......./......./R......", linesFor(otherYellow, messages).getFirst());
        assertTrue(linesFor(red, messages).isEmpty());
        assertTrue(linesFor(yellow, messages).isEmpty());
    }

    // Runs all the tasks in their own thread, released at the same time
    private static <T> List<T> atTheSameTime(List<Callable<T>> tasks) throws Exception {
        CountDownLatch go = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (Callable<T> task : tasks) {
                futures.add(executor.submit(() -> {
                    go.await();
                    return task.call();
                }));
            }
            go.countDown();
        }
        List<T> results = new ArrayList<>();
        for (Future<T> future : futures) {
            results.add(future.get());
        }
        return results;
    }

    @Test
    void onlyOneOfManyMovesAtTheSameTimeIsPlayed() throws Exception {
        List<Callable<List<Message>>> moves = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            moves.add(() -> red.handle("PLAY 1"));
        }

        long played = atTheSameTime(moves).stream()
                .filter(messages -> linesFor(yellow, messages).contains("YOUR_TURN"))
                .count();

        assertEquals(1, played);
        assertEquals(Color.YELLOW, game.getCurrent());
        assertEquals("BOARD ......./......./......./......./......./RY.....",
                linesFor(red, yellow.handle("PLAY 2")).getFirst());
    }

    @Test
    void bothPlayersPlayingAtTheSameTimeKeepTheBoardValid() throws Exception {
        List<Callable<List<Message>>> moves = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            int column = i % 7 + 1;
            moves.add(() -> red.handle("PLAY " + column));
            moves.add(() -> yellow.handle("PLAY " + column));
        }
        List<String> boards = atTheSameTime(moves).stream()
                .flatMap(messages -> linesFor(red, messages).stream())
                .filter(line -> line.startsWith("BOARD "))
                .map(line -> line.substring("BOARD ".length()))
                .toList();

        // Every board sent shows that the players took turns: as many red tokens as yellow
        // ones, or one more, and each move added exactly one token
        for (String board : boards) {
            long reds = board.chars().filter(c -> c == 'R').count();
            long yellows = board.chars().filter(c -> c == 'Y').count();
            assertTrue(reds == yellows || reds == yellows + 1, board);
        }
        assertEquals(boards.size(), boards.stream().distinct().count());
    }

    @Test
    void moveAndQuitAtTheSameTimeEndTheGameForBoth() throws Exception {
        atTheSameTime(List.<Callable<List<Message>>>of(
                () -> red.handle("PLAY 1"),
                () -> yellow.handle("QUIT")));

        assertTrue(game.isFinished());
        assertEquals(SessionState.ENDED, red.getState());
        assertEquals(SessionState.ENDED, yellow.getState());
    }
}
