package forceitembattle.achievements;

import static forceitembattle.achievements.Finds.mockPlayer;
import static forceitembattle.achievements.Finds.participant;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import forceitembattle.achievements.handlers.CountingAchievementHandler;
import forceitembattle.achievements.handlers.TallyAchievementHandler;
import forceitembattle.achievements.handlers.WheelOfFortuneAchievementHandler;
import forceitembattle.achievements.progress.SimpleAchievementProgress;
import forceitembattle.event.AntimatterTeleporterUseEvent;
import forceitembattle.event.WheelOfFortuneWinEvent;
import forceitembattle.model.ForceItemPlayer;
import io.papermc.paper.event.player.PlayerPurchaseEvent;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EventHandlersTest {

    /** Built before any {@code when(...)} that consumes it: Mockito rejects a mock created inside a stubbing argument. */
    private static ItemStack stack(Material material) {
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(material);
        return item;
    }

    @Nested
    class WheelOfFortune {

        @Test
        void winningYourOwnForceItemCounts() {
            ForceItemPlayer alice = participant("a");
            alice.scoreOwner().startRound(Material.DIAMOND, Material.STONE, 0L);
            WheelOfFortuneAchievementHandler handler = new WheelOfFortuneAchievementHandler();

            assertTrue(handler.check(new WheelOfFortuneWinEvent(alice.player(), Material.DIAMOND),
                    handler.createProgress(), alice, new FakeAchievementWorld()));
        }

        @Test
        void winningSomethingElseDoesNot() {
            ForceItemPlayer alice = participant("a");
            alice.scoreOwner().startRound(Material.DIAMOND, Material.STONE, 0L);
            WheelOfFortuneAchievementHandler handler = new WheelOfFortuneAchievementHandler();

            assertFalse(handler.check(new WheelOfFortuneWinEvent(alice.player(), Material.DIRT),
                    handler.createProgress(), alice, new FakeAchievementWorld()));
        }

        @Test
        void theUsesCounterCountsEverySpin() {
            ForceItemPlayer alice = participant("a");
            CountingAchievementHandler handler = CountingAchievementHandler.wheelsOfFortune(2);
            SimpleAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(new WheelOfFortuneWinEvent(alice.player(), Material.DIRT),
                    progress, alice, world));
            assertTrue(handler.check(new WheelOfFortuneWinEvent(alice.player(), Material.STONE),
                    progress, alice, world));
        }
    }

    @Nested
    class AntimatterTeleporter {

        @Test
        void onlyANewTeleporterCounts() {
            ForceItemPlayer alice = participant("a");
            CountingAchievementHandler handler =
                    CountingAchievementHandler.newAntimatterTeleporters(1);
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(new AntimatterTeleporterUseEvent(alice.player(), false),
                    handler.createProgress(), alice, world));
            assertTrue(handler.check(new AntimatterTeleporterUseEvent(alice.player(), true),
                    handler.createProgress(), alice, world));
        }

        @Test
        void theAbstinenceCounterCountsEveryUseAndNeverGrants() {
            ForceItemPlayer alice = participant("a");
            TallyAchievementHandler handler = TallyAchievementHandler.noAntimatterTeleporter();
            SimpleAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(new AntimatterTeleporterUseEvent(alice.player(), false),
                    progress, alice, world));
            assertTrue(progress.count >= 1, "the tally is what the game-end pass reads");
        }
    }

    @Nested
    class RareMobDrops {

        @Test
        void aWitherSkeletonThatDroppedItsSkullCounts() {
            ForceItemPlayer alice = participant("a");
            EntityDeathEvent event = mock(EntityDeathEvent.class);
            when(event.getEntityType()).thenReturn(EntityType.WITHER_SKELETON);
            List<ItemStack> drops = List.of(stack(Material.WITHER_SKELETON_SKULL));
            when(event.getDrops()).thenReturn(drops);

            CountingAchievementHandler handler = CountingAchievementHandler.rareMobDrops(1);
            assertTrue(handler.check(event, handler.createProgress(), alice, new FakeAchievementWorld()));
        }

        @Test
        void aWitherSkeletonWithNoSkullDoesNot() {
            ForceItemPlayer alice = participant("a");
            EntityDeathEvent event = mock(EntityDeathEvent.class);
            when(event.getEntityType()).thenReturn(EntityType.WITHER_SKELETON);
            List<ItemStack> drops = List.of(stack(Material.BONE));
            when(event.getDrops()).thenReturn(drops);

            CountingAchievementHandler handler = CountingAchievementHandler.rareMobDrops(1);
            assertFalse(handler.check(event, handler.createProgress(), alice, new FakeAchievementWorld()));
        }

        @Test
        void aDrownedThatDroppedATridentCounts() {
            ForceItemPlayer alice = participant("a");
            EntityDeathEvent event = mock(EntityDeathEvent.class);
            when(event.getEntityType()).thenReturn(EntityType.DROWNED);
            List<ItemStack> drops = List.of(stack(Material.TRIDENT));
            when(event.getDrops()).thenReturn(drops);

            CountingAchievementHandler handler = CountingAchievementHandler.rareMobDrops(1);
            assertTrue(handler.check(event, handler.createProgress(), alice, new FakeAchievementWorld()));
        }

        @Test
        void anyOtherMobIsIgnored() {
            ForceItemPlayer alice = participant("a");
            EntityDeathEvent event = mock(EntityDeathEvent.class);
            when(event.getEntityType()).thenReturn(EntityType.ZOMBIE);

            CountingAchievementHandler handler = CountingAchievementHandler.rareMobDrops(1);
            assertFalse(handler.check(event, handler.createProgress(), alice, new FakeAchievementWorld()));
        }
    }

    @Nested
    class Deaths {

        @Test
        void deathsAccumulateAndNeverGrantMidRound() {
            ForceItemPlayer alice = participant("a");
            TallyAchievementHandler handler = TallyAchievementHandler.noDeaths();
            SimpleAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(mock(PlayerDeathEvent.class), progress, alice, world));
            assertFalse(handler.check(mock(PlayerDeathEvent.class), progress, alice, world));
            assertTrue(progress.count >= 2,
                    "CHICOT reads this at game end; the handler itself never grants");
        }
    }

    @Nested
    class Trading {

        @Test
        void aPurchaseFromARoundTraderCounts() {
            ForceItemPlayer alice = participant("a");
            Player player = alice.player();
            PlayerPurchaseEvent event = mock(PlayerPurchaseEvent.class);
            when(event.getPlayer()).thenReturn(player);

            CountingAchievementHandler handler = CountingAchievementHandler.trades(1);
            FakeAchievementWorld world = new FakeAchievementWorld().trading(player.getUniqueId());

            assertTrue(handler.check(event, handler.createProgress(), alice, world));
        }

        @Test
        void aPurchaseFromAnOrdinaryVillagerDoesNot() {
            ForceItemPlayer alice = participant("a");
            PlayerPurchaseEvent event = mock(PlayerPurchaseEvent.class);
            when(event.getPlayer()).thenReturn(alice.player());

            CountingAchievementHandler handler = CountingAchievementHandler.trades(1);

            assertFalse(handler.check(event, handler.createProgress(), alice, new FakeAchievementWorld()),
                    "the world says nobody is mid-trade with a round trader");
        }
    }

    /** The guard is a hand-written {@code instanceof} per handler, so nothing else makes a wrong pairing visible. */
    @Test
    void aHandlerIgnoresAnEventItWasNotWrittenFor() {
        ForceItemPlayer alice = participant("a");
        FakeAchievementWorld world = new FakeAchievementWorld();
        WheelOfFortuneWinEvent wrongEvent = new WheelOfFortuneWinEvent(mockPlayer("b"), Material.DIRT);

        CountingAchievementHandler rareDrop = CountingAchievementHandler.rareMobDrops(1);
        CountingAchievementHandler trading = CountingAchievementHandler.trades(1);

        assertFalse(rareDrop.check(wrongEvent, rareDrop.createProgress(), alice, world));
        assertFalse(trading.check(wrongEvent, trading.createProgress(), alice, world));
    }
}
