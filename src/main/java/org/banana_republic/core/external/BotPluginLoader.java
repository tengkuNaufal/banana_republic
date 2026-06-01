package org.banana_republic.core.external;

import java.lang.reflect.InvocationTargetException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import org.banana_republic.core.PlayerStrategy;

public class BotPluginLoader {

    private static final List<URLClassLoader> activeLoaders = new ArrayList<>();

    public static List<URLClassLoader> getActiveLoaders() {
        return activeLoaders;
    }

    private static List<String> getClassNames(Path filePath) {
        List<String> classNames = new ArrayList<>();
        try (JarFile jarFile = new JarFile(filePath.toFile())) {
            jarFile.stream()
                .map(JarEntry::getName)
                .filter(name -> name.endsWith(".class"))
                .filter(name -> !name.contains("$"))
                .map(name -> name.replace("/", ".").replace(".class", ""))
                .forEach(classNames::add);
        } catch (Exception e) {
            throw new RuntimeException("Failed to read JAR: " + filePath, e);
        }
        return classNames;
    }

    public static List<PlayerStrategy> loadFromJar(Path filePath) {
        List<PlayerStrategy> strategies = new ArrayList<>();

        if (filePath == null) {
            throw new IllegalArgumentException("filePath must not be null");
        }
        if (!Files.exists(filePath) || !filePath.toString().endsWith(".jar")) {
            throw new IllegalArgumentException("File not found or not a JAR: " + filePath);
        }

        try {
            URL fileURL = filePath.toUri().toURL();
            URLClassLoader classLoader = new URLClassLoader(
                new URL[]{fileURL},
                BotPluginLoader.class.getClassLoader()
            );
            activeLoaders.add(classLoader);

            for (String className : getClassNames(filePath)) {
                try {
                    Class<?> loaded = Class.forName(className, true, classLoader);
                    if (!PlayerStrategy.class.isAssignableFrom(loaded) || loaded.isInterface()) {
                        continue;
                    }
                    PlayerStrategy strategy = (PlayerStrategy) loaded.getDeclaredConstructor().newInstance();
                    strategies.add(strategy);
                    System.out.println("Loaded bot strategy: " + loaded.getName());
                } catch (ClassNotFoundException | IllegalAccessException | InstantiationException |
                         NoSuchMethodException | InvocationTargetException | ClassCastException e) {
                    System.err.println("Skipped class: " + className + " (" + e.getMessage() + ")");
                }
            }
        } catch (MalformedURLException e) {
            throw new RuntimeException("Failed to load JAR: " + filePath, e);
        }

        return strategies;
    }
}
