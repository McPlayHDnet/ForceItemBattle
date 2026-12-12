package forceitembattle.model;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import forceitembattle.event.FoundItemEvent;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

// The odds are computed when the next item is handed out, a tick before the event that records it; taking them from
// the current find's handleAfterFind instead gave every item its successor's rarity and dropped lone back-to-backs.
class FindTest {

    @Test
    void carriesTheOddsTheEventWasGiven() {
        BackToBackProbability odds = BackToBackProbability.of(120, 1_367, 1, false);

        Find find = Find.of(event(Material.DIRT, true, odds), mock(ForceItemPlayer.class));

        assertSame(odds, find.backToBackOdds(),
                "the odds computed for this item must reach the find that records it");
    }

    @Test
    void anOrdinaryFindCarriesNoOdds() {
        Find find = Find.of(event(Material.DIRT, false, null), mock(ForceItemPlayer.class));

        assertNull(find.backToBackOdds());
    }

    private static FoundItemEvent event(Material material, boolean backToBack,
                                        BackToBackProbability odds) {
        ItemStack stack = mock(ItemStack.class);
        when(stack.getType()).thenReturn(material);

        FoundItemEvent event = new FoundItemEvent(mock(Player.class));
        event.setFoundItem(stack);
        event.setBackToBack(backToBack);
        event.setBackToBackProbability(odds);
        return event;
    }
}
