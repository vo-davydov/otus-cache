package org.example.cache;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class FileCacheTest {

    @TempDir
    Path dir;

    FileCache cache;

    @BeforeEach
    void setUp() {
        cache = new FileCache(dir);
    }

    @Test
    void get_LoadsFromDisk_WhenAbsentInCache() throws Exception {
        Files.writeString(dir.resolve("FOO.txt"),
                "FOOBAR", StandardCharsets.UTF_8);

        String text = cache.get("FOO.txt");
        assertEquals("FOOBAR", text);
    }

    @Test
    void load_Preloads_ThenGetReturnsCachedValue() throws Exception {
        Path file = dir.resolve("BAR.txt");
        Files.writeString(file, "FOOBAR", StandardCharsets.UTF_8);

        cache.load("BAR.txt");

        Files.writeString(file, "FOOBARFOOBAR", StandardCharsets.UTF_8);

        String text = cache.get("BAR.txt");

        assertEquals("FOOBAR", text);
    }

    @Test
    void canSwitchBetweenSoftAndWeakModes() throws Exception {
        Files.writeString(dir.resolve("FOOBAR.txt"), "FOOBARFOOBAR", StandardCharsets.UTF_8);

        assertEquals("FOOBARFOOBAR", cache.get("FOOBAR.txt"));
        cache.setRefType(AbstractCache.RefType.WEAK);

        assertEquals("FOOBARFOOBAR", cache.get("FOOBAR.txt"));
    }

    @Test
    void setDirectory_MustBeExistingDirectory() {
        Path notDir = dir.resolve("not_a_dir.txt");
        assertDoesNotThrow(() -> Files.writeString(notDir, "x"));
        assertThrows(IllegalArgumentException.class, () -> new FileCache(notDir));
    }

    @Test
    void get_ThrowsForMissingFile() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> cache.get("missing.txt")
        );
        assertTrue(ex.getMessage().toLowerCase().contains("файл не найден"));
    }

    private static final long REQUIRED_XMX_BYTES = 64L * 1024 * 1024;

    @Test
    void testLargeFileTriggersGCAndCleanup() throws Exception {
        long max = Runtime.getRuntime().maxMemory();
        long mb = max / (1024 * 1024);
        System.out.println("Текущий -Xmx: " + mb + " MB");
        Assumptions.assumeTrue(
                max <= REQUIRED_XMX_BYTES,
                () -> "Пропуск теста: доступный -Xmx = " + mb + " MB (> 64 MB). " +
                        "Запусти тесты с -Xmx64m (или настрой surefire/Gradle)."
        );
        FileCache cache = new FileCache(dir);
        cache.setRefType(AbstractCache.RefType.WEAK);

        Path largeFile = dir.resolve("large.txt");
        String largeContent = "X".repeat(10_000_000);
        Files.writeString(largeFile, largeContent, StandardCharsets.UTF_8);

        String result = cache.get("large.txt");
        assertEquals(largeContent, result);

        for (int i = 0; i < 3; i++) {
            Path anotherFile = dir.resolve("extra" + i + ".txt");
            Files.writeString(anotherFile, largeContent, StandardCharsets.UTF_8);
            cache.load("extra" + i + ".txt");
        }

        String reloaded = cache.get("large.txt");

        assertEquals(largeContent, reloaded);
        assertTrue(cache.approxSize() < 3, "Кэш должен содержать ограниченное число элементов после очистки слабых ссылок.");
    }
}
