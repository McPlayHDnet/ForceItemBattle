package forceitembattle.commands;

import static forceitembattle.commands.CommandTestSupport.assertSaid;
import static forceitembattle.commands.CommandTestSupport.screenOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import forceitembattle.commands.player.CommandSpectate;
import forceitembattle.model.GameState;
import forceitembattle.model.RoundPhase;
import org.bukkit.GameMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

// The command only takes a spectator out of spectator, never in, despite its "Toggle" description. Recorded, not
// endorsed; if a real toggle is added, someoneNotSpectatingIsSilentlyIgnored changes. The phase gate blocks creative mid-round.
class CommandSpectateTest {

    private ServerMock server;
    private RoundPhase phase;
    private CommandSpectate command;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();

        this.phase = new RoundPhase();

        this.command = new CommandSpectate(this.phase);
        ((CustomCommand) this.command).setContext(new CommandContext(null, null, null));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PlayerMock join(String name, GameMode mode) {
        PlayerMock player = this.server.addPlayer(name);
        player.setGameMode(mode);
        return player;
    }

    private void roundIsOver() {
        this.phase.moveTo(GameState.END_GAME);
    }

    private void inState(GameState state) {
        this.phase.moveTo(state);
    }

    private void run(PlayerMock player) {
        this.command.onCommand(player, null, "spectate", new String[0]);
    }

    @Test
    void afterTheRoundASpectatorIsPutBackIntoCreative() {
        PlayerMock player = join("Understudy1", GameMode.SPECTATOR);
        roundIsOver();

        run(player);

        assertEquals(GameMode.CREATIVE, player.getGameMode());
        assertSaid(player, "no longer");
    }

    /** Recorded, not endorsed: see the class note. */
    @Test
    void someoneNotSpectatingIsSilentlyIgnored() {
        PlayerMock player = join("Understudy1", GameMode.SURVIVAL);
        roundIsOver();

        run(player);

        assertEquals(GameMode.SURVIVAL, player.getGameMode(),
                "there is no branch that enters spectator mode");
        assertTrue(screenOf(player).isEmpty(), "and nothing is said about it either");
    }

    @Test
    void midRoundItIsRefused() {
        PlayerMock player = join("Understudy1", GameMode.SPECTATOR);
        inState(GameState.MID_GAME);

        run(player);

        assertSaid(player, "after the game end");
        assertEquals(GameMode.SPECTATOR, player.getGameMode());
    }

    /** The clock stops above zero during a pause, so a counter-based gate would agree only by accident. */
    @Test
    void aPauseIsNotTheEnd() {
        PlayerMock player = join("Understudy1", GameMode.SPECTATOR);
        inState(GameState.PAUSED_GAME);

        run(player);

        assertEquals(GameMode.SPECTATOR, player.getGameMode());
    }

    /** Before any round the clock holds the configured duration, which is where a counter gate and the phase disagree. */
    @Test
    void beforeAnyRoundItIsRefused() {
        PlayerMock player = join("Understudy1", GameMode.SPECTATOR);
        inState(GameState.PRE_GAME);

        run(player);

        assertSaid(player, "after the game end");
        assertEquals(GameMode.SPECTATOR, player.getGameMode());
    }
}
