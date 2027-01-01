package com.bgsoftware.superiorskyblock.module;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.core.io.CompositeJarFile;
import com.bgsoftware.superiorskyblock.core.io.FileClassLoader;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.jar.JarFile;

/**
 * Makes the classes of modules visible to other plugins on servers without {@code PaperClassLoaderStorage}
 * (Spigot, and Paper 1.19.2 and older). There, other plugins look up classes of other plugins through their
 * {@code JavaPluginLoader}. Two strategies are used, in this order:
 * <ul>
 *     <li>Plugin loader cache (1.8 - 1.15): {@code JavaPluginLoader.getClassByName} first reads its {@code classes}
 *     map, without checking which class loader defined the class. That map is replaced with a map that also looks up
 *     classes of modules. Classes of modules are still defined by the class loaders of the modules.</li>
 *     <li>Composite jar (1.16+): the plugin loader has no such map, or casts the class loader of classes it finds
 *     there, and only classes that were defined by the class loader of a plugin are returned to other plugins.
 *     The jar of the plugin's class loader is replaced with a {@link CompositeJarFile} that also contains the jars of
 *     modules, so classes of modules are defined by the plugin's class loader (module class loaders delegate to it
 *     first). In this case, classes of unloaded modules stay loaded until the server restarts, and resources looked up
 *     through classes of modules come from the plugin's jar.</li>
 * </ul>
 */
public class LegacyModuleClassesExposer {

    private static final AtomicBoolean failureMessageSent = new AtomicBoolean(false);
    private static final AtomicBoolean compositeJarMessageSent = new AtomicBoolean(false);

    private static final Object lock = new Object();
    @Nullable
    private static ClassLoader setupClassLoader;
    @Nullable
    private static ModuleClassesMap moduleClassesMap;
    @Nullable
    private static CompositeJarFile compositeJar;

    private LegacyModuleClassesExposer() {

    }

    @Nullable
    public static ModuleClassLoaderExposer.Handle expose(JavaPlugin plugin, ClassLoader pluginClassLoader, String moduleName,
                                                         File moduleFile, FileClassLoader moduleClassLoader) {
        try {
            synchronized (lock) {
                if (setupClassLoader != pluginClassLoader)
                    setup(plugin, pluginClassLoader);

                if (moduleClassesMap != null) {
                    ModuleClassesMap moduleClassesMap = LegacyModuleClassesExposer.moduleClassesMap;
                    moduleClassesMap.moduleClassLoaders.add(moduleClassLoader);
                    return () -> moduleClassesMap.moduleClassLoaders.remove(moduleClassLoader);
                }

                if (compositeJar != null) {
                    if (compositeJarMessageSent.compareAndSet(false, true)) {
                        Log.info("On this server, classes of modules are defined by the class loader of ",
                                plugin.getName(), ": resources looked up through classes of modules come from the jar of ",
                                plugin.getName(), ", and classes of unloaded modules stay loaded until the server restarts.");
                    }

                    CompositeJarFile compositeJar = LegacyModuleClassesExposer.compositeJar;
                    JarFile moduleJar = compositeJar.addJar(moduleFile);
                    return new CompositeJarHandle(compositeJar, moduleJar);
                }
            }
        } catch (Throwable error) {
            ModuleClassLoaderExposer.logFailure(failureMessageSent, "Cannot make classes of the module " + moduleName +
                    " visible to other plugins:", error);
        }

        return null;
    }

    private static void setup(JavaPlugin plugin, ClassLoader pluginClassLoader) throws ReflectiveOperationException, IOException {
        setupClassLoader = pluginClassLoader;
        moduleClassesMap = null;
        compositeJar = null;

        if (setupModuleClassesMap(plugin, pluginClassLoader)) {
            Log.info("Classes of modules are visible to other plugins through the class cache of the plugin loader.");
            return;
        }

        if (setupCompositeJar(pluginClassLoader)) {
            Log.info("Classes of modules are visible to other plugins through the jar of ", plugin.getName(), ".");
            return;
        }

        Log.info("Classes of modules are not visible to other plugins on this server software.");
    }

    private static boolean setupModuleClassesMap(JavaPlugin plugin, ClassLoader pluginClassLoader) throws ReflectiveOperationException {
        // Since 1.16, the plugin class loader casts the class loader of classes found in the plugin loader's cache.
        if (findField(pluginClassLoader.getClass(), "seenIllegalAccess", null) != null)
            return false;

        Object pluginLoader = plugin.getPluginLoader();
        Field classesField = findField(pluginLoader.getClass(), "classes", Map.class);
        if (classesField == null)
            return false;

        classesField.setAccessible(true);

        //noinspection unchecked
        Map<String, Class<?>> currentClasses = (Map<String, Class<?>>) classesField.get(pluginLoader);

        if (currentClasses instanceof ModuleClassesMap) {
            moduleClassesMap = (ModuleClassesMap) currentClasses;
            return true;
        }

        ModuleClassesMap newClasses = new ModuleClassesMap();
        newClasses.putAll(currentClasses);
        classesField.set(pluginLoader, newClasses);

        if (classesField.get(pluginLoader) != newClasses)
            return false;

        // Classes that were added to the old map while copying it.
        for (Map.Entry<String, Class<?>> entry : currentClasses.entrySet())
            newClasses.putIfAbsent(entry.getKey(), entry.getValue());

        moduleClassesMap = newClasses;
        return true;
    }

    private static boolean setupCompositeJar(ClassLoader pluginClassLoader) throws ReflectiveOperationException, IOException {
        Field jarField = findField(pluginClassLoader.getClass(), null, JarFile.class);
        if (jarField == null)
            return false;

        jarField.setAccessible(true);

        JarFile currentJar = (JarFile) jarField.get(pluginClassLoader);
        if (currentJar instanceof CompositeJarFile) {
            compositeJar = (CompositeJarFile) currentJar;
            return true;
        }

        CompositeJarFile newJar = new CompositeJarFile(new File(currentJar.getName()), currentJar);
        try {
            // On Java 26+, changing final fields through reflection may print a warning or be denied.
            jarField.set(pluginClassLoader, newJar);
        } catch (Throwable error) {
            // The jar does not own the plugin's jar yet, so closing it doesn't close the plugin's jar.
            newJar.close();
            throw error;
        }

        if (jarField.get(pluginClassLoader) != newJar) {
            newJar.close();
            return false;
        }

        newJar.setOwnsMainJar();
        compositeJar = newJar;
        return true;
    }

    @Nullable
    private static Field findField(Class<?> clazz, @Nullable String name, @Nullable Class<?> type) {
        for (Class<?> current = clazz; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()))
                    continue;
                if (name != null && !field.getName().equals(name))
                    continue;
                if (type != null && field.getType() != type)
                    continue;
                return field;
            }
        }

        return null;
    }

    private static final class CompositeJarHandle implements ModuleClassLoaderExposer.Handle {

        private final CompositeJarFile compositeJar;
        private final JarFile moduleJar;

        CompositeJarHandle(CompositeJarFile compositeJar, JarFile moduleJar) {
            this.compositeJar = compositeJar;
            this.moduleJar = moduleJar;
        }

        @Override
        public void unregister() {
            // Classes that were already loaded stay in the plugin's class loader.
            this.compositeJar.removeJar(this.moduleJar);
        }

        @Override
        public boolean isDefiningInPluginClassLoader() {
            return true;
        }

    }

    /**
     * The class cache of the plugin loader, which also looks up classes of modules.
     * Classes of modules are not stored in the map, so they are not kept after the module is unloaded.
     */
    private static final class ModuleClassesMap extends ConcurrentHashMap<String, Class<?>> {

        private final List<FileClassLoader> moduleClassLoaders = new CopyOnWriteArrayList<>();

        @Override
        public Class<?> get(Object key) {
            Class<?> result = super.get(key);

            // Lookups that come from file class loaders are skipped: the plugin class loader caches classes it
            // receives from here, and modules must keep loading their classes from their own class loaders.
            if (result != null || !(key instanceof String) || FileClassLoader.isLoadingClass())
                return result;

            String name = (String) key;

            for (FileClassLoader moduleClassLoader : this.moduleClassLoaders) {
                try {
                    return moduleClassLoader.findOwnClass(name);
                } catch (ClassNotFoundException | LinkageError ignored) {
                }
            }

            return null;
        }

        @Override
        public boolean containsKey(Object key) {
            // Used by the plugin loader before caching a class of a plugin; must only check the cached classes.
            return super.get(key) != null;
        }

    }

}
