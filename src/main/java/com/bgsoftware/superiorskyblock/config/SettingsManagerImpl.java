package com.bgsoftware.superiorskyblock.config;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.common.config.CommentedConfiguration;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.config.SettingsManager;
import com.bgsoftware.superiorskyblock.api.entity.EntityCategory;
import com.bgsoftware.superiorskyblock.api.enums.TopIslandMembersSorting;
import com.bgsoftware.superiorskyblock.api.handlers.BlockValuesManager;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.key.KeySet;
import com.bgsoftware.superiorskyblock.api.objects.Pair;
import com.bgsoftware.superiorskyblock.api.player.inventory.ClearAction;
import com.bgsoftware.superiorskyblock.api.player.respawn.RespawnAction;
import com.bgsoftware.superiorskyblock.config.section.AFKIntegrationsSection;
import com.bgsoftware.superiorskyblock.config.section.BlockCategoriesSection;
import com.bgsoftware.superiorskyblock.config.section.DatabaseSection;
import com.bgsoftware.superiorskyblock.config.section.DefaultContainersSection;
import com.bgsoftware.superiorskyblock.config.section.DefaultValuesSection;
import com.bgsoftware.superiorskyblock.config.section.EntityCategoriesSection;
import com.bgsoftware.superiorskyblock.config.section.GlobalSection;
import com.bgsoftware.superiorskyblock.config.section.InteractablesSection;
import com.bgsoftware.superiorskyblock.config.section.IslandChestsSection;
import com.bgsoftware.superiorskyblock.config.section.IslandNamesSection;
import com.bgsoftware.superiorskyblock.config.section.IslandPreviewsSection;
import com.bgsoftware.superiorskyblock.config.section.IslandRolesSection;
import com.bgsoftware.superiorskyblock.config.section.LegacyEntityCategoriesSection;
import com.bgsoftware.superiorskyblock.config.section.ProfilesSection;
import com.bgsoftware.superiorskyblock.config.section.SpawnSection;
import com.bgsoftware.superiorskyblock.config.section.StackedBlocksSection;
import com.bgsoftware.superiorskyblock.config.section.VisitorsSignSection;
import com.bgsoftware.superiorskyblock.config.section.VoidTeleportSection;
import com.bgsoftware.superiorskyblock.config.section.WorldsSection;
import com.bgsoftware.superiorskyblock.core.Manager;
import com.bgsoftware.superiorskyblock.core.errors.ManagerLoadException;
import com.bgsoftware.superiorskyblock.core.key.category.FixedKeyCategory;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.module.upgrades.UpgradesModule;
import com.bgsoftware.superiorskyblock.player.inventory.ClearActions;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@SuppressWarnings("WeakerAccess")
public class SettingsManagerImpl extends Manager implements SettingsManager {

    private static final String[] IGNORED_SECTIONS = new String[]{
            "config.yml", "default-values.block-limits", "default-values.entity-limits", "default-values.block-category-limits", "default-values.entity-category-limits",
            "default-values.generator", "default-values.role-limits", "default-values.island-effects", "stacked-blocks.limits",
            "island-roles.ladder", "worlds.dimensions", "default-placeholders", "commands-cooldown", "default-containers.containers",
            "event-commands", "command-aliases", "island-previews.locations", "message-delays"
    };

    private final GlobalSection global = new GlobalSection();
    private final DatabaseSection database = new DatabaseSection();
    private final DefaultValuesSection defaultValues = new DefaultValuesSection();
    private final StackedBlocksSection stackedBlocks = new StackedBlocksSection();
    private final IslandRolesSection islandRoles = new IslandRolesSection();
    private final VisitorsSignSection visitorsSign = new VisitorsSignSection();
    private final WorldsSection worlds = new WorldsSection();
    private final SpawnSection spawn = new SpawnSection();
    private final VoidTeleportSection voidTeleport = new VoidTeleportSection();
    private final ProfilesSection profiles = new ProfilesSection();
    private final IslandNamesSection islandNames = new IslandNamesSection();
    private final AFKIntegrationsSection afkIntegrations = new AFKIntegrationsSection();
    private final DefaultContainersSection defaultContainers = new DefaultContainersSection();
    private final IslandChestsSection islandChests = new IslandChestsSection();
    private final IslandPreviewsSection islandPreviews = new IslandPreviewsSection();
    @SuppressWarnings("deprecation")
    private final InteractablesSection interactables = new InteractablesSection();

    public SettingsManagerImpl(SuperiorSkyblockPlugin plugin) {
        super(plugin);
    }

    @Override
    public void loadData() throws ManagerLoadException {
        File file = new File(plugin.getDataFolder(), "config.yml");

        if (!file.exists()) {
            plugin.saveResource("config.yml", false);
        }

        CommentedConfiguration config = CommentedConfiguration.loadConfiguration(file);

        boolean forceSave = convertData(config);

        if (convertEntityCategories(plugin, config)) {
            forceSave = true;
        }

        convertInteractablesData(plugin);

        if (convertBlockCategories(plugin, config)) {
            forceSave = true;
        }
        if (convertBankModule(plugin, config)) {
            forceSave = true;
        }
        if (convertGeneratorsModule(plugin, config)) {
            forceSave = true;
        }
        if (convertUpgradesModule(plugin, config)) {
            forceSave = true;
        }

        if (forceSave) {
            try {
                config.save(file);
            } catch (Exception error) {
                Log.errorFromFile(error, file, "An unexpected error occurred while saving config file:");
            }
        }

        try {
            config.syncWithConfig(file, plugin.getResource("config.yml"), IGNORED_SECTIONS);
        } catch (Exception error) {
            Log.errorFromFile(error, file, "An unexpected error occurred while loading config file:");
        }

        loadContainerFromConfig(config);
    }

    @Override
    public long getCalcInterval() {
        return this.global.getCalcInterval();
    }

    @Override
    public Database getDatabase() {
        return this.database;
    }

    @Override
    public String getIslandCommand() {
        return this.global.getIslandCommand();
    }

    @Override
    public int getMaxIslandSize() {
        return this.global.getMaxIslandSize();
    }

    @Override
    public DefaultValuesSection getDefaultValues() {
        return this.defaultValues;
    }

    @Override
    public int getIslandHeight() {
        return this.global.getIslandHeight();
    }

    @Override
    public boolean isWorldBorders() {
        return this.global.isWorldBorders();
    }

    @Override
    public StackedBlocks getStackedBlocks() {
        return this.stackedBlocks;
    }

    @Override
    public String getIslandLevelFormula() {
        return this.global.getBlockLevelFormula();
    }

    @Override
    public boolean isRoundedIslandLevels() {
        return this.global.isRoundedIslandLevels();
    }

    @Override
    public RoundingMode getIslandLevelRoundingMode() {
        return this.global.getIslandLevelRoundingMode();
    }

    @Override
    public boolean isAutoBlocksTracking() {
        return this.global.isAutoBlocksTracking();
    }

    @Override
    public String getIslandTopOrder() {
        return this.global.getIslandTopOrder().getName();
    }

    @Override
    public String getGlobalWarpsOrder() {
        return this.global.getGlobalWarpsOrder().getName();
    }

    @Override
    public boolean isCoopMembers() {
        return this.global.isCoopMembers();
    }

    @Override
    public boolean isEditPlayerPermissions() {
        return this.global.isEditPlayerPermissions();
    }

    @Override
    public IslandRoles getIslandRoles() {
        return this.islandRoles;
    }

    @Override
    public String getSignWarpLine() {
        return this.global.getSignWarpLine();
    }

    @Override
    public List<String> getSignWarp() {
        return this.global.getSignWarp();
    }

    @Override
    public VisitorsSign getVisitorsSign() {
        return this.visitorsSign;
    }

    @Override
    public Worlds getWorlds() {
        return this.worlds;
    }

    @Override
    public Spawn getSpawn() {
        return this.spawn;
    }

    @Override
    public Collection<String> getWorldPermissions() {
        return this.global.getWorldPermissions();
    }

    @Override
    public VoidTeleport getVoidTeleport() {
        return this.voidTeleport;
    }

    @Override
    public Profiles getProfiles() {
        return this.profiles;
    }

    @Override
    public Collection<Key> getSafeBlocks() {
        return this.global.getSafeBlocks();
    }

    @Override
    public boolean isVisitorsDamage() {
        return this.global.isVisitorsDamage();
    }

    @Override
    public boolean isCoopDamage() {
        return this.global.isCoopDamage();
    }

    @Override
    public int getDisbandCount() {
        return this.global.getDisbandCount();
    }

    @Override
    public boolean isIslandTopIncludeLeader() {
        return this.global.isIslandTopIncludeLeader();
    }

    @Override
    public Map<String, String> getDefaultPlaceholders() {
        return this.global.getDefaultPlaceholders();
    }

    @Override
    public boolean isBanConfirm() {
        return this.global.isBanConfirm();
    }

    @Override
    public boolean isDisbandConfirm() {
        return this.global.isDisbandConfirm();
    }

    @Override
    public boolean isKickConfirm() {
        return this.global.isKickConfirm();
    }

    @Override
    public boolean isLeaveConfirm() {
        return this.global.isLeaveConfirm();
    }

    @Override
    public boolean isTransferConfirm() {
        return this.global.isTransferConfirm();
    }

    @Override
    @Deprecated
    public boolean isDisbandInventoryClear() {
        List<ClearAction> clearActions = this.global.getClearActionsOnDisband();

        return clearActions.contains(ClearActions.ENDER_CHEST) && clearActions.contains(ClearActions.INVENTORY);
    }

    @Override
    public IslandNames getIslandNames() {
        return this.islandNames;
    }

    @Override
    public boolean isTeleportOnCreate() {
        return this.global.isTeleportOnCreate();
    }

    @Override
    public boolean isTeleportOnJoin() {
        return this.global.isTeleportOnJoin();
    }

    @Override
    public boolean isTeleportOnKick() {
        return this.global.isTeleportOnKick();
    }

    @Override
    public boolean isTeleportOnLeave() {
        return this.global.isTeleportOnLeave();
    }

    @Override
    @Deprecated
    public boolean isClearOnJoin() {
        List<ClearAction> clearActions = this.global.getClearActionsOnJoin();

        return clearActions.contains(ClearActions.ENDER_CHEST) && clearActions.contains(ClearActions.INVENTORY);
    }

    @Override
    public List<ClearAction> getClearActionsOnDisband() {
        return this.global.getClearActionsOnDisband();
    }

    @Override
    public List<ClearAction> getClearActionsOnJoin() {
        return this.global.getClearActionsOnJoin();
    }

    @Override
    public List<ClearAction> getClearActionsOnKick() {
        return this.global.getClearActionsOnKick();
    }

    @Override
    public List<ClearAction> getClearActionsOnLeave() {
        return this.global.getClearActionsOnLeave();
    }

    @Override
    public boolean isRateOwnIsland() {
        return this.global.isRateOwnIsland();
    }

    @Override
    public boolean isChangeIslandRating() {
        return this.global.isChangeIslandRating();
    }

    @Override
    public List<String> getDefaultSettings() {
        return this.global.getDefaultSettings();
    }

    @Override
    public boolean isDisableRedstoneOffline() {
        return this.global.isDisableRedstoneOffline();
    }

    @Override
    public AFKIntegrations getAFKIntegrations() {
        return this.afkIntegrations;
    }

    @Override
    public Map<String, Pair<Integer, String>> getCommandsCooldown() {
        return this.global.getCommandsCooldown();
    }

    @Override
    public long getUpgradeCooldown() {
        return this.global.getUpgradeCooldown();
    }

    @Override
    public String getNumbersFormat() {
        return this.global.getNumbersFormat();
    }

    @Override
    public String getDateFormat() {
        return this.global.getDateFormat();
    }

    @Override
    public boolean isSkipOneItemMenus() {
        return this.global.isSkipOneItemMenus();
    }

    @Override
    public boolean isTeleportOnPvPEnable() {
        return this.global.isTeleportOnPvPEnable();
    }

    @Override
    public boolean isImmuneToPvPWhenTeleport() {
        return this.global.isImmuneToPvPWhenTeleport();
    }

    @Override
    public List<String> getBlockedVisitorsCommands() {
        return this.global.getBlockedVisitorsCommands();
    }

    @Override
    public DefaultContainersSection getDefaultContainers() {
        return this.defaultContainers;
    }

    @Override
    public List<String> getDefaultSign() {
        return this.global.getDefaultSign();
    }

    @Override
    public Map<String, List<String>> getEventCommands() {
        return this.global.getEventCommands();
    }

    @Override
    public long getWarpsWarmup() {
        return this.global.getWarpsWarmup();
    }

    @Override
    public long getHomeWarmup() {
        return this.global.getHomeWarmup();
    }

    @Override
    public long getVisitWarmup() {
        return this.global.getVisitWarmup();
    }

    @Override
    public boolean isLiquidUpdate() {
        return this.global.isLiquidUpdate();
    }

    @Override
    public boolean isLightsUpdate() {
        return this.global.isLightsUpdate();
    }

    @Override
    public List<String> getPvPWorlds() {
        return this.global.getPvPWorlds();
    }

    @Override
    public boolean isStopLeaving() {
        return this.global.isStopLeaving();
    }

    @Override
    public boolean isValuesMenu() {
        return this.global.isValuesMenu();
    }

    @Override
    @Deprecated
    public List<String> getCropsToGrow() {
        UpgradesModule.Configuration upgradesConfiguration = getUpgradesConfiguration();
        return upgradesConfiguration == null ? Collections.emptyList() :
                upgradesConfiguration.getCropGrowthWhitelistedCropsNames();
    }

    @Override
    @Deprecated
    public int getCropsInterval() {
        UpgradesModule.Configuration upgradesConfiguration = getUpgradesConfiguration();
        return upgradesConfiguration == null ? 5 : upgradesConfiguration.getCropGrowthInterval();
    }

    @Override
    public boolean isOnlyBackButton() {
        return this.global.isOnlyBackButton();
    }

    @Override
    public boolean isBuildOutsideIsland() {
        return this.global.isBuildOutsideIsland();
    }

    @Override
    public String getDefaultLanguage() {
        return this.global.getDefaultLanguage();
    }

    @Override
    public boolean isDefaultWorldBorder() {
        return this.global.isDefaultWorldBorder();
    }

    @Override
    public boolean isDefaultStackedBlocks() {
        return this.global.isDefaultStackedBlocks();
    }

    @Override
    public boolean isDefaultToggledPanel() {
        return this.global.isDefaultToggledPanel();
    }

    @Override
    public boolean isDefaultIslandFly() {
        return this.global.isDefaultIslandFly();
    }

    @Override
    public String getDefaultBorderColor() {
        return this.global.getDefaultBorderColor();
    }

    @Override
    public boolean isObsidianToLava() {
        return this.global.isObsidianToLava();
    }

    @Override
    public String getSpawnersProvider() {
        return this.global.getSpawnersProvider();
    }

    @Override
    public String getStackedBlocksProvider() {
        return this.global.getStackedBlocksProvider();
    }

    @Override
    public String getPricesProvider() {
        return this.global.getPricesProvider();
    }

    @Override
    public String getVanishProvider() {
        return this.global.getVanishProvider();
    }

    @Override
    public BlockValuesManager.SyncWorthStatus getSyncWorth() {
        return this.global.getSyncWorth();
    }

    @Override
    public boolean isNegativeWorth() {
        return this.global.isNegativeWorth();
    }

    @Override
    public boolean isNegativeLevel() {
        return this.global.isNegativeLevel();
    }

    @Override
    public List<String> getDisabledEvents() {
        return this.global.getDisabledEvents();
    }

    @Override
    public List<String> getDisabledCommands() {
        return this.global.getDisabledCommands();
    }

    @Override
    public List<String> getDangerousCommands() {
        return this.global.getDangerousCommands();
    }

    @Override
    public List<String> getDisabledHooks() {
        return this.global.getDisabledHooks();
    }

    @Override
    public boolean isSchematicNameArgument() {
        return this.global.isSchematicNameArgument();
    }

    @Override
    public IslandChests getIslandChests() {
        return this.islandChests;
    }

    @Override
    public Map<String, List<String>> getCommandAliases() {
        return this.global.getCommandAliases();
    }

    @Override
    @Deprecated
    public Set<Key> getValuableBlocks() {
        KeyCategory blockCategory = this.getBlockCategoriesMapping().getCategoryByName("VALUABLE_BLOCKS");
        return blockCategory instanceof FixedKeyCategory ?
                ((FixedKeyCategory) blockCategory).getKeys() : Collections.emptySet();
    }

    @Override
    @Deprecated
    public Map<String, Location> getPreviewIslands() {
        return this.islandPreviews.getLocations();
    }

    @Override
    public IslandPreviewsSection getIslandPreviews() {
        return this.islandPreviews;
    }

    @Override
    public boolean isTabCompleteHideVanished() {
        return this.global.isTabCompleteHideVanished();
    }

    @Override
    @Deprecated
    public boolean isDropsUpgradePlayersMultiply() {
        UpgradesModule.Configuration upgradesConfiguration = getUpgradesConfiguration();
        return upgradesConfiguration != null && upgradesConfiguration.isMobDropsOnlyPlayerKills();
    }

    @Override
    @Deprecated
    public long getProtectedMessageDelay() {
        return this.global.getMessageDelays().getOrDefault("ISLAND_PROTECTED", 0L);
    }

    @Override
    public Map<String, Long> getMessageDelays() {
        return this.global.getMessageDelays();
    }

    @Override
    public boolean isWarpCategories() {
        return this.global.isWarpCategories();
    }

    @Override
    public boolean isPhysicsListener() {
        return this.global.isPhysicsListener();
    }

    @Override
    public double getChargeOnWarp() {
        return this.global.getChargeOnWarp();
    }

    @Override
    public boolean isPublicWarps() {
        return this.global.isPublicWarps();
    }

    @Override
    public boolean isLockedIslands() {
        return this.global.isLockedIslands();
    }

    @Override
    public long getRecalcTaskTimeout() {
        return this.global.getRecalcTaskTimeout();
    }

    @Override
    public boolean isAutoLanguageDetection() {
        return this.global.isAutoLanguageDetection();
    }

    @Override
    public boolean isAutoUncoopWhenAlone() {
        return this.global.isAutoUncoopWhenAlone();
    }

    @Override
    public TopIslandMembersSorting getTopIslandMembersSorting() {
        return this.global.getTopIslandMembersSorting();
    }

    @Override
    public int getBossbarLimit() {
        return this.global.getBossbarLimit();
    }

    @Override
    public boolean getDeleteUnsafeWarps() {
        return this.global.getDeleteUnsafeWarps();
    }

    @Override
    public List<RespawnAction> getPlayerRespawn() {
        return this.global.getPlayerRespawn();
    }

    @Override
    public BigInteger getBlockCountsSaveThreshold() {
        return this.global.getBlockCountsSaveThreshold();
    }

    @Override
    public boolean isCountEntitiesAsBlocks() {
        return this.global.isCountEntitiesAsBlocks();
    }

    @Override
    public boolean getChatSigningSupport() {
        return this.global.getChatSigningSupport();
    }

    @Override
    public int getCommandsPerPage() {
        return this.global.getCommandsPerPage();
    }

    @Override
    public boolean isHelpOnInvalidCommand() {
        return this.global.isHelpOnInvalidCommand();
    }

    @Override
    public boolean isHelpOnNoPermission() {
        return this.global.isHelpOnNoPermission();
    }

    @Override
    public boolean isCacheSchematics() {
        return this.global.isCacheSchematics();
    }

    @Override
    @Deprecated
    public List<String> getInteractables() {
        List<String> interactables = new LinkedList<>();

        for (KeyCategory blockCategory : getBlockCategoriesMapping().getCategories()) {
            if (blockCategory instanceof FixedKeyCategory &&
                    blockCategory.getRequiredPrivilege(KeyCategory.Action.INTERACT) != null) {
                for (Key key : ((FixedKeyCategory) blockCategory).getKeys()) {
                    interactables.add(key.toString());
                }
            }
        }

        return interactables.isEmpty() ? Collections.emptyList() : interactables;
    }

    @Override
    @Deprecated
    public Interactables getInteractablesMap() {
        return this.interactables;
    }

    @Override
    @Deprecated
    public Map<String, KeySet> getEntityCategories() {
        Map<String, KeySet> categories = new HashMap<>();

        for (EntityCategory entityCategory : getEntityCategoriesMap().getCategories()) {
            categories.put(entityCategory.getName(), entityCategory.getEntities());
        }

        return categories.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(categories);
    }

    @Override
    @Deprecated
    public EntityCategories getEntityCategoriesMap() {
        return new LegacyEntityCategoriesSection(getEntityCategoriesMapping());
    }

    @Override
    public EntityCategoriesSection getEntityCategoriesMapping() {
        return this.global.getEntityCategoriesMapping();
    }

    @Override
    public BlockCategoriesSection getBlockCategoriesMapping() {
        return this.global.getBlockCategoriesMapping();
    }

    public void updateValue(String path, Object value) throws IOException {
        File file = new File(plugin.getDataFolder(), "config.yml");

        if (!file.exists()) {
            plugin.saveResource("config.yml", false);
        }

        CommentedConfiguration config = CommentedConfiguration.loadConfiguration(file);
        config.syncWithConfig(file, plugin.getResource("config.yml"), IGNORED_SECTIONS);

        config.set(path, value);

        config.save(file);

        try {
            loadContainerFromConfig(config);
        } catch (ManagerLoadException ex) {
            ManagerLoadException.handle(ex);
        }
    }

    private void loadContainerFromConfig(YamlConfiguration config) throws ManagerLoadException {
        SettingsContainer container = new SettingsContainer(plugin, config);
        this.global.setContainer(container);
        this.database.setContainer(container);
        this.defaultValues.setContainer(container);
        this.stackedBlocks.setContainer(container);
        this.islandRoles.setContainer(container);
        this.visitorsSign.setContainer(container);
        this.worlds.setContainer(container);
        this.spawn.setContainer(container);
        this.voidTeleport.setContainer(container);
        this.profiles.setContainer(container);
        this.islandNames.setContainer(container);
        this.afkIntegrations.setContainer(container);
        this.defaultContainers.setContainer(container);
        this.islandChests.setContainer(container);
        this.islandPreviews.setContainer(container);
        this.interactables.setContainer(container);
    }

    private boolean convertData(YamlConfiguration config) {
        boolean forceSave = false;

        if (config.isInt("default-hoppers-limit")) {
            config.set("default-limits", Collections.singletonList("HOPPER:" + config.getInt("default-hoppers-limit")));
            config.set("default-hoppers-limit", null);
        }
        if (config.isConfigurationSection("default-permissions")) {
            config.set("island-roles.guest.name", "Guest");
            config.set("island-roles.guest.permissions", config.getStringList("default-permissions.guest"));
            config.set("island-roles.ladder.member.name", "Member");
            config.set("island-roles.ladder.member.weight", 0);
            config.set("island-roles.ladder.member.permissions", config.getStringList("default-permissions.member"));
            config.set("island-roles.ladder.mod.name", "Moderator");
            config.set("island-roles.ladder.mod.weight", 1);
            config.set("island-roles.ladder.mod.permissions", config.getStringList("default-permissions.mod"));
            config.set("island-roles.ladder.admin.name", "Admin");
            config.set("island-roles.ladder.admin.weight", 2);
            config.set("island-roles.ladder.admin.permissions", config.getStringList("default-permissions.admin"));
            config.set("island-roles.ladder.leader.name", "Leader");
            config.set("island-roles.ladder.leader.weight", 3);
            config.set("island-roles.ladder.leader.permissions", config.getStringList("default-permissions.leader"));
            forceSave = true;
        }
        if (config.isString("spawn-location")) {
            config.set("spawn.location", config.getString("spawn-location"));
        }
        if (config.isBoolean("spawn-protection")) {
            config.set("spawn.protection", config.getBoolean("spawn-protection"));
        }
        if (config.getBoolean("spawn-pvp", false)) {
            config.set("spawn.settings", Collections.singletonList("PVP"));
        }
        if (config.isString("island-world")) {
            config.set("worlds.normal-world", config.getString("island-world"));
        }
        if (config.isString("welcome-sign-line")) {
            config.set("visitors-sign.line", config.getString("welcome-sign-line"));
        }
        if (config.isConfigurationSection("island-roles.ladder")) {
            for (String name : config.getConfigurationSection("island-roles.ladder").getKeys(false)) {
                if (!config.isInt("island-roles.ladder." + name + ".id")) {
                    config.set("island-roles.ladder." + name + ".id", config.getInt("island-roles.ladder." + name + ".weight"));
                    forceSave = true;
                }
            }
        }
        if (config.isInt("default-island-size")) {
            config.set("default-values.island-size", config.getInt("default-island-size"));
        }
        if (config.isList("default-limits")) {
            config.set("default-values.block-limits", config.getStringList("default-limits"));
        }
        if (config.isList("default-entity-limits")) {
            config.set("default-values.entity-limits", config.getStringList("default-entity-limits"));
        }
        if (config.isInt("default-warps-limit")) {
            config.set("default-values.warps-limit", config.getInt("default-warps-limit"));
        }
        if (config.isInt("default-team-limit")) {
            config.set("default-values.team-limit", config.getInt("default-team-limit"));
        }
        if (config.isInt("default-crop-growth")) {
            config.set("default-values.crop-growth", config.getInt("default-crop-growth"));
        }
        if (config.isInt("default-spawner-rates")) {
            config.set("default-values.spawner-rates", config.getInt("default-spawner-rates"));
        }
        if (config.isInt("default-mob-drops")) {
            config.set("default-values.mob-drops", config.getInt("default-mob-drops"));
        }
        if (config.isInt("default-island-height")) {
            config.set("islands-height", config.getInt("default-island-height"));
        }
        if (config.isConfigurationSection("starter-chest")) {
            config.set("default-containers.enabled", config.getBoolean("starter-chest.enabled"));
            config.set("default-containers.containers.chest", config.getConfigurationSection("starter-chest.contents"));
            forceSave = true;
        }
        if (config.isList("default-generator")) {
            config.set("default-values.generator", config.getStringList("default-generator"));
        }
        if (config.isBoolean("void-teleport")) {
            boolean voidTeleport = config.getBoolean("void-teleport");
            config.set("void-teleport.members", voidTeleport);
            config.set("void-teleport.visitors", voidTeleport);
        }
        if (config.isBoolean("sync-worth")) {
            config.set("sync-worth", config.getBoolean("sync-worth") ? "BUY" : "NONE");
        }
        if (config.isBoolean("worlds.nether-world")) {
            config.set("worlds.nether.enabled", config.getBoolean("worlds.nether-world"));
            config.set("worlds.nether-world", null);
        }
        if (config.isBoolean("worlds.nether-unlock")) {
            config.set("worlds.nether.unlock", config.getBoolean("worlds.nether-unlock"));
            config.set("worlds.nether-unlock", null);
        }
        if (config.isBoolean("worlds.end-world")) {
            config.set("worlds.end.enabled", config.getBoolean("worlds.end-world"));
            config.set("worlds.end-world", null);
        }
        if (config.isBoolean("worlds.end-unlock")) {
            config.set("worlds.end.unlock", config.getBoolean("worlds.end-unlock"));
            config.set("worlds.end-unlock", null);
        }
        if (config.isString("worlds.normal-world")) {
            config.set("worlds.world-name", config.getString("worlds.normal-world"));
            config.set("worlds.normal-world", null);
        }
        if (config.isBoolean("worlds.end.dragon-fight")) {
            config.set("worlds.end.dragon-fight.enabled", config.getBoolean("worlds.end.dragon-fight"));
        }
        if (!config.isConfigurationSection("default-values.island-effects") && !config.isList("default-values.island-effects")) {
            config.createSection("default-values.island-effects");
        }
        if (config.isInt("disband-count")) {
            config.set("default-disband-count", config.getInt("disband-count") == 0 ? -1 : config.getInt("disband-count"));
            config.set("disband-count", null);
        }
        if (config.isBoolean("clear-on-join")) {
            if (config.getBoolean("clear-on-join")) {
                config.set("clear-on-join", Arrays.asList("ENDER_CHEST", "INVENTORY"));
            } else {
                config.set("clear-on-join", Collections.emptyList());
            }
        }
        if (config.isBoolean("disband-inventory-clear")) {
            if (config.getBoolean("disband-inventory-clear")) {
                config.set("clear-on-disband", Arrays.asList("ENDER_CHEST", "INVENTORY"));
            } else {
                config.set("clear-on-disband", Collections.emptyList());
            }
            config.set("disband-inventory-clear", null);
        }
        if (config.isConfigurationSection("preview-islands")) {
            config.set("island-previews.locations", config.getConfigurationSection("preview-islands"));
            config.set("preview-islands", null);
            forceSave = true;
        }
        if (config.get("protected-message-delay") instanceof Number) {
            long delay = config.getLong("protected-message-delay") * 50;
            config.set("message-delays.ISLAND_PROTECTED", delay);
            config.set("message-delays.ISLAND_PROTECTED_OPPED", delay);
            config.set("message-delays.SPAWN_PROTECTED", delay);
            config.set("message-delays.SPAWN_PROTECTED_OPPED", delay);
            config.set("protected-message-delay", null);
            forceSave = true;
        }
        if (config.get("island-level-formula") != null) {
            config.set("block-level-formula", config.getString("island-level-formula"));
            config.set("island-level-formula", null);
        }
        if (!config.isConfigurationSection("worlds.dimensions")) {
            config.set("worlds.dimensions.normal", config.getConfigurationSection("worlds.normal"));
            config.set("worlds.dimensions.normal.environment", "NORMAL");
            config.set("worlds.dimensions.normal.portals.NETHER", "nether");
            config.set("worlds.dimensions.normal.portals.ENDER", "the_end");
            config.set("worlds.normal", null);
            config.set("worlds.dimensions.nether", config.getConfigurationSection("worlds.nether"));
            config.set("worlds.dimensions.nether.environment", "NETHER");
            config.set("worlds.dimensions.nether.portals.NETHER", "normal");
            config.set("worlds.dimensions.nether.portals.ENDER", "the_end");
            config.set("worlds.nether", null);
            config.set("worlds.dimensions.the_end", config.getConfigurationSection("worlds.end"));
            config.set("worlds.dimensions.the_end.environment", "THE_END");
            config.set("worlds.dimensions.the_end.portals.NETHER", "nether");
            config.set("worlds.dimensions.the_end.portals.ENDER", "normal");
            config.set("worlds.end", null);
            forceSave = true;
        }
        if (convertListToSection(config, "default-values.block-limits")) {
            forceSave = true;
        }
        if (convertListToSection(config, "default-values.entity-limits")) {
            forceSave = true;
        }
        if (convertListToSection(config, "default-values.island-effects")) {
            forceSave = true;
        }
        if (convertListToSection(config, "default-values.role-limits")) {
            forceSave = true;
        }
        if (convertListToSection(config, "stacked-blocks.limits")) {
            forceSave = true;
        }
        if (convertListToSection(config, "default-placeholders")) {
            forceSave = true;
        }
        if (config.isList("default-values.generator")) {
            String defaultDimension = config.getString("worlds.default-world");

            config.set("default-values.generator." + defaultDimension, config.get("default-values.generator"));

            if (convertListToSection(config, "default-values.generator." + defaultDimension)) {
                forceSave = true;
            }
        }
        if (config.isConfigurationSection("default-values.generator")) {
            for (String dimension : config.getConfigurationSection("default-values.generator").getKeys(false)) {
                if (convertListToSection(config, "default-values.generator." + dimension)) {
                    forceSave = true;
                }
            }
        }
        if (!config.getString("sync-worth", "NONE").equalsIgnoreCase("NONE") && !config.isString("prices-provider")) {
            config.set("prices-provider", "ShopGUIPlus");
        }

        return forceSave;
    }

    private boolean convertListToSection(YamlConfiguration config, String path) {
        if (!config.isList(path)) {
            return false;
        }

        List<String> list = config.getStringList(path);
        config.createSection(path);

        for (String line : list) {
            String[] sections = line.split(":");

            String key;
            String value;
            if (sections.length == 2) {
                key = sections[0];
                value = sections[1];
            } else if (sections.length == 3) {
                key = sections[0] + ":" + sections[1];
                value = sections[2];
            } else {
                Log.warnFromFile("config.yml", "Cannot convert line '", line, "' into key and value, skipping...");
                continue;
            }

            try {
                config.set(path + "." + key, Integer.parseInt(value));
            } catch (NumberFormatException e) {
                config.set(path + "." + key, value);
            }
        }

        return true;
    }

    private boolean convertEntityCategories(SuperiorSkyblockPlugin plugin, YamlConfiguration config) {
        if (!config.isConfigurationSection("entity-categories")) {
            return false;
        }

        File entityCategoriesFile = new File(plugin.getDataFolder(), "entity-categories.yml");

        if (!entityCategoriesFile.exists()) {
            plugin.saveResource("entity-categories.yml", false);
        }

        CommentedConfiguration entityCategoriesConfig = CommentedConfiguration.loadConfiguration(entityCategoriesFile);

        for (String categoryName : config.getConfigurationSection("entity-categories").getKeys(false)) {
            List<String> entities = config.getStringList("entity-categories." + categoryName);

            if (!entities.isEmpty()) {
                categoryName = categoryName.toUpperCase(Locale.ENGLISH);
                entityCategoriesConfig.set("custom-categories." + categoryName + ".entities", entities);
                entityCategoriesConfig.set("custom-categories." + categoryName + ".actions.SPAWN", categoryName + "_SPAWN");
                entityCategoriesConfig.set("custom-categories." + categoryName + ".actions.DAMAGE", categoryName + "_DAMAGE");
                entityCategoriesConfig.set("custom-categories." + categoryName + ".actions.SPAWNER_SPAWN", "SPAWNER_" + categoryName + "_SPAWN");
                entityCategoriesConfig.set("custom-categories." + categoryName + ".actions.NATURAL_SPAWN", "NATURAL_" + categoryName + "_SPAWN");
            }
        }

        try {
            entityCategoriesConfig.save(entityCategoriesFile);
            config.set("entity-categories", null);
        } catch (Exception error) {
            Log.errorFromFile(error, entityCategoriesFile.getName(), "An unexpected error occurred while saving file:");
        }

        return true;
    }

    private void convertInteractablesData(SuperiorSkyblockPlugin plugin) {
        File interactablesFile = new File(plugin.getDataFolder(), "interactables.yml");

        if (!interactablesFile.exists()) {
            return;
        }

        CommentedConfiguration interactablesConfig = CommentedConfiguration.loadConfiguration(interactablesFile);

        if (interactablesConfig.getKeys(false).size() != 1 || !interactablesConfig.isList("interactables")) {
            return;
        }

        // noinspection deprecation
        InteractablesSection.convertInteractables(interactablesConfig);

        try {
            interactablesConfig.save(interactablesFile);
        } catch (Exception error) {
            Log.errorFromFile(error, interactablesFile.getName(), "An unexpected error occurred while saving file:");
        }
    }

    private boolean convertBankModule(SuperiorSkyblockPlugin plugin, YamlConfiguration mainConfig) {
        File file = new File(plugin.getDataFolder(), "modules/bank/config.yml");

        if (!file.exists()) {
            plugin.saveResource("modules/bank/config.yml", false);
        }

        CommentedConfiguration bankConfig = CommentedConfiguration.loadConfiguration(file);

        // Do not overwrite a module config that failed to load (e.g. a YAML syntax error).
        // The old values stay in config.yml, so they are moved once the file is fixed.
        if (bankConfig.hasFailed()) {
            return false;
        }

        boolean forceSave = false;

        // The value might have been entered as an integer, so we cannot use isDouble().
        if (mainConfig.get("bank-worth-rate") != null) {
            bankConfig.set("bank-worth-rate", mainConfig.getDouble("bank-worth-rate"));
            mainConfig.set("bank-worth-rate", null);
            forceSave = true;
        }

        // The value might have been entered as an integer, so we cannot use isDouble().
        if (mainConfig.get("disband-refund") != null) {
            bankConfig.set("disband-refund", mainConfig.getDouble("disband-refund"));
            mainConfig.set("disband-refund", null);
            forceSave = true;
        }

        if (mainConfig.isBoolean("bank-logs")) {
            bankConfig.set("bank-logs", mainConfig.getBoolean("bank-logs"));
            mainConfig.set("bank-logs", null);
            forceSave = true;
        }

        if (mainConfig.isBoolean("cache-logs")) {
            bankConfig.set("cache-logs", mainConfig.getBoolean("cache-logs"));
            mainConfig.set("cache-logs", null);
            forceSave = true;
        }

        if (mainConfig.isConfigurationSection("bank-interest")) {
            bankConfig.set("bank-interest", mainConfig.getConfigurationSection("bank-interest"));
            mainConfig.set("bank-interest", null);
            forceSave = true;
        }

        if (forceSave) {
            try {
                bankConfig.save(file);
            } catch (Exception error) {
                Log.errorFromFile(error, file, "An unexpected error occurred while saving file:");
            }
        }

        return forceSave;
    }

    private boolean convertGeneratorsModule(SuperiorSkyblockPlugin plugin, YamlConfiguration mainConfig) {
        File file = new File(plugin.getDataFolder(), "modules/generators/config.yml");

        if (!file.exists()) {
            plugin.saveResource("modules/generators/config.yml", false);
        }

        CommentedConfiguration generatorsConfig = CommentedConfiguration.loadConfiguration(file);

        // Do not overwrite a module config that failed to load (e.g. a YAML syntax error).
        // The old values stay in config.yml, so they are moved once the file is fixed.
        if (generatorsConfig.hasFailed()) {
            return false;
        }

        boolean forceSave = false;

        if (mainConfig.isBoolean("generators")) {
            generatorsConfig.set("enabled", mainConfig.getBoolean("generators"));
            mainConfig.set("generators", null);
            forceSave = true;
        }

        if (forceSave) {
            try {
                generatorsConfig.save(file);
            } catch (Exception error) {
                Log.errorFromFile(error, file, "An unexpected error occurred while saving file:");
            }
        }

        return forceSave;
    }

    private boolean convertUpgradesModule(SuperiorSkyblockPlugin plugin, YamlConfiguration mainConfig) {
        File file = new File(plugin.getDataFolder(), "modules/upgrades/config.yml");

        if (!file.exists()) {
            plugin.saveResource("modules/upgrades/config.yml", false);
        }

        CommentedConfiguration upgradesConfig = CommentedConfiguration.loadConfiguration(file);

        // Do not overwrite a module config that failed to load (e.g. a YAML syntax error).
        // The old values stay in config.yml, so they are moved once the file is fixed.
        if (upgradesConfig.hasFailed()) {
            return false;
        }

        boolean forceSave = false;

        if (!upgradesConfig.isConfigurationSection("crop-growth")) {
            upgradesConfig.set("crop-growth.enabled", upgradesConfig.getBoolean("crop-growth", true));
            forceSave = true;
        }

        if (mainConfig.isList("crops-to-grow")) {
            List<?> cropsToGrow = mainConfig.getList("crops-to-grow");
            // An empty crops-to-grow list used to mean no crops are affected.
            // An empty whitelist now means all crops, so keep the old behaviour by disabling the upgrade.
            if (cropsToGrow.isEmpty())
                upgradesConfig.set("crop-growth.enabled", false);
            upgradesConfig.set("crop-growth.whitelisted-crops", cropsToGrow);
            mainConfig.set("crops-to-grow", null);
            forceSave = true;
        }

        if (mainConfig.get("crops-interval") != null) {
            upgradesConfig.set("crop-growth.interval", mainConfig.getInt("crops-interval", 5));
            mainConfig.set("crops-interval", null);
            forceSave = true;
        }

        if (!upgradesConfig.isConfigurationSection("mob-drops")) {
            upgradesConfig.set("mob-drops.enabled", upgradesConfig.getBoolean("mob-drops", true));
            forceSave = true;
        }

        if (mainConfig.get("drops-upgrade-players-multiply") != null) {
            upgradesConfig.set("mob-drops.only-player-kills", mainConfig.getBoolean("drops-upgrade-players-multiply", false));
            mainConfig.set("drops-upgrade-players-multiply", null);
            forceSave = true;
        }

        if (forceSave) {
            try {
                upgradesConfig.save(file);
            } catch (Exception error) {
                Log.errorFromFile(error, file, "An unexpected error occurred while saving file:");
            }
        }

        return forceSave;
    }

    private boolean convertBlockCategories(SuperiorSkyblockPlugin plugin, YamlConfiguration config) {
        File interactablesFile = new File(plugin.getDataFolder(), "interactables.yml");
        File blockCategoriesFile = new File(plugin.getDataFolder(), "block-categories.yml");

        if (blockCategoriesFile.exists()) {
            return false;
        }

        YamlConfiguration interactablesConfig;

        if (interactablesFile.exists()) {
            interactablesConfig = CommentedConfiguration.loadConfiguration(interactablesFile);
        } else if (config.isList("interactables")) {
            interactablesConfig = new YamlConfiguration();
            interactablesConfig.set("interactables", config.getStringList("interactables"));
            // noinspection deprecation
            InteractablesSection.convertInteractables(interactablesConfig);
        } else if (config.isList("valuable-blocks")) {
            interactablesConfig = new YamlConfiguration();
        } else {
            return false;
        }

        CommentedConfiguration blockCategoriesConfig = CommentedConfiguration.loadConfiguration(plugin.getResource("block-categories.yml"));

        ConfigurationSection customCategories = blockCategoriesConfig.getConfigurationSection("custom-categories");

        if (customCategories == null) {
            customCategories = blockCategoriesConfig.createSection("custom-categories");
        }

        if (!interactablesConfig.getKeys(false).isEmpty()) {
            for (String categoryName : customCategories.getKeys(false)) {
                if (customCategories.isList(categoryName + ".blocks")) {
                    customCategories.set(categoryName + ".blocks", null);
                }
            }
        }

        if (config.isList("valuable-blocks")) {
            customCategories.set("VALUABLE_BLOCKS.blocks", config.getStringList("valuable-blocks"));
            customCategories.set("VALUABLE_BLOCKS.actions.BREAK", "VALUABLE_BREAK");
        }

        for (String islandPrivilegeName : interactablesConfig.getKeys(false)) {
            customCategories.set(islandPrivilegeName + ".blocks", interactablesConfig.getStringList(islandPrivilegeName));
            customCategories.set(islandPrivilegeName + ".actions.INTERACT", islandPrivilegeName);

            if (islandPrivilegeName.equalsIgnoreCase("SPAWNER_BREAK")) {
                customCategories.set(islandPrivilegeName + ".actions.BREAK", islandPrivilegeName);
            }
        }

        for (String categoryName : customCategories.getKeys(false)) {
            if (!customCategories.isList(categoryName + ".blocks")) {
                blockCategoriesConfig.set("custom-categories." + categoryName, null);
            }
        }

        try {
            blockCategoriesConfig.save(blockCategoriesFile);

            if (interactablesFile.exists() && !interactablesFile.renameTo(new File(plugin.getDataFolder(), "interactables.yml.old"))) {
                Log.warnFromFile(interactablesFile.getName(), "Could not rename the file to interactables.yml.old");
            }

            config.set("interactables", null);
            config.set("valuable-blocks", null);
        } catch (Exception error) {
            Log.errorFromFile(error, blockCategoriesFile.getName(), "An unexpected error occurred while saving file:");
        }

        return true;
    }

    @Nullable
    private UpgradesModule.Configuration getUpgradesConfiguration() {
        // The upgrades module is not initialized before it is registered, or if its initialization failed.
        return BuiltinModules.UPGRADES.isInitialized() ? BuiltinModules.UPGRADES.getConfiguration() : null;
    }

}
