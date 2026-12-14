package forceitembattle.util;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import org.apache.commons.io.FileUtils;
import org.bukkit.Bukkit;

/** The world can't be deleted while the server holds it, so the work runs from a shutdown hook during restart. */
public final class WorldReset {

    /** The seed is written before the delete, so a failed delete still boots, on the old seed. */
    public void scheduleReset(Long seed) {
        File world = levelRoot(Bukkit.getWorlds().getFirst().getWorldFolder().toPath().normalize().toFile());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                writeLevelSeed(seed == null ? "" : Long.toString(seed));
            } catch (IOException e) {
                System.out.println("[FIB] Failed to set level-seed; resetting with existing seed.");
                e.printStackTrace();
            }

            try {
                if (world.exists()) {
                    FileUtils.deleteDirectory(world);
                    System.out.println("[FIB] World deleted successfully.");
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }));

        Bukkit.restart();
    }

    /**
     * On 26.x a world's folder is {@code world/dimensions/minecraft/overworld}; deleting only that would
     * keep the player data and the other dimensions. The level root is the folder holding {@code level.dat}.
     */
    static File levelRoot(File worldFolder) {
        for (File dir = worldFolder; dir != null; dir = dir.getParentFile()) {
            if (new File(dir, "level.dat").isFile()) {
                return dir;
            }
        }
        return worldFolder;
    }

    /** Rewrites the {@code level-seed} line in place, appending it when the file has none. */
    private static void writeLevelSeed(String value) throws IOException {
        File props = new File("server.properties");
        if (!props.isFile()) {
            System.out.println("[FIB] server.properties not found; cannot set level-seed.");
            return;
        }

        List<String> lines = Files.readAllLines(props.toPath(), StandardCharsets.UTF_8);
        boolean found = false;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith("level-seed=")) {
                lines.set(i, "level-seed=" + value);
                found = true;
                break;
            }
        }
        if (!found) {
            lines.add("level-seed=" + value);
        }

        Files.write(props.toPath(), lines, StandardCharsets.UTF_8);
        System.out.println("[FIB] level-seed set to '" + value + "'.");
    }
}
