package forceitembattle.manager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.bukkit.plugin.java.JavaPlugin;
import forceitembattle.model.RoundClock;
import forceitembattle.settings.GameSetting;
import forceitembattle.settings.GameSettings;
import forceitembattle.settings.QuickieMode;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A material handed out from outside the pool is a force item the player cannot obtain; the only way out is a joker. */
class ItemRollTest {

    private static final int DRAWS = 300;

    private GameSettings settings;
    private RoundClock clock;
    private ItemDifficultiesManager items;

    @BeforeEach
    void setUp() {
        JavaPlugin plugin = mock(JavaPlugin.class);
        when(plugin.getConfig()).thenReturn(new YamlConfiguration());
        this.settings = mock(GameSettings.class);
        this.clock = new RoundClock();

        when(this.settings.getQuickieMode()).thenReturn(QuickieMode.DISABLED);
        allow(GameSetting.HARD, true);
        allow(GameSetting.EXTREME, true);
        allow(GameSetting.END, true);

        this.items = new ItemDifficultiesManager(plugin, this.clock, this.settings);
        this.items.enable();
    }

    private void allow(GameSetting setting, boolean enabled) {
        when(this.settings.isSettingEnabled(setting)).thenReturn(enabled);
    }

    private void clock(int durationMinutes, int elapsedMinutes) {
        this.items.configureUnlockSchedule(durationMinutes);
        this.clock.startRound(durationMinutes * 60);
        this.clock.setSecondsLeft((durationMinutes - elapsedMinutes) * 60);
    }

    @Test
    void anOrdinaryDrawIsAlwaysFromTheAvailablePool() {
        clock(60, 30);
        Set<Material> available = Set.copyOf(this.items.getAvailableItems());

        for (int i = 0; i < DRAWS; i++) {
            Material drawn = this.items.generateRandomMaterial();
            assertTrue(available.contains(drawn), drawn + " is not in the available pool");
        }
    }

    @Test
    void aSeededDrawIsAlsoAlwaysFromTheAvailablePool() {
        clock(60, 30);
        Set<Material> available = Set.copyOf(this.items.getAvailableItems());

        for (int i = 0; i < DRAWS; i++) {
            Material drawn = this.items.generateSeededRandomMaterial();
            assertTrue(available.contains(drawn), drawn + " is not in the available pool");
        }
    }

    @Test
    void nothingFromAClosedPoolIsEverDrawn() {
        clock(60, 0);
        Set<Material> open = Set.copyOf(this.items.getAvailableItems());
        List<Material> late = this.items.getItemsByState(ItemDifficultiesManager.State.LATE);

        assertFalse(late.isEmpty(), "the fixture assumes a non-empty LATE pool");

        for (int i = 0; i < DRAWS; i++) {
            Material drawn = this.items.generateRandomMaterial();
            assertTrue(open.contains(drawn));
            assertFalse(late.contains(drawn), drawn + " is LATE but the round just started");
        }
    }

    @Test
    void aDisabledSettingRemovesItemsFromTheDrawAndNotJustTheListing() {
        allow(GameSetting.HARD, false);
        clock(60, 59);
        Set<Material> nether = Set.copyOf(this.items.getNetherItems());

        assertFalse(nether.isEmpty(), "the fixture assumes a non-empty nether set");

        for (int i = 0; i < DRAWS; i++) {
            Material drawn = this.items.generateRandomMaterial();
            assertFalse(nether.contains(drawn), drawn + " is a nether item but HARD is off");
        }
    }

    /** EXTREME items can be drawn but are excluded from the catalogue, or the collection achievement would be unwinnable. */
    @Test
    void theCollectionCatalogueExcludesExtremeItems() {
        Set<Material> collectable = this.items.getCollectableItems();
        List<Material> extreme = this.items.getExtremeItems();

        assertFalse(extreme.isEmpty(), "the fixture assumes EXTREME items exist");
        for (Material material : extreme) {
            assertFalse(collectable.contains(material),
                    material + " is EXTREME and must not be required for the collection");
        }
    }

    @Test
    void theCollectionCatalogueIsOtherwiseEverythingRegistered() {
        Set<Material> all = this.items.getAllItems();
        Set<Material> collectable = this.items.getCollectableItems();
        Set<Material> extreme = Set.copyOf(this.items.getExtremeItems());

        assertEquals(all.size() - extreme.size(), collectable.size(),
                "the catalogue is every registered item minus exactly the EXTREME ones");
    }

    @Test
    void everyRegisteredItemHasAState() {
        for (Material material : this.items.getAllItems()) {
            assertTrue(this.items.getState(material) != null,
                    material + " is registered but belongs to no pool");
        }
    }
}
