package com.bgsoftware.superiorskyblock.core.engine;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.modules.PluginModule;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.remote.RemoteHubDownloader;

import java.io.File;

public class NashornEngineDownloader {

    public static final String MODULE_NAME = "nashorn-engine";
    // The prefix of the name of the downloaded jar file.
    public static final String FILE_NAME_PREFIX = "SuperiorSkyblock2-NashornEngine-";

    private static final RemoteHubDownloader DOWNLOADER = new RemoteHubDownloader(
            "https://hub.bg-software.com/job/SuperiorSkyblock2%20-%20NashornEngine%20Module%20-%20Dev%20Builds/lastSuccessfulBuild/");

    public static boolean downloadEngine(SuperiorSkyblockPlugin plugin) {
        try {
            Log.info("Seems like you are missing a nashorn engine. Attempting to download one remotely...");
            File modulesDir = new File(plugin.getDataFolder(), "modules");
            File engineFile = DOWNLOADER.download(modulesDir, () -> deleteExistingModule(plugin));
            Log.info("Successfully downloaded the nashorn engine file, enabling it...");
            PluginModule pluginModule = plugin.getModules().registerModule(engineFile, false);
            plugin.getModules().enableModule(pluginModule);
            return true;
        } catch (Throwable error) {
            Log.error(error, "An unexpected error occurred while downloading nashorn engine:");
            return false;
        }
    }

    private static void deleteExistingModule(SuperiorSkyblockPlugin plugin) {
        PluginModule nashornEngineModule = plugin.getModules().getModule(MODULE_NAME);

        if (nashornEngineModule == null)
            return;

        plugin.getModules().unregisterModule(nashornEngineModule);

        try {
            nashornEngineModule.getModuleFile().delete();
        } catch (Exception ignored) {
        }
    }

}
