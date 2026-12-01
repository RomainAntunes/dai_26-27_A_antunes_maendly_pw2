package ch.heigvd.game;

/**
 * Where a player is on the server.
 */
public enum SessionState {
    /** Connected, has not joined yet. */
    NEW,

    /** Joined, waits for an opponent. */
    WAITING,

    /** Plays a game. */
    IN_GAME,

    /** Left, or its game is over: the server closes the connection. */
    ENDED
}
