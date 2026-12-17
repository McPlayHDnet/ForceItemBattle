package forceitembattle.commands;

import static forceitembattle.commands.CommandTestSupport.assertSaid;
import static forceitembattle.commands.CommandTestSupport.screenOf;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import forceitembattle.commands.player.CommandShout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

// The mode lives in a static Set<Player> on the command class, which outlives every instance, hence
// eachTestStartsWithShoutModeOff. It is never cleaned on quit; not asserted, noted for suite-only failures.
class CommandShoutTest {

    private ServerMock server;
    private CommandShout command;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();
        this.command = new CommandShout();
        ((CustomCommand) this.command).setContext(new CommandContext(null, null, null));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PlayerMock join(String name) {
        return this.server.addPlayer(name);
    }

    private void run(PlayerMock player, String... args) {
        this.command.onCommand(player, null, "shout", args);
    }

    @Test
    void eachTestStartsWithShoutModeOff() {
        assertFalse(CommandShout.isShouting(join("Understudy1")));
    }

    @Nested
    class TheMode {

        @Test
        void noArgumentTurnsItOn() {
            PlayerMock player = join("Understudy1");

            run(player);

            assertTrue(CommandShout.isShouting(player));
            assertSaid(player, "ON");
        }

        @Test
        void runningItAgainTurnsItOff() {
            PlayerMock player = join("Understudy1");

            run(player);
            screenOf(player);
            run(player);

            assertFalse(CommandShout.isShouting(player));
            assertSaid(player, "OFF");
        }

        @Test
        void oneShoutingPlayerDoesNotShoutForEveryone() {
            PlayerMock shouter = join("Understudy1");
            PlayerMock quiet = join("Understudy2");

            run(shouter);

            assertTrue(CommandShout.isShouting(shouter));
            assertFalse(CommandShout.isShouting(quiet));
        }

        @Test
        void nobodyElseHearsTheToggle() {
            PlayerMock shouter = join("Understudy1");
            PlayerMock bystander = join("Understudy2");

            run(shouter);

            assertTrue(screenOf(bystander).isEmpty());
        }
    }

    @Nested
    class TheOneShot {

        @Test
        void aMessageIsBroadcastToEveryone() {
            PlayerMock shouter = join("Understudy1");
            PlayerMock bystander = join("Understudy2");

            run(shouter, "hello", "everyone");

            String heard = screenOf(bystander);
            assertTrue(heard.contains("Understudy1"), heard);
            assertTrue(heard.contains("hello everyone"), "the words are rejoined:\n" + heard);
        }

        @Test
        void itDoesNotTurnTheModeOn() {
            PlayerMock shouter = join("Understudy1");

            run(shouter, "hello");

            assertFalse(CommandShout.isShouting(shouter));
        }

        @Test
        void itDoesNotTurnTheModeOffEither() {
            PlayerMock shouter = join("Understudy1");
            run(shouter);

            run(shouter, "hello");

            assertTrue(CommandShout.isShouting(shouter));
        }

        @Test
        void theShouterHearsTheirOwnShout() {
            PlayerMock shouter = join("Understudy1");

            run(shouter, "hello");

            assertSaid(shouter, "hello");
        }
    }
}
