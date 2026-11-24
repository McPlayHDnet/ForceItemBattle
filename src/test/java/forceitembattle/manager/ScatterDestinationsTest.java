package forceitembattle.manager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

/** A mocked {@link World} is enough: {@code distanceSquared} only needs both worlds to be the same object. */
class ScatterDestinationsTest {

    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private World world;
    private ScatterDestinations destinations;

    @BeforeEach
    void setUp() {
        world = mock(World.class);
        destinations = new ScatterDestinations(new Random(1234));
    }

    private Location at(double x, double z) {
        return new Location(world, x, 64, z);
    }

    @Nested
    @DisplayName("the antimatter teleporter")
    class Teleporter {

        @Test
        void anUnusedPadHasNoDestinationYet() {
            assertTrue(destinations.existingTeleporterDestination(ALICE, at(0, 0)).isEmpty());
        }

        @Test
        void theSamePadTwiceSendsYouToTheSamePlace() {
            Location destination = at(9_000, 9_000);
            destinations.rememberTeleporter(ALICE, at(0, 0), destination);

            assertSame(destination,
                    destinations.existingTeleporterDestination(ALICE, at(0, 0)).orElseThrow());
        }

        /** Within 25 blocks is the same pad: you never stand on exactly the block you did before. */
        @Test
        void steppingBackOntoThePadFromAFewBlocksAwayStillCounts() {
            Location destination = at(9_000, 9_000);
            destinations.rememberTeleporter(ALICE, at(0, 0), destination);

            assertTrue(destinations.existingTeleporterDestination(ALICE, at(20, 0)).isPresent());
        }

        @Test
        void aDifferentPadIsADifferentPlace() {
            destinations.rememberTeleporter(ALICE, at(0, 0), at(9_000, 9_000));

            assertTrue(destinations.existingTeleporterDestination(ALICE, at(200, 0)).isEmpty());
        }

        @Test
        void anotherPlayersPadIsNotYours() {
            destinations.rememberTeleporter(ALICE, at(0, 0), at(9_000, 9_000));

            assertTrue(destinations.existingTeleporterDestination(BOB, at(0, 0)).isEmpty());
        }

        @Test
        void twoPadsKeepTwoDestinations() {
            Location first = at(9_000, 9_000);
            Location second = at(-9_000, -9_000);
            destinations.rememberTeleporter(ALICE, at(0, 0), first);
            destinations.rememberTeleporter(ALICE, at(500, 500), second);

            assertSame(first, destinations.existingTeleporterDestination(ALICE, at(0, 0)).orElseThrow());
            assertSame(second, destinations.existingTeleporterDestination(ALICE, at(500, 500)).orElseThrow());
        }

        /** Reading must not write: the write side must not rely on the lookup having created the list. */
        @Test
        void askingWhereYouHaveBeenDoesNotRecordAnything() {
            destinations.existingTeleporterDestination(ALICE, at(0, 0));
            destinations.rememberTeleporter(ALICE, at(0, 0), at(9_000, 9_000));

            assertTrue(destinations.existingTeleporterDestination(ALICE, at(0, 0)).isPresent());
        }
    }

    @Nested
    @DisplayName("the End")
    class TheEnd {

        @Test
        void theEndIsRememberedForThePlayerNotThePortal() {
            Location island = at(9_000, 9_000);
            destinations.rememberEnd(ALICE, island);

            assertSame(island, destinations.existingEndDestination(ALICE).orElseThrow());
        }

        @Test
        void theEndIsRememberedIndependentlyOfTheTeleporter() {
            destinations.rememberTeleporter(ALICE, at(0, 0), at(1_000, 1_000));

            assertEquals(Optional.empty(), destinations.existingEndDestination(ALICE));
        }

        @Test
        void anotherPlayersIslandIsNotYours() {
            destinations.rememberEnd(ALICE, at(9_000, 9_000));

            assertTrue(destinations.existingEndDestination(BOB).isEmpty());
        }
    }

    @Nested
    @DisplayName("the draw")
    class Draw {

        @RepeatedTest(50)
        void everyAxisLandsInRange() {
            ScatterDestinations unseeded = new ScatterDestinations();
            Location target = unseeded.scatterTargetFrom(at(0, 0));

            assertInRange(target.getX());
            assertInRange(target.getZ());
        }

        private static void assertInRange(double offset) {
            double magnitude = Math.abs(offset);
            assertTrue(magnitude >= 5_000 && magnitude <= 15_000,
                    "expected 5000..15000 blocks out, got " + offset);
        }

        @Test
        void theDrawIsRelativeToWhereYouStand() {
            Location target = destinations.scatterTargetFrom(at(1_000_000, 0));

            assertTrue(target.getX() - 1_000_000 != target.getX());
            assertInRange(target.getX() - 1_000_000);
        }

        /** Height is left alone: grounding it on the highest block is the listener's job. */
        @Test
        void theHeightIsTheOriginsAndTheWorldIsTheOriginsToo() {
            Location target = destinations.scatterTargetFrom(at(0, 0));

            assertEquals(64, target.getY());
            assertSame(world, target.getWorld());
        }

        /** Two draws are not the same draw, or a pad would be a free trip home. */
        @Test
        void twoDrawsDiffer() {
            assertNotEquals(destinations.scatterTargetFrom(at(0, 0)).getX(),
                    destinations.scatterTargetFrom(at(0, 0)).getX());
        }
    }
}
