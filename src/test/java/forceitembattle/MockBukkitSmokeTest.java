package forceitembattle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The MockBukkit artifact is named after the Paper API version; after a Paper bump, check a matching one exists. */
class MockBukkitSmokeTest {

    private ServerMock server;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void theServerBoots() {
        assertNotNull(this.server);
        assertNotNull(this.server.getVersion());
    }

    @Test
    void anItemStackCanFinallyBeConstructed() {
        ItemStack stack = new ItemStack(Material.STONE, 3);

        assertEquals(Material.STONE, stack.getType());
        assertEquals(3, stack.getAmount());
    }

    @Test
    void itemMetaIsReal() {
        ItemStack stack = new ItemStack(Material.BARRIER);
        var meta = stack.getItemMeta();

        assertNotNull(meta);
        meta.setCustomModelData(7);
        stack.setItemMeta(meta);

        assertEquals(7, stack.getItemMeta().getCustomModelData());
    }

    @Test
    void aPlayerHasARealInventory() {
        PlayerMock player = this.server.addPlayer("Understudy1");
        player.getInventory().setItem(0, new ItemStack(Material.DIAMOND));

        assertEquals(Material.DIAMOND, player.getInventory().getItem(0).getType());
        assertTrue(player.isOnline());
    }
}
