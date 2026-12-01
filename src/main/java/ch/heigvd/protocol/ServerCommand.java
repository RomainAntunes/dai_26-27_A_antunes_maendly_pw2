package ch.heigvd.protocol;

/**
 * Messages sent by the server, described in docs/protocol_message.md.
 */
public enum ServerCommand {
    /** The player is registered and waits for an opponent. */
    WAIT,

    /** The game starts, with the color of the player. */
    START,

    /** The board, at the start of the game and after each move. */
    BOARD,

    /** The player can play. */
    YOUR_TURN,

    /** The player made 4 in a row. */
    WIN,

    /** The opponent made 4 in a row. */
    LOSE,

    /** The board is full and nobody won. */
    DRAW,

    /** The opponent left the game. */
    OPPONENT_LEFT,

    /** The last message was refused, with an error code. */
    ERROR
}
