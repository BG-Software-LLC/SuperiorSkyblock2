package com.bgsoftware.superiorskyblock.external.profiles;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.enums.MemberRemoveReason;
import com.bgsoftware.superiorskyblock.api.hooks.EconomyProvider;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.player.inventory.ClearAction;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import com.bgsoftware.superiorskyblock.island.IslandUtils;
import com.bgsoftware.superiorskyblock.island.SIsland;
import com.bgsoftware.superiorskyblock.platform.event.GameEvent;
import com.bgsoftware.superiorskyblock.platform.event.GameEventPriority;
import com.bgsoftware.superiorskyblock.platform.event.GameEventType;
import com.bgsoftware.superiorskyblock.platform.event.args.GameEventArgs;
import com.bgsoftware.superiorskyblock.player.PlayerNames;
import com.bgsoftware.superiorskyblock.player.inventory.ClearActions;
import com.bgsoftware.superiorskyblock.player.permissions.PlayerPermissionsStore;
import fr.novadev.novaprofil.api.Profile;
import fr.novadev.novaprofil.api.ProfileAPI;
import fr.novadev.novaprofil.api.ProfileEvent;
import fr.novadev.novaprofil.api.ProfileModeEvent;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ProfilesProvider_NovaProfil implements ProfilesProvider, Listener {

    private final SuperiorSkyblockPlugin plugin;
    // Null when NovaProfil can't reach its database. It then refuses all the players.
    @Nullable
    private final ProfileAPI api;
    private final PendingActions pendingActions;
    private final IslandArchives archives;
    // Accounts between the SELECT and the LOAD events.
    private final Set<UUID> switchingAccounts = new HashSet<>();

    public ProfilesProvider_NovaProfil(SuperiorSkyblockPlugin plugin) {
        this.plugin = plugin;
        this.api = Bukkit.getServicesManager().load(ProfileAPI.class);
        this.pendingActions = new PendingActions(plugin.getDataFolder());
        this.archives = new IslandArchives(plugin, this);

        // Listeners are unregistered when the plugin is reloaded, therefore they must be registered every time.
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getPluginManager().registerEvents(new IslandJournal(this.archives, this), plugin);
        plugin.getCommands().registerAdminCommand(new CmdAdminProfile(this, this.archives));

        // Profiles may have been deleted while this server was offline. The islands are loaded after the hooks.
        BukkitExecutor.sync(() -> {
            handleDeletedProfiles();
            if (plugin.getSettings().getProfiles().isAutomaticPurge())
                BukkitExecutor.async(() -> this.archives.purge(true));
        }, 40L);

        if (this.api == null)
            Log.error("NovaProfil did not register its API, players won't be able to use their islands. Check its errors.");
        else
            Log.info("Using NovaProfil as a profiles provider.");
    }

    /* PROVIDER */

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public UUID getActiveProfile(UUID accountUUID) {
        return getId(this.api == null ? null : this.api.getActiveProfile(accountUUID));
    }

    @Override
    public UUID getSelectedProfile(UUID accountUUID) {
        return getId(this.api == null ? null : this.api.getSelectedProfile(accountUUID));
    }

    @Override
    public UUID getProfile(UUID accountUUID, String profileName) {
        if (this.api != null) {
            for (Profile profile : this.api.getProfiles(accountUUID)) {
                if (profile.getName().equalsIgnoreCase(profileName))
                    return profile.getId();
            }
        }

        return null;
    }

    @Override
    public String getProfileName(UUID playerUUID) {
        Profile profile = getProfile(playerUUID);
        return profile == null ? null : profile.getName();
    }

    @Override
    public UUID getAccount(UUID playerUUID) {
        Profile profile = getProfile(playerUUID);
        return profile == null ? playerUUID : profile.getAccount();
    }

    @Override
    public boolean canShareIsland(UUID playerUUID, UUID otherPlayerUUID) {
        return this.api == null || this.api.canShareIsland(playerUUID, otherPlayerUUID);
    }

    @Override
    public boolean canInvite(UUID inviterUUID, UUID targetUUID) {
        return this.api == null || this.api.canInvite(inviterUUID, targetUUID);
    }

    @Override
    public void depositLater(UUID playerUUID, BigDecimal amount, boolean isBankEconomy) {
        if (!isDeleted(playerUUID))
            this.pendingActions.addMoney(playerUUID, amount, isBankEconomy);
    }

    @Override
    public void clearLater(UUID playerUUID, Collection<ClearAction> clearActions) {
        if (!clearActions.isEmpty() && !isDeleted(playerUUID))
            this.pendingActions.addClearActions(playerUUID, clearActions);
    }

    @Nullable
    Profile getProfile(@Nullable UUID playerUUID) {
        return this.api == null || playerUUID == null ? null : this.api.getProfile(playerUUID);
    }

    @Nullable
    private static UUID getId(@Nullable Profile profile) {
        return profile == null ? null : profile.getId();
    }

    private boolean isDeleted(UUID playerUUID) {
        Profile profile = getProfile(playerUUID);
        return profile != null && !profile.isUsable();
    }

    /* PROFILES */

    @EventHandler(priority = EventPriority.MONITOR)
    public void onProfile(ProfileEvent e) {
        Profile profile = e.getProfile();

        switch (e.getType()) {
            case SELECT:
                this.switchingAccounts.add(profile.getAccount());
                if (getIslandToTeleport(profile) != null)
                    e.setDestinationHandled(true);
                break;
            case LOAD:
                handleLoad(profile, this.switchingAccounts.remove(profile.getAccount()));
                break;
            case UNLOAD:
                handleUnload(profile);
                break;
            case DELETE:
                handleDelete(profile);
                break;
            default:
                break;
        }
    }

    // Otherwise a mode could be left while its island is shared with players that can't share it with the new mode.
    @EventHandler(ignoreCancelled = true)
    public void onProfileMode(ProfileModeEvent e) {
        SuperiorPlayer superiorPlayer = this.plugin.getPlayers().getPlayersContainer().getSuperiorPlayer(e.getProfile().getId());
        if (superiorPlayer == null)
            return;

        List<SuperiorPlayer> islandPlayers = new ArrayList<>();
        Island island = superiorPlayer.getIsland();
        if (island != null) {
            islandPlayers.addAll(island.getIslandMembers(true));
            islandPlayers.addAll(island.getCoopPlayers());
        }
        for (Island coopIsland : superiorPlayer.getCoopIslands())
            islandPlayers.addAll(coopIsland.getIslandMembers(true));

        for (SuperiorPlayer islandPlayer : islandPlayers) {
            if (!islandPlayer.equals(superiorPlayer) &&
                    !this.api.canShareIslandAs(superiorPlayer.getUniqueId(), e.getNewMode(), islandPlayer.getUniqueId())) {
                e.setCancelled(true);
                return;
            }
        }
    }

    @Nullable
    private Island getIslandToTeleport(Profile profile) {
        return !this.plugin.getSettings().getProfiles().isTeleportToIsland() ? null :
                this.plugin.getPlayers().getSuperiorPlayer(profile.getId()).getIsland();
    }

    private void handleLoad(Profile profile, boolean isProfileSwitch) {
        Player player = Bukkit.getPlayer(profile.getAccount());
        if (player == null)
            return;

        // The name is updated for the other profiles as well, so they can be found by it.
        for (Profile accountProfile : this.api.getProfiles(profile.getAccount())) {
            SuperiorPlayer accountPlayer = this.plugin.getPlayers().getPlayersContainer().getSuperiorPlayer(accountProfile.getId());
            if (accountPlayer != null && accountPlayer != getActivePlayer(profile))
                accountPlayer.setName(player.getName());
        }

        // Permissions may have changed while another profile was active.
        PlayerPermissionsStore permissionsStore = PlayerPermissionsStore.getPermissionsStore(profile.getId());
        if (permissionsStore != null)
            permissionsStore.markDirty();

        GameEventArgs.PlayerJoinEvent playerJoinEvent = new GameEventArgs.PlayerJoinEvent();
        playerJoinEvent.player = player;
        playerJoinEvent.isProfileSwitch = isProfileSwitch;
        callGameEvent(GameEventType.PLAYER_JOIN_EVENT.createEvent(playerJoinEvent));

        SuperiorPlayer superiorPlayer = getActivePlayer(profile);

        Island island = isProfileSwitch ? getIslandToTeleport(profile) : null;
        if (island != null) {
            superiorPlayer.teleport(island, succeed -> {
                if (!succeed)
                    superiorPlayer.teleport(this.plugin.getGrid().getSpawnIsland());
            });
        }

        ClearActions.runClearActions(superiorPlayer, this.pendingActions.takeClearActions(profile.getId()), null);
        giveMoney(superiorPlayer, false);
        giveMoney(superiorPlayer, true);
    }

    private SuperiorPlayer getActivePlayer(Profile profile) {
        return this.plugin.getPlayers().getSuperiorPlayer(profile.getId());
    }

    private void giveMoney(SuperiorPlayer superiorPlayer, boolean isBankEconomy) {
        BigDecimal amount = this.pendingActions.takeMoney(superiorPlayer.getUniqueId(), isBankEconomy);
        if (amount.signum() <= 0)
            return;

        String errorMessage;
        try {
            EconomyProvider.EconomyResult result = isBankEconomy ? this.plugin.getProviders().depositMoneyForBanks(superiorPlayer, amount) :
                    this.plugin.getProviders().depositMoney(superiorPlayer, amount);
            errorMessage = result.hasFailed() ? result.getErrorMessage() : null;
        } catch (Throwable error) {
            errorMessage = error.toString();
        }

        if (errorMessage != null) {
            Log.warn("Couldn't give ", amount, " to ", superiorPlayer.getName(), ", trying again the next time: ", errorMessage);
            this.pendingActions.addMoney(superiorPlayer.getUniqueId(), amount, isBankEconomy);
        }
    }

    private void handleUnload(Profile profile) {
        Player player = Bukkit.getPlayer(profile.getAccount());
        if (player == null)
            return;

        SuperiorPlayer superiorPlayer = getActivePlayer(profile);

        // The next profile must not keep the island fly of this one.
        if (superiorPlayer.hasIslandFlyEnabled() && player.getAllowFlight() &&
                (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE)) {
            player.setAllowFlight(false);
            player.setFlying(false);
        }

        GameEventArgs.PlayerQuitEvent playerQuitEvent = new GameEventArgs.PlayerQuitEvent();
        playerQuitEvent.player = player;
        callGameEvent(GameEventType.PLAYER_QUIT_EVENT.createEvent(playerQuitEvent));
    }

    private void callGameEvent(GameEvent<?> gameEvent) {
        for (GameEventPriority priority : GameEventPriority.values())
            this.plugin.getGameEventsDispatcher().onGameEvent(gameEvent, priority);
    }

    /* DELETED PROFILES */

    private void handleDeletedProfiles() {
        for (Island island : this.plugin.getGrid().getIslands()) {
            for (SuperiorPlayer islandMember : island.getIslandMembers(true)) {
                Profile profile = getProfile(islandMember.getUniqueId());
                if (profile != null && !profile.isUsable())
                    handleDelete(profile);
            }
        }
    }

    private void handleDelete(Profile profile) {
        this.pendingActions.remove(profile.getId());

        SuperiorPlayer superiorPlayer = this.plugin.getPlayers().getPlayersContainer().getSuperiorPlayer(profile.getId());
        if (superiorPlayer == null)
            return;

        for (Island invitedIsland : superiorPlayer.getInvites())
            invitedIsland.revokeInvite(superiorPlayer);

        Island island = superiorPlayer.getIsland();
        if (island == null)
            return;

        if (!island.getOwner().equals(superiorPlayer)) {
            PluginEventsFactory.callIslandQuitEvent(island, superiorPlayer);
            island.removeMember(superiorPlayer, MemberRemoveReason.LEAVE);
            IslandUtils.sendMessage(island, Message.LEAVE_ANNOUNCEMENT, Collections.emptyList(), PlayerNames.display(superiorPlayer));
            return;
        }

        if (!this.plugin.getSettings().getProfiles().isDisbandOnDelete())
            return;

        try {
            this.archives.archive(island);
        } catch (IOException error) {
            Log.error(error, "Couldn't archive the island ", island.getUniqueId(), ", it will be disbanded the next time the server starts:");
            return;
        }

        // The profile is already deleted, therefore the event can't be cancelled.
        PluginEventsFactory.callIslandDisbandEvent(island, superiorPlayer);
        IslandUtils.sendMessage(island, Message.DISBAND_ANNOUNCEMENT, Collections.emptyList(), PlayerNames.display(superiorPlayer));

        // This player has no active profile anymore, so the island can't teleport them by itself.
        Player player = Bukkit.getPlayer(profile.getAccount());
        if (player != null && island.equals(this.plugin.getGrid().getIslandAt(player.getLocation())))
            player.teleport(this.plugin.getGrid().getSpawnIsland().getCenter(this.plugin.getSettings().getWorlds().getDefaultWorldDimension()));

        if (island instanceof SIsland)
            ((SIsland) island).disbandIsland(false);
        else
            island.disbandIsland();
    }

}
