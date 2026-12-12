package forceitembattle.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import forceitembattle.model.MenuItem.Menu;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Headless on purpose: the table carries no behaviour, or an action opening a GUI would drag the plugin graph in. */
class MenuItemTest {

    /** Where a menu is actually laid out; nothing draws a bar in the other three phases. */
    private static final List<GameState> LAYOUT_PHASES =
            List.of(GameState.PRE_GAME, GameState.END_GAME);

    @Nested
    class TheBars {

        /** Two buttons in one slot means one silently wins by declaration order. */
        @Test
        void noTwoOpeningButtonsWantTheSameSlot() {
            for (Menu menu : Menu.values()) {
                for (GameState state : LAYOUT_PHASES) {
                    Map<Integer, MenuItem> bySlot = new HashMap<>();
                    for (MenuItem menuItem : MenuItem.openingBar(menu, state)) {
                        MenuItem clash = bySlot.put(menuItem.slot(), menuItem);
                        assertNull(clash, menu + " in " + state + ": " + menuItem + " and " + clash
                                + " both want slot " + menuItem.slot());
                    }
                }
            }
        }

        @ParameterizedTest
        @EnumSource(MenuItem.class)
        void everyButtonSitsOnTheHotbar(MenuItem menuItem) {
            assertTrue(menuItem.slot() >= 0 && menuItem.slot() <= 8,
                    menuItem + " is at slot " + menuItem.slot());
        }

        @Test
        void theLobbyBarIsCollectionAchievementsAndTheSpectateToggle() {
            List<MenuItem> bar = MenuItem.openingBar(Menu.LOBBY, GameState.PRE_GAME);

            assertEquals(List.of(MenuItem.COLLECTION, MenuItem.ACHIEVEMENTS,
                    MenuItem.SPECTATE_ROUND), bar);
        }

        @Test
        void theResultBarIsTheSevenButtonsItAlwaysWas() {
            List<MenuItem> bar = MenuItem.openingBar(Menu.RESULT, GameState.END_GAME);

            assertEquals(7, bar.size(), bar.toString());
            assertTrue(bar.contains(MenuItem.TELEPORTER), bar.toString());
            assertTrue(bar.contains(MenuItem.SPECTATE_RESULT), bar.toString());
        }

        /** {@code END_GAME} shares the {@code LOBBY} admission with {@code PRE_GAME}, so a lobby player keeps only the buttons that work. */
        @Test
        void theLobbyBarLosesOnlyTheSpectateToggleOnceTheRoundIsOver() {
            List<MenuItem> afterTheRound = MenuItem.openingBar(Menu.LOBBY, GameState.END_GAME);

            assertEquals(List.of(MenuItem.COLLECTION, MenuItem.ACHIEVEMENTS), afterTheRound);
            assertFalse(afterTheRound.contains(MenuItem.SPECTATE_ROUND),
                    "there is nothing to opt out of once the round is over");
        }

        @ParameterizedTest
        @EnumSource(value = GameState.class, names = {"STARTING", "MID_GAME", "PAUSED_GAME"})
        void noBarIsDrawnDuringARound(GameState state) {
            for (Menu menu : Menu.values()) {
                assertTrue(MenuItem.openingBar(menu, state).isEmpty(),
                        menu + " should draw nothing in " + state);
            }
        }

        /** Never laid out, only swapped in; as an opening button it would fight {@link MenuItem#SPECTATE_ROUND} for slot 8. */
        @Test
        void theOptBackInButtonIsNeverPartOfAnOpeningBar() {
            assertFalse(MenuItem.PLAY_ROUND.isOpeningButton());
            for (GameState state : LAYOUT_PHASES) {
                assertFalse(MenuItem.openingBar(Menu.LOBBY, state).contains(MenuItem.PLAY_ROUND));
            }
            assertEquals(MenuItem.SPECTATE_ROUND.slot(), MenuItem.PLAY_ROUND.slot(),
                    "it replaces that button, so it has to take that slot");
        }
    }

    @Nested
    class Liveness {

        @ParameterizedTest
        @EnumSource(MenuItem.class)
        void everyButtonIsClickableSomewhere(MenuItem menuItem) {
            boolean live = false;
            for (GameState state : GameState.values()) {
                live |= menuItem.isLiveIn(state);
            }
            assertTrue(live, menuItem + " can never be clicked");
        }

        @Test
        void everyButtonOnABarIsClickableThere() {
            for (Menu menu : Menu.values()) {
                for (GameState state : LAYOUT_PHASES) {
                    for (MenuItem menuItem : MenuItem.openingBar(menu, state)) {
                        assertTrue(menuItem.isLiveIn(state),
                                menuItem + " is drawn in " + state + " but does nothing there");
                    }
                }
            }
        }

        /** The joker and backpack are handled elsewhere. */
        @ParameterizedTest
        @EnumSource(value = GameState.class, names = {"STARTING", "MID_GAME", "PAUSED_GAME"})
        void nothingIsClickableDuringARound(GameState state) {
            for (MenuItem menuItem : MenuItem.values()) {
                assertFalse(menuItem.isLiveIn(state), menuItem + " answers in " + state);
            }
        }

        @Test
        void theLobbyReferenceButtonsWorkInBothPhases() {
            for (GameState state : LAYOUT_PHASES) {
                assertTrue(MenuItem.COLLECTION.isLiveIn(state));
                assertTrue(MenuItem.ACHIEVEMENTS.isLiveIn(state));
            }
        }
    }

    @Nested
    class TheMarker {

        @ParameterizedTest
        @EnumSource(MenuItem.class)
        void everyButtonIsFoundByItsOwnName(MenuItem menuItem) {
            assertEquals(menuItem, MenuItem.byMarker(menuItem.name()));
        }

        /** A marker from a since-renamed constant leaves an inert item, not an exception inside an event handler. */
        @Test
        void anUnknownMarkerIsNotAButton() {
            assertNull(MenuItem.byMarker("SOMETHING_WE_DELETED"));
        }

        @Test
        void aMissingMarkerIsNotAButton() {
            assertNull(MenuItem.byMarker(null));
        }

        @Test
        void theKeyIsInThePluginsNamespace() {
            assertEquals("fib", MenuItem.markerKey().getNamespace());
        }
    }

    @Nested
    class TheCollisionsTheTableMakesVisible {

        /** Only safe because the reader dispatches on the marker; pinned so the pair does not look like a duplicate. */
        @Test
        void twoButtonsShareTheEnderEyeAndMeanDifferentThings() {
            assertEquals(MenuItem.PLAY_ROUND.material(), MenuItem.TO_END.material());
            assertFalse(MenuItem.PLAY_ROUND.isLiveIn(GameState.END_GAME));
            assertFalse(MenuItem.TO_END.isLiveIn(GameState.PRE_GAME));
        }

        @Test
        void twoActionsExistOnceForEachBar() {
            assertEquals(MenuItem.COLLECTION.material(), MenuItem.RESULT_COLLECTION.material());
            assertEquals(MenuItem.ACHIEVEMENTS.material(), MenuItem.RESULT_ACHIEVEMENTS.material());

            assertNotNull(MenuItem.COLLECTION.menu());
            assertFalse(MenuItem.COLLECTION.slot() == MenuItem.RESULT_COLLECTION.slot(),
                    "the two bars disagree about where Collection goes, and always have");
            assertFalse(MenuItem.ACHIEVEMENTS.slot() == MenuItem.RESULT_ACHIEVEMENTS.slot());
        }

        @Test
        void everyButtonBelongsToOneBar() {
            List<MenuItem> placed = new ArrayList<>();
            for (Menu menu : Menu.values()) {
                for (MenuItem menuItem : MenuItem.values()) {
                    if (menuItem.menu() == menu) {
                        placed.add(menuItem);
                    }
                }
            }
            assertEquals(MenuItem.values().length, placed.size());
        }
    }
}
