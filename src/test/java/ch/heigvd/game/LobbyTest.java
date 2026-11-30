package ch.heigvd.game;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LobbyTest {

    private final Lobby lobby = new Lobby();

    // A player of the lobby who sent a valid JOIN
    private Session joined(String name) {
        Session session = new Session(lobby);
        assertEquals("WAIT", session.handle("JOIN " + name).getFirst().line());
        return session;
    }

    // Lines sent to one player, in order
    private static List<String> linesFor(Session player, List<Message> messages) {
        return messages.stream().filter(m -> m.to() == player).map(Message::line).toList();
    }

    @Test
    void aNameCanOnlyBeReservedOnce() {
        Session alice = new Session(lobby);
        Session other = new Session(lobby);

        assertTrue(lobby.reserveName("alice", alice));
        assertFalse(lobby.reserveName("alice", other));
    }

    @Test
    void nameAlreadyTaken() {
        joined("alice");
        Session other = new Session(lobby);

        assertEquals("ERROR INVALID_NAME", other.handle("JOIN alice").getFirst().line());
        assertEquals(SessionState.NEW, other.getState());
    }

    @Test
    void nameIsFreeAgainWhenThePlayerLeaves() {
        Session alice = joined("alice");
        alice.handle("QUIT");

        joined("alice");
    }

    @Test
    void firstPlayerWaits() {
        Session alice = joined("alice");

        assertEquals(List.of(), alice.findOpponent());
        assertEquals(SessionState.WAITING, alice.getState());
    }

    @Test
    void secondPlayerStartsAGame() {
        Session alice = joined("alice");
        alice.findOpponent();
        Session bob = joined("bob");

        List<Message> messages = bob.findOpponent();

        assertEquals(SessionState.IN_GAME, alice.getState());
        assertEquals(SessionState.IN_GAME, bob.getState());
        // The player who waited plays first
        assertEquals("START RED", linesFor(alice, messages).getFirst());
        assertEquals("YOUR_TURN", linesFor(alice, messages).getLast());
        assertEquals("START YELLOW", linesFor(bob, messages).getFirst());
    }

    @Test
    void thirdPlayerWaitsForTheNextOne() {
        joined("alice").findOpponent();
        joined("bob").findOpponent();
        Session carol = joined("carol");

        assertEquals(List.of(), carol.findOpponent());
        assertEquals(SessionState.WAITING, carol.getState());
    }

    @Test
    void playerWhoQuitsWhileWaitingIsNotPaired() {
        Session alice = joined("alice");
        alice.findOpponent();
        alice.handle("QUIT");
        Session bob = joined("bob");

        assertEquals(List.of(), bob.findOpponent());
        assertEquals(SessionState.WAITING, bob.getState());
    }

    @Test
    void pairingIsSafeWithManyPlayersAtTheSameTime() throws Exception {
        int players = 1000;
        List<Future<Session>> opponents = new ArrayList<>();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < players; i++) {
                Session player = new Session(lobby);
                opponents.add(executor.submit(() -> lobby.pair(player)));
            }
        }

        // Every player is paired exactly once: half of them get an opponent
        int games = 0;
        for (Future<Session> opponent : opponents) {
            if (opponent.get() != null) {
                games++;
            }
        }
        assertEquals(players / 2, games);
        assertNull(lobby.pair(new Session(lobby)));
    }

    @Test
    void pairingReturnsTheWaitingPlayer() {
        Session alice = new Session(lobby);
        Session bob = new Session(lobby);

        assertNull(lobby.pair(alice));
        assertSame(alice, lobby.pair(bob));
    }

    @Test
    void waitingPlayerWhoQuitsWhilePairedIsNeverLeftInAGame() throws Exception {
        for (int i = 0; i < 500; i++) {
            Lobby lobby = new Lobby();
            Session alice = new Session(lobby);
            alice.handle("JOIN alice");
            alice.findOpponent();
            Session bob = new Session(lobby);
            bob.handle("JOIN bob");

            CountDownLatch go = new CountDownLatch(1);
            try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
                executor.submit(() -> {
                    go.await();
                    return alice.handle("QUIT");
                });
                executor.submit(() -> {
                    go.await();
                    return bob.findOpponent();
                });
                go.countDown();
            }

            // Either alice left first and bob waits, or the game started and alice left it:
            // bob is never in a game with a player who is gone
            assertEquals(SessionState.ENDED, alice.getState());
            assertFalse(bob.getState() == SessionState.IN_GAME, "round " + i);
        }
    }
}
