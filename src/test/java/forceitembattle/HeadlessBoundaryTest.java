package forceitembattle;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** The Mockito-only boundary: Material and Bukkit interfaces work without a server, ItemStack's constructor does not. */
class HeadlessBoundaryTest {

    @Test
    void materialEnumInitialisesHeadless() {
        assertNotNull(Material.STONE);
        assertTrue(Material.values().length > 100);
    }

    /** If this stops throwing, the boundary moved; delete this test. */
    @Test
    void itemStackStillNeedsARunningServer() {
        assertThrows(Throwable.class, () -> new org.bukkit.inventory.ItemStack(Material.STONE));
    }

    /** Sound resolves only because MockBukkit puts the plain Paper API on the test classpath. */
    @Test
    void aRegistryBackedEnumConstantIsNowReachable() {
        assertNotNull(org.bukkit.Sound.BLOCK_BEACON_ACTIVATE);
    }

    /** Only the ItemStack constructor needs a server; a mocked stack is fine. */
    @Test
    void anItemStackCanStillBeMocked() {
        org.bukkit.inventory.ItemStack stack =
                org.mockito.Mockito.mock(org.bukkit.inventory.ItemStack.class);
        org.mockito.Mockito.when(stack.getType()).thenReturn(Material.STONE);

        assertNotNull(stack.getType());
    }
}
