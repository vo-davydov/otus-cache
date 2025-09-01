package org.example.cache;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

public class FileCache extends AbstractCache<String, String> {

    private volatile Path directory;

    public FileCache() {
        super(key -> {
            throw new IllegalStateException("Loader не инициализирован директорией");
        });
    }

    public static FileCache withDirectory(Path dir) {
        FileCache fc = new FileCache();
        fc.setDirectory(dir);
        return fc;
    }

    public void setDirectory(Path dir) {
        if (dir == null || !Files.isDirectory(dir)) {
            throw new IllegalArgumentException("Не директория: " + dir);
        }
        this.directory = dir;
    }

    @Override
    public String get(String fileName) {
        ensureDir();
        return super.get(fileName);
    }

    @Override
    public String load(String fileName) {
        ensureDir();
        return super.load(fileName);
    }

    private void ensureDir() {
        if (directory == null) {
            throw new IllegalStateException("Кэшируемая директория не задана");
        }
    }

    public FileCache(Path directory) {
        super(fn -> {
            Path file = directory.resolve(fn);
            try {
                return Files.readString(file, StandardCharsets.UTF_8);
            } catch (NoSuchFileException e) {
                throw new IllegalArgumentException("Файл не найден: " + fn, e);
            } catch (Exception e) {
                throw new IllegalStateException("Ошибка чтения файла: " + fn, e);
            }
        });
        setDirectory(directory);
    }
}
