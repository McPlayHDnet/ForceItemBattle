package forceitembattle.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SetupCheckTest {

    @Test
    void aCompleteSetupReportsNothing(@TempDir File dataFolder) throws IOException {
        Files.createFile(dataFolder.toPath().resolve("unicodeItems.json"));
        Files.createFile(dataFolder.toPath().resolve("FIB_Worldgen.zip"));

        List<String> problems = SetupCheck.problems(
                dataFolder,
                List.of("vanilla", "file/FIB_Worldgen.zip"),
                "https://example.org/pack.zip"
        );

        assertTrue(problems.isEmpty(), problems.toString());
    }

    @Test
    void aBareServerHearsAboutTheIconsTheZipAndTheWorld(@TempDir File dataFolder) {
        List<String> problems = SetupCheck.problems(dataFolder, List.of("vanilla"), "");

        assertEquals(3, problems.size(), problems.toString());
        assertTrue(problems.get(0).startsWith("unicodeItems.json is not in"));
        assertTrue(problems.get(1).startsWith("FIB_Worldgen.zip is not in"));
        assertTrue(problems.get(2).startsWith("The FIB_Worldgen datapack is not active"));
    }

    /** The silent failure: the glyph map is there, the pack that draws the glyphs is not. */
    @Test
    void iconsWithoutAResourcePackAreCalledOut(@TempDir File dataFolder) throws IOException {
        Files.createFile(dataFolder.toPath().resolve("unicodeItems.json"));

        List<String> problems = SetupCheck.problems(dataFolder, List.of("file/FIB_Worldgen.zip"), "");

        assertTrue(problems.getFirst().contains("sets no resource-pack"), problems.toString());
    }
}
