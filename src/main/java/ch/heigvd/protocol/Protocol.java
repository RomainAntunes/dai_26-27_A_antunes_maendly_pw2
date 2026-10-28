package ch.heigvd.protocol;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public final class Protocol {

    public static final int DEFAULT_PORT = 4242;
    public static final String DEFAULT_HOST = "localhost";
    public static final Charset ENCODING = StandardCharsets.UTF_8;

    private Protocol() {
    }
}
