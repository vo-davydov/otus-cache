package org.example;

import org.example.cache.AbstractCache;
import org.example.cache.FileCache;

import java.nio.file.Path;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        FileCache cache = null;

        while (true) {
            System.out.println("""
                    === Меню ===
                    1) Указать кэшируемую директорию
                    2) Загрузить содержимое файла в кэш (предзагрузка)
                    3) Получить содержимое файла из кэша
                    4) Инфо (тип ссылок / размер кэша)
                    5) Сменить тип ссылок (Soft/Weak)
                    0) Выход
                    Выберите: 
                    """);

            String choice = sc.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> {
                        System.out.print("Введите путь к директории: ");
                        Path dir = Path.of(sc.nextLine().trim());
                        cache = new FileCache(dir);
                        System.out.println("Ок. Директория установлена.");
                    }
                    case "2" -> {
                        ensure(cache);
                        System.out.print("Имя файла (например, Names.txt): ");
                        String fn = sc.nextLine().trim();
                        cache.load(fn);
                        System.out.println("Файл предзагружен.");
                    }
                    case "3" -> {
                        ensure(cache);
                        System.out.print("Имя файла (например, Names.txt): ");
                        String fn = sc.nextLine().trim();
                        String text = cache.get(fn);
                        System.out.println("--- Содержимое ---");
                        System.out.println(text);
                        System.out.println("------------------");
                    }
                    case "4" -> {
                        ensure(cache);
                        System.out.printf("Тип ссылок: %s%n", cache.getRefType());
                        System.out.printf("Примерный размер кэша (записей): %d%n", cache.approxSize());
                    }
                    case "5" -> {
                        ensure(cache);
                        System.out.print("Введите тип (SOFT/WEAK): ");
                        String t = sc.nextLine().trim().toUpperCase();
                        cache.setRefType(AbstractCache.RefType.valueOf(t));
                        System.out.println("Тип ссылок изменён.");
                    }
                    case "0" -> {
                        System.out.println("Пока!");
                        return;
                    }
                    default -> System.out.println("Неизвестный пункт меню.");
                }
            } catch (Exception e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
        }
    }

    private static void ensure(FileCache c) {
        if (c == null) throw new IllegalStateException("Сначала укажи кэшируемую директорию (п.1).");
    }
}