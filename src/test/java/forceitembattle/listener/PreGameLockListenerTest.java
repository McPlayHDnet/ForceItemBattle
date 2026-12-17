package forceitembattle.listener;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import forceitembattle.model.GameState;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Deliberately {@code roundRunning()} rather than {@code roundInProgress()}: a paused round must stay locked. */
class PreGameLockListenerTest extends ListenerTestBase {

    private PreGameLockListener listener;

    @BeforeEach
    void setUpListener() {
        this.listener = new PreGameLockListener(this.roundPhase);
    }

    private InventoryClickEvent click(PlayerMock player) {
        InventoryView view = player.openInventory(
                server.createInventory(null, InventoryType.CHEST));
        return new InventoryClickEvent(view, InventoryType.SlotType.CONTAINER, 0,
                ClickType.LEFT, InventoryAction.PICKUP_ALL);
    }

    @ParameterizedTest
    @EnumSource(value = GameState.class, names = {"PRE_GAME", "STARTING", "PAUSED_GAME", "END_GAME"})
    void inventoryClicksAreLockedOutsideARunningRound(GameState state) {
        phase(state);

        InventoryClickEvent event = click(player("Understudy1"));
        listener.onInventoryClick(event);

        assertTrue(event.isCancelled(), state + " must not allow inventory clicks");
    }

    @Test
    void inventoryClicksAreAllowedWhileTheRoundRuns() {
        phase(GameState.MID_GAME);

        InventoryClickEvent event = click(player("Understudy1"));
        listener.onInventoryClick(event);

        assertFalse(event.isCancelled());
    }

    /** The case the two predicates disagree on, and the one an edit reaching for {@code roundInProgress()} breaks. */
    @Test
    void aPausedRoundIsLockedEvenThoughItHasStarted() {
        phase(GameState.PAUSED_GAME);

        InventoryClickEvent event = click(player("Understudy1"));
        listener.onInventoryClick(event);

        assertTrue(event.isCancelled());
    }
}
