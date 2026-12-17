package forceitembattle.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.threeseconds.openapi.fibservice.client.model.FibItemCountDto;
import de.threeseconds.openapi.fibservice.client.model.FibLeaderboardEntryDto;
import de.threeseconds.openapi.fibservice.client.model.FibPlayerIdentityDto;
import de.threeseconds.openapi.fibservice.client.model.FibRaritiesDto;
import forceitembattle.model.stats.ItemCount;
import forceitembattle.model.stats.LeaderboardEntry;
import forceitembattle.model.stats.PlayerIdentity;
import forceitembattle.model.RarityCounts;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Every generated field is boxed and can arrive null; deciding that an absent count is zero happens once, here. */
class ReadModelTest {

    private static final UUID UUID_A =
            UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");

    @Test
    void anIdentityCrossesIntact() {
        PlayerIdentity identity = ReadModel.identity(
                new FibPlayerIdentityDto().uuid(UUID_A).name("Steve"));

        assertEquals(UUID_A, identity.uuid());
        assertEquals("Steve", identity.name());
    }

    @Test
    void anAbsentIdentityStaysAbsentRatherThanBecomingAnEmptyOne() {
        assertNull(ReadModel.identity(null));
    }

    @Test
    void absentRaritiesBecomeNoneRatherThanNull() {
        assertEquals(RarityCounts.NONE, ReadModel.rarities(null));
    }

    @Test
    void unsetRarityFieldsBecomeZero() {
        RarityCounts counts = ReadModel.rarities(new FibRaritiesDto().rare(4L));

        assertEquals(4, counts.rare());
        assertEquals(0, counts.epic());
        assertEquals(0, counts.legendary());
        assertEquals(0, counts.rngesus());
        assertEquals(0, counts.extraordinary());
    }

    @Test
    void anAbsentListBecomesAnEmptyOne() {
        assertTrue(ReadModel.itemCounts(null).isEmpty());
        assertTrue(ReadModel.memberStats(null).isEmpty());
        assertTrue(ReadModel.leaderboard(null).isEmpty());
        assertTrue(ReadModel.duoLeaderboard(null).isEmpty());
        assertTrue(ReadModel.unlocks(null).isEmpty());
        assertTrue(ReadModel.unlockedIds(null).isEmpty());
    }

    @Test
    void itemCountsCrossIntact() {
        List<ItemCount> items = ReadModel.itemCounts(
                List.of(new FibItemCountDto().itemName("DIRT").count(7L)));

        assertEquals(1, items.size());
        assertEquals("DIRT", items.get(0).itemName());
        assertEquals(7, items.get(0).count());
    }

    @Test
    void aLeaderboardRowCrossesIntact() {
        List<LeaderboardEntry> rows = ReadModel.leaderboard(List.of(
                new FibLeaderboardEntryDto()
                        .rank(1)
                        .player(new FibPlayerIdentityDto().uuid(UUID_A).name("Steve"))
                        .value(42L)));

        assertEquals(1, rows.get(0).rank());
        assertEquals(42, rows.get(0).value());
        assertEquals("Steve", PlayerIdentity.displayName(rows.get(0).player(), "?"));
    }

    @Test
    void anUnsetCountOnARowIsZero() {
        List<ItemCount> items = ReadModel.itemCounts(
                List.of(new FibItemCountDto().itemName("DIRT")));

        assertEquals(0, items.get(0).count());
    }

    @Test
    void absentPlayerStatsBecomeZeroRatherThanNull() {
        assertEquals(0, ReadModel.playerStats(null).highestWinStreak());
    }

    @Test
    void listsHandedOutAreImmutable() {
        List<ItemCount> items = ReadModel.itemCounts(
                List.of(new FibItemCountDto().itemName("DIRT").count(1L)));

        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class,
                () -> items.add(new ItemCount("STONE", 1)));
    }
}
