package forceitembattle;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Serves the datapack from the plugin folder instead of a copy in the world, so a world never keeps a datapack
 * from an older Minecraft version. Bootstrap is the only plugin code that runs before datapacks load.
 */
public class ForceItemBattleBootstrap implements PluginBootstrap {
    public static final String DATAPACK = "FIB_Worldgen";

    @Override
    public void bootstrap(BootstrapContext context) {
        Path datapack = context.getDataDirectory().resolve(DATAPACK + ".zip");
        context.getLifecycleManager().registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY, event -> {
            if (!Files.isRegularFile(datapack)) return;
            try {
                event.registrar().discoverPack(datapack, DATAPACK, pack -> pack.autoEnableOnServerStart(true));
            } catch (IOException e) {
                context.getLogger().error("Could not load " + datapack, e);
            }
        });
    }
}
