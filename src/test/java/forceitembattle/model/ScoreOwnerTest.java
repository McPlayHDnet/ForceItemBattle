package forceitembattle.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import forceitembattle.Players;
import forceitembattle.manager.Gamemanager;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

// Both implementations get the same assertions: a team and a solo player must be interchangeable as the thing that scores.
// The double-application tests pin that advancing or initialising per member rather than per owner applies twice.
class ScoreOwnerTest {

    private static final Material FIRST = Material.DIRT;
    private static final Material SECOND = Material.STONE;
    private static final Material THIRD = Material.OAK_LOG;
    private static final Material FOURTH = Material.SAND;

    private static ForceItemPlayer player(String name) {
        return new ForceItemPlayer(Players.mockPlayer(name), FIRST, 3, 7);
    }

    private static ScoreOwner solo() {
        return player("a").scoreOwner();
    }

    private static ScoreOwner team() {
        ForceItemPlayer alice = player("a");
        ForceItemPlayer bob = player("b");
        Team team = new Team(1, FIRST, 7, 3, alice, bob);
        alice.setCurrentTeam(team);
        bob.setCurrentTeam(team);
        return team;
    }

    private static void bothImplementations(java.util.function.Consumer<ScoreOwner> assertions) {
        assertions.accept(solo());
        assertions.accept(team());
    }

    @Nested
    class StartRound {

        @Test
        void assignsThePairAndZeroesTheScore() {
            bothImplementations(owner -> {
                owner.record(new ForceItem(SECOND, "00:10", 1L, new BackToBack(false), false, null));

                owner.startRound(FIRST, SECOND, 5_000L);

                assertEquals(0, owner.score());
                assertEquals(FIRST, owner.material());
                assertEquals(SECOND, owner.nextMaterial());
                assertEquals(5_000L, owner.itemAssignedAt());
            });
        }
    }

    @Nested
    class Advance {

        @Test
        void movesCurrentToPreviousAndNextToCurrent() {
            bothImplementations(owner -> {
                owner.startRound(FIRST, SECOND, 1_000L);

                owner.advance(THIRD, 2_000L);

                assertEquals(FIRST, owner.previousMaterial());
                assertEquals(SECOND, owner.material());
                assertEquals(THIRD, owner.nextMaterial());
                assertEquals(2_000L, owner.itemAssignedAt());
            });
        }

        /** Why advance is called once per owner and not once per member. */
        @Test
        void applyingItTwiceSkipsTheQueuedItemRatherThanAdvancingTwice() {
            bothImplementations(owner -> {
                owner.startRound(FIRST, SECOND, 1_000L);

                owner.advance(THIRD, 2_000L);
                owner.advance(THIRD, 2_000L);

                // SECOND was never hunted; current and next both collapsed onto THIRD
                assertEquals(THIRD, owner.material());
                assertEquals(THIRD, owner.nextMaterial());
            });
        }

        @Test
        void previousIsNullBeforeTheFirstAdvance() {
            bothImplementations(owner -> {
                owner.startRound(FIRST, SECOND, 1_000L);

                assertNull(owner.previousMaterial());
            });
        }
    }

    @Nested
    class AssignMaterials {

        @Test
        void replacesThePairAndLeavesTheScoreAndClockAlone() {
            bothImplementations(owner -> {
                owner.startRound(FIRST, SECOND, 1_000L);
                owner.record(new ForceItem(FIRST, "00:10", 1L, new BackToBack(false), false, null));

                owner.assignMaterials(THIRD, FOURTH);

                assertEquals(THIRD, owner.material());
                assertEquals(FOURTH, owner.nextMaterial());
                assertEquals(1, owner.score());
                assertEquals(1_000L, owner.itemAssignedAt());
            });
        }
    }

    @Nested
    class Jokers {

        @Test
        void spendingDrawsDownAndStopsAtZero() {
            bothImplementations(owner -> {
                owner.setJokers(2);

                assertEquals(1, owner.spendJoker());
                assertEquals(0, owner.spendJoker());
                assertEquals(0, owner.spendJoker());
            });
        }
    }

    /** {@code Gamemanager.activeScoreOwners()} de-duplicates per-player roster entries by owner into one per team. */
    @Nested
    class Deduplication {

        @Test
        void bothMembersOfATeamCollapseToOneOwner() {
            ForceItemPlayer alice = player("a");
            ForceItemPlayer bob = player("b");
            Team team = new Team(1, FIRST, 0, 0, alice, bob);
            alice.setCurrentTeam(team);
            bob.setCurrentTeam(team);

            List<ScoreOwner> owners = Stream.of(alice, bob)
                    .map(ForceItemPlayer::scoreOwner)
                    .distinct()
                    .toList();

            assertEquals(1, owners.size());
            assertSame(team, owners.get(0));
        }

        @Test
        void soloPlayersStayDistinct() {
            ForceItemPlayer alice = player("a");
            ForceItemPlayer bob = player("b");

            List<ScoreOwner> owners = Stream.of(alice, bob)
                    .map(ForceItemPlayer::scoreOwner)
                    .distinct()
                    .toList();

            assertEquals(2, owners.size());
        }
    }

    /** One holder for the streak, so a team's bump and reset cannot touch different sets of players. */
    @Nested
    class BackToBackStreak {

        @Test
        void startsAtZero() {
            bothImplementations(owner -> assertEquals(0, owner.backToBackStreak()));
        }

        @Test
        void bumpingExtendsTheChain() {
            bothImplementations(owner -> {
                owner.bumpStreak();
                owner.bumpStreak();
                owner.bumpStreak();

                assertEquals(3, owner.backToBackStreak());
            });
        }

        @Test
        void resettingEndsIt() {
            bothImplementations(owner -> {
                owner.bumpStreak();
                owner.bumpStreak();
                owner.resetStreak();

                assertEquals(0, owner.backToBackStreak());
            });
        }

        @Test
        void everyMemberOfATeamSeesTheSameChain() {
            ForceItemPlayer alice = player("a");
            ForceItemPlayer bob = player("b");
            Team team = new Team(1, FIRST, 7, 3, alice, bob);
            alice.setCurrentTeam(team);
            bob.setCurrentTeam(team);

            alice.scoreOwner().bumpStreak();

            assertEquals(1, alice.backToBackStreak());
            assertEquals(1, bob.backToBackStreak(),
                    "a teammate who was not the finder is on the same chain");
        }

        @Test
        void aResetByEitherMemberEndsItForBoth() {
            ForceItemPlayer alice = player("a");
            ForceItemPlayer bob = player("b");
            Team team = new Team(1, FIRST, 7, 3, alice, bob);
            alice.setCurrentTeam(team);
            bob.setCurrentTeam(team);

            alice.scoreOwner().bumpStreak();
            bob.scoreOwner().resetStreak();

            assertEquals(0, alice.backToBackStreak());
            assertEquals(0, bob.backToBackStreak());
        }

        @Test
        void soloChainsAreIndependent() {
            ForceItemPlayer alice = player("a");
            ForceItemPlayer bob = player("b");

            alice.scoreOwner().bumpStreak();

            assertEquals(1, alice.backToBackStreak());
            assertEquals(0, bob.backToBackStreak());
        }
    }
}
