package forceitembattle.commands;

import forceitembattle.manager.Manager;
import forceitembattle.model.Roster;
import forceitembattle.model.RoundPhase;
import forceitembattle.settings.GameSettings;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.StringUtil;

@Getter
@RequiredArgsConstructor
public class CommandsManager implements Manager {

    /** Registration is a Bukkit concern. */
    private final JavaPlugin plugin;

    private final RoundPhase roundPhase;
    private final GameSettings settings;
    private final Roster roster;

    /** Used for /help. */
    private final List<CustomCommand> commands = new ArrayList<>();

    public void registerCommand(CustomCommand customCommand) {
        customCommand.setContext(new CommandContext(
                this.roundPhase,
                this.settings.getRuleset(),
                this.roster));

        this.plugin.registerCommand(customCommand.getName(), asBasicCommand(customCommand));
        this.commands.add(customCommand);
    }

    /** Takes the label as typed, plain or namespaced ({@code forceitembattle:start}). */
    @Nullable
    public CustomCommand find(String label) {
        String namespace = this.plugin.getPluginMeta().namespace() + ":";
        String name = label.startsWith(namespace) ? label.substring(namespace.length()) : label;
        return this.commands.stream()
                .filter(command -> command.getName().equals(name))
                .findFirst()
                .orElse(null);
    }

    // CustomCommand ignores the Bukkit Command argument, hence the nulls.
    private static BasicCommand asBasicCommand(CustomCommand command) {
        return new BasicCommand() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                command.onCommand(source.getSender(), null, command.getName(), args);
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                List<String> suggestions = command instanceof TabCompleter completer
                        ? completer.onTabComplete(source.getSender(), null, command.getName(), args)
                        : null;
                return suggestions != null ? suggestions : matchingPlayerNames(args);
            }
        };
    }

    /** What Bukkit offered for a command without a tab completer. */
    private static List<String> matchingPlayerNames(String[] args) {
        String typed = args.length == 0 ? "" : args[args.length - 1];
        return Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(name -> StringUtil.startsWithIgnoreCase(name, typed))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}
