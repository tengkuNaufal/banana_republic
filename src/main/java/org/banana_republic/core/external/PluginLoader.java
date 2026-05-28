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

import org.banana_republic.card.ExperimentCard;

public class PluginLoader {
    // Save active loaders while the game still running
    private static final List<URLClassLoader> activeLoaders = new ArrayList<>();

    private static final List<Path> loadedJarPaths = new ArrayList<>();

    public static List<Path> getLoadedJarPaths() {
        return loadedJarPaths;
    }

    public static List<URLClassLoader> getActiveLoaders() {
        return activeLoaders;
    }

    private static List<String> getClassNames(Path filePath) {
        List<String> classNames = new ArrayList<>();

        try (JarFile file = new JarFile(filePath.toFile())) {
            file.stream().map(JarEntry::getName)
                .filter(entryName -> entryName.endsWith(".class"))
                .filter(entryName -> !entryName.contains("$"))
                .map(entryName -> entryName.replace("/", ".")
                    .replace(".class", ""))
                .forEach(classNames::add);
        } catch (Exception e) {
            throw new RuntimeException("Failed to read jar files");
        }

        return classNames;
    }

    public static List<ExperimentCard> loadJar(Path filePath) {
        List<ExperimentCard> loadedCards = new ArrayList<>();

        if (filePath == null) {
            throw new IllegalArgumentException("File Path is Null");
        }

        if (!Files.exists(filePath) || !filePath.toString().endsWith(".jar")) {
            throw new IllegalArgumentException("File not found: " + filePath);
        }

        loadedJarPaths.add(filePath);

        try {
            URL fileURL = filePath.toUri().toURL();   
            URLClassLoader classLoader = new URLClassLoader(new URL[]{fileURL}, PluginLoader.class.getClassLoader());
            activeLoaders.add(classLoader);
            List<String> classNames = getClassNames(filePath);

            for(String className: classNames) {
                try {
                    Class<?> loadedClass = Class.forName(className, true, classLoader);

                    if(!ExperimentCard.class.isAssignableFrom(loadedClass)) {
                        throw new ClassCastException("Class " + className + "tidak implements ExperimentCard");
                    }

                    ExperimentCard card = (ExperimentCard)loadedClass.getDeclaredConstructor().newInstance();
                    loadedCards.add(card);

                    System.out.println("Loaded Plugin card: " + loadedClass.getName());
                } catch (ClassNotFoundException | IllegalAccessException | IllegalArgumentException | InstantiationException | NoSuchMethodException | SecurityException | InvocationTargetException | ClassCastException e) {
                    System.err.println("Failed to load class: " + className + "(" + e.getMessage() + ")");
                }
            }
        } catch (MalformedURLException e) {
            throw new RuntimeException("Failed to read jar files");
        }

        return loadedCards;

    }
}
