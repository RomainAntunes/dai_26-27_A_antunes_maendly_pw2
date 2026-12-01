package ch.heigvd.game;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The players known by the server: their names, and the player waiting for an opponent.
 * Shared by all the client threads, so it only uses thread-safe types.
 */
public class Lobby {

    // Names in use: putIfAbsent() checks and reserves a name in one operation
    private final Map<String, Session> names = new ConcurrentHashMap<>();

    // The player waiting for an opponent, or null if nobody waits
    private final AtomicReference<Session> waiting = new AtomicReference<>();

    /**
     * Reserves a name for this player.
     *
     * @param name the name sent with JOIN
     * @param player the player who wants this name
     * @return false if another player already uses the name
     */
    public boolean reserveName(String name, Session player) {
        return names.putIfAbsent(name, player) == null;
    }

    /**
     * Pairs the player with the player waiting, or makes it wait if nobody waits.
     *
     * @param player the player who just joined
     * @return the opponent, or null if the player now waits
     */
    public Session pair(Session player) {
        while (true) {
            Session opponent = waiting.get();
            // compareAndSet() only changes the value if it is still the one we read:
            // if another thread changed it in between, we read it again
            if (opponent == null) {
                if (waiting.compareAndSet(null, player)) {
                    return null;
                }
            } else if (waiting.compareAndSet(opponent, null)) {
                return opponent;
            }
        }
    }

    /**
     * Frees the name of the player, and its place in the waiting line.
     *
     * @param player the player who leaves
     */
    public void leave(Session player) {
        waiting.compareAndSet(player, null);
        if (player.getName() != null) {
            names.remove(player.getName(), player);
        }
    }
}