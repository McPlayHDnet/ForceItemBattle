package forceitembattle.settings;

import java.util.HashMap;
import java.util.Map;

/** Backed by a map so the path a setting resolves to, which {@link Ruleset} encodes, is visible. */
final class MapConfigSource implements ConfigSource {

    private final Map<String, Object> values = new HashMap<>();
    private int saves;

    /** Named apart from {@link #set} so the builder does not collide with it. */
    MapConfigSource with(String path, Object value) {
        this.values.put(path, value);
        return this;
    }

    @Override
    public boolean getBoolean(String path) {
        return this.values.get(path) instanceof Boolean b && b;
    }

    @Override
    public int getInt(String path) {
        return this.values.get(path) instanceof Integer i ? i : 0;
    }

    @Override
    public void set(String path, Object value) {
        this.values.put(path, value);
    }

    @Override
    public void save() {
        this.saves++;
    }

    Map<String, Object> contents() {
        return Map.copyOf(this.values);
    }

    int saveCount() {
        return this.saves;
    }
}
