package com.bgsoftware.superiorskyblock.config.section;

import com.bgsoftware.superiorskyblock.api.config.SettingsManager;
import com.bgsoftware.superiorskyblock.config.SettingsContainerHolder;

public class ProfilesSection extends SettingsContainerHolder implements SettingsManager.Profiles {

    @Override
    public String getDisplayFormat() {
        return getContainer().profilesDisplayFormat;
    }

    @Override
    public boolean isDisplayInPlaceholders() {
        return getContainer().profilesDisplayInPlaceholders;
    }

    @Override
    public boolean isBanWholeAccount() {
        return getContainer().profilesBanWholeAccount;
    }

    @Override
    public boolean isEnterOwnIslands() {
        return getContainer().profilesEnterOwnIslands;
    }

    @Override
    public boolean isTeleportToIsland() {
        return getContainer().profilesTeleportToIsland;
    }

    @Override
    public boolean isDisbandOnDelete() {
        return getContainer().profilesDisbandOnDelete;
    }

    @Override
    public int getArchivesRetentionDays() {
        return getContainer().profilesArchivesRetentionDays;
    }

    @Override
    public int getJournalRetentionDays() {
        return getContainer().profilesJournalRetentionDays;
    }

    @Override
    public boolean isAutomaticPurge() {
        return getContainer().profilesAutomaticPurge;
    }

}
