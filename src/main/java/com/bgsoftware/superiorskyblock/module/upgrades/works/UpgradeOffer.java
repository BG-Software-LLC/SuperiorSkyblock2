package com.bgsoftware.superiorskyblock.module.upgrades.works;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.upgrades.Upgrade;
import com.bgsoftware.superiorskyblock.api.upgrades.UpgradeLevel;
import com.bgsoftware.superiorskyblock.api.upgrades.cost.UpgradeCost;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * What an island must pay for the next level of an upgrade, or for the next tier of its bank.
 */
public class UpgradeOffer {

    private final String id;
    private final String currentLevel;
    @Nullable
    private final String nextLevel;
    private final List<UpgradeCost> costs;
    private final LevelRequirements requirements;
    // Null for the bank.
    @Nullable
    private final Upgrade upgrade;
    @Nullable
    private final UpgradeLevel nextUpgradeLevel;

    UpgradeOffer(String id, String currentLevel, @Nullable String nextLevel, List<UpgradeCost> costs,
                 LevelRequirements requirements, @Nullable Upgrade upgrade, @Nullable UpgradeLevel nextUpgradeLevel) {
        this.id = id;
        this.currentLevel = currentLevel;
        this.nextLevel = nextLevel;
        this.costs = costs;
        this.requirements = requirements;
        this.upgrade = upgrade;
        this.nextUpgradeLevel = nextUpgradeLevel;
    }

    public String getId() {
        return this.id;
    }

    public String getCurrentLevel() {
        return this.currentLevel;
    }

    /**
     * Null when the island already has the last level.
     */
    @Nullable
    public String getNextLevel() {
        return this.nextLevel;
    }

    public List<UpgradeCost> getCosts() {
        return this.costs;
    }

    public LevelRequirements getRequirements() {
        return this.requirements;
    }

    @Nullable
    Upgrade getUpgrade() {
        return this.upgrade;
    }

    @Nullable
    UpgradeLevel getNextUpgradeLevel() {
        return this.nextUpgradeLevel;
    }

    /**
     * The permissions with the texts that players see instead of them.
     */
    public Map<String, String> getPermissions() {
        String permission = this.nextUpgradeLevel == null ? "" : this.nextUpgradeLevel.getPermission();
        if (permission == null || permission.isEmpty())
            return this.requirements.getPermissions();

        Map<String, String> permissions = new LinkedHashMap<>(this.requirements.getPermissions());
        permissions.putIfAbsent(permission, permission);
        return Collections.unmodifiableMap(permissions);
    }

    /**
     * The message of the first "required-checks" the player doesn't have, or an empty string.
     */
    public String getFailedCheck(SuperiorPlayer superiorPlayer) {
        String failedCheck = this.nextUpgradeLevel == null ? "" : this.nextUpgradeLevel.checkRequirements(superiorPlayer);
        return failedCheck == null ? "" : failedCheck;
    }

    /**
     * Two offers with the same key cost the same, so a player never confirms something else than what they saw.
     */
    public String getKey() {
        return this.id + "|" + this.nextLevel + "|" + this.requirements.getDuration() + "|" +
                this.costs.stream().map(cost -> cost.getId() + cost.getCost().toPlainString()).collect(Collectors.joining(",")) + "|" +
                this.requirements.getItems().stream().map(item -> item.getAmount() + "x" + item.getItem().hashCode())
                        .collect(Collectors.joining(","));
    }

}
