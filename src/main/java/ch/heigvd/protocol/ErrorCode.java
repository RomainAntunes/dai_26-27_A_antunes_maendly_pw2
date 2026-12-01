package ch.heigvd.protocol;

/**
 * Codes of the ERROR message: why the server refused a message.
 * They are described in the Errors section of docs/protocol.md.
 */
public enum ErrorCode {
    /** The name is missing, contains a space, or is used by another player. */
    INVALID_NAME,

    /** The client sent JOIN a second time. */
    ALREADY_JOINED,

    /** The player sent PLAY during the opponent's turn. */
    NOT_YOUR_TURN,

    /** The column is missing, not a number, or outside 1 to 7. */
    INVALID_COLUMN,

    /** The column already holds 6 tokens. */
    COLUMN_FULL,

    /** The client sent PLAY before JOIN or while waiting for an opponent. */
    NOT_IN_GAME,

    /** The first word of the line is not a client message. */
    UNKNOWN_COMMAND,

    /** The server already has the maximum number of players. */
    SERVER_FULL
}
