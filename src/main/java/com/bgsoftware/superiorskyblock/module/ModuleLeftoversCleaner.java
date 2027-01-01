package com.bgsoftware.superiorskyblock.module;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.service.placeholders.PlaceholdersService;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.service.placeholders.PlaceholdersServiceImpl;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.event.HandlerList;
import org.bukkit.help.GenericCommandHelpTopic;
import org.bukkit.help.HelpTopic;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicesManager;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Removes references that are left to objects of a module after it was unloaded, so its class loader can be
 * garbage collected. An object belongs to the module if its class was defined by the module's class loader, or by a
 * class loader that has it as a parent (for example, class loaders of NMS adapters or generated event executors).
 * Everything is best-effort: a failure in one step is logged once and doesn't stop the other steps.
 */
public class ModuleLeftoversCleaner {

    private static final AtomicBoolean placeholdersFailure = new AtomicBoolean(false);
    private static final AtomicBoolean commandsFailure = new AtomicBoolean(false);
    private static final AtomicBoolean listenersFailure = new AtomicBoolean(false);
    private static final AtomicBoolean tasksFailure = new AtomicBoolean(false);
    private static final AtomicBoolean servicesFailure = new AtomicBoolean(false);
    private static final AtomicBoolean bukkitCommandsFailure = new AtomicBoolean(false);
    private static final AtomicBoolean helpTopicsFailure = new AtomicBoolean(false);
    private static final AtomicBoolean eventExecutorsFailure = new AtomicBoolean(false);
    private static final AtomicBoolean classDefinerFailure = new AtomicBoolean(false);

    @Nullable
    private static final Field EXECUTOR_FIELD = findExecutorField();

    private final SuperiorSkyblockPlugin plugin;
    private final ClassLoader moduleClassLoader;
    private int removedCount = 0;

    private ModuleLeftoversCleaner(SuperiorSkyblockPlugin plugin, ClassLoader moduleClassLoader) {
        this.plugin = plugin;
        this.moduleClassLoader = moduleClassLoader;
    }

    /**
     * Remove references to objects of the module from the registries of the plugin and the server.
     * Should be called after the module was disabled and before its class loader is closed.
     *
     * @param plugin            The plugin.
     * @param moduleName        The name of the module, used for logging.
     * @param moduleClassLoader The class loader of the module.
     */
    public static void cleanup(SuperiorSkyblockPlugin plugin, String moduleName, ClassLoader moduleClassLoader) {
        ModuleLeftoversCleaner cleaner = new ModuleLeftoversCleaner(plugin, moduleClassLoader);

        cleaner.runStep(placeholdersFailure, "placeholders", cleaner::removePlaceholders);
        cleaner.runStep(commandsFailure, "commands", cleaner::removeCommands);

        // When the plugin is disabled (its isEnabled is already false in onDisable), Bukkit removes its listeners,
        // tasks and services by itself, and the server may be shutting down; the server-wide steps are skipped.
        if (!plugin.isEnabled())
            return;

        cleaner.runStep(listenersFailure, "listeners", cleaner::removeListeners);
        cleaner.runStep(tasksFailure, "scheduled tasks", cleaner::cancelTasks);
        cleaner.runStep(servicesFailure, "services", cleaner::removeServices);
        cleaner.runStep(bukkitCommandsFailure, "Bukkit commands", cleaner::removeBukkitCommands);
        cleaner.runStep(helpTopicsFailure, "help topics", cleaner::removeHelpTopics);
        cleaner.runStep(eventExecutorsFailure, "event executors", cleaner::removeEventExecutors);
        cleaner.runStep(classDefinerFailure, "generated class loaders", cleaner::removeGeneratedClassLoaders);

        if (cleaner.removedCount > 0)
            Log.info("Removed ", cleaner.removedCount, " leftovers of the module ", moduleName, ".");
    }

    private void runStep(AtomicBoolean failureMessageSent, String stepName, Step step) {
        try {
            this.removedCount += step.run();
        } catch (Throwable error) {
            if (failureMessageSent.compareAndSet(false, true))
                Log.error(error, "An unexpected error occurred while removing ", stepName, " of an unloaded module:");
        }
    }

    private int removePlaceholders() {
        PlaceholdersService placeholdersService = plugin.getServices().getService(PlaceholdersService.class);
        if (!(placeholdersService instanceof PlaceholdersServiceImpl))
            return 0;
        return ((PlaceholdersServiceImpl) placeholdersService).removePlaceholdersIf(this::isOwned);
    }

    private int removeCommands() {
        return plugin.getCommands().removeCommandsIf(this::isOwned);
    }

    private int removeListeners() {
        int removed = 0;
        for (HandlerList handlerList : HandlerList.getHandlerLists()) {
            for (RegisteredListener registeredListener : handlerList.getRegisteredListeners()) {
                if (isOwned(registeredListener.getListener()) || isOwned(getFieldValue(registeredListener, EXECUTOR_FIELD))) {
                    handlerList.unregister(registeredListener);
                    ++removed;
                }
            }
        }
        return removed;
    }

    private int cancelTasks() {
        int removed = 0;
        for (BukkitTask task : Bukkit.getScheduler().getPendingTasks()) {
            if (task.getOwner() == plugin && isTaskOwned(task)) {
                task.cancel();
                ++removed;
            }
        }
        return removed;
    }

    private int removeServices() {
        ServicesManager servicesManager = Bukkit.getServicesManager();
        int removed = 0;
        for (Class<?> service : new ArrayList<>(servicesManager.getKnownServices())) {
            for (RegisteredServiceProvider<?> provider : servicesManager.getRegistrations(service)) {
                if (isOwned(provider.getProvider())) {
                    servicesManager.unregister(service, provider.getProvider());
                    ++removed;
                }
            }
        }
        return removed;
    }

    private int removeBukkitCommands() throws ReflectiveOperationException {
        Method getCommandMapMethod = Bukkit.getServer().getClass().getMethod("getCommandMap");
        CommandMap commandMap = (CommandMap) getCommandMapMethod.invoke(Bukkit.getServer());

        Field knownCommandsField = findField(commandMap.getClass(), "knownCommands");
        if (knownCommandsField == null)
            return 0;

        knownCommandsField.setAccessible(true);
        //noinspection unchecked
        Map<String, Command> knownCommands = (Map<String, Command>) knownCommandsField.get(commandMap);

        int removed = 0;
        Iterator<Command> iterator = knownCommands.values().iterator();
        while (iterator.hasNext()) {
            Command command = iterator.next();
            if (isOwned(command)) {
                iterator.remove();
                command.unregister(commandMap);
                ++removed;
            }
        }

        if (removed > 0) {
            // Paper 1.13+ keeps the commands in the brigadier tree as well.
            Method syncCommandsMethod = findMethod(Bukkit.getServer().getClass(), "syncCommands");
            if (syncCommandsMethod != null) {
                try {
                    syncCommandsMethod.setAccessible(true);
                    syncCommandsMethod.invoke(Bukkit.getServer());
                } catch (Throwable error) {
                    Log.error(error, "An unexpected error occurred while syncing commands after unloading a module:");
                }
            }
        }

        return removed;
    }

    private int removeHelpTopics() throws ReflectiveOperationException {
        Object helpMap = Bukkit.getHelpMap();
        Field helpTopicsField = findField(helpMap.getClass(), "helpTopics");
        if (helpTopicsField == null)
            return 0;

        helpTopicsField.setAccessible(true);
        //noinspection unchecked
        Map<String, HelpTopic> helpTopics = (Map<String, HelpTopic>) helpTopicsField.get(helpMap);

        Field commandField = GenericCommandHelpTopic.class.getDeclaredField("command");
        commandField.setAccessible(true);

        int removed = 0;
        synchronized (helpTopics) {
            Iterator<HelpTopic> iterator = helpTopics.values().iterator();
            while (iterator.hasNext()) {
                HelpTopic helpTopic = iterator.next();
                if (isOwned(helpTopic) || (helpTopic instanceof GenericCommandHelpTopic && isOwned(commandField.get(helpTopic)))) {
                    iterator.remove();
                    ++removed;
                }
            }
        }
        return removed;
    }

    private int removeEventExecutors() throws ReflectiveOperationException {
        // Paper 1.12 caches generated event executors by the methods of listeners.
        Class<?> eventExecutorClass = Class.forName("org.bukkit.plugin.EventExecutor");
        Field eventExecutorMapField;
        try {
            eventExecutorMapField = eventExecutorClass.getDeclaredField("eventExecutorMap");
        } catch (NoSuchFieldException error) {
            return 0;
        }

        eventExecutorMapField.setAccessible(true);
        Object eventExecutorMap = eventExecutorMapField.get(null);
        if (!(eventExecutorMap instanceof Map))
            return 0;

        int removed = 0;
        Iterator<? extends Map.Entry<?, ?>> iterator = ((Map<?, ?>) eventExecutorMap).entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<?, ?> entry = iterator.next();
            Object key = entry.getKey();
            if ((key instanceof Method && isOwned(((Method) key).getDeclaringClass())) || isOwned(entry.getValue())) {
                iterator.remove();
                ++removed;
            }
        }
        return removed;
    }

    private int removeGeneratedClassLoaders() throws ReflectiveOperationException {
        // Paper 1.12 keeps a class loader for generated event executors per class loader of listeners.
        Class<?> safeClassDefinerClass;
        try {
            safeClassDefinerClass = Class.forName("com.destroystokyo.paper.event.executor.asm.SafeClassDefiner");
        } catch (ClassNotFoundException error) {
            return 0;
        }

        Field instanceField = safeClassDefinerClass.getDeclaredField("INSTANCE");
        instanceField.setAccessible(true);
        Object instance = instanceField.get(null);

        Field loadersField = findField(safeClassDefinerClass, "loaders");
        if (instance == null || loadersField == null)
            return 0;

        loadersField.setAccessible(true);
        Object loaders = loadersField.get(instance);
        if (!(loaders instanceof Map))
            return 0;

        int removed = 0;
        Iterator<?> iterator = ((Map<?, ?>) loaders).keySet().iterator();
        while (iterator.hasNext()) {
            Object classLoader = iterator.next();
            if (classLoader instanceof ClassLoader && isLoaderOwned((ClassLoader) classLoader)) {
                iterator.remove();
                ++removed;
            }
        }
        return removed;
    }

    private boolean isTaskOwned(BukkitTask task) {
        // The runnable of the task is not exposed by the API, so it is read from the fields of the task
        // (task in 1.8-1.12, rTask and cTask in newer versions).
        for (Class<?> clazz = task.getClass(); clazz != null && clazz != Object.class; clazz = clazz.getSuperclass()) {
            for (Field field : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()))
                    continue;

                Class<?> fieldType = field.getType();
                if (fieldType != Runnable.class && fieldType != Consumer.class)
                    continue;

                if (isOwned(getFieldValue(task, field)))
                    return true;
            }
        }

        return false;
    }

    private boolean isOwned(@Nullable Object object) {
        if (object == null)
            return false;

        Class<?> clazz = object instanceof Class ? (Class<?>) object : object.getClass();
        ClassLoader classLoader = clazz.getClassLoader();
        return classLoader != null && isLoaderOwned(classLoader);
    }

    private boolean isLoaderOwned(ClassLoader classLoader) {
        for (ClassLoader current = classLoader; current != null; current = current.getParent()) {
            if (current == this.moduleClassLoader)
                return true;
        }

        return false;
    }

    @Nullable
    private static Object getFieldValue(Object object, @Nullable Field field) {
        if (field == null)
            return null;

        try {
            field.setAccessible(true);
            return field.get(object);
        } catch (Throwable error) {
            return null;
        }
    }

    @Nullable
    private static Method findMethod(Class<?> clazz, String name) {
        for (Class<?> current = clazz; current != null && current != Object.class; current = current.getSuperclass()) {
            try {
                return current.getDeclaredMethod(name);
            } catch (NoSuchMethodException ignored) {
            }
        }

        return null;
    }

    @Nullable
    private static Field findField(Class<?> clazz, String name) {
        for (Class<?> current = clazz; current != null && current != Object.class; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }

        return null;
    }

    @Nullable
    private static Field findExecutorField() {
        try {
            Field field = RegisteredListener.class.getDeclaredField("executor");
            field.setAccessible(true);
            return field;
        } catch (Throwable error) {
            return null;
        }
    }

    private interface Step {

        int run() throws Throwable;

    }

}
