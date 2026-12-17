package forceitembattle.commands;

import static forceitembattle.commands.CommandTestSupport.assertSaid;
import static forceitembattle.commands.CommandTestSupport.contextWith;
import static forceitembattle.commands.CommandTestSupport.screenOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import forceitembattle.commands.player.CommandPosition;
import forceitembattle.manager.PositionManager;
import forceitembattle.model.ForceItemPlayer;
import forceitembattle.model.GameState;
import forceitembattle.model.Roster;
import forceitembattle.settings.GameSetting;
import forceitembattle.util.Scheduler;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

// /pos <name> saves if the name is new and shows if it exists; backwards, it overwrites a teammate's location silently.
// remove is gated by a permission node (forceitembattle.position.remove), not a Precondition, so both sides are asserted.
class CommandPositionTest {

    private ServerMock server;
    private WorldMock world;
    private Roster roster;
    private PositionManager positions;
    private CommandPosition command;
    private final Map<String, Location> saved = new LinkedHashMap<>();

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();
        this.world = this.server.addSimpleWorld("world");
        this.saved.clear();

        Scheduler.init(MockBukkit.createMockPlugin());
        this.roster = new Roster();
        this.positions = mock(PositionManager.class);

        when(this.positions.getAllPositions()).thenReturn(this.saved);
        when(this.positions.positionExist(any()))
                .thenAnswer(invocation -> this.saved.containsKey(invocation.getArgument(0)));

        this.command = new CommandPosition(this.roster, this.positions);
        inARoundThatIs(GameState.MID_GAME, GameSetting.POSITIONS);
    }

    @AfterEach
    void tearDown() {
        Scheduler.reset();
        MockBukkit.unmock();
    }

    private void inARoundThatIs(GameState state, GameSetting... settings) {
        ((CustomCommand) this.command).setContext(contextWith(state, this.roster, settings));
    }

    private PlayerMock joinPlaying(String name) {
        PlayerMock player = this.server.addPlayer(name);
        player.teleport(new Location(this.world, 120, 65, -30));
        this.roster.add(player.getUniqueId(), new ForceItemPlayer(player, Material.DIRT, 0, 0));
        return player;
    }

    private void alreadySaved(String name) {
        this.saved.put(name, new Location(this.world, -400, 40, 900));
    }

    private void run(PlayerMock player, String... args) {
        this.command.onCommand(player, null, "pos", args);
    }

    private void runAndSettle(PlayerMock player, String... args) {
        run(player, args);
        this.server.getScheduler().waitAsyncTasksFinished();
    }

    @Nested
    class Saving {

        @Test
        void anUnknownNameSavesWhereYouAreStanding() {
            PlayerMock player = joinPlaying("Understudy1");

            run(player, "fortress");

            verify(positions).createPosition(eq("fortress"), any(Location.class));
        }

        @Test
        void aMultiWordNameIsKeptWhole() {
            PlayerMock player = joinPlaying("Understudy1");

            run(player, "nether", "fortress");

            verify(positions).createPosition(eq("nether fortress"), any(Location.class));
        }

        @Test
        void thewholeServerIsToldWhoSavedWhatAndWhere() {
            PlayerMock player = joinPlaying("Understudy1");
            PlayerMock bystander = joinPlaying("Understudy2");

            run(player, "fortress");

            String heard = screenOf(bystander);
            assertTrue(heard.contains("Understudy1"), heard);
            assertTrue(heard.contains("fortress"), heard);
            assertTrue(heard.contains("120"), "the coordinates are in the announcement:\n" + heard);
        }

        /** An existing name shows rather than saves, so a teammate's coordinates are never quietly replaced. */
        @Test
        void anExistingNameIsNotOverwritten() {
            PlayerMock player = joinPlaying("Understudy1");
            alreadySaved("fortress");

            run(player, "fortress");

            verify(positions, never()).createPosition(any(), any());
        }
    }

    @Nested
    class Removing {

        @Test
        void anExistingPositionIsRemoved() {
            PlayerMock player = joinPlaying("Understudy1");
            player.addAttachment(MockBukkit.createMockPlugin(),
                    "forceitembattle.position.remove", true);
            alreadySaved("fortress");

            run(player, "remove", "fortress");

            verify(positions).removePosition("fortress");
            assertSaid(player, "has been removed");
        }

        @Test
        void allClearsTheWholeList() {
            PlayerMock player = joinPlaying("Understudy1");
            player.addAttachment(MockBukkit.createMockPlugin(),
                    "forceitembattle.position.remove", true);
            alreadySaved("fortress");

            run(player, "remove", "all");

            verify(positions).clearPositions();
        }

        @Test
        void aNameThatWasNeverSavedIsRefused() {
            PlayerMock player = joinPlaying("Understudy1");
            player.addAttachment(MockBukkit.createMockPlugin(),
                    "forceitembattle.position.remove", true);

            run(player, "remove", "fortress");

            assertSaid(player, "does not exist");
            verify(positions, never()).removePosition(any());
        }

        /** The only hand-checked permission node in the plugin, so nothing else would notice if it stopped being enforced. */
        @Test
        void withoutTheNodeNothingIsRemoved() {
            PlayerMock player = joinPlaying("Understudy1");
            alreadySaved("fortress");

            run(player, "remove", "fortress");

            assertSaid(player, "do not have permission");
            verify(positions, never()).removePosition(any());
        }

        @Test
        void andNotEvenAllGetsThrough() {
            PlayerMock player = joinPlaying("Understudy1");
            alreadySaved("fortress");

            run(player, "remove", "all");

            assertSaid(player, "do not have permission");
            verify(positions, never()).clearPositions();
        }
    }

    @Nested
    class WhoMayUseIt {

        /** Deliberately silent rather than a refusal. */
        @Test
        void aSpectatorIsIgnoredWithoutAWord() {
            PlayerMock player = joinPlaying("Understudy1");
            roster.get(player.getUniqueId()).setSpectator(true);

            run(player, "fortress");

            assertTrue(screenOf(player).isEmpty(), "/pos from a spectator is a no-op, not a refusal");
            verifyNoInteractions(positions);
        }

        @Test
        void soIsSomeoneWhoJoinedMidRound() {
            PlayerMock latecomer = server.addPlayer("Latecomer");

            run(latecomer, "fortress");

            assertTrue(screenOf(latecomer).isEmpty());
            verifyNoInteractions(positions);
        }

        @Test
        void withPositionsTurnedOffItIsRefused() {
            PlayerMock player = joinPlaying("Understudy1");
            inARoundThatIs(GameState.MID_GAME);

            run(player, "fortress");

            assertSaid(player, "Positions are disabled");
            verifyNoInteractions(positions);
        }

        /** On an event round it is ops only, like {@code /pause} and {@code /resume}. */
        @Test
        void onAnEventRoundANonOpIsRefused() {
            PlayerMock player = joinPlaying("Understudy1");
            inARoundThatIs(GameState.MID_GAME, GameSetting.POSITIONS, GameSetting.EVENT);

            run(player, "fortress");

            assertSaid(player, "permission");
            verifyNoInteractions(positions);
        }

        @Test
        void onAnEventRoundAnOpStillMay() {
            PlayerMock admin = joinPlaying("Admin");
            admin.setOp(true);
            inARoundThatIs(GameState.MID_GAME, GameSetting.POSITIONS, GameSetting.EVENT);

            run(admin, "fortress");

            verify(positions).createPosition(eq("fortress"), any(Location.class));
        }
    }

    @Nested
    class Listing {

        @Test
        void withNoArgumentTheWholeListIsSent() {
            PlayerMock player = joinPlaying("Understudy1");
            alreadySaved("fortress");
            alreadySaved("ancient city");

            runAndSettle(player);

            String said = screenOf(player);
            assertTrue(said.contains("All saved locations"), said);
            assertTrue(said.contains("fortress"), said);
            assertTrue(said.contains("ancient city"), said);
        }

        /** {@code list} is the same path by keyword, and must not be read as a name to save. */
        @Test
        void theListKeywordSavesNothing() {
            PlayerMock player = joinPlaying("Understudy1");

            runAndSettle(player, "list");

            verify(positions, never()).createPosition(any(), any());
        }

        @Test
        void anEmptyListSaysSoRatherThanSendingAHeader() {
            PlayerMock player = joinPlaying("Understudy1");

            runAndSettle(player);

            assertSaid(player, "Nobody added any locations yet.");
        }
    }

    /** Pins that the async body actually runs and draws the line; the dispatch decision is covered in {@link Saving}. */
    @Nested
    class Showing {

        @Test
        void anExistingNameReportsWhereItIs() {
            PlayerMock player = joinPlaying("Understudy1");
            alreadySaved("fortress");
            when(positions.getPosition("fortress")).thenReturn(new Location(world, -400, 40, 900));

            runAndSettle(player, "fortress");

            assertSaid(player, "fortress");
        }

        @Test
        void andDrawsTheLineToIt() {
            PlayerMock player = joinPlaying("Understudy1");
            alreadySaved("fortress");
            Location fortress = new Location(world, -400, 40, 900);
            when(positions.getPosition("fortress")).thenReturn(fortress);

            runAndSettle(player, "fortress");

            verify(positions).playParticleLine(eq(player), eq(fortress), any());
        }

        @Test
        void andSavesNothingOverTheTopOfIt() {
            PlayerMock player = joinPlaying("Understudy1");
            alreadySaved("fortress");
            when(positions.getPosition("fortress")).thenReturn(new Location(world, -400, 40, 900));

            runAndSettle(player, "fortress");

            verify(positions, never()).createPosition(any(), any());
        }
    }

    @Nested
    class TabCompletion {

        @Test
        void theSavedNamesAreOffered() {
            PlayerMock player = joinPlaying("Understudy1");
            alreadySaved("fortress");
            alreadySaved("ancient city");

            List<String> offered = command.onTabComplete(player, "pos", new String[]{""});

            assertTrue(offered.contains("fortress"), offered.toString());
            assertTrue(offered.contains("ancient city"), offered.toString());
        }
    }
}
