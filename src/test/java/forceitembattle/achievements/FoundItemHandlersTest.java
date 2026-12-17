package forceitembattle.achievements;

import static forceitembattle.achievements.Finds.backToBack;
import static forceitembattle.achievements.Finds.found;
import static forceitembattle.achievements.Finds.participant;
import static forceitembattle.achievements.Finds.skipped;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import forceitembattle.achievements.handlers.CounterAchievementHandler;
import forceitembattle.achievements.handlers.CountingAchievementHandler;
import forceitembattle.achievements.handlers.RepeatItemAchievementHandler;
import forceitembattle.achievements.handlers.SameItemBackToBackAchievementHandler;
import forceitembattle.achievements.handlers.SkipAchievementHandler;
import forceitembattle.achievements.handlers.TallyAchievementHandler;
import forceitembattle.achievements.progress.CounterAchievementProgress;
import forceitembattle.achievements.progress.ItemFrequencyAchievementProgress;
import forceitembattle.achievements.progress.SameItemBackToBackAchievementProgress;
import forceitembattle.achievements.progress.SimpleAchievementProgress;
import forceitembattle.achievements.progress.SkipAchievementProgress;
import forceitembattle.model.Dimension;
import forceitembattle.model.ForceItemPlayer;
import org.bukkit.Material;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FoundItemHandlersTest {

    @Nested
    class BackToBackCount {

        @Test
        void countsOnlyBackToBacks() {
            ForceItemPlayer alice = participant("a");
            CountingAchievementHandler handler = CountingAchievementHandler.backToBacks(2);
            SimpleAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(found(alice, Material.DIRT), progress, alice, world));
            assertFalse(handler.check(backToBack(alice, Material.STONE), progress, alice, world));
            assertTrue(handler.check(backToBack(alice, Material.OAK_LOG), progress, alice, world));
        }

        /** A plain find does not reset the tally: this counts back-to-backs, it does not chain them. */
        @Test
        void anOrdinaryFindDoesNotResetTheTally() {
            ForceItemPlayer alice = participant("a");
            CountingAchievementHandler handler = CountingAchievementHandler.backToBacks(2);
            SimpleAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(backToBack(alice, Material.DIRT), progress, alice, world));
            assertFalse(handler.check(found(alice, Material.STONE), progress, alice, world));
            assertTrue(handler.check(backToBack(alice, Material.OAK_LOG), progress, alice, world),
                    "the interruption is not a reset here, unlike the consecutive handlers");
        }
    }

    @Nested
    class ConsecutiveStone {

        @Test
        void countsAnUnbrokenRunOfStoneTypes() {
            ForceItemPlayer alice = participant("a");
            CounterAchievementHandler handler = CounterAchievementHandler.stoneRun(2);
            CounterAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(found(alice, Material.STONE), progress, alice, world));
            assertTrue(handler.check(found(alice, Material.COBBLESTONE), progress, alice, world));
        }

        @Test
        void aNonStoneItemBreaksTheRun() {
            ForceItemPlayer alice = participant("a");
            CounterAchievementHandler handler = CounterAchievementHandler.stoneRun(2);
            CounterAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(found(alice, Material.STONE), progress, alice, world));
            assertFalse(handler.check(found(alice, Material.DIRT), progress, alice, world));
            assertFalse(handler.check(found(alice, Material.COBBLESTONE), progress, alice, world),
                    "the run restarted, so one stone is not yet two");
        }

        @Test
        void aSkipBreaksTheRun() {
            ForceItemPlayer alice = participant("a");
            CounterAchievementHandler handler = CounterAchievementHandler.stoneRun(2);
            CounterAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(found(alice, Material.STONE), progress, alice, world));
            assertFalse(handler.check(skipped(alice, Material.STONE), progress, alice, world));
            assertFalse(handler.check(found(alice, Material.COBBLESTONE), progress, alice, world));
        }
    }

    @Nested
    class RepeatItem {

        @Test
        void countsPerMaterialRatherThanInTotal() {
            ForceItemPlayer alice = participant("a");
            RepeatItemAchievementHandler handler = new RepeatItemAchievementHandler(2);
            ItemFrequencyAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(found(alice, Material.DIRT), progress, alice, world));
            assertFalse(handler.check(found(alice, Material.STONE), progress, alice, world),
                    "a different material has its own tally");
            assertTrue(handler.check(found(alice, Material.DIRT), progress, alice, world));
        }

        /** No skip check here — being handed the same item twice counts however it arrived. */
        @Test
        void aSkippedItemStillCounts() {
            ForceItemPlayer alice = participant("a");
            RepeatItemAchievementHandler handler = new RepeatItemAchievementHandler(2);
            ItemFrequencyAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(skipped(alice, Material.DIRT), progress, alice, world));
            assertTrue(handler.check(found(alice, Material.DIRT), progress, alice, world));
        }
    }

    @Nested
    class SameItemBackToBack {

        @Test
        void needsTheSameMaterialBackToBackTwice() {
            ForceItemPlayer alice = participant("a");
            SameItemBackToBackAchievementHandler handler = new SameItemBackToBackAchievementHandler(2);
            SameItemBackToBackAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(backToBack(alice, Material.DIRT), progress, alice, world));
            assertTrue(handler.check(backToBack(alice, Material.DIRT), progress, alice, world));
        }

        @Test
        void aBackToBackOnAnotherMaterialStartsAFreshRun() {
            ForceItemPlayer alice = participant("a");
            SameItemBackToBackAchievementHandler handler = new SameItemBackToBackAchievementHandler(2);
            SameItemBackToBackAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(backToBack(alice, Material.DIRT), progress, alice, world));
            assertFalse(handler.check(backToBack(alice, Material.STONE), progress, alice, world));
            assertTrue(handler.check(backToBack(alice, Material.STONE), progress, alice, world));
        }

        @Test
        void anOrdinaryFindBreaksTheChain() {
            ForceItemPlayer alice = participant("a");
            SameItemBackToBackAchievementHandler handler = new SameItemBackToBackAchievementHandler(2);
            SameItemBackToBackAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(backToBack(alice, Material.DIRT), progress, alice, world));
            assertFalse(handler.check(found(alice, Material.DIRT), progress, alice, world));
            assertFalse(handler.check(backToBack(alice, Material.DIRT), progress, alice, world));
        }
    }

    @Nested
    class Counter {

        @Test
        void aPlainCounterCountsEveryFind() {
            ForceItemPlayer alice = participant("a");
            CounterAchievementHandler handler = new CounterAchievementHandler(2, false, null);
            CounterAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(found(alice, Material.DIRT), progress, alice, world));
            assertTrue(handler.check(found(alice, Material.STONE), progress, alice, world));
        }

        @Test
        void aDimensionCounterOnlyCountsThatDimensionsItems() {
            ForceItemPlayer alice = participant("a");
            CounterAchievementHandler handler =
                    new CounterAchievementHandler(1, false, Dimension.NETHER);
            FakeAchievementWorld world = new FakeAchievementWorld()
                    .itemsIn(Dimension.NETHER, Material.NETHERRACK);

            assertFalse(handler.check(found(alice, Material.DIRT), handler.createProgress(), alice, world),
                    "an overworld item does not count toward a nether achievement");
            assertTrue(handler.check(found(alice, Material.NETHERRACK), handler.createProgress(), alice, world));
        }

        @Test
        void aConsecutiveCounterIsResetByASkip() {
            ForceItemPlayer alice = participant("a");
            CounterAchievementHandler handler = new CounterAchievementHandler(2, true, null);
            CounterAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(found(alice, Material.DIRT), progress, alice, world));
            assertFalse(handler.check(skipped(alice, Material.STONE), progress, alice, world));
            assertFalse(handler.check(found(alice, Material.OAK_LOG), progress, alice, world));
        }
    }

    @Nested
    class Skips {

        @Test
        void countsSkipsToTheTarget() {
            ForceItemPlayer alice = participant("a");
            SkipAchievementHandler handler = new SkipAchievementHandler(2, false, 0);
            SkipAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld().clock(5400, 5400);

            assertFalse(handler.check(skipped(alice, Material.DIRT), progress, alice, world));
            assertTrue(handler.check(skipped(alice, Material.STONE), progress, alice, world));
        }

        @Test
        void aFindBreaksAConsecutiveSkipRun() {
            ForceItemPlayer alice = participant("a");
            SkipAchievementHandler handler = new SkipAchievementHandler(2, true, 0);
            SkipAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld().clock(5400, 5400);

            assertFalse(handler.check(skipped(alice, Material.DIRT), progress, alice, world));
            assertFalse(handler.check(found(alice, Material.STONE), progress, alice, world));
            assertFalse(handler.check(skipped(alice, Material.OAK_LOG), progress, alice, world));
        }

        @Test
        void aWindowedSkipCountsOnlyInsideItsWindow() {
            ForceItemPlayer alice = participant("a");
            SkipAchievementHandler handler = new SkipAchievementHandler(1, false, 10);
            SkipAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld().clock(5400, 5400);

            // First event anchors the marker and cannot itself count.
            assertFalse(handler.check(skipped(alice, Material.DIRT), progress, alice, world));

            world.secondsLeft(5395);
            assertTrue(handler.check(skipped(alice, Material.STONE), progress, alice, world),
                    "five seconds after the last item, inside a ten-second window");
        }

        @Test
        void aWindowedSkipOutsideItsWindowDoesNotCount() {
            ForceItemPlayer alice = participant("a");
            SkipAchievementHandler handler = new SkipAchievementHandler(1, false, 10);
            SkipAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld().clock(5400, 5400);

            assertFalse(handler.check(skipped(alice, Material.DIRT), progress, alice, world));

            world.secondsLeft(5380);
            assertFalse(handler.check(skipped(alice, Material.STONE), progress, alice, world),
                    "twenty seconds is outside a ten-second window");
        }
    }

    /** These two only accumulate for the game-end pass, so never granting mid-round is correct. */
    @Nested
    class EvaluatedAtGameEnd {

        @Test
        void noBackToBackAccumulatesButNeverGrants() {
            ForceItemPlayer alice = participant("a");
            TallyAchievementHandler handler = TallyAchievementHandler.noBackToBacks();
            SimpleAchievementProgress progress = handler.createProgress();
            FakeAchievementWorld world = new FakeAchievementWorld();

            assertFalse(handler.check(backToBack(alice, Material.DIRT), progress, alice, world));
            assertFalse(handler.check(backToBack(alice, Material.STONE), progress, alice, world));
            assertTrue(progress.count >= 2, "the tally is what the game-end pass reads");
        }
    }
}
