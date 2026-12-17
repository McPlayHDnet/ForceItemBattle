package forceitembattle.manager;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import forceitembattle.Players;
import forceitembattle.model.ForceItemPlayer;
import forceitembattle.model.GameContext;
import forceitembattle.model.Team;
import java.util.Arrays;
import org.bukkit.Material;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RoundSetupTest {

    private static GameContext context(boolean runMode) {
        return new GameContext(false, runMode, false, true, false, false);
    }

    private static ForceItemPlayer player() {
        return new ForceItemPlayer(Players.mockPlayer("a"), Material.DIRT, 0, 0);
    }

    private static ForceItemPlayer onTeamWith(int teamJokers) {
        ForceItemPlayer player = player();
        Team team = new Team(1, Material.DIRT, 0, teamJokers, player);
        player.setCurrentTeam(team);
        return player;
    }

    @Nested
    class SplittingThePool {

        @Test
        void anEvenPoolSplitsEvenly() {
            assertArrayEquals(new int[] {3, 3}, RoundSetup.splitEvenly(6, 2));
        }

        @Test
        void anUnevenPoolGivesTheRemainderToTheEarlierMembers() {
            assertArrayEquals(new int[] {3, 2}, RoundSetup.splitEvenly(5, 2));
            assertArrayEquals(new int[] {2, 2, 1}, RoundSetup.splitEvenly(5, 3));
            assertArrayEquals(new int[] {1, 1, 1, 0}, RoundSetup.splitEvenly(3, 4));
        }

        /** The team's shared count is set to the full amount separately, so a lost joker would be a skip nobody could reach. */
        @Test
        void everyJokerInThePoolIsHandedOut() {
            for (int pool = 0; pool <= 20; pool++) {
                for (int members = 1; members <= 5; members++) {
                    int handedOut = Arrays.stream(RoundSetup.splitEvenly(pool, members)).sum();

                    assertEquals(pool, handedOut, "pool " + pool + " across " + members);
                }
            }
        }

        @Test
        void aSoleMemberTakesTheWholePool() {
            assertArrayEquals(new int[] {7}, RoundSetup.splitEvenly(7, 1));
        }

        @Test
        void anEmptyPoolGivesEveryoneNothing() {
            assertArrayEquals(new int[] {0, 0}, RoundSetup.splitEvenly(0, 2));
        }

        @Test
        void aTeamWithNoMembersSplitsNothing() {
            assertArrayEquals(new int[0], RoundSetup.splitEvenly(6, 0));
        }
    }

    @Nested
    class TheHotbarStack {

        @Test
        void aSoloPlayerGetsTheRoundsAllowance() {
            assertEquals(3, RoundSetup.jokersOnHotbar(player(), context(false), 3, false));
        }

        @Test
        void aSoloPlayerInRunModeGetsNoButton() {
            assertEquals(0, RoundSetup.jokersOnHotbar(player(), context(true), 3, false));
        }

        /** The pool split serves the whole roster moments later, so a stack placed here would only be overwritten. */
        @Test
        void aTeamMemberGetsNothingDuringTheCountdown() {
            assertEquals(0, RoundSetup.jokersOnHotbar(onTeamWith(6), context(false), 6, true));
        }

        @Test
        void aTeamMemberRejoiningGetsWhatTheTeamHasLeft() {
            assertEquals(2, RoundSetup.jokersOnHotbar(onTeamWith(2), context(false), 6, false));
        }

        @Test
        void aTeamWithNoJokersLeftGetsNoStack() {
            assertEquals(0, RoundSetup.jokersOnHotbar(onTeamWith(0), context(false), 6, false));
        }

        /** Preserved, not chosen: if this is made consistent, it should be by decision, not refactor drift. */
        @Test
        void runModeDoesNotSuppressTheButtonForTeams() {
            assertEquals(2, RoundSetup.jokersOnHotbar(onTeamWith(2), context(true), 6, false));
        }
    }

    @Nested
    class TheStartingKit {

        @Test
        void isThreeStoneTools() {
            assertEquals(
                    java.util.List.of(Material.STONE_AXE, Material.STONE_PICKAXE, Material.STONE_SHOVEL),
                    RoundSetup.STARTING_KIT);
        }
    }
}
