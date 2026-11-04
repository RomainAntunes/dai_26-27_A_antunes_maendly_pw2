package ch.heigvd.game;

import ch.heigvd.protocol.ErrorCode;
import ch.heigvd.protocol.ServerCommand;

/**
 * One line to send to a player.
 */
public record Message(Session to, String line) {

    public static Message of(Session to, ServerCommand command) {
        return new Message(to, command.name());
    }

    public static Message of(Session to, ServerCommand command, Object param) {
        return new Message(to, command.name() + " " + param);
    }

    public static Message error(Session to, ErrorCode code) {
        return of(to, ServerCommand.ERROR, code);
    }
}
