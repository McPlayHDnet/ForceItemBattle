package forceitembattle.commands;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import forceitembattle.model.GameState;
import forceitembattle.model.RoundPhase;
import forceitembattle.model.Roster;
import forceitembattle.settings.ConfigSource;
import forceitembattle.settings.GameSetting;
import forceitembattle.settings.Ruleset;
import java.util.HashMap;
import java.util.Map;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

// screenOf drains chat into one blob, keeping section signs because that is where the text actually breaks.
// Static helpers rather than a base class: the command tests differ in almost everything else they set up.
final class CommandTestSupport {

    private CommandTestSupport() {
    }

    static String screenOf(PlayerMock player) {
        StringBuilder said = new StringBuilder();
        String line;
        while ((line = player.nextMessage()) != null) {
            said.append(line).append('\n');
        }
        return said.toString();
    }

    static void assertSaid(PlayerMock player, String expected) {
        String said = screenOf(player);
        assertTrue(said.contains(expected),
                "expected to be told '" + expected + "' but got:\n" + said);
    }

    static void assertNotSaid(PlayerMock player, String unexpected) {
        String said = screenOf(player);
        assertFalse(said.contains(unexpected),
                "was not meant to be told '" + unexpected + "' but got:\n" + said);
    }

    static CommandContext contextWith(GameState state, Roster roster, GameSetting... enabled) {
        RoundPhase phase = new RoundPhase();
        phase.moveTo(state);
        return new CommandContext(phase, ruleset(enabled), roster);
    }

    static Ruleset ruleset(GameSetting... enabled) {
        Map<String, Object> values = new HashMap<>();
        for (GameSetting setting : enabled) {
            values.put(setting.configPath(), true);
        }
        return new Ruleset(new MapConfig(values));
    }

    private record MapConfig(Map<String, Object> values) implements ConfigSource {
        @Override
        public boolean getBoolean(String path) {
            return Boolean.TRUE.equals(this.values.get(path));
        }

        @Override
        public int getInt(String path) {
            Object value = this.values.get(path);
            return value instanceof Integer number ? number : 0;
        }

        @Override
        public void set(String path, Object value) {
            this.values.put(path, value);
        }

        @Override
        public void save() {
        }
    }
}
