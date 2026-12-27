package com.bgsoftware.superiorskyblock.player;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.handlers.PlayersManager;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.PlayerRole;
import com.bgsoftware.superiorskyblock.api.player.container.PlayersContainer;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.Manager;
import com.bgsoftware.superiorskyblock.core.SequentialListBuilder;
import com.bgsoftware.superiorskyblock.core.database.bridge.PlayersDatabaseBridge;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.logging.Debug;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.external.profiles.ProfilesProvider;
import com.google.common.base.Preconditions;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

public class PlayersManagerImpl extends Manager implements PlayersManager {

    private PlayersContainer playersContainer;

    public PlayersManagerImpl(SuperiorSkyblockPlugin plugin) {
        super(plugin);
    }

    @Override
    public void loadData() {
        // Data is loaded by the database bridge.
        if (this.playersContainer == null)
            throw new RuntimeException("PlayersManager was not initialized correctly. Contact Ome_R regarding this!");
    }

    @Override
    public SuperiorPlayer getSuperiorPlayer(String name) {
        Preconditions.checkNotNull(name, "name parameter cannot be null.");
        ProfilesProvider profilesProvider = plugin.getProviders().getProfilesProvider();
        return profilesProvider.isEnabled() ? getProfile(profilesProvider, name) : this.playersContainer.getSuperiorPlayer(name);
    }

    /**
     * @param name A name for the active profile (or the last one) of a player, Name:Profile, or the uuid of a profile.
     */
    @Nullable
    private SuperiorPlayer getProfile(ProfilesProvider profilesProvider, String name) {
        int separator = name.indexOf(':');
        String accountName = separator < 0 ? name : name.substring(0, separator);

        // Old names are only updated when the profiles are loaded, so online players come first.
        Player onlinePlayer = Bukkit.getPlayerExact(accountName);
        SuperiorPlayer namedPlayer = onlinePlayer == null ? this.playersContainer.getSuperiorPlayer(accountName) : null;

        if (onlinePlayer == null && namedPlayer == null) {
            try {
                return this.playersContainer.getSuperiorPlayer(UUID.fromString(name));
            } catch (IllegalArgumentException error) {
                return null;
            }
        }

        UUID accountUUID = onlinePlayer != null ? onlinePlayer.getUniqueId() : profilesProvider.getAccount(namedPlayer.getUniqueId());

        if (separator < 0)
            return getPlayerOfAccount(accountUUID);

        UUID profileUUID = profilesProvider.getProfile(accountUUID, name.substring(separator + 1));
        return profileUUID == null ? null : getSuperiorPlayer(profileUUID);
    }

    /**
     * Must be used instead of {@link #getSuperiorPlayer(UUID)} for uuids that come from Minecraft or from other plugins.
     *
     * @return The active profile of the account, the last one if they are offline, or null if they have none.
     */
    @Nullable
    public SuperiorPlayer getPlayerOfAccount(UUID accountUUID) {
        ProfilesProvider profilesProvider = plugin.getProviders().getProfilesProvider();
        UUID profileUUID = profilesProvider.getActiveProfile(accountUUID);
        if (profileUUID == null)
            profileUUID = profilesProvider.getSelectedProfile(accountUUID);

        if (profileUUID != null)
            return getSuperiorPlayer(profileUUID);

        // Players that didn't join since profiles were enabled.
        return profilesProvider.getProfileName(accountUUID) != null ? null : this.playersContainer.getSuperiorPlayer(accountUUID);
    }

    @Override
    public SuperiorPlayer getSuperiorPlayer(Player player) {
        Preconditions.checkNotNull(player, "player parameter cannot be null.");
        if (player.hasMetadata("NPC"))
            return SuperiorNPCPlayer.obtain(player);

        // Players without an active profile are blocked by the profiles plugin, and must not change anything here.
        UUID profileUUID = plugin.getProviders().getProfilesProvider().getActiveProfile(player.getUniqueId());
        return profileUUID == null ? SuperiorNPCPlayer.obtain(player) : getSuperiorPlayer(profileUUID);
    }

    @Override
    public SuperiorPlayer getSuperiorPlayer(UUID uuid) {
        return Objects.requireNonNull(getSuperiorPlayer(uuid, true));
    }

    @Nullable
    public SuperiorPlayer getSuperiorPlayer(UUID uuid, boolean createIfNotExists) {
        return this.getSuperiorPlayer(uuid, createIfNotExists, true);
    }

    @Nullable
    public SuperiorPlayer getSuperiorPlayer(UUID uuid, boolean createIfNotExists, boolean saveToDatabase) {
        Preconditions.checkNotNull(uuid, "uuid parameter cannot be null.");
        SuperiorPlayer superiorPlayer = this.playersContainer.getSuperiorPlayer(uuid);

        if (superiorPlayer == null) {
            // Other plugins only know the uuid of the account.
            ProfilesProvider profilesProvider = plugin.getProviders().getProfilesProvider();
            if (profilesProvider.isEnabled() && profilesProvider.getProfileName(uuid) == null) {
                superiorPlayer = getPlayerOfAccount(uuid);
                if (superiorPlayer != null)
                    return superiorPlayer;
            }
        }

        if (createIfNotExists && superiorPlayer == null) {
            superiorPlayer = plugin.getFactory().createPlayer(uuid);
            this.playersContainer.addPlayer(superiorPlayer);
            if (saveToDatabase)
                PlayersDatabaseBridge.insertPlayer(superiorPlayer);
        }

        return superiorPlayer;
    }

    @Override
    public List<SuperiorPlayer> getAllPlayers() {
        return this.playersContainer.getAllPlayers();
    }

    @Override
    @Deprecated
    public PlayerRole getPlayerRole(int index) {
        return plugin.getRoles().getPlayerRole(index);
    }

    @Override
    @Deprecated
    public PlayerRole getPlayerRoleFromId(int id) {
        return plugin.getRoles().getPlayerRoleFromId(id);
    }

    @Override
    @Deprecated
    public PlayerRole getPlayerRole(String name) {
        return plugin.getRoles().getPlayerRole(name);
    }

    @Override
    @Deprecated
    public PlayerRole getDefaultRole() {
        return plugin.getRoles().getDefaultRole();
    }

    @Override
    @Deprecated
    public PlayerRole getLastRole() {
        return plugin.getRoles().getLastRole();
    }

    @Override
    @Deprecated
    public PlayerRole getGuestRole() {
        return plugin.getRoles().getGuestRole();
    }

    @Override
    @Deprecated
    public PlayerRole getCoopRole() {
        return plugin.getRoles().getCoopRole();
    }

    @Override
    @Deprecated
    public List<PlayerRole> getRoles() {
        return plugin.getRoles().getRoles();
    }

    @Override
    public PlayersContainer getPlayersContainer() {
        return this.playersContainer;
    }

    @Override
    public void setPlayersContainer(PlayersContainer playersContainer) {
        Preconditions.checkNotNull(playersContainer, "playersContainer parameter cannot be null");
        this.playersContainer = playersContainer;
    }

    public SuperiorPlayer getSuperiorPlayer(CommandSender commandSender) {
        return getSuperiorPlayer((Player) commandSender);
    }

    public List<SuperiorPlayer> matchAllPlayers(Predicate<? super SuperiorPlayer> predicate) {
        return new SequentialListBuilder<SuperiorPlayer>()
                .filter(predicate)
                .build(this.playersContainer.getAllPlayers());
    }

    public void replacePlayers(SuperiorPlayer originPlayer, @Nullable SuperiorPlayer newPlayer) {
        Log.debug(Debug.REPLACE_PLAYER, originPlayer, newPlayer);

        // We first want to replace the player for his own island
        Island playerIsland = originPlayer.getIsland();
        if (playerIsland != null) {
            playerIsland.replacePlayers(originPlayer, newPlayer);
            if (playerIsland.getOwner() != newPlayer)
                Log.debugResult(Debug.REPLACE_PLAYER, "Owner was not replaced", "Curr owner: " + playerIsland.getOwner().getUniqueId());
        }

        for (Island island : plugin.getGrid().getIslands()) {
            if (island != playerIsland)
                island.replacePlayers(originPlayer, newPlayer);
        }

        if (newPlayer == null) {
            PlayersDatabaseBridge.deletePlayer(originPlayer);
        } else {
            newPlayer.merge(originPlayer);
            PluginEventsFactory.callPlayerReplaceEvent(originPlayer, newPlayer);
        }
    }

    // Updating last time status
    public void savePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            SuperiorPlayer superiorPlayer = getSuperiorPlayer(player);
            if (!(superiorPlayer instanceof SuperiorNPCPlayer))
                PlayersDatabaseBridge.saveLastTimeStatus(superiorPlayer);
        }

        List<SuperiorPlayer> modifiedPlayers = new SequentialListBuilder<SuperiorPlayer>()
                .filter(PlayersDatabaseBridge::isModified)
                .build(getAllPlayers());

        if (!modifiedPlayers.isEmpty())
            modifiedPlayers.forEach(PlayersDatabaseBridge::executeFutureSaves);
    }

}
