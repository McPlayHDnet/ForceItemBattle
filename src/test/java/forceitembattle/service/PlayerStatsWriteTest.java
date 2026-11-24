package forceitembattle.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import de.threeseconds.openapi.fibservice.client.model.FibSoloStatisticsUpdateRequestDto;
import de.threeseconds.openapi.fibservice.client.model.FibTeamMemberStatsUpdateRequestDto;
import forceitembattle.model.ForceItemPlayer;
import forceitembattle.model.Team;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/** Routing to the wrong row is silent (the stat lands somewhere), so each branch is verified. */
class PlayerStatsWriteTest {

    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private StatisticsSink statistics;

    @BeforeEach
    void setUp() {
        statistics = mock(StatisticsSink.class);
    }

    private static ForceItemPlayer player(UUID uuid) {
        Player bukkit = mock(Player.class);
        Mockito.when(bukkit.getUniqueId()).thenReturn(uuid);
        return new ForceItemPlayer(bukkit, Material.DIRT, 0, 0);
    }

    private void record(ForceItemPlayer forceItemPlayer) {
        PlayerStatsWrite.record(statistics, ALICE, forceItemPlayer,
                () -> new FibSoloStatisticsUpdateRequestDto().deathsAdd(1L),
                () -> new FibTeamMemberStatsUpdateRequestDto().deathsAdd(1L));
    }

    @Test
    void aSoloPlayerGetsASoloWrite() {
        record(player(ALICE));

        verify(statistics).updateSolo(eq(ALICE), any(FibSoloStatisticsUpdateRequestDto.class));
        verify(statistics, never()).updateMember(any(), any(), any(), any());
    }

    @Test
    void aPlayerInATeamGetsAMemberWriteAgainstTheirOwnContribution() {
        ForceItemPlayer alice = player(ALICE);
        ForceItemPlayer bob = player(BOB);
        Team team = new Team(1, Material.STONE, 0, 0, alice, bob);
        alice.setCurrentTeam(team);
        bob.setCurrentTeam(team);

        record(alice);

        verify(statistics).updateMember(
                eq(ALICE), eq(BOB), eq(ALICE), any(FibTeamMemberStatsUpdateRequestDto.class));
        verify(statistics, never()).updateSolo(any(), any());
    }

    /** An odd player count leaves someone alone in a team; they must not fall through to solo stats. */
    @Test
    void aOnePersonTeamWritesNothing() {
        ForceItemPlayer lonely = player(ALICE);
        Team team = new Team(1, Material.STONE, 0, 0, lonely);
        lonely.setCurrentTeam(team);

        record(lonely);

        verifyNoInteractions(statistics);
    }

    /** Falling through to a solo write puts a mid-round joiner on the stats page with one stray teleporter use. */
    @Test
    void aPlayerWithNoRosterEntryWritesNothing() {
        record(null);

        verifyNoInteractions(statistics);
    }

    /** A lobby spectator keeps their roster entry, so the null check never sees them and the flag must stop the write. */
    @Test
    void aSpectatorWritesNothing() {
        ForceItemPlayer spectator = player(ALICE);
        spectator.setSpectator(true);

        record(spectator);

        verifyNoInteractions(statistics);
    }

    @Test
    void aSpectatorInATeamWritesNothing() {
        ForceItemPlayer spectator = player(ALICE);
        ForceItemPlayer bob = player(BOB);
        Team team = new Team(1, Material.STONE, 0, 0, spectator, bob);
        spectator.setCurrentTeam(team);
        bob.setCurrentTeam(team);
        spectator.setSpectator(true);

        record(spectator);

        verifyNoInteractions(statistics);
    }

    @Test
    void theUnusedPayloadIsNeverBuilt() {
        boolean[] memberBuilt = {false};

        PlayerStatsWrite.record(statistics, ALICE, player(ALICE),
                () -> new FibSoloStatisticsUpdateRequestDto().deathsAdd(1L),
                () -> {
                    memberBuilt[0] = true;
                    return new FibTeamMemberStatsUpdateRequestDto();
                });

        org.junit.jupiter.api.Assertions.assertFalse(memberBuilt[0]);
    }
}
