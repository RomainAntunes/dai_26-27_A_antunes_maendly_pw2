package ch.heigvd.game;

import ch.heigvd.protocol.ClientCommand;
import ch.heigvd.protocol.Color;
import ch.heigvd.protocol.ErrorCode;
import ch.heigvd.protocol.Protocol;
import ch.heigvd.protocol.ServerCommand;
import lombok.Getter;

import java.util.List;

/**
 * One connected player. Takes the lines the player sends and returns the lines to send back,
 * to this player and, during a game, to the opponent.
 */
@Getter
public class Session {

    private String name;
    private Color color;
    private SessionState state = SessionState.NEW;
    private Game game;
    private final Lobby lobby;

    /**
     * A player of the server: all the players share the same lobby.
     */
    public Session(Lobby lobby) {
        this.lobby = lobby;
    }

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

    void joinGame(Game game, Color color) {
        this.game = game;
        this.color = color;
        this.state = SessionState.IN_GAME;
    }

    /**
     * Called once after a valid JOIN, when WAIT was sent: starts a game with the player
     * waiting, or makes this player wait for the next one.
     */
    public List<Message> findOpponent() {
        Session opponent = lobby.pair(this);
        if (opponent == null) {
            return List.of();
        }
        // The player who waited plays first
        return new Game(opponent, this).start();
    }

    void end() {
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
        List<Message> messages = List.of();
        if (state == SessionState.IN_GAME) {
            messages = game.quit(this);
        }
        end();
        return messages;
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