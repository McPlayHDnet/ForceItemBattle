package forceitembattle.model.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlayerIdentityTest {

    private static final UUID UUID_A =
            UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");

    @Test
    void aKnownNameIsUsed() {
        assertEquals("Steve",
                PlayerIdentity.displayName(new PlayerIdentity(UUID_A, "Steve"), "?"));
    }

    /** The service can know the id without the name; eight characters is enough to tell them apart. */
    @Test
    void anUnknownNameFallsBackToTheFrontOfTheUuid() {
        assertEquals("aaaaaaaa",
                PlayerIdentity.displayName(new PlayerIdentity(UUID_A, null), "?"));
    }

    /** A stats line says "?", a GUI lore line says "Unknown". */
    @Test
    void noIdentityAtAllUsesTheCallersWording() {
        assertEquals("?", PlayerIdentity.displayName(null, "?"));
        assertEquals("Unknown", PlayerIdentity.displayName(null, "Unknown"));
    }

    @Test
    void anIdentityWithoutAUuidIsNoIdentity() {
        assertEquals("Unknown",
                PlayerIdentity.displayName(new PlayerIdentity(null, "Steve"), "Unknown"));
    }
}
