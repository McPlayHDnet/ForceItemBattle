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

// Nothing outside ForceItemBattle may hold one; pinned by source because such a field compiles and passes every other test.
// If this fails, take the collaborator by name, or a Supplier with a comment naming the cycle it breaks.
class NoServiceLocatorTest {

    private static final Path SOURCE_ROOT = Path.of("src/main/java/forceitembattle");

    private static final Pattern HOLDS_PLUGIN =
            Pattern.compile("\\bForceItemBattle\\s+[a-z]\\w*\\s*[;,)=]");

    private static final Pattern BLOCK_COMMENT = Pattern.compile("(?s)/\\*.*?\\*/");
    private static final Pattern LINE_COMMENT = Pattern.compile("//[^\\n]*");
    private static final Pattern STRING_LITERAL = Pattern.compile("\"(\\\\.|[^\"])*\"");

    @Test
    void noClassOutsideThePluginHoldsThePlugin() throws IOException {
        List<String> offenders = new ArrayList<>();

        try (var paths = Files.walk(SOURCE_ROOT)) {
            for (Path file : paths.filter(path -> path.toString().endsWith(".java")).toList()) {
                if (file.getFileName().toString().equals("ForceItemBattle.java")) {
                    continue;
                }
                String source = Files.readString(file, StandardCharsets.UTF_8);
                Matcher matcher = HOLDS_PLUGIN.matcher(stripComments(source));
                if (matcher.find()) {
                    offenders.add(SOURCE_ROOT.relativize(file) + " -> " + matcher.group().trim());
                }
            }
        }

        assertTrue(offenders.isEmpty(),
                "These hold the plugin to reach a collaborator; take it by name instead: " + offenders);
    }

    /** String literals are left in: stripping them by regex backtracks catastrophically on the item registry. */
    private static String stripComments(String source) {
        String stripped = BLOCK_COMMENT.matcher(source).replaceAll("");
        return LINE_COMMENT.matcher(stripped).replaceAll("");
    }
}
