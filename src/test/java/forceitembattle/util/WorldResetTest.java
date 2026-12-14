package forceitembattle.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldResetTest {
    @TempDir
    Path server;

    @Test
    void theDimensionLayoutResetsTheWholeLevel() throws IOException {
        Path level = Files.createDirectories(this.server.resolve("world"));
        Files.createFile(level.resolve("level.dat"));
        File overworld = Files.createDirectories(level.resolve("dimensions/minecraft/overworld")).toFile();

        assertEquals(level.toFile(), WorldReset.levelRoot(overworld));
    }

    @Test
    void theFlatLayoutResetsTheWorldFolder() throws IOException {
        Path level = Files.createDirectories(this.server.resolve("world"));
        Files.createFile(level.resolve("level.dat"));

        assertEquals(level.toFile(), WorldReset.levelRoot(level.toFile()));
    }
}
