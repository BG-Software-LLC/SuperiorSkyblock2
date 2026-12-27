package com.bgsoftware.superiorskyblock.api.config;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.entity.EntityCategory;
import com.bgsoftware.superiorskyblock.api.enums.TopIslandMembersSorting;
import com.bgsoftware.superiorskyblock.api.handlers.BlockValuesManager;
import com.bgsoftware.superiorskyblock.api.island.IslandPrivilege;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.key.KeySet;
import com.bgsoftware.superiorskyblock.api.objects.Pair;
import com.bgsoftware.superiorskyblock.api.player.inventory.ClearAction;
import com.bgsoftware.superiorskyblock.api.player.respawn.RespawnAction;
import com.bgsoftware.superiorskyblock.api.world.Dimension;
import com.bgsoftware.superiorskyblock.api.wrappers.BlockOffset;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.PortalType;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.potion.PotionEffectType;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface SettingsManager {

    /**
     * The amount of time between auto-calculations that the plugin runs.
     * If set to 0, it means the task is disabled.
     * Config path: calc-interval
     */
    long getCalcInterval();

    /**
     * All settings related to the database of the plugin.
     * Config path: database
     */
    Database getDatabase();

    /**
     * The main command of the plugin.
     * Aliases can be added by adding "," after the command name, and split them using ",".
     * Config path: island-command
     */
    String getIslandCommand();

    /**
     * The maximum island size.
     * Config path: max-island-size
     */
    int getMaxIslandSize();

    /**
     * All the default values for new islands that are created.
     * Config path: default-values
     */
    DefaultValues getDefaultValues();

    /**
     * The default height islands will generate.
     * Config path: islands-height
     */
    int getIslandHeight();

    /**
     * Whether world borders are enabled for islands or not.
     * Config path: world-borders
     */
    boolean isWorldBorders();

    /**
     * All settings related to the stacked-blocks system of the plugin.
     * Config path: stacked-blocks
     */
    StackedBlocks getStackedBlocks();

    /**
     * The formula used to calculate a block's level when it has a worth defined but no level specified.
     * The formula can contain a placeholder: `{}`, which is replaced with the block worth.
     * Config path: block-level-formula
     */
    String getIslandLevelFormula();

    /**
     * Whether island levels should be rounded or not.
     * Config path: rounded-island-level
     */
    boolean isRoundedIslandLevels();

    /**
     * The rounding mode used for the island level when rounded-island-level feature is enabled.
     * Config path: island-level-rounding-mode
     */
    RoundingMode getIslandLevelRoundingMode();

    /**
     * Whether to automatic track block counts when players place and break blocks.
     * Config path: auto-blocks-tracking
     */
    boolean isAutoBlocksTracking();

    /**
     * The default island-top sorting type.
     * Config path: island-top-order
     */
    String getIslandTopOrder();

    /**
     * The default global-warps sorting type.
     * Config path: global-warps-order
     */
    String getGlobalWarpsOrder();

    /**
     * Whether coop members are enabled.
     * Config path: coop-members
     */
    boolean isCoopMembers();

    /**
     * Should players be able to edit island privileges for other players?
     * Config path: edit-player-permissions
     */
    boolean isEditPlayerPermissions();

    /**
     * All settings related to the island-roles.
     * Config path: island-roles
     */
    IslandRoles getIslandRoles();

    /**
     * The line that determines if a sign is created as an island warp.
     * Config path: sign-warp-line
     */
    String getSignWarpLine();

    /**
     * The lines to be set for warp signs.
     * Config path: sign-warp
     */
    List<String> getSignWarp();

    /**
     * All settings related to the visitors-sign.
     * Config path: visitors-sign
     */
    VisitorsSign getVisitorsSign();

    /**
     * All settings related to the worlds of the plugin.
     * Config path: worlds
     */
    Worlds getWorlds();

    /**
     * All settings related to the spawn island.
     * Config path: spawn
     */
    Spawn getSpawn();

    /**
     * A list of permissions players will have in the islands world, outside of islands.
     * Config path: world-permissions
     */
    Collection<String> getWorldPermissions();

    /**
     * All settings related to the void teleportation.
     * Config path: void-teleport
     */
    VoidTeleport getVoidTeleport();

    /**
     * All settings related to the profiles of players, used when NovaProfil is installed.
     * Config path: profiles
     */
    Profiles getProfiles();

    /**
     * Get all the safe blocks.
     */
    Collection<Key> getSafeBlocks();

    /**
     * Whether visitors should take damage on islands or not.
     * Config path: visitors-damage
     */
    boolean isVisitorsDamage();

    /**
     * Whether coop players should take damage on islands or not.
     * Config-path: coop-damage
     */
    boolean isCoopDamage();

    /**
     * The default number of disbands players receive when they first join the server.
     * If -1, then the disbands limit is disabled.
     * Config-path: default-disband-count
     */
    int getDisbandCount();

    /**
     * Whether the members list shown in island top should include the leader or not.
     * Config-path: island-top-include-leader
     */
    boolean isIslandTopIncludeLeader();

    /**
     * Default placeholders to be returned when no island exists.
     * Config-path: default-placeholders
     */
    Map<String, String> getDefaultPlaceholders();

    /**
     * Whether confirmation menu should be opened before banning a player from an island or not.
     * Config-path: ban-confirm
     */
    boolean isBanConfirm();

    /**
     * Whether confirmation menu should be opened before disbanding an island or not.
     * Config-path: disband-confirm
     */
    boolean isDisbandConfirm();

    /**
     * Whether confirmation menu should be opened before kicking an island member from an island or not.
     * Config-path: kick-confirm
     */
    boolean isKickConfirm();

    /**
     * Whether confirmation menu should be opened before leaving an island or not.
     * Config-path: leave-confirm
     */
    boolean isLeaveConfirm();

    /**
     * Whether confirmation menu should be opened before transfering an island or not.
     * Config-path: transfer-confirm
     */
    boolean isTransferConfirm();

    /**
     * Whether inventory of island members should be cleared when their island is disbanded or not.
     * Return true if clear-on-disband contains both ENDER_CHEST and INVENTORY.
     * This method will be deleted in the future!
     *
     * @deprecated See {@link #getClearActionsOnDisband()}
     */
    @Deprecated
    boolean isDisbandInventoryClear();

    /**
     * All settings related to island-names.
     * Config path: island-names
     */
    IslandNames getIslandNames();

    /**
     * Whether to teleport players to their island when they create it or not.
     * Config path: teleport-on-create
     */
    boolean isTeleportOnCreate();

    /**
     * Whether to teleport players to their island when they join it or not.
     * Config-path: teleport-on-join
     */
    boolean isTeleportOnJoin();

    /**
     * Whether to teleport players to the spawn when they are kicked from their island or not.
     * Config-path: teleport-on-kick
     */
    boolean isTeleportOnKick();

    /**
     * Whether to teleport players to the spawn when they leave an island or not.
     * Config-path: teleport-on-leave
     */
    boolean isTeleportOnLeave();

    /**
     * Whether to clear players' inventories when they join a new island or not.
     * Return true if clear-on-join contains both ENDER_CHEST and INVENTORY.
     * This method will be deleted in the future!
     *
     * @deprecated See {@link #getClearActionsOnJoin()}
     */
    @Deprecated
    boolean isClearOnJoin();

    /**
     * Get the list of clear actions to perform on island members when their island is disbanded.
     * Config-path: clear-on-disband
     */
    List<ClearAction> getClearActionsOnDisband();

    /**
     * Get the list of clear actions to perform on players when they accept an invite.
     * Config-path: clear-on-join
     */
    List<ClearAction> getClearActionsOnJoin();

    /**
     * Get the list of clear actions to perform on players when they are kicked from their island.
     * Config-path: clear-on-kick
     */
    List<ClearAction> getClearActionsOnKick();

    /**
     * Get the list of clear actions to perform on players when they leave an island.
     * Config-path: clear-on-leave
     */
    List<ClearAction> getClearActionsOnLeave();

    /**
     * Whether players can rate their own island or not.
     * Config-path: rate-own-island
     */
    boolean isRateOwnIsland();

    /**
     * Whether players can change island rating or not.
     * Config-path: change-island-rating
     */
    boolean isChangeIslandRating();

    /**
     * All the default island-flags that will be enabled for new islands.
     * Config-path: default-settings
     */
    List<String> getDefaultSettings();

    /**
     * Whether redstone should be disabled on islands when all of the members of the island are offline or not.
     * Config-path: disable-redstone-offline
     */
    boolean isDisableRedstoneOffline();

    /**
     * All settings related to afk-integrations.
     * Config path: afk-integrations
     */
    AFKIntegrations getAFKIntegrations();

    /**
     * Cooldowns of commands for players.
     * Represented by a map with keys as the command labels, and values as pairs
     * containing the cooldown and a bypass permission.
     * Config-path: commands-cooldown
     */
    Map<String, Pair<Integer, String>> getCommandsCooldown();

    /**
     * Cooldown between upgrades.
     * If -1, then there is no cooldown.
     * Config-path: upgrade-cooldown
     */
    long getUpgradeCooldown();

    /**
     * The numbers-formatting of the plugin.
     * Config-path: number-format
     */
    String getNumbersFormat();

    /**
     * The date-formatting of the plugin.
     * Config-path: date-format
     */
    String getDateFormat();

    /**
     * Whether menus with only one item inside them should be skipped or not.
     * Config-path: skip-one-item-menus
     */
    boolean isSkipOneItemMenus();

    /**
     * Whether visitors on islands should get teleported to spawn when pvp is enabled on the island they were on or not.
     * Config-path: teleport-on-pvp-enable
     */
    boolean isTeleportOnPvPEnable();

    /**
     * Whether visitors should be immuned to PvP for a few seconds when they visit an island that has pvp enabled or not.
     * Config-path: immune-to-pvp-when-teleport
     */
    boolean isImmuneToPvPWhenTeleport();

    /**
     * List of blocked commands that visitors cannot run on islands.
     * Config-path: blocked-visitors-commands
     */
    List<String> getBlockedVisitorsCommands();

    /**
     * All settings related to default-containers in schematics.
     * Currently, getting contents of containers is not available using the API.
     * Config path: island-names
     */
    DefaultContainers getDefaultContainers();

    /**
     * Lines that should be set for signs of schematics.
     * If empty, no signs will be changed.
     * Config-path: default-signs
     */
    List<String> getDefaultSign();

    /**
     * List of commands to be executed for events.
     * Represented by a map with keys as event names and values as a list of commands.
     * Config-path: event-commands
     */
    Map<String, List<String>> getEventCommands();

    /**
     * Delay before teleporting to an island warp, in milliseconds.
     * If 0, no delay will be.
     * Config-path: warps-warmup
     */
    long getWarpsWarmup();

    /**
     * Delay before teleporting to island home, in milliseconds.
     * If 0, no delay will be.
     * Config-path: home-warmup
     */
    long getHomeWarmup();

    /**
     * Delay before teleporting to another island, in milliseconds.
     * If 0, no delay will be.
     * Config-path: visit-warmup
     */
    long getVisitWarmup();

    /**
     * Whether liquids should receive a physics update when placed in schematics or not.
     * Config-path: liquid-update
     */
    boolean isLiquidUpdate();

    /**
     * Whether lights should be set when placing schematics or not.
     * Config-path: lights-update
     */
    boolean isLightsUpdate();

    /**
     * List of worlds that pvp is allowed between island-members.
     * Config-path: pvp-worlds
     */
    List<String> getPvPWorlds();

    /**
     * Whether the plugin should force players to stay in islands in the islands worlds or not.
     * Config-path: stop-leaving
     */
    boolean isStopLeaving();

    /**
     * Whether players can open the values-menu by right-clicking on islands in the islands top menu or not.
     * Config-path: values-menu
     */
    boolean isValuesMenu();

    /**
     * List of crops that can get affected by the crops-growth multiplier.
     * An empty list means all randomly ticking blocks are affected.
     *
     * @deprecated Moved to the upgrades module configuration.
     */
    @Deprecated
    List<String> getCropsToGrow();

    /**
     * Time between each iteration of the crops task.
     *
     * @deprecated Moved to the upgrades module configuration.
     */
    @Deprecated
    int getCropsInterval();

    /**
     * Whether players can only go back to the previous menu by clicking the back-button or not.
     * Config-path: only-back-button
     */
    boolean isOnlyBackButton();

    /**
     * Whether players can build outside their islands or not.
     * When enabled, island-sizes to be {@link #getMaxIslandSize()} * 1.5,
     * and islands will be connected to each other.
     * Config-path: build-outside-island
     */
    boolean isBuildOutsideIsland();

    /**
     * The default language to be set for new players.
     * Config-path: default-language
     */
    String getDefaultLanguage();

    /**
     * Whether new players should have world-borders enabled by default or not.
     * Config-path: default-world-border
     */
    boolean isDefaultWorldBorder();

    /**
     * Whether new players should be able to stack blocks by default or not.
     * Config-path: default-blocks-stacker
     */
    boolean isDefaultStackedBlocks();

    /**
     * Whether new players should have /is open their island panel by default or not.
     * Config-path: default-toggled-panel
     */
    boolean isDefaultToggledPanel();

    /**
     * Whether new players should have island fly enabled by default or not.
     * Config-path: default-island-fly
     */
    boolean isDefaultIslandFly();

    /**
     * The default border-color for new players.
     * Config-path: default-border-color
     */
    String getDefaultBorderColor();

    /**
     * Whether obsidian should turn into a lava-bucket when clicking on it with an empty bucket in hand or not.
     * Config-path: obsidian-to-lava
     */
    boolean isObsidianToLava();

    /**
     * The spawners provider to use.
     * If set to AUTO, the plugin will automatically detect an available spawners provider and use it.
     * Config-path: spawners-provider
     */
    String getSpawnersProvider();

    /**
     * The stacked-blocks provider to use.
     * If set to AUTO, the plugin will automatically detect an available stacked-blocks provider and use it.
     * Config-path: stacked-blocks-provider
     */
    String getStackedBlocksProvider();

    /**
     * The prices provider to use.
     * If set to AUTO, the plugin will automatically detect an available prices provider and use it.
     * Config-path: prices-provider
     */
    String getPricesProvider();

    /**
     * The vanish provider to use.
     * If set to AUTO, the plugin will automatically detect an available vanish provider and use it.
     * If set to METADATA, the Bukkit 'vanished' metadata value will be used.
     * Config-path: vanish-provider
     */
    String getVanishProvider();

    /**
     * The sync-worth status of the plugin.
     * Config-path: sync-worth
     */
    BlockValuesManager.SyncWorthStatus getSyncWorth();

    /**
     * Whether island-worth can be negative or not.
     * Config-path: negative-worth
     */
    boolean isNegativeWorth();

    /**
     * Whether island-level can be negative or not.
     * Config-path: negative-level
     */
    boolean isNegativeLevel();

    /**
     * List of plugin-events that should not be fired.
     * Config-path: disabled-events
     */
    List<String> getDisabledEvents();

    /**
     * List of commands that should be disabled within the plugin.
     * Config-path: disabled-commands
     */
    List<String> getDisabledCommands();

    /**
     * List of admin commands that are considered dangerous.
     * When executed by players, these commands must be approved by the console before being executed.
     * Config-path: dangerous-commands
     */
    List<String> getDangerousCommands();

    /**
     * List of plugins that their hooks should not be enabled.
     * Config-path: disabled-hooks
     */
    List<String> getDisabledHooks();

    /**
     * Whether the schematic-name argument should be when executing /is create or not.
     * Config-path: schematic-name-argument
     */
    boolean isSchematicNameArgument();

    /**
     * All settings related to island-chests.
     * Config path: island-chests
     */
    IslandChests getIslandChests();

    /**
     * Custom aliases for commands of the plugin.
     * Represented by a map with keys as commands, and values as aliases.
     * Config-path: command-aliases
     */
    Map<String, List<String>> getCommandAliases();

    /**
     * List of valuable-blocks.
     *
     * @deprecated See {@link #getBlockCategoriesMapping()}
     */
    @Deprecated
    Set<Key> getValuableBlocks();

    /**
     * List of preview-island locations.
     * Represented by a map with keys as schematic names, and values as locations for the preview islands.
     * Config-path: preview-islands
     *
     * @deprecated See {@link #getIslandPreviews()}
     */
    @Deprecated
    Map<String, Location> getPreviewIslands();

    /**
     * All settings related to the island previews.
     * Config path: island-previews
     */
    IslandPreviews getIslandPreviews();

    /**
     * Whether vanished players should be hidden from command tab completes or not.
     * Config-path: tab-complete-hide-vanished
     */
    boolean isTabCompleteHideVanished();

    /**
     * Whether drops multiplier should only affect entities that are killed by players or not.
     *
     * @deprecated Moved to the upgrades module configuration.
     */
    @Deprecated
    boolean isDropsUpgradePlayersMultiply();

    /**
     * The delay set for the ISLAND_PROTECTED message.
     *
     * @deprecated See {@link #getMessageDelays()}
     */
    @Deprecated
    long getProtectedMessageDelay();

    /**
     * A list of messages that should have a delay, in milliseconds.
     * Represented by a map with string as the message name, and values as the delays.
     * Config-path: message-delays
     */
    Map<String, Long> getMessageDelays();

    /**
     * Whether the warp categories system is enabled or not.
     * Config-path: warp-categories
     */
    boolean isWarpCategories();

    /**
     * Whether the plugin should listen for the physics event or not.
     * Config-path: physics-listener
     */
    boolean isPhysicsListener();

    /**
     * Amount of money to be charged from players when they use an island warp.
     * If set to 0, no money will be charged.
     * Config-path: charge-on-warp
     */
    double getChargeOnWarp();

    /**
     * Whether island warps should be public by default or not.
     * Config-path: public-warps
     */
    boolean isPublicWarps();

    /**
     * Whether islands should be locked by default or not.
     * Config-path: locked-islands
     */
    boolean isLockedIslands();

    /**
     * Cooldown between recalculations of an island, in seconds.
     * If set to 0, no cooldown is set.
     * Config-path: recalc-task-timeout
     */
    long getRecalcTaskTimeout();

    /**
     * Whether to detect the player's language automatically when he first joins the server.
     * Config-path: auto-language-detection
     */
    boolean isAutoLanguageDetection();

    /**
     * Automatically uncoop players when there are no island members left online that can remove uncoop players.
     * Config-path: auto-uncoop-when-alone
     */
    boolean isAutoUncoopWhenAlone();

    /**
     * Get the way to sort members in the top islands menu.
     * Config-path: island-top-members-sorting
     */
    TopIslandMembersSorting getTopIslandMembersSorting();

    /**
     * Limit of the amount of bossbar tasks each player can have at the same time.
     * Config-path: bossbar-limit
     */
    int getBossbarLimit();

    /**
     * Whether to delete unsafe warps when players try to teleport to them automatically.
     * Config-path: delete-unsafe-warps
     */
    boolean getDeleteUnsafeWarps();

    /**
     * Get the list of actions to perform when a player respawns.
     * Config-path: player-respawn
     */
    List<RespawnAction> getPlayerRespawn();

    /**
     * Get the threshold between saves for block counts.
     * Config-path: block-counts-save-threshold
     */
    BigInteger getBlockCountsSaveThreshold();

    /**
     * Whether to also count certain entities as blocks.
     * Config-path: count-entities-as-blocks
     */
    boolean isCountEntitiesAsBlocks();

    /**
     * Support for chat-signing in 1.19+.
     * Config-path: chat-signing-support
     */
    boolean getChatSigningSupport();

    /**
     * Amount of commands to be listed in the `/is help` and `/is admin` commands.
     * Config-path: commands-per-page
     */
    int getCommandsPerPage();

    /**
     * Whether players should receive a help instead of a `INVALID_COMMAND` message
     * when using a command that doesn't exist or not.
     * Config-path: help-on-invalid-command
     */
    boolean isHelpOnInvalidCommand();

    /**
     * Whether players should receive a help instead of a `NO_COMMAND_PERMISSION` message
     * when using a command they don't have permission for or not.
     * Config-path: help-on-no-permission
     */
    boolean isHelpOnNoPermission();

    /**
     * Whether the plugin should cache schematics for faster placement of schematics.
     * Config-path: cache-schematics
     */
    boolean isCacheSchematics();

    /**
     * Get all the interactable blocks.
     *
     * @deprecated See {@link #getBlockCategoriesMapping}
     */
    @Deprecated
    List<String> getInteractables();

    /**
     * Get all the interactable blocks and their interact privilege.
     *
     * @deprecated See {@link #getBlockCategoriesMapping()}
     */
    @Deprecated
    Interactables getInteractablesMap();

    /**
     * Custom entity categories to be used by the plugin.
     *
     * @deprecated See {@link #getEntityCategoriesMapping()}
     */
    @Deprecated
    Map<String, KeySet> getEntityCategories();

    /**
     * Custom entity categories to be used by the plugin.
     *
     * @deprecated See {@link #getEntityCategoriesMapping()}
     */
    @Deprecated
    EntityCategories getEntityCategoriesMap();

    /**
     * Custom block categories to be used by the plugin.
     */
    CategoriesMapper getBlockCategoriesMapping();

    /**
     * Custom entity categories to be used by the plugin.
     */
    CategoriesMapper getEntityCategoriesMapping();

    interface Database {

        /**
         * Get the database-type to use (SQLite or MySQL).
         * Config-path: database.type
         */
        String getType();

        /**
         * Whether the datastore folder should be back-up on startup.
         * Config-path: database.backup
         */
        boolean isBackup();

        /**
         * The address used to connect to the database.
         * Used for MySQL only.
         * Config-path: database.address
         */
        String getAddress();

        /**
         * The port used to connect to the database.
         * Used for MySQL only.
         * Config-path: database.port
         */
        int getPort();

        /**
         * Get the name of the database.
         * Used for MySQL only.
         * Config-path: database.db-name
         */
        String getDBName();

        /**
         * The username used to connect to the database.
         * Used for MySQL only.
         * Config-path: database.user-name
         */
        String getUsername();

        /**
         * The password used to connect to the database.
         * Used for MySQL only.
         * Config-path: database.password
         */
        String getPassword();

        /**
         * The prefix used for tables in the database.
         * Used for MySQL only.
         * Config-path: database.prefix
         */
        String getPrefix();

        /**
         * Whether the database uses SSL or not.
         * Used for MySQL only.
         * Config-path: database.useSSL
         */
        boolean hasSSL();

        /**
         * Whether public-key-retrieval is allowed in the database or not.
         * Used for MySQL only.
         * Config-path: database.allowPublicKeyRetrieval
         */
        boolean hasPublicKeyRetrieval();

        /**
         * The wait-timeout of the database, in milliseconds.
         * Used for MySQL only.
         * Config-path: database.waitTimeout
         */
        long getWaitTimeout();

        /**
         * The max-lifetime of the database, in milliseconds.
         * Used for MySQL only.
         * Config-path: database.maxLifetime
         */
        long getMaxLifetime();

    }

    interface DefaultValues {

        /**
         * The default island size for new islands.
         * Config-path: default-values.island-size
         */
        int getIslandSize();

        /**
         * The default block limits for new islands.
         * Represented by a map with keys as the block types, and values as the limits.
         * Config-path: default-values.block-limits
         */
        Map<Key, Integer> getBlockLimits();

        /**
         * The default block category limits for new islands.
         * Config-path: default-values.block-category-limits
         */
        Map<KeyCategory, Integer> getBlockCategoryLimits();

        /**
         * The default entity limits for new islands.
         * Represented by a map with keys as the entity types, and values as the limits.
         * Config-path: default-values.entity-limits
         */
        Map<Key, Integer> getEntityLimits();

        /**
         * The default entity category limits for new islands.
         * Config-path: default-values.entity-category-limits
         */
        Map<KeyCategory, Integer> getEntityCategoryLimits();

        /**
         * The default warps limit for new islands.
         * Config-path: default-values.warps-limit
         */
        int getWarpsLimit();

        /**
         * The default team limit for new islands.
         * Config-path: default-values.team-limit
         */
        int getTeamLimit();

        /**
         * The default coops limit for new islands.
         * Config-path: default-values.coop-limit
         */
        int getCoopLimit();

        /**
         * The default crop-growth multiplier for new islands.
         * Config-path: default-values.crop-growth
         */
        double getCropGrowth();

        /**
         * The default spawner-rates multiplier for new islands.
         * Config-path: default-values.spawner-rates
         */
        double getSpawnerRates();

        /**
         * The default mob-drops multiplier for new islands.
         * Config-path: default-values.mob-drops
         */
        double getMobDrops();

        /**
         * The default bank-limit for new islands.
         * Config-path: default-values.bank-limit
         */
        BigDecimal getBankLimit();

        /**
         * The default generator-rates for new islands.
         * Represented by an array of maps with keys as the blocks, and values as the rates.
         * The maps are sorted by the {@link Dimension} they belong to.
         * Config-path: default-values.generator
         *
         * @deprecated See {@link #getGeneratorsMap()}
         */
        @Deprecated
        Map<Key, Integer>[] getGenerators();

        /**
         * The default generator-rates for new islands.
         * Represented by maps with keys as the blocks, and values as the rates.
         * Config-path: default-values.generator
         */
        Map<Dimension, Map<Key, Integer>> getGeneratorsMap();

        /**
         * The default role-limits for new islands.
         * Represented by a map with keys as the role ids, and values as the limit.
         * Config-path: default-values.role-limits
         */
        Map<Integer, Integer> getRoleLimits();

        /**
         * The default island effects for new islands.
         * Represented by a map with keys as the effect types, and values as the effect levels.
         * Config-path: default-values.island-effects
         */
        Map<PotionEffectType, Integer> getIslandEffects();

    }

    interface StackedBlocks {

        /**
         * Whether stacked blocks are enabled on the server or not.
         * Config-path: stacked-blocks.enabled
         */
        boolean isEnabled();

        /**
         * The custom hologram names for stacked blocks.
         * Config-path: stacked-blocks.custom-name
         */
        String getCustomName();

        /**
         * List of worlds that blocks cannot be stacked in.
         * Config-path: stacked-blocks.disabled-worlds
         */
        List<String> getDisabledWorlds();

        /**
         * List of whitelisted block types that can be stacked together.
         * Config-path: stacked-blocks.whitelisted
         */
        Set<Key> getWhitelisted();

        /**
         * Limits for stacked-blocks
         * Represented by a map with keys as block types, and values as limits.
         * Config-path: stacked-blocks.limits
         */
        Map<Key, Integer> getLimits();

        /**
         * Whether stacked blocks should be auto-collected to players' inventories or not.
         * Config-path: stacked-blocks.auto-collect
         */
        boolean isAutoCollect();

        /**
         * All the settings related to the deposit-menu of stacked blocks.
         * Config path: default-values.deposit-menu
         */
        DepositMenu getDepositMenu();


        interface DepositMenu {

            /**
             * Whether the deposit-menu is enabled or not.
             * Config path: default-values.deposit-menu.enabled
             */
            boolean isEnabled();

            /**
             * The title of the deposit menu.
             * Config path: default-values.deposit-menu.title
             */
            String getTitle();

        }

    }

    interface IslandRoles {

        /**
         * The configuration section of the island-roles.
         * Config path: island-roles
         */
        ConfigurationSection getSection();

    }

    interface VisitorsSign {

        /**
         * Whether a visitors sign is required for others to visit islands.
         * Config-path: visitors-sign.required-for-visit
         */
        boolean isRequiredForVisit();

        /**
         * The line that determines if the sign is used as a visitors home location.
         * Config-path: visitors-sign.line
         */
        String getLine();

        /**
         * The line that is displayed when the visitors sign is active.
         * Config-path: visitors-sign.active
         */
        String getActive();

        /**
         * The line that is displayed when the visitors sign is inactive.
         * Config-path: visitors-sign.inactive
         */
        String getInactive();

        /**
         * The format in which the island description lines will be saved.
         * Config-path: visitors-sign.description-line-format
         */
        String getDescriptionLineFormat();

    }

    interface Worlds {

        /**
         * The default world dimension.
         * Config-path: worlds.default-world
         */
        Dimension getDefaultWorldDimension();

        /**
         * The default world environment.
         * Config-path: worlds.default-world
         *
         * @deprecated See {@link #getDefaultWorldDimension()}
         */
        @Deprecated
        World.Environment getDefaultWorld();

        /**
         * The name of the overworld world.
         * Config-path: worlds.world-name
         */
        String getWorldName();

        /**
         * The name of the default world.
         */
        String getDefaultWorldName();

        /**
         * All settings related to the overworld world.
         * Config-path: worlds.normal
         *
         * @deprecated See {@link #getDimensionConfig(Dimension)}
         */
        @Deprecated
        Normal getNormal();

        /**
         * All settings related to the nether world.
         * Config-path: worlds.nether
         *
         * @deprecated See {@link #getDimensionConfig(Dimension)}
         */
        @Deprecated
        Nether getNether();

        /**
         * All settings related to the end world.
         * Config-path: worlds.end
         *
         * @deprecated See {@link #getDimensionConfig(Dimension)}
         */
        @Deprecated
        End getEnd();

        /**
         * All settings related to a dimension.
         * Config-path: worlds.<dimension>
         */
        @Nullable
        DimensionConfig getDimensionConfig(Dimension dimension);

        /**
         * The difficulty of the islands worlds.
         * Config-path: worlds.difficulty
         */
        String getDifficulty();

        /**
         * The sea level of island worlds.
         * Config path: worlds.sea-level-height
         */
        int getSeaLevelHeight();

        interface DimensionConfig {

            /**
             * Whether this dimension is enabled or not.
             * Config-path: worlds.dimensions.<dimension>.enabled
             */
            boolean isEnabled();

            /**
             * Whether this dimension is unlocked by default or not.
             * Config-path: worlds.dimensions.<dimension>.unlock
             */
            boolean isUnlocked();

            /**
             * Whether the schematic for this dimension should be offset or not.
             * Config-path: worlds.dimensions.<dimension>.schematic-offset
             */
            boolean isSchematicOffset();

            /**
             * Get the default biome for this dimension.
             * Config-path: worlds.dimensions.<dimension>.biome
             */
            String getBiome();

            /**
             * Get the world's name for this dimension.
             * Config-path: worlds.dimensions.<dimension>.name
             */
            String getName();

            /**
             * Get the destination of a specific portal type {@link PortalType}
             * Config-path: worlds.dimensions.<dimension>.portals
             *
             * @param portalType The portal type to get
             * @return The destination of that portal type, or null if doesn't exist.
             */
            @Nullable
            Dimension getPortalDestination(PortalType portalType);

        }

        interface Normal extends DimensionConfig {

        }

        interface Nether extends DimensionConfig {

        }

        interface End extends DimensionConfig {

            /**
             * Whether ender-dragon fights should be enabled for islands or not.
             * Config-path: worlds.end.dragon-fight.enabled
             */
            boolean isDragonFight();

            /**
             * Get the offset of the portal from the center of the island.
             * Config-path: worlds.end.dragon-fight.portal-offset
             */
            BlockOffset getPortalOffset();

        }

    }

    interface Spawn {

        /**
         * The location of the spawn island.
         * Config-path: spawn.location
         */
        String getLocation();

        /**
         * Whether the spawn island has a protection or not.
         * Config-path: spawn.protection
         */
        boolean isProtected();

        /**
         * List of island-flags that will be enabled for the spawn island.
         * Config-path: spawn.settings
         */
        List<String> getSettings();

        /**
         * List of permissions that will be given to players for the spawn island.
         * Config-path: spawn.permissions
         */
        List<String> getPermissions();

        /**
         * Whether the spawn island has a world border or not.
         * Config-path: spawn.world-border
         */
        boolean isWorldBorder();

        /**
         * The size of the spawn island.
         * Config-path: spawn.size
         */
        int getSize();

        /**
         * Whether players should take damage in the spawn island or not.
         * Config-path: spawn.players-damage
         */
        boolean isPlayersDamage();

    }

    interface VoidTeleport {

        /**
         * Whether island members should be teleported when they fall into void on their island or not.
         * Config-path: void-teleport.members
         */
        boolean isMembers();

        /**
         * Whether visitors should be teleported when they fall into void on other islands or not.
         * Config-path: void-teleport.visitors
         */
        boolean isVisitors();

    }

    interface Profiles {

        /**
         * How players are shown in messages and menus.
         * Config-path: profiles.display-format
         */
        String getDisplayFormat();

        /**
         * Whether the display format should also be used in the placeholders that return names of players.
         * Config-path: profiles.display-in-placeholders
         */
        boolean isDisplayInPlaceholders();

        /**
         * Whether banning a player from an island affects all the profiles of their account.
         * Config-path: profiles.ban-whole-account
         */
        boolean isBanWholeAccount();

        /**
         * Whether players can enter islands of their other profiles.
         * Config-path: profiles.enter-own-islands
         */
        boolean isEnterOwnIslands();

        /**
         * Whether players should be teleported to their island after switching to a profile that has one.
         * Config-path: profiles.teleport-to-island
         */
        boolean isTeleportToIsland();

        /**
         * Whether the island of a profile should be disbanded when the profile is deleted.
         * Config-path: profiles.disband-on-delete
         */
        boolean isDisbandOnDelete();

        /**
         * The amount of days archives of disbanded islands are kept.
         * Config-path: profiles.archives.retention-days
         */
        int getArchivesRetentionDays();

        /**
         * The amount of days the journal of islands is kept.
         * Config-path: profiles.journal.retention-days
         */
        int getJournalRetentionDays();

        /**
         * Whether old archives and journals should be deleted automatically.
         * Config-path: profiles.automatic-purge
         */
        boolean isAutomaticPurge();

    }

    interface IslandNames {

        /**
         * Whether an island name is required for creating a new island or not.
         * Config-path: island-names.required-for-creation
         */
        boolean isRequiredForCreation();

        /**
         * The maximum length for island-names.
         * Config-path: island-names.max-length
         */
        int getMaxLength();

        /**
         * The minimum length for island-names.
         * Config-path: island-names.min-length
         */
        int getMinLength();

        /**
         * List of names that cannot be used.
         * Config-path: island-names.filtered-names
         */
        List<String> getFilteredNames();

        /**
         * Whether island-names should support colors or not.
         * Config-path: island-names.color-support
         */
        boolean isColorSupport();

        /**
         * Whether island names should be displayed in the island-top menu or not.
         * Config-path: island-names.island-top
         */
        boolean isIslandTop();

        /**
         * Whether the plugin should prevent from choosing player names as island names or not.
         * Config-path: island-names.prevent-player-names
         */
        boolean isPreventPlayerNames();

        /**
         * Whether the name change announcement should be sent to all players or not.
         * Config-path: island-names.announce-change-to-all
         */
        boolean isAnnounceChangeToAll();

    }

    interface AFKIntegrations {

        /**
         * Whether redstone should be disabled when all island members are afk or not.
         * Config-path: afk-integrations.disable-redstone
         */
        boolean isDisableRedstone();

        /**
         * Whether mob spawning should be disabled when all island members are afk or not.
         * Config-path: afk-integrations.disable-spawning
         */
        boolean isDisableSpawning();

    }

    interface DefaultContainers {

        /**
         * Whether the default-containers system is enabled or not.
         * Config-path: default-containers.enabled
         */
        boolean isEnabled();

    }

    interface IslandChests {

        /**
         * The title to be shown for island chests.
         * Config-path: island-chests.chest-title
         */
        String getChestTitle();

        /**
         * The default pages new islands will have.
         * Config-path: island-chests.default-pages
         */
        int getDefaultPages();

        /**
         * The default size for chests.
         * Config-path: island-chests.default-size
         */
        int getDefaultSize();

    }

    interface IslandPreviews {

        /**
         * The game mode that will be set for the player when they enter preview mode.
         * Config-path: island-previews.game-mode
         */
        GameMode getGameMode();

        /**
         * The maximum distance a player can move before the preview mode is canceled.
         * Config-path: island-previews.max-distance
         */
        int getMaxDistance();

        /**
         * A list of commands that cannot be executed by players in preview mode.
         * Config-path: island-previews.blocked-commands
         */
        List<String> getBlockedCommands();

        /**
         * List of island preview locations.
         * Represented by a map with keys as schematic names, and values as locations for the preview islands.
         * Config-path: island-previews.locations
         */
        Map<String, Location> getLocations();

    }

    @Deprecated
    interface Interactables {

        /**
         * Get all the interactables from the interactables file.
         */
        Set<Key> getInteractables();

        /**
         * Get all the interactables for a specific {@link IslandPrivilege}
         */
        @Nullable
        Set<Key> getInteractables(IslandPrivilege islandPrivilege);

        /**
         * Get the required {@link IslandPrivilege} for a specific key.
         */
        @Nullable
        IslandPrivilege getRequiredPrivilege(Key key);

    }

    interface CategoriesMapper {

        /**
         * Get all the categories from the categories file.
         */
        List<KeyCategory> getCategories();

        /**
         * Get the categories for a specific key.
         *
         * @param key The key.
         */
        List<KeyCategory> getCategories(Key key);

        /**
         * Get a category by its name.
         *
         * @param name The name of the category.
         */
        @Nullable
        KeyCategory getCategoryByName(String name);

    }

    @Deprecated
    interface EntityCategories {

        /**
         * Get all the categories from the entity-categories file.
         */
        List<EntityCategory> getCategories();

        /**
         * Get the entity categories for a specific entity key.
         *
         * @param key The entity's key.
         */
        List<EntityCategory> getCategories(Key key);

        /**
         * Get an entity category by its name.
         *
         * @param name The name of the category.
         */
        @Nullable
        EntityCategory getCategoryByName(String name);

    }

}
