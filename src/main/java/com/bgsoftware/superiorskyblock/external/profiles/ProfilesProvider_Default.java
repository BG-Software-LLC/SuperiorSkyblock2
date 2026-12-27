package com.bgsoftware.superiorskyblock.external.profiles;

import com.bgsoftware.superiorskyblock.api.player.inventory.ClearAction;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.UUID;

/**
 * Every account is its own and only player.
 */
public class ProfilesProvider_Default implements ProfilesProvider {

    @Override
    public boolean isEnabled() {
        return false;
    }

    @Override
    public UUID getActiveProfile(UUID accountUUID) {
        return accountUUID;
    }

    @Override
    public UUID getSelectedProfile(UUID accountUUID) {
        return accountUUID;
    }

    @Override
    public UUID getProfile(UUID accountUUID, String profileName) {
        return null;
    }

    @Override
    public String getProfileName(UUID playerUUID) {
        return null;
    }

    @Override
    public UUID getAccount(UUID playerUUID) {
        return playerUUID;
    }

    @Override
    public boolean canShareIsland(UUID playerUUID, UUID otherPlayerUUID) {
        return true;
    }

    @Override
    public boolean canInvite(UUID inviterUUID, UUID targetUUID) {
        return true;
    }

    @Override
    public void depositLater(UUID playerUUID, BigDecimal amount, boolean isBankEconomy) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void clearLater(UUID playerUUID, Collection<ClearAction> clearActions) {
        throw new UnsupportedOperationException();
    }

}
