package forceitembattle.util;

import io.papermc.paper.datapack.Datapack;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

public final class SetupCheck {
    static final String GUIDE = "https://forceitembattle.net/how-to-play";
    private static final String DATAPACK = "FIB_Worldgen";

    private SetupCheck() {
    }

    public static void report(Plugin plugin) {
        List<String> problems = problems(
                plugin.getDataFolder(),
                Bukkit.getDatapackManager().getEnabledPacks().stream().map(Datapack::getName).toList(),
                Bukkit.getResourcePack()
        );
        if (problems.isEmpty()) return;

        problems.forEach(plugin.getLogger()::warning);
        plugin.getLogger().warning("Setup guide: " + GUIDE);
    }

    static List<String> problems(File dataFolder, Collection<String> enabledDatapacks, String resourcePack) {
        List<String> problems = new ArrayList<>();
        String folder = dataFolder.getPath();

        if (!new File(dataFolder, "unicodeItems.json").isFile()) {
            problems.add("unicodeItems.json is not in " + folder + ", so items are shown without their icons.");
        } else if (resourcePack == null || resourcePack.isBlank()) {
            problems.add("unicodeItems.json is in place but server.properties sets no resource-pack,"
                    + " so players see boxes where the item icons should be.");
        }
        if (!new File(dataFolder, DATAPACK + ".zip").isFile()) {
            problems.add(DATAPACK + ".zip is not in " + folder + ", so /reset makes worlds without the custom structures.");
        }
        if (enabledDatapacks.stream().noneMatch(name -> name.contains(DATAPACK))) {
            problems.add("The " + DATAPACK + " datapack is not active in this world, so it has no custom structures."
                    + " /reset makes a new world with it.");
        }
        return problems;
    }
}
