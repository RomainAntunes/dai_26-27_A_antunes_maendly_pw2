package ch.heigvd.client;

import ch.heigvd.protocol.Color;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientStateTest {

    private static final String EMPTY_BOARD = "......./......./......./......./......./.......";

    // A client that joined as alice and got a game with the given color
    private static ClientState inGame(Color color) {
        ClientState state = new ClientState();
        state.onUserInput("alice");
        state.onServerLine("START " + color);
        state.onServerLine("BOARD " + EMPTY_BOARD);
        return state;
    }

    private static ClientState onMyTurn() {
        ClientState state = inGame(Color.RED);
        state.onServerLine("YOUR_TURN");
        return state;
    }

    // Joining

    @Test
    void firstInputIsTheName() {
        ClientState state = new ClientState();

        Reply reply = state.onUserInput("  alice ");

        assertEquals("JOIN alice", reply.toServer());
        assertNull(reply.toUser());
        assertEquals(ClientPhase.WAITING, state.getPhase());
    }

    @Test
    void emptyNameIsAskedAgain() {
        ClientState state = new ClientState();

        Reply reply = state.onUserInput("   ");

        assertNull(reply.toServer());
        assertEquals("Your name can't be empty. Enter your name:", reply.toUser());
        assertEquals(ClientPhase.JOINING, state.getPhase());
    }

    @Test
    void nameWithSpacesIsAskedAgain() {
        ClientState state = new ClientState();

        Reply reply = state.onUserInput("alice smith");

        assertNull(reply.toServer());
        assertEquals("Your name can't contain spaces. Enter your name:", reply.toUser());
        assertEquals(ClientPhase.JOINING, state.getPhase());
    }

    @Test
    void refusedNameIsAskedAgain() {
        ClientState state = new ClientState();
        state.onUserInput("alice");

        assertEquals("The server refused this name. Enter another name:",
                state.onServerLine("ERROR INVALID_NAME"));
        assertEquals(ClientPhase.JOINING, state.getPhase());
        assertEquals("JOIN bob", state.onUserInput("bob").toServer());
    }

    // Server messages

    @Test
    void waitMessage() {
        ClientState state = new ClientState();
        state.onUserInput("alice");

        assertEquals("Waiting for an opponent...", state.onServerLine("WAIT"));
    }

    @Test
    void startAsRed() {
        ClientState state = new ClientState();
        state.onUserInput("alice");

        assertEquals("Game started, you are X (RED), your opponent is O (YELLOW). You play first.", state.onServerLine("START RED"));
        assertEquals(ClientPhase.IN_GAME, state.getPhase());
        assertEquals(Color.RED, state.getColor());
    }

    @Test
    void startAsYellow() {
        ClientState state = new ClientState();
        state.onUserInput("alice");

        assertEquals("Game started, you are O (YELLOW), your opponent is X (RED). RED plays first.", state.onServerLine("START YELLOW"));
        assertEquals(Color.YELLOW, state.getColor());
    }

    @Test
    void boardIsDrawnWithoutTurnLineOnYourTurn() {
        ClientState state = inGame(Color.RED);

        String shown = state.onServerLine("BOARD ......./......./......./......./...Y.../...R...");

        assertEquals("""
                | . . . . . . . |
                | . . . . . . . |
                | . . . . . . . |
                | . . . . . . . |
                | . . . O . . . |
                | . . . X . . . |
                +---------------+
                  1 2 3 4 5 6 7""", shown);
    }

    @Test
    void rawBoardShowsTheLineAsReceived() {
        ClientState state = new ClientState(true);
        state.onUserInput("alice");
        state.onServerLine("START RED");

        assertEquals("BOARD " + EMPTY_BOARD, state.onServerLine("BOARD " + EMPTY_BOARD));
        assertEquals("BOARD ......./......./......./......./......./...R...\n"
                        + "Waiting for your opponent (O) to play...",
                state.onServerLine("BOARD ......./......./......./......./......./...R..."));
    }

    @Test
    void rawBoardStillRejectsAnInvalidBoard() {
        ClientState state = new ClientState(true);
        state.onUserInput("alice");
        state.onServerLine("START RED");

        assertEquals("Unexpected message from the server: BOARD ...", state.onServerLine("BOARD ..."));
    }

    @Test
    void boardSaysWhoIsPlayingOnTheOpponentsTurn() {
        ClientState state = inGame(Color.RED);

        String shown = state.onServerLine("BOARD ......./......./......./......./......./...R...");

        assertTrue(shown.endsWith("  1 2 3 4 5 6 7\nWaiting for your opponent (O) to play..."));
    }

    @Test
    void yellowWaitsForRedAtTheStart() {
        ClientState state = new ClientState();
        state.onUserInput("alice");
        state.onServerLine("START YELLOW");

        String shown = state.onServerLine("BOARD " + EMPTY_BOARD);

        assertTrue(shown.endsWith("\nWaiting for your opponent (X) to play..."));
    }

    @Test
    void noTurnLineWhenTheMoveEndsTheGame() {
        ClientState state = inGame(Color.RED);

        String shown = state.onServerLine("BOARD ......./......./......./......./YYY..../RRRR...");

        assertTrue(shown.endsWith("  1 2 3 4 5 6 7"));
    }

    @Test
    void yourTurn() {
        ClientState state = inGame(Color.RED);

        assertEquals("Your turn (X), type play <column> (1 to 7).", state.onServerLine("YOUR_TURN"));
        assertTrue(state.isMyTurn());
    }

    @Test
    void endOfGameMessages() {
        assertEquals("You won! 4 in a row.", inGame(Color.RED).onServerLine("WIN"));
        assertEquals("You lost, your opponent made 4 in a row.", inGame(Color.RED).onServerLine("LOSE"));
        assertEquals("Draw, the board is full.", inGame(Color.RED).onServerLine("DRAW"));
        assertEquals("Your opponent left the game.", inGame(Color.RED).onServerLine("OPPONENT_LEFT"));
    }

    @Test
    void endOfGameEndsTheClient() {
        ClientState state = inGame(Color.RED);

        state.onServerLine("WIN");

        assertTrue(state.isEnded());
        assertEquals("The game is over.", state.onUserInput("play 3").toUser());
    }

    @Test
    void unexpectedServerMessages() {
        ClientState state = inGame(Color.RED);

        assertEquals("Unexpected message from the server: HELLO", state.onServerLine("HELLO"));
        assertEquals("Unexpected message from the server: START BLUE", state.onServerLine("START BLUE"));
        assertEquals("Unexpected message from the server: BOARD ...", state.onServerLine("BOARD ..."));
        assertEquals("Unexpected message from the server: BOARD", state.onServerLine("BOARD"));
        assertEquals("The server sent an unknown error: OOPS", state.onServerLine("ERROR OOPS"));
    }

    // Error codes

    @Test
    void columnErrorsNameTheColumnAndGiveTheTurnBack() {
        ClientState state = onMyTurn();

        state.onUserInput("play 3");
        assertEquals("Column 3 is full, choose another one.", state.onServerLine("ERROR COLUMN_FULL"));
        assertTrue(state.isMyTurn());

        state.onUserInput("play 5");
        assertEquals("Column 5 doesn't exist, choose a column from 1 to 7.",
                state.onServerLine("ERROR INVALID_COLUMN"));
        assertTrue(state.isMyTurn());
    }

    @Test
    void otherErrorMessages() {
        ClientState state = onMyTurn();

        assertEquals("You already joined the game.", state.onServerLine("ERROR ALREADY_JOINED"));
        assertEquals("The game hasn't started yet, wait for an opponent.", state.onServerLine("ERROR NOT_IN_GAME"));
        assertEquals("The server didn't understand the last command.", state.onServerLine("ERROR UNKNOWN_COMMAND"));
        assertEquals("It's not your turn, wait for your opponent.", state.onServerLine("ERROR NOT_YOUR_TURN"));
        assertFalse(state.isMyTurn());
    }

    @Test
    void serverFullEndsTheClient() {
        ClientState state = new ClientState();

        assertEquals("The server is full, try again later.", state.onServerLine("ERROR SERVER_FULL"));
        assertTrue(state.isEnded());
    }

    // User commands

    @Test
    void playOnYourTurnSendsTheMove() {
        ClientState state = onMyTurn();

        Reply reply = state.onUserInput("play 4");

        assertEquals("PLAY 4", reply.toServer());
        assertNull(reply.toUser());
        assertFalse(state.isMyTurn());
    }

    @Test
    void commandsIgnoreCaseAndExtraSpaces() {
        assertEquals("PLAY 4", onMyTurn().onUserInput("  PLAY   4 ").toServer());
    }

    @Test
    void playBeforeTheGameStarts() {
        ClientState state = new ClientState();
        state.onUserInput("alice");

        Reply reply = state.onUserInput("play 4");

        assertNull(reply.toServer());
        assertEquals("The game hasn't started yet, wait for an opponent.", reply.toUser());
    }

    @Test
    void playOnTheOpponentsTurnShowsWhoIsPlaying() {
        Reply reply = inGame(Color.YELLOW).onUserInput("play 4");

        assertNull(reply.toServer());
        assertEquals("It's your opponent's turn (X), wait for your turn.", reply.toUser());
    }

    @Test
    void playWithABadColumn() {
        ClientState state = onMyTurn();

        assertEquals("Choose a column from 1 to 7.", state.onUserInput("play 0").toUser());
        assertEquals("Choose a column from 1 to 7.", state.onUserInput("play 8").toUser());
        assertEquals("Choose a column from 1 to 7.", state.onUserInput("play abc").toUser());
        assertEquals("Usage: play <column>, for example play 4.", state.onUserInput("play").toUser());
        assertEquals("Usage: play <column>, for example play 4.", state.onUserInput("play 1 2").toUser());
        assertNull(state.onUserInput("play 0").toServer());
        assertTrue(state.isMyTurn());
    }

    @Test
    void help() {
        Reply reply = inGame(Color.RED).onUserInput("help");

        assertNull(reply.toServer());
        assertTrue(reply.toUser().contains("play <column>"));
        assertTrue(reply.toUser().contains("help"));
        assertTrue(reply.toUser().contains("quit"));
    }

    @Test
    void quitSendsQuitAndEnds() {
        ClientState state = inGame(Color.RED);

        Reply reply = state.onUserInput("quit");

        assertEquals("QUIT", reply.toServer());
        assertEquals("Bye.", reply.toUser());
        assertTrue(state.isEnded());
    }

    @Test
    void helpWhileJoiningShowsTheHelp() {
        ClientState state = new ClientState();

        Reply reply = state.onUserInput("HELP");

        assertNull(reply.toServer());
        assertTrue(reply.toUser().contains("play <column>"));
        assertTrue(reply.toUser().endsWith("Enter your name:"));
        assertEquals(ClientPhase.JOINING, state.getPhase());
    }

    @Test
    void quitWhileJoining() {
        ClientState state = new ClientState();

        Reply reply = state.onUserInput(" Quit ");

        assertEquals("QUIT", reply.toServer());
        assertEquals("Bye.", reply.toUser());
        assertTrue(state.isEnded());
    }

    @Test
    void unknownCommand() {
        Reply reply = inGame(Color.RED).onUserInput("jump 3");

        assertNull(reply.toServer());
        assertEquals("Unknown command \"jump\". Type help to see the commands.", reply.toUser());
    }

    @Test
    void emptyInputDoesNothing() {
        Reply reply = inGame(Color.RED).onUserInput("   ");

        assertNull(reply.toServer());
        assertNull(reply.toUser());
    }
}
