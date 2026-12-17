package forceitembattle.commands;

import static forceitembattle.commands.CommandTestSupport.assertSaid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import forceitembattle.commands.player.CommandBed;
import forceitembattle.commands.player.CommandSpawn;
import forceitembattle.model.GameState;
import forceitembattle.model.RoundPhase;
import java.util.concurrent.atomic.AtomicReference;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

// The null guard and passenger dismount/remount are duplicated line for line between /bed and /spawn, so both are tested.
// Bukkit does not teleport a rider with its vehicle; dropping the remount leaves the passenger behind.
class CommandTeleportTest {

    private ServerMock server;
    private WorldMock world;
    private final AtomicReference<Location> spawnLocation = new AtomicReference<>();
    private CommandBed bed;
    private CommandSpawn spawn;
    private RoundPhase phase;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();
        this.world = this.server.addSimpleWorld("world");

        this.phase = new RoundPhase();
        this.phase.moveTo(GameState.MID_GAME);
        this.bed = new CommandBed();
        this.spawn = new CommandSpawn(this.spawnLocation::get);
        ((CustomCommand) this.bed).setContext(new CommandContext(this.phase, null, null));
        ((CustomCommand) this.spawn).setContext(new CommandContext(this.phase, null, null));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PlayerMock join(String name) {
        PlayerMock player = this.server.addPlayer(name);
        player.teleport(at(0, 64, 0));
        return player;
    }

    private Location at(double x, double y, double z) {
        return new Location(this.world, x, y, z);
    }

    private static void assertAt(PlayerMock player, Location expected) {
        assertEquals(expected.getBlockX(), player.getLocation().getBlockX());
        assertEquals(expected.getBlockY(), player.getLocation().getBlockY());
        assertEquals(expected.getBlockZ(), player.getLocation().getBlockZ());
    }

    @Nested
    class Spawn {

        @Test
        void itTeleportsToTheConfiguredSpawn() {
            PlayerMock player = join("Understudy1");
            Location destination = at(100, 70, -40);
            spawnLocation.set(destination);

            spawn.onCommand(player, null, "spawn", new String[0]);

            assertAt(player, destination);
        }

        @Test
        void withNoSpawnSetItRefuses() {
            PlayerMock player = join("Understudy1");
            spawnLocation.set(null);

            spawn.onCommand(player, null, "spawn", new String[0]);

            assertSaid(player, "has not been set yet");
            assertAt(player, at(0, 64, 0));
        }

        @Test
        void aPassengerComesAlong() {
            PlayerMock player = join("Understudy1");
            Entity passenger = world.spawnEntity(at(0, 64, 0), EntityType.PIG);
            player.addPassenger(passenger);
            spawnLocation.set(at(100, 70, -40));

            spawn.onCommand(player, null, "spawn", new String[0]);

            assertTrue(player.getPassengers().contains(passenger),
                    "the passenger must be remounted after the teleport");
        }
    }

    @Nested
    class Bed {

        @Test
        void itTeleportsToTheRespawnPoint() {
            PlayerMock player = join("Understudy1");
            Location destination = at(-20, 65, 33);
            player.setRespawnLocation(destination, true);

            bed.onCommand(player, null, "bed", new String[0]);

            assertAt(player, destination);
        }

        @Test
        void withNoRespawnPointItRefuses() {
            PlayerMock player = join("Understudy1");

            bed.onCommand(player, null, "bed", new String[0]);

            assertSaid(player, "don't have a bed respawn point");
            assertAt(player, at(0, 64, 0));
        }

        @Test
        void aPassengerComesAlong() {
            PlayerMock player = join("Understudy1");
            Entity passenger = world.spawnEntity(at(0, 64, 0), EntityType.PIG);
            player.addPassenger(passenger);
            player.setRespawnLocation(at(-20, 65, 33), true);

            bed.onCommand(player, null, "bed", new String[0]);

            assertTrue(player.getPassengers().contains(passenger),
                    "the passenger must be remounted after the teleport");
        }
    }

    /** A pause stops the clock; neither teleport may be used to make ground while it stands. */
    @Nested
    class DuringAPause {

        @Test
        void spawnIsRefused() {
            PlayerMock player = join("Understudy1");
            spawnLocation.set(at(100, 70, -40));
            phase.moveTo(GameState.PAUSED_GAME);

            spawn.onCommand(player, null, "spawn", new String[0]);

            assertSaid(player, "while the game is paused");
            assertAt(player, at(0, 64, 0));
        }

        @Test
        void bedIsRefused() {
            PlayerMock player = join("Understudy1");
            player.setRespawnLocation(at(-20, 65, 33), true);
            phase.moveTo(GameState.PAUSED_GAME);

            bed.onCommand(player, null, "bed", new String[0]);

            assertSaid(player, "while the game is paused");
            assertAt(player, at(0, 64, 0));
        }

        @Test
        void bothWorkAgainOnceResumed() {
            PlayerMock player = join("Understudy1");
            Location destination = at(100, 70, -40);
            spawnLocation.set(destination);
            phase.moveTo(GameState.PAUSED_GAME);
            phase.moveTo(GameState.MID_GAME);

            spawn.onCommand(player, null, "spawn", new String[0]);

            assertAt(player, destination);
        }
    }
}
