package forceitembattle.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

// Executable copy of the harness idiom: Scheduler.init(MockBukkit.createMockPlugin()) in setup, performTicks(n) to
// advance, Scheduler.reset() in teardown, since the static plugin outlives the server and leaks across test classes.
class SchedulerHarnessTest {

    private ServerMock server;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();
        Scheduler.init(MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown() {
        Scheduler.reset();
        MockBukkit.unmock();
    }

    @Test
    @DisplayName("a delayed body waits for its delay, then runs")
    void delayedSyncBodyRunsWhenTicksArePerformed() {
        AtomicBoolean ran = new AtomicBoolean(false);

        Scheduler.runLaterSync(() -> ran.set(true), 20L);
        assertFalse(ran.get(), "should not have run before the delay elapses");

        this.server.getScheduler().performTicks(21L);
        assertTrue(ran.get(), "should have run once 21 ticks passed");
    }

    @Test
    @DisplayName("an async body runs, and the harness can wait for it")
    void asyncBodyRuns() {
        AtomicBoolean ran = new AtomicBoolean(false);

        Scheduler.runAsync(() -> ran.set(true));
        this.server.getScheduler().waitAsyncTasksFinished();

        assertTrue(ran.get());
    }

    @Test
    @DisplayName("the returned handle cancels — the external-cancel idiom")
    void returnedHandleCancels() {
        AtomicInteger runs = new AtomicInteger();

        BukkitTask task = Scheduler.runLaterSync(runs::incrementAndGet, 20L);
        task.cancel();
        this.server.getScheduler().performTicks(40L);

        assertEquals(0, runs.get(), "a cancelled task must not run");
    }

    /** Why {@link Scheduler#runTimerSync} takes a {@code BukkitRunnable}: only it can reach its own task to cancel itself. */
    @Test
    @DisplayName("a repeating body can cancel itself from inside")
    void repeatingTaskTicksAndSelfCancels() {
        AtomicInteger runs = new AtomicInteger();

        Scheduler.runTimerSync(new BukkitRunnable() {
            @Override
            public void run() {
                if (runs.incrementAndGet() >= 3) {
                    this.cancel();
                }
            }
        }, 0L, 20L);

        this.server.getScheduler().performTicks(200L);
        assertEquals(3, runs.get(), "a self-cancelling repeating task should stop at 3");
    }
}
