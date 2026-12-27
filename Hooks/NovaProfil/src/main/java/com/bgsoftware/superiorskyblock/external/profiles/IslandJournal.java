package com.bgsoftware.superiorskyblock.external.profiles;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.events.IslandBanEvent;
import com.bgsoftware.superiorskyblock.api.events.IslandCoopPlayerEvent;
import com.bgsoftware.superiorskyblock.api.events.IslandCreateEvent;
import com.bgsoftware.superiorskyblock.api.events.IslandDisbandEvent;
import com.bgsoftware.superiorskyblock.api.events.IslandInviteEvent;
import com.bgsoftware.superiorskyblock.api.events.IslandJoinEvent;
import com.bgsoftware.superiorskyblock.api.events.IslandKickEvent;
import com.bgsoftware.superiorskyblock.api.events.IslandQuitEvent;
import com.bgsoftware.superiorskyblock.api.events.IslandTransferEvent;
import com.bgsoftware.superiorskyblock.api.events.IslandUnbanEvent;
import com.bgsoftware.superiorskyblock.api.events.IslandUncoopPlayerEvent;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collections;

/**
 * Writes what happens to islands in a file per day.
 */
public class IslandJournal implements Listener {

    private final File folder;
    private final ProfilesProvider profilesProvider;

    IslandJournal(IslandArchives archives, ProfilesProvider profilesProvider) {
        this.folder = archives.journalFolder;
        this.profilesProvider = profilesProvider;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIslandBan(IslandBanEvent e) {
        write("BAN", e.getIsland(), e.getPlayer(), e.getTarget());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIslandCoopPlayer(IslandCoopPlayerEvent e) {
        write("COOP", e.getIsland(), e.getPlayer(), e.getTarget());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIslandCreate(IslandCreateEvent e) {
        write("CREATE", e.getIsland(), e.getPlayer(), null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIslandDisband(IslandDisbandEvent e) {
        write("DISBAND", e.getIsland(), e.getPlayer(), null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIslandInvite(IslandInviteEvent e) {
        write("INVITE", e.getIsland(), e.getPlayer(), e.getTarget());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIslandJoin(IslandJoinEvent e) {
        write("JOIN", e.getIsland(), e.getPlayer(), null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIslandKick(IslandKickEvent e) {
        write("KICK", e.getIsland(), e.getPlayer(), e.getTarget());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIslandQuit(IslandQuitEvent e) {
        write("QUIT", e.getIsland(), e.getPlayer(), null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIslandTransfer(IslandTransferEvent e) {
        write("TRANSFER", e.getIsland(), e.getOldOwner(), e.getNewOwner());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIslandUnban(IslandUnbanEvent e) {
        write("UNBAN", e.getIsland(), e.getPlayer(), e.getUnbannedPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIslandUncoopPlayer(IslandUncoopPlayerEvent e) {
        write("UNCOOP", e.getIsland(), e.getPlayer(), e.getTarget());
    }

    private synchronized void write(String action, Island island, @Nullable SuperiorPlayer superiorPlayer,
                                    @Nullable SuperiorPlayer targetPlayer) {
        LocalDateTime now = LocalDateTime.now();
        String line = now.toLocalTime().truncatedTo(ChronoUnit.SECONDS) + " " + action + " island=" + island.getUniqueId() +
                " player=" + format(superiorPlayer) + (targetPlayer == null ? "" : " target=" + format(targetPlayer));

        try {
            Files.createDirectories(this.folder.toPath());
            Files.write(new File(this.folder, now.toLocalDate() + ".log").toPath(), Collections.singletonList(line),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException error) {
            Log.error(error, "Couldn't write in the journal of islands: ", line);
        }
    }

    private String format(@Nullable SuperiorPlayer superiorPlayer) {
        if (superiorPlayer == null)
            return "CONSOLE";

        return superiorPlayer.getName() + "/" + this.profilesProvider.getProfileName(superiorPlayer.getUniqueId()) +
                "[profile=" + superiorPlayer.getUniqueId() + ",account=" + this.profilesProvider.getAccount(superiorPlayer.getUniqueId()) + "]";
    }

}
