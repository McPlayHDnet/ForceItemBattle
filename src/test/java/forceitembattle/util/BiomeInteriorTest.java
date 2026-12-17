package forceitembattle.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import forceitembattle.util.BiomeInterior.Point;
import forceitembattle.util.BiomeInterior.Probe;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Headless: the geometry takes a {@link Probe}, so the biome is whatever shape the test says. */
class BiomeInteriorTest {

    private static Probe box(int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        return (x, y, z) -> x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    @Nested
    @DisplayName("centring")
    class Centring {

        @Test
        @DisplayName("walks from a rim point to the middle of the region")
        void findsTheMiddle() {
            Probe probe = box(-200, 200, -40, -8, -200, 200);

            Point centre = BiomeInterior.centre(new Point(-200, -8, 0), probe);

            assertTrue(Math.abs(centre.x()) <= 16, "x should land near 0, was " + centre.x());
            assertTrue(Math.abs(centre.z()) <= 16, "z should land near 0, was " + centre.z());
            assertTrue(centre.y() < -8, "y should sink below the rim it started on, was " + centre.y());
        }

        @Test
        @DisplayName("moves off the ceiling a rim hit always lands on")
        void sinksAwayFromTheCeiling() {
            // A biome search from the surface returns the shallowest cell of the region: the top of the cave biome.
            Probe probe = box(-100, 100, -50, -10, -100, 100);

            Point centre = BiomeInterior.centre(new Point(0, -10, 0), probe);

            assertEquals(-30, centre.y(), "should sit mid-band, not on the ceiling");
        }

        @Test
        @DisplayName("follows a thin diagonal ribbon rather than leaving it")
        void staysInsideARibbon() {
            // Sulfur cave regions are ribbons; a midpoint across one runs out of it, which the re-probe in shift() catches.
            Probe ribbon = (x, y, z) -> Math.abs(x - z) <= 24 && Math.abs(x) <= 400 && y >= -40 && y <= -16;

            Point centre = BiomeInterior.centre(new Point(-400, -16, -400), ribbon);

            assertTrue(ribbon.contains(centre.x(), centre.y(), centre.z()),
                    "walked out of the biome to " + centre);
        }

        @Test
        @DisplayName("keeps the point it was given when the probe rejects it")
        void degradesToTheRimPoint() {
            // Fail-safe: if the point test stops working (it rests on two Minecraft internals), hand back the rim point, not a guess.
            Point rim = new Point(1234, -30, -567);

            assertEquals(rim, BiomeInterior.centre(rim, (x, y, z) -> false));
        }

        @Test
        @DisplayName("stops probing once it has stopped moving")
        void settles() {
            AtomicInteger probes = new AtomicInteger();
            Probe counted = (x, y, z) -> {
                probes.incrementAndGet();
                return box(-160, 160, -40, -8, -160, 160).contains(x, y, z);
            };

            BiomeInterior.centre(new Point(0, -24, 0), counted);

            // Thousands of samples here means the walk has started oscillating.
            assertTrue(probes.get() < 600, "probe count ran away: " + probes.get());
        }
    }
}
