package com.bgsoftware.superiorskyblock.api.upgrades;

import com.bgsoftware.superiorskyblock.api.island.PlayerRole;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.upgrades.cost.UpgradeCost;
import com.bgsoftware.superiorskyblock.api.world.Dimension;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import org.bukkit.entity.EntityType;
import org.bukkit.potion.PotionEffectType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface UpgradeLevel {

    /**
     * Get the level of the current upgrade-level.
     */
    int getLevel();

    /**
     * Get the price required to upgrade to the next level.
     *
     * @deprecated See {@link #getCosts()}
     */
    @Deprecated
    UpgradeCost getCost();

    /**
     * Get all the prices required to upgrade to the next level.
     */
    List<UpgradeCost> getCosts();

    /**
     * Get all commands that will be executed when upgrading to the next level.
     */
    List<String> getCommands();

    /**
     * Get the permission required to upgrade to this level.
     */
    String getPermission();

    /**
     * Check all the custom requirements of the upgrade.
     *
     * @param superiorPlayer The player to check the requirements on.
     * @return The error message for the failed requirements.
     * If all the requirements were passed, an empty string will be returned.
     */
    String checkRequirements(SuperiorPlayer superiorPlayer);

    /**
     * Checks if this level has a custom crop growth multiplier.
     */
    boolean hasCropGrowth();

    /**
     * Get the crop growth multiplier of this level.
     */
    double getCropGrowth();

    /**
     * Checks if this level has a custom spawner rates multiplier.
     */
    boolean hasSpawnerRates();

    /**
     * Get the spawner rates multiplier of this level.
     */
    double getSpawnerRates();

    /**
     * Checks if this level has a custom mob drops multiplier.
     */
    boolean hasMobDrops();

    /**
     * Get the mob drops multiplier of this level.
     */
    double getMobDrops();

    /**
     * Checks if this level has a custom experience drops multiplier.
     */
    boolean hasExperienceDrops();

    /**
     * Get the experience drops multiplier of this level.
     */
    double getExperienceDrops();

    /**
     * Get the limit of a block for this level.
     *
     * @param key The block to check.
     */
    int getBlockLimit(Key key);

    /**
     * Get the exact limit of a block for this level.
     *
     * @param key The block to check.
     */
    int getExactBlockLimit(Key key);

    /**
     * Get all the block limits for this level.
     */
    Map<Key, Integer> getBlockLimits();

    /**
     * Get the limit of a block category for this level.
     *
     * @param blockCategory The block category to check.
     */
    int getBlockCategoryLimit(KeyCategory blockCategory);

    /**
     * Get all the block category limits for this level.
     */
    Map<KeyCategory, Integer> getBlockCategoryLimits();

    /**
     * Get the limit of an entity category for this level.
     *
     * @param entityCategory The entity category to check.
     */
    int getEntityCategoryLimit(KeyCategory entityCategory);

    /**
     * Get all the entity category limits for this level.
     */
    Map<KeyCategory, Integer> getEntityCategoryLimits();

    /**
     * Get the limit of an entity for this level.
     *
     * @param entityType The entity's type to check.
     */
    int getEntityLimit(EntityType entityType);

    /**
     * Get the limit of an entity for this level.
     *
     * @param key The key of the entity to check.
     */
    int getEntityLimit(Key key);

    /**
     * Get all the entity limits for this level.
     */
    Map<Key, Integer> getEntityLimitsAsKeys();

    /**
     * Checks if this level has a custom team limit.
     */
    boolean hasTeamLimit();

    /**
     * Get the team limit of this level.
     */
    int getTeamLimit();

    /**
     * Checks if this level has a custom warps limit.
     */
    boolean hasWarpsLimit();

    /**
     * Get the warps limit of this level.
     */
    int getWarpsLimit();

    /**
     * Checks if this level has a custom coop limit.
     */
    boolean hasCoopLimit();

    /**
     * Get the coop players limit of this level.
     */
    int getCoopLimit();

    /**
     * Checks if this level has a custom border size.
     */
    boolean hasBorderSize();

    /**
     * Get the border size of this level.
     */
    int getBorderSize();

    /**
     * Get the generator rate of a block for this level in a specific world.
     *
     * @param key       The block to check.
     * @param dimension The world dimension.
     */
    int getGeneratorAmount(Key key, Dimension dimension);

    /**
     * Get all the generator rates for this level in a specific world.
     *
     * @param dimension The world dimension
     */
    Map<String, Integer> getGeneratorAmounts(Dimension dimension);

    /**
     * Get the potion effect for this level.
     *
     * @param potionEffectType The potion effect to check.
     */
    int getPotionEffect(PotionEffectType potionEffectType);

    /**
     * Get all the potion effects for this level.
     */
    Map<PotionEffectType, Integer> getPotionEffects();

    /**
     * Checks if this level has a custom bank limit.
     */
    boolean hasBankLimit();

    /**
     * Get the bank limit of this level.
     */
    BigDecimal getBankLimit();

    /**
     * Get a limit of a role for this level.
     *
     * @param playerRole The role to check.
     */
    int getRoleLimit(PlayerRole playerRole);

    /**
     * Get the role limits of this level.
     */
    Map<PlayerRole, Integer> getRoleLimits();

}
