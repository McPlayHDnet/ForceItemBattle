package forceitembattle.commands;

import static forceitembattle.commands.CommandTestSupport.assertSaid;
import static forceitembattle.commands.CommandTestSupport.contextWith;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import forceitembattle.commands.player.CommandPause;
import forceitembattle.commands.player.CommandResume;
import forceitembattle.manager.Gamemanager;
import forceitembattle.model.GameState;
import forceitembattle.model.Roster;
import forceitembattle.settings.GameSetting;
import org.bukkit.GameRules;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

// A resume that forgets the daylight and weather gamerules leaves the round at a frozen midnight, with no other cover.
// Both are gated by OP_WHEN_EVENT, so both run with EVENT off (open) and on (ops only).
class CommandPauseTest {

    private ServerMock server;
    private WorldMock overworld;
    private Gamemanager gamemanager;
    private CommandPause pause;
    private CommandResume resume;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();
        this.overworld = this.server.addSimpleWorld("world");

        JavaPlugin plugin = mock(JavaPlugin.class);
        this.gamemanager = mock(Gamemanager.class);

        this.pause = new CommandPause(this.gamemanager);
        this.resume = new CommandResume(this.gamemanager);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PlayerMock join(String name) {
        return this.server.addPlayer(name);
    }

    private PlayerMock joinOp(String name) {
        PlayerMock player = join(name);
        player.setOp(true);
        return player;
    }

    private void inA(GameState state, CustomCommand command, PlayerMock player,
                     GameSetting... settings) {
        command.setContext(contextWith(state, new Roster(), settings));
        command.onCommand(player, null, command.getName(), new String[0]);
    }

    private boolean timeAdvances() {
        return Boolean.TRUE.equals(this.overworld.getGameRuleValue(GameRules.ADVANCE_TIME));
    }

    private boolean weatherAdvances() {
        return Boolean.TRUE.equals(this.overworld.getGameRuleValue(GameRules.ADVANCE_WEATHER));
    }

    @Nested
    class Pausing {

        @Test
        void aRunningRoundIsPaused() {
            PlayerMock player = join("Understudy1");

            inA(GameState.MID_GAME, pause, player);

            verify(gamemanager).pauseGame();
        }

        /** The world's clock stops with the round's, or the round resumes into a different sky. */
        @Test
        void theWorldStopsAdvancingToo() {
            PlayerMock player = join("Understudy1");

            inA(GameState.MID_GAME, pause, player);

            assertFalse(timeAdvances(), "daylight must stop with the round");
            assertFalse(weatherAdvances(), "weather must stop with the round");
        }

        @Test
        void everyoneIsToldTheGameIsPaused() {
            PlayerMock player = join("Understudy1");
            PlayerMock bystander = join("Understudy2");

            inA(GameState.MID_GAME, pause, player);

            assertSaid(bystander, "The game has been paused");
        }

        @Test
        void anAlreadyPausedRoundIsRefused() {
            PlayerMock player = join("Understudy1");

            inA(GameState.PAUSED_GAME, pause, player);

            assertSaid(player, "already paused");
            verify(gamemanager, never()).pauseGame();
        }

        @Test
        void thereIsNothingToPauseBeforeARoundStarts() {
            PlayerMock player = join("Understudy1");

            inA(GameState.PRE_GAME, pause, player);

            assertSaid(player, "already paused");
            verify(gamemanager, never()).pauseGame();
        }
    }

    @Nested
    class Resuming {

        @Test
        void aPausedRoundIsResumed() {
            PlayerMock player = join("Understudy1");

            inA(GameState.PAUSED_GAME, resume, player);

            verify(gamemanager).resumeGame();
        }

        /** A resume that forgets these leaves the round at a frozen midnight, and nothing else would notice. */
        @Test
        void theWorldStartsAdvancingAgain() {
            PlayerMock player = join("Understudy1");
            inA(GameState.MID_GAME, pause, player);

            inA(GameState.PAUSED_GAME, resume, player);

            assertTrue(timeAdvances(), "daylight must start again with the round");
            assertTrue(weatherAdvances(), "weather must start again with the round");
        }

        @Test
        void everyoneIsToldTheTimerResumed() {
            PlayerMock player = join("Understudy1");
            PlayerMock bystander = join("Understudy2");

            inA(GameState.PAUSED_GAME, resume, player);

            assertSaid(bystander, "resumed");
        }

        @Test
        void aRunningRoundIsRefused() {
            PlayerMock player = join("Understudy1");

            inA(GameState.MID_GAME, resume, player);

            assertSaid(player, "not paused");
            verify(gamemanager, never()).resumeGame();
        }
    }

    @Nested
    class TheConditionalGate {

        @Test
        void onANormalRoundAnyoneMayPauseOrResume() {
            PlayerMock player = join("Understudy1");

            inA(GameState.MID_GAME, pause, player);
            verify(gamemanager).pauseGame();

            inA(GameState.PAUSED_GAME, resume, player);
            verify(gamemanager).resumeGame();
        }

        @Test
        void onAnEventRoundANonOpMayNotPause() {
            PlayerMock player = join("Understudy1");

            inA(GameState.MID_GAME, pause, player, GameSetting.EVENT);

            assertSaid(player, "permission");
            verify(gamemanager, never()).pauseGame();
        }

        @Test
        void onAnEventRoundANonOpMayNotResume() {
            PlayerMock player = join("Understudy1");

            inA(GameState.PAUSED_GAME, resume, player, GameSetting.EVENT);

            assertSaid(player, "permission");
            verify(gamemanager, never()).resumeGame();
        }

        @Test
        void onAnEventRoundAnOpStillMay() {
            PlayerMock admin = joinOp("Admin");

            inA(GameState.MID_GAME, pause, admin, GameSetting.EVENT);
            verify(gamemanager).pauseGame();

            inA(GameState.PAUSED_GAME, resume, admin, GameSetting.EVENT);
            verify(gamemanager).resumeGame();
        }

        @Test
        void permissionIsCheckedBeforeThePhase() {
            PlayerMock player = join("Understudy1");

            inA(GameState.PRE_GAME, pause, player, GameSetting.EVENT);

            assertSaid(player, "permission");
        }
    }
}
