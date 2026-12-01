package ch.heigvd.game;

import ch.heigvd.protocol.ErrorCode;
import ch.heigvd.protocol.ServerCommand;

/**
 * One line to send to a player.
 *
 * @param to the player who receives the line
 * @param line the line, without the end of line
 */
public record Message(Session to, String line) {

    /**
     * A message without parameter, for example YOUR_TURN.
     *
     * @param to the player who receives the message
     * @param command the message
     */
    public static Message of(Session to, ServerCommand command) {
        return new Message(to, command.name());
    }

    /**
     * A message with one parameter, for example START RED.
     *
     * @param to the player who receives the message
     * @param command the message
     * @param param the parameter, for example a color or a board
     */
    public static Message of(Session to, ServerCommand command, Object param) {
        return new Message(to, command.name() + " " + param);
    }

    /**
     * An ERROR message with its code.
     *
     * @param to the player whose message was refused
     * @param code why the message was refused
     */
    public static Message error(Session to, ErrorCode code) {
        return of(to, ServerCommand.ERROR, code);
    }
}
