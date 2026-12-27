package com.bgsoftware.superiorskyblock.config;

import com.bgsoftware.common.config.CommentedConfiguration;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.config.SettingsManager;
import com.bgsoftware.superiorskyblock.api.enums.TopIslandMembersSorting;
import com.bgsoftware.superiorskyblock.api.island.SortingType;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.key.KeyMap;
import com.bgsoftware.superiorskyblock.api.key.KeySet;
import com.bgsoftware.superiorskyblock.api.objects.Pair;
import com.bgsoftware.superiorskyblock.api.player.inventory.ClearAction;
import com.bgsoftware.superiorskyblock.api.player.respawn.RespawnAction;
import com.bgsoftware.superiorskyblock.api.world.Dimension;
import com.bgsoftware.superiorskyblock.config.section.BlockCategoriesSection;
import com.bgsoftware.superiorskyblock.config.section.EntityCategoriesSection;
import com.bgsoftware.superiorskyblock.config.section.WorldsSection;
import com.bgsoftware.superiorskyblock.core.EnumHelper;
import com.bgsoftware.superiorskyblock.core.collections.ArrayMap;
import com.bgsoftware.superiorskyblock.core.collections.CollectionsFactory;
import com.bgsoftware.superiorskyblock.core.collections.EnumerateMap;
import com.bgsoftware.superiorskyblock.core.collections.view.Int2IntMapView;
import com.bgsoftware.superiorskyblock.core.errors.ManagerLoadException;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.formatting.impl.DateFormatter;
import com.bgsoftware.superiorskyblock.core.formatting.impl.NumberFormatter;
import com.bgsoftware.superiorskyblock.core.io.Resources;
import com.bgsoftware.superiorskyblock.core.key.KeyIndicator;
import com.bgsoftware.superiorskyblock.core.key.Keys;
import com.bgsoftware.superiorskyblock.core.key.category.KeyCategoryId;
import com.bgsoftware.superiorskyblock.core.key.map.KeyMaps;
import com.bgsoftware.superiorskyblock.core.key.set.KeySets;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.menu.TemplateItem;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserUtils;
import com.bgsoftware.superiorskyblock.core.serialization.Serializers;
import com.bgsoftware.superiorskyblock.core.values.BlockValuesManagerImpl;
import com.bgsoftware.superiorskyblock.island.upgrade.IslandUpgradeConstants;
import com.bgsoftware.superiorskyblock.tag.CompoundTag;
import com.bgsoftware.superiorskyblock.tag.ListTag;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class SettingsContainer {

    public final String databaseType;
    public final boolean databaseBackup;
    public final String databaseMySQLAddress;
    public final int databaseMySQLPort;
    public final String databaseMySQLDBName;
    public final String databaseMySQLUsername;
    public final String databaseMySQLPassword;
    public final String databaseMySQLPrefix;
    public final boolean databaseMySQLSSL;
    public final boolean databaseMySQLPublicKeyRetrieval;
    public final long databaseMySQLWaitTimeout;
    public final long databaseMySQLMaxLifetime;
    public final int maxIslandSize;
    public final String islandCommand;
    public final int defaultIslandSize;
    public final KeyMap<Integer> defaultBlockLimits;
    public final Map<KeyCategory, Integer> defaultBlockCategoryLimits;
    public final EnumerateMap<KeyCategoryId, Integer> defaultBlockCategoryLimitsById;
    public final KeyMap<Integer> defaultEntityLimits;
    public final Map<KeyCategory, Integer> defaultEntityCategoryLimits;
    public final EnumerateMap<KeyCategoryId, Integer> defaultEntityCategoryLimitsById;
    public final EnumerateMap<Dimension, Map<Key, Integer>> defaultGenerator;
    public final int defaultWarpsLimit;
    public final int defaultTeamLimit;
    public final int defaultCoopLimit;
    public final int defaultCropGrowth;
    public final double defaultSpawnerRates;
    public final double defaultMobDrops;
    public final BigDecimal defaultBankLimit;
    public final Int2IntMapView defaultRoleLimits;
    public final Map<PotionEffectType, Integer> defaultIslandEffects;
    public final int islandsHeight;
    public final int seaLevelHeight;
    public final boolean worldBordersEnabled;
    public final boolean stackedBlocksEnabled;
    public final KeySet whitelistedStackedBlocks;
    public final List<String> stackedBlocksDisabledWorlds;
    public final String stackedBlocksName;
    public final KeyMap<Integer> stackedBlocksLimits;
    public final boolean stackedBlocksAutoPickup;
    public final boolean stackedBlocksMenuEnabled;
    public final String stackedBlocksMenuTitle;
    public final String blockLevelFormula;
    public final boolean roundedIslandLevel;
    public final RoundingMode islandLevelRoundingMode;
    public final boolean autoBlocksTracking;
    public final SortingType islandTopOrder;
    public final SortingType globalWarpsOrder;
    public boolean coopMembers;
    public boolean editPlayerPermissions;
    public final ConfigurationSection islandRolesSection;
    public final long calcInterval;
    public final String signWarpLine;
    public final List<String> signWarp;
    public final boolean visitorsSignRequiredForVisit;
    public final String visitorsSignLine;
    public final String visitorsSignActive;
    public final String visitorsSignInactive;
    public final String visitorsSignDescriptionLineFormat;
    public final Dimension defaultWorldDimension;
    public final String defaultWorldName;
    public final String islandWorldName;
    public final EnumerateMap<Dimension, SettingsManager.Worlds.DimensionConfig> dimensionConfigs = new EnumerateMap<>(Dimension.values());
    public final String worldsDifficulty;
    public final String spawnLocation;
    public final boolean spawnProtection;
    public final List<String> spawnSettings;
    public final List<String> spawnPermissions;
    public final boolean spawnWorldBorder;
    public final int spawnSize;
    public final boolean spawnDamage;
    public final Set<String> worldPermissions;
    public final boolean voidTeleportMembers;
    public final boolean voidTeleportVisitors;
    public final String profilesDisplayFormat;
    public final boolean profilesDisplayInPlaceholders;
    public final boolean profilesBanWholeAccount;
    public final boolean profilesEnterOwnIslands;
    public final boolean profilesTeleportToIsland;
    public final boolean profilesDisbandOnDelete;
    public final int profilesArchivesRetentionDays;
    public final int profilesJournalRetentionDays;
    public final boolean profilesAutomaticPurge;
    public final KeySet safeBlocks;
    public final boolean visitorsDamage;
    public final boolean coopDamage;
    public final boolean islandTopIncludeLeader;
    public final Map<String, String> defaultPlaceholders;
    public final boolean banConfirm;
    public final boolean disbandConfirm;
    public final boolean kickConfirm;
    public final boolean leaveConfirm;
    public final boolean transferConfirm;
    public final boolean islandNamesRequiredForCreation;
    public final int islandNamesMaxLength;
    public final int islandNamesMinLength;
    public final List<String> filteredIslandNames;
    public final boolean islandNamesColorSupport;
    public final boolean islandNamesIslandTop;
    public final boolean islandNamesPreventPlayerNames;
    public final boolean islandNamesAnnounceChangeToAll;
    public final boolean teleportOnCreate;
    public final boolean teleportOnJoin;
    public final boolean teleportOnKick;
    public final boolean teleportOnLeave;
    public final List<ClearAction> clearActionsOnDisband;
    public final List<ClearAction> clearActionsOnJoin;
    public final List<ClearAction> clearActionsOnKick;
    public final List<ClearAction> clearActionsOnLeave;
    public final boolean rateOwnIsland;
    public final boolean changeIslandRating;
    public final List<String> defaultSettings;
    public final boolean disableRedstoneOffline;
    public final boolean disableRedstoneAFK;
    public final boolean disableSpawningAFK;
    public final Map<String, Pair<Integer, String>> commandsCooldown;
    public final long upgradeCooldown;
    public final String numberFormat;
    public final String dateFormat;
    public final boolean skipOneItemMenus;
    public final boolean teleportOnPVPEnable;
    public final boolean immuneToPVPWhenTeleport;
    public final List<String> blockedVisitorsCommands;
    public final boolean defaultContainersEnabled;
    public final Map<InventoryType, ListTag> defaultContainersContents;
    public final List<String> defaultSignLines;
    public final Map<String, List<String>> eventCommands;
    public final long warpsWarmup;
    public final long homeWarmup;
    public final long visitWarmup;
    public final boolean liquidUpdate;
    public final boolean lightsUpdate;
    public final List<String> pvpWorlds;
    public final boolean stopLeaving;
    public final boolean valuesMenu;
    public final boolean onlyBackButton;
    public final boolean buildOutsideIsland;
    public final int defaultDisbandCount;
    public final String defaultLanguage;
    public final boolean defaultWorldBorder;
    public final boolean defaultBlocksStacker;
    public final boolean defaultToggledPanel;
    public final boolean defaultIslandFly;
    public final String defaultBorderColor;
    public final boolean obsidianToLava;
    public final String spawnersProvider;
    public final String stackedBlocksProvider;
    public final String pricesProvider;
    public final String vanishProvider;
    public final BlockValuesManagerImpl.SyncWorthStatus syncWorth;
    public final boolean negativeWorth;
    public final boolean negativeLevel;
    public final List<String> disabledEvents;
    public final List<String> disabledCommands;
    public final List<String> dangerousCommands;
    public final List<String> disabledHooks;
    public final boolean schematicNameArgument;
    public final String islandChestTitle;
    public final int islandChestsDefaultPage;
    public final int islandChestsDefaultSize;
    public final Map<String, List<String>> commandAliases;
    public final GameMode islandPreviewsGameMode;
    public final int islandPreviewsMaxDistance;
    public final List<String> islandPreviewsBlockedCommands;
    public final Map<String, Location> islandPreviewsLocations;
    public final boolean tabCompleteHideVanished;
    public final Map<String, Long> messageDelays;
    public final boolean warpCategories;
    public final boolean physicsListener;
    public final double chargeOnWarp;
    public final boolean publicWarps;
    public final boolean lockedIslands;
    public final long recalcTaskTimeout;
    public final boolean autoLanguageDetection;
    public final boolean autoUncoopWhenAlone;
    public final TopIslandMembersSorting islandTopMembersSorting;
    public final int bossBarLimit;
    public final boolean deleteUnsafeWarps;
    public final List<RespawnAction> playerRespawnActions;
    public final BigInteger blockCountsSaveThreshold;
    public final boolean countEntitiesAsBlocks;
    public final boolean chatSigningSupport;
    public final int commandsPerPage;
    public final boolean helpOnNoPermission;
    public final boolean helpOnInvalidCommand;
    public final boolean cacheSchematics;
    public final BlockCategoriesSection blockCategories;
    public final EntityCategoriesSection entityCategories;

    public SettingsContainer(SuperiorSkyblockPlugin plugin, YamlConfiguration config) throws ManagerLoadException {
        databaseType = config.getString("database.type").toUpperCase(Locale.ENGLISH);
        databaseBackup = config.getBoolean("database.backup");
        databaseMySQLAddress = config.getString("database.address");
        databaseMySQLPort = config.getInt("database.port");
        databaseMySQLDBName = config.getString("database.db-name");
        databaseMySQLUsername = config.getString("database.user-name");
        databaseMySQLPassword = config.getString("database.password");
        databaseMySQLPrefix = config.getString("database.prefix");
        databaseMySQLSSL = config.getBoolean("database.useSSL");
        databaseMySQLPublicKeyRetrieval = config.getBoolean("database.allowPublicKeyRetrieval");
        databaseMySQLWaitTimeout = config.getLong("database.waitTimeout");
        databaseMySQLMaxLifetime = config.getLong("database.maxLifetime");

        calcInterval = config.getLong("calc-interval", 6000);
        islandCommand = config.getString("island-command", "island,is,islands");
        maxIslandSize = config.getInt("max-island-size", 200);
        defaultIslandSize = Math.max(config.getInt("default-values.island-size", 20), 1);
        KeyMap<Integer> defaultBlockLimits = KeyMaps.createArrayMap(KeyIndicator.MATERIAL);
        if (config.isConfigurationSection("default-values.block-limits")) {
            for (String blockName : config.getConfigurationSection("default-values.block-limits").getKeys(false)) {
                int limit = config.getInt("default-values.block-limits." + blockName);
                if (limit >= 0) {
                    Key materialKey = Keys.ofMaterialAndData(blockName);
                    defaultBlockLimits.put(materialKey, limit);
                    plugin.getBlockValues().addCustomBlockKey(materialKey);
                }
            }
        }
        this.defaultBlockLimits = KeyMaps.unmodifiableKeyMap(defaultBlockLimits);
        KeyMap<Integer> defaultEntityLimits = KeyMaps.createArrayMap(KeyIndicator.ENTITY_TYPE);
        if (config.isConfigurationSection("default-values.entity-limits")) {
            for (String entityName : config.getConfigurationSection("default-values.entity-limits").getKeys(false)) {
                int limit = config.getInt("default-values.entity-limits." + entityName);
                if (limit >= 0) {
                    defaultEntityLimits.put(Keys.ofEntityType(entityName), limit);
                }
            }
        }
        this.defaultEntityLimits = KeyMaps.unmodifiableKeyMap(defaultEntityLimits);
        Map<PotionEffectType, Integer> defaultIslandEffects = new ArrayMap<>();
        if (config.isConfigurationSection("default-values.island-effects")) {
            for (String effectName : config.getConfigurationSection("default-values.island-effects").getKeys(false)) {
                int level = config.getInt("default-values.island-effects." + effectName);
                if (level >= 0) {
                    PotionEffectType potionEffectType = PotionEffectType.getByName(effectName);
                    if (potionEffectType == null) {
                        Log.errorFromFile("config.yml", "Invalid potion effect " + effectName + ", skipping...");
                    } else {
                        defaultIslandEffects.put(potionEffectType, level - 1);
                    }
                }
            }
        }
        this.defaultIslandEffects = Collections.unmodifiableMap(defaultIslandEffects);
        defaultTeamLimit = Math.max(config.getInt("default-values.team-limit", 4), IslandUpgradeConstants.NO_LIMIT_VALUE);
        defaultWarpsLimit = Math.max(config.getInt("default-values.warps-limit", 3), IslandUpgradeConstants.NO_LIMIT_VALUE);
        defaultCoopLimit = Math.max(config.getInt("default-values.coop-limit", 8), IslandUpgradeConstants.NO_LIMIT_VALUE);
        defaultCropGrowth = Math.max(config.getInt("default-values.crop-growth", 1), IslandUpgradeConstants.NO_LIMIT_VALUE);
        defaultSpawnerRates = Math.max(config.getDouble("default-values.spawner-rates", 1D), IslandUpgradeConstants.NO_LIMIT_VALUE);
        defaultMobDrops = Math.max(config.getDouble("default-values.mob-drops", 1D), IslandUpgradeConstants.NO_LIMIT_VALUE);
        defaultBankLimit = new BigDecimal(config.getString("default-values.bank-limit", "-1")).max(IslandUpgradeConstants.NO_BANK_LIMIT_VALUE);
        defaultRoleLimits = CollectionsFactory.createInt2IntHashMap();
        if (config.isConfigurationSection("default-values.role-limits")) {
            for (String roleId : config.getConfigurationSection("default-values.role-limits").getKeys(false)) {
                int limit = config.getInt("default-values.role-limits." + roleId);
                if (limit >= 0) {
                    try {
                        defaultRoleLimits.put(Integer.parseInt(roleId), limit);
                    } catch (NumberFormatException error) {
                        Log.warnFromFile("config.yml", "Invalid role id for limit: " + roleId + ", skipping...");
                    }
                }
            }
        }
        islandsHeight = config.getInt("islands-height", 100);
        worldBordersEnabled = config.getBoolean("world-borders", true);
        stackedBlocksEnabled = config.getBoolean("stacked-blocks.enabled", true);
        stackedBlocksDisabledWorlds = Collections.unmodifiableList(config.getStringList("stacked-blocks.disabled-worlds"));
        whitelistedStackedBlocks = KeySets.createHashSet(KeyIndicator.MATERIAL, config.getStringList("stacked-blocks.whitelisted"));
        stackedBlocksName = Formatters.COLOR_FORMATTER.format(config.getString("stacked-blocks.custom-name"));
        KeyMap<Integer> stackedBlocksLimits = KeyMaps.createArrayMap(KeyIndicator.MATERIAL);
        if (config.isConfigurationSection("stacked-blocks.limits")) {
            for (String materialName : config.getConfigurationSection("stacked-blocks.limits").getKeys(false)) {
                int limit = config.getInt("stacked-blocks.limits." + materialName);
                stackedBlocksLimits.put(Keys.ofMaterialAndData(materialName), limit);
            }
        }
        this.stackedBlocksLimits = KeyMaps.unmodifiableKeyMap(stackedBlocksLimits);
        stackedBlocksAutoPickup = config.getBoolean("stacked-blocks.auto-collect", false);
        stackedBlocksMenuEnabled = config.getBoolean("stacked-blocks.deposit-menu.enabled", true);
        stackedBlocksMenuTitle = Formatters.COLOR_FORMATTER.format(config.getString("stacked-blocks.deposit-menu.title", "&lDeposit Blocks"));
        blockLevelFormula = config.getString("block-level-formula", "{} / 2");
        roundedIslandLevel = config.getBoolean("rounded-island-level", false);
        islandLevelRoundingMode = Optional.ofNullable(EnumHelper.getEnum(RoundingMode.class,
                        config.getString("island-level-rounding-mode").toUpperCase(Locale.ENGLISH)))
                .orElse(RoundingMode.HALF_UP);
        autoBlocksTracking = config.getBoolean("auto-blocks-tracking", true);

        String rawTop = config.getString("island-top-order", "WORTH");
        SortingType parsedTop = SortingType.getByName(rawTop.toUpperCase(Locale.ENGLISH));
        if (parsedTop == null) {
            parsedTop = SortingType.getByName("WORTH");
            Log.warnFromFile("config.yml", "Invalid island-top-order '" + rawTop + "', using 'WORTH'.");
        }
        this.islandTopOrder = parsedTop;

        String rawGlobalWarps = config.getString("global-warps-order", "WORTH").toUpperCase(Locale.ENGLISH);
        SortingType foundGlobalWarpsOrder = SortingType.getByName(rawGlobalWarps);
        if (foundGlobalWarpsOrder == null) {
            foundGlobalWarpsOrder = SortingType.getByName("WORTH");
            Log.warnFromFile("config.yml", "Invalid global-warps-order '" + rawGlobalWarps + "', using 'WORTH'.");
        }
        this.globalWarpsOrder = foundGlobalWarpsOrder;
        coopMembers = config.getBoolean("coop-members", true);
        editPlayerPermissions = config.getBoolean("edit-player-permissions", true);
        islandRolesSection = config.getConfigurationSection("island-roles");
        signWarpLine = config.getString("sign-warp-line", "[IslandWarp]");
        List<String> signWarp = Formatters.formatList(config.getStringList("sign-warp"), Formatters.COLOR_FORMATTER);
        while (signWarp.size() < 4)
            signWarp.add("");
        this.signWarp = Collections.unmodifiableList(signWarp);
        visitorsSignRequiredForVisit = config.getBoolean("visitors-sign.required-for-visit", true);
        visitorsSignLine = config.getString("visitors-sign.line", "[Welcome]");
        visitorsSignActive = Formatters.COLOR_FORMATTER.format(config.getString("visitors-sign.active", "&a[Welcome]"));
        visitorsSignInactive = Formatters.COLOR_FORMATTER.format(config.getString("visitors-sign.inactive", "&c[Welcome]"));
        visitorsSignDescriptionLineFormat = Formatters.COLOR_FORMATTER.format(config.getString("visitors-sign.description-line-format", "{0}"));
        loadDimensions(config.getConfigurationSection("worlds.dimensions"));
        islandWorldName = config.getString("worlds.world-name", "SuperiorWorld");
        worldsDifficulty = config.getString("worlds.difficulty", "EASY").toUpperCase(Locale.ENGLISH);
        seaLevelHeight = config.getInt("worlds.sea-level-height", 100);
        this.defaultWorldDimension = Dimension.getByName(config.getString("worlds.default-world"));
        loadDimensionConfigs(config.getConfigurationSection("worlds.dimensions"));
        this.defaultWorldName = this.dimensionConfigs.get(this.defaultWorldDimension).getName();
        spawnLocation = config.getString("spawn.location", "SuperiorWorld, 0, 100, 0, 0, 0");
        spawnProtection = config.getBoolean("spawn.protection", true);
        spawnSettings = Collections.unmodifiableList(new LinkedList<>(config.getStringList("spawn.settings")
                .stream().map(str -> str.toUpperCase(Locale.ENGLISH)).collect(Collectors.toList())));
        spawnPermissions = Collections.unmodifiableList(new LinkedList<>(config.getStringList("spawn.permissions")
                .stream().map(str -> str.toUpperCase(Locale.ENGLISH)).collect(Collectors.toList())));
        spawnWorldBorder = config.getBoolean("spawn.world-border", false);
        spawnSize = config.getInt("spawn.size", 200);
        spawnDamage = config.getBoolean("spawn.players-damage", false);
        worldPermissions = Collections.unmodifiableSet(new LinkedHashSet<>(config.getStringList("world-permissions")
                .stream().map(str -> str.toUpperCase(Locale.ENGLISH)).collect(Collectors.toSet())));
        voidTeleportMembers = config.getBoolean("void-teleport.members", true);
        voidTeleportVisitors = config.getBoolean("void-teleport.visitors", true);
        profilesDisplayFormat = Formatters.COLOR_FORMATTER.format(config.getString("profiles.display-format", "{player} ({profile})"));
        profilesDisplayInPlaceholders = config.getBoolean("profiles.display-in-placeholders", false);
        profilesBanWholeAccount = config.getBoolean("profiles.ban-whole-account", true);
        profilesEnterOwnIslands = config.getBoolean("profiles.enter-own-islands", false);
        profilesTeleportToIsland = config.getBoolean("profiles.teleport-to-island", true);
        profilesDisbandOnDelete = config.getBoolean("profiles.disband-on-delete", true);
        profilesArchivesRetentionDays = Math.max(1, config.getInt("profiles.archives.retention-days", 180));
        profilesJournalRetentionDays = Math.max(1, config.getInt("profiles.journal.retention-days", 360));
        profilesAutomaticPurge = config.getBoolean("profiles.automatic-purge", false);
        safeBlocks = loadSafeBlocks(plugin);
        visitorsDamage = config.getBoolean("visitors-damage", false);
        coopDamage = config.getBoolean("coop-damage", true);
        islandTopIncludeLeader = config.getBoolean("island-top-include-leader", true);
        Map<String, String> defaultPlaceholders = new HashMap<>();
        if (config.isConfigurationSection("default-placeholders")) {
            for (String placeholderName : config.getConfigurationSection("default-placeholders").getKeys(false)) {
                String placeholder = placeholderName.replace("superior_", "").toLowerCase(Locale.ENGLISH);
                String replacement = config.getString("default-placeholders." + placeholderName);
                defaultPlaceholders.put(placeholder, replacement);
            }
        }
        this.defaultPlaceholders = Collections.unmodifiableMap(defaultPlaceholders);
        banConfirm = config.getBoolean("ban-confirm");
        disbandConfirm = config.getBoolean("disband-confirm");
        kickConfirm = config.getBoolean("kick-confirm");
        leaveConfirm = config.getBoolean("leave-confirm");
        transferConfirm = config.getBoolean("transfer-confirm");
        islandNamesRequiredForCreation = config.getBoolean("island-names.required-for-creation", true);
        islandNamesMaxLength = config.getInt("island-names.max-length", 16);
        islandNamesMinLength = config.getInt("island-names.min-length", 3);
        filteredIslandNames = Collections.unmodifiableList(config.getStringList("island-names.filtered-names").stream()
                .map(str -> str.toLowerCase(Locale.ENGLISH))
                .collect(Collectors.toList()));
        islandNamesColorSupport = config.getBoolean("island-names.color-support", true);
        islandNamesIslandTop = config.getBoolean("island-names.island-top", true);
        islandNamesPreventPlayerNames = config.getBoolean("island-names.prevent-player-names", true);
        islandNamesAnnounceChangeToAll = config.getBoolean("island-names.announce-change-to-all", true);
        teleportOnCreate = config.getBoolean("teleport-on-create", true);
        teleportOnJoin = config.getBoolean("teleport-on-join", false);
        teleportOnKick = config.getBoolean("teleport-on-kick", true);
        teleportOnLeave = config.getBoolean("teleport-on-leave", false);
        clearActionsOnDisband = loadClearActions(config.getStringList("clear-on-disband"));
        clearActionsOnJoin = loadClearActions(config.getStringList("clear-on-join"));
        clearActionsOnKick = loadClearActions(config.getStringList("clear-on-kick"));
        clearActionsOnLeave = loadClearActions(config.getStringList("clear-on-leave"));
        rateOwnIsland = config.getBoolean("rate-own-island", false);
        changeIslandRating = config.getBoolean("change-island-rating", true);
        defaultSettings = Collections.unmodifiableList(config.getStringList("default-settings")
                .stream().map(str -> str.toUpperCase(Locale.ENGLISH)).collect(Collectors.toList()));
        defaultGenerator = new EnumerateMap<>(Dimension.values());
        if (config.isConfigurationSection("default-values.generator")) {
            for (String dimensionName : config.getConfigurationSection("default-values.generator").getKeys(false)) {
                try {
                    Dimension dimension = Dimension.getByName(dimensionName.toUpperCase(Locale.ENGLISH));

                    KeyMap<Integer> defaultGenerator = KeyMaps.createArrayMap(KeyIndicator.MATERIAL);
                    if (config.isConfigurationSection("default-values.generator." + dimensionName)) {
                        for (String materialName : config.getConfigurationSection("default-values.generator." + dimensionName).getKeys(false)) {
                            int percentage = config.getInt("default-values.generator." + dimensionName + "." + materialName);
                            if (percentage >= 0) {
                                defaultGenerator.put(Keys.ofMaterialAndData(materialName), percentage);
                            }
                        }
                    }
                    this.defaultGenerator.put(dimension, KeyMaps.unmodifiableKeyMap(defaultGenerator));
                } catch (Exception error) {
                    Log.errorFromFile(error, "config.yml", "An unexpected error occurred while loading default generator values for ", dimensionName + ":");
                }
            }
        }
        disableRedstoneOffline = config.getBoolean("disable-redstone-offline", true);
        disableRedstoneAFK = config.getBoolean("afk-integrations.disable-redstone", false);
        disableSpawningAFK = config.getBoolean("afk-integrations.disable-spawning", true);
        Map<String, Pair<Integer, String>> commandsCooldown = new HashMap<>();
        if (config.isConfigurationSection("commands-cooldown")) {
            for (String subCommand : config.getConfigurationSection("commands-cooldown").getKeys(false)) {
                int cooldown = config.getInt("commands-cooldown." + subCommand + ".cooldown");
                String permission = config.getString("commands-cooldown." + subCommand + ".bypass-permission");
                commandsCooldown.put(subCommand, new Pair<>(cooldown, permission));
            }
        }
        this.commandsCooldown = Collections.unmodifiableMap(commandsCooldown);
        upgradeCooldown = config.getLong("upgrade-cooldown", -1L);
        numberFormat = config.getString("number-format", "en-US");
        NumberFormatter.setNumberFormatter(numberFormat);
        dateFormat = config.getString("date-format", "dd/MM/yyyy HH:mm:ss");
        DateFormatter.setDateFormatter(plugin, dateFormat);
        skipOneItemMenus = config.getBoolean("skip-one-item-menus", false);
        teleportOnPVPEnable = config.getBoolean("teleport-on-pvp-enable", true);
        immuneToPVPWhenTeleport = config.getBoolean("immune-to-pvp-when-teleport", true);
        blockedVisitorsCommands = Collections.unmodifiableList(config.getStringList("blocked-visitors-commands"));
        defaultContainersEnabled = config.getBoolean("default-containers.enabled", false);
        Map<InventoryType, ListTag> defaultContainersContents = new EnumMap<>(InventoryType.class);
        if (config.isConfigurationSection("default-containers.containers")) {
            for (String container : config.getConfigurationSection("default-containers.containers").getKeys(false)) {
                try {
                    InventoryType containerType = InventoryType.valueOf(container.toUpperCase(Locale.ENGLISH));
                    ListTag items = ListTag.of(CompoundTag.class);
                    defaultContainersContents.put(containerType, items);

                    ConfigurationSection containerSection = config.getConfigurationSection("default-containers.containers." + container);
                    for (String slot : containerSection.getKeys(false)) {
                        try {
                            // Reading the item from the config
                            TemplateItem templateItem = MenuParserUtils.getItemStack("config.yml", containerSection.getConfigurationSection(slot));

                            if (templateItem == null)
                                continue;

                            ItemStack itemStack = templateItem.build();
                            itemStack.setAmount(containerSection.getInt(slot + ".amount", 1));

                            // Parsing it into compound tag
                            CompoundTag itemCompound = plugin.getNMSTags().serializeItem(itemStack);
                            itemCompound.setByte("Slot", Byte.parseByte(slot));

                            items.addTag(itemCompound);
                        } catch (Exception error) {
                            Log.errorFromFile(error, "config.yml", "An unexpected error occurred while loading container item for ", slot + ":");
                        }
                    }
                } catch (IllegalArgumentException ex) {
                    Log.warnFromFile("config.yml", "Invalid container type ", container + ", skipping...");
                }
            }
        }
        this.defaultContainersContents = Collections.unmodifiableMap(defaultContainersContents);
        defaultSignLines = Collections.unmodifiableList(
                Formatters.formatList(config.getStringList("default-signs"), Formatters.COLOR_FORMATTER));
        Map<String, List<String>> eventCommands = new HashMap<>();
        if (config.isConfigurationSection("event-commands")) {
            for (String eventName : config.getConfigurationSection("event-commands").getKeys(false)) {
                eventCommands.put(eventName.toLowerCase(Locale.ENGLISH), config.getStringList("event-commands." + eventName));
            }
        }
        this.eventCommands = Collections.unmodifiableMap(eventCommands);
        warpsWarmup = config.getLong("warps-warmup", 0);
        homeWarmup = config.getLong("home-warmup", 0);
        visitWarmup = config.getLong("visit-warmup", 0);
        liquidUpdate = config.getBoolean("liquid-update", false);
        lightsUpdate = config.getBoolean("lights-update", true);
        pvpWorlds = Collections.unmodifiableList(config.getStringList("pvp-worlds"));
        stopLeaving = config.getBoolean("stop-leaving", false);
        valuesMenu = config.getBoolean("values-menu", true);
        onlyBackButton = config.getBoolean("only-back-button", false);
        buildOutsideIsland = config.getBoolean("build-outside-island", false);
        defaultDisbandCount = config.getInt("default-disband-count", 5);
        defaultLanguage = config.getString("default-language", "en-US");
        defaultWorldBorder = config.getBoolean("default-world-border", true);
        defaultBlocksStacker = config.getBoolean("default-blocks-stacker", true);
        defaultToggledPanel = config.getBoolean("default-toggled-panel", false);
        defaultIslandFly = config.getBoolean("default-island-fly", false);
        defaultBorderColor = config.getString("default-border-color", "BLUE");
        obsidianToLava = config.getBoolean("obsidian-to-lava", false);
        spawnersProvider = config.getString("spawners-provider", "AUTO");
        stackedBlocksProvider = config.getString("stacked-blocks-provider", "AUTO");
        pricesProvider = config.getString("prices-provider", "AUTO");
        vanishProvider = config.getString("vanish-provider", "AUTO");
        syncWorth = BlockValuesManagerImpl.SyncWorthStatus.of(config.getString("sync-worth", "NONE"));
        negativeWorth = config.getBoolean("negative-worth", true);
        negativeLevel = config.getBoolean("negative-level", true);
        disabledEvents = Collections.unmodifiableList(config.getStringList("disabled-events")
                .stream().map(str -> str.toLowerCase(Locale.ENGLISH)).collect(Collectors.toList()));
        disabledCommands = Collections.unmodifiableList(config.getStringList("disabled-commands")
                .stream().map(str -> str.toLowerCase(Locale.ENGLISH)).collect(Collectors.toList()));
        dangerousCommands = Collections.unmodifiableList(config.getStringList("dangerous-commands")
                .stream().map(str -> str.toLowerCase(Locale.ENGLISH)).collect(Collectors.toList()));
        disabledHooks = Collections.unmodifiableList(config.getStringList("disabled-hooks")
                .stream().map(str -> str.toLowerCase(Locale.ENGLISH)).collect(Collectors.toList()));
        schematicNameArgument = config.getBoolean("schematic-name-argument", true);
        islandChestTitle = Formatters.COLOR_FORMATTER.format(config.getString("island-chests.chest-title", "&4Island Chest"));
        islandChestsDefaultPage = config.getInt("island-chests.default-pages", 0);
        islandChestsDefaultSize = Math.min(6, Math.max(1, config.getInt("island-chests.default-size", 3)));
        Map<String, List<String>> commandAliases = new HashMap<>();
        if (config.isConfigurationSection("command-aliases")) {
            for (String label : config.getConfigurationSection("command-aliases").getKeys(false)) {
                commandAliases.put(label.toLowerCase(Locale.ENGLISH), config.getStringList("command-aliases." + label));
            }
        }
        this.commandAliases = Collections.unmodifiableMap(commandAliases);
        GameMode islandPreviewsGameMode;
        String islandPreviewsGameModeName = config.getString("island-previews.game-mode", "SPECTATOR").toUpperCase(Locale.ENGLISH);
        try {
            islandPreviewsGameMode = GameMode.valueOf(islandPreviewsGameModeName);
        } catch (IllegalArgumentException error) {
            islandPreviewsGameMode = GameMode.SPECTATOR;
            Log.warnFromFile("config.yml", "Invalid game mode ", islandPreviewsGameModeName + ", using SPECTATOR instead.");
        }
        this.islandPreviewsGameMode = islandPreviewsGameMode;
        islandPreviewsMaxDistance = config.getInt("island-previews.max-distance", 100);
        islandPreviewsBlockedCommands = Collections.unmodifiableList(config.getStringList("island-previews.blocked-commands"));
        Map<String, Location> islandPreviewsLocations = new HashMap<>();
        if (config.isConfigurationSection("island-previews.locations")) {
            for (String schematic : config.getConfigurationSection("island-previews.locations").getKeys(false)) {
                try {
                    islandPreviewsLocations.put(schematic.toLowerCase(Locale.ENGLISH), Serializers.LOCATION_SPACED_CENTERED_SERIALIZER
                            .deserialize(config.getString("island-previews.locations." + schematic)));
                } catch (Exception error) {
                    Log.warnFromFile("config.yml", "Cannot deserialize island preview for ", schematic, ", skipping...");
                }
            }
        }
        this.islandPreviewsLocations = Collections.unmodifiableMap(islandPreviewsLocations);
        tabCompleteHideVanished = config.getBoolean("tab-complete-hide-vanished", true);
        Map<String, Long> messageDelays = new HashMap<>();
        if (config.isConfigurationSection("message-delays")) {
            for (String message : config.getConfigurationSection("message-delays").getKeys(false)) {
                messageDelays.put(message.toUpperCase(Locale.ENGLISH), config.getLong("message-delays." + message));
            }
        }
        this.messageDelays = Collections.unmodifiableMap(messageDelays);
        warpCategories = config.getBoolean("warp-categories", true);
        physicsListener = config.getBoolean("physics-listener", true);
        chargeOnWarp = config.getDouble("charge-on-warp", 0D);
        publicWarps = config.getBoolean("public-warps");
        lockedIslands = config.getBoolean("locked-islands", false);
        recalcTaskTimeout = config.getLong("recalc-task-timeout");
        autoLanguageDetection = config.getBoolean("auto-language-detection", true);
        autoUncoopWhenAlone = config.getBoolean("auto-uncoop-when-alone", false);
        islandTopMembersSorting = Optional.ofNullable(EnumHelper.getEnum(TopIslandMembersSorting.class,
                        config.getString("island-top-members-sorting").toUpperCase(Locale.ENGLISH)))
                .orElse(TopIslandMembersSorting.NAMES);
        bossBarLimit = config.getInt("bossbar-limit", 1);
        deleteUnsafeWarps = config.getBoolean("delete-unsafe-warps", true);
        List<RespawnAction> playerRespawnActions = new LinkedList<>();
        config.getStringList("player-respawn").forEach(respawnAction -> {
            RespawnAction playerRespawnAction = RespawnAction.getByNameOrNull(respawnAction);
            if (playerRespawnAction == null) {
                Log.warnFromFile("config.yml", "Invalid respawn action ", respawnAction + ", skipping...");
            } else {
                playerRespawnActions.add(playerRespawnAction);
            }
        });
        this.playerRespawnActions = Collections.unmodifiableList(playerRespawnActions);
        blockCountsSaveThreshold = BigInteger.valueOf(config.getInt("block-counts-save-threshold", 100));
        countEntitiesAsBlocks = config.getBoolean("count-entities-as-blocks", true);
        chatSigningSupport = config.getBoolean("chat-signing-support", true);
        commandsPerPage = config.getInt("commands-per-page", 7);
        helpOnInvalidCommand = config.getBoolean("help-on-invalid-command", true);
        helpOnNoPermission = config.getBoolean("help-on-no-permission", false);
        cacheSchematics = config.getBoolean("cache-schematics", true);
        blockCategories = loadBlockCategories(plugin);
        entityCategories = loadEntityCategories(plugin);
        // Categories are known only now, after their files were loaded.
        defaultBlockCategoryLimits = loadDefaultCategoryLimits(config, "block-category-limits", blockCategories);
        defaultBlockCategoryLimitsById = toCategoryIdsMap(defaultBlockCategoryLimits);
        defaultEntityCategoryLimits = loadDefaultCategoryLimits(config, "entity-category-limits", entityCategories);
        defaultEntityCategoryLimitsById = toCategoryIdsMap(defaultEntityCategoryLimits);
    }

    private static Map<KeyCategory, Integer> loadDefaultCategoryLimits(YamlConfiguration config, String sectionName,
                                                                       SettingsManager.CategoriesMapper categoriesMapper) {
        Map<KeyCategory, Integer> limits = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("default-values." + sectionName);
        if (section != null) {
            for (String categoryName : section.getKeys(false)) {
                int limit = section.getInt(categoryName);
                if (limit < 0)
                    continue;
                KeyCategory category = categoriesMapper.getCategoryByName(categoryName);
                if (category == null || KeyCategoryId.of(category) == null) {
                    Log.warnFromFile("config.yml", "Invalid category ", categoryName, " in default-values.", sectionName, ", skipping...");
                    continue;
                }
                limits.put(category, limit);
            }
        }
        return limits.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(limits);
    }

    private static EnumerateMap<KeyCategoryId, Integer> toCategoryIdsMap(Map<KeyCategory, Integer> limits) {
        EnumerateMap<KeyCategoryId, Integer> limitsById = new EnumerateMap<>(KeyCategoryId.values());
        limits.forEach((category, limit) -> limitsById.put(KeyCategoryId.of(category), limit));
        return limitsById;
    }

    private void loadDimensions(ConfigurationSection dimensionsSection) throws ManagerLoadException {
        // If the section is null, it will not be possible to load any dimension, so the plugin cannot start.
        if (dimensionsSection == null) {
            throw new ManagerLoadException("Cannot find any island world.", ManagerLoadException.ErrorLevel.SERVER_SHUTDOWN);
        }

        // First register all dimensions
        for (String dimensionName : dimensionsSection.getKeys(false)) {
            String environmentName = dimensionsSection.getString(dimensionName + ".environment");
            World.Environment environment;
            try {
                environment = World.Environment.valueOf(environmentName.toUpperCase(Locale.ENGLISH));
            } catch (IllegalArgumentException error) {
                Log.warnFromFile("config.yml", "Cannot load dimension due to invalid environment: ", environmentName, " - skipping...");
                continue;
            }

            // Dimensions are already registered when the plugin is reloaded.
            if (Dimension.getByNameOrNull(dimensionName) == null)
                Dimension.register(dimensionName, environment);
        }
    }

    private void loadDimensionConfigs(ConfigurationSection dimensionsSection) throws ManagerLoadException {
        // We don't need to check if section is null, because loadDimensions() will do that beforehand.
        for (String dimensionName : dimensionsSection.getKeys(false)) {
            ConfigurationSection dimensionSection = dimensionsSection.getConfigurationSection(dimensionName);

            if (dimensionSection == null) {
                Log.warnFromFile("config.yml", "Invalid dimension config section for ", dimensionName, " - skipping...");
                continue;
            }

            Dimension dimension = Dimension.getByName(dimensionName);

            String worldName = defaultWorldDimension == dimension ? islandWorldName :
                    islandWorldName + "_" + dimensionName.toLowerCase(Locale.ENGLISH);

            switch (dimension.getEnvironment()) {
                case NORMAL:
                    dimensionConfigs.put(dimension, new WorldsSection.NormalDimensionConfig(dimensionSection, dimension, worldName));
                    break;
                case NETHER:
                    dimensionConfigs.put(dimension, new WorldsSection.NetherDimensionConfig(dimensionSection, dimension, worldName));
                    break;
                case THE_END:
                    dimensionConfigs.put(dimension, new WorldsSection.EndDimensionConfig(dimensionSection, dimension, worldName));
                    break;
            }

        }

        // Check the default dimension is valid
        SettingsManager.Worlds.DimensionConfig dimensionConfig = this.dimensionConfigs.get(this.defaultWorldDimension);
        if (dimensionConfig == null || !dimensionConfig.isEnabled()) {
            throw new ManagerLoadException("Cannot find a default islands world.", ManagerLoadException.ErrorLevel.SERVER_SHUTDOWN);
        }
    }

    private List<ClearAction> loadClearActions(List<String> clearActionsNames) {
        List<ClearAction> clearActions = new LinkedList<>();
        for(String clearAction : clearActionsNames) {
            ClearAction loadedClearAction = ClearAction.getByNameOrNull(clearAction);
            if (loadedClearAction == null) {
                Log.warnFromFile("config.yml", "Invalid clear action ", clearAction + ", skipping...");
            } else {
                clearActions.add(loadedClearAction);
            }
        }
        return clearActions.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(clearActions);
    }

    private BlockCategoriesSection loadBlockCategories(SuperiorSkyblockPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "block-categories.yml");

        boolean removeInvalidBlocks = false;

        if (!file.exists()) {
            plugin.saveResource("block-categories.yml", false);
            removeInvalidBlocks = true;
        }

        CommentedConfiguration config = CommentedConfiguration.loadConfiguration(file);

        if (removeInvalidBlocks) {
            BlockCategoriesSection.removeInvalidBlocks(config, file);
        }

        try {
            config.syncWithConfig(file, plugin.getResource("block-categories.yml"),
                    BlockCategoriesSection.IGNORED_SECTIONS);
        } catch (Exception error) {
            Log.error(error, file, "An unexpected error occurred while loading file:");
        }

        BlockCategoriesSection.warnMissingBlocks(config,
                CommentedConfiguration.loadConfiguration(plugin.getResource("block-categories.yml")));

        return new BlockCategoriesSection(config);
    }

    private EntityCategoriesSection loadEntityCategories(SuperiorSkyblockPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "entity-categories.yml");

        boolean removeInvalidEntities = false;

        if (!file.exists()) {
            plugin.saveResource("entity-categories.yml", false);
            removeInvalidEntities = true;
        }

        CommentedConfiguration config = CommentedConfiguration.loadConfiguration(file);

        EntityCategoriesSection.convertToSections(config, file);

        if (removeInvalidEntities) {
            EntityCategoriesSection.removeInvalidEntities(config, file);
        }

        try {
            config.syncWithConfig(file, plugin.getResource("entity-categories.yml"),
                    EntityCategoriesSection.IGNORED_SECTIONS);
        } catch (Exception error) {
            Log.error(error, file, "An unexpected error occurred while loading file:");
        }

        return new EntityCategoriesSection(config);
    }

    private KeySet loadSafeBlocks(SuperiorSkyblockPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "safe_blocks.yml");

        if (!file.exists()) {
            Resources.saveResource("safe_blocks.yml");
        }

        CommentedConfiguration config = CommentedConfiguration.loadConfiguration(file);

        List<String> safeBlocks = config.getStringList("safe-blocks");

        if (safeBlocks.isEmpty()) {
            Log.warnFromFile(file.getName(), "There are no valid safe blocks! Generating default ones...");
            safeBlocks.addAll(Arrays.stream(Material.values())
                    .filter(Material::isSolid)
                    .map(Material::name)
                    .sorted()
                    .collect(Collectors.toList()));

            try {
                config.set("safe-blocks", safeBlocks);
                config.save(file);
            } catch (IOException error) {
                Log.errorFromFile(error, "config.yml", "An unexpected error occurred while saving safe blocks into file:");
            }
        }

        return KeySets.unmodifiableKeySet(KeySets.createHashSet(KeyIndicator.MATERIAL, safeBlocks));
    }

}
