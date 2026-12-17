package forceitembattle;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

// No class may reach Bukkit's scheduler directly; everything goes through util.Scheduler.
// Pinned by source because a direct .runTaskTimer(plugin, ...) compiles and passes every other test.
class NoPluginForSchedulingTest {

    private static final Path SOURCE_ROOT = Path.of("src/main/java/forceitembattle");

    private static final String SCHEDULER = "Scheduler.java";

    private static final Pattern SCHEDULES_DIRECTLY = Pattern.compile(
            "\\.runTask(Later|Timer)?(Asynchronously)?\\s*\\(|getScheduler\\s*\\(\\s*\\)");

    private static final Pattern BLOCK_COMMENT = Pattern.compile("(?s)/\\*.*?\\*/");
    private static final Pattern LINE_COMMENT = Pattern.compile("//[^\\n]*");

    @Test
    void onlySchedulerTalksToBukkitsScheduler() throws IOException {
        List<String> offenders = new ArrayList<>();

        try (var paths = Files.walk(SOURCE_ROOT)) {
            for (Path file : paths.filter(path -> path.toString().endsWith(".java")).toList()) {
                if (file.getFileName().toString().equals(SCHEDULER)) {
                    continue;
                }
                String source = Files.readString(file, StandardCharsets.UTF_8);
                Matcher matcher = SCHEDULES_DIRECTLY.matcher(stripComments(source));
                if (matcher.find()) {
                    offenders.add(SOURCE_ROOT.relativize(file) + " -> " + matcher.group().trim());
                }
            }
        }

        assertTrue(offenders.isEmpty(),
                "These schedule without going through Scheduler, which is the only class that may. "
                        + "Use Scheduler.runSync/runAsync/runLaterSync/runTimerSync/"
                        + "runTimerAsync instead: " + offenders);
    }

    private static String stripComments(String source) {
        String stripped = BLOCK_COMMENT.matcher(source).replaceAll("");
        return LINE_COMMENT.matcher(stripped).replaceAll("");
    }
}
