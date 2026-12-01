package ch.heigvd.protocol;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Constants of the protocol, and the text of the board in the BOARD message.
 * A board is sent as 6 rows from the top to the bottom, separated by /,
 * for example ......./......./......./......./......./...R...
 */
public final class Protocol {

    /** Port of the server when none is given. */
    public static final int DEFAULT_PORT = 4444;

    /** Host the client connects to when none is given. */
    public static final String DEFAULT_HOST = "localhost";

    /** Number of players the server accepts at the same time. */
    public static final int MAX_PLAYERS = 512;

    /** Encoding of every message. */
    public static final Charset ENCODING = StandardCharsets.UTF_8;

    /** End of every message: one message per line. */
    public static final String END_OF_LINE = "\n";

    /** Number of rows of the board. */
    public static final int ROWS = 6;

    /** Number of columns of the board, from 1 to 7 in the messages. */
    public static final int COLUMNS = 7;

    /** Cell of a red token in the BOARD message. */
    public static final char RED_CELL = 'R';

    /** Cell of a yellow token in the BOARD message. */
    public static final char YELLOW_CELL = 'Y';

    /** Empty cell in the BOARD message. */
    public static final char EMPTY_CELL = '.';

    private static final String SEPARATOR = " ";
    private static final String ROW_SEPARATOR = "/";

    // Only constants and static methods: no instance
    private Protocol() {
    }

    /**
     * Splits a message into its command and the rest of the line.
     *
     * @param line a message, without the end of line
     * @return the command, then the parameter if there is one
     */
    public static String[] decode(String line) {
        return line.split(" ", 2);
    }

    /**
     * Turns the cells of a board into the text of the BOARD message.
     *
     * @param board the cells, row 0 being the top row
     * @return the rows from the top to the bottom, separated by /
     */
    public static String encodeBoard(char[][] board) {
        String[] rows = new String[ROWS];
        for (int i = 0; i < ROWS; i++) {
            rows[i] = new String(board[i]);
        }
        return String.join("/", rows);
    }

    /**
     * Turns the text of a BOARD message back into the cells of the board.
     *
     * @param state the board in the format of the BOARD message
     * @return the cells, row 0 being the top row
     */
    public static char[][] decodeBoard(String state) {
        String[] rows = state.split("/");
        char[][] board = new char[ROWS][];
        for (int i = 0; i < ROWS; i++) {
            board[i] = rows[i].toCharArray();
        }
        return board;
    }

    /**
     * Creates a board without any token.
     *
     * @return the cells, all empty
     */
    public static char[][] generateEmptyBoard() {
        char[][] board = new char[ROWS][COLUMNS];
        for (char[] row : board) {
            Arrays.fill(row, EMPTY_CELL);
        }
        return board;
    }
}
