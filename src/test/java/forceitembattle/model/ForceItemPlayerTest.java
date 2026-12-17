package forceitembattle.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import forceitembattle.Players;
import java.util.List;
import java.util.UUID;
import org.bukkit.Material;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** {@code active*} follows the team when there is one and the plain accessors never do; a mistake either way is silent. */
class ForceItemPlayerTest {

    private static final Material OWN = Material.DIRT;
    private static final Material TEAM_CURRENT = Material.STONE;
    private static final Material TEAM_NEXT = Material.OAK_LOG;
    private static final Material TEAM_PREVIOUS = Material.SAND;

    private static ForceItemPlayer solo() {
        ForceItemPlayer player = new ForceItemPlayer(Players.mockPlayer("a"), OWN, 3, 7);
        player.own().setNextMaterial(Material.GRAVEL);
        player.own().setPreviousMaterial(Material.CLAY);
        player.own().setLastItemAssignedAt(1_000L);
        return player;
    }

    private static Team teamOf(ForceItemPlayer... members) {
        Team team = new Team(1, TEAM_CURRENT, 42, 9, members);
        team.setNextMaterial(TEAM_NEXT);
        team.setPreviousMaterial(TEAM_PREVIOUS);
        team.setLastItemAssignedAt(5_000L);
        for (ForceItemPlayer member : members) {
            member.setCurrentTeam(team);
        }
        return team;
    }

    @Nested
    class Solo {

        @Test
        void activeAccessorsFallBackToOwnFields() {
            ForceItemPlayer player = solo();

            assertFalse(player.isInTeam());
            assertEquals(OWN, player.activeMaterial());
            assertEquals(Material.GRAVEL, player.activeNextMaterial());
            assertEquals(Material.CLAY, player.activePreviousMaterial());
            assertEquals(3, player.activeJokers());
            assertEquals(7, player.activeScore());
            assertEquals(1_000L, player.activeItemAssignedAt());
        }

        /** Asking {@code isSettingEnabled(TEAM)} then dereferencing {@code currentTeam()} throws for a countdown joiner with no team. */
        @Test
        void aParticipantWithNoTeamIsSoloWhateverTheRoundWasConfiguredFor() {
            ForceItemPlayer player = solo();

            assertFalse(player.isInTeam());
            assertNull(player.currentTeam());
            assertEquals(List.of(player), player.squad());
            assertTrue(player.teammate().isEmpty());
        }

        @Test
        void squadIsJustThisPlayerAndThereIsNoTeammate() {
            ForceItemPlayer player = solo();

            assertEquals(1, player.squad().size());
            assertSame(player, player.squad().get(0));
            assertTrue(player.teammate().isEmpty());
        }

        @Test
        void spendingAJokerDrawsFromOwnPool() {
            ForceItemPlayer player = solo();

            assertEquals(2, player.spendJoker());
            assertEquals(2, player.activeJokers());
            assertEquals(2, player.own().jokers());
        }

        @Test
        void jokersNeverGoNegative() {
            ForceItemPlayer player = new ForceItemPlayer(Players.mockPlayer("a"), OWN, 0, 0);

            assertEquals(0, player.spendJoker());
            assertEquals(0, player.activeJokers());
        }

        @Test
        void foundItemIsCreditedToThePlayer() {
            ForceItemPlayer player = solo();
            ForceItem item = forceItem(Material.STONE);

            player.recordFoundItem(item);

            assertEquals(8, player.activeScore());
            assertEquals(8, player.own().score());
            assertEquals(1, player.foundItems().size());
            assertSame(item, player.foundItems().get(0));
        }
    }

    @Nested
    class InATeam {

        @Test
        void activeAccessorsFollowTheTeam() {
            ForceItemPlayer player = solo();
            teamOf(player);

            assertTrue(player.isInTeam());
            assertEquals(TEAM_CURRENT, player.activeMaterial());
            assertEquals(TEAM_NEXT, player.activeNextMaterial());
            assertEquals(TEAM_PREVIOUS, player.activePreviousMaterial());
            assertEquals(9, player.activeJokers());
            assertEquals(42, player.activeScore());
            assertEquals(5_000L, player.activeItemAssignedAt());
        }

        @Test
        void plainAccessorsStillReportOwnFields() {
            ForceItemPlayer player = solo();
            teamOf(player);

            assertEquals(OWN, player.own().material());
            assertEquals(Material.GRAVEL, player.own().nextMaterial());
            assertEquals(Material.CLAY, player.own().previousMaterial());
            assertEquals(3, player.own().jokers());
            assertEquals(7, player.own().score());
            assertEquals(1_000L, player.own().itemAssignedAt());
        }

        @Test
        void spendingAJokerDrawsFromTheSharedPoolNotTheOwnField() {
            ForceItemPlayer alice = solo();
            ForceItemPlayer bob = new ForceItemPlayer(Players.mockPlayer("b"), OWN, 3, 0);
            teamOf(alice, bob);

            assertEquals(8, alice.spendJoker());

            // both members see the spend...
            assertEquals(8, alice.activeJokers());
            assertEquals(8, bob.activeJokers());
            // ...and neither player's own field was touched
            assertEquals(3, alice.own().jokers());
            assertEquals(3, bob.own().jokers());
        }

        @Test
        void foundItemIsCreditedToTheTeamNotThePlayer() {
            ForceItemPlayer alice = solo();
            ForceItemPlayer bob = new ForceItemPlayer(Players.mockPlayer("b"), OWN, 3, 0);
            Team team = teamOf(alice, bob);
            ForceItem item = forceItem(Material.STONE);

            alice.recordFoundItem(item);

            assertEquals(43, team.score());
            assertEquals(43, alice.activeScore());
            assertEquals(43, bob.activeScore());
            // the player's own score and found-list stay empty; the team owns both
            assertEquals(7, alice.own().score());
            assertTrue(alice.foundItems().isEmpty());
            assertEquals(1, team.foundItems().size());
        }

        @Test
        void squadIsTheWholeTeamAndTeammateIsTheOtherMember() {
            ForceItemPlayer alice = solo();
            ForceItemPlayer bob = new ForceItemPlayer(Players.mockPlayer("b"), OWN, 3, 0);
            teamOf(alice, bob);

            assertEquals(2, alice.squad().size());
            assertSame(bob, alice.teammate().orElseThrow());
            assertSame(alice, bob.teammate().orElseThrow());
        }

        /** An odd player count leaves someone alone in a team: "in a team" for every read, but no teammate, so no member/team stat writes. */
        @Test
        void aOnePersonTeamHasNoTeammate() {
            ForceItemPlayer lonely = solo();
            teamOf(lonely);

            assertTrue(lonely.isInTeam());
            assertTrue(lonely.teammate().isEmpty());
            assertEquals(1, lonely.squad().size());
        }
    }

    @Nested
    class Routing {

        @Test
        void aSoloPlayerOwnsTheirOwnScore() {
            ForceItemPlayer player = solo();

            assertFalse(player.scoreOwner() instanceof Team);
            assertEquals(1, player.scoreOwner().members().size());
            assertSame(player, player.scoreOwner().members().get(0));
        }

        @Test
        void joiningATeamHandsTheTeamTheOwnership() {
            ForceItemPlayer player = solo();
            Team team = teamOf(player);

            assertSame(team, player.scoreOwner());
        }

        /** Ownership is a reference now, so the SoloScore must be retained rather than rebuilt, and nothing else pins that. */
        @Test
        void leavingATeamRestoresTheOwnValuesUnchanged() {
            ForceItemPlayer player = solo();
            Team team = teamOf(player);
            player.recordFoundItem(forceItem(Material.STONE));
            player.spendJoker();

            assertEquals(43, player.activeScore());
            assertEquals(8, player.activeJokers());

            player.setCurrentTeam(null);

            assertFalse(player.isInTeam());
            assertEquals(7, player.activeScore());
            assertEquals(3, player.activeJokers());
            assertEquals(OWN, player.activeMaterial());
            assertTrue(player.foundItems().isEmpty());
            // ...and the team kept everything it was credited with
            assertEquals(43, team.score());
            assertEquals(1, team.foundItems().size());
        }

        /** Writing own values while on a team updates a copy nobody reads; only {@code model/} can, so this must not compile outside it. */
        @Test
        void writingTheOwnValuesWhileOnATeamLeavesTheActiveOnesAlone() {
            ForceItemPlayer player = solo();
            teamOf(player);

            player.own().setCurrentScore(99);

            assertEquals(99, player.own().score());
            assertEquals(42, player.activeScore());
        }

        @Test
        void bothMembersShareOneOwner() {
            ForceItemPlayer alice = solo();
            ForceItemPlayer bob = new ForceItemPlayer(Players.mockPlayer("b"), OWN, 3, 0);
            teamOf(alice, bob);

            assertSame(alice.scoreOwner(), bob.scoreOwner());
        }
    }

    @Test
    void previousMaterialIsNullBeforeTheFirstAdvance() {
        ForceItemPlayer player = new ForceItemPlayer(Players.mockPlayer("a"), OWN, 0, 0);

        assertNull(player.own().previousMaterial());
        assertNull(player.activePreviousMaterial());
    }

    private static ForceItem forceItem(Material material) {
        return new ForceItem(material, "00:10", System.currentTimeMillis(),
                new BackToBack(false), false, UUID.randomUUID());
    }
}
