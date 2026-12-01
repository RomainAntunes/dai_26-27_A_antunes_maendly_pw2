package ch.heigvd.client;

import ch.heigvd.protocol.Color;
import ch.heigvd.protocol.Protocol;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;

import java.util.regex.Pattern;

/**
 * The board as the client shows it, built from the state sent in a BOARD message.
 * RED tokens are drawn as X and YELLOW tokens as O.
 */
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class BoardView {

    private static final Pattern STATE = Pattern.compile("([RY.]{7}/){5}[RY.]{7}");

    private static final int WIN_LENGTH = 4;

    // {row step, column step}: horizontal, vertical, both diagonals
    private static final int[][] DIRECTIONS = {{0, 1}, {1, 0}, {1, 1}, {1, -1}};

    private final char[][] cells;

    /**
     * Builds the board from the state of a BOARD message.
     *
     * @param state the board in the format of the BOARD message
     * @return the board, or null if the state is not a valid board
     */
    public static BoardView parse(String state) {
        if (state == null || !STATE.matcher(state).matches()) {
            return null;
        }
        return new BoardView(Protocol.decodeBoard(state));
    }

    /**
     * Symbol drawn for a color: X for RED, O for YELLOW.
     *
     * @param color the color of a player
     */
    public static char symbol(Color color) {
        return color == Color.RED ? 'X' : 'O';
    }

    /**
     * Draws the board in ASCII, with the column numbers under it.
     */
    public String render() {
        StringBuilder text = new StringBuilder();
        for (char[] row : cells) {
            text.append('|');
            for (char cell : row) {
                text.append(' ').append(symbolOf(cell));
            }
            text.append(" |\n");
        }
        text.append('+').append("-".repeat(2 * Protocol.COLUMNS + 1)).append("+\n");
        text.append(' ');
        for (int column = 1; column <= Protocol.COLUMNS; column++) {
            text.append(' ').append(column);
        }
        return text.toString();
    }

    /**
     * RED plays first and the players take turns, so it is RED's turn when both have as many tokens.
     */
    public Color nextColor() {
        int red = 0;
        int yellow = 0;
        for (char[] row : cells) {
            for (char cell : row) {
                if (cell == Protocol.RED_CELL) {
                    red++;
                } else if (cell == Protocol.YELLOW_CELL) {
                    yellow++;
                }
            }
        }
        return red == yellow ? Color.RED : Color.YELLOW;
    }

    /**
     * Tells if the game is finished: 4 tokens of the same color in a row, or no empty cell left.
     */
    public boolean isOver() {
        boolean full = true;
        for (int row = 0; row < Protocol.ROWS; row++) {
            for (int column = 0; column < Protocol.COLUMNS; column++) {
                if (cells[row][column] == Protocol.EMPTY_CELL) {
                    full = false;
                } else if (startsFour(row, column)) {
                    return true;
                }
            }
        }
        return full;
    }

    // Tells if the token at (row, column) is the first of 4 same tokens in one of the directions
    private boolean startsFour(int row, int column) {
        for (int[] direction : DIRECTIONS) {
            int count = 1;
            int r = row + direction[0];
            int c = column + direction[1];
            while (count < WIN_LENGTH && r >= 0 && r < Protocol.ROWS && c >= 0 && c < Protocol.COLUMNS
                    && cells[r][c] == cells[row][column]) {
                count++;
                r += direction[0];
                c += direction[1];
            }
            if (count == WIN_LENGTH) {
                return true;
            }
        }
        return false;
    }

    // Symbol drawn for a cell of the BOARD message
    private static char symbolOf(char cell) {
        return switch (cell) {
            case Protocol.RED_CELL -> symbol(Color.RED);
            case Protocol.YELLOW_CELL -> symbol(Color.YELLOW);
            default -> cell;
        };
    }
}
