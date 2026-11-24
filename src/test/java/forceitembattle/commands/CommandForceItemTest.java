package forceitembattle.commands;

import static forceitembattle.commands.CommandTestSupport.assertSaid;
import static forceitembattle.commands.CommandTestSupport.screenOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import forceitembattle.commands.admin.CommandForceItem;
import forceitembattle.manager.ForceItemAssignment;
import forceitembattle.manager.ItemDifficultiesManager;
import forceitembattle.manager.ScoreboardManager;
import forceitembattle.manager.TimerManager;
import forceitembattle.model.ForceItemPlayer;
import forceitembattle.model.GameState;
import forceitembattle.model.RoundPhase;
import forceitembattle.model.Roster;
import forceitembattle.settings.GameSettings;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

// Validate the whole row before applying any; the queue is cleared first so a second call replaces the row.
class CommandForceItemTest {

    private ServerMock server;
    private RoundPhase roundPhase;
    private Roster roster;
    private ForceItemAssignment assignment;
    private CommandForceItem command;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();

        this.roundPhase = new RoundPhase();
        this.roster = new Roster();
        // The forced row is ForceItemAssignment's private state, so these assert what the owner ends up hunting.
        ItemDifficultiesManager items = mock(ItemDifficultiesManager.class);
        when(items.generateRandomMaterial()).thenReturn(Material.BEDROCK);
        this.assignment = new ForceItemAssignment(this.roster, items);

        this.roundPhase.moveTo(GameState.MID_GAME);

        this.command = new CommandForceItem(this.assignment, mock(GameSettings.class), mock(TimerManager.class), this.roster, mock(ScoreboardManager.class));
        ((CustomCommand) this.command).setContext(
                new CommandContext(this.roundPhase, null, this.roster));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ForceItemPlayer joinPlaying(String name) {
        PlayerMock player = this.server.addPlayer(name);
        player.setOp(true);
        ForceItemPlayer entry = new ForceItemPlayer(player, Material.DIRT, 0, 0);
        this.roster.add(player.getUniqueId(), entry);
        return entry;
    }

    private static PlayerMock mockOf(ForceItemPlayer entry) {
        return (PlayerMock) entry.player();
    }

    private void run(PlayerMock player, String... args) {
        this.command.onCommand(player, null, "forceitem", args);
    }

    /** Observed by advancing, because the forced row is private to {@link ForceItemAssignment}. */
    private List<Material> nextTwoItems(ForceItemPlayer entry) {
        List<Material> drawn = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            this.assignment.advanceFor(entry, false);
            drawn.add(entry.activeNextMaterial());
        }
        return drawn;
    }

    private void assertQueueDrainsTo(ForceItemPlayer entry, Material expected, String because) {
        this.assignment.advanceFor(entry, false);
        assertEquals(expected, entry.activeNextMaterial(), because);
    }

    @Nested
    class OneItem {

        @Test
        void itBecomesTheItemBeingHunted() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry), "diamond");

            assertEquals(Material.DIAMOND, entry.activeMaterial());
        }

        @Test
        void theItemAfterItIsGeneratedNormally() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry), "diamond");

            assertEquals(Material.BEDROCK, entry.activeNextMaterial());
        }

        @Test
        void nothingIsQueued() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry), "diamond");

            assertQueueDrainsTo(entry, Material.BEDROCK, "a single item queues nothing behind it");
        }

        @Test
        void theConfirmationNamesTheItem() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry), "diamond_sword");

            assertSaid(mockOf(entry), "Diamond Sword");
        }

        @Test
        void theItemNameIsCaseInsensitive() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry), "DIAMOND");

            assertEquals(Material.DIAMOND, entry.activeMaterial());
        }
    }

    @Nested
    class AWholeRow {

        @Test
        void theSecondArgumentIsTheItemAfterIt() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry), "diamond", "emerald");

            assertEquals(Material.DIAMOND, entry.activeMaterial());
            assertEquals(Material.EMERALD, entry.activeNextMaterial());
            assertQueueDrainsTo(entry, Material.BEDROCK,
                    "two items fill both slots, so nothing is left over to queue");
        }

        @Test
        void everythingFromTheThirdIsQueuedInOrder() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry), "diamond", "emerald", "gold_ingot", "iron_ingot");

            assertEquals(Material.DIAMOND, entry.activeMaterial());
            assertEquals(Material.EMERALD, entry.activeNextMaterial());
            assertEquals(List.of(Material.GOLD_INGOT, Material.IRON_INGOT), nextTwoItems(entry));
        }

        @Test
        void aSecondCallClearsTheQueueFirst() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry), "diamond", "emerald", "gold_ingot");
            run(mockOf(entry), "stone", "dirt", "sand");

            assertEquals(List.of(Material.SAND, Material.BEDROCK), nextTwoItems(entry),
                    "the first row's leftovers are gone, not draining behind the second");
        }

        @Test
        void theConfirmationListsTheWholeUpcomingRow() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry), "diamond", "emerald", "gold_ingot");

            String said = screenOf(mockOf(entry));
            assertTrue(said.contains("Diamond"), said);
            assertTrue(said.contains("Emerald"), said);
            assertTrue(said.contains("Gold Ingot"), said);
        }
    }

    @Nested
    class Refusals {

        @Test
        void noArgumentsShowsTheForm() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry));

            assertSaid(mockOf(entry), "Usage: /forceitem");
            assertEquals(Material.DIRT, entry.activeMaterial(), "nothing was assigned");
        }

        @Test
        void anUnknownItemNameIsRefused() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry), "not_an_item");

            assertSaid(mockOf(entry), "Unknown item");
            assertEquals(Material.DIRT, entry.activeMaterial());
        }

        @Test
        void somethingThatIsNotAnObtainableItemIsRefused() {
            ForceItemPlayer entry = joinPlaying("Admin");

            run(mockOf(entry), "water");

            assertSaid(mockOf(entry), "Unknown item");
            assertEquals(Material.DIRT, entry.activeMaterial());
        }

        @Test
        void oneBadArgumentAppliesNoneOfTheRow() {
            ForceItemPlayer entry = joinPlaying("Admin");
            // An earlier row to disturb: current DIAMOND, next EMERALD, STONE queued.
            run(mockOf(entry), "diamond", "emerald", "stone");
            screenOf(mockOf(entry));

            run(mockOf(entry), "sand", "dirt", "not_an_item", "gold_ingot");

            assertSaid(mockOf(entry), "Unknown item");
            assertEquals(Material.DIAMOND, entry.activeMaterial(), "the current item is untouched");
            assertEquals(Material.EMERALD, entry.activeNextMaterial(), "and so is the one after it");
            assertEquals(List.of(Material.STONE, Material.BEDROCK), nextTwoItems(entry),
                    "the queue is untouched, not cleared and half-filled");
        }

        @Test
        void aNonOpIsRefused() {
            ForceItemPlayer entry = joinPlaying("Admin");
            mockOf(entry).setOp(false);

            run(mockOf(entry), "diamond");

            assertSaid(mockOf(entry), "permission");
            assertEquals(Material.DIRT, entry.activeMaterial());
        }

        @Test
        void thereIsNothingToForceOutsideARound() {
            ForceItemPlayer entry = joinPlaying("Admin");
            roundPhase.moveTo(GameState.PRE_GAME);

            run(mockOf(entry), "diamond");

            assertSaid(mockOf(entry), "not running");
            assertEquals(Material.DIRT, entry.activeMaterial());
        }

        @Test
        void aSpectatorIsToldTheyAreNotAnActivePlayer() {
            ForceItemPlayer entry = joinPlaying("Admin");
            entry.setSpectator(true);

            run(mockOf(entry), "diamond");

            assertSaid(mockOf(entry), "active player");
            assertEquals(Material.DIRT, entry.activeMaterial());
        }

        @Test
        void someoneWhoJoinedMidRoundIsRefusedToo() {
            PlayerMock latecomer = server.addPlayer("Latecomer");
            latecomer.setOp(true);

            run(latecomer, "diamond");

            assertSaid(latecomer, "active player");
        }
    }

    @Nested
    class TabCompletion {

        @Test
        void whatIsTypedNarrowsToMatchingItems() {
            ForceItemPlayer entry = joinPlaying("Admin");

            List<String> offered =
                    command.onTabComplete(mockOf(entry), "forceitem", new String[]{"diamond_sw"});

            assertEquals(List.of("diamond_sword"), offered);
        }

        /** Completion follows the last argument, so a row can be built one item at a time. */
        @Test
        void itCompletesTheLastArgumentNotTheFirst() {
            ForceItemPlayer entry = joinPlaying("Admin");

            List<String> offered = command.onTabComplete(mockOf(entry), "forceitem",
                    new String[]{"diamond", "emerald_bl"});

            assertEquals(List.of("emerald_block"), offered);
        }

        /** {@code water} is a block, not an obtainable item, so it is not offered; {@code water_bucket} still is. */
        @Test
        void nothingUnobtainableIsOffered() {
            ForceItemPlayer entry = joinPlaying("Admin");

            List<String> offered =
                    command.onTabComplete(mockOf(entry), "forceitem", new String[]{"water"});

            assertFalse(offered.contains("water"), offered.toString());
            assertTrue(offered.contains("water_bucket"), offered.toString());
        }
    }
}
