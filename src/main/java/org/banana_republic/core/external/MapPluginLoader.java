package org.banana_republic.core.external;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

import org.banana_republic.board.map.MapGeneratorPlugin;

public class MapPluginLoader {
    public static MapGeneratorPlugin load(Path jarPath, String className) throws Exception {
        URL[] urls = {jarPath.toUri().toURL()};
        
        try (URLClassLoader loader = new URLClassLoader(urls)){
            Class<?> clazz = loader.loadClass(className);
            Object instance = clazz.getDeclaredConstructor().newInstance();

            return (MapGeneratorPlugin) instance;
        }
    }

    public static String getMapGeneratorClassName(Path jarPath) throws Exception {
        try(JarFile jarFile = new JarFile(jarPath.toFile())){
            Manifest manifest = jarFile.getManifest();

            return manifest.getMainAttributes().getValue("Map-Generator-Class");
        }
    }
}