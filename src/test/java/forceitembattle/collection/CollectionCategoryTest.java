package forceitembattle.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import forceitembattle.model.CustomMaterials;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

// categoryOf returns the first match, so order matters: OTHER must stay last and the UTILITY catch-all just before it.
class CollectionCategoryTest {

    @Test
    void otherIsLast() {
        CollectionCategory[] values = CollectionCategory.values();

        assertSame(CollectionCategory.OTHER, values[values.length - 1],
                "OTHER is the fallback; anything declared after it can never be reached");
    }

    @Test
    void theUtilityCatchAllSitsJustBeforeOther() {
        CollectionCategory[] values = CollectionCategory.values();

        assertSame(CollectionCategory.UTILITY, values[values.length - 3],
                "UTILITY is a late catch-all and must not shadow the specific categories");
        assertSame(CollectionCategory.CUSTOM_ITEMS, values[values.length - 2]);
    }

    /** Legacy materials are skipped: they need {@code Bukkit.getUnsafe()} and the register table contains none. */
    @Test
    void everyMaterialGetsACategory() {
        for (Material material : Material.values()) {
            if (material.isLegacy()) {
                continue;
            }
            assertNotNull(CollectionCategory.categoryOf(material), material + " has no category");
        }
    }

    /** A category fully shadowed by earlier predicates renders as an empty page. */
    @Test
    void everyCategoryIsReachableBySomeMaterial() {
        Map<CollectionCategory, Material> firstMatch = new EnumMap<>(CollectionCategory.class);
        for (Material material : Material.values()) {
            if (material.isLegacy()) {
                continue;
            }
            firstMatch.putIfAbsent(CollectionCategory.categoryOf(material), material);
        }

        Set<CollectionCategory> unreachable = EnumSet.allOf(CollectionCategory.class);
        unreachable.removeAll(firstMatch.keySet());

        assertTrue(unreachable.isEmpty(),
                "these categories are shadowed by an earlier one and would render empty: " + unreachable);
    }

    /** Checked explicitly because {@code CUSTOM_ITEMS} is declared late so it renders last in the book. */
    @Test
    void aCustomItemBeatsItsBaseMaterialsCategory() {
        for (CustomMaterials custom : CustomMaterials.values()) {
            Material base = custom.getMaterial();
            if (CustomMaterials.byMaterial(base) == null) {
                continue; // shares its material with a pool item -- see the test below
            }
            assertSame(CollectionCategory.CUSTOM_ITEMS, CollectionCategory.categoryOf(base),
                    custom + " should be filed under custom items, not under " + base);
        }
    }

    /** Two custom items share their material with a real force item, so the base material keeps its own category. */
    @Test
    void anItemSharingItsMaterialWithAPoolItemKeepsItsOwnCategory() {
        assertSame(null, CustomMaterials.byMaterial(Material.BRUSH),
                "a brush is a force item in its own right");
        assertNotSame(CollectionCategory.CUSTOM_ITEMS,
                CollectionCategory.categoryOf(Material.BRUSH));
        assertNotSame(CollectionCategory.CUSTOM_ITEMS,
                CollectionCategory.categoryOf(Material.TOTEM_OF_UNDYING));
    }

    @Test
    void musicDiscsAreTheirOwnCategory() {
        assertEquals(CollectionCategory.MUSIC_DISCS,
                CollectionCategory.categoryOf(Material.MUSIC_DISC_CAT));
    }

    @Test
    void potterySherdsAreTheirOwnCategory() {
        assertEquals(CollectionCategory.POTTERY_SHERDS,
                CollectionCategory.categoryOf(Material.ANGLER_POTTERY_SHERD));
    }

    @Test
    void dyesAreTheirOwnCategory() {
        assertEquals(CollectionCategory.DYES, CollectionCategory.categoryOf(Material.LIME_DYE));
    }

    /** A bucket is utility, not "the liquid it holds" — the case the late catch-all exists for. */
    @Test
    void aBucketIsUtility() {
        assertEquals(CollectionCategory.UTILITY, CollectionCategory.categoryOf(Material.BUCKET));
    }

    @Test
    void theSulfurCubeBucketIsUtilityWhileSulfurBlocksAreStone() {
        assertEquals(CollectionCategory.UTILITY, CollectionCategory.categoryOf(Material.SULFUR_CUBE_BUCKET));
        assertEquals(CollectionCategory.STONE, CollectionCategory.categoryOf(Material.SULFUR_BRICKS));
        assertEquals(CollectionCategory.STONE, CollectionCategory.categoryOf(Material.POTENT_SULFUR));
    }

    @Test
    void everyCategoryHasADisplayNameAndAHead() {
        for (CollectionCategory category : CollectionCategory.values()) {
            assertNotNull(category.getDisplayName(), category + " needs a display name");
            assertTrue(category.getDisplayName().length() > 0);
            assertNotNull(category.getHeadTexture(), category + " needs a head texture");
        }
    }

    /** Maps must beat two earlier claims: Utility takes {@code MAP}, and Wood takes "JUNGLE". */
    @Test
    void explorerMapsAreTheirOwnCategory() {
        assertCategory(CollectionCategory.MAPS,
                Material.MAP, Material.FILLED_MAP, Material.BURIED_TREASURE_MAP,
                Material.WOODLAND_MANSION_MAP, Material.PLAINS_VILLAGE_MAP,
                Material.ABANDONED_CAMP_MAP, Material.JUNGLE_PYRAMID_MAP);
    }

    /** The variants carry _WOOL as an infix, not a suffix, and cushions carry it not at all. */
    @Test
    void woolVariantsAndCushionsAreFabric() {
        assertCategory(CollectionCategory.WOOL_AND_FABRIC,
                Material.RED_WOOL, Material.RED_WOOL_SLAB, Material.RED_WOOL_STAIRS,
                Material.RED_CUSHION, Material.STRAW_BED);
    }

    /** Without POPLAR in {@code WOOD_TYPES} the button and pressure plate fall through to Redstone. */
    @Test
    void poplarIsWood() {
        assertCategory(CollectionCategory.WOOD,
                Material.POPLAR_LOG, Material.POPLAR_PLANKS, Material.POPLAR_DOOR,
                Material.POPLAR_BUTTON, Material.POPLAR_PRESSURE_PLATE, Material.POPLAR_SHELF,
                Material.STRIPPED_POPLAR_WOOD, Material.POPLAR_BOAT);
        assertEquals("POPLAR", MaterialCategory.getWoodCategory("POPLAR_LOG"));
    }

    /** Leaves and saplings stay plants whatever wood they belong to — Flowers is declared before Wood. */
    @Test
    void poplarLeavesAndSaplingsStayPlants() {
        assertCategory(CollectionCategory.FLOWERS_AND_PLANTS,
                Material.POPLAR_SAPLING, Material.RED_POPLAR_LEAVES, Material.ORANGE_POPLAR_LEAVES,
                Material.YELLOW_POPLAR_LEAVES, Material.RED_SHRUB, Material.SHELF_MUSHROOM);
    }

    @Test
    void concreteVariantsStayWithConcrete() {
        assertCategory(CollectionCategory.CLAY_BLOCKS,
                Material.CYAN_CONCRETE, Material.CYAN_CONCRETE_SLAB, Material.CYAN_CONCRETE_STAIRS);
    }

    private static void assertCategory(CollectionCategory expected, Material... materials) {
        for (Material material : materials) {
            assertEquals(expected, CollectionCategory.categoryOf(material), material.name());
        }
    }
}
