package ch.heigvd.client;

import ch.heigvd.protocol.ClientCommand;
import ch.heigvd.protocol.Color;
import ch.heigvd.protocol.ErrorCode;
import ch.heigvd.protocol.Protocol;
import ch.heigvd.protocol.ServerCommand;
import lombok.Getter;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * What the client knows about its game. Turns the lines from the server into text for the user,
 * and the user's commands into lines for the server. No network here, so it can be tested alone.
 * <p>
 * The keyboard and the server are read by two threads, hence the synchronized methods.
 */
@Getter
public class ClientState {

    private static final String HELP = """
            Commands:
              play <column>  drop a token in a column, from 1 (left) to 7 (right)
              help           show this help
              quit           leave the game""";

    private static final Pattern BOARD_STATE = Pattern.compile("([RY.]{7}/){5}[RY.]{7}");

    private ClientPhase phase = ClientPhase.JOINING;
    private Color color;
    private boolean myTurn = false;
    private int lastColumn = 0;

    public synchronized boolean isEnded() {
        return phase == ClientPhase.ENDED;
    }

    public synchronized Reply onUserInput(String input) {
        String trimmed = input.trim();

        if (phase == ClientPhase.JOINING) {
            return join(trimmed);
        }
        if (phase == ClientPhase.ENDED) {
            return Reply.show("The game is over.");
        }
        if (trimmed.isEmpty()) {
            return Reply.none();
        }

        String[] words = trimmed.split("\\s+");
        return switch (words[0].toLowerCase(Locale.ROOT)) {
            case "play" -> play(words);
            case "help" -> Reply.show(HELP);
            case "quit" -> quit();
            default -> Reply.show("Unknown command \"" + words[0] + "\". Type help to see the commands.");
        };
    }

    public synchronized Reply quit() {
        phase = ClientPhase.ENDED;
        return new Reply(ClientCommand.QUIT.name(), "Bye.");
    }

    public synchronized String onServerLine(String line) {
        String[] parts = Protocol.decode(line);
        ServerCommand command = parse(ServerCommand.class, parts[0]);
        String param = parts.length > 1 ? parts[1] : null;
        String text = null;

        if (command != null) {
            text = switch (command) {
                case WAIT -> waiting();
                case START -> start(param);
                case BOARD -> board(param);
                case YOUR_TURN -> yourTurn();
                case WIN -> end("You won!");
                case LOSE -> end("You lost.");
                case DRAW -> end("Draw, the board is full.");
                case OPPONENT_LEFT -> end("Your opponent left the game.");
                case ERROR -> error(param);
            };
        }
        return text != null ? text : "Unexpected message from the server: " + line;
    }

    private Reply join(String name) {
        if (name.isEmpty()) {
            return Reply.show("Your name can't be empty. Enter your name:");
        }
        if (name.chars().anyMatch(Character::isWhitespace)) {
            return Reply.show("Your name can't contain spaces. Enter your name:");
        }
        phase = ClientPhase.WAITING;
        return Reply.send(ClientCommand.JOIN.name() + " " + name);
    }

    private Reply play(String[] words) {
        if (phase != ClientPhase.IN_GAME) {
            return Reply.show("The game hasn't started yet, wait for an opponent.");
        }
        if (!myTurn) {
            return Reply.show("It's " + opponent() + "'s turn (your opponent), wait for your turn.");
        }
        if (words.length != 2) {
            return Reply.show("Usage: play <column>, for example play 4.");
        }

        int column = parseColumn(words[1]);
        if (column < 1 || column > Protocol.COLUMNS) {
            return Reply.show("Choose a column from 1 to " + Protocol.COLUMNS + ".");
        }
        lastColumn = column;
        myTurn = false;
        return Reply.send(ClientCommand.PLAY.name() + " " + column);
    }

    private String waiting() {
        phase = ClientPhase.WAITING;
        return "Waiting for an opponent...";
    }

    private String start(String param) {
        Color received = parse(Color.class, param);
        if (received == null) {
            return null;
        }
        color = received;
        phase = ClientPhase.IN_GAME;
        return "Game started, you are " + color + ". "
                + (color == Color.RED ? "You play first." : "RED plays first.");
    }

    // A new board means a move was played, so it is not our turn until YOUR_TURN comes
    private String board(String state) {
        if (state == null || !BOARD_STATE.matcher(state).matches()) {
            return null;
        }
        myTurn = false;

        StringBuilder text = new StringBuilder("1234567");
        for (char[] row : Protocol.decodeBoard(state)) {
            text.append('\n').append(row);
        }
        return text.toString();
    }

    private String yourTurn() {
        myTurn = true;
        return "Your turn, type play <column> (1 to " + Protocol.COLUMNS + ").";
    }

    private String end(String text) {
        phase = ClientPhase.ENDED;
        myTurn = false;
        return text;
    }

    private String error(String param) {
        ErrorCode code = parse(ErrorCode.class, param);
        if (code == null) {
            return "The server sent an unknown error: " + param;
        }
        return switch (code) {
            case INVALID_NAME -> {
                phase = ClientPhase.JOINING;
                yield "The server refused this name. Enter another name:";
            }
            case ALREADY_JOINED -> "You already joined the game.";
            case NOT_YOUR_TURN -> {
                myTurn = false;
                yield "It's not your turn, wait for your opponent.";
            }
            case INVALID_COLUMN -> {
                myTurn = true;
                yield "Column " + lastColumn + " doesn't exist, choose a column from 1 to " + Protocol.COLUMNS + ".";
            }
            case COLUMN_FULL -> {
                myTurn = true;
                yield "Column " + lastColumn + " is full, choose another one.";
            }
            case NOT_IN_GAME -> "The game hasn't started yet, wait for an opponent.";
            case UNKNOWN_COMMAND -> "The server didn't understand the last command.";
            // The server closes the connection right after
            case SERVER_FULL -> end("The server is full, try again later.");
        };
    }

    private Color opponent() {
        return color == Color.RED ? Color.YELLOW : Color.RED;
    }

    // Returns 0 (an invalid column) if the word is not a number
    private static int parseColumn(String word) {
        try {
            return Integer.parseInt(word);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // Returns null if the word is missing or is not one of the values (case-sensitive, as in the protocol)
    private static <E extends Enum<E>> E parse(Class<E> type, String word) {
        for (E value : type.getEnumConstants()) {
            if (value.name().equals(word)) {
                return value;
            }
        }
        return null;
    }
}
