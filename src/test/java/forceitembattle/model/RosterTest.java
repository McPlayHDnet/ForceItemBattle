package forceitembattle.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class RosterTest {

    @Nested
    class AlreadyOnTheRoster {

        /** Someone who disconnected during the countdown still owns their team, force item and score. */
        @ParameterizedTest
        @EnumSource(GameState.class)
        void neverBecomesASpectator(GameState state) {
            Admission admission = Roster.admit(true, state);

            assertFalse(admission.isSpectating(),
                    "a player already on the roster is a participant, whatever the state");
            assertFalse(admission.joinsRoster(), "they are on it already");
        }

        @Test
        void aRunningRoundRestoresThemAsAParticipant() {
            assertEquals(Admission.RETURNING_PARTICIPANT, Roster.admit(true, GameState.MID_GAME));
        }

        @Test
        void aPausedRoundIsStillARunningRound() {
            assertEquals(Admission.RETURNING_PARTICIPANT, Roster.admit(true, GameState.PAUSED_GAME));
        }

        @Test
        void afterTheRoundTheyGetTheResultScreen() {
            assertEquals(Admission.RESULT_SCREEN, Roster.admit(true, GameState.END_GAME));
        }

        @ParameterizedTest
        @EnumSource(value = GameState.class, names = {"PRE_GAME", "STARTING"})
        void beforeTheRoundNothingIsWritten(GameState state) {
            assertEquals(Admission.RECONNECTING_BEFORE_START, Roster.admit(true, state));
        }
    }

    @Nested
    class NotOnTheRoster {

        @ParameterizedTest
        @EnumSource(value = GameState.class, names = {"MID_GAME", "PAUSED_GAME"})
        void arrivingMidRoundMakesALateSpectator(GameState state) {
            assertEquals(Admission.LATE_SPECTATOR, Roster.admit(false, state));
        }

        @Test
        void arrivingDuringTheCountdownMakesACountdownSpectator() {
            assertEquals(Admission.COUNTDOWN_SPECTATOR, Roster.admit(false, GameState.STARTING));
        }

        @Test
        void arrivingBeforeTheRoundMakesALobbyPlayer() {
            assertEquals(Admission.LOBBY, Roster.admit(false, GameState.PRE_GAME));
        }

        @Test
        void arrivingAfterTheRoundAlsoMakesALobbyPlayer() {
            assertEquals(Admission.LOBBY, Roster.admit(false, GameState.END_GAME));
        }

        // Deliberate asymmetry: a countdown spectator gets a roster entry, a late one does not. Not evened up because an entry
        // counts toward the head-count /start uses to decide whether to build teams.
        @Test
        void aLateSpectatorIsTheOneArrivalThatCreatesNoRosterEntry() {
            assertTrue(Roster.admit(false, GameState.STARTING).joinsRoster());
            assertTrue(Roster.admit(false, GameState.PRE_GAME).joinsRoster());

            assertFalse(Roster.admit(false, GameState.MID_GAME).joinsRoster());
            assertFalse(Roster.admit(false, GameState.PAUSED_GAME).joinsRoster());
        }

        @Test
        void bothKindsOfSpectatorAreSpectating() {
            assertTrue(Roster.admit(false, GameState.MID_GAME).isSpectating());
            assertTrue(Roster.admit(false, GameState.STARTING).isSpectating());
            assertFalse(Roster.admit(false, GameState.PRE_GAME).isSpectating());
        }
    }

    @Nested
    class LeavingTheRound {

        /** Deliberately false during STARTING: teams and force items are already assigned, so dropping them would break their team. */
        @ParameterizedTest
        @EnumSource(value = GameState.class, names = {"STARTING", "MID_GAME", "PAUSED_GAME"})
        void aPlayerKeepsTheirSpotOnceTheRoundIsUnderway(GameState state) {
            assertFalse(Roster.releasesSpotOnQuit(state));
        }

        @ParameterizedTest
        @EnumSource(value = GameState.class, names = {"PRE_GAME", "END_GAME"})
        void aPlayerGivesUpTheirSpotOutsideARound(GameState state) {
            assertTrue(Roster.releasesSpotOnQuit(state));
        }

        @Test
        void releasingASpotMirrorsWhereArrivingMakesALobbyPlayer() {
            Set<GameState> releases = EnumSet.noneOf(GameState.class);
            Set<GameState> lobby = EnumSet.noneOf(GameState.class);

            for (GameState state : GameState.values()) {
                if (Roster.releasesSpotOnQuit(state)) {
                    releases.add(state);
                }
                if (Roster.admit(false, state) == Admission.LOBBY) {
                    lobby.add(state);
                }
            }

            assertEquals(lobby, releases);
        }
    }

    /** A new GameState constant fails this rather than falling through. */
    @ParameterizedTest
    @EnumSource(GameState.class)
    void everyStateHasAnAnswer(GameState state) {
        assertTrue(Roster.admit(true, state) != null);
        assertTrue(Roster.admit(false, state) != null);
    }
}
