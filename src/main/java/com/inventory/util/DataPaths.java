package com.inventory.util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class DataPaths {

    private static final Path PROJECT_ROOT = findProjectRoot();
    private static final Path DATA_DIR = PROJECT_ROOT.resolve("data");

    private DataPaths() {
    }

    public static Path getDataDir() {
        return DATA_DIR;
    }

    public static Path dataFile(String fileName) {
        return DATA_DIR.resolve(fileName);
    }

    private static Path findProjectRoot() {
        Path current = Paths.get("").toAbsolutePath().normalize();
        for (Path candidate = current; candidate != null; candidate = candidate.getParent()) {
            if (Files.exists(candidate.resolve("pom.xml")) && Files.exists(candidate.resolve("src"))) {
                return candidate;
            }
            Path nestedProject = candidate.resolve("sibuk");
            if (Files.exists(nestedProject.resolve("pom.xml")) && Files.exists(nestedProject.resolve("src"))) {
                return nestedProject;
            }
        }
        return current.resolve("sibuk").toAbsolutePath().normalize();
    }
}
