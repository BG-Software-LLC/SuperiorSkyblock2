package com.bgsoftware.superiorskyblock.external.profiles;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.player.inventory.ClearAction;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.UUID;

/**
 * Accounts are Minecraft players. When profiles are enabled, a SuperiorPlayer is a profile of an account
 * and not the account itself, and only one profile of every account can be active.
 */
public interface ProfilesProvider {

    boolean isEnabled();

    /**
     * @return The profile the account is playing with on this server, or null if there is none.
     */
    @Nullable
    UUID getActiveProfile(UUID accountUUID);

    /**
     * @return The last profile the account played with, even when offline, or null if there is none.
     */
    @Nullable
    UUID getSelectedProfile(UUID accountUUID);

    @Nullable
    UUID getProfile(UUID accountUUID, String profileName);

    /**
     * @return The name of the profile, or null if the uuid is not of a profile.
     */
    @Nullable
    String getProfileName(UUID playerUUID);

    /**
     * @return The account of the profile, or the same uuid if it is not of a profile.
     */
    UUID getAccount(UUID playerUUID);

    boolean canShareIsland(UUID playerUUID, UUID otherPlayerUUID);

    boolean canInvite(UUID inviterUUID, UUID targetUUID);

    /**
     * Gives money to a profile that is not active, once it is.
     */
    void depositLater(UUID playerUUID, BigDecimal amount, boolean isBankEconomy);

    /**
     * Runs clear actions for a profile that is not active, once it is.
     */
    void clearLater(UUID playerUUID, Collection<ClearAction> clearActions);

    default boolean isActive(UUID playerUUID) {
        return playerUUID.equals(getActiveProfile(getAccount(playerUUID)));
    }

}
