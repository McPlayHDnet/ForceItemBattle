package forceitembattle.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import forceitembattle.util.NearestOnGrid.Probe;
import forceitembattle.util.NearestOnGrid.Spot;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** MC-138887: the server trusts the order it visits regions in; this compares real distances instead. */
class NearestOnGridTest {

    private static final int SPACING = 34;   // trial chambers and trail ruins both

    private static final Probe EMPTY = (chunkX, chunkZ) -> null;

    /** Answers with {@code spot} for the one region containing {@code inChunk}, floor-divided like the server does. */
    private static Probe regionHolding(int chunkX, int chunkZ, Spot spot) {
        int regionX = Math.floorDiv(chunkX, SPACING);
        int regionZ = Math.floorDiv(chunkZ, SPACING);
        return (probeX, probeZ) ->
                Math.floorDiv(probeX, SPACING) == regionX && Math.floorDiv(probeZ, SPACING) == regionZ
                        ? spot
                        : null;
    }

    private static Probe either(Probe first, Probe second) {
        return (chunkX, chunkZ) -> {
            Spot spot = first.at(chunkX, chunkZ);
            return spot != null ? spot : second.at(chunkX, chunkZ);
        };
    }

    private static Spot sweep(int originX, int originZ, Probe probe) {
        NearestOnGrid search = new NearestOnGrid(originX, originZ, 2500, SPACING);
        while (!search.advance(64, probe)) {
        }
        return search.best();
    }

    @Nested
    @DisplayName("picking")
    class Picking {

        @Test
        @DisplayName("takes the actually nearest structure, not the first region that has one")
        void takesTheNearest() {
            // The server returns the first hit in visit order, so a structure at 700 blocks in an earlier region beats one at 300.
            Spot near = new Spot(300, 64, 0);
            Spot far = new Spot(-700, 64, 0);

            Spot best = sweep(0, 0, either(
                    regionHolding(far.x() >> 4, far.z() >> 4, far),
                    regionHolding(near.x() >> 4, near.z() >> 4, near)));

            assertEquals(near, best);
        }

        @Test
        @DisplayName("prefers the nearer of two structures whichever order they are probed in")
        void orderIndependent() {
            Spot near = new Spot(0, 64, 400);
            Spot far = new Spot(0, 64, -1400);
            Probe nearFirst = either(regionHolding(0, 25, near), regionHolding(0, -88, far));
            Probe farFirst = either(regionHolding(0, -88, far), regionHolding(0, 25, near));

            assertEquals(sweep(0, 0, nearFirst), sweep(0, 0, farFirst));
            assertEquals(near, sweep(0, 0, farFirst));
        }

        @Test
        @DisplayName("returns nothing when the sweep comes up empty")
        void findsNothing() {
            assertNull(sweep(0, 0, EMPTY));
        }

        @Test
        @DisplayName("measures from the origin to the structure, not to the chunk that found it")
        void measuresToTheStructure() {
            // The answering chunk can be ~544 blocks from the structure it reports; judge by the result, not the probe position.
            Spot spot = new Spot(1200, 64, 0);
            NearestOnGrid search = new NearestOnGrid(0, 0, 2500, SPACING);
            while (!search.advance(64, regionHolding(75, 0, spot))) {
            }

            assertEquals(spot, search.best());
        }
    }

    @Nested
    @DisplayName("sweeping")
    class Sweeping {

        @Test
        @DisplayName("never leaves a region unsampled")
        void coversEveryRegion() {
            // Samples further apart than a structure set's spacing would let whole regions fall between them unseen.
            List<Integer> columns = new ArrayList<>();
            NearestOnGrid search = new NearestOnGrid(0, 0, 2500, SPACING);
            search.advance(Integer.MAX_VALUE, (chunkX, chunkZ) -> {
                columns.add(chunkX);
                return null;
            });

            List<Integer> sorted = columns.stream().distinct().sorted().toList();
            for (int i = 1; i < sorted.size(); i++) {
                int gap = sorted.get(i) - sorted.get(i - 1);
                assertTrue(gap <= SPACING, "gap of " + gap + " chunks would skip a region");
            }
            // One sample per region and no more: floorDiv(c + k*S, S) == floorDiv(c, S) + k.
            assertEquals(sorted.size(), sorted.stream().map(c -> Math.floorDiv(c, SPACING)).distinct().count());
        }

        @Test
        @DisplayName("probes nearest first, so a sweep cut short still holds the best answer nearby")
        void probesNearestFirst() {
            List<Long> distances = new ArrayList<>();
            NearestOnGrid search = new NearestOnGrid(0, 0, 2500, SPACING);
            search.advance(Integer.MAX_VALUE, (chunkX, chunkZ) -> {
                int x = (chunkX << 4) + 8;
                int z = (chunkZ << 4) + 8;
                distances.add((long) x * x + (long) z * z);
                return null;
            });

            for (int i = 1; i < distances.size(); i++) {
                assertTrue(distances.get(i) >= distances.get(i - 1), "sample order is not nearest-first");
            }
        }

        @Test
        @DisplayName("spends only its budget per call")
        void honoursTheBudget() {
            NearestOnGrid search = new NearestOnGrid(0, 0, 2500, SPACING);
            int total = search.remaining();

            assertFalse(search.advance(10, EMPTY));
            assertEquals(total - 10, search.remaining());

            while (!search.advance(48, EMPTY)) {
                assertTrue(search.remaining() > 0);
            }
            assertTrue(search.done());
            assertEquals(0, search.remaining());
        }

        @Test
        @DisplayName("keeps a sweep small enough to spread over a handful of ticks")
        void staysAffordable() {
            // The worst case, when nothing is found; if this reaches the hundreds again the sweep stops being invisible.
            NearestOnGrid search = new NearestOnGrid(0, 0, 2500, SPACING);

            assertNotNull(search);
            assertTrue(search.remaining() < 100, "sweep grew to " + search.remaining() + " probes");
        }
    }

    @Nested
    @DisplayName("stopping")
    class Stopping {

        private static final class Counting implements Probe {
            private final Probe delegate;
            private int probes;

            Counting(Probe delegate) {
                this.delegate = delegate;
            }

            @Override
            public Spot at(int chunkX, int chunkZ) {
                this.probes++;
                return this.delegate.at(chunkX, chunkZ);
            }
        }

        private static Counting run(int originX, int originZ, Probe probe) {
            Counting counting = new Counting(probe);
            NearestOnGrid search = new NearestOnGrid(originX, originZ, 2500, SPACING);
            while (!search.advance(12, counting)) {
            }
            return counting;
        }

        @Test
        @DisplayName("stops once nothing left can be closer")
        void stopsEarly() {
            // Regression: sweeping all 2500 blocks regardless of earlier finds was visible as lag in game.
            int full = new NearestOnGrid(0, 0, 2500, SPACING).remaining();
            Counting counting = run(0, 0, regionHolding(6, 0, new Spot(100, 64, 0)));

            assertTrue(counting.probes < full / 3,
                    "swept " + counting.probes + " of " + full + " samples for a find 100 blocks away");
        }

        @Test
        @DisplayName("does not stop before checking regions that could still hold something nearer")
        void doesNotStopTooEarly() {
            // At a region's edge the structure 8 blocks away is in the next region, whose sample sits 544 blocks off, so the
            // sweep must continue past a good find in its own region or MC-138887 comes back.
            int originX = (33 << 4) + 8;      // last chunk of region 0
            Spot inThisRegion = new Spot(160, 64, 8);      // ~376 blocks away, found first
            Spot nextRegionOver = new Spot(544, 64, 8);    // ~8 blocks away, found only later

            Spot best = sweep(originX, 8, either(
                    regionHolding(10, 0, inThisRegion),
                    regionHolding(34, 0, nextRegionOver)));

            assertEquals(nextRegionOver, best);
        }

        @Test
        @DisplayName("sweeps everything when there is nothing to find")
        void sweepsAllWhenEmpty() {
            int full = new NearestOnGrid(0, 0, 2500, SPACING).remaining();

            assertEquals(full, run(0, 0, EMPTY).probes);
        }
    }
}
