package com.bgsoftware.superiorskyblock.module;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.core.io.FileClassLoader;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Makes the classes of modules visible to other plugins.
 * Other plugins only look up classes in the class loaders of plugins. On Paper, these are registered in
 * {@code PaperClassLoaderStorage}; this class registers a {@code ConfiguredPluginClassLoader} proxy there for each
 * module, which returns only the classes that the module's class loader defines.
 * The proxy is registered with an access-backed group that can access no class loaders: this way it is added once to
 * the global group (which Spigot plugins look up) and to the groups of Paper plugins that can access SSB2, and its own
 * group doesn't receive the class loaders registered after it, so unregistering removes it completely.
 * Everything is done through reflection, as these classes are internal Paper API that doesn't exist on Spigot.
 * <p>
 * On servers without this storage, {@link LegacyModuleClassesExposer} is used instead.
 */
public class ModuleClassLoaderExposer {

    private static final String STORAGE_CLASS = "io.papermc.paper.plugin.provider.classloader.PaperClassLoaderStorage";
    private static final String CONFIGURED_LOADER_CLASS = "io.papermc.paper.plugin.provider.classloader.ConfiguredPluginClassLoader";
    private static final String LOADER_ACCESS_CLASS = "io.papermc.paper.plugin.provider.classloader.ClassLoaderAccess";

    private static final AtomicBoolean registerFailureMessageSent = new AtomicBoolean(false);
    private static final AtomicBoolean unregisterFailureMessageSent = new AtomicBoolean(false);

    @Nullable
    private static final Storage STORAGE = loadStorage();

    private ModuleClassLoaderExposer() {

    }

    /**
     * Expose the classes of a module to other plugins.
     *
     * This must be called before classes of the module are loaded.
     *
     * @param plugin            The plugin that loads the module.
     * @param pluginClassLoader The class loader of the plugin.
     * @param moduleName        The name of the module, used for logging.
     * @param moduleFile        The jar file of the module.
     * @param moduleClassLoader The class loader of the module.
     * @return A handle to hide the classes again, or null if the classes could not be exposed.
     */
    @Nullable
    public static Handle expose(JavaPlugin plugin, ClassLoader pluginClassLoader, String moduleName,
                                File moduleFile, FileClassLoader moduleClassLoader) {
        if (STORAGE == null)
            return LegacyModuleClassesExposer.expose(plugin, pluginClassLoader, moduleName, moduleFile, moduleClassLoader);

        try {
            ModuleLoaderInvocationHandler handler = new ModuleLoaderInvocationHandler(plugin, moduleName, moduleClassLoader);
            Object proxy = Proxy.newProxyInstance(STORAGE.configuredLoaderClass.getClassLoader(),
                    new Class<?>[]{STORAGE.configuredLoaderClass}, handler);
            handler.group = STORAGE.registerAccessBackedGroup.invoke(STORAGE.instance.invoke(null), proxy, STORAGE.noAccess);
            return new PaperHandle(proxy, handler);
        } catch (Throwable error) {
            logFailure(registerFailureMessageSent, "Cannot make classes of the module " + moduleName +
                    " visible to other plugins:", error);
            return null;
        }
    }

    @Nullable
    private static Storage loadStorage() {
        try {
            Class<?> storageClass = Class.forName(STORAGE_CLASS);
            Class<?> configuredLoaderClass = Class.forName(CONFIGURED_LOADER_CLASS);
            Class<?> loaderAccessClass = Class.forName(LOADER_ACCESS_CLASS);
            Object noAccess = Proxy.newProxyInstance(loaderAccessClass.getClassLoader(),
                    new Class<?>[]{loaderAccessClass}, new NoAccessInvocationHandler());
            return new Storage(configuredLoaderClass, noAccess,
                    storageClass.getMethod("instance"),
                    storageClass.getMethod("registerAccessBackedGroup", configuredLoaderClass, loaderAccessClass),
                    storageClass.getMethod("unregisterClassloader", configuredLoaderClass));
        } catch (ClassNotFoundException error) {
            // Not a Paper server, or a Paper version without the classloader storage.
            return null;
        } catch (Throwable error) {
            logFailure(registerFailureMessageSent, "Cannot make classes of modules visible to other plugins:", error);
            return null;
        }
    }

    static void logFailure(AtomicBoolean messageSent, String message, Throwable error) {
        if (messageSent.compareAndSet(false, true)) {
            Throwable cause = error instanceof InvocationTargetException && error.getCause() != null ?
                    error.getCause() : error;
            Log.error(cause, message);
        }
    }

    public interface Handle {

        void unregister();

        /**
         * Whether classes of the module are defined by the class loader of the plugin.
         * In this case, unregistering the handle cannot hide classes that were already loaded.
         */
        default boolean isDefiningInPluginClassLoader() {
            return false;
        }

    }

    private static final class PaperHandle implements Handle {

        private final Object proxy;
        private final ModuleLoaderInvocationHandler handler;
        private boolean unregistered = false;

        private PaperHandle(Object proxy, ModuleLoaderInvocationHandler handler) {
            this.proxy = proxy;
            this.handler = handler;
        }

        @Override
        public synchronized void unregister() {
            if (unregistered || STORAGE == null)
                return;

            unregistered = true;

            try {
                STORAGE.unregisterClassloader.invoke(STORAGE.instance.invoke(null), proxy);
            } catch (Throwable error) {
                logFailure(unregisterFailureMessageSent, "Cannot hide classes of modules from other plugins:", error);
            } finally {
                // In case a copy of the proxy is still registered somewhere, it should not find classes anymore
                // nor keep the module alive.
                handler.release();
            }
        }

    }

    private static final class Storage {

        private final Class<?> configuredLoaderClass;
        private final Object noAccess;
        private final Method instance;
        private final Method registerAccessBackedGroup;
        private final Method unregisterClassloader;

        Storage(Class<?> configuredLoaderClass, Object noAccess, Method instance, Method registerAccessBackedGroup,
                Method unregisterClassloader) {
            this.configuredLoaderClass = configuredLoaderClass;
            this.noAccess = noAccess;
            this.instance = instance;
            this.registerAccessBackedGroup = registerAccessBackedGroup;
            this.unregisterClassloader = unregisterClassloader;
        }

    }

    private static final class NoAccessInvocationHandler implements InvocationHandler {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            int argsCount = args == null ? 0 : args.length;

            switch (method.getName()) {
                case "equals":
                    if (argsCount == 1)
                        return proxy == args[0];
                    break;
                case "hashCode":
                    if (argsCount == 0)
                        return System.identityHashCode(proxy);
                    break;
                case "toString":
                    if (argsCount == 0)
                        return "ModuleClassLoaderAccess{none}";
                    break;
            }

            // canAccess: the group of a module class loader cannot access any other class loader.
            return method.getReturnType() == boolean.class ? false : null;
        }

    }

    private static final class ModuleLoaderInvocationHandler implements InvocationHandler {

        private final PluginDescriptionFile description;
        private final String pluginName;
        private final String moduleName;
        @Nullable
        private volatile JavaPlugin plugin;
        @Nullable
        private volatile FileClassLoader moduleClassLoader;
        @Nullable
        private volatile Object group;

        ModuleLoaderInvocationHandler(JavaPlugin plugin, String moduleName, FileClassLoader moduleClassLoader) {
            this.description = plugin.getDescription();
            this.pluginName = plugin.getName();
            this.moduleName = moduleName;
            this.plugin = plugin;
            this.moduleClassLoader = moduleClassLoader;
        }

        void release() {
            this.moduleClassLoader = null;
            this.plugin = null;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            int argsCount = args == null ? 0 : args.length;

            switch (method.getName()) {
                case "loadClass":
                    if (argsCount >= 1 && args[0] instanceof String) {
                        FileClassLoader moduleClassLoader = this.moduleClassLoader;
                        if (moduleClassLoader == null)
                            throw new ClassNotFoundException((String) args[0]);
                        return moduleClassLoader.findOwnClass((String) args[0]);
                    }
                    break;
                case "getConfiguration":
                    if (argsCount == 0)
                        return description;
                    break;
                case "getPlugin":
                    if (argsCount == 0)
                        return plugin;
                    break;
                case "getGroup":
                    if (argsCount == 0)
                        return group;
                    break;
                case "init":
                    throw new UnsupportedOperationException("Module class loaders cannot be initialized with a plugin.");
                case "close":
                    // The module class loader is closed by the modules manager.
                    if (argsCount == 0)
                        return null;
                    break;
                case "equals":
                    if (argsCount == 1)
                        return proxy == args[0];
                    break;
                case "hashCode":
                    if (argsCount == 0)
                        return System.identityHashCode(proxy);
                    break;
                case "toString":
                    if (argsCount == 0)
                        return "ModuleClassLoader{plugin=" + pluginName + ", module=" + moduleName + "}";
                    break;
            }

            return getDefaultValue(method.getReturnType());
        }

        @Nullable
        private static Object getDefaultValue(Class<?> type) {
            if (!type.isPrimitive() || type == void.class)
                return null;
            if (type == boolean.class)
                return false;
            if (type == char.class)
                return '\0';
            if (type == long.class)
                return 0L;
            if (type == float.class)
                return 0F;
            if (type == double.class)
                return 0D;
            if (type == byte.class)
                return (byte) 0;
            if (type == short.class)
                return (short) 0;
            return 0;
        }

    }

}
