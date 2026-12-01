package ch.heigvd.client;

/**
 * What to do after the user typed a line: a line to send to the server and/or a text to show.
 * Either one can be null.
 *
 * @param toServer the line to send to the server, or null
 * @param toUser the text to show to the user, or null
 */
public record Reply(String toServer, String toUser) {

    /**
     * Nothing to send and nothing to show.
     */
    public static Reply none() {
        return new Reply(null, null);
    }

    /**
     * Only a line to send to the server.
     *
     * @param line the line to send to the server
     */
    public static Reply send(String line) {
        return new Reply(line, null);
    }

    /**
     * Only a text to show to the user.
     *
     * @param text the text to show to the user
     */
    public static Reply show(String text) {
        return new Reply(null, text);
    }
}
