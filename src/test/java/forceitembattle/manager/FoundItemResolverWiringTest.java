package forceitembattle.manager;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

import forceitembattle.ForceItemBattle;
import forceitembattle.model.BackToBackProbability;
import forceitembattle.randomevents.RandomEventManager;
import forceitembattle.service.FIBServiceClient;
import forceitembattle.settings.GameSettings;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Not a behaviour test: resolving a find drives Bukkit broadcasts; this pins that the module builds without the plugin. */
class FoundItemResolverWiringTest {

    @Test
    void buildsFromItsCollaboratorsWithoutAPlugin() {
        FoundItemResolver resolver = new FoundItemResolver(
                mock(GameSettings.class),
                mock(Gamemanager.class),
                mock(ForceItemAssignment.class),
                mock(ScoreboardManager.class),
                mock(BackToBackManager.class),
                mock(RandomEventManager.class),
                new forceitembattle.model.RoundClock(),
                mock(ItemDifficultiesManager.class),
                mock(FIBServiceClient.class));

        assertNotNull(resolver);
    }

    /** Taking the plugin again would restore the module's reach to every manager in one edit, and nothing else would fail. */
    @Test
    void namesWhatItNeedsRatherThanReachingThroughThePlugin() {
        List<Class<?>> parameters =
                List.of(FoundItemResolver.class.getDeclaredConstructors()[0].getParameterTypes());

        assertFalse(parameters.contains(ForceItemBattle.class),
                "FoundItemResolver should declare its collaborators, not take the plugin");
    }

    // Asserted structurally: the resolver must not be able to reach the odds. BackToBackManager attaches them to the event
    // it schedules, because they describe the next find; recording them against the current one shifted every rarity by one.
    @Test
    void cannotGetTheOddsToRecordAgainstTheWrongFind() {
        boolean handsOutAProbability = List.of(BackToBackManager.class.getMethods()).stream()
                .anyMatch(method -> BackToBackProbability.class.equals(method.getReturnType())
                        || Optional.class.equals(method.getReturnType()));

        assertFalse(handsOutAProbability,
                "BackToBackManager must not return the odds: they belong to the find it schedules, "
                        + "not to the one that called in, and a caller holding them can only record "
                        + "them against the previous item");
    }
}
