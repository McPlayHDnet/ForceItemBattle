package forceitembattle.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import forceitembattle.manager.Gamemanager;
import forceitembattle.model.ForceItemPlayer;
import forceitembattle.model.GameItems;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

// On death, PlayerLifecycleListener filters drops with GameItems::isJoker / isBackpack, so a recogniser that stops
// matching the builder makes players lose their jokers and backpack.
class GameItemsTest {

    private ServerMock server;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ForceItemPlayer participant(String name) {
        PlayerMock player = this.server.addPlayer(name);
        return new ForceItemPlayer(player, Material.DIRT, 0, 0);
    }

    @Test
    void aJokerStackCarriesTheRequestedAmount() {
        assertEquals(3, GameItems.jokers(3).getAmount());
    }

    /** The pair the death handler depends on agreeing. */
    @Test
    void aBuiltJokerIsRecognisedAsOne() {
        assertTrue(GameItems.isJoker(GameItems.jokers(1)));
    }

    @Test
    void anOrdinaryItemIsNotAJoker() {
        assertFalse(GameItems.isJoker(new ItemStack(Material.DIAMOND)));
    }

    @Test
    void aBuiltBackpackIsRecognisedAsOne() {
        ItemStack backpack = GameItems.backpack(participant("Understudy1"));

        assertTrue(GameItems.isBackpack(backpack));
    }

    /** An ordinary bundle can be a force item and must not be mistaken for the backpack. */
    @Test
    void aPlainBundleIsNotABackpack() {
        assertFalse(GameItems.isBackpack(new ItemStack(Material.BUNDLE)));
    }

    @Test
    void anOrdinaryItemIsNotABackpack() {
        assertFalse(GameItems.isBackpack(new ItemStack(Material.DIAMOND)));
    }

    @Test
    void deathDropsKeepLootAndRemoveTheGameItems() {
        List<ItemStack> drops = new ArrayList<>(List.of(
                new ItemStack(Material.DIAMOND),
                GameItems.jokers(2),
                GameItems.backpack(participant("Understudy1")),
                new ItemStack(Material.COBBLESTONE)));

        drops.removeIf(GameItems::isJoker);
        drops.removeIf(GameItems::isBackpack);

        assertEquals(2, drops.size());
        assertTrue(drops.stream().anyMatch(s -> s.getType() == Material.DIAMOND));
        assertTrue(drops.stream().anyMatch(s -> s.getType() == Material.COBBLESTONE));
    }
}
