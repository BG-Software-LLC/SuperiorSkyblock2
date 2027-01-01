package com.bgsoftware.superiorskyblock.module;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.commands.SuperiorCommand;
import com.bgsoftware.superiorskyblock.api.handlers.ModulesManager;
import com.bgsoftware.superiorskyblock.api.modules.ModuleLoadTime;
import com.bgsoftware.superiorskyblock.api.modules.PluginModule;
import com.bgsoftware.superiorskyblock.core.Either;
import com.bgsoftware.superiorskyblock.core.Manager;
import com.bgsoftware.superiorskyblock.core.backport.PatchBackportDownloader;
import com.bgsoftware.superiorskyblock.core.engine.NashornEngineDownloader;
import com.bgsoftware.superiorskyblock.core.io.FileClassLoader;
import com.bgsoftware.superiorskyblock.core.io.Files;
import com.bgsoftware.superiorskyblock.core.io.JarFiles;
import com.bgsoftware.superiorskyblock.core.io.loader.FilesLookup;
import com.bgsoftware.superiorskyblock.core.io.loader.FilesLookupFactory;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.module.container.ModulesContainer;
import com.google.common.base.Preconditions;
import org.bukkit.Bukkit;
import org.bukkit.event.Listener;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.net.URLClassLoader;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public class ModulesManagerImpl extends Manager implements ModulesManager {

    private final Map<ClassLoader, ModuleClassLoaderExposer.Handle> exposedClassLoaders = new ConcurrentHashMap<>();
    private final Set<String> pluginLoadedModuleClasses = ConcurrentHashMap.newKeySet();
    private final ModulesContainer modulesContainer;
    private final File modulesFolder;
    private final File dataFolder;

    public ModulesManagerImpl(SuperiorSkyblockPlugin plugin, ModulesContainer modulesContainer) {
        super(plugin);
        this.modulesContainer = modulesContainer;
        this.modulesFolder = new File(plugin.getDataFolder(), "modules");
        this.dataFolder = new File(plugin.getDataFolder(), "datastore/modules");
    }

    @Override
    public void loadData() {
        if (!modulesFolder.exists())
            //noinspection ResultOfMethodCallIgnored
            modulesFolder.mkdirs();

        registerModule(BuiltinModules.GENERATORS);
        registerModule(BuiltinModules.MISSIONS);
        registerModule(BuiltinModules.BANK);
        registerModule(BuiltinModules.UPGRADES);
        registerExternalModules();
    }

    @Override
    public void registerModule(PluginModule pluginModule) {
        Preconditions.checkNotNull(pluginModule, "pluginModule parameter cannot be null.");
        this.modulesContainer.registerModule(pluginModule, modulesFolder, dataFolder);
    }

    @Override
    public PluginModule registerModule(File moduleFile) throws IOException, ReflectiveOperationException {
        return registerModule(moduleFile, true);
    }

    /**
     * Register a module from a file.
     *
     * @param moduleFile    The jar file of the module.
     * @param exposeClasses Whether to make the classes of the module visible to other plugins.
     *                      The nashorn engine is never exposed: on servers where classes of modules are defined
     *                      by the plugin's class loader, it cannot find its resource bundles.
     */
    public PluginModule registerModule(File moduleFile, boolean exposeClasses) throws IOException, ReflectiveOperationException {
        Preconditions.checkArgument(moduleFile.exists(), "The file " + moduleFile.getName() + " does not exist.");
        Preconditions.checkArgument(moduleFile.getName().endsWith(".jar"), "The file " + moduleFile.getName() + " is not a valid jar file.");

        FileClassLoader moduleClassLoader = new FileClassLoader(moduleFile, plugin.getPluginClassLoader(),
                plugin.getNMSAlgorithms().getClassProcessor());

        // Make the classes of the module visible to other plugins.
        ModuleClassLoaderExposer.Handle exposedHandle = !exposeClasses ? null : ModuleClassLoaderExposer.expose(plugin,
                plugin.getPluginClassLoader(), moduleFile.getName(), moduleFile, moduleClassLoader);

        boolean registered = false;

        try {
            Either<Class<?>, Throwable> moduleClassLookup = JarFiles.getClass(moduleFile.toURL(), PluginModule.class, moduleClassLoader);

            if (moduleClassLookup.getRight() != null)
                throw new RuntimeException("An error occurred while reading " + moduleFile.getName(), moduleClassLookup.getRight());

            Class<?> moduleClass = moduleClassLookup.getLeft();

            if (moduleClass == null)
                throw new RuntimeException("The module file " + moduleFile.getName() + " is not valid.");

            if (moduleClass.getClassLoader() == plugin.getPluginClassLoader() &&
                    !this.pluginLoadedModuleClasses.add(moduleClass.getName())) {
                // On servers where classes of modules are defined by the plugin's class loader, they cannot be
                // unloaded: loading a module again uses the classes of the first time it was loaded.
                Log.warn("The classes of the module ", moduleFile.getName(), " were already loaded before; ",
                        "changes to the module will only be applied after restarting the server.");
            }

            PluginModule pluginModule = createInstance(moduleClass);

            if (exposedHandle != null && isNashornEngineModule(pluginModule.getName())) {
                if (exposedHandle.isDefiningInPluginClassLoader()) {
                    Log.warn("The nashorn engine module (", moduleFile.getName(), ") was loaded as a regular ",
                            "module; it may fail to find its resources until the server restarts.");
                } else {
                    exposedHandle.unregister();
                    exposedHandle = null;
                }
            }
            pluginModule.initModuleLoader(moduleFile, moduleClassLoader);

            if (exposedHandle != null)
                this.exposedClassLoaders.put(moduleClassLoader, exposedHandle);

            registerModule(pluginModule);

            // The container doesn't throw if the module failed to initialize, it just doesn't register it.
            registered = getModule(pluginModule.getName()) == pluginModule;

            return pluginModule;
        } finally {
            if (!registered && exposedHandle != null) {
                this.exposedClassLoaders.remove(moduleClassLoader);
                exposedHandle.unregister();
            }
        }
    }

    @Override
    public void unregisterModule(PluginModule pluginModule) {
        Preconditions.checkNotNull(pluginModule, "pluginModule parameter cannot be null.");
        Preconditions.checkState(getModule(pluginModule.getName()) != null, "PluginModule with the name " + pluginModule.getName() + " is not registered in the plugin anymore.");

        Log.info("Disabling the module ", pluginModule.getName(), "...");

        try {
            pluginModule.onDisable(plugin);
        } catch (Throwable error) {
            Log.error("An unexpected error occurred while disabling the module ", pluginModule.getName(), ".");
            Log.error(error, "Contact ", pluginModule.getAuthor(), " regarding this, this has nothing to do with the plugin.");
        }

        this.modulesContainer.unregisterModule(pluginModule);

        if (pluginModule instanceof BuiltinModule)
            return;

        // We now want to unload the ClassLoader and free the held handles for the file.
        ClassLoader classLoader = pluginModule.getClassLoader();

        // Remove references to objects of the module that were left in registries, so its classes can be unloaded.
        if (classLoader != null && classLoader != plugin.getPluginClassLoader())
            ModuleLeftoversCleaner.cleanup(plugin, pluginModule.getName(), classLoader);

        // Hide the classes of the module from other plugins before closing its ClassLoader.
        ModuleClassLoaderExposer.Handle exposedHandle = this.exposedClassLoaders.remove(classLoader);
        if (exposedHandle != null)
            exposedHandle.unregister();

        if (classLoader != plugin.getPluginClassLoader() && classLoader instanceof URLClassLoader) {
            try {
                ((URLClassLoader) classLoader).close();
                // This is an attempt to force Windows to free the handles of the file.
                System.gc();
            } catch (IOException ignored) {
            }
        }

    }

    @Override
    @Nullable
    public PluginModule getModule(String name) {
        Preconditions.checkNotNull(name, "name parameter cannot be null.");
        return this.modulesContainer.getModule(name);
    }

    @Override
    public Collection<PluginModule> getModules() {
        return this.modulesContainer.getModules();
    }

    @Override
    public void enableModule(PluginModule pluginModule) {
        Preconditions.checkNotNull(pluginModule, "pluginModule parameter cannot be null.");

        long startTime = System.currentTimeMillis();

        Log.info("Enabling the module ", pluginModule.getName(), "...");

        try {
            pluginModule.onEnable(plugin);
            startupModuleInternal(pluginModule);
        } catch (Throwable error) {
            Log.error("An unexpected error occurred while enabling the module ", pluginModule.getName(), ".");
            Log.error(error, "Contact ", pluginModule.getAuthor(), " regarding this, this has nothing to do with the plugin.");

            try {
                // Unregistering the module.
                unregisterModule(pluginModule);
            } catch (Throwable error2) {
                Log.error("An unexpected error occurred while disabling the module ", pluginModule.getName(), ".");
                Log.error(error2, "Contact ", pluginModule.getAuthor(), " regarding this, this has nothing to do with the plugin.");
            }

            return;
        }

        Log.info("Finished enabling the module ", pluginModule.getName(), " (Took ",
                System.currentTimeMillis() - startTime, "ms)");
    }

    @Override
    public void enableModules(ModuleLoadTime moduleLoadTime) {
        Preconditions.checkNotNull(moduleLoadTime, "moduleLoadTime parameter cannot be null.");
    }

    public void runModuleLifecycle(ModuleLoadTime moduleLoadTime, boolean isReload) {
        if (isReload) {
            reloadModulesInternal(moduleLoadTime);
        } else {
            enableModulesInternal(moduleLoadTime);
        }
    }

    private void reloadModulesInternal(ModuleLoadTime moduleLoadTime) {
        filterModules(moduleLoadTime).forEach(this::reloadModuleInternal);
    }

    private void enableModulesInternal(ModuleLoadTime moduleLoadTime) {
        filterModules(moduleLoadTime).forEach(this::enableModule);
    }

    private void reloadModuleInternal(PluginModule pluginModule) {
        try {
            pluginModule.onReload(plugin);
        } catch (Throwable error) {
            Log.error("An unexpected error occurred while reloading the module ", pluginModule.getName(), ".");
            Log.error(error, "Contact ", pluginModule.getAuthor(), " regarding this, this has nothing to do with the plugin.");
        }

        // We remove the old module data, as all listeners and commands were cleared due to the reload
        this.modulesContainer.removeModuleData(pluginModule);

        // Register module data again
        startupModuleInternal(pluginModule);
    }

    private void startupModuleInternal(PluginModule pluginModule) {
        Listener[] listeners = pluginModule.getModuleListeners(plugin);
        SuperiorCommand[] commands = pluginModule.getSuperiorCommands(plugin);
        SuperiorCommand[] adminCommands = pluginModule.getSuperiorAdminCommands(plugin);

        if (listeners != null || commands != null || adminCommands != null)
            this.modulesContainer.addModuleData(pluginModule, new ModuleData(listeners, commands, adminCommands));

        if (listeners != null) {
            for (Listener listener : listeners)
                Bukkit.getPluginManager().registerEvents(listener, plugin);
        }

        if (commands != null) {
            for (SuperiorCommand superiorCommand : commands)
                plugin.getCommands().registerCommand(superiorCommand);
        }

        if (adminCommands != null) {
            for (SuperiorCommand superiorCommand : adminCommands)
                plugin.getCommands().registerAdminCommand(superiorCommand);
        }
    }

    public void loadModulesData(SuperiorSkyblockPlugin plugin) {
        getModules().forEach(pluginModule -> {
            try {
                pluginModule.loadData(plugin);
            } catch (Throwable error) {
                Log.error("An unexpected error occurred while loading data for the module ", pluginModule.getName(), ".");
                Log.error(error, "Contact ", pluginModule.getAuthor(), " regarding this, this has nothing to do with the plugin.");
            }
        });
    }

    private static boolean isNashornEngineFile(String fileName) {
        return fileName.startsWith(NashornEngineDownloader.FILE_NAME_PREFIX);
    }

    private static boolean isNashornEngineModule(String moduleName) {
        return moduleName.equals(NashornEngineDownloader.MODULE_NAME);
    }

    private void registerExternalModules() {
        List<File> folderFiles = Files.listFolderFiles(modulesFolder, false, file -> file.getName().endsWith(".jar"));
        if (folderFiles.isEmpty())
            return;

        try (FilesLookup filesLookup = FilesLookupFactory.getInstance().lookupFolder(this.modulesFolder)) {
            for (File file : folderFiles) {
                String fileName = file.getName();
                try {
                    // Internal modules downloaded by the plugin are not exposed to other plugins.
                    registerModule(filesLookup.getFile(fileName), !isNashornEngineFile(fileName));
                } catch (Throwable error) {
                    Log.error(error, "An unexpected error occurred while registering module ", fileName, ":");
                }
            }
        }
    }

    private Stream<PluginModule> filterModules(ModuleLoadTime moduleLoadTime) {
        return this.modulesContainer.getModules().stream()
                .filter(pluginModule -> pluginModule.getLoadTime() == moduleLoadTime);
    }

    private PluginModule createInstance(Class<?> clazz) throws ReflectiveOperationException {
        Preconditions.checkArgument(PluginModule.class.isAssignableFrom(clazz), "Class " + clazz + " is not a PluginModule.");

        for (Constructor<?> constructor : clazz.getConstructors()) {
            if (constructor.getParameterCount() == 0) {
                if (!constructor.isAccessible())
                    constructor.setAccessible(true);

                return (PluginModule) constructor.newInstance();
            }
        }

        throw new IllegalArgumentException("Class " + clazz + " has no valid constructors.");
    }

}
