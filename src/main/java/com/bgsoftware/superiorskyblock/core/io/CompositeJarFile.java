package com.bgsoftware.superiorskyblock.core.io;

import com.bgsoftware.common.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.security.CodeSigner;
import java.security.cert.Certificate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;

/**
 * A jar file that looks up entries in a main jar first, and then in additional jars.
 * It replaces the jar of the plugin's class loader on servers where modules cannot be registered as plugin class
 * loaders, so classes of modules are defined by the plugin's class loader and become visible to other plugins.
 * Only {@link #getJarEntry(String)} and {@link #getInputStream(ZipEntry)} look at the additional jars, as these are
 * the only methods the plugin class loader uses for loading classes.
 */
public class CompositeJarFile extends JarFile {

    private final JarFile mainJar;
    private final List<JarFile> additionalJars = new CopyOnWriteArrayList<>();
    // The main jar is owned by this jar only once it replaced the main jar; otherwise, it must not be closed.
    private volatile boolean ownsMainJar = false;

    public CompositeJarFile(File file, JarFile mainJar) throws IOException {
        super(file);
        this.mainJar = mainJar;
    }

    /**
     * Mark that this jar replaced the main jar, so closing it also closes the main jar.
     */
    public void setOwnsMainJar() {
        this.ownsMainJar = true;
    }

    public JarFile addJar(File file) throws IOException {
        JarFile jarFile = new JarFile(file);
        this.additionalJars.add(jarFile);
        return jarFile;
    }

    public void removeJar(JarFile jarFile) {
        if (this.additionalJars.remove(jarFile)) {
            try {
                jarFile.close();
            } catch (IOException ignored) {
            }
        }
    }

    @Nullable
    @Override
    public JarEntry getJarEntry(String name) {
        JarEntry entry = this.mainJar.getJarEntry(name);
        if (entry != null)
            return entry;

        for (JarFile jarFile : this.additionalJars) {
            try {
                JarEntry additionalEntry = jarFile.getJarEntry(name);
                if (additionalEntry != null)
                    return new AdditionalJarEntry(jarFile, additionalEntry);
            } catch (IllegalStateException ignored) {
                // The jar was closed in the meantime.
            }
        }

        return null;
    }

    @Override
    public InputStream getInputStream(ZipEntry entry) throws IOException {
        if (entry instanceof AdditionalJarEntry) {
            AdditionalJarEntry additionalEntry = (AdditionalJarEntry) entry;
            try {
                return additionalEntry.owner.getInputStream(additionalEntry.entry);
            } catch (IllegalStateException error) {
                // The jar was closed in the meantime.
                throw new IOException(error);
            }
        }

        return this.mainJar.getInputStream(entry);
    }

    @Override
    public void close() throws IOException {
        try {
            for (JarFile jarFile : this.additionalJars) {
                try {
                    jarFile.close();
                } catch (IOException ignored) {
                }
            }
            this.additionalJars.clear();
            // This is also called when the jar is finalized (Java 8-11), so it must not close the main jar
            // if it doesn't own it.
            if (this.ownsMainJar)
                this.mainJar.close();
        } finally {
            super.close();
        }
    }

    private static final class AdditionalJarEntry extends JarEntry {

        private final JarFile owner;
        private final JarEntry entry;

        AdditionalJarEntry(JarFile owner, JarEntry entry) {
            super(entry);
            this.owner = owner;
            this.entry = entry;
        }

        @Nullable
        @Override
        public CodeSigner[] getCodeSigners() {
            return this.entry.getCodeSigners();
        }

        @Nullable
        @Override
        public Certificate[] getCertificates() {
            return this.entry.getCertificates();
        }

    }

}
