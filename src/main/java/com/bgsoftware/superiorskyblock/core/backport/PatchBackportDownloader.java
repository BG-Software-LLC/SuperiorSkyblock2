package com.bgsoftware.superiorskyblock.core.backport;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.modules.PluginModule;
import com.bgsoftware.superiorskyblock.core.io.loader.FilesLookup;
import com.bgsoftware.superiorskyblock.core.io.loader.FilesLookupFactory;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.remote.RemoteHubDownloader;

import java.io.File;

public class PatchBackportDownloader {

    public static final String MODULE_NAME = "patch-backport";

    private static final RemoteHubDownloader DOWNLOADER = new RemoteHubDownloader(
            "https://hub.bg-software.com/job/SuperiorSkyblock2%20-%20PatchBackport%20Module%20-%20Dev%20Builds/lastSuccessfulBuild/");

    public static boolean downloadBackport(SuperiorSkyblockPlugin plugin) {
        try {
            Log.info("Updating patch backport module...");
            File modulesDir = new File(plugin.getDataFolder(), "modules");
            File moduleFile = DOWNLOADER.download(modulesDir, () -> deleteExistingModule(plugin));
            Log.info("Successfully downloaded the patch backport file, enabling it...");

            PluginModule pluginModule;
            try (FilesLookup filesLookup = FilesLookupFactory.getInstance().lookupFolder(modulesDir)) {
                pluginModule = plugin.getModules().registerModule(filesLookup.getFile(moduleFile.getName()));
            }
            plugin.getModules().enableModule(pluginModule);
            return true;
        } catch (Throwable error) {
            Log.error(error, "An unexpected error occurred while downloading patch backport:");
            return false;
        }
    }

    private static void deleteExistingModule(SuperiorSkyblockPlugin plugin) {
        PluginModule module = plugin.getModules().getModule(MODULE_NAME);

        if (module == null)
            return;

        plugin.getModules().unregisterModule(module);

        // Fix the module file can be in .paper-remapped folder, which is not the actual module file we want to delete.
        File moduleFile = new File(plugin.getDataFolder(), "modules/" + module.getModuleFile().getName());

        try {
            moduleFile.delete();
        } catch (Exception ignored) {
        }
    }

}
