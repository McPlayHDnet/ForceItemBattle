package forceitembattle.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldResetTest {
    @TempDir
    Path home;

    @Test
    void theLevelInsideTheServerFolderIsDeleted() throws IOException {
        Path server = Files.createDirectories(this.home.resolve("server"));
        Path level = Files.createDirectories(server.resolve("world"));
        Files.createFile(level.resolve("level.dat"));

        assertTrue(WorldReset.isSafeToDelete(level, server));
    }

    @Test
    void aFolderWithoutLevelDatIsKept() throws IOException {
        Path server = Files.createDirectories(this.home.resolve("server"));
        Path level = Files.createDirectories(server.resolve("world"));

        assertFalse(WorldReset.isSafeToDelete(level, server));
    }

    @Test
    void theServerFolderItselfIsKept() throws IOException {
        Path server = Files.createDirectories(this.home.resolve("server"));
        Files.createFile(server.resolve("level.dat"));

        assertFalse(WorldReset.isSafeToDelete(server.resolve("."), server));
    }

    @Test
    void aFolderAboveTheServerIsKept() throws IOException {
        Path server = Files.createDirectories(this.home.resolve("server"));
        Files.createFile(this.home.resolve("level.dat"));

        assertFalse(WorldReset.isSafeToDelete(server.resolve(".."), server));
    }
}
