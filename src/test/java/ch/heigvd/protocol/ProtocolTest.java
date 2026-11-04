package ch.heigvd.protocol;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ProtocolTest {

    private static final String EMPTY_STATE = "......./......./......./......./......./.......";
    private static final String STATE = "......./......./......./......./...Y.../...R...";

    // Red played column 4, then yellow played column 4
    private static char[][] sampleBoard() {
        char[][] board = Protocol.generateEmptyBoard();
        board[5][3] = Protocol.RED_CELL;
        board[4][3] = Protocol.YELLOW_CELL;
        return board;
    }

    @Test
    void decodeMessageWithParam() {
        assertArrayEquals(new String[]{"PLAY", "4"}, Protocol.decode("PLAY 4"));
    }

    @Test
    void decodeMessageWithoutParam() {
        assertArrayEquals(new String[]{"QUIT"}, Protocol.decode("QUIT"));
    }

    @Test
    void decodeKeepsBoardAsOneParam() {
        String[] parts = Protocol.decode("BOARD " + STATE);
        assertEquals("BOARD", parts[0]);
        assertEquals(STATE, parts[1]);
    }

    @Test
    void generateEmptyBoardHasRightSizeAndOnlyEmptyCells() {
        char[][] board = Protocol.generateEmptyBoard();

        assertEquals(Protocol.ROWS, board.length);
        for (char[] row : board) {
            assertEquals(Protocol.COLUMNS, row.length);
            for (char cell : row) {
                assertEquals(Protocol.EMPTY_CELL, cell);
            }
        }
    }

    @Test
    void encodeEmptyBoard() {
        assertEquals(EMPTY_STATE, Protocol.encodeBoard(Protocol.generateEmptyBoard()));
    }

    @Test
    void encodeBoard() {
        assertEquals(STATE, Protocol.encodeBoard(sampleBoard()));
    }

    @Test
    void decodeBoard() {
        assertArrayEquals(sampleBoard(), Protocol.decodeBoard(STATE));
    }

    @Test
    void encodeThenDecodeGivesSameBoard() {
        char[][] board = sampleBoard();
        assertArrayEquals(board, Protocol.decodeBoard(Protocol.encodeBoard(board)));
    }
}