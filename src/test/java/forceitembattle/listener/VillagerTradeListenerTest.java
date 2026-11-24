package forceitembattle.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import forceitembattle.model.CustomMaterials;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Villager;
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.event.entity.VillagerCareerChangeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.VillagerMock;

// Every handler defers by a tick so vanilla finishes writing the offer list first; ListenerTestBase#tick drives that.
// The cartographer roll is a 30% ThreadLocalRandom draw, so only the either-way invariants are asserted.
class VillagerTradeListenerTest extends ListenerTestBase {

    private VillagerTradeListener listener;
    private Plugin plugin;

    @BeforeEach
    void setUpListener() {
        this.plugin = MockBukkit.createMockPlugin("fib");
        this.listener = new VillagerTradeListener(this.plugin);
    }

    private NamespacedKey rolledKey() {
        return new NamespacedKey(this.plugin, "cartographer_trade_rolled");
    }

    private VillagerMock villager(Villager.Profession profession, int level) {
        VillagerMock villager = new VillagerMock(this.server, java.util.UUID.randomUUID());
        villager.setProfession(profession);
        villager.setVillagerLevel(level);
        return villager;
    }

    /** One ordinary offer, so the list is not empty: an empty list means "not generated yet". */
    private static MerchantRecipe someVanillaOffer() {
        MerchantRecipe recipe = new MerchantRecipe(new ItemStack(Material.MAP), 4);
        recipe.addIngredient(new ItemStack(Material.EMERALD, 1));
        return recipe;
    }

    private static void giveVanillaOffers(VillagerMock villager) {
        List<MerchantRecipe> offers = new ArrayList<>();
        offers.add(someVanillaOffer());
        villager.setRecipes(offers);
    }

    private static boolean offersEyeOfAntimatter(Villager villager) {
        return villager.getRecipes().stream()
                .anyMatch(recipe -> CustomMaterials.EYE_OF_ANTIMATTER.matches(recipe.getResult()));
    }

    @Nested
    class Cleric {

        private void acquireTrade(VillagerMock villager) {
            listener.onAcquireTrade(new VillagerAcquireTradeEvent(villager, someVanillaOffer()));
        }

        @Test
        @DisplayName("an apprentice cleric gains the Eye of Antimatter offer")
        void anApprenticeClericGainsTheOffer() {
            VillagerMock cleric = villager(Villager.Profession.CLERIC, 2);
            giveVanillaOffers(cleric);

            acquireTrade(cleric);
            tick(2L);

            assertTrue(offersEyeOfAntimatter(cleric));
        }

        @Test
        void andItIsTheLastOffer() {
            VillagerMock cleric = villager(Villager.Profession.CLERIC, 2);
            giveVanillaOffers(cleric);

            acquireTrade(cleric);
            tick(2L);

            List<MerchantRecipe> offers = cleric.getRecipes();
            assertTrue(CustomMaterials.EYE_OF_ANTIMATTER.matches(offers.getLast().getResult()));
        }

        @Test
        void aNoviceClericDoesNot() {
            VillagerMock cleric = villager(Villager.Profession.CLERIC, 1);
            giveVanillaOffers(cleric);

            acquireTrade(cleric);
            tick(2L);

            assertFalse(offersEyeOfAntimatter(cleric), "the offer starts at apprentice");
        }

        /** Presence is read off the offer list, not a marker, because a cured or re-professioned villager regenerates trades. */
        @Test
        void runningTwiceDoesNotDuplicateTheOffer() {
            VillagerMock cleric = villager(Villager.Profession.CLERIC, 2);
            giveVanillaOffers(cleric);

            acquireTrade(cleric);
            tick(2L);
            acquireTrade(cleric);
            tick(2L);

            long count = cleric.getRecipes().stream()
                    .filter(recipe -> CustomMaterials.EYE_OF_ANTIMATTER.matches(recipe.getResult()))
                    .count();
            assertEquals(1, count);
        }

        @Test
        void anotherProfessionIsIgnored() {
            VillagerMock farmer = villager(Villager.Profession.FARMER, 5);
            giveVanillaOffers(farmer);

            acquireTrade(farmer);
            tick(2L);

            assertFalse(offersEyeOfAntimatter(farmer));
        }

        @Test
        void nothingHappensUntilTheNextTick() {
            VillagerMock cleric = villager(Villager.Profession.CLERIC, 2);
            giveVanillaOffers(cleric);

            acquireTrade(cleric);

            assertFalse(offersEyeOfAntimatter(cleric),
                    "the offer is appended a tick later, after vanilla has written its list");
        }
    }

    @Nested
    class Cartographer {

        private void changeCareer(VillagerMock villager) {
            listener.onCareerChange(new VillagerCareerChangeEvent(
                    villager, villager.getProfession(), VillagerCareerChangeEvent.ChangeReason.EMPLOYED));
        }

        private boolean rolled(VillagerMock villager) {
            return villager.getPersistentDataContainer().has(rolledKey(), PersistentDataType.BYTE);
        }

        /** Without the marker, a cartographer that lost the roll would be re-rolled on every chunk load until it won. */
        @Test
        @DisplayName("is marked as decided whether the roll won or lost")
        void isMarkedDecidedEitherWay() {
            VillagerMock cartographer = villager(Villager.Profession.CARTOGRAPHER, 1);
            giveVanillaOffers(cartographer);

            changeCareer(cartographer);
            tick(2L);

            assertTrue(rolled(cartographer));
        }

        /** No offers yet means vanilla has not generated them; a later load retries. */
        @Test
        void isNotMarkedWhileItStillHasNoOffers() {
            VillagerMock cartographer = villager(Villager.Profession.CARTOGRAPHER, 1);
            cartographer.setRecipes(new ArrayList<>());

            changeCareer(cartographer);
            tick(2L);

            assertFalse(rolled(cartographer), "an undecided villager must stay eligible for a retry");
        }

        @Test
        void anotherProfessionIsNeverRolled() {
            VillagerMock farmer = villager(Villager.Profession.FARMER, 1);
            giveVanillaOffers(farmer);

            changeCareer(farmer);
            tick(2L);

            assertFalse(rolled(farmer));
        }
    }
}
