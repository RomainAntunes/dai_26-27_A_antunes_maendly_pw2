package ch.heigvd.client;

/**
 * What to do after the user typed a line: a line to send to the server and/or a text to show.
 * Either one can be null.
 */
public record Reply(String toServer, String toUser) {

    public static Reply none() {
        return new Reply(null, null);
    }

    public static Reply send(String line) {
        return new Reply(line, null);
    }

    public static Reply show(String text) {
        return new Reply(null, text);
    }
}
