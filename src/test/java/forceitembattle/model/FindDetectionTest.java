package forceitembattle.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Real ItemStacks, so the backpack carve-out runs against the persistent data the game writes. */
class FindDetectionTest {

    private ServerMock server;
    private Roster roster;
    private RoundPhase phase;
    private FindDetection detection;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();
        this.roster = new Roster();
        this.phase = new RoundPhase();
        this.phase.moveTo(GameState.MID_GAME);
        this.detection = new FindDetection(this.roster, this.phase);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PlayerMock join(String name, Material hunting) {
        PlayerMock player = this.server.addPlayer(name);
        this.roster.add(player.getUniqueId(), new ForceItemPlayer(player, hunting, 0, 0));
        return player;
    }

    /** Connected but never added to the roster: they joined after it froze. */
    private PlayerMock lateJoiner(String name) {
        return this.server.addPlayer(name);
    }

    private boolean detects(PlayerMock player, ItemStack stack) {
        return this.detection.detect(player, stack).isPresent();
    }

    @Nested
    @DisplayName("the item")
    class TheItem {

        @Test
        void theHuntedItemIsAFind() {
            PlayerMock alice = join("Understudy1", Material.DIAMOND);

            assertTrue(detects(alice, new ItemStack(Material.DIAMOND)));
        }

        @Test
        void anythingElseIsNot() {
            PlayerMock alice = join("Understudy1", Material.DIAMOND);

            assertFalse(detects(alice, new ItemStack(Material.DIRT)));
        }

        /** Every one of the eight events permits a null stack. */
        @Test
        void nothingInHandIsNotAFind() {
            PlayerMock alice = join("Understudy1", Material.DIAMOND);

            assertFalse(detects(alice, null));
        }

        /** Without the carve-out, a bundle force item is completed by opening the backpack every player is handed. */
        @Test
        void theBackpackIsNeverAFindEvenWhenItMatches() {
            PlayerMock alice = join("Understudy1", Material.BUNDLE);
            ItemStack backpack = GameItems.backpack(roster.get(alice.getUniqueId()));

            assertEquals(Material.BUNDLE, backpack.getType(), "the fixture must be the hunted type");
            assertFalse(detects(alice, backpack));
        }

        @Test
        void aPlainBundleOfTheSameTypeStillCounts() {
            PlayerMock alice = join("Understudy1", Material.BUNDLE);

            assertTrue(detects(alice, new ItemStack(Material.BUNDLE)));
        }

        @Test
        void theFinderIsTheOneHuntingIt() {
            PlayerMock alice = join("Understudy1", Material.DIAMOND);

            assertEquals(alice.getUniqueId(),
                    detection.detect(alice, new ItemStack(Material.DIAMOND))
                            .orElseThrow().player().getUniqueId());
        }
    }

    @Nested
    @DisplayName("who is playing")
    class WhoIsPlaying {

        /** Must ask {@code participant()}, not {@code roster.get}: a spectator keeps their last force item and would keep scoring. */
        @Test
        void aSpectatorScoresNothing() {
            PlayerMock alice = join("Understudy1", Material.DIAMOND);
            roster.get(alice.getUniqueId()).setSpectator(true);

            assertFalse(detects(alice, new ItemStack(Material.DIAMOND)));
        }

        @Test
        void aMidRoundJoinerScoresNothing() {
            PlayerMock stranger = lateJoiner("Understudy2");

            assertFalse(detects(stranger, new ItemStack(Material.DIAMOND)));
        }
    }

    @Nested
    @DisplayName("the phase")
    class Phase {

        @Test
        void nothingIsFoundBeforeTheRoundStarts() {
            PlayerMock alice = join("Understudy1", Material.DIAMOND);
            phase.moveTo(GameState.PRE_GAME);

            assertFalse(detects(alice, new ItemStack(Material.DIAMOND)));
        }

        @Test
        void nothingIsFoundWhilePaused() {
            PlayerMock alice = join("Understudy1", Material.DIAMOND);
            phase.moveTo(GameState.PAUSED_GAME);

            assertFalse(detects(alice, new ItemStack(Material.DIAMOND)));
        }

        @Test
        void nothingIsFoundAfterTheRoundEnds() {
            PlayerMock alice = join("Understudy1", Material.DIAMOND);
            phase.moveTo(GameState.END_GAME);

            assertFalse(detects(alice, new ItemStack(Material.DIAMOND)));
        }

        /** Force items are already assigned during the countdown, so without this gate the round could be scored before it starts. */
        @Test
        void nothingIsFoundDuringTheCountdown() {
            PlayerMock alice = join("Understudy1", Material.DIAMOND);
            phase.moveTo(GameState.STARTING);

            assertFalse(detects(alice, new ItemStack(Material.DIAMOND)));
        }
    }

    @Nested
    @DisplayName("on a team")
    class OnATeam {

        @Test
        void eitherMemberCanFindTheTeamsItem() {
            PlayerMock alice = join("Understudy1", Material.DIRT);
            PlayerMock bob = join("Understudy2", Material.DIRT);
            ForceItemPlayer aliceEntry = roster.get(alice.getUniqueId());
            ForceItemPlayer bobEntry = roster.get(bob.getUniqueId());
            Team team = new Team(1, Material.DIAMOND, 0, 0, aliceEntry, bobEntry);
            aliceEntry.setCurrentTeam(team);
            bobEntry.setCurrentTeam(team);

            assertTrue(detects(alice, new ItemStack(Material.DIAMOND)));
            assertTrue(detects(bob, new ItemStack(Material.DIAMOND)));
        }

        @Test
        void theirOwnItemIsNotTheTeamsItem() {
            PlayerMock alice = join("Understudy1", Material.DIRT);
            ForceItemPlayer aliceEntry = roster.get(alice.getUniqueId());
            Team team = new Team(1, Material.DIAMOND, 0, 0, aliceEntry);
            aliceEntry.setCurrentTeam(team);

            assertFalse(detects(alice, new ItemStack(Material.DIRT)));
        }

        private UUID unused() {
            return UUID.randomUUID();
        }
    }
}
