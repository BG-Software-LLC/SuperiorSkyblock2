package com.bgsoftware.superiorskyblock.config;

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
import com.bgsoftware.superiorskyblock.config.section.SpawnSection;
import com.bgsoftware.superiorskyblock.config.section.StackedBlocksSection;
import com.bgsoftware.superiorskyblock.config.section.VisitorsSignSection;
import com.bgsoftware.superiorskyblock.config.section.VoidTeleportSection;
import com.bgsoftware.superiorskyblock.config.section.WorldsSection;
import com.bgsoftware.superiorskyblock.core.Manager;
import com.bgsoftware.superiorskyblock.core.errors.ManagerLoadException;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.key.category.FixedKeyCategory;
import com.bgsoftware.superiorskyblock.core.logging.Log;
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

        CommentedConfiguration cfg = CommentedConfiguration.loadConfiguration(file);

        boolean shouldSaveFile = convertData(cfg);

        if (convertEntityCategories(plugin, cfg)) {
            shouldSaveFile = true;
        }

        convertInteractablesData(plugin);

        if (convertBlockCategories(plugin, cfg)) {
            shouldSaveFile = true;
        }

        if (shouldSaveFile) {
            try {
                cfg.save(file);
            } catch (Exception error) {
                Log.error(error, file, "An unexpected error occurred while loading config file:");
            }
        }

        try {
            cfg.syncWithConfig(file, plugin.getResource("config.yml"), IGNORED_SECTIONS);
        } catch (Exception error) {
            Log.error(error, file, "An unexpected error occurred while loading config file:");
        }

        loadContainerFromConfig(cfg);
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
    public List<String> getCropsToGrow() {
        return this.global.getCropsToGrow();
    }

    @Override
    public int getCropsInterval() {
        return this.global.getCropsInterval();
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
    public boolean isDropsUpgradePlayersMultiply() {
        return this.global.isDropsUpgradePlayersMultiply();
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

        if (!file.exists())
            plugin.saveResource("config.yml", false);

        CommentedConfiguration cfg = CommentedConfiguration.loadConfiguration(file);
        cfg.syncWithConfig(file, plugin.getResource("config.yml"), IGNORED_SECTIONS);

        cfg.set(path, value);

        cfg.save(file);

        try {
            loadContainerFromConfig(cfg);
        } catch (ManagerLoadException ex) {
            ManagerLoadException.handle(ex);
        }
    }

    private void loadContainerFromConfig(YamlConfiguration cfg) throws ManagerLoadException {
        SettingsContainer container = new SettingsContainer(plugin, cfg);
        this.global.setContainer(container);
        this.database.setContainer(container);
        this.defaultValues.setContainer(container);
        this.stackedBlocks.setContainer(container);
        this.islandRoles.setContainer(container);
        this.visitorsSign.setContainer(container);
        this.worlds.setContainer(container);
        this.spawn.setContainer(container);
        this.voidTeleport.setContainer(container);
        this.islandNames.setContainer(container);
        this.afkIntegrations.setContainer(container);
        this.defaultContainers.setContainer(container);
        this.islandChests.setContainer(container);
        this.islandPreviews.setContainer(container);
        this.interactables.setContainer(container);

        PluginEventsFactory.callSettingsUpdateEvent();
    }

    private boolean convertData(YamlConfiguration cfg) {
        boolean forceSave = false;

        if (cfg.isInt("default-hoppers-limit")) {
            cfg.set("default-limits", Collections.singletonList("HOPPER:" + cfg.getInt("default-hoppers-limit")));
            cfg.set("default-hoppers-limit", null);
        }
        if (cfg.isConfigurationSection("default-permissions")) {
            cfg.set("island-roles.guest.name", "Guest");
            cfg.set("island-roles.guest.permissions", cfg.getStringList("default-permissions.guest"));
            cfg.set("island-roles.ladder.member.name", "Member");
            cfg.set("island-roles.ladder.member.weight", 0);
            cfg.set("island-roles.ladder.member.permissions", cfg.getStringList("default-permissions.member"));
            cfg.set("island-roles.ladder.mod.name", "Moderator");
            cfg.set("island-roles.ladder.mod.weight", 1);
            cfg.set("island-roles.ladder.mod.permissions", cfg.getStringList("default-permissions.mod"));
            cfg.set("island-roles.ladder.admin.name", "Admin");
            cfg.set("island-roles.ladder.admin.weight", 2);
            cfg.set("island-roles.ladder.admin.permissions", cfg.getStringList("default-permissions.admin"));
            cfg.set("island-roles.ladder.leader.name", "Leader");
            cfg.set("island-roles.ladder.leader.weight", 3);
            cfg.set("island-roles.ladder.leader.permissions", cfg.getStringList("default-permissions.leader"));
            forceSave = true;
        }
        if (cfg.isString("spawn-location")) {
            cfg.set("spawn.location", cfg.getString("spawn-location"));
        }
        if (cfg.isBoolean("spawn-protection")) {
            cfg.set("spawn.protection", cfg.getBoolean("spawn-protection"));
        }
        if (cfg.getBoolean("spawn-pvp", false)) {
            cfg.set("spawn.settings", Collections.singletonList("PVP"));
        }
        if (cfg.isString("island-world")) {
            cfg.set("worlds.normal-world", cfg.getString("island-world"));
        }
        if (cfg.isString("welcome-sign-line")) {
            cfg.set("visitors-sign.line", cfg.getString("welcome-sign-line"));
        }
        if (cfg.isConfigurationSection("island-roles.ladder")) {
            for (String name : cfg.getConfigurationSection("island-roles.ladder").getKeys(false)) {
                if (!cfg.isInt("island-roles.ladder." + name + ".id")) {
                    cfg.set("island-roles.ladder." + name + ".id", cfg.getInt("island-roles.ladder." + name + ".weight"));
                    forceSave = true;
                }
            }
        }
        if (cfg.isInt("default-island-size")) {
            cfg.set("default-values.island-size", cfg.getInt("default-island-size"));
        }
        if (cfg.isList("default-limits")) {
            cfg.set("default-values.block-limits", cfg.getStringList("default-limits"));
        }
        if (cfg.isList("default-entity-limits")) {
            cfg.set("default-values.entity-limits", cfg.getStringList("default-entity-limits"));
        }
        if (cfg.isInt("default-warps-limit")) {
            cfg.set("default-values.warps-limit", cfg.getInt("default-warps-limit"));
        }
        if (cfg.isInt("default-team-limit")) {
            cfg.set("default-values.team-limit", cfg.getInt("default-team-limit"));
        }
        if (cfg.isInt("default-crop-growth")) {
            cfg.set("default-values.crop-growth", cfg.getInt("default-crop-growth"));
        }
        if (cfg.isInt("default-spawner-rates")) {
            cfg.set("default-values.spawner-rates", cfg.getInt("default-spawner-rates"));
        }
        if (cfg.isInt("default-mob-drops")) {
            cfg.set("default-values.mob-drops", cfg.getInt("default-mob-drops"));
        }
        if (cfg.isInt("default-island-height")) {
            cfg.set("islands-height", cfg.getInt("default-island-height"));
        }
        if (cfg.isConfigurationSection("starter-chest")) {
            cfg.set("default-containers.enabled", cfg.getBoolean("starter-chest.enabled"));
            cfg.set("default-containers.containers.chest", cfg.getConfigurationSection("starter-chest.contents"));
            forceSave = true;
        }
        if (cfg.isList("default-generator")) {
            cfg.set("default-values.generator", cfg.getStringList("default-generator"));
        }
        if (cfg.isBoolean("void-teleport")) {
            boolean voidTeleport = cfg.getBoolean("void-teleport");
            cfg.set("void-teleport.members", voidTeleport);
            cfg.set("void-teleport.visitors", voidTeleport);
        }
        if (cfg.isBoolean("sync-worth")) {
            cfg.set("sync-worth", cfg.getBoolean("sync-worth") ? "BUY" : "NONE");
        }
        if (cfg.isBoolean("worlds.nether-world")) {
            cfg.set("worlds.nether.enabled", cfg.getBoolean("worlds.nether-world"));
            cfg.set("worlds.nether-world", null);
        }
        if (cfg.isBoolean("worlds.nether-unlock")) {
            cfg.set("worlds.nether.unlock", cfg.getBoolean("worlds.nether-unlock"));
            cfg.set("worlds.nether-unlock", null);
        }
        if (cfg.isBoolean("worlds.end-world")) {
            cfg.set("worlds.end.enabled", cfg.getBoolean("worlds.end-world"));
            cfg.set("worlds.end-world", null);
        }
        if (cfg.isBoolean("worlds.end-unlock")) {
            cfg.set("worlds.end.unlock", cfg.getBoolean("worlds.end-unlock"));
            cfg.set("worlds.end-unlock", null);
        }
        if (cfg.isString("worlds.normal-world")) {
            cfg.set("worlds.world-name", cfg.getString("worlds.normal-world"));
            cfg.set("worlds.normal-world", null);
        }
        if (cfg.isBoolean("worlds.end.dragon-fight")) {
            cfg.set("worlds.end.dragon-fight.enabled", cfg.getBoolean("worlds.end.dragon-fight"));
        }
        if (!cfg.isConfigurationSection("default-values.island-effects") && !cfg.isList("default-values.island-effects")) {
            cfg.createSection("default-values.island-effects");
        }
        if (cfg.isInt("disband-count")) {
            cfg.set("default-disband-count", cfg.getInt("disband-count") == 0 ? -1 : cfg.getInt("disband-count"));
            cfg.set("disband-count", null);
        }
        if (cfg.isBoolean("clear-on-join")) {
            if (cfg.getBoolean("clear-on-join")) {
                cfg.set("clear-on-join", Arrays.asList("ENDER_CHEST", "INVENTORY"));
            } else {
                cfg.set("clear-on-join", Collections.emptyList());
            }
        }
        if (cfg.isBoolean("disband-inventory-clear")) {
            if (cfg.getBoolean("disband-inventory-clear")) {
                cfg.set("clear-on-disband", Arrays.asList("ENDER_CHEST", "INVENTORY"));
            } else {
                cfg.set("clear-on-disband", Collections.emptyList());
            }
            cfg.set("disband-inventory-clear", null);
        }
        if (cfg.isConfigurationSection("preview-islands")) {
            cfg.set("island-previews.locations", cfg.getConfigurationSection("preview-islands"));
            cfg.set("preview-islands", null);
            forceSave = true;
        }
        if (cfg.get("protected-message-delay") instanceof Number) {
            long delay = cfg.getLong("protected-message-delay") * 50;
            cfg.set("message-delays.ISLAND_PROTECTED", delay);
            cfg.set("message-delays.ISLAND_PROTECTED_OPPED", delay);
            cfg.set("message-delays.SPAWN_PROTECTED", delay);
            cfg.set("message-delays.SPAWN_PROTECTED_OPPED", delay);
            cfg.set("protected-message-delay", null);
            forceSave = true;
        }
        if (cfg.get("island-level-formula") != null) {
            cfg.set("block-level-formula", cfg.getString("island-level-formula"));
            cfg.set("island-level-formula", null);
        }
        if (!cfg.isConfigurationSection("worlds.dimensions")) {
            cfg.set("worlds.dimensions.normal", cfg.getConfigurationSection("worlds.normal"));
            cfg.set("worlds.dimensions.normal.environment", "NORMAL");
            cfg.set("worlds.dimensions.normal.portals.NETHER", "nether");
            cfg.set("worlds.dimensions.normal.portals.ENDER", "the_end");
            cfg.set("worlds.normal", null);
            cfg.set("worlds.dimensions.nether", cfg.getConfigurationSection("worlds.nether"));
            cfg.set("worlds.dimensions.nether.environment", "NETHER");
            cfg.set("worlds.dimensions.nether.portals.NETHER", "normal");
            cfg.set("worlds.dimensions.nether.portals.ENDER", "the_end");
            cfg.set("worlds.nether", null);
            cfg.set("worlds.dimensions.the_end", cfg.getConfigurationSection("worlds.end"));
            cfg.set("worlds.dimensions.the_end.environment", "THE_END");
            cfg.set("worlds.dimensions.the_end.portals.NETHER", "nether");
            cfg.set("worlds.dimensions.the_end.portals.ENDER", "normal");
            cfg.set("worlds.end", null);
            forceSave = true;
        }
        if (convertListToSection(cfg, "default-values.block-limits")) {
            forceSave = true;
        }
        if (convertListToSection(cfg, "default-values.entity-limits")) {
            forceSave = true;
        }
        if (convertListToSection(cfg, "default-values.island-effects")) {
            forceSave = true;
        }
        if (convertListToSection(cfg, "default-values.role-limits")) {
            forceSave = true;
        }
        if (convertListToSection(cfg, "stacked-blocks.limits")) {
            forceSave = true;
        }
        if (convertListToSection(cfg, "default-placeholders")) {
            forceSave = true;
        }
        if (cfg.isList("default-values.generator")) {
            String defaultDimension = cfg.getString("worlds.default-world");

            cfg.set("default-values.generator." + defaultDimension, cfg.get("default-values.generator"));

            if (convertListToSection(cfg, "default-values.generator." + defaultDimension)) {
                forceSave = true;
            }
        }
        if (cfg.isConfigurationSection("default-values.generator")) {
            for (String dimension : cfg.getConfigurationSection("default-values.generator").getKeys(false)) {
                if (convertListToSection(cfg, "default-values.generator." + dimension)) {
                    forceSave = true;
                }
            }
        }
        if (!cfg.getString("sync-worth", "NONE").equalsIgnoreCase("NONE") && !cfg.isString("prices-provider")) {
            cfg.set("prices-provider", "ShopGUIPlus");
        }

        return forceSave;
    }

    private boolean convertListToSection(YamlConfiguration cfg, String path) {
        if (cfg.isList(path)) {
            List<String> list = cfg.getStringList(path);

            cfg.createSection(path);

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
                    cfg.set(path + "." + key, Integer.parseInt(value));
                } catch (NumberFormatException e) {
                    cfg.set(path + "." + key, value);
                }
            }

            return true;
        }

        return false;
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

}
