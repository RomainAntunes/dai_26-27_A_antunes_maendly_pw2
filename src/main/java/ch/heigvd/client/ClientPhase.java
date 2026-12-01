package ch.heigvd.client;

/**
 * Where the player is, as the client sees it.
 */
public enum ClientPhase {
    /** The client asks for the name. */
    JOINING,

    /** The name was sent, the player waits for an opponent. */
    WAITING,

    /** The player plays a game. */
    IN_GAME,

    /** The game is over or the player left. */
    ENDED
}
