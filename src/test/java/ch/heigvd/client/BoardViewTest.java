package ch.heigvd.client;

import ch.heigvd.protocol.Color;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardViewTest {

    private static final String EMPTY = "......./......./......./......./......./.......";

    // Builds a state from 6 rows written top to bottom
    private static BoardView board(String... rows) {
        return BoardView.parse(String.join("/", rows));
    }

    @Test
    void rendersTheGridWithColumnNumbersUnder() {
        BoardView view = BoardView.parse("......./......./......./......./...Y.../..RRY..");

        assertEquals("""
                | . . . . . . . |
                | . . . . . . . |
                | . . . . . . . |
                | . . . . . . . |
                | . . . O . . . |
                | . . X X O . . |
                +---------------+
                  1 2 3 4 5 6 7""", view.render());
    }

    @Test
    void symbols() {
        assertEquals('X', BoardView.symbol(Color.RED));
        assertEquals('O', BoardView.symbol(Color.YELLOW));
    }

    @Test
    void invalidStatesAreRefused() {
        assertNull(BoardView.parse(null));
        assertNull(BoardView.parse(""));
        assertNull(BoardView.parse("..."));
        assertNull(BoardView.parse("......./......./......./......./......."));
        assertNull(BoardView.parse("......./......./......./......./......./......B"));
        assertNull(BoardView.parse("......./......./......./......./......./........"));
    }

    @Test
    void redPlaysWhenBothHaveTheSameNumberOfTokens() {
        assertEquals(Color.RED, BoardView.parse(EMPTY).nextColor());
        assertEquals(Color.RED, BoardView.parse("......./......./......./......./......./...RY..").nextColor());
    }

    @Test
    void yellowPlaysAfterRed() {
        assertEquals(Color.YELLOW, BoardView.parse("......./......./......./......./......./...R...").nextColor());
    }

    @Test
    void emptyBoardIsNotOver() {
        assertFalse(BoardView.parse(EMPTY).isOver());
    }

    @Test
    void threeInARowIsNotOver() {
        assertFalse(board(".......", ".......", ".......", ".......", "YYY....", "RRR....").isOver());
    }

    @Test
    void horizontalFourIsOver() {
        assertTrue(board(".......", ".......", ".......", ".......", "YYY....", "...RRRR").isOver());
    }

    @Test
    void verticalFourIsOver() {
        assertTrue(board(".......", ".......", "Y......", "Y.....R", "Y.....R", "Y.....R").isOver());
    }

    @Test
    void diagonalFoursAreOver() {
        assertTrue(board(".......", ".......", "...R...", "..RY...", ".RYY...", "RYYR...").isOver());
        assertTrue(board(".......", ".......", "...Y...", "...RY..", "...RRY.", "...RRRY").isOver());
    }

    @Test
    void fullBoardIsOver() {
        assertTrue(board("RYRYRYR", "RYRYRYR", "YRYRYRY", "YRYRYRY", "RYRYRYR", "RYRYRYR").isOver());
    }
}
