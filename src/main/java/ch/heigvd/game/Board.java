package ch.heigvd.game;

import ch.heigvd.protocol.Color;
import ch.heigvd.protocol.Protocol;

/**
 * Connect 4 board. Columns go from 1 (left) to 7 (right), as in the protocol.
 * Row 0 is the top row, so tokens fall towards the last row.
 */
public class Board {

    private static final int WIN_LENGTH = 4;

    // {row step, column step}: horizontal, vertical, both diagonals
    private static final int[][] DIRECTIONS = {{0, 1}, {1, 0}, {1, 1}, {1, -1}};

    private final char[][] cells = Protocol.generateEmptyBoard();

    public boolean isValidColumn(int column) {
        return column >= 1 && column <= Protocol.COLUMNS;
    }

    public boolean isColumnFull(int column) {
        return cells[0][column - 1] != Protocol.EMPTY_CELL;
    }

    /**
     * Drops a token in a valid, non-full column.
     *
     * @return the row where the token landed
     */
    public int drop(int column, Color color) {
        int row = Protocol.ROWS - 1;
        while (cells[row][column - 1] != Protocol.EMPTY_CELL) {
            row--;
        }
        cells[row][column - 1] = color == Color.RED ? Protocol.RED_CELL : Protocol.YELLOW_CELL;
        return row;
    }

    /**
     * Tells if the token at this cell is part of 4 tokens of the same color in a row.
     */
    public boolean isWinningMove(int row, int column) {
        char cell = cells[row][column - 1];
        for (int[] direction : DIRECTIONS) {
            int count = 1
                    + countSame(cell, row, column - 1, direction[0], direction[1])
                    + countSame(cell, row, column - 1, -direction[0], -direction[1]);
            if (count >= WIN_LENGTH) {
                return true;
            }
        }
        return false;
    }

    public boolean isFull() {
        for (int column = 1; column <= Protocol.COLUMNS; column++) {
            if (!isColumnFull(column)) {
                return false;
            }
        }
        return true;
    }

    public String toState() {
        return Protocol.encodeBoard(cells);
    }

    // Counts the cells equal to `cell` after (row, col), stepping by (rowStep, colStep)
    private int countSame(char cell, int row, int col, int rowStep, int colStep) {
        int count = 0;
        int r = row + rowStep;
        int c = col + colStep;
        while (r >= 0 && r < Protocol.ROWS && c >= 0 && c < Protocol.COLUMNS && cells[r][c] == cell) {
            count++;
            r += rowStep;
            c += colStep;
        }
        return count;
    }
}
