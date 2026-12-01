package ch.heigvd.protocol;

/**
 * Messages sent by the client, described in docs/protocol_message.md.
 */
public enum ClientCommand {
    /** Joins the server with a name. */
    JOIN,

    /** Drops a token in a column. */
    PLAY,

    /** Leaves the game: the server closes the connection. */
    QUIT
}
