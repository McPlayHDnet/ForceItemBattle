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
                List.of("vanilla", "ForceItemBattle/FIB_Worldgen"),
                "https://example.org/pack.zip"
        );

        assertTrue(problems.isEmpty(), problems.toString());
    }

    @Test
    void aBareServerHearsAboutTheIconsAndTheZip(@TempDir File dataFolder) {
        List<String> problems = SetupCheck.problems(dataFolder, List.of("vanilla"), "");

        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.get(0).startsWith("unicodeItems.json is not in"));
        assertTrue(problems.get(1).startsWith("FIB_Worldgen.zip is not in"));
    }

    @Test
    void aZipThatDidNotLoadIsCalledOut(@TempDir File dataFolder) throws IOException {
        Files.createFile(dataFolder.toPath().resolve("unicodeItems.json"));
        Files.createFile(dataFolder.toPath().resolve("FIB_Worldgen.zip"));

        List<String> problems = SetupCheck.problems(dataFolder, List.of("vanilla"), "https://example.org/pack.zip");

        assertEquals(List.of("FIB_Worldgen.zip is in " + dataFolder.getPath() + " but did not load; the server log above says why."), problems);
    }

    /** The silent failure: the glyph map is there, the pack that draws the glyphs is not. */
    @Test
    void iconsWithoutAResourcePackAreCalledOut(@TempDir File dataFolder) throws IOException {
        Files.createFile(dataFolder.toPath().resolve("unicodeItems.json"));

        List<String> problems = SetupCheck.problems(dataFolder, List.of("ForceItemBattle/FIB_Worldgen"), "");

        assertTrue(problems.getFirst().contains("sets no resource-pack"), problems.toString());
    }
}
