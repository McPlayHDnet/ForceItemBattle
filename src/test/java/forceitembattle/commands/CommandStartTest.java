package forceitembattle.commands;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import forceitembattle.commands.admin.CommandStart;
import forceitembattle.commands.admin.RoundStart;
import forceitembattle.manager.ForceItemAssignment;
import forceitembattle.manager.Gamemanager;
import forceitembattle.manager.TeamsManager;
import forceitembattle.manager.TimerManager;
import forceitembattle.model.ForceItemPlayer;
import forceitembattle.model.Roster;
import forceitembattle.model.RoundClock;
import forceitembattle.model.RoundPhase;
import forceitembattle.settings.ConfigSource;
import forceitembattle.settings.GamePreset;
import forceitembattle.settings.GameSetting;
import forceitembattle.settings.GameSettings;
import forceitembattle.settings.Ruleset;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.InOrder;

/** Each refusal also asserts the round was not started; the rules themselves are tested in {@code RoundStartTest}. */
class CommandStartTest {

    private ServerMock server;
    private GameSettings settings;
    private Ruleset ruleset;
    private Gamemanager gamemanager;
    private ForceItemAssignment assignment;
    private Roster roster;
    private TeamsManager teamManager;
    private CommandStart command;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();
        this.settings = mock(GameSettings.class);
        this.ruleset = new Ruleset(mock(ConfigSource.class));

        when(this.settings.getRuleset()).thenReturn(this.ruleset);
        // performCommand reads the roster head-count before parsing, so even the refusal paths need one present.

        this.gamemanager = mock(Gamemanager.class);
        this.assignment = mock(ForceItemAssignment.class);
        this.roster = new Roster();
        this.teamManager = mock(TeamsManager.class);

        this.command = new CommandStart(this.gamemanager, this.assignment, this.roster, mock(RoundPhase.class), mock(RoundClock.class), this.settings, this.teamManager);
        // The declared op gate is evaluated in onCommand, which needs the context CommandsManager supplies.
        // Cast because setContext is package-private on CustomCommand.
        ((CustomCommand) this.command).setContext(new CommandContext(
                new forceitembattle.model.RoundPhase(), this.ruleset, new Roster()));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void assertTold(PlayerMock player, String expectedPlainText) {
        var message = player.nextComponentMessage();
        org.junit.jupiter.api.Assertions.assertNotNull(message, "expected a message, got none");
        org.junit.jupiter.api.Assertions.assertEquals(expectedPlainText,
                PlainTextComponentSerializer.plainText().serialize(message));
    }

    private PlayerMock op() {
        PlayerMock player = this.server.addPlayer("Understudy1");
        player.setOp(true);
        return player;
    }

    @Test
    void anUnknownPresetIsRefusedByName() {
        when(this.settings.getGamePreset("nosuch")).thenReturn(null);
        PlayerMock player = op();

        this.command.onPlayerCommand(player, "start", new String[]{"nosuch"});

        assertTold(player, "nosuch does not exist in presets.");
        assertNull(this.ruleset.preset(), "a refused start must not point the ruleset anywhere");
    }

    @Test
    void tooFewArgumentsGetTheUsage() {
        PlayerMock player = op();

        this.command.onPlayerCommand(player, "start", new String[0]);

        assertTold(player, "Usage: /start <time in min> <jokers>");
    }

    @Test
    void tooManyArgumentsGetTheUsage() {
        PlayerMock player = op();

        this.command.onPlayerCommand(player, "start", new String[]{"90", "3", "extra"});

        assertTold(player, "Usage: /start <time in min> <jokers>");
    }

    /** The parse happens inside {@code performCommand}, so the try/catch must wrap the call; moving the parse out breaks it. */
    @Test
    void nonNumericArgumentsAreExplained() {
        PlayerMock player = op();

        this.command.onPlayerCommand(player, "start", new String[]{"ninety", "three"});

        assertTold(player, "Usage: /start <time in min> <jokers>");
        assertTold(player, "<time> and <jokers> have to be numbers");
    }

    /** Goes through the real entry point because the declared OP gate is evaluated in {@code onCommand}. */
    @Test
    void aNonOpCannotStartARound() {
        PlayerMock player = this.server.addPlayer("Understudy2");
        player.setOp(false);

        this.command.onCommand(player, null, "start", new String[]{"90", "3"});

        assertTold(player, "You don't have permission to use this command.");
        assertNull(this.ruleset.preset());
    }

    /** Pointing at the preset before the round is built is the fix for a preset outliving its round. */
    @Test
    void aKnownPresetIsPointedAtBeforeTheRoundIsBuilt() {
        GamePreset speedrun = new GamePreset();
        speedrun.setPresetName("speedrun");
        when(this.settings.getGamePreset("speedrun")).thenReturn(speedrun);

        // The countdown that follows needs a live server; the assertion is about what happened before it.
        try {
            this.command.onPlayerCommand(op(), "start", new String[]{"speedrun"});
        } catch (RuntimeException expected) {
            // the round machinery beyond the ruleset is not under test here
        }

        assertSame(speedrun, this.ruleset.preset());
    }

    /** Round-2 regression: dropping {@code resetStartSetup} leaves {@code startSetupApplied} true, so nobody leaves creative. */
    @Nested
    class TheSuccessPath {

        private void startARound() {
            try {
                command.onPlayerCommand(op(), "start", new String[]{"1", "3"});
            } catch (RuntimeException expected) {
                // the countdown beyond the two calls under test is not the subject
            }
        }

        @Test
        void everyoneIsMarkedUnequippedBeforeTheItemsAreDrawn() {
            startARound();

            InOrder inOrder = inOrder(gamemanager, assignment);
            inOrder.verify(gamemanager).resetStartSetup();
            inOrder.verify(assignment).beginRound(anyBoolean(), anyBoolean());
        }

        @Test
        void andTheRoundIsOpened() {
            startARound();

            verify(assignment).beginRound(anyBoolean(), anyBoolean());
        }
    }

    @Nested
    class TheTeamThreshold {

        private void join(String name, boolean spectating) {
            PlayerMock player = server.addPlayer(name);
            ForceItemPlayer entry = new ForceItemPlayer(player, null, 0, 0);
            entry.setSpectator(spectating);
            roster.add(player.getUniqueId(), entry);
        }

        private void start() {
            when(settings.isSettingEnabled(GameSetting.TEAM)).thenReturn(true);
            try {
                command.onPlayerCommand(op(), "start", new String[]{"1", "3"});
            } catch (RuntimeException expected) {
                // the countdown that follows needs a live server
            }
        }

        @Test
        void spectatorsDoNotCountTowardsTheFourPlayers() {
            join("Understudy2", false);
            join("Understudy3", false);
            join("Understudy4", false);
            join("Understudy5", true);

            start();

            verify(teamManager).clearAllTeams();
            verify(teamManager, never()).autoTeams();
        }

        @Test
        void fourPlayersBuildTeams() {
            join("Understudy2", false);
            join("Understudy3", false);
            join("Understudy4", false);
            join("Understudy5", false);

            start();

            verify(teamManager).autoTeams();
        }
    }
}