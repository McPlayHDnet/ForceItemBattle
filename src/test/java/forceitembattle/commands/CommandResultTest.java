package forceitembattle.commands;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import forceitembattle.ceremony.ResultStage;
import forceitembattle.commands.player.CommandResult;
import forceitembattle.manager.Gamemanager;
import forceitembattle.manager.TeamsManager;
import forceitembattle.model.ResultCeremony;
import forceitembattle.model.Roster;
import forceitembattle.model.Team;
import forceitembattle.service.MatchHistoryReporter;
import forceitembattle.settings.GameSetting;
import forceitembattle.settings.GameSettings;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Only the refusals: opening a result screen is out of scope here. */
class CommandResultTest {

    private ServerMock server;
    private GameSettings settings;
    private TeamsManager teamManager;
    private Roster roster;
    private CommandResult command;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();
        this.settings = mock(GameSettings.class);
        this.teamManager = mock(TeamsManager.class);
        this.roster = new Roster();

        Gamemanager gamemanager = mock(Gamemanager.class);
        MatchHistoryReporter matchHistory = mock(MatchHistoryReporter.class);

        when(gamemanager.getMatchHistory()).thenReturn(matchHistory);
        when(matchHistory.getMatchId()).thenReturn(UUID.randomUUID());

        // The reveal only runs once the round is over.
        forceitembattle.model.RoundPhase phase = new forceitembattle.model.RoundPhase();
        phase.moveTo(forceitembattle.model.GameState.END_GAME);

        this.command = new CommandResult(gamemanager, phase, this.roster, this.settings, this.teamManager, mock(ResultCeremony.class), mock(ResultStage.class));
        ((CustomCommand) this.command).setContext(new CommandContext(phase, null, this.roster));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void assertTold(PlayerMock player, String expected) {
        String said = player.nextMessage();
        assertTrue(said != null && PlainTextComponentSerializer.plainText()
                        .serialize(net.kyori.adventure.text.Component.text(said)).contains(expected),
                "expected to be told " + expected + " but got " + said);
    }

    private PlayerMock run(String argument) {
        PlayerMock player = this.server.addPlayer("Understudy1");
        this.command.onCommand(player, null, "result", new String[]{argument});
        return player;
    }

    @Nested
    class TeamArguments {

        @BeforeEach
        void teamsAreOn() {
            when(settings.isSettingEnabled(GameSetting.TEAM)).thenReturn(true);
            when(teamManager.getTeams()).thenReturn(List.of(mock(Team.class)));
        }

        @Test
        void textThatIsNotANumberIsRefused() {
            assertTold(run("#banana"), "Invalid team.");
        }

        @Test
        void aTeamNumberPastTheEndIsRefused() {
            assertDoesNotThrow(() -> assertTold(run("#99"), "Invalid team."));
        }

        @Test
        void teamZeroIsRefused() {
            assertTold(run("#0"), "Invalid team.");
        }

        @Test
        void aNegativeTeamNumberIsRefused() {
            assertTold(run("#-1"), "Invalid team.");
        }
    }

    @Nested
    class SoloArguments {

        @BeforeEach
        void teamsAreOff() {
            when(settings.isSettingEnabled(GameSetting.TEAM)).thenReturn(false);
        }

        @Test
        void textThatIsNotAUuidIsRefused() {
            assertTold(run("not-a-uuid"), "Invalid UUID.");
        }

        @Test
        void aUuidNobodyOnTheRosterHoldsIsRefused() {
            assertDoesNotThrow(() ->
                    assertTold(run(UUID.randomUUID().toString()), "Nobody with that id played this round."));
        }
    }
}
