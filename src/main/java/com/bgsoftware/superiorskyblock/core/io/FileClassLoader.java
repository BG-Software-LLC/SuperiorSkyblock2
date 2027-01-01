package com.bgsoftware.superiorskyblock.core.io;

import com.bgsoftware.common.annotations.Nullable;
import com.google.common.io.ByteStreams;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.CodeSigner;
import java.security.CodeSource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

public class FileClassLoader extends URLClassLoader {

    static {
        // Classes of modules can be looked up by other plugins at the same time this class loader loads classes.
        // Being parallel capable, the class-loading lock is held per class name and not for the whole class loader.
        ClassLoader.registerAsParallelCapable();
    }

    // How many FileClassLoader#loadClass calls run on the current thread.
    private static final ThreadLocal<int[]> LOADING_DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    private final Map<String, Class<?>> classes = new ConcurrentHashMap<>();

    private JarFile jar;
    private final Manifest manifest;
    private final URL url;
    @Nullable
    private final ClassProcessor classProcessor;

    public FileClassLoader(File file, ClassLoader pluginClassLoader, @Nullable ClassProcessor classProcessor) throws IOException {
        super(new URL[]{file.toURI().toURL()}, pluginClassLoader);

        this.jar = new JarFile(file);
        this.manifest = jar.getManifest();
        this.url = file.toURI().toURL();
        this.classProcessor = classProcessor;
    }

    /**
     * Whether a {@link FileClassLoader} is loading a class on the current thread.
     * Lookups done by the parent class loaders in this case come from a file class loader.
     */
    public static boolean isLoadingClass() {
        return LOADING_DEPTH.get()[0] > 0;
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        int[] loadingDepth = LOADING_DEPTH.get();
        ++loadingDepth[0];
        try {
            return super.loadClass(name, resolve);
        } finally {
            --loadingDepth[0];
        }
    }

    @Nullable
    @Override
    public URL getResource(String name) {
        URL url = findResource(name);
        return url == null ? super.getResource(name) : url;
    }

    @Override
    public void close() throws IOException {
        this.classes.clear();

        jar.close();
        this.jar = null;

        super.close();
    }

    /**
     * Get a class that is defined by this class loader only, without delegating to the parent class loader.
     * This is used by other plugins' class loaders when they look up classes of modules, and therefore must not
     * call {@link #loadClass(String)}: the parent would look up the plugins again and recurse back here.
     * It also doesn't take the class-loading lock of this class loader, so lookups from other class loaders
     * cannot deadlock with class loading of this class loader.
     *
     * @param name The binary name of the class.
     * @return The class, defined by this class loader.
     * @throws ClassNotFoundException If the class is not inside the module's jar, or the class loader was closed.
     */
    public Class<?> findOwnClass(String name) throws ClassNotFoundException {
        Class<?> result = findLoadedClass(name);
        if (result != null) {
            if (result.getClassLoader() == this)
                return result;
            throw new ClassNotFoundException(name);
        }

        JarFile jar = this.jar;
        if (jar == null)
            throw new ClassNotFoundException(name);

        String path = name.replace('.', '/').concat(".class");

        try {
            if (jar.getJarEntry(path) == null)
                throw new ClassNotFoundException(name);
        } catch (IllegalStateException error) {
            // The jar was closed while looking up the class.
            throw new ClassNotFoundException(name, error);
        }

        return findClass(name);
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        Class<?> result = classes.get(name);

        if (result == null) {
            JarFile jar = this.jar;
            if (jar == null)
                throw new ClassNotFoundException(name);

            String path = name.replace('.', '/').concat(".class");
            JarEntry entry = jar.getJarEntry(path);

            if (entry != null) {
                byte[] classBytes;

                try (InputStream is = jar.getInputStream(entry)) {
                    //noinspection UnstableApiUsage
                    classBytes = ByteStreams.toByteArray(is);
                } catch (IOException ex) {
                    throw new ClassNotFoundException(name, ex);
                }

                if (classProcessor != null)
                    classBytes = classProcessor.processClass(classBytes, path);

                int dot = name.lastIndexOf('.');
                if (dot != -1) {
                    String pkgName = name.substring(0, dot);
                    if (getPackage(pkgName) == null) {
                        try {
                            if (manifest != null) {
                                definePackage(pkgName, manifest, url);
                            } else {
                                definePackage(pkgName, null, null, null, null, null, null, null);
                            }
                        } catch (IllegalArgumentException ex) {
                            if (getPackage(pkgName) == null) {
                                throw new IllegalStateException("Cannot find package " + pkgName);
                            }
                        }
                    }
                }

                CodeSigner[] signers = entry.getCodeSigners();
                CodeSource source = new CodeSource(url, signers);

                try {
                    result = defineClass(name, classBytes, 0, classBytes.length, source);
                } catch (LinkageError error) {
                    // Another thread may have defined this class in the meantime.
                    Class<?> loadedClass = findLoadedClass(name);
                    if (loadedClass == null || loadedClass.getClassLoader() != this)
                        throw error;
                    result = loadedClass;
                }
            }

            if (result == null) {
                result = super.findClass(name);
            }

            classes.put(name, result);
        }

        return result;
    }

}
