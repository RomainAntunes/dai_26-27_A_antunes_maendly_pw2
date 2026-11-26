package ch.heigvd.protocol;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class Protocol {

    public static final int DEFAULT_PORT = 4444;
    public static final String DEFAULT_HOST = "localhost";
    public static final int MAX_PLAYERS = 512;

    public static final Charset ENCODING = StandardCharsets.UTF_8;
    public static final String END_OF_LINE = "\n";

    public static final int ROWS = 6;
    public static final int COLUMNS = 7;

    public static final char RED_CELL = 'R';
    public static final char YELLOW_CELL = 'Y';
    public static final char EMPTY_CELL = '.';

    private static final String SEPARATOR = " ";
    private static final String ROW_SEPARATOR = "/";

    private Protocol() {
    }

    public static String[] decode(String line) {
        return line.split(" ", 2);
    }

    public static String encodeBoard(char[][] board) {
        String[] rows = new String[ROWS];
        for (int i = 0; i < ROWS; i++) {
            rows[i] = new String(board[i]);
        }
        return String.join("/", rows);
    }

    public static char[][] decodeBoard(String state) {
        String[] rows = state.split("/");
        char[][] board = new char[ROWS][];
        for (int i = 0; i < ROWS; i++) {
            board[i] = rows[i].toCharArray();
        }
        return board;
    }

    public static char[][] generateEmptyBoard() {
        char[][] board = new char[ROWS][COLUMNS];
        for (char[] row : board) {
            Arrays.fill(row, EMPTY_CELL);
        }
        return board;
    }
}
