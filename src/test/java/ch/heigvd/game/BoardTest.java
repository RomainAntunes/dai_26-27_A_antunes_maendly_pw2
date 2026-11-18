package ch.heigvd.game;

import ch.heigvd.protocol.Color;
import ch.heigvd.protocol.Protocol;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardTest {

    @Test
    void tokensStackFromTheBottom() {
        Board board = new Board();

        assertEquals(5, board.drop(4, Color.RED));
        assertEquals(4, board.drop(4, Color.YELLOW));
        assertEquals("......./......./......./......./...Y.../...R...", board.toState());
    }

    @Test
    void columnOutOfRangeIsInvalid() {
        Board board = new Board();

        assertFalse(board.isValidColumn(0));
        assertFalse(board.isValidColumn(8));
        assertTrue(board.isValidColumn(1));
        assertTrue(board.isValidColumn(7));
    }

    @Test
    void columnIsFullAfterSixTokens() {
        Board board = new Board();
        for (int i = 0; i < Protocol.ROWS; i++) {
            assertFalse(board.isColumnFull(1));
            board.drop(1, i % 2 == 0 ? Color.RED : Color.YELLOW);
        }

        assertTrue(board.isColumnFull(1));
    }

    @Test
    void horizontalWin() {
        Board board = new Board();
        int row = 0;
        for (int column = 2; column <= 5; column++) {
            row = board.drop(column, Color.RED);
        }

        assertTrue(board.isWinningMove(row, 5));
    }

    @Test
    void verticalWin() {
        Board board = new Board();
        int row = 0;
        for (int i = 0; i < 4; i++) {
            row = board.drop(3, Color.YELLOW);
        }

        assertTrue(board.isWinningMove(row, 3));
    }

    @Test
    void diagonalWinUpRight() {
        Board board = new Board();
        // Fill under the diagonal 1,2,3,4 with yellow, then red on top
        for (int column = 1; column <= 4; column++) {
            for (int i = 1; i < column; i++) {
                board.drop(column, Color.YELLOW);
            }
        }
        int row = 0;
        for (int column = 1; column <= 4; column++) {
            row = board.drop(column, Color.RED);
        }

        assertTrue(board.isWinningMove(row, 4));
    }

    @Test
    void diagonalWinUpLeft() {
        Board board = new Board();
        // Fill under the diagonal 7,6,5,4 with yellow, then red on top
        for (int column = 7; column >= 4; column--) {
            for (int i = 0; i < 7 - column; i++) {
                board.drop(column, Color.YELLOW);
            }
        }
        int row = 0;
        for (int column = 7; column >= 4; column--) {
            row = board.drop(column, Color.RED);
        }

        assertTrue(board.isWinningMove(row, 4));
    }

    @Test
    void threeInARowIsNotAWin() {
        Board board = new Board();
        int row = 0;
        for (int column = 1; column <= 3; column++) {
            row = board.drop(column, Color.RED);
        }

        assertFalse(board.isWinningMove(row, 3));
    }

    @Test
    void fullBoardWithoutWinnerIsADraw() {
        Board board = new Board();
        // Columns alternate R/Y, and the pattern flips every two rows: no 4 in a row anywhere
        for (int column = 1; column <= Protocol.COLUMNS; column++) {
            for (int row = Protocol.ROWS - 1; row >= 0; row--) {
                Color color = (column + row / 2) % 2 == 0 ? Color.RED : Color.YELLOW;
                assertFalse(board.isFull());
                board.drop(column, color);
                assertFalse(board.isWinningMove(row, column));
            }
        }

        assertTrue(board.isFull());
    }
}
