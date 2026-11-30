package ch.heigvd.game;

import ch.heigvd.protocol.ClientCommand;
import ch.heigvd.protocol.Color;
import ch.heigvd.protocol.ErrorCode;
import ch.heigvd.protocol.Protocol;
import ch.heigvd.protocol.ServerCommand;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * One connected player. Takes the lines the player sends and returns the lines to send back,
 * to this player and, during a game, to the opponent.
 * The opponent's thread also changes the session, so the state changes are synchronized.
 */
@Getter
@RequiredArgsConstructor
public class Session {

    private volatile String name;
    private volatile Color color;
    private volatile SessionState state = SessionState.NEW;
    private volatile Game game;
    private final Lobby lobby;

    /**
     * A player alone in its own lobby, for the tests.
     */
    public Session() {
        this(new Lobby());
    }

    public List<Message> handle(String line) {
        String[] parts = Protocol.decode(line);
        ClientCommand command = parseCommand(parts[0]);
        String param = parts.length > 1 ? parts[1] : null;

        if (command == null) {
            return List.of(Message.error(this, ErrorCode.UNKNOWN_COMMAND));
        }
        return switch (command) {
            case JOIN -> join(param);
            case PLAY -> play(param);
            case QUIT -> quit();
        };
    }

    /**
     * @return false if the player has left while waiting
     */
    synchronized boolean joinGame(Game game, Color color) {
        if (state != SessionState.WAITING) {
            return false;
        }
        this.game = game;
        this.color = color;
        state = SessionState.IN_GAME;
        return true;
    }

    /**
     * Called once after a valid JOIN, when WAIT was sent: starts a game with the player
     * waiting, or makes this player wait for the next one.
     */
    public List<Message> findOpponent() {
        while (true) {
            Session opponent = lobby.pair(this);
            if (opponent == null) {
                return List.of();
            }
            // The player who waited plays first
            List<Message> messages = new Game(opponent, this).start();
            if (!messages.isEmpty()) {
                return messages;
            }
            // The opponent left in the meantime, try the next one
        }
    }

    synchronized void end() {
        state = SessionState.ENDED;
        lobby.leave(this);
    }

    private List<Message> join(String name) {
        if (state != SessionState.NEW) {
            return List.of(Message.error(this, ErrorCode.ALREADY_JOINED));
        }
        if (!isValidName(name) || !lobby.reserveName(name, this)) {
            return List.of(Message.error(this, ErrorCode.INVALID_NAME));
        }
        this.name = name;
        state = SessionState.WAITING;
        return List.of(Message.of(this, ServerCommand.WAIT));
    }

    private List<Message> play(String column) {
        if (state != SessionState.IN_GAME) {
            return List.of(Message.error(this, ErrorCode.NOT_IN_GAME));
        }
        return game.play(this, column);
    }

    private List<Message> quit() {
        if (leaveIfNotInGame()) {
            return List.of();
        }
        // Outside the session lock: the game lock is always taken first
        return game.quit(this);
    }

    private synchronized boolean leaveIfNotInGame() {
        if (state == SessionState.IN_GAME) {
            return false;
        }
        if (state != SessionState.ENDED) {
            end();
        }
        return true;
    }

    private static boolean isValidName(String name) {
        return name != null && !name.isBlank() && name.chars().noneMatch(Character::isWhitespace);
    }

    private static ClientCommand parseCommand(String word) {
        for (ClientCommand command : ClientCommand.values()) {
            if (command.name().equals(word)) {
                return command;
            }
        }
        return null;
    }
}