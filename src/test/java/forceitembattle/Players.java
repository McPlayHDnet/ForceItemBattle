package forceitembattle;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.bukkit.entity.Player;

/** Only UUID and name are stubbed, so a test fails loudly if the code under test reaches for the server. */
public final class Players {

    private Players() {
    }

    /** @param seed a single hex digit, so UUID ordering (which the primary-writer rule keys on) is predictable */
    public static Player mockPlayer(String seed) {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(
                UUID.fromString("00000000-0000-0000-0000-00000000000" + seed));
        when(player.getName()).thenReturn("player_" + seed);
        return player;
    }
}
