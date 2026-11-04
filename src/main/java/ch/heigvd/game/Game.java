package ch.heigvd.game;

import ch.heigvd.protocol.Color;
import ch.heigvd.protocol.ErrorCode;
import ch.heigvd.protocol.ServerCommand;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

/**
 * A game between two sessions. Keeps the board and makes the players take turns:
 * the turn only passes to the opponent after a valid move.
 */
public class Game {

    private final Session red;
    private final Session yellow;
    private final Board board = new Board();

    @Getter
    private Color current = Color.RED;

    @Getter
    private boolean finished = false;

    public Game(Session red, Session yellow) {
        this.red = red;
        this.yellow = yellow;
        red.joinGame(this, Color.RED);
        yellow.joinGame(this, Color.YELLOW);
    }

    public List<Message> start() {
        String state = board.toState();
        return List.of(
                Message.of(red, ServerCommand.START, Color.RED),
                Message.of(yellow, ServerCommand.START, Color.YELLOW),
                Message.of(red, ServerCommand.BOARD, state),
                Message.of(yellow, ServerCommand.BOARD, state),
                Message.of(red, ServerCommand.YOUR_TURN));
    }

    List<Message> play(Session player, String param) {
        if (finished) {
            return List.of(Message.error(player, ErrorCode.NOT_IN_GAME));
        }
        if (player.getColor() != current) {
            return List.of(Message.error(player, ErrorCode.NOT_YOUR_TURN));
        }
        int column = parseColumn(param);
        if (!board.isValidColumn(column)) {
            return List.of(Message.error(player, ErrorCode.INVALID_COLUMN));
        }
        if (board.isColumnFull(column)) {
            return List.of(Message.error(player, ErrorCode.COLUMN_FULL));
        }

        int row = board.drop(column, current);
        Session opponent = opponent(player);
        String state = board.toState();
        List<Message> messages = new ArrayList<>();
        messages.add(Message.of(player, ServerCommand.BOARD, state));
        messages.add(Message.of(opponent, ServerCommand.BOARD, state));

        if (board.isWinningMove(row, column)) {
            messages.add(Message.of(player, ServerCommand.WIN));
            messages.add(Message.of(opponent, ServerCommand.LOSE));
            finish();
        } else if (board.isFull()) {
            messages.add(Message.of(player, ServerCommand.DRAW));
            messages.add(Message.of(opponent, ServerCommand.DRAW));
            finish();
        } else {
            current = opponent.getColor();
            messages.add(Message.of(opponent, ServerCommand.YOUR_TURN));
        }
        return messages;
    }

    List<Message> quit(Session player) {
        if (finished) {
            return List.of();
        }
        finish();
        return List.of(Message.of(opponent(player), ServerCommand.OPPONENT_LEFT));
    }

    private void finish() {
        finished = true;
        red.end();
        yellow.end();
    }

    private Session opponent(Session player) {
        return player == red ? yellow : red;
    }

    // Returns 0 (an invalid column) if the parameter is missing or not a number
    private static int parseColumn(String param) {
        if (param == null) {
            return 0;
        }
        try {
            return Integer.parseInt(param);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
