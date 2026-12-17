package forceitembattle.listener;

import forceitembattle.model.GameState;
import forceitembattle.model.RoundPhase;
import forceitembattle.util.Scheduler;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

// Scheduler is pointed at a registered PluginMock so handlers can be driven with tick(); it is reset in teardown
// because the field is static and outlives the mocked server.
abstract class ListenerTestBase {

    protected ServerMock server;
    protected WorldMock world;
    protected RoundPhase roundPhase;

    @BeforeEach
    void setUpServer() {
        this.server = MockBukkit.mock();
        this.world = this.server.addSimpleWorld("world");
        this.roundPhase = new RoundPhase();
        Scheduler.init(MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDownServer() {
        Scheduler.reset();
        MockBukkit.unmock();
    }

    /** A listener that schedules has done nothing observable until this is called. */
    protected void tick(long ticks) {
        this.server.getScheduler().performTicks(ticks);
    }

    protected PlayerMock player(String name) {
        return this.server.addPlayer(name);
    }

    protected void phase(GameState state) {
        this.roundPhase.moveTo(state);
    }

    protected Location at(double x, double y, double z) {
        return new Location(this.world, x, y, z);
    }
}
