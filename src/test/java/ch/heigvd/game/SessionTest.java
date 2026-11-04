package ch.heigvd.game;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SessionTest {

    // Sends a line and returns the only answer, checking it goes back to the sender
    private static String answer(Session session, String line) {
        List<Message> messages = session.handle(line);
        assertEquals(1, messages.size());
        assertEquals(session, messages.getFirst().to());
        return messages.getFirst().line();
    }

    @Test
    void validJoinWaits() {
        Session session = new Session();

        assertEquals("WAIT", answer(session, "JOIN alice"));
        assertEquals("alice", session.getName());
        assertEquals(SessionState.WAITING, session.getState());
    }

    @Test
    void unknownMessage() {
        Session session = new Session();

        assertEquals("ERROR UNKNOWN_COMMAND", answer(session, "HELLO"));
        assertEquals("ERROR UNKNOWN_COMMAND", answer(session, ""));
    }

    @Test
    void commandsAreCaseSensitive() {
        Session session = new Session();

        assertEquals("ERROR UNKNOWN_COMMAND", answer(session, "join alice"));
        assertEquals(SessionState.NEW, session.getState());
    }

    @Test
    void playBeforeJoin() {
        assertEquals("ERROR NOT_IN_GAME", answer(new Session(), "PLAY 1"));
    }

    @Test
    void playWhileWaiting() {
        Session session = new Session();
        session.handle("JOIN alice");

        assertEquals("ERROR NOT_IN_GAME", answer(session, "PLAY 1"));
    }

    @Test
    void joinTwice() {
        Session session = new Session();
        session.handle("JOIN alice");

        assertEquals("ERROR ALREADY_JOINED", answer(session, "JOIN bob"));
        assertEquals("alice", session.getName());
    }

    @Test
    void invalidNames() {
        Session session = new Session();

        assertEquals("ERROR INVALID_NAME", answer(session, "JOIN"));
        assertEquals("ERROR INVALID_NAME", answer(session, "JOIN "));
        assertEquals("ERROR INVALID_NAME", answer(session, "JOIN alice bob"));
        assertEquals(SessionState.NEW, session.getState());
    }

    @Test
    void quitBeforeGameSendsNothing() {
        Session session = new Session();
        session.handle("JOIN alice");

        assertEquals(List.of(), session.handle("QUIT"));
        assertEquals(SessionState.ENDED, session.getState());
    }
}
