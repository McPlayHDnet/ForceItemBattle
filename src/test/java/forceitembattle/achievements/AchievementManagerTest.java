package forceitembattle.achievements;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import forceitembattle.collection.CollectionManager;
import forceitembattle.event.AntimatterTeleporterUseEvent;
import forceitembattle.model.ForceItemPlayer;
import forceitembattle.model.GameState;
import forceitembattle.model.Roster;
import forceitembattle.model.RoundPhase;
import forceitembattle.model.Team;
import forceitembattle.settings.GameSetting;
import forceitembattle.settings.GameSettings;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** The players are offline so {@code writeUnlock} skips its Bukkit announcement. */
class AchievementManagerTest {

    /** The five unlocks {@code checkGameEndAchievements} can produce, in the order it tries them. */
    private static final List<Achievements> END_OF_ROUND = List.of(
            Achievements.THE_HARD_WAY,
            Achievements.NO_HANDOUTS,
            Achievements.NO_SHORTCUTS,
            Achievements.IT_IS_BEAUTIFUL,
            Achievements.CHICOT);

    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    private RecordingAchievementSink sink;
    private AchievementStorage storage;
    private Roster roster;
    private RoundPhase phase;
    private GameSettings settings;
    private AchievementManager manager;

    @BeforeEach
    void setUp() {
        sink = new RecordingAchievementSink();
        storage = new AchievementStorage(sink);
        roster = new Roster();
        phase = new RoundPhase();
        phase.moveTo(GameState.MID_GAME);

        settings = mock(GameSettings.class);
        when(settings.isSettingEnabled(GameSetting.ACHIEVEMENTS)).thenReturn(true);

        // The stats loader is only reached by evaluateGlobalAchievements, which these tests do not exercise.
        manager = new AchievementManager(roster, phase, settings, mock(CollectionManager.class),
                storage, new ConcurrentHashMap<>(), null, new FakeAchievementWorld(), true);
    }

    private ForceItemPlayer join(String seed, int score) {
        ForceItemPlayer player =
                new ForceItemPlayer(Finds.mockPlayer(seed), Material.DIRT, 0, score);
        roster.add(player.player().getUniqueId(), player);
        return player;
    }

    private ForceItemPlayer join(String seed) {
        return join(seed, 0);
    }

    private static UUID uuidOf(ForceItemPlayer player) {
        return player.player().getUniqueId();
    }

    private void endRound() {
        phase.moveTo(GameState.END_GAME);
        manager.checkGameEndAchievements();
    }

    @Nested
    @DisplayName("the end of a round")
    class GameEnd {

        @Test
        void aFlawlessSoloRoundUnlocksAllFive() {
            ForceItemPlayer alice = join("a");

            endRound();

            assertEquals(END_OF_ROUND, sink.granted(uuidOf(alice)));
        }

        /** Each of the five is "you did not do X", so one death costs exactly one of them. */
        @Test
        void aDeathCostsOnlyChicot() {
            ForceItemPlayer alice = join("a");
            manager.handleEvent(alice.player(), mock(PlayerDeathEvent.class), Trigger.DYING);

            endRound();

            List<Achievements> granted = sink.granted(uuidOf(alice));
            assertFalse(granted.contains(Achievements.CHICOT));
            assertTrue(granted.contains(Achievements.THE_HARD_WAY));
        }

        /** THE_HARD_WAY and NO_HANDOUTS read the same occurrence, so a back-to-back costs both. */
        @Test
        void aBackToBackCostsBothStreakFreeUnlocks() {
            ForceItemPlayer alice = join("a");
            manager.handleEvent(alice.player(), Finds.backToBack(alice, Material.STONE),
                    Trigger.BACK_TO_BACK);

            endRound();

            List<Achievements> granted = sink.granted(uuidOf(alice));
            assertFalse(granted.contains(Achievements.THE_HARD_WAY));
            assertFalse(granted.contains(Achievements.NO_HANDOUTS));
            assertTrue(granted.contains(Achievements.NO_SHORTCUTS));
        }

        @Test
        void enteringTheTeleporterCostsNoShortcuts() {
            ForceItemPlayer alice = join("a");
            manager.handleEvent(alice.player(), mock(AntimatterTeleporterUseEvent.class),
                    Trigger.ANTIMATTER_TELEPORTER);

            endRound();

            List<Achievements> granted = sink.granted(uuidOf(alice));
            assertFalse(granted.contains(Achievements.NO_SHORTCUTS));
            assertTrue(granted.contains(Achievements.IT_IS_BEAUTIFUL));
        }

        /** NO_HANDOUTS is the only one of the five that also has to be won. */
        @Test
        void aLoserKeepsEverythingButNoHandouts() {
            ForceItemPlayer alice = join("a", 0);
            ForceItemPlayer bob = join("b", 10);

            endRound();

            assertFalse(sink.granted(uuidOf(alice)).contains(Achievements.NO_HANDOUTS));
            assertTrue(sink.granted(uuidOf(alice)).contains(Achievements.CHICOT));
            assertTrue(sink.granted(uuidOf(bob)).contains(Achievements.NO_HANDOUTS));
        }

        @Test
        void aTiedRoundIsAWinForBoth() {
            ForceItemPlayer alice = join("a", 5);
            ForceItemPlayer bob = join("b", 5);

            endRound();

            assertTrue(sink.granted(uuidOf(alice)).contains(Achievements.NO_HANDOUTS));
            assertTrue(sink.granted(uuidOf(bob)).contains(Achievements.NO_HANDOUTS));
        }

        @Test
        void aTeamRoundRecordsTheTeammate() {
            ForceItemPlayer alice = join("a");
            ForceItemPlayer bob = join("b");
            Team team = new Team(1, Material.STONE, 0, 0, alice, bob);
            alice.setCurrentTeam(team);
            bob.setCurrentTeam(team);

            endRound();

            RecordingAchievementSink.Unlock first = sink.unlocks.getFirst();
            assertEquals(uuidOf(alice), first.player());
            assertEquals(AchievementMode.TEAM, first.mode());
            assertEquals(uuidOf(bob), first.teammate());
        }

        @Test
        void aSpectatorUnlocksNothing() {
            ForceItemPlayer watcher = join("a");
            watcher.setSpectator(true);

            endRound();

            assertTrue(sink.unlocks.isEmpty());
        }

        /** The gate is the phase, not the call site. */
        @Test
        void nothingUnlocksBeforeTheRoundHasEnded() {
            join("a");

            manager.checkGameEndAchievements();

            assertTrue(sink.unlocks.isEmpty());
        }

        @Test
        void nothingUnlocksWithAchievementsOff() {
            join("a");
            when(settings.isSettingEnabled(GameSetting.ACHIEVEMENTS)).thenReturn(false);

            endRound();

            assertTrue(sink.unlocks.isEmpty());
        }

        @Test
        void anAlreadyHeldUnlockIsNotSentTwice() {
            ForceItemPlayer alice = join("a");
            storage.addAchievement(uuidOf(alice), Achievements.CHICOT);
            sink.unlocks.clear();

            endRound();

            assertFalse(sink.granted(uuidOf(alice)).contains(Achievements.CHICOT));
        }

        /** Pins a known gap, not a desired rule: the tiers are checked by evaluateGlobalAchievements, which runs next. */
        @Test
        void theEndOfRoundUnlocksDoNotCheckTheTiers() {
            ForceItemPlayer alice = join("a");
            grantAllBut(uuidOf(alice), Achievements.CHICOT, AchievementScope.ROUND);
            sink.unlocks.clear();

            endRound();

            assertFalse(sink.granted(uuidOf(alice)).contains(Achievements.COMPLETIONIST));
        }
    }

    @Nested
    @DisplayName("the Completionist tiers")
    class MetaTiers {

        /** One pass suffices because {@link CompletionistRule} cannot require a META achievement. */
        @Test
        void aTierCannotRequireAnotherTier() {
            for (Achievements achievement : Achievements.values()) {
                if (achievement.getScope() != AchievementScope.META) {
                    continue;
                }
                assertFalse(achievement.getCompletionistRule().requiredScopes()
                                .contains(AchievementScope.META),
                        achievement + " requires META, which would need a fixpoint again");
            }
        }

        @Test
        void everyRoundAchievementUnlocksTheFirstTier() {
            grantAll(ALICE, AchievementScope.ROUND);
            sink.unlocks.clear();

            manager.checkMetaTiers(ALICE, null);

            assertEquals(List.of(Achievements.COMPLETIONIST), sink.granted(ALICE));
        }

        @Test
        void everyScopeUnlocksBothTiers() {
            grantAll(ALICE, AchievementScope.ROUND, AchievementScope.GLOBAL, AchievementScope.COLLECTION);
            sink.unlocks.clear();

            manager.checkMetaTiers(ALICE, null);

            assertEquals(List.of(Achievements.COMPLETIONIST, Achievements.COMPLETIONIST_PLUS_PLUS),
                    sink.granted(ALICE));
        }

        @Test
        void oneShortIsNotComplete() {
            grantAllBut(ALICE, Achievements.CHICOT, AchievementScope.ROUND);
            sink.unlocks.clear();

            manager.checkMetaTiers(ALICE, null);

            assertTrue(sink.unlocks.isEmpty());
        }

        @Test
        void aHeldTierIsNotGrantedAgain() {
            grantAll(ALICE, AchievementScope.ROUND);
            manager.checkMetaTiers(ALICE, null);
            sink.unlocks.clear();

            manager.checkMetaTiers(ALICE, null);

            assertTrue(sink.unlocks.isEmpty());
        }
    }

    private void grantAll(UUID player, AchievementScope... scopes) {
        grantAllBut(player, null, scopes);
    }

    private void grantAllBut(UUID player, Achievements withhold, AchievementScope... scopes) {
        List<AchievementScope> wanted = Arrays.asList(scopes);
        for (Achievements achievement : Achievements.values()) {
            if (!wanted.contains(achievement.getScope()) || achievement == withhold) {
                continue;
            }
            storage.addAchievement(player, achievement);
        }
    }
}
