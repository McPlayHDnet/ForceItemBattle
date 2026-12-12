package forceitembattle.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class CustomMaterialsTest {

    @Test
    void vanillaMaterialsGetTheirTitleCasedName() {
        assertEquals("Stone", CustomMaterials.nameOf(Material.STONE));
        assertEquals("Redstone Block", CustomMaterials.nameOf(Material.REDSTONE_BLOCK));
    }

    @Test
    void ourOwnItemsKeepTheirCustomName() {
        assertEquals("Wheel of Fortune", CustomMaterials.nameOf(Material.NETHER_STAR));
        assertEquals("Antimatter Locator", CustomMaterials.nameOf(Material.KNOWLEDGE_BOOK));
    }

    @Test
    void idOfFallsBackToTheLowercasedMaterialName() {
        assertEquals("stone", CustomMaterials.idOf(Material.STONE));
        assertEquals("wheel_of_fortune", CustomMaterials.idOf(Material.NETHER_STAR));
    }

    @Test
    void wikiSlugsUseUnderscoresAndTitleCase() {
        assertEquals("Stone", CustomMaterials.wikiSlugOf(Material.STONE));
        assertEquals("Redstone_Block", CustomMaterials.wikiSlugOf(Material.REDSTONE_BLOCK));
    }

    /** minecraft.wiki lowercases these joining words. */
    @Test
    void joiningWordsAreLowercasedInWikiSlugs() {
        assertEquals("Heart_of_the_Sea", CustomMaterials.wikiSlugOf(Material.HEART_OF_THE_SEA));
        assertEquals("Carrot_on_a_Stick", CustomMaterials.wikiSlugOf(Material.CARROT_ON_A_STICK));
        assertEquals("Totem_of_Undying", CustomMaterials.wikiSlugOf(Material.TOTEM_OF_UNDYING));
        assertEquals("Flint_and_Steel", CustomMaterials.wikiSlugOf(Material.FLINT_AND_STEEL));
    }

    /** Regression: a substring replace mangled these ("a" matched Axe/Apple/Andesite, "with" matched Wither). */
    @Test
    void joiningWordsAreOnlyLoweredWhenTheyAreWholeWords() {
        assertEquals("Stone_Axe", CustomMaterials.wikiSlugOf(Material.STONE_AXE));
        assertEquals("Golden_Apple", CustomMaterials.wikiSlugOf(Material.GOLDEN_APPLE));
        assertEquals("Polished_Andesite", CustomMaterials.wikiSlugOf(Material.POLISHED_ANDESITE));
        assertEquals("Potted_Wither_Rose", CustomMaterials.wikiSlugOf(Material.POTTED_WITHER_ROSE));
        assertEquals("Diamond_Horse_Armor", CustomMaterials.wikiSlugOf(Material.DIAMOND_HORSE_ARMOR));
        assertEquals("Budding_Amethyst", CustomMaterials.wikiSlugOf(Material.BUDDING_AMETHYST));
    }

    @Test
    void aLeadingJoiningWordIsNotLowered() {
        assertEquals("Andesite", CustomMaterials.wikiSlugOf(Material.ANDESITE));
        assertEquals("Acacia_Boat", CustomMaterials.wikiSlugOf(Material.ACACIA_BOAT));
    }

    @Test
    void noMaterialProducesAnUnexpectedlyLowercasedWord() {
        java.util.List<String> bad = java.util.Arrays.stream(Material.values())
                .map(CustomMaterials::wikiSlugOf)
                .filter(slug -> {
                    String[] parts = slug.split("_");
                    for (int i = 0; i < parts.length; i++) {
                        if (parts[i].isEmpty()) {
                            continue;
                        }
                        boolean lower = Character.isLowerCase(parts[i].charAt(0));
                        boolean allowed = i > 0 && java.util.Set.of("and", "with", "of", "on", "a", "the")
                                .contains(parts[i]);
                        if (lower && !allowed) {
                            return true;
                        }
                    }
                    return false;
                })
                .toList();

        org.junit.jupiter.api.Assertions.assertTrue(bad.isEmpty(),
                "slugs with an unexpectedly lowercased word: " + bad);
    }
}
