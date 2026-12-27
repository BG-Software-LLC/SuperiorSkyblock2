package com.bgsoftware.superiorskyblock.external.profiles;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.config.SettingsManager;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.IslandPrivilege;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Keeps information about disbanded islands. It can't be used to restore them.
 */
class IslandArchives {

    private final SuperiorSkyblockPlugin plugin;
    private final ProfilesProvider profilesProvider;
    private final File archivesFolder;
    final File journalFolder;

    IslandArchives(SuperiorSkyblockPlugin plugin, ProfilesProvider profilesProvider) {
        this.plugin = plugin;
        this.profilesProvider = profilesProvider;
        this.archivesFolder = new File(plugin.getDataFolder(), "archives");
        this.journalFolder = new File(plugin.getDataFolder(), "journal");
    }

    void archive(Island island) throws IOException {
        YamlConfiguration archive = new YamlConfiguration();

        archive.set("uuid", island.getUniqueId().toString());
        archive.set("name", island.getRawName());
        archive.set("created-at", island.getCreationTime());
        archive.set("disbanded-at", System.currentTimeMillis() / 1000);
        archive.set("center", island.getCenterPosition().toString());
        archive.set("schematic", island.getSchematicName());
        archive.set("worth", island.getWorth().toPlainString());
        archive.set("level", island.getIslandLevel().toPlainString());
        archive.set("bank", island.getIslandBank().getBalance().toPlainString());
        archive.set("size", island.getIslandSize());
        island.getUpgrades().forEach((upgrade, level) -> archive.set("upgrades." + upgrade, level));

        writePlayer(archive.createSection("owner"), island.getOwner());
        for (SuperiorPlayer islandMember : island.getIslandMembers(false)) {
            ConfigurationSection section = archive.createSection("members." + islandMember.getUniqueId());
            writePlayer(section, islandMember);
            section.set("role", islandMember.getPlayerRole().getName());
        }
        for (SuperiorPlayer bannedPlayer : island.getBannedPlayers())
            writePlayer(archive.createSection("banned." + bannedPlayer.getUniqueId()), bannedPlayer);

        island.getRolePermissions().forEach((privilege, role) ->
                archive.set("permissions.roles." + privilege.getName(), role.getName()));
        island.getPlayerPermissions().forEach((superiorPlayer, permissionNode) -> {
            List<String> privileges = new LinkedList<>();
            for (IslandPrivilege privilege : IslandPrivilege.values()) {
                if (permissionNode.hasPermission(privilege))
                    privileges.add(privilege.getName());
            }
            archive.set("permissions.players." + superiorPlayer.getUniqueId(), privileges);
        });

        archive.save(new File(this.archivesFolder, island.getUniqueId() + ".yml"));
    }

    private void writePlayer(ConfigurationSection section, SuperiorPlayer superiorPlayer) {
        UUID playerUUID = superiorPlayer.getUniqueId();
        section.set("name", superiorPlayer.getName());
        section.set("profile", playerUUID.toString());
        section.set("profile-name", this.profilesProvider.getProfileName(playerUUID));
        section.set("account", this.profilesProvider.getAccount(playerUUID).toString());
    }

    /**
     * @return The amount of files that are older than their retention time.
     */
    int purge(boolean delete) {
        SettingsManager.Profiles settings = this.plugin.getSettings().getProfiles();
        int purgedFiles = purge(this.archivesFolder, settings.getArchivesRetentionDays(), delete) +
                purge(this.journalFolder, settings.getJournalRetentionDays(), delete);
        if (delete && purgedFiles > 0)
            Log.info("Deleted ", purgedFiles, " old archives and journals.");
        return purgedFiles;
    }

    private static int purge(File folder, int retentionDays, boolean delete) {
        long purgeBefore = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(retentionDays);
        File[] files = folder.listFiles(file -> file.isFile() && file.lastModified() < purgeBefore);
        int purgedFiles = 0;
        if (files != null) {
            for (File file : files) {
                if (!delete || file.delete())
                    ++purgedFiles;
            }
        }
        return purgedFiles;
    }

}
