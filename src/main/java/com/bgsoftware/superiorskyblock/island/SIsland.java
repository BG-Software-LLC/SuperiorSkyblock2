package com.bgsoftware.superiorskyblock.island;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.common.annotations.Size;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.data.DatabaseBridge;
import com.bgsoftware.superiorskyblock.api.data.DatabaseBridgeMode;
import com.bgsoftware.superiorskyblock.api.enums.MemberRemoveReason;
import com.bgsoftware.superiorskyblock.api.enums.Rating;
import com.bgsoftware.superiorskyblock.api.island.BlockChangeResult;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.IslandBiomeFlags;
import com.bgsoftware.superiorskyblock.api.island.IslandBlockFlags;
import com.bgsoftware.superiorskyblock.api.island.IslandChest;
import com.bgsoftware.superiorskyblock.api.island.IslandChunkFlags;
import com.bgsoftware.superiorskyblock.api.island.IslandFlag;
import com.bgsoftware.superiorskyblock.api.island.IslandPrivilege;
import com.bgsoftware.superiorskyblock.api.island.PermissionNode;
import com.bgsoftware.superiorskyblock.api.island.PlayerRole;
import com.bgsoftware.superiorskyblock.api.island.SortingType;
import com.bgsoftware.superiorskyblock.api.island.algorithms.IslandBlocksTrackerAlgorithm;
import com.bgsoftware.superiorskyblock.api.island.algorithms.IslandCalculationAlgorithm;
import com.bgsoftware.superiorskyblock.api.island.algorithms.IslandEntitiesTrackerAlgorithm;
import com.bgsoftware.superiorskyblock.api.island.bank.IslandBank;
import com.bgsoftware.superiorskyblock.api.island.cache.IslandCache;
import com.bgsoftware.superiorskyblock.api.island.warps.IslandWarp;
import com.bgsoftware.superiorskyblock.api.island.warps.WarpCategory;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.key.KeyMap;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.missions.Mission;
import com.bgsoftware.superiorskyblock.api.objects.Pair;
import com.bgsoftware.superiorskyblock.api.persistence.PersistentDataContainer;
import com.bgsoftware.superiorskyblock.api.player.algorithm.PlayerTeleportAlgorithm;
import com.bgsoftware.superiorskyblock.api.service.message.IMessageComponent;
import com.bgsoftware.superiorskyblock.api.service.message.MessagesService;
import com.bgsoftware.superiorskyblock.api.service.placeholders.PlaceholdersService;
import com.bgsoftware.superiorskyblock.api.upgrades.Upgrade;
import com.bgsoftware.superiorskyblock.api.upgrades.UpgradeLevel;
import com.bgsoftware.superiorskyblock.api.world.Dimension;
import com.bgsoftware.superiorskyblock.api.world.WorldInfo;
import com.bgsoftware.superiorskyblock.api.wrappers.BlockPosition;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.api.wrappers.WorldPosition;
import com.bgsoftware.superiorskyblock.core.ChunkPosition;
import com.bgsoftware.superiorskyblock.core.Counter;
import com.bgsoftware.superiorskyblock.core.IslandArea;
import com.bgsoftware.superiorskyblock.core.IslandWorlds;
import com.bgsoftware.superiorskyblock.core.IslandWorldsPlayersStrategy;
import com.bgsoftware.superiorskyblock.core.LazyReference;
import com.bgsoftware.superiorskyblock.core.LazyWorldLocation;
import com.bgsoftware.superiorskyblock.core.ObjectsPools;
import com.bgsoftware.superiorskyblock.core.SWorldPosition;
import com.bgsoftware.superiorskyblock.core.SequentialListBuilder;
import com.bgsoftware.superiorskyblock.core.Text;
import com.bgsoftware.superiorskyblock.core.collections.ArrayMap;
import com.bgsoftware.superiorskyblock.core.collections.CollectionsFactory;
import com.bgsoftware.superiorskyblock.core.collections.EnumerateMap;
import com.bgsoftware.superiorskyblock.core.collections.EnumerateSet;
import com.bgsoftware.superiorskyblock.core.collections.Location2ObjectMap;
import com.bgsoftware.superiorskyblock.core.collections.UnparsedEnumerateSet;
import com.bgsoftware.superiorskyblock.core.collections.view.Int2ObjectMapView;
import com.bgsoftware.superiorskyblock.core.database.bridge.IslandsDatabaseBridge;
import com.bgsoftware.superiorskyblock.core.events.args.PluginEventArgs;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEvent;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventType;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsDispatcher;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.key.BaseKey;
import com.bgsoftware.superiorskyblock.core.key.KeyIndicator;
import com.bgsoftware.superiorskyblock.core.key.Keys;
import com.bgsoftware.superiorskyblock.core.key.category.KeyCategoryId;
import com.bgsoftware.superiorskyblock.core.key.category.KeyCategoryLimits;
import com.bgsoftware.superiorskyblock.core.key.map.KeyMaps;
import com.bgsoftware.superiorskyblock.core.key.types.MaterialKey;
import com.bgsoftware.superiorskyblock.core.logging.Debug;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.core.mutable.MutableObject;
import com.bgsoftware.superiorskyblock.core.profiler.ProfileType;
import com.bgsoftware.superiorskyblock.core.profiler.Profiler;
import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import com.bgsoftware.superiorskyblock.core.threads.Synchronized;
import com.bgsoftware.superiorskyblock.core.threads.SynchronizedTasks;
import com.bgsoftware.superiorskyblock.core.value.DoubleValue;
import com.bgsoftware.superiorskyblock.core.value.IntValue;
import com.bgsoftware.superiorskyblock.core.value.Value;
import com.bgsoftware.superiorskyblock.core.values.BlockValue;
import com.bgsoftware.superiorskyblock.island.algorithm.LegacyBlockCounts;
import com.bgsoftware.superiorskyblock.island.builder.IslandBuilderImpl;
import com.bgsoftware.superiorskyblock.island.cache.IslandCacheImpl;
import com.bgsoftware.superiorskyblock.island.chunk.DirtyChunksContainer;
import com.bgsoftware.superiorskyblock.island.flag.IslandFlags;
import com.bgsoftware.superiorskyblock.island.privilege.IslandPrivileges;
import com.bgsoftware.superiorskyblock.island.privilege.PlayerPrivilegeNode;
import com.bgsoftware.superiorskyblock.island.privilege.PrivilegeNodeAbstract;
import com.bgsoftware.superiorskyblock.island.role.SPlayerRole;
import com.bgsoftware.superiorskyblock.island.top.SortingComparators;
import com.bgsoftware.superiorskyblock.island.top.SortingTypes;
import com.bgsoftware.superiorskyblock.island.upgrade.DefaultUpgradeLevel;
import com.bgsoftware.superiorskyblock.island.upgrade.IslandUpgradeConstants;
import com.bgsoftware.superiorskyblock.island.upgrade.SUpgradeLevel;
import com.bgsoftware.superiorskyblock.island.upgrade.container.IslandUpgrades;
import com.bgsoftware.superiorskyblock.island.warp.SIslandWarp;
import com.bgsoftware.superiorskyblock.island.warp.SWarpCategory;
import com.bgsoftware.superiorskyblock.mission.MissionData;
import com.bgsoftware.superiorskyblock.mission.MissionReference;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.module.upgrades.type.UpgradeTypeCropGrowth;
import com.bgsoftware.superiorskyblock.module.upgrades.type.UpgradeTypeIslandEffects;
import com.bgsoftware.superiorskyblock.player.inventory.ClearActions;
import com.bgsoftware.superiorskyblock.world.EntityTeleports;
import com.bgsoftware.superiorskyblock.world.GeneratorType;
import com.bgsoftware.superiorskyblock.world.WorldBlocks;
import com.bgsoftware.superiorskyblock.world.chunk.ChunkLoadReason;
import com.bgsoftware.superiorskyblock.world.chunk.ChunksProvider;
import com.google.common.base.Preconditions;
import com.google.common.collect.Sets;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.WeatherType;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class SIsland implements Island {

    private static final UUID CONSOLE_UUID = new UUID(0, 0);
    private static final UUID[] EMPTY_IGNORED_MEMBERS = new UUID[0];
    private static final Object[] EMPTY_MESSAGE_ARGS = new Object[0];
    private static final long MAX_GENERATOR_TOTAL_AMOUNT = 100;
    // Non-capturing functions for playersInside, used by anyPlayerInsideMatches and countPlayersInside.
    private static final BiFunction<SortedSet<SuperiorPlayer>, Predicate<SuperiorPlayer>, Boolean> ANY_PLAYER_MATCHES =
            (playersInside, predicate) -> {
                for (SuperiorPlayer superiorPlayer : playersInside) {
                    if (predicate.test(superiorPlayer))
                        return true;
                }
                return false;
            };
    private static final BiFunction<SortedSet<SuperiorPlayer>, Predicate<SuperiorPlayer>, Integer> COUNT_PLAYERS_MATCHES =
            (playersInside, predicate) -> {
                int count = 0;
                for (SuperiorPlayer superiorPlayer : playersInside) {
                    if (predicate.test(superiorPlayer))
                        ++count;
                }
                return count;
            };

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();
    private static final LazyReference<MessagesService> messagesService = new LazyReference<MessagesService>() {
        @Override
        protected MessagesService create() {
            return plugin.getServices().getService(MessagesService.class);
        }
    };
    private static final LazyReference<PlaceholdersService> placeholdersService = new LazyReference<PlaceholdersService>() {
        @Override
        protected PlaceholdersService create() {
            return plugin.getServices().getService(PlaceholdersService.class);
        }
    };

    private static UnparsedEnumerateSet<IslandFlag> DEFAULT_FLAGS_CACHE;

    private final DatabaseBridge databaseBridge;
    private final IslandBank islandBank;
    private final IslandCalculationAlgorithm calculationAlgorithm;
    private final IslandBlocksTrackerAlgorithm blocksTracker;
    private final IslandEntitiesTrackerAlgorithm entitiesTracker;
    private final Synchronized<BukkitTask> bankInterestTask = Synchronized.of(null);
    private final Synchronized<Set<BukkitTask>> activeTasks = Synchronized.of(Collections.newSetFromMap(new WeakHashMap<>()));
    private final DirtyChunksContainer dirtyChunksContainer;
    private final LazyReference<IslandCache> islandCache = new LazyReference<IslandCache>() {
        @Override
        protected IslandCache create() {
            return new IslandCacheImpl(SIsland.this);
        }
    };
    private final IslandArea entireArea = new IslandArea();
    private final IslandArea protectedArea = new IslandArea();
    /*
     * Island Identifiers
     */
    private final UUID uuid;
    private final BlockPosition center;
    private final long creationTime;
    @Nullable
    private final String schematicName;
    /*
     * Island Upgrade Values
     */
    private final Synchronized<IntValue> borderSize = Synchronized.of(IntValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE));
    private final Synchronized<IntValue> coopLimit = Synchronized.of(IntValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE));
    private final Synchronized<IntValue> teamLimit = Synchronized.of(IntValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE));
    private final Synchronized<IntValue> warpsLimit = Synchronized.of(IntValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE));
    private final Synchronized<DoubleValue> cropGrowth = Synchronized.of(DoubleValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE));
    private final Synchronized<DoubleValue> experienceDrops = Synchronized.of(DoubleValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE));
    private final Synchronized<DoubleValue> mobDrops = Synchronized.of(DoubleValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE));
    private final Synchronized<DoubleValue> spawnerRates = Synchronized.of(DoubleValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE));
    private final Synchronized<Value<BigDecimal>> bankLimit = Synchronized.of(Value.syncedFixed(IslandUpgradeConstants.SYNCED_BANK_LIMIT_VALUE));
    private final Synchronized<Int2ObjectMapView<IntValue>> roleLimits = Synchronized.of(CollectionsFactory.createInt2ObjectArrayMap());
    private final Synchronized<EnumerateMap<Dimension, KeyMap<IntValue>>> generatorAmounts = Synchronized.of(new EnumerateMap<>(Dimension.values()));
    private final Map<PotionEffectType, IntValue> effectLevels = new ConcurrentHashMap<>();
    private final KeyMap<IntValue> blockLimits = KeyMaps.createConcurrentHashMap(KeyIndicator.MATERIAL);
    private final KeyCategoryLimits blockCategoryLimits = new KeyCategoryLimits();
    private final KeyCategoryLimits entityCategoryLimits = new KeyCategoryLimits();
    private final KeyMap<IntValue> entityLimits = KeyMaps.createConcurrentHashMap(KeyIndicator.ENTITY_TYPE);
    /*
     * Island Player-Trackers
     */
    private final Synchronized<SortedSet<SuperiorPlayer>> members = Synchronized.of(new TreeSet<>(SortingComparators.PLAYER_NAMES_COMPARATOR));
    private final Synchronized<SortedSet<SuperiorPlayer>> playersInside = Synchronized.of(new TreeSet<>(SortingComparators.PLAYER_NAMES_COMPARATOR));
    private final Synchronized<SortedSet<UniqueVisitor>> uniqueVisitors = Synchronized.of(new TreeSet<>(SortingComparators.PAIRED_PLAYERS_NAMES_COMPARATOR));
    private final Set<SuperiorPlayer> bannedPlayers = Sets.newConcurrentHashSet();
    private final Set<SuperiorPlayer> coopPlayers = Sets.newConcurrentHashSet();
    private final Set<SuperiorPlayer> invitedPlayers = Sets.newConcurrentHashSet();
    private final Map<SuperiorPlayer, PlayerPrivilegeNode> playerPermissions = new ConcurrentHashMap<>();
    private final Map<UUID, Rating> ratings = new ConcurrentHashMap<>();
    /*
     * Island Warps
     */
    private final Map<String, IslandWarp> warpsByName = new ConcurrentHashMap<>();
    private final Synchronized<Location2ObjectMap<LinkedList<IslandWarp>>> warpsByLocation = Synchronized.of(new Location2ObjectMap<>());
    private final Map<String, WarpCategory> warpCategories = new ConcurrentHashMap<>();
    /*
     * General Settings
     */
    private final Synchronized<EnumerateMap<Dimension, WorldPosition>> islandHomes = Synchronized.of(new EnumerateMap<>(Dimension.values()));
    private final Synchronized<EnumerateMap<Dimension, WorldPosition>> visitorHomes = Synchronized.of(new EnumerateMap<>(Dimension.values()));
    private final Map<IslandPrivilege, Integer> rolePermissions = new ConcurrentHashMap<>();
    private final Map<IslandFlag, Byte> islandFlags = new ConcurrentHashMap<>();
    private final IslandUpgrades upgrades = new IslandUpgrades();
    private final AtomicReference<BigDecimal> islandWorth = new AtomicReference<>(BigDecimal.ZERO);
    private final AtomicReference<BigDecimal> islandLevel = new AtomicReference<>(BigDecimal.ZERO);
    private final AtomicReference<BigDecimal> bonusWorth = new AtomicReference<>(BigDecimal.ZERO);
    private final AtomicReference<BigDecimal> bonusLevel = new AtomicReference<>(BigDecimal.ZERO);
    private final Map<MissionReference, Counter> completedMissions = new ConcurrentHashMap<>();
    private final Synchronized<IslandChest[]> islandChests = Synchronized.of(createDefaultIslandChests());
    private final Synchronized<EnumerateSet<Dimension>> generatedSchematics = Synchronized.of(new EnumerateSet<>(Dimension.values()));
    private final Synchronized<EnumerateSet<Dimension>> unlockedWorlds = Synchronized.of(new EnumerateSet<>(Dimension.values()));
    private final Synchronized<EnumerateMap<Dimension, IslandBiome>> islandBiomes = Synchronized.of(new EnumerateMap<>(Dimension.values()));
    @Nullable
    private PersistentDataContainer persistentDataContainer;
    /*
     * Island Flags
     */
    private volatile boolean beingRecalculated = false;
    private final AtomicReference<BigInteger> currentTotalBlockCounts = new AtomicReference<>(BigInteger.ZERO);
    private volatile BigInteger lastSavedBlockCounts = BigInteger.ZERO;
    private SuperiorPlayer owner;
    private String creationTimeDate;
    /*
     * Island Time-Trackers
     */
    private volatile long lastTimeUpdate;
    private volatile boolean currentlyActive = false;
    private volatile long lastInterest;
    private volatile long lastUpgradeTime = -1L;
    private volatile boolean giveInterestFailed = false;
    private volatile String discord;
    private volatile String paypal;
    private volatile boolean isLocked;
    private volatile boolean isTopIslandsIgnored;
    private volatile String formattedName;
    private volatile String strippedName;
    private volatile String description;

    public SIsland(IslandBuilderImpl builder) {
        this.uuid = builder.uuid;
        this.owner = builder.owner;

        if (this.owner != null) {
            this.owner.setPlayerRole(SPlayerRole.lastRole());
            this.owner.setIsland(this);
        }

        this.center = builder.center;
        this.creationTime = builder.creationTime;
        setNameInternal(builder.islandName);
        this.schematicName = builder.islandType;
        this.discord = builder.discord;
        this.paypal = builder.paypal;
        this.bonusWorth.set(builder.bonusWorth);
        this.bonusLevel.set(builder.bonusLevel);
        this.isLocked = builder.isLocked;
        this.isTopIslandsIgnored = builder.isIgnored;
        this.description = builder.description;
        this.generatedSchematics.set(builder.generatedSchematics);
        this.unlockedWorlds.set(builder.unlockedWorlds);
        this.lastTimeUpdate = builder.lastTimeUpdated;
        this.islandHomes.write(islandHomes -> islandHomes.putAll(builder.islandHomes));
        this.members.write(members -> {
            members.addAll(builder.members);
            members.forEach(member -> member.setIsland(this));
        });
        this.bannedPlayers.addAll(builder.bannedPlayers);
        this.playerPermissions.putAll(builder.playerPermissions);
        this.playerPermissions.values().forEach(permissionNode -> permissionNode.setIsland(this));
        this.rolePermissions.putAll(builder.rolePermissions);
        this.upgrades.setUpgradeLevels(builder.upgrades);
        this.blockLimits.putAll(builder.blockLimits);
        this.ratings.putAll(builder.ratings);
        this.completedMissions.putAll(builder.completedMissions);
        this.islandFlags.putAll(builder.islandFlags);
        this.generatorAmounts.write(cobbleGeneratorValues -> cobbleGeneratorValues.putAll(builder.cobbleGeneratorValues));
        this.uniqueVisitors.write(uniqueVisitors -> uniqueVisitors.addAll(builder.uniqueVisitors));
        this.blockCategoryLimits.putAll(builder.blockCategoryLimits);
        this.entityCategoryLimits.putAll(builder.entityCategoryLimits);
        this.entityLimits.putAll(builder.entityLimits);
        this.effectLevels.putAll(builder.islandEffects);
        IslandChest[] islandChests = new IslandChest[builder.islandChests.size()];
        for (int index = 0; index < islandChests.length; ++index) {
            islandChests[index] = SIslandChest.createChest(this, index, builder.islandChests.get(index));
        }
        this.islandChests.set(islandChests);
        this.roleLimits.write(roleLimits -> roleLimits.putAll(builder.roleLimits));
        this.visitorHomes.set(builder.visitorHomes);
        this.borderSize.set(builder.islandSize);
        this.coopLimit.set(builder.coopLimit);
        this.teamLimit.set(builder.teamLimit);
        this.warpsLimit.set(builder.warpsLimit);
        this.cropGrowth.set(builder.cropGrowth);
        this.experienceDrops.set(builder.experienceDrops);
        this.mobDrops.set(builder.mobDrops);
        this.spawnerRates.set(builder.spawnerRates);
        this.bankLimit.set(builder.bankLimit);
        this.lastInterest = builder.lastInterestTime;

        this.databaseBridge = plugin.getFactory().createDatabaseBridge(this);
        this.islandBank = plugin.getFactory().createIslandBank(this, this::hasGiveInterestFailed);
        this.calculationAlgorithm = plugin.getFactory().createIslandCalculationAlgorithm(this);
        this.blocksTracker = plugin.getFactory().createIslandBlocksTrackerAlgorithm(this);
        this.entitiesTracker = plugin.getFactory().createIslandEntitiesTrackerAlgorithm(this);
        this.dirtyChunksContainer = new DirtyChunksContainer(this);

        // We make sure the default world is always marked as generated.
        if (!wasSchematicGenerated(plugin.getSettings().getWorlds().getDefaultWorldDimension())) {
            setSchematicGenerate(plugin.getSettings().getWorlds().getDefaultWorldDimension());
        }

        builder.dirtyChunks.forEach(dirtyChunk -> {
            try {
                WorldInfo worldInfo = plugin.getGrid().getIslandsWorldInfo(this, dirtyChunk.getWorldName());
                if (worldInfo != null) {
                    try (ChunkPosition chunkPosition = ChunkPosition.of(worldInfo, dirtyChunk.getX(), dirtyChunk.getZ())) {
                        this.dirtyChunksContainer.markDirty(chunkPosition, false);
                    }
                }
            } catch (IllegalStateException ignored) {
            }
        });
        builder.warpCategories.forEach(warpCategoryRecord -> {
            loadWarpCategory(warpCategoryRecord.name, warpCategoryRecord.slot, warpCategoryRecord.icon);
        });

        builder.warps.forEach(warpRecord -> {
            WarpCategory warpCategory = null;

            if (!warpRecord.category.isEmpty())
                warpCategory = getWarpCategory(warpRecord.category);

            loadIslandWarp(warpRecord.name, warpRecord.worldName, warpRecord.worldPosition, warpCategory, warpRecord.isPrivate, warpRecord.icon);
        });

        int islandDistance = (int) Math.round(plugin.getSettings().getMaxIslandSize() *
                (plugin.getSettings().isBuildOutsideIsland() ? 1.5 : 1D));
        this.entireArea.update(this.center, islandDistance);
        this.protectedArea.update(this.center, getIslandSize());

        // We want to save all the limits to the custom block keys
        plugin.getBlockValues().addCustomBlockKeys(builder.blockLimits.keySet());

        updateDatesFormatter();
        checkMembersDuplication();
        updateUpgrades();
        updateChests();

        if (!builder.blockCounts.isEmpty()) {
            boolean legacyBlockCounts = builder.legacyBlockCounts;
            plugin.getProviders().addPricesLoadCallback(() -> {
                Map<Key, BigInteger> individualCounts = legacyBlockCounts ?
                        LegacyBlockCounts.toIndividualCounts(builder.blockCounts, this) : builder.blockCounts;
                individualCounts.forEach((block, count) -> handleBlockPlaceInternal(block, count, 0));
                this.lastSavedBlockCounts = this.currentTotalBlockCounts.get();
                if (legacyBlockCounts)
                    IslandsDatabaseBridge.markBlockCountsToBeSaved(this);
            });
        }

        // We can only track entity counts after upgrades are set up
        if (!builder.entityCounts.isEmpty()) {
            builder.entityCounts.forEach((entity, count) -> this.entitiesTracker.trackEntity(entity, count.intValue()));
        }

        this.islandBank.setBalance(builder.balance);
        builder.bankTransactions.forEach(this.islandBank::loadTransaction);

        // We need to load the transactions and balance before the bank interest process starts.
        startBankInterest();

        if (builder.persistentData.length > 0)
            getPersistentDataContainer().load(builder.persistentData);

        this.databaseBridge.setDatabaseBridgeMode(DatabaseBridgeMode.SAVE_DATA);
    }

    /*
     *  General methods
     */

    @Override
    public SuperiorPlayer getOwner() {
        return this.owner;
    }

    @Override
    public UUID getUniqueId() {
        return this.uuid;
    }

    @Override
    public long getCreationTime() {
        return this.creationTime;
    }

    @Override
    public String getCreationTimeDate() {
        return this.creationTimeDate;
    }

    @Override
    public void updateDatesFormatter() {
        this.creationTimeDate = Formatters.DATE_FORMATTER.format(new Date(this.creationTime * 1000));
    }

    @Override
    public IslandCache getCache() {
        return this.islandCache.get();
    }

    /*
     *  Ban related methods
     */

    @Override
    public List<SuperiorPlayer> getBannedPlayers() {
        return new SequentialListBuilder<SuperiorPlayer>().build(this.bannedPlayers);
    }

    @Override
    public boolean isBanned(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        return this.bannedPlayers.contains(superiorPlayer);
    }

    @Override
    public void banMember(SuperiorPlayer superiorPlayer) {
        banMember(superiorPlayer, null);
    }

    @Override
    public void banMember(SuperiorPlayer superiorPlayer, @Nullable SuperiorPlayer whom) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        Log.debug(Debug.BAN_PLAYER, this.owner.getName(), superiorPlayer.getName(), whom);

        boolean bannedPlayer = this.bannedPlayers.add(superiorPlayer);

        // This player is already banned from the island.
        if (!bannedPlayer) {
            return;
        }

        if (isMember(superiorPlayer)) {
            removeMember(superiorPlayer, MemberRemoveReason.KICK);
        }

        plugin.getMenus().refreshIslandBannedPlayers(this);

        superiorPlayer.runIfOnline(player -> {
            try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                if (isInside(player.getLocation(wrapper.getHandle()))) {
                    superiorPlayer.teleport(plugin.getGrid().getSpawnIsland());
                }
            }
        });

        IslandsDatabaseBridge.addBannedPlayer(this, superiorPlayer,
                whom == null ? CONSOLE_UUID : whom.getUniqueId(), System.currentTimeMillis());
    }

    @Override
    public void unbanMember(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        Log.debug(Debug.UNBAN_PLAYER, this.owner.getName(), superiorPlayer.getName());

        boolean unbannedPlayer = this.bannedPlayers.remove(superiorPlayer);

        // This player is not banned from the island.
        if (!unbannedPlayer) {
            return;
        }

        plugin.getMenus().refreshIslandBannedPlayers(this);
        IslandsDatabaseBridge.removeBannedPlayer(this, superiorPlayer);
    }

    /*
     *  Coop related methods
     */

    @Override
    public List<SuperiorPlayer> getCoopPlayers() {
        return new SequentialListBuilder<SuperiorPlayer>().build(this.coopPlayers);
    }

    @Override
    public boolean isCoop(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        return plugin.getSettings().isCoopMembers() && this.coopPlayers.contains(superiorPlayer);
    }

    @Override
    public void addCoop(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        Log.debug(Debug.ADD_COOP, this.owner.getName(), superiorPlayer.getName());

        boolean addedCoop = this.coopPlayers.add(superiorPlayer);

        // This player is already a coop member of the island.
        if (!addedCoop) {
            return;
        }

        superiorPlayer.addCoop(this);
        plugin.getMenus().refreshCoops(this);
    }

    @Override
    public void removeCoop(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        Log.debug(Debug.REMOVE_COOP, this.owner.getName(), superiorPlayer.getName());

        boolean removedCoop = this.coopPlayers.remove(superiorPlayer);

        // This player is not a coop member of the island.
        if (!removedCoop) {
            return;
        }

        superiorPlayer.removeCoop(this);

        superiorPlayer.runIfOnline(player -> {
            try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                if (isLocked() && isInside(player.getLocation(wrapper.getHandle()))) {
                    MenuView<?, ?> openedView = superiorPlayer.getOpenedView();

                    if (openedView != null) {
                        openedView.closeView();
                    }

                    superiorPlayer.teleport(plugin.getGrid().getSpawnIsland());
                }
            }
        });

        plugin.getMenus().refreshCoops(this);
    }

    @Override
    public int getCoopLimit() {
        return this.coopLimit.readAndGet(IntValue::get);
    }

    @Override
    public int getCoopLimitRaw() {
        return this.coopLimit.readAndGet(coopLimit ->
                coopLimit.getNonSynced(IslandUpgradeConstants.SYNCED_VALUE));
    }

    @Override
    public void setCoopLimit(int coopLimit) {
        int finalCoopLimit = Math.max(IslandUpgradeConstants.NO_LIMIT_VALUE, coopLimit);

        Log.debug(Debug.SET_COOP_LIMIT, this.owner.getName(), finalCoopLimit);

        IntValue oldCoopLimit = this.coopLimit.set(IntValue.fixed(finalCoopLimit));

        if (finalCoopLimit == IntValue.getNonSynced(oldCoopLimit, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveCoopLimit(this);
    }

    /*
     *  Team related methods
     */

    @Override
    public List<SuperiorPlayer> getInvitedPlayers() {
        return new SequentialListBuilder<SuperiorPlayer>().build(this.invitedPlayers);
    }

    @Override
    public boolean isInvited(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        return this.invitedPlayers.contains(superiorPlayer);
    }

    @Override
    public void inviteMember(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        Log.debug(Debug.INVITE_MEMBER, this.owner.getName(), superiorPlayer.getName());

        this.invitedPlayers.add(superiorPlayer);
        superiorPlayer.addInvite(this);

        // Revoke the invite after 5 minutes.
        registerTask(BukkitExecutor.sync(() -> revokeInvite(superiorPlayer), 6000L));
    }

    @Override
    public void revokeInvite(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        Log.debug(Debug.REVOKE_INVITE, this.owner.getName(), superiorPlayer.getName());

        this.invitedPlayers.remove(superiorPlayer);
        superiorPlayer.removeInvite(this);
    }

    @Override
    public List<SuperiorPlayer> getIslandMembers(boolean includeOwner) {
        List<SuperiorPlayer> membersBuilder = this.members.readAndGet(members ->
                new SequentialListBuilder<SuperiorPlayer>().mutable().build(members));

        if (includeOwner) {
            membersBuilder.add(this.owner);
        }

        return membersBuilder.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(membersBuilder);
    }

    @Override
    public List<SuperiorPlayer> getIslandMembers(PlayerRole... playerRoles) {
        Preconditions.checkNotNull(playerRoles, "playerRoles parameter cannot be null.");

        List<PlayerRole> rolesToFilter = Arrays.asList(playerRoles);
        List<SuperiorPlayer> membersBuilder = this.members.readAndGet(members ->
                new SequentialListBuilder<SuperiorPlayer>().mutable().filter(superiorPlayer ->
                        rolesToFilter.contains(superiorPlayer.getPlayerRole())).build(members));


        if (rolesToFilter.contains(SPlayerRole.lastRole())) {
            membersBuilder.add(this.owner);
        }

        return membersBuilder.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(membersBuilder);
    }

    @Override
    public boolean isMember(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        return this.owner.equals(superiorPlayer.getIslandLeader());
    }

    @Override
    public void addMember(SuperiorPlayer superiorPlayer, PlayerRole playerRole) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");
        Preconditions.checkNotNull(playerRole, "playerRole parameter cannot be null.");

        Log.debug(Debug.ADD_MEMBER, this.owner.getName(), superiorPlayer.getName(), playerRole);

        boolean addedMember = this.members.writeAndGet(members -> members.add(superiorPlayer));

        // This player is already a member of the island.
        if (!addedMember) {
            return;
        }

        // Remove player from being cooped, invited and its ratings.
        removeCoop(superiorPlayer);
        revokeInvite(superiorPlayer);
        removeRating(superiorPlayer);

        superiorPlayer.setIsland(this);

        if (PluginEventsFactory.callPlayerChangeRoleEvent(superiorPlayer, playerRole)) {
            superiorPlayer.setPlayerRole(playerRole);
        } else {
            superiorPlayer.setPlayerRole(SPlayerRole.defaultRole());
        }

        plugin.getMenus().refreshMembers(this);

        updateLastTime();

        ClearActions.runClearActions(superiorPlayer, plugin.getSettings().getClearActionsOnJoin(),
                plugin.getSettings().isTeleportOnJoin() ? this : null);

        if (superiorPlayer.isOnline()) {
            updateIslandFly(superiorPlayer);
            setCurrentlyActive();
        }

        IslandsDatabaseBridge.addMember(this, superiorPlayer, System.currentTimeMillis());
    }

    @Deprecated
    @Override
    public void kickMember(SuperiorPlayer superiorPlayer) {
        removeMember(superiorPlayer, MemberRemoveReason.KICK);
    }

    @Override
    public void removeMember(SuperiorPlayer superiorPlayer, MemberRemoveReason reason) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");
        Preconditions.checkNotNull(reason, "memberRemoveReason parameter cannot be null.");
        Preconditions.checkArgument(!superiorPlayer.equals(getOwner()), "superiorPlayer cannot be island owner.");

        removeMemberInternal(superiorPlayer, reason);
    }

    private void removeMemberInternal(SuperiorPlayer superiorPlayer, MemberRemoveReason reason) {
        if (reason == MemberRemoveReason.KICK) {
            Log.debug(Debug.KICK_MEMBER, getOwner().getName(), superiorPlayer.getName());
        } else if (reason == MemberRemoveReason.LEAVE) {
            Log.debug(Debug.LEAVE_ISLAND, getOwner().getName(), superiorPlayer.getName());
        }

        if (!superiorPlayer.equals(owner)) {
            boolean removedMember = this.members.writeAndGet(members -> members.remove(superiorPlayer));

            if (!removedMember) {
                // If the remove method failed, we iterate through all the members and remove the member manually.
                // Should fix issues if members are not in the correct order.
                // Reference: https://github.com/BG-Software-LLC/SuperiorSkyblock2/issues/734
                removedMember = this.members.writeAndGet(members -> members.removeIf(superiorPlayer::equals));
            }

            // This player is not a member of the island.
            if (!removedMember) {
                return;
            }
        }

        boolean isInside = superiorPlayer.isInsideIsland();
        superiorPlayer.setIsland(null);

        if (reason == MemberRemoveReason.DISBAND) {
            ClearActions.runClearActions(superiorPlayer, plugin.getSettings().getClearActionsOnDisband(),
                    isInside ? plugin.getGrid().getSpawnIsland() : null);
        } else if (reason == MemberRemoveReason.KICK) {
            boolean shouldTeleport = plugin.getSettings().isTeleportOnKick() && isInside;

            ClearActions.runClearActions(superiorPlayer, plugin.getSettings().getClearActionsOnKick(),
                    shouldTeleport ? plugin.getGrid().getSpawnIsland() : null);

            if (!shouldTeleport) {
                updateIslandFly(superiorPlayer);
            }
        } else if (reason == MemberRemoveReason.LEAVE) {
            boolean shouldTeleport = plugin.getSettings().isTeleportOnLeave() && isInside;

            ClearActions.runClearActions(superiorPlayer, plugin.getSettings().getClearActionsOnLeave(),
                    shouldTeleport ? plugin.getGrid().getSpawnIsland() : null);

            if (!shouldTeleport) {
                updateIslandFly(superiorPlayer);
            }
        }

        superiorPlayer.runIfOnline(player -> {
            MenuView<?, ?> openedView = superiorPlayer.getOpenedView();

            if (openedView != null) {
                openedView.closeView();
            }
        });

        plugin.getMissions().getPlayerMissions().forEach(mission -> {
            MissionData missionData = plugin.getMissions().getMissionData(mission).orElse(null);

            if (missionData == null) {
                return;
            }

            if ((reason == MemberRemoveReason.DISBAND && missionData.isDisbandReset()) ||
                    ((reason == MemberRemoveReason.KICK || reason == MemberRemoveReason.LEAVE) && missionData.isLeaveReset())) {
                superiorPlayer.resetMission(mission);
            }
        });

        if (reason == MemberRemoveReason.KICK || reason == MemberRemoveReason.LEAVE) {
            plugin.getMenus().destroyMemberManage(superiorPlayer);
            plugin.getMenus().destroyMemberRole(superiorPlayer);
            plugin.getMenus().refreshMembers(this);

            IslandsDatabaseBridge.removeMember(this, superiorPlayer);
        }
    }

    @Override
    public int getTeamLimit() {
        return this.teamLimit.readAndGet(IntValue::get);
    }

    @Override
    public int getTeamLimitRaw() {
        return this.teamLimit.readAndGet(teamLimit ->
                teamLimit.getNonSynced(IslandUpgradeConstants.SYNCED_VALUE));
    }

    @Override
    public void setTeamLimit(int teamLimit) {
        int finalTeamLimit = Math.max(IslandUpgradeConstants.NO_LIMIT_VALUE, teamLimit);

        Log.debug(Debug.SET_TEAM_LIMIT, this.owner.getName(), finalTeamLimit);

        IntValue oldTeamLimit = this.teamLimit.set(IntValue.fixed(finalTeamLimit));

        if (!oldTeamLimit.isSynced() &&
                finalTeamLimit == IntValue.getNonSynced(oldTeamLimit, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveTeamLimit(this);
    }

    @Override
    public Map<PlayerRole, Integer> getRoleLimits() {
        if (this.roleLimits.readAndGet(Int2ObjectMapView::isEmpty)) {
            return Collections.emptyMap();
        }

        Map<PlayerRole, Integer> roleLimitsBuilder = new HashMap<>();

        this.roleLimits.read(roleLimits -> {
            Iterator<Int2ObjectMapView.Entry<IntValue>> iterator = roleLimits.entryIterator();

            while (iterator.hasNext()) {
                Int2ObjectMapView.Entry<IntValue> entry = iterator.next();

                PlayerRole playerRole = plugin.getRoles().getPlayerRoleFromId(entry.getKey());

                if (playerRole != null) {
                    roleLimitsBuilder.put(playerRole, entry.getValue().get());
                }
            }
        });

        return roleLimitsBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(roleLimitsBuilder);
    }

    @Override
    public Map<PlayerRole, Integer> getCustomRoleLimits() {
        if (this.roleLimits.readAndGet(Int2ObjectMapView::isEmpty)) {
            return Collections.emptyMap();
        }

        Map<PlayerRole, Integer> roleLimitsBuilder = new HashMap<>();

        this.roleLimits.read(roleLimits -> {
            Iterator<Int2ObjectMapView.Entry<IntValue>> iterator = roleLimits.entryIterator();

            while (iterator.hasNext()) {
                Int2ObjectMapView.Entry<IntValue> entry = iterator.next();

                if (!entry.getValue().isSynced()) {
                    PlayerRole playerRole = plugin.getRoles().getPlayerRoleFromId(entry.getKey());

                    if (playerRole != null) {
                        roleLimitsBuilder.put(playerRole, entry.getValue().get());
                    }
                }
            }
        });

        return roleLimitsBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(roleLimitsBuilder);
    }

    @Override
    public int getRoleLimit(PlayerRole playerRole) {
        Preconditions.checkNotNull(playerRole, "playerRole parameter cannot be null.");

        IntValue roleLimit = this.roleLimits.readAndGet(roleLimits -> roleLimits.get(playerRole.getId()));

        return roleLimit == null ? IslandUpgradeConstants.NO_LIMIT_VALUE : roleLimit.get();
    }

    @Override
    public int getRoleLimitRaw(PlayerRole playerRole) {
        Preconditions.checkNotNull(playerRole, "playerRole parameter cannot be null.");

        return IntValue.getNonSynced(this.roleLimits.readAndGet(roleLimits ->
                roleLimits.get(playerRole.getId())), IslandUpgradeConstants.SYNCED_VALUE);
    }

    @Override
    public void setRoleLimit(PlayerRole playerRole, int roleLimit) {
        Preconditions.checkNotNull(playerRole, "playerRole parameter cannot be null.");

        int finalRoleLimit = Math.max(IslandUpgradeConstants.NO_LIMIT_VALUE, roleLimit);

        Log.debug(Debug.SET_ROLE_LIMIT, owner.getName(), playerRole.getName(), finalRoleLimit);

        IntValue oldRoleLimit = this.roleLimits.writeAndGet(roleLimits ->
                roleLimits.put(playerRole.getId(), IntValue.fixed(finalRoleLimit)));

        if (oldRoleLimit != null && !oldRoleLimit.isSynced() &&
                finalRoleLimit == IntValue.getNonSynced(oldRoleLimit, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveRoleLimit(this, playerRole, finalRoleLimit);
    }

    @Override
    public void removeRoleLimit(PlayerRole playerRole) {
        Preconditions.checkNotNull(playerRole, "playerRole parameter cannot be null.");

        Log.debug(Debug.REMOVE_ROLE_LIMIT, owner.getName(), playerRole.getName());

        boolean removed = this.roleLimits.writeAndGet(roleLimits -> {
            IntValue oldRoleLimit = roleLimits.get(playerRole.getId());

            if (oldRoleLimit == null || oldRoleLimit.isSynced()) {
                return false;
            }

            roleLimits.remove(playerRole.getId());
            return true;
        });

        if (!removed) {
            return;
        }

        IslandsDatabaseBridge.removeRoleLimit(this, playerRole);

        syncRoleLimit(DefaultUpgradeLevel.getInstance(), playerRole);
        plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                syncRoleLimit((SUpgradeLevel) getUpgradeLevel(upgrade), playerRole));
    }

    @Override
    public void clearRoleLimits() {
        Log.debug(Debug.CLEAR_ROLE_LIMITS, this.owner.getName());

        List<PlayerRole> customRoleLimits = this.roleLimits.writeAndGet(roleLimits -> {
            List<PlayerRole> rolesToSync = new LinkedList<>();

            Iterator<Int2ObjectMapView.Entry<IntValue>> iterator = roleLimits.entryIterator();
            while (iterator.hasNext()) {
                Int2ObjectMapView.Entry<IntValue> entry = iterator.next();

                if (!entry.getValue().isSynced()) {
                    PlayerRole playerRole = plugin.getRoles().getPlayerRoleFromId(entry.getKey());

                    if (playerRole != null) {
                        rolesToSync.add(playerRole);
                    }

                    iterator.remove();
                }
            }

            return rolesToSync;
        });

        if (customRoleLimits == null || customRoleLimits.isEmpty()) {
            return;
        }

        IslandsDatabaseBridge.clearRoleLimits(this);

        for (PlayerRole playerRole : customRoleLimits) {
            syncRoleLimit(DefaultUpgradeLevel.getInstance(), playerRole);
            plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                    syncRoleLimit((SUpgradeLevel) getUpgradeLevel(upgrade), playerRole));
        }
    }

    /*
     *  Visitor related methods
     */

    @Override
    public List<SuperiorPlayer> getIslandVisitors() {
        return getIslandVisitors(true);
    }

    @Override
    public List<SuperiorPlayer> getIslandVisitors(boolean vanishPlayers) {
        return this.playersInside.readAndGet(playersInside ->
                new SequentialListBuilder<SuperiorPlayer>().filter(superiorPlayer ->
                                !isMember(superiorPlayer) && (vanishPlayers || superiorPlayer.isShownAsOnline()))
                        .build(playersInside));
    }

    @Override
    public List<SuperiorPlayer> getUniqueVisitors() {
        return this.uniqueVisitors.readAndGet(uniqueVisitors ->
                new SequentialListBuilder<SuperiorPlayer>().build(uniqueVisitors, UniqueVisitor::getSuperiorPlayer));
    }

    @Override
    public List<Pair<SuperiorPlayer, Long>> getUniqueVisitorsWithTimes() {
        return this.uniqueVisitors.readAndGet(uniqueVisitors ->
                new SequentialListBuilder<Pair<SuperiorPlayer, Long>>().build(uniqueVisitors, UniqueVisitor::toPair));
    }

    @Override
    public boolean isVisitor(SuperiorPlayer superiorPlayer, boolean includeCoopStatus) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        return !isMember(superiorPlayer) && (!includeCoopStatus || !isCoop(superiorPlayer));
    }

    @Override
    public List<SuperiorPlayer> getAllPlayersInside() {
        return this.playersInside.readAndGet(playersInside ->
                new SequentialListBuilder<SuperiorPlayer>().filter(SuperiorPlayer::isOnline).build(playersInside));
    }

    @Override
    public void setPlayerInside(SuperiorPlayer superiorPlayer, boolean inside) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        if (inside) {
            Log.debug(Debug.ENTER_ISLAND, this.owner.getName(), superiorPlayer.getName());
        } else {
            Log.debug(Debug.LEAVE_ISLAND, this.owner.getName(), superiorPlayer.getName());
        }

        boolean changePlayers = this.playersInside.writeAndGet(playersInside -> {
            if (inside) {
                return playersInside.add(superiorPlayer);
            } else {
                return playersInside.remove(superiorPlayer);
            }
        });

        // The players inside the player weren't changed.
        if (!changePlayers) {
            return;
        }

        plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_PLAYERS, this);

        if (!isMember(superiorPlayer) && superiorPlayer.isShownAsOnline()) {
            Optional<UniqueVisitor> uniqueVisitorOptional = this.uniqueVisitors.readAndGet(uniqueVisitors ->
                    uniqueVisitors.stream().filter(pair -> pair.getSuperiorPlayer().equals(superiorPlayer)).findFirst());

            long visitTime = System.currentTimeMillis();

            boolean updateVisitor;

            if (uniqueVisitorOptional.isPresent()) {
                uniqueVisitorOptional.get().setLastVisitTime(visitTime);
                updateVisitor = true;
            } else {
                updateVisitor = this.uniqueVisitors.writeAndGet(uniqueVisitors ->
                        uniqueVisitors.add(new UniqueVisitor(superiorPlayer, visitTime)));
            }

            if (updateVisitor) {
                plugin.getMenus().refreshUniqueVisitors(this);

                IslandsDatabaseBridge.saveVisitor(this, superiorPlayer, visitTime);
            }
        }

        updateLastTime();

        plugin.getMenus().refreshVisitors(this);
    }

    @Override
    public boolean anyPlayerInsideMatches(Predicate<SuperiorPlayer> predicate) {
        Preconditions.checkNotNull(predicate, "predicate parameter cannot be null.");

        return playersInside.readAndGet(predicate, ANY_PLAYER_MATCHES);
    }

    @Override
    public int countPlayersInside(Predicate<SuperiorPlayer> predicate) {
        Preconditions.checkNotNull(predicate, "predicate parameter cannot be null.");

        return playersInside.readAndGet(predicate, COUNT_PLAYERS_MATCHES);
    }

    /*
     *  Location related methods
     */

    @Override
    public Location getCenter(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        World world = plugin.getGrid().getIslandsWorld(this, dimension);

        Preconditions.checkNotNull(world, "Couldn't find world for dimension " + dimension + ".");

        return this.center.toWorldPosition().toLocation(world);
    }

    @Override
    public BlockPosition getCenterPosition() {
        return center;
    }

    @Override
    public CompletableFuture<World> accessIslandWorld(Dimension dimension) {
        CompletableFuture<World> completableFuture = new CompletableFuture<>();
        IslandWorlds.accessIslandWorldAsync(this, dimension, true, islandWorldResult -> {
            islandWorldResult.ifRight(completableFuture::completeExceptionally).ifLeft(completableFuture::complete);
        });
        return completableFuture;
    }

    @Override
    public Location getIslandHome(Dimension dimension) {
        WorldPosition islandHome = getIslandHomePosition(dimension);
        return islandHome == null ? null : IslandWorlds.setWorldToLocation(this, dimension, islandHome);
    }

    @Override
    public WorldPosition getIslandHomePosition(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        WorldPosition islandHome = islandHomes.readAndGet(islandHomes -> islandHomes.get(dimension));

        return islandHome == null ? this.center.toWorldPosition() : islandHome;
    }

    @Override
    public Map<Dimension, Location> getIslandHomesAsDimensions() {
        Map<Dimension, Location> islandHomes = this.islandHomes.readAndGet(map ->
                map.collect(Dimension.values(), this::worldPositionToLocation));
        return islandHomes.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(islandHomes);
    }

    @Override
    public Map<Dimension, WorldPosition> getIslandHomes() {
        Map<Dimension, WorldPosition> islandHomes = this.islandHomes.readAndGet(map ->
                map.collect(Dimension.values()));
        return islandHomes.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(islandHomes);
    }

    @Override
    public void setIslandHome(Location homeLocation) {
        Preconditions.checkNotNull(homeLocation, "homeLocation parameter cannot be null.");
        Preconditions.checkNotNull(homeLocation.getWorld(), "homeLocation's world cannot be null.");
        Preconditions.checkArgument(isInside(homeLocation), "homeLocation must be inside island.");

        Dimension dimension = plugin.getProviders().getWorldsProvider().getIslandsWorldDimension(homeLocation.getWorld());
        setIslandHome(dimension, SWorldPosition.of(homeLocation));
    }

    @Override
    public void setIslandHome(Dimension dimension, @Nullable Location homeLocation) {
        setIslandHome(dimension, homeLocation == null ? null : SWorldPosition.of(homeLocation));
    }

    @Override
    public void setIslandHome(Dimension dimension, @Nullable WorldPosition homePosition) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        Log.debug(Debug.SET_ISLAND_HOME, owner.getName(), dimension, homePosition);

        WorldPosition newHome = adjustPositionToCenterOfBlock(homePosition);

        WorldPosition oldHome = islandHomes.writeAndGet(islandHomes ->
                newHome == null ? islandHomes.remove(dimension) : islandHomes.put(dimension, newHome));

        if (!Objects.equals(oldHome, newHome))
            IslandsDatabaseBridge.saveIslandHome(this, dimension, newHome);
    }

    @Nullable
    @Override
    public Location getVisitorsLocation(Dimension unused) {
        WorldPosition visitorsPosition = getVisitorsPosition(null /*unused*/);
        return visitorsPosition == null ? null : IslandWorlds.setWorldToLocation(
                this, plugin.getSettings().getWorlds().getDefaultWorldDimension(), visitorsPosition);
    }

    @Override
    public WorldPosition getVisitorsPosition(Dimension unused) {
        Dimension defaultWorldDimension = plugin.getSettings().getWorlds().getDefaultWorldDimension();
        return this.visitorHomes.readAndGet(visitorHomes ->
                visitorHomes.get(defaultWorldDimension));
    }

    @Override
    public void setVisitorsLocation(@Nullable Location visitorsLocation) {
        setVisitorsLocation(null /*unused*/, visitorsLocation == null ? null : SWorldPosition.of(visitorsLocation));
    }

    @Override
    public void setVisitorsLocation(Dimension unused, @Nullable WorldPosition visitorsPosition) {
        Log.debug(Debug.SET_VISITOR_HOME, owner.getName(), visitorsPosition);

        Dimension defaultWorldDimension = plugin.getSettings().getWorlds().getDefaultWorldDimension();

        WorldPosition newHome = adjustPositionToCenterOfBlock(visitorsPosition);

        WorldPosition oldHome = visitorHomes.writeAndGet(visitorHomes ->
                newHome == null ? visitorHomes.remove(defaultWorldDimension) : visitorHomes.put(defaultWorldDimension, newHome));

        if (!Objects.equals(oldHome, newHome))
            IslandsDatabaseBridge.saveVisitorLocation(this, defaultWorldDimension, newHome);
    }

    @Override
    public Location getMinimum() {
        int islandDistance = (int) Math.round(plugin.getSettings().getMaxIslandSize() *
                (plugin.getSettings().isBuildOutsideIsland() ? 1.5 : 1D));
        return getCenter(plugin.getSettings().getWorlds().getDefaultWorldDimension()).subtract(islandDistance, 0, islandDistance);
    }

    @Override
    public BlockPosition getMinimumPosition() {
        int islandDistance = (int) Math.round(plugin.getSettings().getMaxIslandSize() *
                (plugin.getSettings().isBuildOutsideIsland() ? 1.5 : 1D));
        return getCenterPosition().offset(-islandDistance, 0, -islandDistance);
    }

    @Override
    public Location getMinimumProtected() {
        int islandSize = getIslandSize();
        return getCenter(plugin.getSettings().getWorlds().getDefaultWorldDimension()).subtract(islandSize, 0, islandSize);
    }

    @Override
    public BlockPosition getMinimumProtectedPosition() {
        int islandSize = getIslandSize();
        return getCenterPosition().offset(-islandSize, 0, -islandSize);
    }

    @Override
    public Location getMaximum() {
        int islandDistance = (int) Math.round(plugin.getSettings().getMaxIslandSize() *
                (plugin.getSettings().isBuildOutsideIsland() ? 1.5 : 1D));
        return getCenter(plugin.getSettings().getWorlds().getDefaultWorldDimension()).add(islandDistance, 0, islandDistance);
    }

    @Override
    public BlockPosition getMaximumPosition() {
        int islandDistance = (int) Math.round(plugin.getSettings().getMaxIslandSize() *
                (plugin.getSettings().isBuildOutsideIsland() ? 1.5 : 1D));
        return getCenterPosition().offset(islandDistance, 0, islandDistance);
    }

    @Override
    public Location getMaximumProtected() {
        int islandSize = getIslandSize();
        return getCenter(plugin.getSettings().getWorlds().getDefaultWorldDimension()).add(islandSize, 0, islandSize);
    }

    @Override
    public BlockPosition getMaximumProtectedPosition() {
        int islandSize = getIslandSize();
        return getCenterPosition().offset(islandSize, 0, islandSize);
    }

    @Override
    public List<Chunk> getAllChunks() {
        return getAllChunks(0);
    }

    @Override
    public List<Chunk> getAllChunks(int flags) {
        List<Chunk> chunks = new LinkedList<>();

        for (Dimension dimension : Dimension.values()) {
            // Dimensions that are not enabled have no world, and therefore no chunks.
            World world = plugin.getGrid().getIslandsWorld(this, dimension);
            if (world != null)
                chunks.addAll(getAllChunksInternal(world, flags));
        }

        return Collections.unmodifiableList(chunks);
    }

    @Override
    public List<Chunk> getAllChunks(Dimension dimension) {
        return getAllChunks(dimension, 0);
    }

    @Override
    public List<Chunk> getAllChunks(Dimension dimension, @IslandChunkFlags int flags) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null");

        return getAllChunksInternal(getCenter(dimension).getWorld(), flags);
    }

    private List<Chunk> getAllChunksInternal(World world, @IslandChunkFlags int flags) {
        return new SequentialListBuilder<Chunk>().build(IslandUtils.getChunkCoords(this, WorldInfo.of(world), flags),
                chunkPosition -> world.getChunkAt(chunkPosition.getX(), chunkPosition.getZ()));
    }

    @Override
    public List<Chunk> getLoadedChunks() {
        return getLoadedChunks(0);
    }

    @Override
    public List<Chunk> getLoadedChunks(@IslandChunkFlags int flags) {
        List<Chunk> chunks = new LinkedList<>();

        for (Dimension dimension : Dimension.values()) {
            // Dimensions that are not enabled have no world, and therefore no chunks.
            // Lazy worlds providers may return info of worlds that are not loaded, which have no loaded chunks.
            WorldInfo worldInfo = plugin.getGrid().getIslandsWorldInfo(this, dimension);
            if (worldInfo != null && Bukkit.getWorld(worldInfo.getName()) != null)
                chunks.addAll(getLoadedChunksInternal(worldInfo, flags));
        }

        return Collections.unmodifiableList(chunks);
    }

    @Override
    public List<Chunk> getLoadedChunks(Dimension dimension) {
        return getLoadedChunks(dimension, 0);
    }

    @Override
    public List<Chunk> getLoadedChunks(Dimension dimension, @IslandChunkFlags int flags) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null");

        WorldInfo worldInfo = plugin.getGrid().getIslandsWorldInfo(this, dimension);

        return getLoadedChunksInternal(worldInfo, flags);
    }

    private List<Chunk> getLoadedChunksInternal(WorldInfo worldInfo, @IslandChunkFlags int flags) {
        return new SequentialListBuilder<Chunk>().filter(Objects::nonNull).build(
                IslandUtils.getChunkCoords(this, worldInfo, flags), plugin.getNMSChunks()::getChunkIfLoaded);
    }

    @Override
    public List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension) {
        return getAllChunksAsync(dimension, 0);
    }

    @Override
    public List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension, @IslandChunkFlags int flags) {
        return getAllChunksAsync(dimension, flags, null);
    }

    @Override
    public List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension,
                                                            @Nullable Consumer<Chunk> onChunkLoad) {
        return getAllChunksAsync(dimension, 0, onChunkLoad);
    }

    @Override
    public List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension, @IslandChunkFlags int flags,
                                                            @Nullable Consumer<Chunk> onChunkLoad) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null");

        WorldInfo worldInfo = plugin.getGrid().getIslandsWorldInfo(this, dimension);
        return IslandUtils.getAllChunksAsync(this, worldInfo, flags, ChunkLoadReason.API_REQUEST, onChunkLoad);
    }

    @Override
    public void resetChunks() {
        resetChunks((Runnable) null);
    }

    @Override
    public void resetChunks(@Nullable Runnable onFinish) {
        resetChunks(0, onFinish);
    }

    @Override
    public void resetChunks(Dimension dimension) {
        resetChunks(dimension, 0);
    }

    @Override
    public void resetChunks(Dimension dimension, @Nullable Runnable onFinish) {
        resetChunks(dimension, 0, onFinish);
    }

    @Override
    public void resetChunks(@IslandChunkFlags int flags) {
        resetChunks(flags, null);
    }

    @Override
    public void resetChunks(@IslandChunkFlags int flags, @Nullable Runnable onFinish) {
        final int realFlags = flags | IslandChunkFlags.NO_EMPTY_CHUNKS;

        List<Dimension> dimensionList = new LinkedList<>();

        for (Dimension dimension : Dimension.values()) {
            if (plugin.getProviders().getWorldsProvider().isDimensionEnabled(dimension) && wasSchematicGenerated(dimension)) {
                dimensionList.add(dimension);
            }
        }

        List<World> customWorlds = plugin.getGrid().getRegisteredWorlds();

        SynchronizedTasks synchronizedTasks = new SynchronizedTasks(dimensionList.size() + customWorlds.size(), onFinish);

        customWorlds.forEach(registeredWorld -> {
            WorldInfo worldInfo = WorldInfo.of(registeredWorld);
            List<ChunkPosition> chunkPositions = IslandUtils.getChunkCoords(this, worldInfo, realFlags);
            if (!chunkPositions.isEmpty()) {
                IslandUtils.deleteChunks(this, chunkPositions, synchronizedTasks::notifyTaskComplete);
            } else {
                synchronizedTasks.notifyTaskComplete();
            }
        });

        dimensionList.forEach(dimension -> {
            IslandWorlds.accessIslandWorldAsync(this, dimension, true, result -> {
                result.ifLeft(world -> {
                    WorldInfo worldInfo = plugin.getGrid().getIslandsWorldInfo(this, dimension);
                    List<ChunkPosition> chunkPositions = IslandUtils.getChunkCoords(this, worldInfo, realFlags);
                    if (!chunkPositions.isEmpty()) {
                        IslandUtils.deleteChunks(this, chunkPositions, synchronizedTasks::notifyTaskComplete);
                    } else {
                        synchronizedTasks.notifyTaskComplete();
                    }
                }).ifRight(error -> {
                    synchronizedTasks.notifyTaskComplete();
                    throw new RuntimeException(error);
                });
            });
        });

        synchronizedTasks.waitAllAsync();
    }

    @Override
    public void resetChunks(Dimension dimension, @IslandChunkFlags int flags) {
        resetChunks(dimension, flags, null);
    }

    @Override
    public void resetChunks(Dimension dimension, @IslandChunkFlags int flags, @Nullable Runnable onFinish) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null");

        IslandWorlds.accessIslandWorldAsync(this, dimension, true, result -> {
            result.ifRight(error -> {
                throw new RuntimeException(error);
            }).ifLeft(world -> {
                WorldInfo worldInfo = plugin.getGrid().getIslandsWorldInfo(this, dimension);
                List<ChunkPosition> chunkPositions = IslandUtils.getChunkCoords(this, worldInfo, flags | IslandChunkFlags.NO_EMPTY_CHUNKS);
                if (!chunkPositions.isEmpty()) {
                    IslandUtils.deleteChunks(this, chunkPositions, onFinish);
                } else if (onFinish != null) {
                    onFinish.run();
                }
            });
        });
    }

    @Override
    public boolean isInside(Location location) {
        return isInside(location, 0);
    }

    @Override
    public boolean isInside(Location location, int extraRadius) {
        return isInside(location, (double) extraRadius);
    }

    @Override
    public boolean isInside(Location location, double extraRadius) {
        Preconditions.checkNotNull(location, "location parameter cannot be null.");
        return isIslandWorld(location) && this.entireArea.expandAndIntercepts(location.getX(), location.getZ(), extraRadius);
    }

    @Override
    public boolean isInside(BlockPosition blockPosition) {
        return isInside(blockPosition, 0D);
    }

    @Override
    public boolean isInside(BlockPosition blockPosition, int extraRadius) {
        return isInside(blockPosition, (double) extraRadius);
    }

    @Override
    public boolean isInside(BlockPosition blockPosition, double extraRadius) {
        Preconditions.checkNotNull(blockPosition, "blockPosition parameter cannot be null.");
        return this.entireArea.expandAndIntercepts(blockPosition.getX(), blockPosition.getZ(), extraRadius);
    }

    @Override
    public boolean isInside(WorldPosition worldPosition) {
        return isInside(worldPosition, 0D);
    }

    @Override
    public boolean isInside(WorldPosition worldPosition, int extraRadius) {
        return isInside(worldPosition, (double) extraRadius);
    }

    @Override
    public boolean isInside(WorldPosition worldPosition, double extraRadius) {
        Preconditions.checkNotNull(worldPosition, "worldPosition parameter cannot be null.");
        return this.entireArea.expandAndIntercepts(worldPosition.getX(), worldPosition.getZ(), extraRadius);
    }

    @Override
    public boolean isInside(Chunk chunk) {
        Preconditions.checkNotNull(chunk, "chunk parameter cannot be null.");
        return isInside(chunk.getWorld(), chunk.getX(), chunk.getZ());
    }

    @Override
    public boolean isInside(World world, int chunkX, int chunkZ) {
        return isInside(world, chunkX, chunkZ, 0D);
    }

    @Override
    public boolean isInside(World world, int chunkX, int chunkZ, int extraRadius) {
        return isInside(world, chunkX, chunkZ, (double) extraRadius);
    }

    @Override
    public boolean isInside(World world, int chunkX, int chunkZ, double extraRadius) {
        Preconditions.checkNotNull(world, "world parameter cannot be null.");
        return isIslandWorld(world) && isInside(chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInside(WorldInfo worldInfo, int chunkX, int chunkZ) {
        return isInside(worldInfo, chunkX, chunkZ, 0D);
    }

    @Override
    public boolean isInside(WorldInfo worldInfo, int chunkX, int chunkZ, int extraRadius) {
        return isInside(worldInfo, chunkX, chunkZ, (double) extraRadius);
    }

    @Override
    public boolean isInside(WorldInfo worldInfo, int chunkX, int chunkZ, double extraRadius) {
        Preconditions.checkNotNull(worldInfo, "worldInfo parameter cannot be null.");
        return isIslandWorld(worldInfo) && isInside(chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInside(int chunkX, int chunkZ) {
        return isInside(chunkX, chunkZ, 0D);
    }

    @Override
    public boolean isInside(int chunkX, int chunkZ, int extraRadius) {
        return isInside(chunkX, chunkZ, (double) extraRadius);
    }

    @Override
    public boolean isInside(int chunkX, int chunkZ, double extraRadius) {
        return this.entireArea.expandRshiftAndIntercepts(chunkX, chunkZ, extraRadius, 4);
    }

    @Override
    public boolean isInsideRange(Location location) {
        return isInsideRange(location, 0);
    }

    @Override
    public boolean isInsideRange(Location location, int extraRadius) {
        return isInsideRange(location, (double) extraRadius);
    }

    @Override
    public boolean isInsideRange(Location location, double extraRadius) {
        Preconditions.checkNotNull(location, "location parameter cannot be null.");
        return isIslandWorld(location) && this.protectedArea.expandAndIntercepts(location.getX(), location.getZ(), extraRadius);
    }

    @Override
    public boolean isInsideRange(BlockPosition blockPosition) {
        return isInsideRange(blockPosition, 0D);
    }

    @Override
    public boolean isInsideRange(BlockPosition blockPosition, int extraRadius) {
        return isInsideRange(blockPosition, (double) extraRadius);
    }

    @Override
    public boolean isInsideRange(BlockPosition blockPosition, double extraRadius) {
        Preconditions.checkNotNull(blockPosition, "blockPosition parameter cannot be null.");
        return this.protectedArea.expandAndIntercepts(blockPosition.getX(), blockPosition.getZ(), extraRadius);
    }

    @Override
    public boolean isInsideRange(WorldPosition worldPosition) {
        return isInsideRange(worldPosition, 0D);
    }

    @Override
    public boolean isInsideRange(WorldPosition worldPosition, int extraRadius) {
        return isInsideRange(worldPosition, (double) extraRadius);
    }

    @Override
    public boolean isInsideRange(WorldPosition worldPosition, double extraRadius) {
        Preconditions.checkNotNull(worldPosition, "worldPosition parameter cannot be null.");
        return this.protectedArea.expandAndIntercepts(worldPosition.getX(), worldPosition.getZ(), extraRadius);
    }

    @Override
    public boolean isInsideRange(Chunk chunk) {
        return isInsideRange(chunk.getWorld(), chunk.getX(), chunk.getZ());
    }

    @Override
    public boolean isInsideRange(World world, int chunkX, int chunkZ) {
        return isInsideRange(world, chunkX, chunkZ, 0D);
    }

    @Override
    public boolean isInsideRange(World world, int chunkX, int chunkZ, int extraRadius) {
        return isInsideRange(world, chunkX, chunkZ, (double) extraRadius);
    }

    @Override
    public boolean isInsideRange(World world, int chunkX, int chunkZ, double extraRadius) {
        Preconditions.checkNotNull(world, "world parameter cannot be null.");
        return isIslandWorld(world) && isInsideRange(chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInsideRange(WorldInfo worldInfo, int chunkX, int chunkZ) {
        return isInsideRange(worldInfo, chunkX, chunkZ, 0D);
    }

    @Override
    public boolean isInsideRange(WorldInfo worldInfo, int chunkX, int chunkZ, int extraRadius) {
        return isInsideRange(worldInfo, chunkX, chunkZ, (double) extraRadius);
    }

    @Override
    public boolean isInsideRange(WorldInfo worldInfo, int chunkX, int chunkZ, double extraRadius) {
        Preconditions.checkNotNull(worldInfo, "worldInfo parameter cannot be null.");
        return isIslandWorld(worldInfo) && isInsideRange(chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInsideRange(int chunkX, int chunkZ) {
        return isInsideRange(chunkX, chunkZ, 0D);
    }

    @Override
    public boolean isInsideRange(int chunkX, int chunkZ, int extraRadius) {
        return isInsideRange(chunkX, chunkZ, (double) extraRadius);
    }

    @Override
    public boolean isInsideRange(int chunkX, int chunkZ, double extraRadius) {
        return this.protectedArea.expandRshiftAndIntercepts(chunkX, chunkZ, extraRadius, 4);
    }

    private boolean isIslandWorld(Location location) {
        return isIslandWorld(LazyWorldLocation.getWorldName(location));
    }

    private boolean isIslandWorld(@Nullable World world) {
        return world != null && isIslandWorld(world.getName());
    }

    private boolean isIslandWorld(@Nullable WorldInfo worldInfo) {
        return worldInfo != null && isIslandWorld(worldInfo.getName());
    }

    private boolean isIslandWorld(@Nullable String worldName) {
        if (worldName == null)
            return false;

        return plugin.getGrid().getIslandsWorldInfo(this, worldName) != null;
    }

    @Override
    public boolean isNormalEnabled() {
        return isDimensionEnabled(Dimension.getByName("NORMAL"));
    }

    @Override
    public void setNormalEnabled(boolean enabled) {
        setDimensionEnabled(Dimension.getByName("NORMAL"), enabled);
    }

    @Override
    public boolean isNetherEnabled() {
        return isDimensionEnabled(Dimension.getByName("NETHER"));
    }

    @Override
    public void setNetherEnabled(boolean enabled) {
        setDimensionEnabled(Dimension.getByName("NETHER"), enabled);
    }

    @Override
    public boolean isEndEnabled() {
        return isDimensionEnabled(Dimension.getByName("THE_END"));
    }

    @Override
    public void setEndEnabled(boolean enabled) {
        setDimensionEnabled(Dimension.getByName("THE_END"), enabled);
    }

    @Override
    public boolean isDimensionEnabled(Dimension dimension) {
        return plugin.getProviders().getWorldsProvider().isDimensionUnlocked(dimension) ||
                unlockedWorlds.readAndGet(unlockedWorlds -> unlockedWorlds.contains(dimension));
    }

    @Override
    public void setDimensionEnabled(Dimension dimension, boolean enabled) {
        Log.debug(Debug.SET_DIMENSION_ENABLED, owner.getName(), dimension.getName(), enabled);

        boolean updated = this.unlockedWorlds.writeAndGet(unlockedWorlds -> {
            return enabled ? unlockedWorlds.add(dimension) : unlockedWorlds.remove(dimension);
        });

        if (updated)
            IslandsDatabaseBridge.saveUnlockedWorlds(this);
    }

    @Override
    public Set<Dimension> getUnlockedWorlds() {
        return Collections.unmodifiableSet(this.unlockedWorlds.readAndGet(unlockedWorlds ->
                unlockedWorlds.collect(Dimension.values())));
    }

    /*
     *  Permissions related methods
     */

    @Override
    public boolean hasPermission(CommandSender sender, IslandPrivilege islandPrivilege) {
        Preconditions.checkNotNull(sender, "sender parameter cannot be null.");
        Preconditions.checkNotNull(islandPrivilege, "islandPrivilege parameter cannot be null.");

        return sender instanceof ConsoleCommandSender || hasPermission(plugin.getPlayers().getSuperiorPlayer(sender), islandPrivilege);
    }

    @Override
    public boolean hasPermission(SuperiorPlayer superiorPlayer, IslandPrivilege islandPrivilege) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");
        Preconditions.checkNotNull(islandPrivilege, "islandPrivilege parameter cannot be null.");

        PermissionNode playerNode = getPermissionNode(superiorPlayer);
        return superiorPlayer.hasBypassModeEnabled() || superiorPlayer.hasBypassPermission(islandPrivilege) ||
                superiorPlayer.hasPermissionWithoutOP("superior.admin.bypass.*") ||
                (playerNode != null && playerNode.hasPermission(islandPrivilege));
    }

    @Override
    public boolean hasPermission(PlayerRole playerRole, IslandPrivilege islandPrivilege) {
        Preconditions.checkNotNull(playerRole, "playerRole parameter cannot be null.");
        Preconditions.checkNotNull(islandPrivilege, "islandPrivilege parameter cannot be null.");

        return getRequiredPlayerRole(islandPrivilege).getWeight() <= playerRole.getWeight();
    }

    @Override
    public void setPermission(PlayerRole playerRole, IslandPrivilege islandPrivilege, boolean value) {
        if (value)
            this.setPermission(playerRole, islandPrivilege);
    }

    @Override
    public void setPermission(PlayerRole playerRole, IslandPrivilege islandPrivilege) {
        Preconditions.checkNotNull(playerRole, "playerRole parameter cannot be null.");
        Preconditions.checkNotNull(islandPrivilege, "islandPrivilege parameter cannot be null.");

        Log.debug(Debug.SET_PERMISSION, owner.getName(), playerRole, islandPrivilege);

        Integer oldRoleId = rolePermissions.put(islandPrivilege, playerRole.getId());

        if (oldRoleId != null && oldRoleId == playerRole.getId())
            return;

        if (islandPrivilege == IslandPrivileges.FLY) {
            getAllPlayersInside().forEach(this::updateIslandFly);
        } else if (islandPrivilege == IslandPrivileges.VILLAGER_TRADING) {
            getAllPlayersInside().forEach(superiorPlayer -> IslandUtils.updateTradingMenus(this, superiorPlayer));
        }

        IslandsDatabaseBridge.saveRolePermission(this, playerRole, islandPrivilege);
    }

    @Override
    public void resetPermissions() {
        Log.debug(Debug.RESET_PERMISSIONS, owner.getName());

        if (rolePermissions.isEmpty())
            return;

        rolePermissions.clear();

        getAllPlayersInside().forEach(superiorPlayer -> {
            updateIslandFly(superiorPlayer);
            IslandUtils.updateTradingMenus(this, superiorPlayer);
        });

        IslandsDatabaseBridge.clearRolePermissions(this);

        plugin.getMenus().refreshPermissions(this);
    }

    @Override
    public void setPermission(SuperiorPlayer superiorPlayer, IslandPrivilege islandPrivilege, boolean value) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");
        Preconditions.checkNotNull(islandPrivilege, "islandPrivilege parameter cannot be null.");

        Log.debug(Debug.SET_PERMISSION, owner.getName(),
                superiorPlayer.getName(), islandPrivilege, value);

        PlayerPrivilegeNode privilegeNode = playerPermissions.computeIfAbsent(superiorPlayer,
                s -> new PlayerPrivilegeNode(superiorPlayer, this));

        privilegeNode.setPermission(islandPrivilege, value);

        superiorPlayer.runIfOnline(player -> {
            try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                if (isInside(player.getLocation(wrapper.getHandle()))) {
                    if (islandPrivilege == IslandPrivileges.FLY) {
                        updateIslandFly(superiorPlayer);
                    } else if (islandPrivilege == IslandPrivileges.VILLAGER_TRADING) {
                        IslandUtils.updateTradingMenus(this, superiorPlayer);
                    }
                }
            }
        });

        IslandsDatabaseBridge.savePlayerPermission(this, superiorPlayer, islandPrivilege, value);

        plugin.getMenus().refreshPermissions(this, superiorPlayer);
    }

    @Override
    public void resetPermissions(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        Log.debug(Debug.RESET_PERMISSIONS, owner.getName(), superiorPlayer.getName());

        PlayerPrivilegeNode oldPrivilegeNode = playerPermissions.remove(superiorPlayer);

        if (oldPrivilegeNode == null)
            return;

        if (superiorPlayer.isOnline()) {
            updateIslandFly(superiorPlayer);
            IslandUtils.updateTradingMenus(this, superiorPlayer);
        }

        IslandsDatabaseBridge.clearPlayerPermission(this, superiorPlayer);

        plugin.getMenus().refreshPermissions(this, superiorPlayer);
    }

    @Override
    public PrivilegeNodeAbstract getPermissionNode(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");
        PlayerPrivilegeNode permissionNode = playerPermissions.get(superiorPlayer);
        return permissionNode != null ? permissionNode : new PlayerPrivilegeNode(superiorPlayer, this);
    }

    @Override
    public PlayerRole getRequiredPlayerRole(IslandPrivilege islandPrivilege) {
        Preconditions.checkNotNull(islandPrivilege, "islandPrivilege parameter cannot be null.");

        Integer playerRoleId = rolePermissions.get(islandPrivilege);

        if (playerRoleId != null)
            return plugin.getRoles().getPlayerRoleFromId(playerRoleId);

        // Called twice for every privilege check, so it uses a plain loop instead of a stream.
        boolean coopMembers = plugin.getSettings().isCoopMembers();
        PlayerRole coopRole = SPlayerRole.coopRole();
        PlayerRole requiredRole = null;

        for (PlayerRole playerRole : plugin.getRoles().getRoles()) {
            if (!coopMembers && playerRole == coopRole)
                continue;

            if ((requiredRole == null || playerRole.getWeight() < requiredRole.getWeight()) &&
                    ((SPlayerRole) playerRole).getDefaultPermissions().hasPermission(islandPrivilege))
                requiredRole = playerRole;
        }

        return requiredRole == null ? SPlayerRole.lastRole() : requiredRole;
    }

    @Override
    public Map<SuperiorPlayer, PermissionNode> getPlayerPermissions() {
        return Collections.unmodifiableMap(playerPermissions);
    }

    @Override
    public Map<IslandPrivilege, PlayerRole> getRolePermissions() {
        return Collections.unmodifiableMap(this.rolePermissions.entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> plugin.getRoles().getPlayerRoleFromId(entry.getValue())
        )));
    }

    /*
     *  General methods
     */

    @Override
    public boolean isSpawn() {
        return false;
    }

    @Override
    public String getName() {
        return plugin.getSettings().getIslandNames().isColorSupport() ? getFormattedName() : getStrippedName();
    }

    @Override
    public String getRawName() {
        return getStrippedName();
    }

    @Override
    public String getStrippedName() {
        return this.strippedName;
    }

    @Override
    public String getFormattedName() {
        return this.formattedName;
    }

    @Override
    public void setName(String islandName) {
        Preconditions.checkNotNull(islandName, "islandName parameter cannot be null.");

        String strippedName = Formatters.STRIP_COLOR_FORMATTER.format(islandName);

        Log.debug(Debug.SET_NAME, this.owner.getName(), strippedName);

        String oldName = this.strippedName;

        setNameInternal(islandName);

        if (Objects.equals(strippedName, oldName)) {
            return;
        }

        plugin.getGrid().getIslandsContainer().updateIslandName(this, oldName);

        IslandsDatabaseBridge.saveName(this);
    }

    private void setNameInternal(String name) {
        this.formattedName = Formatters.COLOR_FORMATTER.format(name);
        this.strippedName = Formatters.STRIP_COLOR_FORMATTER.format(name);
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public void setDescription(String description) {
        Preconditions.checkNotNull(description, "description parameter cannot be null.");

        Log.debug(Debug.SET_DESCRIPTION, owner.getName(), description);

        if (Objects.equals(this.description, description))
            return;

        this.description = description;

        IslandsDatabaseBridge.saveDescription(this);
    }

    @Override
    public void disbandIsland() {
        long profilerId = Profiler.start(ProfileType.DISBAND_ISLAND, 2);

        forEachIslandMember(EMPTY_IGNORED_MEMBERS, false, islandMember -> {
            removeMemberInternal(islandMember, MemberRemoveReason.DISBAND);
        });

        this.activeTasks.write(activeTasks -> {
            activeTasks.forEach(BukkitTask::cancel);
        });
        this.bankInterestTask.set((BukkitTask) null);

        invitedPlayers.forEach(invitedPlayer -> invitedPlayer.removeInvite(this));
        coopPlayers.forEach(coopPlayer -> coopPlayer.removeCoop(this));

        if (BuiltinModules.BANK.getConfiguration().hasDisbandRefund()) {
            BigDecimal disbandRefund = BuiltinModules.BANK.getConfiguration().getDisbandRefund();
            plugin.getProviders().depositMoney(getOwner(), islandBank.getBalance().multiply(disbandRefund));
        }

        plugin.getMissions().getIslandMissions().forEach(this::resetMission);

        resetChunks(IslandChunkFlags.ONLY_PROTECTED, () -> Profiler.end(profilerId));

        plugin.getGrid().deleteIsland(this);

        Profiler.end(profilerId);
    }

    @Override
    public boolean transferIsland(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        if (superiorPlayer.equals(owner))
            return false;

        SuperiorPlayer previousOwner = getOwner();

        if (!PluginEventsFactory.callIslandTransferEvent(this, previousOwner, superiorPlayer))
            return false;

        Log.debug(Debug.TRANSFER_ISLAND, owner.getName(), superiorPlayer.getName());

        //Kick member without saving to database
        members.write(members -> members.remove(superiorPlayer));

        superiorPlayer.setPlayerRole(SPlayerRole.lastRole());

        //Add member without saving to database
        members.write(members -> members.add(previousOwner));

        PlayerRole previousRole = SPlayerRole.lastRole().getPreviousRole();
        previousOwner.setPlayerRole(previousRole == null ? SPlayerRole.lastRole() : previousRole);

        //Changing owner of the island.
        owner = superiorPlayer;

        IslandsDatabaseBridge.saveIslandLeader(this);
        IslandsDatabaseBridge.addMember(this, previousOwner, getCreationTime());

        plugin.getMissions().getIslandMissions().forEach(mission ->
                mission.transferData(previousOwner, owner));

        return true;
    }

    @Override
    public void replacePlayers(SuperiorPlayer originalPlayer, @Nullable SuperiorPlayer newPlayer) {
        Preconditions.checkNotNull(originalPlayer, "originalPlayer parameter cannot be null.");
        Preconditions.checkState(originalPlayer != newPlayer, "originalPlayer and newPlayer cannot equal.");

        Log.debug(Debug.REPLACE_PLAYER, owner, originalPlayer, newPlayer);

        if (owner.equals(originalPlayer)) {
            if (newPlayer == null) {
                Log.debugResult(Debug.REPLACE_PLAYER, "Action", "Disband Island");
                this.disbandIsland();
            } else {
                Log.debugResult(Debug.REPLACE_PLAYER, "Action", "Replace Owner");
                owner = newPlayer;
            }
        } else if (isMember(originalPlayer)) {
            Log.debugResult(Debug.REPLACE_PLAYER, "Action", "Replace Member");
            members.write(members -> {
                members.remove(originalPlayer);
                if (newPlayer != null)
                    members.add(newPlayer);
            });
        }

        replaceVisitor(originalPlayer, newPlayer);
        replaceBannedPlayer(originalPlayer, newPlayer);
        replacePermissions(originalPlayer, newPlayer);
    }

    @Override
    public void updateBorder() {
        Log.debug(Debug.UPDATE_BORDER, owner.getName());
        BukkitExecutor.ensureMain(() -> getAllPlayersInside().forEach(superiorPlayer -> superiorPlayer.updateWorldBorder(this)));
    }

    @Override
    public void updateIslandFly(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");
        IslandUtils.updateIslandFly(this, superiorPlayer);
    }

    @Override
    public int getIslandSize() {
        if (plugin.getSettings().isBuildOutsideIsland()) {
            return (int) Math.round(plugin.getSettings().getMaxIslandSize() * 1.5);
        }

        return this.borderSize.readAndGet(IntValue::get);
    }

    @Override
    public int getEffectiveIslandSize() {
        return this.borderSize.readAndGet(IntValue::get);
    }

    @Override
    public int getIslandSizeRaw() {
        return this.borderSize.readAndGet(islandSize -> islandSize.getNonSynced(IslandUpgradeConstants.SYNCED_VALUE));
    }

    @Override
    public void setIslandSize(int islandSize) {
        int finalIslandSize = Math.max(1, islandSize);

        Preconditions.checkArgument(finalIslandSize <= plugin.getSettings().getMaxIslandSize(),
                "Border size " + finalIslandSize + " cannot be larger than max island size: " + plugin.getSettings().getMaxIslandSize());

        Log.debug(Debug.SET_SIZE, owner.getName(), finalIslandSize);

        IntValue oldIslandSize = this.borderSize.get();

        if (finalIslandSize == IntValue.getNonSynced(oldIslandSize, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        setIslandSizeInternal(IntValue.fixed(finalIslandSize));
        IslandsDatabaseBridge.saveSize(this);
    }

    private void setIslandSizeInternal(IntValue islandSize) {
        boolean cropGrowthEnabled = BuiltinModules.UPGRADES.isUpgradeTypeEnabled(UpgradeTypeCropGrowth.class);

        MutableObject<List<Chunk>> oldChunks = new MutableObject<>(null);


        if (cropGrowthEnabled) {
            // We first collect all the chunks that are currently being ticked
            oldChunks.setValue(getLoadedChunks(IslandChunkFlags.ONLY_PROTECTED));
        }

        // Changing the size of the island
        this.borderSize.set(islandSize);

        if (cropGrowthEnabled) {
            // We now collect the new chunks after the size was changed
            List<Chunk> newChunks = getLoadedChunks(IslandChunkFlags.ONLY_PROTECTED);

            registerTask(BukkitExecutor.ensureMain(() -> {
                // We stop all old chunks from being ticked.
                oldChunks.getValue().forEach(chunk -> plugin.getNMSChunks().startTickingChunk(this, chunk, true));
                // We start ticking all the new chunks
                newChunks.forEach(chunk -> plugin.getNMSChunks().startTickingChunk(this, chunk, false));
            }));
        }

        this.protectedArea.update(this.center, getIslandSize());

        updateBorder();
    }

    @Override
    public String getDiscord() {
        return discord;
    }

    @Override
    public void setDiscord(String discord) {
        Preconditions.checkNotNull(discord, "discord parameter cannot be null.");

        Log.debug(Debug.SET_DISCORD, owner.getName(), discord);

        if (Objects.equals(discord, this.discord))
            return;

        this.discord = discord;
        IslandsDatabaseBridge.saveDiscord(this);
    }

    @Override
    public String getPaypal() {
        return paypal;
    }

    @Override
    public void setPaypal(String paypal) {
        Preconditions.checkNotNull(paypal, "paypal parameter cannot be null.");

        Log.debug(Debug.SET_PAYPAL, owner.getName(), paypal);

        if (Objects.equals(paypal, this.paypal))
            return;

        this.paypal = paypal;
        IslandsDatabaseBridge.savePaypal(this);
    }

    @Override
    @Deprecated
    public Biome getBiome() {
        return getBiome(plugin.getSettings().getWorlds().getDefaultWorldDimension());
    }

    @Override
    public Biome getBiome(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        Biome biome = islandBiomes.readAndGet(map -> {
            IslandBiome islandBiome = map.get(dimension);
            return (islandBiome != null) ? islandBiome.getBiome() : null;
        });

        if (biome != null) {
            return biome;
        }

        islandBiomes.write(map -> {
            IslandBiome islandBiome = map.computeIfAbsent(dimension, d -> new IslandBiome());

            if (islandBiome.getTask() == null) {
                islandBiome.setTask(getBiomeAsyncTask(dimension, islandBiome));
            }
        });

        return IslandUtils.getDefaultWorldBiome(dimension);
    }

    private CompletableFuture<Biome> getBiomeAsyncTask(Dimension dimension, IslandBiome islandBiome) {
        BlockPosition centerBlockPosition = getCenterPosition();
        CompletableFuture<Biome> newTask = new CompletableFuture<>();

        IslandWorlds.accessIslandWorldAsync(this, dimension, true, islandWorldResult -> {
            if (islandWorldResult.getRight() != null) {
                newTask.completeExceptionally(islandWorldResult.getRight());
                return;
            }

            World world = islandWorldResult.getLeft();

            ChunkPosition centerChunkPosition = ChunkPosition.of(world,
                    centerBlockPosition.getX() >> 4, centerBlockPosition.getZ() >> 4);

            ChunksProvider.loadChunk(centerChunkPosition, ChunkLoadReason.BIOME_REQUEST, null)
                    .thenApply(chunk -> centerBlockPosition.toLocation(world).getBlock().getBiome())
                    .whenComplete((biome, error) -> {
                        if (error != null) {
                            newTask.completeExceptionally(error);
                        } else {
                            islandBiomes.write(map -> {
                                islandBiome.setBiome(biome);
                                islandBiome.clearTask();
                            });

                            newTask.complete(biome);
                        }
                    });
        });

        return newTask;
    }


    @Override
    @Deprecated
    public void setBiome(Biome biome) {
        setBiome(biome, true);
    }

    @Override
    @Deprecated
    public void setBiome(Biome biome, boolean updateBlocks) {
        setBiome(plugin.getSettings().getWorlds().getDefaultWorldDimension(), biome,
                IslandBiomeFlags.UPDATE_ALL_DIMENSIONS | (updateBlocks ? IslandBiomeFlags.UPDATE_BLOCKS : 0));
    }

    @Override
    public void setBiome(Dimension dimension, Biome biome) {
        setBiome(dimension, biome, IslandBiomeFlags.UPDATE_BLOCKS | IslandBiomeFlags.UPDATE_DIMENSION);
    }

    @Override
    public void setBiome(Dimension dimension, Biome biome, int flags) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");
        Preconditions.checkNotNull(biome, "biome parameter cannot be null.");

        Log.debug(Debug.SET_BIOME, owner.getName(), biome, dimension);

        islandBiomes.write(map -> {
            IslandBiome islandBiome = map.computeIfAbsent(dimension, d -> new IslandBiome());
            islandBiome.setBiome(biome);
            islandBiome.clearTask();
        });

        if ((flags & IslandBiomeFlags.UPDATE_BLOCKS) == 0) {
            return;
        }

        boolean updateDimension = (flags & IslandBiomeFlags.UPDATE_DIMENSION) != 0;
        boolean updateAllDimensions = (flags & IslandBiomeFlags.UPDATE_ALL_DIMENSIONS) != 0;

        if (updateAllDimensions) {
            IslandWorlds.accessIslandWorldsAsync(this, false, result -> {
                result.ifLeft(world -> {
                    WorldInfo worldInfo = WorldInfo.of(world);
                    Dimension worldDimension = worldInfo.getDimension();
                    Biome worldBiome = worldDimension == dimension ? biome : getBiome(worldDimension);

                    setBiome(worldInfo, worldBiome);
                });
            });
        } else if (updateDimension) {
            IslandWorlds.accessIslandWorldAsync(this, dimension, false, result -> {
                result.ifLeft(world -> {
                    WorldInfo worldInfo = WorldInfo.of(world);

                    setBiome(worldInfo, biome);
                });
            });
        }

        try (IslandWorldsPlayersStrategy strategy = IslandWorldsPlayersStrategy.create(this)) {
            for (World registeredWorld : plugin.getGrid().getRegisteredWorlds()) {
                WorldInfo worldInfo = WorldInfo.of(registeredWorld);

                if (updateAllDimensions || (updateDimension && worldInfo.getDimension() == dimension)) {
                    List<ChunkPosition> chunkPositions = IslandUtils.getChunkCoords(this, worldInfo, 0);
                    List<Player> playersToUpdate = strategy.getPlayers(worldInfo);

                    plugin.getNMSChunks().setBiome(chunkPositions, biome, playersToUpdate);
                }
            }
        }
    }

    private void setBiome(WorldInfo worldInfo, Biome biome) {
        List<ChunkPosition> chunkPositions = IslandUtils.getChunkCoords(this, worldInfo, 0);

        List<Player> playersToUpdate;
        try (IslandWorldsPlayersStrategy strategy = IslandWorldsPlayersStrategy.create(this)) {
            playersToUpdate = strategy.getPlayers(worldInfo);
        }

        plugin.getNMSChunks().setBiome(chunkPositions, biome, playersToUpdate);
    }

    @Override
    public boolean isLocked() {
        return isLocked;
    }

    @Override
    public void setLocked(boolean locked) {
        Log.debug(Debug.SET_LOCKED, owner.getName(), locked);

        if (this.isLocked == locked)
            return;

        this.isLocked = locked;

        if (this.isLocked) {
            for (SuperiorPlayer victimPlayer : getAllPlayersInside()) {
                if (!hasPermission(victimPlayer, IslandPrivileges.CLOSE_BYPASS)) {
                    victimPlayer.teleport(plugin.getGrid().getSpawnIsland());
                    Message.ISLAND_WAS_CLOSED.send(victimPlayer);
                }
            }
        }

        IslandsDatabaseBridge.saveLockedStatus(this);
    }

    @Override
    public boolean isIgnored() {
        return isTopIslandsIgnored;
    }

    @Override
    public void setIgnored(boolean ignored) {
        Log.debug(Debug.SET_IGNORED, owner.getName(), ignored);

        if (this.isTopIslandsIgnored == ignored)
            return;

        this.isTopIslandsIgnored = ignored;

        // We want top islands to get sorted again even if only 1 island exists
        plugin.getGrid().setForceSort(true);

        IslandsDatabaseBridge.saveIgnoredStatus(this);
    }

    @Override
    public void sendMessage(String message) {
        sendMessage(message, EMPTY_IGNORED_MEMBERS);
    }

    @Override
    public void sendMessage(String message, UUID... ignoredMembers) {
        Preconditions.checkNotNull(message, "message parameter cannot be null.");
        Preconditions.checkNotNull(ignoredMembers, "ignoredMembers parameter cannot be null.");

        Log.debug(Debug.SEND_MESSAGE, owner.getName(), message, Arrays.toString(ignoredMembers));

        forEachIslandMember(ignoredMembers, false,
                islandMember -> Message.CUSTOM.send(islandMember, message, false));
    }

    @Override
    public void sendMessage(IMessageComponent messageComponent) {
        sendMessage(messageComponent, EMPTY_MESSAGE_ARGS);
    }

    @Override
    public void sendMessage(IMessageComponent messageComponent, Object... args) {
        this.sendMessage(messageComponent, Collections.emptyList(), args);
    }

    @Override
    public void sendMessage(IMessageComponent messageComponent, List<UUID> ignoredMembers) {
        sendMessage(messageComponent, ignoredMembers, EMPTY_MESSAGE_ARGS);
    }

    @Override
    public void sendMessage(IMessageComponent messageComponent, List<UUID> ignoredMembers, Object... args) {
        Preconditions.checkNotNull(messageComponent, "messageComponent parameter cannot be null.");
        Preconditions.checkNotNull(ignoredMembers, "ignoredMembers parameter cannot be null.");

        Log.debug(Debug.SEND_MESSAGE, owner.getName(), messageComponent.getMessage(args), ignoredMembers, Arrays.asList(args));

        Set<UUID> ignoredMembersSet = ignoredMembers.isEmpty() ? Collections.emptySet() : new HashSet<>(ignoredMembers);

        forEachIslandMember(ignoredMembersSet, false,
                islandMember -> islandMember.runIfOnline(player -> messageComponent.sendMessage(player, args)));
    }

    @Override
    public void sendTitle(@Nullable String title, @Nullable String subtitle, int fadeIn, int duration, int fadeOut) {
        sendTitle(title, subtitle, fadeIn, duration, fadeOut, EMPTY_IGNORED_MEMBERS);
    }

    @Override
    public void sendTitle(@Nullable String title, @Nullable String subtitle, int fadeIn, int duration,
                          int fadeOut, UUID... ignoredMembers) {
        Preconditions.checkNotNull(ignoredMembers, "ignoredMembers parameter cannot be null.");

        Log.debug(Debug.SEND_TITLE, owner.getName(), title, subtitle, fadeIn, duration, fadeOut, Arrays.toString(ignoredMembers));

        forEachIslandMember(ignoredMembers, true, islandMember -> {
            MessagesService.Builder builder = messagesService.get().newBuilder();
            builder.addTitle(Formatters.COLOR_FORMATTER.format(title),
                    Formatters.COLOR_FORMATTER.format(subtitle), fadeIn, duration, fadeOut);
            builder.build().sendMessage(islandMember.asPlayer());
        });
    }

    @Override
    public void executeCommand(String command, boolean onlyOnlineMembers) {
        executeCommand(command, onlyOnlineMembers, EMPTY_IGNORED_MEMBERS);
    }

    @Override
    public void executeCommand(String command, boolean onlyOnlineMembers, UUID... ignoredMembers) {
        Preconditions.checkNotNull(command, "command parameter cannot be null.");
        Preconditions.checkNotNull(ignoredMembers, "ignoredMembers parameter cannot be null.");

        Log.debug(Debug.EXECUTE_ISLAND_COMMANDS, owner.getName(), command, onlyOnlineMembers, Arrays.toString(ignoredMembers));

        registerTask(BukkitExecutor.ensureMain(() -> {
            forEachIslandMember(ignoredMembers, onlyOnlineMembers, islandMember -> {
                String playerCommand = command;

                if (!Text.isBlank(playerCommand)) {
                    playerCommand = placeholdersService.get().parsePlaceholders(islandMember.asOfflinePlayer(), playerCommand)
                            .replace("{player-name}", islandMember.getName());
                }

                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), playerCommand);
            });
        }));
    }

    @Override
    public void updateLastTime() {
        setLastTimeUpdate(System.currentTimeMillis() / 1000);
    }

    @Override
    public boolean isCurrentlyActive() {
        return this.currentlyActive;
    }

    @Override
    public void setCurrentlyActive() {
        setCurrentlyActive(true);
    }

    @Override
    public void setCurrentlyActive(boolean active) {
        Log.debug(Debug.ISLAND_ACTIVE, getOwner().getName(), active);
        this.currentlyActive = active;
    }

    @Override
    public long getLastTimeUpdate() {
        return this.currentlyActive ? -1 : lastTimeUpdate;
    }

    @Override
    public void setLastTimeUpdate(long lastTimeUpdate) {
        Log.debug(Debug.SET_ISLAND_LAST_TIME_UPDATED, owner.getName(), lastTimeUpdate);

        if (this.lastTimeUpdate == lastTimeUpdate)
            return;

        this.lastTimeUpdate = lastTimeUpdate;

        if (!isCurrentlyActive())
            IslandsDatabaseBridge.saveLastTimeUpdate(this);
    }

    /*
     *  Bank related methods
     */

    @Override
    public IslandBank getIslandBank() {
        return this.islandBank;
    }

    @Override
    public boolean giveInterest(boolean checkOnlineOwner) {
        Log.debug(Debug.GIVE_BANK_INTEREST, this.owner.getName());

        long currentTime = System.currentTimeMillis() / 1000;

        int bankInterestRecentActive = BuiltinModules.BANK.getConfiguration().getBankInterestRecentActive();
        if (checkOnlineOwner && bankInterestRecentActive > 0 && !this.owner.isOnline() &&
                currentTime - this.owner.getLastTimeStatus() > bankInterestRecentActive) {
            Log.debugResult(Debug.GIVE_BANK_INTEREST, "Return Cooldown", this.owner.getName());

            return false;
        }

        int bankInterestPercentage = BuiltinModules.BANK.getConfiguration().getBankInterestPercentage();

        BigDecimal balance = this.islandBank.getBalance().max(BigDecimal.ONE);
        BigDecimal balanceToGive = balance.multiply(new BigDecimal(bankInterestPercentage / 100D));

        // If the money that will be given exceeds limit, we want to give money later.
        if (!this.islandBank.canDepositMoney(balanceToGive)) {
            Log.debugResult(Debug.GIVE_BANK_INTEREST, "Return Cannot Deposit Money", this.owner.getName());

            this.giveInterestFailed = true;

            return false;
        }

        Log.debugResult(Debug.GIVE_BANK_INTEREST, "Return Success", this.owner.getName());

        this.giveInterestFailed = false;

        this.islandBank.depositAdminMoney(Bukkit.getConsoleSender(), balanceToGive);

        setLastInterestTime(currentTime);

        return true;
    }

    @Override
    public long getLastInterestTime() {
        return this.lastInterest;
    }

    @Override
    public void setLastInterestTime(long lastInterest) {
        if (this.lastInterest == lastInterest) {
            return;
        }

        if (BuiltinModules.BANK.getConfiguration().isBankInterestEnabled()) {
            long ticksToNextInterest = BuiltinModules.BANK.getConfiguration().getBankInterestInterval() * 20L;
            resetBankInterestTask(ticksToNextInterest);
        }

        this.lastInterest = lastInterest;
        IslandsDatabaseBridge.saveLastInterestTime(this);
    }

    @Override
    public long getNextInterest() {
        long currentTime = System.currentTimeMillis() / 1000;
        int bankInterestInterval = BuiltinModules.BANK.getConfiguration().getBankInterestInterval();

        return bankInterestInterval - (currentTime - this.lastInterest);
    }

    private void resetBankInterestTask(long ticksToNextInterest) {
        this.bankInterestTask.set(bankInterestTask -> {
            if (bankInterestTask != null) {
                bankInterestTask.cancel();
            }

            return registerTask(BukkitExecutor.sync(this::giveScheduledInterest, ticksToNextInterest));
        });
    }

    private void giveScheduledInterest() {
        // The island may have been removed from the grid since the task was scheduled, or replaced there by an Island
        // that wraps this one (such as an island of another server), which decides on its own whether to give interest.
        Island island = plugin.getGrid().getIslandByUUID(this.uuid);

        if (island == null || (island != this && island instanceof SIsland))
            return;

        island.giveInterest(true);
    }

    @Override
    public BigDecimal getBankLimit() {
        return this.bankLimit.readAndGet(Value::get);
    }

    @Override
    public BigDecimal getBankLimitRaw() {
        return this.bankLimit.readAndGet(bankLimit ->
                bankLimit.getNonSynced(IslandUpgradeConstants.SYNCED_BANK_LIMIT_VALUE));
    }

    @Override
    public void setBankLimit(BigDecimal bankLimit) {
        Preconditions.checkNotNull(bankLimit, "bankLimit parameter cannot be null.");

        BigDecimal finalBankLimit = bankLimit.max(IslandUpgradeConstants.NO_BANK_LIMIT_VALUE);

        Log.debug(Debug.SET_BANK_LIMIT, owner.getName(), finalBankLimit);

        Value<BigDecimal> oldBankLimit = this.bankLimit.set(Value.fixed(finalBankLimit));

        if (!oldBankLimit.isSynced() &&
                finalBankLimit.compareTo(Value.getNonSynced(oldBankLimit, IslandUpgradeConstants.SYNCED_BANK_LIMIT_VALUE)) == 0) {
            return;
        }

        if (hasGiveInterestFailed()) {
            giveInterest(false);
        }

        IslandsDatabaseBridge.saveBankLimit(this);
    }

    /*
     *  Level & Worth related methods
     */

    @Override
    public BigDecimal getIslandLevel() {
        BigDecimal bonusLevel = this.bonusLevel.get();
        BigDecimal islandLevel = this.islandLevel.get().add(bonusLevel);

        if (plugin.getSettings().isRoundedIslandLevels()) {
            islandLevel = islandLevel.setScale(0, plugin.getSettings().getIslandLevelRoundingMode());
        }

        if (!plugin.getSettings().isNegativeLevel() && islandLevel.compareTo(BigDecimal.ZERO) < 0) {
            islandLevel = BigDecimal.ZERO;
        }

        return islandLevel;
    }

    @Override
    public BigDecimal getRawLevel() {
        BigDecimal islandLevel = this.islandLevel.get();

        if (plugin.getSettings().isRoundedIslandLevels()) {
            islandLevel = islandLevel.setScale(0, plugin.getSettings().getIslandLevelRoundingMode());
        }

        if (!plugin.getSettings().isNegativeLevel() && islandLevel.compareTo(BigDecimal.ZERO) < 0) {
            islandLevel = BigDecimal.ZERO;
        }

        return islandLevel;
    }

    @Override
    public BigDecimal getBonusLevel() {
        return this.bonusLevel.get();
    }

    @Override
    public void setBonusLevel(BigDecimal bonusLevel) {
        Preconditions.checkNotNull(bonusLevel, "bonusLevel parameter cannot be null.");

        Log.debug(Debug.SET_BONUS_LEVEL, this.owner.getName(), bonusLevel);

        BigDecimal oldBonusLevel = this.bonusLevel.getAndSet(bonusLevel);

        if (Objects.equals(oldBonusLevel, bonusLevel)) {
            return;
        }

        plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_LEVEL, this);
        plugin.getGrid().sortIslands(SortingTypes.BY_LEVEL);

        IslandsDatabaseBridge.saveBonusLevel(this);
    }

    @Override
    public BigDecimal getWorth() {
        double bankWorthRate = BuiltinModules.BANK.getConfiguration().getBankWorthRate();

        BigDecimal islandWorth = this.islandWorth.get();
        BigDecimal islandBank = this.islandBank.getBalance();
        BigDecimal bonusWorth = this.bonusWorth.get();
        BigDecimal finalIslandWorth = (bankWorthRate <= 0 ? getRawWorth() : islandWorth.add(
                islandBank.multiply(BigDecimal.valueOf(bankWorthRate)))).add(bonusWorth);

        if (!plugin.getSettings().isNegativeWorth() && finalIslandWorth.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }

        return finalIslandWorth;
    }

    @Override
    public BigDecimal getRawWorth() {
        return this.islandWorth.get();
    }

    @Override
    public BigDecimal getBonusWorth() {
        return this.bonusWorth.get();
    }

    @Override
    public void setBonusWorth(BigDecimal bonusWorth) {
        Preconditions.checkNotNull(bonusWorth, "bonusWorth parameter cannot be null.");

        Log.debug(Debug.SET_BONUS_WORTH, this.owner.getName(), bonusWorth);

        BigDecimal oldBonusWorth = this.bonusWorth.getAndSet(bonusWorth);

        if (Objects.equals(oldBonusWorth, bonusWorth)) {
            return;
        }

        plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_WORTH, this);
        plugin.getGrid().sortIslands(SortingTypes.BY_WORTH);

        IslandsDatabaseBridge.saveBonusWorth(this);
    }

    @Override
    public boolean isBeingRecalculated() {
        return this.beingRecalculated;
    }

    @Override
    public void calcIslandWorth(@Nullable SuperiorPlayer asker) {
        calcIslandWorth(asker, null);
    }

    @Override
    public void calcIslandWorth(@Nullable SuperiorPlayer asker, @Nullable Runnable callback) {
        Log.debug(Debug.CALCULATE_ISLAND, this.owner.getName(), asker);

        long lastUpdateTime = getLastTimeUpdate();

        if (lastUpdateTime != -1 && (System.currentTimeMillis() / 1000) - lastUpdateTime >= 600) {
            Log.debugResult(Debug.CALCULATE_ISLAND, "Result Cooldown", owner.getName());

            finishCalcIsland(asker, callback, getIslandLevel(), getWorth());

            return;
        }

        registerTask(BukkitExecutor.ensureMain(() -> calcIslandWorthInternal(asker, callback)));
    }

    @Override
    public IslandCalculationAlgorithm getCalculationAlgorithm() {
        return this.calculationAlgorithm;
    }

    /*
     *  Blocks related methods
     */

    @Override
    public void handleBlockPlace(Block block) {
        handleBlockPlace(block, 1);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Block block) {
        return handleBlockPlaceWithResult(block, 1);
    }

    @Override
    public void handleBlockPlace(Key key) {
        handleBlockPlace(key, 1);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Key key) {
        return handleBlockPlaceWithResult(key, 1);
    }

    @Override
    public void handleBlockPlace(Block block, @Size int amount) {
        handleBlockPlace(block, amount,
                IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Block block, @Size int amount) {
        return handleBlockPlaceWithResult(block, amount,
                IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public void handleBlockPlace(Key key, @Size int amount) {
        handleBlockPlace(key, amount,
                IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Key key, @Size int amount) {
        return handleBlockPlaceWithResult(key, amount,
                IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public void handleBlockPlace(Block block, @Size int amount, @IslandBlockFlags int flags) {
        Preconditions.checkNotNull(block, "block parameter cannot be null.");
        handleBlockPlace(Keys.of(block), amount, flags);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Block block, @Size int amount, @IslandBlockFlags int flags) {
        Preconditions.checkNotNull(block, "block parameter cannot be null.");
        return handleBlockPlaceWithResult(Keys.of(block), amount, flags);
    }

    @Override
    public void handleBlockPlace(Key key, @Size int amount, @IslandBlockFlags int flags) {
        handleBlockPlaceWithResult(key, amount, flags);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Key key, @Size int amount, @IslandBlockFlags int flags) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkArgument(amount > 0, "amount parameter must be positive.");

        BigInteger amountBig = BigInteger.valueOf(amount);

        return handleBlockPlaceInternal(key, amountBig, flags);
    }

    private BlockChangeResult handleBlockPlaceInternal(Key key, @Size BigInteger amount, @IslandBlockFlags int flags) {
        boolean rawBlocks = (flags & IslandBlockFlags.RAW_BLOCKS) != 0;

        boolean trackedBlock = trackOrUntrackBlock(rawBlocks, true, key, amount);

        if (!trackedBlock)
            return BlockChangeResult.MISSING_BLOCK_VALUE;

        BigInteger newTotalBlocksCount = this.currentTotalBlockCounts.accumulateAndGet(amount, BigInteger::add);

        BigDecimal oldWorth = getWorth();
        BigDecimal oldLevel = getIslandLevel();

        BlockValue blockValue = plugin.getBlockValues().getBlockValue(key);
        BigDecimal blockWorth = blockValue.getWorth();
        BigDecimal blockLevel = blockValue.getLevel();

        boolean saveBlockCounts = (flags & IslandBlockFlags.SAVE_BLOCK_COUNTS) != 0;
        boolean updateLastTimeStatus = (flags & IslandBlockFlags.UPDATE_LAST_TIME_STATUS) != 0;

        if (blockWorth.compareTo(BigDecimal.ZERO) != 0) {
            islandWorth.accumulateAndGet(blockWorth.multiply(new BigDecimal(amount)), BigDecimal::add);
            if (saveBlockCounts)
                plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_WORTH, this);
        }

        if (blockLevel.compareTo(BigDecimal.ZERO) != 0) {
            islandLevel.accumulateAndGet(blockLevel.multiply(new BigDecimal(amount)), BigDecimal::add);
            if (saveBlockCounts)
                plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_LEVEL, this);
        }

        if (updateLastTimeStatus)
            updateLastTime();

        if (saveBlockCounts)
            saveBlockCounts(newTotalBlocksCount, oldWorth, oldLevel);

        return BlockChangeResult.SUCCESS;
    }

    @Override
    @Deprecated
    public void handleBlockPlace(Block block, @Size int amount, boolean save) {
        int flags = IslandBlockFlags.UPDATE_LAST_TIME_STATUS;
        if (save) flags |= IslandBlockFlags.SAVE_BLOCK_COUNTS;
        handleBlockPlace(block, amount, flags);
    }

    @Override
    @Deprecated
    public void handleBlockPlace(Key key, @Size int amount, boolean save) {
        int flags = IslandBlockFlags.UPDATE_LAST_TIME_STATUS;
        if (save) flags |= IslandBlockFlags.SAVE_BLOCK_COUNTS;
        handleBlockPlace(key, amount, flags);
    }

    @Override
    @Deprecated
    public void handleBlockPlace(Key key, @Size BigInteger amount, boolean save) {
        Preconditions.checkNotNull(key, "key argument cannot be null");
        Preconditions.checkNotNull(amount, "amount argument cannot be null");

        int flags = IslandBlockFlags.UPDATE_LAST_TIME_STATUS;
        if (save) flags |= IslandBlockFlags.SAVE_BLOCK_COUNTS;

        handleBlockPlace(key, amount, flags);
    }

    @Override
    @Deprecated
    public void handleBlockPlace(Key key, @Size BigInteger amount, boolean save, boolean updateLastTimeStatus) {
        Preconditions.checkNotNull(key, "key argument cannot be null");
        Preconditions.checkNotNull(amount, "amount argument cannot be null");

        int flags = 0;
        if (save) flags |= IslandBlockFlags.SAVE_BLOCK_COUNTS;
        if (updateLastTimeStatus) flags |= IslandBlockFlags.UPDATE_LAST_TIME_STATUS;

        handleBlockPlace(key, amount, flags);
    }

    @Deprecated
    private void handleBlockPlace(Key key, @Size BigInteger amount, @IslandBlockFlags int flags) {
        BigInteger MAX_INT_VALUE = BigInteger.valueOf(Integer.MAX_VALUE);
        while (amount.compareTo(MAX_INT_VALUE) > 0) {
            handleBlockPlace(key, Integer.MAX_VALUE, flags);
            amount = amount.subtract(MAX_INT_VALUE);
        }

        handleBlockPlace(key, amount.intValueExact(), flags);
    }

    @Override
    public void handleBlocksPlace(Map<Key, Integer> blocks) {
        handleBlocksPlace(blocks, IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public Map<Key, BlockChangeResult> handleBlocksPlaceWithResult(Map<Key, Integer> blocks) {
        return handleBlocksPlaceWithResult(blocks,
                IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public void handleBlocksPlace(Map<Key, Integer> blocks, @IslandBlockFlags int flags) {
        handleBlocksPlaceWithResult(blocks, flags);
    }

    @Override
    public Map<Key, BlockChangeResult> handleBlocksPlaceWithResult(Map<Key, Integer> blocks, @IslandBlockFlags int flags) {
        Preconditions.checkNotNull(blocks, "blocks parameter cannot be null.");

        if (blocks.isEmpty())
            return KeyMaps.createEmptyMap();

        BigDecimal oldWorth = getWorth();
        BigDecimal oldLevel = getIslandLevel();

        boolean rawBlocks = (flags & IslandBlockFlags.RAW_BLOCKS) != 0;

        KeyMap<BlockChangeResult> result = accessBlocksTracker(rawBlocks, blocksTracker -> {
            KeyMap<BlockChangeResult> resultMap = KeyMaps.createArrayMap(KeyIndicator.MATERIAL);
            blocks.forEach((blockKey, amount) -> {
                BlockChangeResult blockResult = handleBlockPlaceWithResult(blockKey, amount, 0);
                if (blockResult != BlockChangeResult.SUCCESS)
                    resultMap.put(blockKey, blockResult);
            });
            return resultMap.isEmpty() ? KeyMaps.createEmptyMap() : KeyMaps.unmodifiableKeyMap(resultMap);
        });

        boolean saveBlockCounts = (flags & IslandBlockFlags.SAVE_BLOCK_COUNTS) != 0;
        boolean updateLastTimeStatus = (flags & IslandBlockFlags.UPDATE_LAST_TIME_STATUS) != 0;

        if (saveBlockCounts)
            saveBlockCounts(this.currentTotalBlockCounts.get(), oldWorth, oldLevel);

        if (updateLastTimeStatus)
            updateLastTime();

        return result;
    }

    @Override
    public void handleBlockBreak(Block block) {
        handleBlockBreak(block, 1);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Block block) {
        return handleBlockBreakWithResult(block, 1);
    }

    @Override
    public void handleBlockBreak(Key key) {
        handleBlockBreak(key, 1);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Key key) {
        return handleBlockBreakWithResult(key, 1);
    }

    @Override
    public void handleBlockBreak(Block block, @Size int amount) {
        handleBlockBreak(block, amount,
                IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Block block, @Size int amount) {
        return handleBlockBreakWithResult(block, amount,
                IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public void handleBlockBreak(Key key, @Size int amount) {
        handleBlockBreak(key, amount,
                IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Key key, @Size int amount) {
        return handleBlockBreakWithResult(key, amount,
                IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public void handleBlockBreak(Block block, @Size int amount, @IslandBlockFlags int flags) {
        Preconditions.checkNotNull(block, "block parameter cannot be null.");
        handleBlockBreak(Keys.of(block), amount, flags);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Block block, @Size int amount, int flags) {
        Preconditions.checkNotNull(block, "block parameter cannot be null.");
        return handleBlockBreakWithResult(Keys.of(block), amount, flags);
    }

    @Override
    public void handleBlockBreak(Key key, @Size int amount, @IslandBlockFlags int flags) {
        handleBlockBreakWithResult(key, amount, flags);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Key key, @Size int amount, int flags) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkArgument(amount > 0, "amount parameter must be positive.");

        BigInteger amountBig = BigInteger.valueOf(amount);

        boolean rawBlocks = (flags & IslandBlockFlags.RAW_BLOCKS) != 0;

        boolean untrackedBlocks = trackOrUntrackBlock(rawBlocks, false, key, amountBig);

        if (!untrackedBlocks)
            return BlockChangeResult.MISSING_BLOCK_VALUE;

        BigInteger newTotalBlocksCount = this.currentTotalBlockCounts.accumulateAndGet(amountBig, BigInteger::subtract);

        BigDecimal oldWorth = getWorth(), oldLevel = getIslandLevel();

        BlockValue blockValue = plugin.getBlockValues().getBlockValue(key);
        BigDecimal blockWorth = blockValue.getWorth();
        BigDecimal blockLevel = blockValue.getLevel();

        boolean saveBlockCounts = (flags & IslandBlockFlags.SAVE_BLOCK_COUNTS) != 0;
        boolean updateLastTimeStatus = (flags & IslandBlockFlags.UPDATE_LAST_TIME_STATUS) != 0;

        if (blockWorth.compareTo(BigDecimal.ZERO) != 0) {
            this.islandWorth.accumulateAndGet(blockWorth.multiply(new BigDecimal(amount)), BigDecimal::subtract);
            if (saveBlockCounts)
                plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_WORTH, this);
        }

        if (blockLevel.compareTo(BigDecimal.ZERO) != 0) {
            this.islandLevel.accumulateAndGet(blockLevel.multiply(new BigDecimal(amount)), BigDecimal::subtract);
            if (saveBlockCounts)
                plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_LEVEL, this);
        }

        if (updateLastTimeStatus)
            updateLastTime();

        if (saveBlockCounts)
            saveBlockCounts(newTotalBlocksCount, oldWorth, oldLevel);

        return BlockChangeResult.SUCCESS;
    }

    @Override
    @Deprecated
    public void handleBlockBreak(Block block, @Size int amount, boolean save) {
        int flags = IslandBlockFlags.UPDATE_LAST_TIME_STATUS;
        if (save) flags |= IslandBlockFlags.SAVE_BLOCK_COUNTS;
        handleBlockBreak(block, amount, flags);
    }

    @Override
    @Deprecated
    public void handleBlockBreak(Key key, @Size int amount, boolean save) {
        int flags = IslandBlockFlags.UPDATE_LAST_TIME_STATUS;
        if (save) flags |= IslandBlockFlags.SAVE_BLOCK_COUNTS;
        handleBlockBreak(key, amount, flags);
    }

    @Override
    @Deprecated
    public void handleBlockBreak(Key key, @Size BigInteger amount, boolean save) {
        Preconditions.checkNotNull(key, "key argument cannot be null");
        Preconditions.checkNotNull(amount, "amount argument cannot be null");

        int flags = IslandBlockFlags.UPDATE_LAST_TIME_STATUS;
        if (save) flags |= IslandBlockFlags.SAVE_BLOCK_COUNTS;

        BigInteger MAX_INT_VALUE = BigInteger.valueOf(Integer.MAX_VALUE);
        while (amount.compareTo(MAX_INT_VALUE) > 0) {
            handleBlockBreak(key, Integer.MAX_VALUE, flags);
            amount = amount.subtract(MAX_INT_VALUE);
        }

        handleBlockBreak(key, amount.intValueExact(), flags);
    }

    @Override
    public void handleBlocksBreak(Map<Key, Integer> blocks) {
        handleBlocksBreak(blocks,
                IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public Map<Key, BlockChangeResult> handleBlocksBreakWithResult(Map<Key, Integer> blocks) {
        return handleBlocksBreakWithResult(blocks,
                IslandBlockFlags.SAVE_BLOCK_COUNTS | IslandBlockFlags.UPDATE_LAST_TIME_STATUS);
    }

    @Override
    public void handleBlocksBreak(Map<Key, Integer> blocks, @IslandBlockFlags int flags) {
        handleBlocksBreakWithResult(blocks, flags);
    }

    @Override
    public Map<Key, BlockChangeResult> handleBlocksBreakWithResult(Map<Key, Integer> blocks, int flags) {
        Preconditions.checkNotNull(blocks, "blocks parameter cannot be null.");

        if (blocks.isEmpty())
            return KeyMaps.createEmptyMap();

        BigDecimal oldWorth = getWorth();
        BigDecimal oldLevel = getIslandLevel();

        boolean rawBlocks = (flags & IslandBlockFlags.RAW_BLOCKS) != 0;

        KeyMap<BlockChangeResult> result = accessBlocksTracker(rawBlocks, blocksTracker -> {
            KeyMap<BlockChangeResult> resultMap = KeyMaps.createArrayMap(KeyIndicator.MATERIAL);
            blocks.forEach((blockKey, amount) -> {
                BlockChangeResult blockResult = handleBlockBreakWithResult(blockKey, amount, 0);
                if (blockResult != BlockChangeResult.SUCCESS)
                    resultMap.put(blockKey, blockResult);
            });
            return resultMap.isEmpty() ? KeyMaps.createEmptyMap() : KeyMaps.unmodifiableKeyMap(resultMap);
        });

        boolean saveBlockCounts = (flags & IslandBlockFlags.SAVE_BLOCK_COUNTS) != 0;
        boolean updateLastTimeStatus = (flags & IslandBlockFlags.UPDATE_LAST_TIME_STATUS) != 0;

        if (saveBlockCounts)
            saveBlockCounts(this.currentTotalBlockCounts.get(), oldWorth, oldLevel);

        if (updateLastTimeStatus)
            updateLastTime();

        return result;
    }

    @Override
    public boolean isChunkDirty(World world, int chunkX, int chunkZ) {
        Preconditions.checkNotNull(world, "world parameter cannot be null.");
        Preconditions.checkArgument(isInside(world, chunkX, chunkZ), "Chunk must be within the island boundaries.");
        return this.isChunkDirty(world.getName(), chunkX, chunkZ);
    }

    @Override
    public boolean isChunkDirty(String worldName, int chunkX, int chunkZ) {
        Preconditions.checkNotNull(worldName, "worldName parameter cannot be null.");
        return isChunkDirty(plugin.getGrid().getIslandsWorldInfo(this, worldName), chunkX, chunkZ);
    }

    @Override
    public boolean isChunkDirty(WorldInfo worldInfo, int chunkX, int chunkZ) {
        Preconditions.checkArgument(worldInfo != null && isInside(chunkX, chunkZ),
                "Chunk must be within the island boundaries.");
        try (ChunkPosition chunkPosition = ChunkPosition.of(worldInfo, chunkX, chunkZ)) {
            return this.dirtyChunksContainer.isMarkedDirty(chunkPosition);
        }
    }

    @Override
    public void markChunkDirty(World world, int chunkX, int chunkZ, boolean save) {
        Preconditions.checkNotNull(world, "world parameter cannot be null.");
        markChunkDirty(WorldInfo.of(world), chunkX, chunkZ, save);
    }

    @Override
    public void markChunkDirty(WorldInfo worldInfo, int chunkX, int chunkZ, boolean save) {
        Preconditions.checkNotNull(worldInfo, "worldInfo parameter cannot be null.");
        Preconditions.checkArgument(isInside(worldInfo, chunkX, chunkZ), "Chunk {" + worldInfo.getName() + "," + chunkX + "," + chunkZ + "} must be within the island boundaries.");
        try (ChunkPosition chunkPosition = ChunkPosition.of(worldInfo, chunkX, chunkZ)) {
            this.dirtyChunksContainer.markDirty(chunkPosition, save);
        }
    }

    @Override
    public void markChunkEmpty(World world, int chunkX, int chunkZ, boolean save) {
        Preconditions.checkNotNull(world, "world parameter cannot be null.");
        markChunkEmpty(WorldInfo.of(world), chunkX, chunkZ, save);
    }

    @Override
    public void markChunkEmpty(WorldInfo worldInfo, int chunkX, int chunkZ, boolean save) {
        Preconditions.checkArgument(isInside(worldInfo, chunkX, chunkZ), "Chunk {" + worldInfo.getName() + "," + chunkX + "," + chunkZ + "} must be within the island boundaries.");
        try (ChunkPosition chunkPosition = ChunkPosition.of(worldInfo, chunkX, chunkZ)) {
            this.dirtyChunksContainer.markEmpty(chunkPosition, save);
        }
    }

    @Override
    public BigInteger getBlockCountAsBigInteger(Key key) {
        return this.blocksTracker.getBlockCount(key);
    }

    @Override
    public BigInteger getExactBlockCountAsBigInteger(Key key) {
        return this.blocksTracker.getExactBlockCount(key);
    }

    @Override
    public Map<Key, BigInteger> getBlockCountsAsBigInteger() {
        return this.blocksTracker.getBlockCounts();
    }

    @Override
    public void clearBlockCounts() {
        this.blocksTracker.clearBlockCounts();
        this.currentTotalBlockCounts.set(BigInteger.ZERO);

        this.islandWorth.set(BigDecimal.ZERO);
        this.islandLevel.set(BigDecimal.ZERO);

        plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_WORTH, this);
        plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_LEVEL, this);
    }

    @Override
    public IslandBlocksTrackerAlgorithm getBlocksTracker() {
        return this.blocksTracker;
    }

    @Override
    public Map<Key, Integer> getBlocksLimits() {
        KeyMap<Integer> blockLimitsBuilder = KeyMap.createKeyMap();

        this.blockLimits.forEach((key, limitValue) -> {
            blockLimitsBuilder.put(key, limitValue.get());
        });

        return blockLimitsBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(blockLimitsBuilder);
    }

    @Override
    public Map<Key, Integer> getCustomBlocksLimits() {
        KeyMap<Integer> blockLimitsBuilder = KeyMap.createKeyMap();

        this.blockLimits.forEach((key, limitValue) -> {
            if (!limitValue.isSynced()) {
                blockLimitsBuilder.put(key, limitValue.get());
            }
        });

        return blockLimitsBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(blockLimitsBuilder);
    }

    @Override
    public int getBlockLimit(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        IntValue blockLimit = this.blockLimits.get(key);

        return blockLimit == null ? IslandUpgradeConstants.NO_LIMIT_VALUE : blockLimit.get();
    }

    @Override
    public int getBlockLimitRaw(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        return IntValue.getNonSynced(this.blockLimits.get(key), IslandUpgradeConstants.SYNCED_VALUE);
    }

    @Override
    public int getExactBlockLimit(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        IntValue blockLimit = this.blockLimits.getRaw(key, null);

        return blockLimit == null ? IslandUpgradeConstants.NO_LIMIT_VALUE : blockLimit.get();
    }

    @Override
    public int getExactBlockLimitRaw(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        return IntValue.getNonSynced(this.blockLimits.getRaw(key, null), IslandUpgradeConstants.SYNCED_VALUE);
    }

    @Override
    public Key getBlockLimitKey(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        return this.blockLimits.getKey(key, key);
    }

    @Override
    public void setBlockLimit(Key key, int blockLimit) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        int finalBlockLimit = Math.max(IslandUpgradeConstants.NO_LIMIT_VALUE, blockLimit);

        Log.debug(Debug.SET_BLOCK_LIMIT, owner.getName(), key, finalBlockLimit);

        IntValue oldBlockLimit = this.blockLimits.put(key, IntValue.fixed(finalBlockLimit));

        if (oldBlockLimit != null && !oldBlockLimit.isSynced() &&
                finalBlockLimit == IntValue.getNonSynced(oldBlockLimit, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        plugin.getBlockValues().addCustomBlockKey(key);
        IslandsDatabaseBridge.saveBlockLimit(this, key, finalBlockLimit);
    }

    @Override
    public void removeBlockLimit(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        Log.debug(Debug.REMOVE_BLOCK_LIMIT, owner.getName(), key);

        IntValue oldBlockLimit = this.blockLimits.getRaw(key, null);

        if (oldBlockLimit == null || oldBlockLimit.isSynced()) {
            return;
        }

        this.blockLimits.remove(key);
        IslandsDatabaseBridge.removeBlockLimit(this, key);

        syncBlockLimit(DefaultUpgradeLevel.getInstance(), key);
        plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                syncBlockLimit((SUpgradeLevel) getUpgradeLevel(upgrade), key));
    }

    @Override
    public void clearBlockLimits() {
        Log.debug(Debug.CLEAR_BLOCK_LIMITS, owner.getName());

        List<Key> customBlockLimits = new LinkedList<>();

        this.blockLimits.forEach((key, limitValue) -> {
            if (!limitValue.isSynced()) {
                customBlockLimits.add(key);
            }
        });

        if (customBlockLimits.isEmpty()) {
            return;
        }

        customBlockLimits.forEach(this.blockLimits::remove);
        IslandsDatabaseBridge.clearBlockLimits(this);

        for (Key key : customBlockLimits) {
            syncBlockLimit(DefaultUpgradeLevel.getInstance(), key);
            plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                    syncBlockLimit((SUpgradeLevel) getUpgradeLevel(upgrade), key));
        }
    }

    @Override
    public boolean hasReachedBlockLimit(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        return hasReachedBlockLimit(key, 1);
    }

    @Override
    public boolean hasReachedBlockLimit(Key key, @Size int amount) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkArgument(amount >= 0, "amount parameter must be non-negative.");

        BigInteger amountBig = BigInteger.valueOf(amount);
        int blockLimit = getExactBlockLimit(key);

        if (blockLimit >= 0) {
            // Checking for the specific provided key.
            if (getExactBlockCountAsBigInteger(key).add(amountBig).compareTo(BigInteger.valueOf(blockLimit)) > 0) {
                return true;
            }
        } else {
            // Getting the global key values.
            Key globalKey = ((BaseKey<?>) key).toGlobalKey();
            blockLimit = getBlockLimit(globalKey);

            if (blockLimit >= 0 && getBlockCountAsBigInteger(globalKey).add(amountBig)
                    .compareTo(BigInteger.valueOf(blockLimit)) > 0) {
                return true;
            }
        }

        if (this.blockCategoryLimits.isEmpty()) {
            return false;
        }

        // Checking for the limits of the categories the block is listed in.
        for (KeyCategory blockCategory : plugin.getSettings().getBlockCategoriesMapping().getCategories(key)) {
            int categoryLimit = getBlockCategoryLimit(blockCategory);
            if (categoryLimit >= 0 && getBlocksTracker().getBlockCategoryCount(blockCategory).add(amountBig)
                    .compareTo(BigInteger.valueOf(categoryLimit)) > 0) {
                return true;
            }
        }

        return false;
    }

    @Override
    public int getBlockCategoryLimit(KeyCategory blockCategory) {
        Preconditions.checkNotNull(blockCategory, "blockCategory parameter cannot be null.");

        KeyCategoryId id = KeyCategoryId.of(blockCategory);
        IntValue limit = id == null ? null : this.blockCategoryLimits.get(id);

        return limit == null ? IslandUpgradeConstants.NO_LIMIT_VALUE : limit.get();
    }

    @Override
    public int getBlockCategoryLimitRaw(KeyCategory blockCategory) {
        Preconditions.checkNotNull(blockCategory, "blockCategory parameter cannot be null.");

        KeyCategoryId id = KeyCategoryId.of(blockCategory);

        return IntValue.getNonSynced(id == null ? null : this.blockCategoryLimits.get(id), IslandUpgradeConstants.SYNCED_VALUE);
    }

    @Override
    public Map<KeyCategory, Integer> getBlockCategoryLimits() {
        return this.blockCategoryLimits.toCategoriesMap(plugin.getSettings().getBlockCategoriesMapping(), false);
    }

    @Override
    public Map<KeyCategory, Integer> getCustomBlockCategoryLimits() {
        return this.blockCategoryLimits.toCategoriesMap(plugin.getSettings().getBlockCategoriesMapping(), true);
    }

    @Override
    public void clearBlockCategoryLimits() {
        Log.debug(Debug.CLEAR_BLOCK_CATEGORY_LIMITS, owner.getName());

        List<KeyCategoryId> customBlockCategoryLimits = new LinkedList<>();

        this.blockCategoryLimits.forEach((id, limitValue) -> {
            if (!limitValue.isSynced()) {
                customBlockCategoryLimits.add(id);
            }
        });

        if (customBlockCategoryLimits.isEmpty()) {
            return;
        }

        customBlockCategoryLimits.forEach(this.blockCategoryLimits::remove);
        IslandsDatabaseBridge.clearBlockCategoryLimits(this);

        for (KeyCategoryId id : customBlockCategoryLimits) {
            syncBlockCategoryLimit(DefaultUpgradeLevel.getInstance(), id);
            plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                    syncBlockCategoryLimit((SUpgradeLevel) getUpgradeLevel(upgrade), id));
        }
    }

    @Override
    public void setBlockCategoryLimit(KeyCategory blockCategory, int limit) {
        Preconditions.checkNotNull(blockCategory, "blockCategory parameter cannot be null.");

        KeyCategoryId id = KeyCategoryId.of(blockCategory);
        Preconditions.checkArgument(id != null, "Invalid block category: " + blockCategory.getName());

        int finalLimit = Math.max(IslandUpgradeConstants.NO_LIMIT_VALUE, limit);

        Log.debug(Debug.SET_BLOCK_CATEGORY_LIMIT, owner.getName(), blockCategory.getName(), finalLimit);

        IntValue oldLimit = this.blockCategoryLimits.put(id, IntValue.fixed(finalLimit));

        if (oldLimit != null && !oldLimit.isSynced() &&
                finalLimit == IntValue.getNonSynced(oldLimit, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveBlockCategoryLimit(this, id, finalLimit);
    }

    @Override
    public void removeBlockCategoryLimit(KeyCategory blockCategory) {
        Preconditions.checkNotNull(blockCategory, "blockCategory parameter cannot be null.");

        KeyCategoryId id = KeyCategoryId.of(blockCategory);
        Preconditions.checkArgument(id != null, "Invalid block category: " + blockCategory.getName());

        Log.debug(Debug.REMOVE_BLOCK_CATEGORY_LIMIT, owner.getName(), blockCategory.getName());

        IntValue oldLimit = this.blockCategoryLimits.get(id);

        if (oldLimit == null || oldLimit.isSynced()) {
            return;
        }

        this.blockCategoryLimits.remove(id);
        IslandsDatabaseBridge.removeBlockCategoryLimit(this, id);

        syncBlockCategoryLimit(DefaultUpgradeLevel.getInstance(), id);
        plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                syncBlockCategoryLimit((SUpgradeLevel) getUpgradeLevel(upgrade), id));
    }

    /*
     *  Entities related methods
     */

    @Override
    public IslandEntitiesTrackerAlgorithm getEntitiesTracker() {
        return this.entitiesTracker;
    }

    @Override
    public Map<Key, Integer> getEntitiesLimitsAsKeys() {
        KeyMap<Integer> entityLimitsBuilder = KeyMap.createKeyMap();

        this.entityLimits.forEach((key, limitValue) -> {
            entityLimitsBuilder.put(key, limitValue.get());
        });

        return entityLimitsBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(entityLimitsBuilder);
    }

    @Override
    public Map<Key, Integer> getCustomEntitiesLimits() {
        KeyMap<Integer> entityLimitsBuilder = KeyMap.createKeyMap();

        this.entityLimits.forEach((key, limitValue) -> {
            if (!limitValue.isSynced()) {
                entityLimitsBuilder.put(key, limitValue.get());
            }
        });

        return entityLimitsBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(entityLimitsBuilder);
    }

    @Override
    public int getEntityLimit(EntityType entityType) {
        Preconditions.checkNotNull(entityType, "entityType parameter cannot be null.");

        return getEntityLimit(Keys.of(entityType));
    }

    @Override
    public int getEntityLimit(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        IntValue entityLimit = this.entityLimits.get(key);

        return entityLimit == null ? IslandUpgradeConstants.NO_LIMIT_VALUE : entityLimit.get();
    }

    @Override
    public int getEntityLimitRaw(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        return IntValue.getNonSynced(this.entityLimits.get(key), IslandUpgradeConstants.SYNCED_VALUE);
    }

    @Override
    public int getExactEntityLimitRaw(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        return IntValue.getNonSynced(this.entityLimits.getRaw(key, null), IslandUpgradeConstants.SYNCED_VALUE);
    }

    @Override
    public void setEntityLimit(EntityType entityType, int limit) {
        Preconditions.checkNotNull(entityType, "entityType parameter cannot be null.");

        setEntityLimit(Keys.of(entityType), limit);
    }

    @Override
    public void setEntityLimit(Key key, int entityLimit) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        int finalLimit = Math.max(IslandUpgradeConstants.NO_LIMIT_VALUE, entityLimit);

        Log.debug(Debug.SET_ENTITY_LIMIT, owner.getName(), key, finalLimit);

        IntValue oldEntityLimit = this.entityLimits.put(key, IntValue.fixed(finalLimit));

        if (oldEntityLimit != null && !oldEntityLimit.isSynced() &&
                finalLimit == IntValue.getNonSynced(oldEntityLimit, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveEntityLimit(this, key, finalLimit);
    }

    @Override
    public void removeEntityLimit(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        Log.debug(Debug.REMOVE_ENTITY_LIMIT, owner.getName(), key);

        IntValue oldEntityLimit = this.entityLimits.getRaw(key, null);

        if (oldEntityLimit == null || oldEntityLimit.isSynced()) {
            return;
        }

        this.entityLimits.remove(key);
        IslandsDatabaseBridge.removeEntityLimit(this, key);

        syncEntityLimit(DefaultUpgradeLevel.getInstance(), key);
        plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                syncEntityLimit((SUpgradeLevel) getUpgradeLevel(upgrade), key));
    }

    @Override
    public void clearEntitiesLimits() {
        Log.debug(Debug.CLEAR_ENTITY_LIMITS, owner.getName());

        List<Key> customEntityLimits = new LinkedList<>();

        this.entityLimits.forEach((key, limitValue) -> {
            if (!limitValue.isSynced()) {
                customEntityLimits.add(key);
            }
        });

        if (customEntityLimits.isEmpty()) {
            return;
        }

        customEntityLimits.forEach(this.entityLimits::remove);
        IslandsDatabaseBridge.clearEntityLimits(this);

        for (Key key : customEntityLimits) {
            syncEntityLimit(DefaultUpgradeLevel.getInstance(), key);
            plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                    syncEntityLimit((SUpgradeLevel) getUpgradeLevel(upgrade), key));
        }
    }

    @Override
    public CompletableFuture<Boolean> hasReachedEntityLimit(EntityType entityType) {
        Preconditions.checkNotNull(entityType, "entityType parameter cannot be null.");

        return hasReachedEntityLimit(Keys.of(entityType));
    }

    @Override
    public CompletableFuture<Boolean> hasReachedEntityLimit(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");

        return hasReachedEntityLimit(key, 1);
    }

    @Override
    public CompletableFuture<Boolean> hasReachedEntityLimit(EntityType entityType, @Size int amount) {
        Preconditions.checkNotNull(entityType, "entityType parameter cannot be null.");

        return hasReachedEntityLimit(Keys.of(entityType), amount);
    }

    @Override
    public CompletableFuture<Boolean> hasReachedEntityLimit(Key key, @Size int amount) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkArgument(amount >= 0, "amount parameter must be non-negative.");

        int entityLimit = getEntityLimit(key);

        if (entityLimit >= 0 && this.entitiesTracker.getEntityCount(key) + amount > entityLimit) {
            return CompletableFuture.completedFuture(true);
        }

        if (this.entityCategoryLimits.isEmpty()) {
            return CompletableFuture.completedFuture(false);
        }

        // Checking for the limits of the categories the entity is listed in.
        for (KeyCategory entityCategory : plugin.getSettings().getEntityCategoriesMapping().getCategories(key)) {
            int categoryLimit = getEntityCategoryLimit(entityCategory);
            if (categoryLimit >= 0 && this.entitiesTracker.getEntityCategoryCount(entityCategory) + amount > categoryLimit) {
                return CompletableFuture.completedFuture(true);
            }
        }

        return CompletableFuture.completedFuture(false);
    }

    @Override
    public int getEntityCategoryLimit(KeyCategory entityCategory) {
        Preconditions.checkNotNull(entityCategory, "entityCategory parameter cannot be null.");

        KeyCategoryId id = KeyCategoryId.of(entityCategory);
        IntValue limit = id == null ? null : this.entityCategoryLimits.get(id);

        return limit == null ? IslandUpgradeConstants.NO_LIMIT_VALUE : limit.get();
    }

    @Override
    public int getEntityCategoryLimitRaw(KeyCategory entityCategory) {
        Preconditions.checkNotNull(entityCategory, "entityCategory parameter cannot be null.");

        KeyCategoryId id = KeyCategoryId.of(entityCategory);

        return IntValue.getNonSynced(id == null ? null : this.entityCategoryLimits.get(id), IslandUpgradeConstants.SYNCED_VALUE);
    }

    @Override
    public Map<KeyCategory, Integer> getEntityCategoryLimits() {
        return this.entityCategoryLimits.toCategoriesMap(plugin.getSettings().getEntityCategoriesMapping(), false);
    }

    @Override
    public Map<KeyCategory, Integer> getCustomEntityCategoryLimits() {
        return this.entityCategoryLimits.toCategoriesMap(plugin.getSettings().getEntityCategoriesMapping(), true);
    }

    @Override
    public void clearEntityCategoryLimits() {
        Log.debug(Debug.CLEAR_ENTITY_CATEGORY_LIMITS, owner.getName());

        List<KeyCategoryId> customEntityCategoryLimits = new LinkedList<>();

        this.entityCategoryLimits.forEach((id, limitValue) -> {
            if (!limitValue.isSynced()) {
                customEntityCategoryLimits.add(id);
            }
        });

        if (customEntityCategoryLimits.isEmpty()) {
            return;
        }

        customEntityCategoryLimits.forEach(this.entityCategoryLimits::remove);
        IslandsDatabaseBridge.clearEntityCategoryLimits(this);

        for (KeyCategoryId id : customEntityCategoryLimits) {
            syncEntityCategoryLimit(DefaultUpgradeLevel.getInstance(), id);
            plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                    syncEntityCategoryLimit((SUpgradeLevel) getUpgradeLevel(upgrade), id));
        }
    }

    @Override
    public void setEntityCategoryLimit(KeyCategory entityCategory, int limit) {
        Preconditions.checkNotNull(entityCategory, "entityCategory parameter cannot be null.");

        KeyCategoryId id = KeyCategoryId.of(entityCategory);
        Preconditions.checkArgument(id != null, "Invalid entity category: " + entityCategory.getName());

        int finalLimit = Math.max(IslandUpgradeConstants.NO_LIMIT_VALUE, limit);

        Log.debug(Debug.SET_ENTITY_CATEGORY_LIMIT, owner.getName(), entityCategory.getName(), finalLimit);

        IntValue oldLimit = this.entityCategoryLimits.put(id, IntValue.fixed(finalLimit));

        if (oldLimit != null && !oldLimit.isSynced() &&
                finalLimit == IntValue.getNonSynced(oldLimit, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveEntityCategoryLimit(this, id, finalLimit);
    }

    @Override
    public void removeEntityCategoryLimit(KeyCategory entityCategory) {
        Preconditions.checkNotNull(entityCategory, "entityCategory parameter cannot be null.");

        KeyCategoryId id = KeyCategoryId.of(entityCategory);
        Preconditions.checkArgument(id != null, "Invalid entity category: " + entityCategory.getName());

        Log.debug(Debug.REMOVE_ENTITY_CATEGORY_LIMIT, owner.getName(), entityCategory.getName());

        IntValue oldLimit = this.entityCategoryLimits.get(id);

        if (oldLimit == null || oldLimit.isSynced()) {
            return;
        }

        this.entityCategoryLimits.remove(id);
        IslandsDatabaseBridge.removeEntityCategoryLimit(this, id);

        syncEntityCategoryLimit(DefaultUpgradeLevel.getInstance(), id);
        plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                syncEntityCategoryLimit((SUpgradeLevel) getUpgradeLevel(upgrade), id));
    }

    /*
     *  Upgrades related methods
     */

    @Override
    public UpgradeLevel getUpgradeLevel(Upgrade upgrade) {
        Preconditions.checkNotNull(upgrade, "upgrade parameter cannot be null.");
        return upgrade.getUpgradeLevel(getUpgrades().getOrDefault(upgrade.getName(), 1));
    }

    @Override
    public void setUpgradeLevel(Upgrade upgrade, int level) {
        Preconditions.checkNotNull(upgrade, "upgrade parameter cannot be null.");

        Log.debug(Debug.SET_UPGRADE, owner.getName(), upgrade.getName(), level);

        int currentLevel = getUpgradeLevel(upgrade).getLevel();

        if (currentLevel == level)
            return;

        this.upgrades.setUpgradeLevel(upgrade, level);

        lastUpgradeTime = System.currentTimeMillis();

        IslandsDatabaseBridge.saveUpgrade(this, upgrade, level);

        UpgradeLevel upgradeLevel = getUpgradeLevel(upgrade);

        // Level was downgraded, we need to clear the values of that level and sync all upgrades again
        if (currentLevel > level) {
            syncUpgrades(false);
        } else {
            syncUpgrade((SUpgradeLevel) upgradeLevel, false);
        }

        plugin.getMenus().refreshUpgrades(this);
    }

    @Override
    public Map<String, Integer> getUpgrades() {
        return this.upgrades.getUpgrades();
    }

    @Override
    public void syncUpgrades() {
        syncUpgrades(true);
    }

    @Override
    public void updateUpgrades() {
        syncUpgrades(false);
    }

    @Override
    public long getLastTimeUpgrade() {
        return lastUpgradeTime;
    }

    @Override
    public boolean hasActiveUpgradeCooldown() {
        long lastTimeUpgrade = getLastTimeUpgrade();
        long currentTime = System.currentTimeMillis();
        long upgradeCooldown = plugin.getSettings().getUpgradeCooldown();

        return upgradeCooldown > 0 && lastTimeUpgrade > 0 && currentTime - lastTimeUpgrade <= upgradeCooldown;
    }

    /*
     *  Multipliers related methods
     */

    @Override
    public double getCropGrowthMultiplier() {
        return this.cropGrowth.readAndGet(DoubleValue::get);
    }

    @Override
    public double getCropGrowthRaw() {
        return this.cropGrowth.readAndGet(cropGrowth -> cropGrowth.getNonSynced(IslandUpgradeConstants.SYNCED_VALUE));
    }

    @Override
    public void setCropGrowthMultiplier(double cropGrowth) {
        double finalCropGrowth = Math.max(1, cropGrowth);

        Log.debug(Debug.SET_CROP_GROWTH, owner.getName(), finalCropGrowth);

        DoubleValue oldCropGrowth = this.cropGrowth.set(DoubleValue.fixed(finalCropGrowth));

        if (!oldCropGrowth.isSynced() &&
                finalCropGrowth == DoubleValue.getNonSynced(oldCropGrowth, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveCropGrowth(this);
        notifyCropGrowthChange(finalCropGrowth);
    }

    @Override
    public double getExperienceDropsMultiplier() {
        return this.experienceDrops.readAndGet(DoubleValue::get);
    }

    @Override
    public double getExperienceDropsRaw() {
        return this.experienceDrops.readAndGet(experienceDrops -> experienceDrops.getNonSynced(IslandUpgradeConstants.SYNCED_VALUE));
    }

    @Override
    public void setExperienceDropsMultiplier(double experienceDrops) {
        double finalExperienceDrops = Math.max(1, experienceDrops);

        Log.debug(Debug.SET_EXPERIENCE_DROPS, owner.getName(), finalExperienceDrops);

        DoubleValue oldExperienceDrops = this.experienceDrops.set(DoubleValue.fixed(finalExperienceDrops));

        if (!oldExperienceDrops.isSynced() &&
                finalExperienceDrops == DoubleValue.getNonSynced(oldExperienceDrops, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveExperienceDrops(this);
    }

    @Override
    public double getMobDropsMultiplier() {
        return this.mobDrops.readAndGet(DoubleValue::get);
    }

    @Override
    public double getMobDropsRaw() {
        return this.mobDrops.readAndGet(mobDrops -> mobDrops.getNonSynced(IslandUpgradeConstants.SYNCED_VALUE));
    }

    @Override
    public void setMobDropsMultiplier(double mobDrops) {
        double finalMobDrops = Math.max(1, mobDrops);

        Log.debug(Debug.SET_MOB_DROPS, owner.getName(), finalMobDrops);

        DoubleValue oldMobDrops = this.mobDrops.set(DoubleValue.fixed(finalMobDrops));

        if (!oldMobDrops.isSynced() &&
                finalMobDrops == DoubleValue.getNonSynced(oldMobDrops, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveMobDrops(this);
    }

    @Override
    public double getSpawnerRatesMultiplier() {
        return this.spawnerRates.readAndGet(DoubleValue::get);
    }

    @Override
    public double getSpawnerRatesRaw() {
        return this.spawnerRates.readAndGet(spawnerRates -> spawnerRates.getNonSynced(IslandUpgradeConstants.SYNCED_VALUE));
    }

    @Override
    public void setSpawnerRatesMultiplier(double spawnerRates) {
        double finalSpawnerRates = Math.max(1, spawnerRates);

        Log.debug(Debug.SET_SPAWNER_RATES, owner.getName(), finalSpawnerRates);

        DoubleValue oldSpawnerRates = this.spawnerRates.set(DoubleValue.fixed(finalSpawnerRates));

        if (!oldSpawnerRates.isSynced() &&
                finalSpawnerRates == DoubleValue.getNonSynced(oldSpawnerRates, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveSpawnerRates(this);
    }

    /*
     *  Effects related methods
     */

    @Override
    public Map<PotionEffectType, Integer> getPotionEffects() {
        Map<PotionEffectType, Integer> effectLevelsBuilder = new ArrayMap<>();

        this.effectLevels.forEach((potionEffectType, levelValue) -> {
            effectLevelsBuilder.put(potionEffectType, levelValue.get());
        });

        return effectLevelsBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(effectLevelsBuilder);
    }

    @Override
    public Map<PotionEffectType, Integer> getCustomPotionEffects() {
        Map<PotionEffectType, Integer> effectLevelsBuilder = new ArrayMap<>();

        this.effectLevels.forEach((potionEffectType, levelValue) -> {
            if (!levelValue.isSynced()) {
                effectLevelsBuilder.put(potionEffectType, levelValue.get());
            }
        });

        return effectLevelsBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(effectLevelsBuilder);
    }

    @Override
    public int getPotionEffectLevel(PotionEffectType potionEffectType) {
        Preconditions.checkNotNull(potionEffectType, "potionEffectType parameter cannot be null.");

        IntValue effectLevel = this.effectLevels.get(potionEffectType);

        return effectLevel == null ? 0 : effectLevel.get();
    }

    @Override
    public int getPotionEffectLevelRaw(PotionEffectType potionEffectType) {
        Preconditions.checkNotNull(potionEffectType, "potionEffectType parameter cannot be null.");

        return IntValue.getNonSynced(this.effectLevels.get(potionEffectType), IslandUpgradeConstants.SYNCED_VALUE);
    }

    @Override
    public void setPotionEffect(PotionEffectType potionEffectType, int effectLevel) {
        Preconditions.checkNotNull(potionEffectType, "potionEffectType parameter cannot be null.");

        int finalEffectLevel = Math.max(0, effectLevel);

        Log.debug(Debug.SET_ISLAND_EFFECT, owner.getName(), potionEffectType.getName(), finalEffectLevel);

        IntValue oldEffectLevel = this.effectLevels.put(potionEffectType, IntValue.fixed(finalEffectLevel));

        if (oldEffectLevel != null && !oldEffectLevel.isSynced() &&
                finalEffectLevel == IntValue.getNonSynced(oldEffectLevel, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        registerTask(BukkitExecutor.ensureMain(() -> getAllPlayersInside().forEach(superiorPlayer -> {
            Player player = superiorPlayer.asPlayer();

            if (player != null) {
                if (oldEffectLevel != null && oldEffectLevel.get() > finalEffectLevel) {
                    player.removePotionEffect(potionEffectType);
                }

                if (finalEffectLevel > 0) {
                    PotionEffect potionEffect = new PotionEffect(potionEffectType, Integer.MAX_VALUE, finalEffectLevel - 1);
                    player.addPotionEffect(potionEffect, true);
                }
            }
        })));

        IslandsDatabaseBridge.saveIslandEffect(this, potionEffectType, finalEffectLevel);
    }

    @Override
    public void removePotionEffect(PotionEffectType potionEffectType) {
        Preconditions.checkNotNull(potionEffectType, "potionEffectType parameter cannot be null.");

        Log.debug(Debug.REMOVE_ISLAND_EFFECT, owner.getName(), potionEffectType.getName());

        IntValue oldEffectLevel = this.effectLevels.get(potionEffectType);

        if (oldEffectLevel == null || oldEffectLevel.isSynced()) {
            return;
        }

        // A level of 0 doesn't give the effect, so a potion effect of that type is the player's own.
        if (oldEffectLevel.get() > 0) {
            registerTask(BukkitExecutor.ensureMain(() -> getAllPlayersInside().forEach(superiorPlayer ->
                    removePotionEffect(superiorPlayer.asPlayer(), potionEffectType))));
        }

        this.effectLevels.remove(potionEffectType);
        IslandsDatabaseBridge.removeIslandEffect(this, potionEffectType);

        syncEffectLevel(DefaultUpgradeLevel.getInstance(), potionEffectType);
        plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                syncEffectLevel((SUpgradeLevel) getUpgradeLevel(upgrade), potionEffectType));

        registerTask(BukkitExecutor.ensureMain(() -> getAllPlayersInside().forEach(superiorPlayer ->
                addPotionEffect(superiorPlayer.asPlayer(), potionEffectType))));
    }

    @Override
    public void clearEffects() {
        Log.debug(Debug.CLEAR_ISLAND_EFFECTS, owner.getName());

        List<PotionEffectType> customEffectLevels = new LinkedList<>();
        // Only these are given to the players, as a level of 0 doesn't give the effect.
        List<PotionEffectType> activeCustomEffects = new LinkedList<>();

        this.effectLevels.forEach((potionEffectType, limitValue) -> {
            if (!limitValue.isSynced()) {
                customEffectLevels.add(potionEffectType);

                if (limitValue.get() > 0) {
                    activeCustomEffects.add(potionEffectType);
                }
            }
        });

        if (customEffectLevels.isEmpty()) {
            return;
        }

        registerTask(BukkitExecutor.ensureMain(() -> getAllPlayersInside().forEach(superiorPlayer -> {
            for (PotionEffectType potionEffectType : activeCustomEffects) {
                removePotionEffect(superiorPlayer.asPlayer(), potionEffectType);
            }
        })));

        customEffectLevels.forEach(this.effectLevels::remove);
        IslandsDatabaseBridge.clearIslandEffects(this);

        for (PotionEffectType potionEffectType : customEffectLevels) {
            syncEffectLevel(DefaultUpgradeLevel.getInstance(), potionEffectType);
            plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                    syncEffectLevel((SUpgradeLevel) getUpgradeLevel(upgrade), potionEffectType));
        }

        registerTask(BukkitExecutor.ensureMain(() -> getAllPlayersInside().forEach(superiorPlayer -> {
            for (PotionEffectType potionEffectType : customEffectLevels) {
                addPotionEffect(superiorPlayer.asPlayer(), potionEffectType);
            }
        })));
    }

    @Override
    public void applyEffects(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        if (BuiltinModules.UPGRADES.isUpgradeTypeEnabled(UpgradeTypeIslandEffects.class)) {
            addPotionEffects(superiorPlayer);
        }
    }

    @Override
    public void applyEffects() {
        if (BuiltinModules.UPGRADES.isUpgradeTypeEnabled(UpgradeTypeIslandEffects.class)) {
            getAllPlayersInside().forEach(this::addPotionEffects);
        }
    }

    @Override
    public void removeEffects(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        if (BuiltinModules.UPGRADES.isUpgradeTypeEnabled(UpgradeTypeIslandEffects.class)) {
            removePotionEffects(superiorPlayer);
        }
    }

    @Override
    public void removeEffects() {
        if (BuiltinModules.UPGRADES.isUpgradeTypeEnabled(UpgradeTypeIslandEffects.class)) {
            getAllPlayersInside().forEach(this::removePotionEffects);
        }
    }

    /*
     *  Warps related methods
     */

    @Override
    public Map<String, WarpCategory> getWarpCategories() {
        return Collections.unmodifiableMap(warpCategories);
    }

    @Override
    public WarpCategory getWarpCategory(String name) {
        Preconditions.checkNotNull(name, "name parameter cannot be null.");
        return warpCategories.get(name.toLowerCase(Locale.ENGLISH));
    }

    @Override
    public WarpCategory getWarpCategory(int slot) {
        for (WarpCategory warpCategory : warpCategories.values()) {
            if (warpCategory.getSlot() == slot)
                return warpCategory;
        }
        return null;
    }

    @Override
    public WarpCategory createWarpCategory(String name) {
        Preconditions.checkNotNull(name, "name parameter cannot be null.");

        Log.debug(Debug.CREATE_WARP_CATEGORY, owner.getName(), name);

        WarpCategory warpCategory = warpCategories.get(name.toLowerCase(Locale.ENGLISH));

        if (warpCategory == null) {
            Log.debugResult(Debug.CREATE_WARP_CATEGORY, "Result New Category", name);
            List<Integer> occupiedSlots = warpCategories.values().stream().map(WarpCategory::getSlot).collect(Collectors.toList());

            int slot = 0;
            while (occupiedSlots.contains(slot))
                ++slot;

            warpCategory = loadWarpCategory(name, slot, null);

            IslandsDatabaseBridge.saveWarpCategory(this, warpCategory);

            plugin.getMenus().refreshWarpCategories(this);
        } else {
            Log.debugResult(Debug.CREATE_WARP_CATEGORY, "Result Already Exists", name);
        }

        return warpCategory;
    }

    @Override
    public void renameCategory(WarpCategory warpCategory, String newName) {
        Preconditions.checkNotNull(warpCategory, "warpCategory parameter cannot be null.");
        Preconditions.checkNotNull(newName, "newName parameter cannot be null.");

        warpCategories.remove(warpCategory.getName().toLowerCase(Locale.ENGLISH));
        warpCategories.put(newName.toLowerCase(Locale.ENGLISH), warpCategory);
        warpCategory.setName(newName);
    }

    @Override
    public void deleteCategory(WarpCategory warpCategory) {
        Preconditions.checkNotNull(warpCategory, "warpCategory parameter cannot be null.");

        Log.debug(Debug.DELETE_WARP_CATEGORY, owner.getName(), warpCategory.getName());

        boolean validCategoryRemoval = warpCategories.remove(warpCategory.getName().toLowerCase(Locale.ENGLISH)) != null;

        if (!validCategoryRemoval)
            return;

        IslandsDatabaseBridge.removeWarpCategory(this, warpCategory);

        boolean shouldSaveWarps = !warpCategory.getWarps().isEmpty();

        if (shouldSaveWarps) {
            new LinkedList<>(warpCategory.getWarps()).forEach(this::deleteWarpInternal);
            plugin.getMenus().destroyWarps(warpCategory);
        }

        plugin.getMenus().destroyWarpCategories(this);
    }

    @Override
    public Map<String, IslandWarp> getIslandWarps() {
        return Collections.unmodifiableMap(warpsByName);
    }

    @Override
    public IslandWarp getWarp(Location location) {
        Preconditions.checkNotNull(location, "location parameter cannot be null.");
        Preconditions.checkNotNull(location.getWorld(), "location's world parameter cannot be null.");
        return this.warpsByLocation.readAndGet(warpsByLocation -> {
            LinkedList<IslandWarp> warps = warpsByLocation.get(location);
            return warps == null ? null : warps.getLast();
        });
    }

    @Override
    public List<IslandWarp> getWarps(Location location) {
        Preconditions.checkNotNull(location, "location parameter cannot be null.");
        if (!(location instanceof LazyWorldLocation))
            Preconditions.checkNotNull(location.getWorld(), "location's world cannot be null.");

        return this.warpsByLocation.readAndGet(warpsByLocation -> {
            LinkedList<IslandWarp> warps = warpsByLocation.get(location);
            return warps == null ? Collections.emptyList() : new SequentialListBuilder<IslandWarp>().build(warps);
        });
    }

    @Override
    public List<IslandWarp> getWarps(Dimension dimension, WorldPosition worldPosition) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");
        Preconditions.checkNotNull(worldPosition, "worldPosition parameter cannot be null.");

        return getWarps(dimension, worldPosition.toBlockPosition());
    }

    @Override
    public List<IslandWarp> getWarps(Dimension dimension, BlockPosition blockPosition) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");
        Preconditions.checkNotNull(blockPosition, "blockPosition parameter cannot be null.");

        WorldInfo worldInfo = plugin.getGrid().getIslandsWorldInfo(this, dimension);

        // The dimension may not be enabled.
        if (worldInfo == null)
            return Collections.emptyList();

        return this.warpsByLocation.readAndGet(warpsByLocation -> {
            LinkedList<IslandWarp> warps = warpsByLocation.get(worldInfo.getName(),
                    blockPosition.getX(), blockPosition.getY(), blockPosition.getZ());
            return warps == null ? Collections.emptyList() : new SequentialListBuilder<IslandWarp>().build(warps);
        });
    }

    @Override
    public IslandWarp getWarp(String name) {
        Preconditions.checkNotNull(name, "name parameter cannot be null.");
        return warpsByName.get(name.toLowerCase(Locale.ENGLISH));
    }

    @Override
    public IslandWarp createWarp(String name, Location location, @Nullable WarpCategory warpCategory) {
        Preconditions.checkNotNull(location, "location parameter cannot be null.");
        if (!(location instanceof LazyWorldLocation))
            Preconditions.checkNotNull(location.getWorld(), "location's world cannot be null.");

        String worldName = LazyWorldLocation.getWorldName(location);
        WorldPosition worldPosition = SWorldPosition.of(location);

        return createWarpInternal(name, worldName, worldPosition, warpCategory);
    }

    @Override
    public IslandWarp createWarp(String name, WorldInfo worldInfo, WorldPosition position, @Nullable WarpCategory warpCategory) {
        Preconditions.checkNotNull(worldInfo, "worldInfo parameter cannot be null.");
        Preconditions.checkNotNull(position, "position parameter cannot be null.");

        return createWarpInternal(name, worldInfo.getName(), position, warpCategory);
    }

    private IslandWarp createWarpInternal(String name, String worldName, WorldPosition worldPosition, @Nullable WarpCategory warpCategory) {
        Preconditions.checkNotNull(name, "name parameter cannot be null.");
        Preconditions.checkState(getWarp(name) == null, "Warp already exists: " + name);

        Log.debug(Debug.CREATE_WARP, owner.getName(), name, worldName, worldPosition, warpCategory);

        IslandWarp islandWarp = loadIslandWarp(name, worldName, worldPosition, warpCategory,
                !plugin.getSettings().isPublicWarps(), null);

        IslandsDatabaseBridge.saveWarp(this, islandWarp);

        plugin.getMenus().refreshGlobalWarps();
        plugin.getMenus().refreshWarps(islandWarp.getCategory());

        return islandWarp;
    }

    @Override
    public void relocateWarp(IslandWarp islandWarp, Location location) {
        Preconditions.checkNotNull(islandWarp, "islandWarp parameter cannot be null.");
        Preconditions.checkNotNull(location, "location parameter cannot be null.");

        if (!(location instanceof LazyWorldLocation)) {
            Preconditions.checkNotNull(location.getWorld(), "location's world cannot be null.");
        }

        if (getWarp(islandWarp.getName()) != islandWarp)
            return;

        this.warpsByLocation.write(warpsByLocation -> {
            removeWarpLocation(warpsByLocation, islandWarp);
            addWarpLocation(warpsByLocation, location, islandWarp);
        });
        islandWarp.setLocation(location);
    }

    @Override
    public void renameWarp(IslandWarp islandWarp, String name) {
        Preconditions.checkNotNull(islandWarp, "islandWarp parameter cannot be null.");
        Preconditions.checkNotNull(name, "name parameter cannot be null.");
        Preconditions.checkArgument(IslandUtils.isWarpNameLengthValid(name), "Warp names must cannot be longer than 255 chars.");

        if (getWarp(islandWarp.getName()) != islandWarp)
            return;

        Preconditions.checkState(getWarp(name) == null, "Cannot rename warps to an already existing warps.");

        this.warpsByName.remove(islandWarp.getName().toLowerCase(Locale.ENGLISH));
        this.warpsByName.put(name.toLowerCase(Locale.ENGLISH), islandWarp);
        islandWarp.setName(name);
    }

    @Override
    @Deprecated
    public void deleteWarp(@Nullable SuperiorPlayer superiorPlayer, Location location) {
        Preconditions.checkNotNull(location, "location parameter cannot be null.");
        Preconditions.checkNotNull(location.getWorld(), "location's world parameter cannot be null.");

        IslandWarp islandWarp = getWarp(location);

        if (islandWarp == null)
            return;

        deleteWarpInternal(islandWarp);

        if (superiorPlayer != null)
            Message.DELETE_WARP.send(superiorPlayer, islandWarp.getName());
    }

    @Override
    public void deleteWarps(@Nullable SuperiorPlayer superiorPlayer, Location location) {
        Preconditions.checkNotNull(location, "location parameter cannot be null.");
        if (!(location instanceof LazyWorldLocation))
            Preconditions.checkNotNull(location.getWorld(), "location's world cannot be null.");

        List<IslandWarp> islandWarps = getWarps(location);
        if (islandWarps.isEmpty())
            return;

        for (IslandWarp islandWarp : islandWarps) {
            deleteWarpInternal(islandWarp);
            if (superiorPlayer != null)
                Message.DELETE_WARP.send(superiorPlayer, islandWarp.getName());
        }
    }

    @Override
    public void deleteWarps(@Nullable SuperiorPlayer superiorPlayer, Dimension dimension, WorldPosition worldPosition) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");
        Preconditions.checkNotNull(worldPosition, "worldPosition parameter cannot be null.");
        deleteWarps(superiorPlayer, dimension, worldPosition.toBlockPosition());
    }

    @Override
    public void deleteWarps(@Nullable SuperiorPlayer superiorPlayer, Dimension dimension, BlockPosition blockPosition) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");
        Preconditions.checkNotNull(blockPosition, "blockPosition parameter cannot be null.");

        List<IslandWarp> islandWarps = getWarps(dimension, blockPosition);
        if (islandWarps.isEmpty())
            return;

        for (IslandWarp islandWarp : islandWarps) {
            deleteWarpInternal(islandWarp);
            if (superiorPlayer != null)
                Message.DELETE_WARP.send(superiorPlayer, islandWarp.getName());
        }
    }

    @Override
    public void deleteWarp(String name) {
        Preconditions.checkNotNull(name, "name parameter cannot be null.");
        IslandWarp islandWarp = getWarp(name);
        if (islandWarp != null)
            deleteWarpInternal(islandWarp);
    }

    private void deleteWarpInternal(IslandWarp islandWarp) {
        String name = islandWarp.getName();

        Log.debug(Debug.DELETE_WARP, owner.getName(), name);

        WarpCategory warpCategory = islandWarp.getCategory();

        BukkitExecutor.ensureMain(() -> plugin.getMenus().destroyWarpManage(islandWarp));

        warpsByName.remove(name.toLowerCase(Locale.ENGLISH));

        this.warpsByLocation.write(warpsByLocation -> removeWarpLocation(warpsByLocation, islandWarp));

        warpCategory.getWarps().remove(islandWarp);

        IslandsDatabaseBridge.removeWarp(this, islandWarp);

        if (warpCategory.getWarps().isEmpty())
            deleteCategory(warpCategory);

        plugin.getMenus().refreshGlobalWarps();
        plugin.getMenus().refreshWarps(warpCategory);
    }

    @Override
    public void warpPlayer(SuperiorPlayer superiorPlayer, String warpName) {
        warpPlayer(superiorPlayer, warpName, false);
    }

    @Override
    public void warpPlayer(SuperiorPlayer superiorPlayer, String warpName, boolean force) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");
        Preconditions.checkNotNull(warpName, "warp parameter cannot be null.");

        IslandWarp islandWarp = getWarp(warpName);

        if (islandWarp == null) {
            Message.INVALID_WARP.send(superiorPlayer, warpName);
            return;
        }

        if (!force && !superiorPlayer.hasBypassModeEnabled() && plugin.getSettings().getChargeOnWarp() > 0) {
            if (plugin.getProviders().getEconomyProvider().getBalance(superiorPlayer)
                    .compareTo(BigDecimal.valueOf(plugin.getSettings().getChargeOnWarp())) < 0) {
                Message.NOT_ENOUGH_MONEY_TO_WARP.send(superiorPlayer);
                return;
            }

            plugin.getProviders().getEconomyProvider().withdrawMoney(superiorPlayer,
                    plugin.getSettings().getChargeOnWarp());
        }

        EntityTeleports.warmupTeleport(superiorPlayer, plugin.getSettings().getWarpsWarmup(),
                unused -> warpPlayerWithoutWarmup(superiorPlayer, islandWarp));
    }

    @Override
    public int getWarpsLimit() {
        return this.warpsLimit.readAndGet(IntValue::get);
    }

    @Override
    public int getWarpsLimitRaw() {
        return this.warpsLimit.readAndGet(warpsLimit -> warpsLimit.getNonSynced(IslandUpgradeConstants.SYNCED_VALUE));
    }

    @Override
    public void setWarpsLimit(int warpsLimit) {
        int finalWarpsLimit = Math.max(IslandUpgradeConstants.NO_LIMIT_VALUE, warpsLimit);

        Log.debug(Debug.SET_WARPS_LIMIT, owner.getName(), finalWarpsLimit);

        IntValue oldWarpsLimit = this.warpsLimit.set(IntValue.fixed(finalWarpsLimit));

        if (!oldWarpsLimit.isSynced() &&
                finalWarpsLimit == IntValue.getNonSynced(oldWarpsLimit, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveWarpsLimit(this);
    }

    /*
     *  Ratings related methods
     */

    @Override
    public Rating getRating(SuperiorPlayer superiorPlayer) {
        return ratings.getOrDefault(superiorPlayer.getUniqueId(), Rating.UNKNOWN);
    }

    @Override
    public void setRating(SuperiorPlayer superiorPlayer, Rating rating) {
        // Legacy support for rating can be set to UNKNOWN in order to remove rating.
        // Nowadays, removeRating exists.
        if (rating == Rating.UNKNOWN) {
            removeRating(superiorPlayer);
            return;
        }

        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");
        Preconditions.checkNotNull(rating, "rating parameter cannot be null.");

        Log.debug(Debug.SET_RATING, owner.getName(), superiorPlayer.getName(), rating);

        Rating oldRating = ratings.put(superiorPlayer.getUniqueId(), rating);

        if (rating == oldRating)
            return;

        plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_RATING, this);

        IslandsDatabaseBridge.saveRating(this, superiorPlayer, rating, System.currentTimeMillis());

        plugin.getMenus().refreshIslandRatings(this);
    }

    @Override
    public void removeRating(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        Log.debug(Debug.REMOVE_RATING, owner.getName(), superiorPlayer.getName());

        Rating oldRating = ratings.remove(superiorPlayer.getUniqueId());

        if (oldRating == null)
            return;

        plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_RATING, this);

        IslandsDatabaseBridge.removeRating(this, superiorPlayer);

        plugin.getMenus().refreshIslandRatings(this);
    }

    @Override
    public double getTotalRating() {
        double avg = 0;

        for (Rating rating : ratings.values())
            avg += rating.getValue();

        return avg == 0 ? 0 : avg / getRatingAmount();
    }

    @Override
    public int getRatingAmount() {
        return ratings.size();
    }

    @Override
    public Map<UUID, Rating> getRatings() {
        return Collections.unmodifiableMap(ratings);
    }

    @Override
    public void removeRatings() {
        Log.debug(Debug.REMOVE_RATINGS, owner.getName());

        if (ratings.isEmpty())
            return;

        ratings.clear();

        plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_RATING, this);

        IslandsDatabaseBridge.clearRatings(this);

        plugin.getMenus().refreshIslandRatings(this);
    }

    @Override
    public boolean hasSettingsEnabled(IslandFlag settings) {
        Preconditions.checkNotNull(settings, "settings parameter cannot be null.");

        return this.islandFlags.getOrDefault(settings, (byte) (DEFAULT_FLAGS_CACHE.contains(settings) ? 1 : 0)) == 1;
    }

    @Override
    public Map<IslandFlag, Byte> getAllSettings() {
        return Collections.unmodifiableMap(this.islandFlags);
    }

    @Override
    public void enableSettings(IslandFlag settings) {
        Preconditions.checkNotNull(settings, "settings parameter cannot be null.");

        Log.debug(Debug.ENABLE_ISLAND_FLAG, this.owner.getName(), settings.getName());

        Byte oldStatus = this.islandFlags.put(settings, (byte) 1);

        if (Objects.equals(oldStatus, (byte) 1)) {
            return;
        }

        boolean disableTime = false;
        boolean disableWeather = false;

        // Updating time or weather if necessary
        if (settings == IslandFlags.ALWAYS_DAY) {
            for (SuperiorPlayer superiorPlayer : getAllPlayersInside()) {
                Player player = superiorPlayer.asPlayer();

                if (player != null) {
                    player.setPlayerTime(IslandFlags.ALWAYS_DAY_TIME_VALUE, false);
                }
            }

            disableTime = true;
        } else if (settings == IslandFlags.ALWAYS_MIDDLE_DAY) {
            for (SuperiorPlayer superiorPlayer : getAllPlayersInside()) {
                Player player = superiorPlayer.asPlayer();

                if (player != null) {
                    player.setPlayerTime(IslandFlags.ALWAYS_MIDDLE_DAY_TIME_VALUE, false);
                }
            }

            disableTime = true;
        } else if (settings == IslandFlags.ALWAYS_NIGHT) {
            for (SuperiorPlayer superiorPlayer : getAllPlayersInside()) {
                Player player = superiorPlayer.asPlayer();

                if (player != null) {
                    player.setPlayerTime(IslandFlags.ALWAYS_NIGHT_TIME_VALUE, false);
                }
            }

            disableTime = true;
        } else if (settings == IslandFlags.ALWAYS_MIDDLE_NIGHT) {
            for (SuperiorPlayer superiorPlayer : getAllPlayersInside()) {
                Player player = superiorPlayer.asPlayer();

                if (player != null) {
                    player.setPlayerTime(IslandFlags.ALWAYS_MIDDLE_NIGHT_TIME_VALUE, false);
                }
            }

            disableTime = true;
        } else if (settings == IslandFlags.ALWAYS_SHINY) {
            for (SuperiorPlayer superiorPlayer : getAllPlayersInside()) {
                Player player = superiorPlayer.asPlayer();

                if (player != null) {
                    player.setPlayerWeather(WeatherType.CLEAR);
                }
            }

            disableWeather = true;
        } else if (settings == IslandFlags.ALWAYS_RAIN) {
            for (SuperiorPlayer superiorPlayer : getAllPlayersInside()) {
                Player player = superiorPlayer.asPlayer();

                if (player != null) {
                    player.setPlayerWeather(WeatherType.DOWNFALL);
                }
            }

            disableWeather = true;
        } else if (settings == IslandFlags.PVP) {
            if (plugin.getSettings().isTeleportOnPvPEnable()) {
                for (SuperiorPlayer superiorPlayer : getIslandVisitors()) {
                    superiorPlayer.teleport(plugin.getGrid().getSpawnIsland());
                    Message.ISLAND_GOT_PVP_ENABLED_WHILE_INSIDE.send(superiorPlayer);
                }
            }
        }

        // Only one island flag that change the time can be enabled at a time.
        if (disableTime) {
            if (settings != IslandFlags.ALWAYS_DAY && this.islandFlags.remove(IslandFlags.ALWAYS_DAY) != null) {
                IslandsDatabaseBridge.removeIslandFlag(this, IslandFlags.ALWAYS_DAY);
            }
            if (settings != IslandFlags.ALWAYS_MIDDLE_DAY && this.islandFlags.remove(IslandFlags.ALWAYS_MIDDLE_DAY) != null) {
                IslandsDatabaseBridge.removeIslandFlag(this, IslandFlags.ALWAYS_MIDDLE_DAY);
            }
            if (settings != IslandFlags.ALWAYS_NIGHT && this.islandFlags.remove(IslandFlags.ALWAYS_NIGHT) != null) {
                IslandsDatabaseBridge.removeIslandFlag(this, IslandFlags.ALWAYS_NIGHT);
            }
            if (settings != IslandFlags.ALWAYS_MIDDLE_NIGHT && this.islandFlags.remove(IslandFlags.ALWAYS_MIDDLE_NIGHT) != null) {
                IslandsDatabaseBridge.removeIslandFlag(this, IslandFlags.ALWAYS_MIDDLE_NIGHT);
            }
        }

        // Only one island flag that change the weather can be enabled at a time.
        if (disableWeather) {
            if (settings != IslandFlags.ALWAYS_RAIN && this.islandFlags.remove(IslandFlags.ALWAYS_RAIN) != null) {
                IslandsDatabaseBridge.removeIslandFlag(this, IslandFlags.ALWAYS_RAIN);
            }
            if (settings != IslandFlags.ALWAYS_SHINY && this.islandFlags.remove(IslandFlags.ALWAYS_SHINY) != null) {
                IslandsDatabaseBridge.removeIslandFlag(this, IslandFlags.ALWAYS_SHINY);
            }
        }

        IslandsDatabaseBridge.saveIslandFlag(this, settings, 1);

        plugin.getMenus().refreshSettings(this);
    }

    @Override
    public void disableSettings(IslandFlag settings) {
        Preconditions.checkNotNull(settings, "settings parameter cannot be null.");

        Log.debug(Debug.DISABLE_ISLAND_FLAG, owner.getName(), settings.getName());

        Byte oldStatus = islandFlags.put(settings, (byte) 0);

        if (Objects.equals(oldStatus, (byte) 0)) {
            return;
        }

        if (settings == IslandFlags.ALWAYS_DAY || settings == IslandFlags.ALWAYS_MIDDLE_DAY
                || settings == IslandFlags.ALWAYS_NIGHT || settings == IslandFlags.ALWAYS_MIDDLE_NIGHT) {
            for (SuperiorPlayer superiorPlayer : getAllPlayersInside()) {
                Player player = superiorPlayer.asPlayer();

                if (player != null) {
                    player.resetPlayerTime();
                }
            }
        } else if (settings == IslandFlags.ALWAYS_RAIN || settings == IslandFlags.ALWAYS_SHINY) {
            for (SuperiorPlayer superiorPlayer : getAllPlayersInside()) {
                Player player = superiorPlayer.asPlayer();

                if (player != null) {
                    player.resetPlayerWeather();
                }
            }
        }

        IslandsDatabaseBridge.saveIslandFlag(this, settings, 0);

        plugin.getMenus().refreshSettings(this);
    }

    @Override
    public void resetSettings() {
        Log.debug(Debug.RESET_ISLAND_FLAGS, this.owner.getName());

        if (this.islandFlags.isEmpty()) {
            return;
        }

        this.islandFlags.clear();

        Long time = null;
        WeatherType weatherType = null;
        boolean enablePvP = false;

        if (DEFAULT_FLAGS_CACHE.contains(IslandFlags.ALWAYS_DAY)) {
            time = IslandFlags.ALWAYS_DAY_TIME_VALUE;
        } else if (DEFAULT_FLAGS_CACHE.contains(IslandFlags.ALWAYS_MIDDLE_DAY)) {
            time = IslandFlags.ALWAYS_MIDDLE_DAY_TIME_VALUE;
        } else if (DEFAULT_FLAGS_CACHE.contains(IslandFlags.ALWAYS_NIGHT)) {
            time = IslandFlags.ALWAYS_NIGHT_TIME_VALUE;
        } else if (DEFAULT_FLAGS_CACHE.contains(IslandFlags.ALWAYS_MIDDLE_NIGHT)) {
            time = IslandFlags.ALWAYS_MIDDLE_NIGHT_TIME_VALUE;
        }

        if (DEFAULT_FLAGS_CACHE.contains(IslandFlags.ALWAYS_SHINY)) {
            weatherType = WeatherType.CLEAR;
        } else if (DEFAULT_FLAGS_CACHE.contains(IslandFlags.ALWAYS_RAIN)) {
            weatherType = WeatherType.DOWNFALL;
        }

        if (DEFAULT_FLAGS_CACHE.contains(IslandFlags.PVP)) {
            enablePvP = true;
        }

        boolean teleportOnPvPEnable = plugin.getSettings().isTeleportOnPvPEnable();

        for (SuperiorPlayer superiorPlayer : getAllPlayersInside()) {
            Player player = superiorPlayer.asPlayer();

            if (player != null) {
                if (time == null) {
                    player.resetPlayerTime();
                } else {
                    player.setPlayerTime(time, false);
                }

                if (weatherType == null) {
                    player.resetPlayerWeather();
                } else {
                    player.setPlayerWeather(weatherType);
                }

                if (enablePvP && teleportOnPvPEnable && isVisitor(superiorPlayer, false)) {
                    superiorPlayer.teleport(plugin.getGrid().getSpawnIsland());
                    Message.ISLAND_GOT_PVP_ENABLED_WHILE_INSIDE.send(superiorPlayer);
                }
            }
        }

        IslandsDatabaseBridge.clearIslandFlags(this);

        plugin.getMenus().refreshSettings(this);
    }

    /*
     *  Generator related methods
     */

    @Deprecated
    @Override
    public Map<String, Integer> getGeneratorAmounts(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        KeyMap<IntValue> dimensionGeneratorAmounts = this.generatorAmounts.readAndGet(dimension, EnumerateMap::get);

        if (dimensionGeneratorAmounts == null) {
            return Collections.emptyMap();
        }

        Map<String, Integer> generatorAmountsBuilder = new HashMap<>();

        dimensionGeneratorAmounts.forEach((key, amountValue) ->
                generatorAmountsBuilder.put(key.toString(), amountValue.get()));

        return generatorAmountsBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(generatorAmountsBuilder);
    }

    @Override
    public Map<Key, Integer> getGeneratorAmountsAsKeys(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        KeyMap<IntValue> dimensionGeneratorAmounts = this.generatorAmounts.readAndGet(dimension, EnumerateMap::get);

        if (dimensionGeneratorAmounts == null) {
            return Collections.emptyMap();
        }

        KeyMap<Integer> generatorAmountsBuilder = KeyMap.createKeyMap();

        dimensionGeneratorAmounts.forEach((key, amountValue) ->
                generatorAmountsBuilder.put(key, amountValue.get()));

        return generatorAmountsBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(generatorAmountsBuilder);
    }

    @Override
    public Map<Key, Integer> getCustomGeneratorAmounts(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        KeyMap<IntValue> dimensionGeneratorAmounts = this.generatorAmounts.readAndGet(dimension, EnumerateMap::get);

        if (dimensionGeneratorAmounts == null) {
            return Collections.emptyMap();
        }

        Map<Key, Integer> generatorAmountsBuilder = KeyMap.createKeyMap();

        dimensionGeneratorAmounts.forEach((key, amountValue) -> {
            if (!amountValue.isSynced()) {
                generatorAmountsBuilder.put(key, amountValue.get());
            }
        });

        return generatorAmountsBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(generatorAmountsBuilder);
    }

    @Override
    public int getGeneratorTotalAmount(Dimension dimension) {
        int totalAmount = 0;

        for (int amount : getGeneratorAmountsAsKeys(dimension).values()) {
            totalAmount += amount;
        }

        return totalAmount;
    }

    @Override
    public int getGeneratorAmount(Key key, Dimension dimension) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        KeyMap<IntValue> dimensionGeneratorAmounts = this.generatorAmounts.readAndGet(dimension, EnumerateMap::get);

        if (dimensionGeneratorAmounts == null) {
            return 0;
        }

        IntValue generatorAmount = dimensionGeneratorAmounts.get(key);

        return generatorAmount == null ? 0 : generatorAmount.get();
    }

    @Override
    public int getGeneratorAmountRaw(Key key, Dimension dimension) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        KeyMap<IntValue> dimensionGeneratorAmounts = this.generatorAmounts.readAndGet(dimension, EnumerateMap::get);

        if (dimensionGeneratorAmounts == null) {
            return IslandUpgradeConstants.SYNCED_VALUE;
        }

        return IntValue.getNonSynced(dimensionGeneratorAmounts.get(key), IslandUpgradeConstants.SYNCED_VALUE);
    }

    @Override
    public int getExactGeneratorAmount(Key key, Dimension dimension) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        KeyMap<IntValue> dimensionGeneratorAmounts = this.generatorAmounts.readAndGet(dimension, EnumerateMap::get);

        if (dimensionGeneratorAmounts == null) {
            return 0;
        }

        IntValue generatorAmount = dimensionGeneratorAmounts.getRaw(key, null);

        return generatorAmount == null ? 0 : generatorAmount.get();
    }

    @Override
    public int getExactGeneratorAmountRaw(Key key, Dimension dimension) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        KeyMap<IntValue> dimensionGeneratorAmounts = this.generatorAmounts.readAndGet(dimension, EnumerateMap::get);

        if (dimensionGeneratorAmounts == null) {
            return IslandUpgradeConstants.SYNCED_VALUE;
        }

        return IntValue.getNonSynced(dimensionGeneratorAmounts.getRaw(key, null), IslandUpgradeConstants.SYNCED_VALUE);
    }

    @Override
    public void setGeneratorAmount(Key key, @Size int amount, Dimension dimension) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        int finalGeneratorAmount = Math.max(0, amount);

        Log.debug(Debug.SET_GENERATOR_RATE, owner.getName(), key, finalGeneratorAmount, dimension);

        KeyMap<IntValue> dimensionGeneratorAmount = this.generatorAmounts.writeAndGet(
                generatorAmounts -> generatorAmounts.computeIfAbsent(dimension,
                        unused -> KeyMaps.createConcurrentHashMap(KeyIndicator.MATERIAL)));

        IntValue oldGeneratorAmount = dimensionGeneratorAmount.put(key, IntValue.fixed(finalGeneratorAmount));

        if (oldGeneratorAmount != null && !oldGeneratorAmount.isSynced() &&
                finalGeneratorAmount == IntValue.getNonSynced(oldGeneratorAmount, IslandUpgradeConstants.SYNCED_VALUE)) {
            return;
        }

        IslandsDatabaseBridge.saveGeneratorRate(this, dimension, key, finalGeneratorAmount);
    }

    @Override
    public void removeGeneratorAmount(Key key, Dimension dimension) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        Log.debug(Debug.REMOVE_GENERATOR_RATE, owner.getName(), key, dimension);

        KeyMap<IntValue> dimensionGeneratorAmounts = this.generatorAmounts.readAndGet(dimension, EnumerateMap::get);

        if (dimensionGeneratorAmounts == null) {
            return;
        }

        IntValue oldGeneratorAmount = dimensionGeneratorAmounts.getRaw(key, null);

        if (oldGeneratorAmount == null || oldGeneratorAmount.isSynced()) {
            return;
        }

        dimensionGeneratorAmounts.remove(key);
        IslandsDatabaseBridge.removeGeneratorRate(this, dimension, key);

        syncGeneratorAmount(DefaultUpgradeLevel.getInstance(), key, dimension);
        plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                syncGeneratorAmount((SUpgradeLevel) getUpgradeLevel(upgrade), key, dimension));
    }

    @Override
    public void clearGeneratorAmounts(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        Log.debug(Debug.CLEAR_GENERATOR_RATES, owner.getName(), dimension.getName());

        KeyMap<IntValue> dimensionGeneratorAmounts = this.generatorAmounts.readAndGet(dimension, EnumerateMap::get);

        if (dimensionGeneratorAmounts == null || dimensionGeneratorAmounts.isEmpty()) {
            return;
        }

        List<Key> customGeneratorAmounts = new LinkedList<>();

        dimensionGeneratorAmounts.forEach((key, amountValue) -> {
            if (!amountValue.isSynced()) {
                customGeneratorAmounts.add(key);
            }
        });

        if (customGeneratorAmounts.isEmpty()) {
            return;
        }

        customGeneratorAmounts.forEach(dimensionGeneratorAmounts::remove);
        IslandsDatabaseBridge.clearGeneratorRates(this, dimension);

        for (Key key : customGeneratorAmounts) {
            syncGeneratorAmount(DefaultUpgradeLevel.getInstance(), key, dimension);
            plugin.getUpgrades().getUpgrades().forEach(upgrade ->
                    syncGeneratorAmount((SUpgradeLevel) getUpgradeLevel(upgrade), key, dimension));
        }
    }

    @Deprecated
    @Override
    public Map<String, Integer> getGeneratorPercentages(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        KeyMap<IntValue> dimensionGeneratorAmounts = this.generatorAmounts.readAndGet(dimension, EnumerateMap::get);

        if (dimensionGeneratorAmounts == null) {
            return Collections.emptyMap();
        }

        Map<String, Integer> generatorPercentagesBuilder = new HashMap<>();

        dimensionGeneratorAmounts.forEach((key, amountValue) -> {
            generatorPercentagesBuilder.put(key.toString(), getGeneratorPercentage(key, dimension));
        });

        return generatorPercentagesBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(generatorPercentagesBuilder);
    }

    @Override
    public Map<Key, Integer> getGeneratorPercentagesAsKeys(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        KeyMap<IntValue> dimensionGeneratorAmounts = this.generatorAmounts.readAndGet(dimension, EnumerateMap::get);

        if (dimensionGeneratorAmounts == null) {
            return Collections.emptyMap();
        }

        Map<Key, Integer> generatorPercentagesBuilder = KeyMap.createKeyMap();

        dimensionGeneratorAmounts.forEach((key, amountValue) -> {
            generatorPercentagesBuilder.put(key, getGeneratorPercentage(key, dimension));
        });

        return generatorPercentagesBuilder.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(generatorPercentagesBuilder);
    }

    @Override
    public int getGeneratorPercentage(Key key, Dimension dimension) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        long generatorTotalAmount = IslandUtils.getGeneratorTotalAmount(getGeneratorAmountsAsKeys(dimension));

        return generatorTotalAmount == 0 ? 0 : (int) ((getGeneratorAmount(key, dimension) * 100L) / generatorTotalAmount);
    }

    @Override
    public int getExactGeneratorPercentage(Key key, Dimension dimension) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        long generatorTotalAmount = IslandUtils.getGeneratorTotalAmount(getGeneratorAmountsAsKeys(dimension));

        return generatorTotalAmount == 0 ? 0 : (int) ((getExactGeneratorAmount(key, dimension) * 100L) / generatorTotalAmount);
    }

    @Override
    public void setGeneratorPercentage(Key key, int percentage, Dimension dimension) {
        setGeneratorPercentage(key, percentage, dimension, null, false);
    }

    @Override
    public boolean setGeneratorPercentage(Key key, int percentage, Dimension dimension,
                                          @Nullable SuperiorPlayer caller, boolean callEvent) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkArgument(percentage >= 0 && percentage <= 100,
                "Percentage must be between 0 and 100 - got " + percentage + ".");
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        Log.debug(Debug.SET_GENERATOR_PERCENTAGE, owner.getName(), key, percentage, dimension.getName(), caller, callEvent);

        if (percentage == 0) {
            // There is nothing to remove if the key is not in the generator, or if its amount is already 0.
            if (getExactGeneratorAmount(key, dimension) <= 0) {
                return true;
            }

            if (callEvent && !PluginEventsFactory.callIslandRemoveGeneratorRateEvent(this, caller, key, dimension)) {
                return false;
            }

            zeroGeneratorAmount(key, dimension);
        } else {
            // The new amounts are only calculated here, and applied after the event is called.
            KeyMap<Long> otherGeneratorAmounts = KeyMaps.createHashMap(KeyIndicator.MATERIAL);
            long otherTotalAmount = 0;

            for (Map.Entry<Key, Integer> entry : getGeneratorAmountsAsKeys(dimension).entrySet()) {
                if (entry.getValue() > 0 && !entry.getKey().equals(key)) {
                    otherGeneratorAmounts.put(entry.getKey(), (long) entry.getValue());
                    otherTotalAmount += entry.getValue();
                }
            }

            if (otherTotalAmount == 0) {
                // There are no other blocks, so the rest of the percentage is given to the default block of the generator.
                Key defaultBlock = GeneratorType.fromDimension(dimension).getDefaultBlock();
                if (defaultBlock != null && !defaultBlock.equals(key)) {
                    otherGeneratorAmounts.put(defaultBlock, 1L);
                    otherTotalAmount = 1;
                }
            }

            KeyMap<Long> newDimensionGeneratorAmounts = KeyMaps.createHashMap(KeyIndicator.MATERIAL);
            long amount = 1;

            if (otherTotalAmount > 0) {
                // The exact amounts: the key gets the total amount of the other blocks multiplied by the percentage,
                // and the other blocks are multiplied by the rest of the percentage.
                long multiplier = 100 - percentage;
                amount = otherTotalAmount * percentage;
                otherGeneratorAmounts.forEach((blockKey, value) -> newDimensionGeneratorAmounts.put(blockKey, value * multiplier));

                long greatestCommonDivisor = getGreatestCommonDivisor(amount, newDimensionGeneratorAmounts);

                long newTotalAmount = amount;
                for (long value : newDimensionGeneratorAmounts.values()) {
                    newTotalAmount += value;
                }

                if (newTotalAmount / greatestCommonDivisor > MAX_GENERATOR_TOTAL_AMOUNT) {
                    // The exact amounts need a total that is too big, so the key gets its percentage of the max total,
                    // and the other blocks share the rest of it.
                    amount = MAX_GENERATOR_TOTAL_AMOUNT * percentage / 100;
                    shareAmount(otherGeneratorAmounts, otherTotalAmount, MAX_GENERATOR_TOTAL_AMOUNT - amount,
                            newDimensionGeneratorAmounts);
                    greatestCommonDivisor = getGreatestCommonDivisor(amount, newDimensionGeneratorAmounts);
                }

                // Dividing by the greatest common divisor keeps the total amount as small as possible.
                final long finalGreatestCommonDivisor = greatestCommonDivisor;
                newDimensionGeneratorAmounts.replaceAll((blockKey, value) -> value / finalGreatestCommonDivisor);
                amount /= greatestCommonDivisor;
            }

            int generatorRate = (int) amount;

            if (callEvent) {
                PluginEvent<PluginEventArgs.IslandChangeGeneratorRate> event =
                        PluginEventsFactory.callIslandChangeGeneratorRateEvent(this, caller, key, dimension, generatorRate);

                if (event.isCancelled()) {
                    return false;
                }

                generatorRate = event.getArgs().generatorRate;
            }

            newDimensionGeneratorAmounts.forEach((blockKey, value) -> {
                int newAmount = value.intValue();
                if (newAmount == 0) {
                    zeroGeneratorAmount(blockKey, dimension);
                } else if (getExactGeneratorAmount(blockKey, dimension) != newAmount) {
                    setGeneratorAmount(blockKey, newAmount, dimension);
                }
            });

            setGeneratorAmount(key, generatorRate, dimension);
        }

        return true;
    }

    private static long getGreatestCommonDivisor(long a, long b) {
        return b == 0 ? a : getGreatestCommonDivisor(b, a % b);
    }

    private static long getGreatestCommonDivisor(long amount, Map<Key, Long> amounts) {
        long greatestCommonDivisor = amount;
        for (long value : amounts.values()) {
            greatestCommonDivisor = getGreatestCommonDivisor(greatestCommonDivisor, value);
        }
        return greatestCommonDivisor;
    }

    // Shares the new total between the blocks by their amounts. Every block gets its share rounded down, and the
    // amount that is left is given to the blocks with the biggest remainders, so the shares add up to the new total.
    private static void shareAmount(Map<Key, Long> amounts, long totalAmount, long newTotalAmount,
                                    Map<Key, Long> sharedAmounts) {
        List<Map.Entry<Key, Long>> sortedAmounts = new ArrayList<>(amounts.entrySet());
        sortedAmounts.sort((first, second) -> {
            int compare = Long.compare(second.getValue() * newTotalAmount % totalAmount,
                    first.getValue() * newTotalAmount % totalAmount);
            if (compare == 0)
                compare = Long.compare(second.getValue(), first.getValue());
            return compare != 0 ? compare : first.getKey().toString().compareTo(second.getKey().toString());
        });

        long leftAmount = newTotalAmount;

        for (Map.Entry<Key, Long> entry : sortedAmounts) {
            long sharedAmount = entry.getValue() * newTotalAmount / totalAmount;
            sharedAmounts.put(entry.getKey(), sharedAmount);
            leftAmount -= sharedAmount;
        }

        for (int i = 0; i < leftAmount; ++i) {
            sharedAmounts.merge(sortedAmounts.get(i).getKey(), 1L, Long::sum);
        }
    }

    @Nullable
    @Override
    public Key generateBlock(Location location, boolean optimizeDefaultBlock) {
        Preconditions.checkNotNull(location, "location parameter cannot be null.");
        Preconditions.checkNotNull(location.getWorld(), "location's world cannot be null.");
        Preconditions.checkArgument(isInside(location), "location must be inside island");
        Dimension dimension = plugin.getProviders().getWorldsProvider().getIslandsWorldDimension(location.getWorld());
        return generateBlock(location, dimension, optimizeDefaultBlock);
    }

    @Override
    public Key generateBlock(Location location, Dimension dimension, boolean optimizeDefaultBlock) {
        Preconditions.checkNotNull(location, "location parameter cannot be null.");
        Preconditions.checkNotNull(location.getWorld(), "location's world cannot be null.");
        Preconditions.checkNotNull(dimension, "environment parameter cannot be null.");

        Log.debug(Debug.GENERATE_BLOCK, owner.getName(), location, dimension.getName(), optimizeDefaultBlock);

        // Calculating the total from the same map, instead of calling getGeneratorTotalAmount which builds it again.
        Map<Key, Integer> dimensionGeneratorAmounts = getGeneratorAmountsAsKeys(dimension);

        long generatorTotalAmount = IslandUtils.getGeneratorTotalAmount(dimensionGeneratorAmounts);

        if (generatorTotalAmount == 0) {
            Log.debugResult(Debug.GENERATE_BLOCK, "Return No Generator Rates", "null");
            return null;
        }

        GeneratorType generatorType = GeneratorType.fromDimension(dimension);
        Key defaultBlockKey = generatorType.getDefaultBlock();
        Key newStateKey = defaultBlockKey;

        if (dimensionGeneratorAmounts.size() == 1 && dimensionGeneratorAmounts.values().iterator().next() > 0) {
            newStateKey = dimensionGeneratorAmounts.keySet().iterator().next();
        } else {
            long generatedIndex = ThreadLocalRandom.current().nextLong(generatorTotalAmount);
            long currentIndex = 0;

            for (Map.Entry<Key, Integer> entry : dimensionGeneratorAmounts.entrySet()) {
                currentIndex += entry.getValue();

                if (generatedIndex < currentIndex) {
                    newStateKey = entry.getKey();
                    break;
                }
            }
        }

        PluginEvent<PluginEventArgs.IslandGenerateBlock> event =
                PluginEventsFactory.callIslandGenerateBlockEvent(this, location, newStateKey);

        if (event.isCancelled()) {
            Log.debugResult(Debug.GENERATE_BLOCK, "Return Event Cancelled", "null");
            return null;
        }

        Key generatedBlock = event.getArgs().block;

        if (optimizeDefaultBlock && generatedBlock.equals(defaultBlockKey)) {
            Log.debugResult(Debug.GENERATE_BLOCK, "Return Default Block", generatedBlock);
            return generatedBlock;
        }

        // If the block is a custom block, and the event was cancelled - we need to call the handleBlockPlace manually.
        handleBlockPlace(generatedBlock, 1);

        // Checking whether the plugin should set the block in the world.
        if (event.getArgs().placeBlock) {
            int combinedId;

            try {
                Material generateBlockType = Material.valueOf(generatedBlock.getGlobalKey());
                byte blockData = generatedBlock.getSubKey().isEmpty() ? 0 : Byte.parseByte(generatedBlock.getSubKey());
                combinedId = plugin.getNMSAlgorithms().getCombinedId(generateBlockType, blockData);
            } catch (IllegalArgumentException error) {
                Log.error("Invalid block for generating block: ", generatedBlock);
                combinedId = plugin.getNMSAlgorithms().getCombinedId(
                        ((MaterialKey) defaultBlockKey).getMaterial(), (byte) 0);
            }

            plugin.getNMSWorld().setBlock(location, combinedId);
        }

        plugin.getNMSWorld().playGeneratorSound(location);

        Log.debugResult(Debug.GENERATE_BLOCK, "Return", generatedBlock);

        return generatedBlock;
    }

    /*
     * Schematics related methods
     */

    @Override
    public boolean wasSchematicGenerated(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");
        return this.generatedSchematics.readAndGet(generatedSchematics -> generatedSchematics.contains(dimension));
    }

    @Override
    public void setSchematicGenerate(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");
        setSchematicGenerate(dimension, true);
    }

    @Override
    public void setSchematicGenerate(Dimension dimension, boolean generated) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");

        Log.debug(Debug.SET_SCHEMATIC, dimension.getName(), generated);

        boolean updated = this.generatedSchematics.writeAndGet(generatedSchematics ->
                generated ? generatedSchematics.add(dimension) : generatedSchematics.remove(dimension));

        if (!updated)
            return;

        IslandsDatabaseBridge.saveGeneratedSchematics(this);
    }

    @Override
    public Set<Dimension> getGeneratedSchematics() {
        return Collections.unmodifiableSet(this.generatedSchematics.readAndGet(generatedSchematics ->
                generatedSchematics.collect(Dimension.values())));
    }

    @Override
    public String getSchematicName() {
        return this.schematicName == null ? "" : this.schematicName;
    }

    @Override
    public int getPosition(SortingType sortingType) {
        return plugin.getGrid().getIslandPosition(this, sortingType);
    }

    @Override
    public IslandChest[] getChest() {
        return islandChests.readAndGet(islandChests -> Arrays.copyOf(islandChests, islandChests.length));
    }

    /*
     *  Generator related methods
     */

    @Override
    public int getChestSize() {
        return islandChests.readAndGet(islandChests -> islandChests.length);
    }

    @Override
    public void setChestRows(int index, int rows) {
        Preconditions.checkArgument(index >= 0, "index parameter cannot be negative.");
        Preconditions.checkArgument(rows >= 1 && rows <= 6, "rows parameter must be between 1 and 6.");

        IslandChest[] islandChests = this.islandChests.get();
        int oldSize = islandChests.length;

        boolean updatedIslandChests = false;

        if (index >= oldSize) {
            updatedIslandChests = true;
            islandChests = Arrays.copyOf(islandChests, index + 1);
            this.islandChests.set(islandChests);
            for (int i = oldSize; i <= index; i++) {
                (islandChests[i] = new SIslandChest(this, i)).setRows(plugin.getSettings().getIslandChests().getDefaultSize());
            }
        }

        IslandChest islandChest = islandChests[index];

        if (!updatedIslandChests && islandChest.getRows() == rows) {
            return;
        }

        islandChests[index].setRows(rows);

        IslandsDatabaseBridge.markIslandChestsToBeSaved(this, islandChests[index]);
    }

    @Override
    public void updateChests() {
        IslandChest[] islandChests = this.islandChests.get();

        for (IslandChest islandChest : islandChests) {
            islandChest.updateTitle();
        }

        int defaultPages = plugin.getSettings().getIslandChests().getDefaultPages();
        if (islandChests.length >= defaultPages) {
            return;
        }

        IslandChest[] newIslandChests = Arrays.copyOf(islandChests, defaultPages);

        for (int index = islandChests.length; index < defaultPages; index++) {
            IslandChest islandChest = new SIslandChest(this, index);
            islandChest.setRows(plugin.getSettings().getIslandChests().getDefaultSize());
            newIslandChests[index] = islandChest;
        }

        this.islandChests.set(newIslandChests);

        plugin.getMenus().refreshIslandChest(this);
    }

    private void calcIslandWorthInternal(@Nullable SuperiorPlayer asker, @Nullable Runnable callback) {
        try {
            this.beingRecalculated = true;
            plugin.getGrid().startCalcTask();
            runCalcIslandWorthInternal(asker, callback);
        } catch (Throwable error) {
            // In case of an error, we get out of the recalculate state.
            this.beingRecalculated = false;
            plugin.getGrid().stopCalcTask();
            throw error;
        }
    }

    private void runCalcIslandWorthInternal(@Nullable SuperiorPlayer asker, @Nullable Runnable callback) {
        Log.debug(Debug.CALCULATE_ISLAND, owner.getName(), asker);

        BigDecimal oldWorth = getWorth();
        BigDecimal oldLevel = getIslandLevel();

        CompletableFuture<IslandCalculationAlgorithm.IslandCalculationResult> calculationResult;

        try {
            // Legacy support
            // noinspection deprecation
            calculationResult = calculationAlgorithm.calculateIsland();
        } catch (UnsupportedOperationException ex) {
            calculationResult = calculationAlgorithm.calculateIsland(this);
        }

        calculationResult.whenCompleteAsync((result, error) -> {
            beingRecalculated = false;
            boolean isLastActiveTask = plugin.getGrid().stopCalcTask();

            if (error != null) {
                if (error instanceof TimeoutException) {
                    if (asker != null)
                        Message.ISLAND_WORTH_TIME_OUT.send(asker);
                } else {
                    Log.entering(owner.getName(), asker);
                    Log.error(error, "An unexpected error occurred while calculating island worth:");

                    if (asker != null)
                        Message.ISLAND_WORTH_ERROR.send(asker);
                }

                return;
            }

            clearBlockCounts();
            result.getBlockCounts().forEach((blockKey, amount) -> handleBlockPlaceInternal(blockKey, amount, 0));

            BigDecimal newIslandLevel = getIslandLevel();
            BigDecimal newIslandWorth = getWorth();

            finishCalcIsland(asker, callback, newIslandLevel, newIslandWorth);

            plugin.getMenus().refreshValues(this);
            plugin.getMenus().refreshCounts(this);

            saveBlockCounts(this.currentTotalBlockCounts.get(), oldWorth, oldLevel, true, isLastActiveTask);
            updateLastTime();
        }, BukkitExecutor.SYNC_EXECUTOR);
    }

    private boolean hasGiveInterestFailed() {
        return this.giveInterestFailed;
    }

    private void addPotionEffect(@Nullable Player player, PotionEffectType potionEffectType) {
        if (player == null) {
            return;
        }

        IntValue effectLevel = this.effectLevels.get(potionEffectType);

        if (effectLevel == null || effectLevel.get() < 1) {
            return;
        }

        player.addPotionEffect(new PotionEffect(potionEffectType, Integer.MAX_VALUE, effectLevel.get() - 1), true);
    }

    private void removePotionEffect(@Nullable Player player, PotionEffectType potionEffectType) {
        if (player == null) {
            return;
        }

        player.removePotionEffect(potionEffectType);
    }

    private void addPotionEffects(SuperiorPlayer superiorPlayer) {
        Player player = superiorPlayer.asPlayer();

        if (player == null) {
            return;
        }

        this.effectLevels.forEach((potionEffectType, levelValue) -> {
            int level = levelValue.get();

            if (level > 0) {
                player.addPotionEffect(new PotionEffect(potionEffectType, Integer.MAX_VALUE, level - 1), true);
            }
        });
    }

    private void removePotionEffects(SuperiorPlayer superiorPlayer) {
        Player player = superiorPlayer.asPlayer();

        if (player == null) {
            return;
        }

        // A level of 0 doesn't give the effect, so a potion effect of that type is the player's own.
        this.effectLevels.forEach((potionEffectType, levelValue) -> {
            if (levelValue.get() > 0) {
                player.removePotionEffect(potionEffectType);
            }
        });
    }

    private WarpCategory loadWarpCategory(String name, int slot, @Nullable ItemStack icon) {
        WarpCategory warpCategory = new SWarpCategory(getUniqueId(), name, slot, icon);
        warpCategories.put(name.toLowerCase(Locale.ENGLISH), warpCategory);
        return warpCategory;
    }

    public IslandWarp loadIslandWarp(String name, String worldName, WorldPosition worldPosition, @Nullable WarpCategory warpCategory,
                                     boolean isPrivate, @Nullable ItemStack icon) {
        if (warpCategory == null)
            warpCategory = warpCategories.values().stream().findFirst().orElseGet(() -> createWarpCategory("Default Category"));

        IslandWarp islandWarp = new SIslandWarp(name, worldName, worldPosition, warpCategory, isPrivate, icon);

        islandWarp.getCategory().getWarps().add(islandWarp);

        String warpName = islandWarp.getName().toLowerCase(Locale.ENGLISH);

        if (warpsByName.containsKey(warpName))
            deleteWarp(warpName);

        warpsByName.put(warpName, islandWarp);

        this.warpsByLocation.write(warpsByLocation ->
                addWarpLocation(warpsByLocation, LazyWorldLocation.of(worldName, worldPosition), islandWarp));

        return islandWarp;
    }

    private static void addWarpLocation(Location2ObjectMap<LinkedList<IslandWarp>> warpsByLocation,
                                        Location location, IslandWarp islandWarp) {
        warpsByLocation.computeIfAbsent(location, unused -> new LinkedList<>()).add(islandWarp);
    }

    private static void removeWarpLocation(Location2ObjectMap<LinkedList<IslandWarp>> warpsByLocation, IslandWarp islandWarp) {
        // Other warps may be in the same block, therefore we only remove the given warp and not the entire block.
        Predicate<IslandWarp> warpPredicate = otherWarp -> otherWarp.equals(islandWarp);

        try (ObjectsPools.Wrapper<LazyWorldLocation> wrapper = ObjectsPools.LAZY_LOCATION.obtain()) {
            Location location = islandWarp.getLocation(wrapper.getHandle());
            LinkedList<IslandWarp> warps = warpsByLocation.get(location);
            if (warps != null && warps.removeIf(warpPredicate)) {
                if (warps.isEmpty())
                    warpsByLocation.remove(location);
                return;
            }
        }

        // The location of the warp was changed after it was added, so it is still under its old block.
        warpsByLocation.values().removeIf(warps -> warps.removeIf(warpPredicate) && warps.isEmpty());
    }

    @Override
    public DatabaseBridge getDatabaseBridge() {
        return databaseBridge;
    }

    @Override
    public PersistentDataContainer getPersistentDataContainer() {
        if (persistentDataContainer == null)
            persistentDataContainer = plugin.getFactory().createPersistentDataContainer(this);
        return persistentDataContainer;
    }

    @Override
    public boolean isPersistentDataContainerEmpty() {
        return persistentDataContainer == null || persistentDataContainer.isEmpty();
    }

    @Override
    public void savePersistentDataContainer() {
        IslandsDatabaseBridge.executeFutureSaves(this, IslandsDatabaseBridge.FutureSave.PERSISTENT_DATA);
    }

    /*
     *  Schematic methods
     */

    private void replaceVisitor(SuperiorPlayer originalPlayer, @Nullable SuperiorPlayer newPlayer) {
        uniqueVisitors.write(uniqueVisitors -> {
            Iterator<UniqueVisitor> iterator = uniqueVisitors.iterator();
            while (iterator.hasNext()) {
                UniqueVisitor uniqueVisitor = iterator.next();
                if (uniqueVisitor.getSuperiorPlayer().equals(originalPlayer)) {
                    Log.debugResult(Debug.REPLACE_PLAYER, "Action", "Replace Visitor");
                    if (newPlayer == null) {
                        iterator.remove();
                    } else {
                        uniqueVisitor.setSuperiorPlayer(newPlayer);
                    }
                }
            }
        });
    }

    private void replaceBannedPlayer(SuperiorPlayer originalPlayer, @Nullable SuperiorPlayer newPlayer) {
        if (bannedPlayers.remove(originalPlayer)) {
            Log.debugResult(Debug.REPLACE_PLAYER, "Action", "Replace Banned Player");
            if (newPlayer != null)
                bannedPlayers.add(newPlayer);
        }
    }

    private void replacePermissions(SuperiorPlayer originalPlayer, @Nullable SuperiorPlayer newPlayer) {
        PlayerPrivilegeNode playerPermissionNode = playerPermissions.remove(originalPlayer);
        if (playerPermissionNode != null) {
            Log.debugResult(Debug.REPLACE_PLAYER, "Action", "Replace Permissions");
            if (newPlayer != null)
                playerPermissions.put(newPlayer, playerPermissionNode);
        }
    }

    private void saveBlockCounts(BigInteger currentTotalBlocksCount, BigDecimal oldWorth, BigDecimal oldLevel) {
        saveBlockCounts(currentTotalBlocksCount, oldWorth, oldLevel, false, true);
    }

    private void saveBlockCounts(BigInteger currentTotalBlocksCount, BigDecimal oldWorth, BigDecimal oldLevel,
                                 boolean forceBlocksCountSave, boolean sortIslands) {
        BigDecimal newWorth = getWorth();
        BigDecimal newLevel = getIslandLevel();

        if (oldLevel.compareTo(newLevel) != 0 || oldWorth.compareTo(newWorth) != 0) {
            registerTask(BukkitExecutor.async(() ->
                    PluginEventsFactory.callIslandWorthUpdateEvent(this, oldWorth, oldLevel, newWorth, newLevel), 0L));
        }

        BigInteger deltaBlockCounts = this.lastSavedBlockCounts.subtract(currentTotalBlocksCount);
        if (deltaBlockCounts.compareTo(BigInteger.ZERO) < 0)
            deltaBlockCounts = deltaBlockCounts.negate();

        if (forceBlocksCountSave || deltaBlockCounts.compareTo(plugin.getSettings().getBlockCountsSaveThreshold()) >= 0) {
            this.lastSavedBlockCounts = currentTotalBlocksCount;
            IslandsDatabaseBridge.saveBlockCounts(this);
            plugin.getMenus().refreshValues(this);
            plugin.getMenus().refreshCounts(this);
            if (sortIslands) {
                plugin.getGrid().sortIslands(SortingTypes.BY_WORTH);
                plugin.getGrid().sortIslands(SortingTypes.BY_LEVEL);
            }
        } else {
            IslandsDatabaseBridge.markBlockCountsToBeSaved(this);
        }
    }

    /*
     *  Island top methods
     */

    private void warpPlayerWithoutWarmup(SuperiorPlayer superiorPlayer, IslandWarp islandWarp) {
        try (ObjectsPools.Wrapper<LazyWorldLocation> wrapper = ObjectsPools.LAZY_LOCATION.obtain()) {
            Location location = islandWarp.getLocation(wrapper.getHandle());

            if (location.getWorld() == null) {
                Location clonedLocation = location.clone();
                IslandWorlds.accessIslandWorldAsync(this, location, true, islandWorldResult -> {
                    islandWorldResult.ifRight(Throwable::printStackTrace).ifLeft(world -> {
                        clonedLocation.setWorld(world);
                        warpPlayerWithoutWarmupWorldLoaded(superiorPlayer, islandWarp, clonedLocation);
                    });
                });
            } else {
                warpPlayerWithoutWarmupWorldLoaded(superiorPlayer, islandWarp, location);
            }
        }
    }

    private void warpPlayerWithoutWarmupWorldLoaded(SuperiorPlayer superiorPlayer, IslandWarp islandWarp, Location location) {
        // Warp doesn't exist anymore.
        if (getWarp(islandWarp.getName()) == null) {
            Message.INVALID_WARP.send(superiorPlayer, islandWarp.getName());
            deleteWarp(islandWarp.getName());
            return;
        }

        superiorPlayer.setTeleportTask(null);

        if (!isInsideRange(location) || !WorldBlocks.isSafeBlock(location.getBlock())) {
            Message.UNSAFE_WARP.send(superiorPlayer);
            if (plugin.getSettings().getDeleteUnsafeWarps())
                deleteWarp(islandWarp.getName());
            return;
        }

        superiorPlayer.teleportWithResult(location, result -> {
            if (result == PlayerTeleportAlgorithm.TeleportResult.SUCCESS) {
                Message.TELEPORTED_TO_WARP.send(superiorPlayer);
                if (superiorPlayer.isShownAsOnline()) {
                    IslandUtils.sendMessage(this, Message.TELEPORTED_TO_WARP_ANNOUNCEMENT,
                            Collections.singletonList(superiorPlayer.getUniqueId()), superiorPlayer.getName(), islandWarp.getName());
                }
            }
        });
    }

    /*
     *  Vault related methods
     */

    @Override
    public void completeMission(Mission<?> mission) {
        Preconditions.checkNotNull(mission, "mission parameter cannot be null.");
        Preconditions.checkArgument(mission.getIslandMission(), "mission parameter must be island-mission.");
        this.changeAmountMissionsCompletedInternal(mission, false, counter -> counter.inc(1));
    }

    @Override
    public void resetMission(Mission<?> mission) {
        Preconditions.checkNotNull(mission, "mission parameter cannot be null.");
        Preconditions.checkArgument(mission.getIslandMission(), "mission parameter must be island-mission.");
        this.changeAmountMissionsCompletedInternal(mission, true, counter -> counter.inc(-1));
    }

    @Override
    public boolean hasCompletedMission(Mission<?> mission) {
        return getAmountMissionCompleted(mission) > 0;
    }

    @Override
    public boolean canCompleteMissionAgain(Mission<?> mission) {
        Preconditions.checkNotNull(mission, "mission parameter cannot be null.");
        if (!mission.getIslandMission())
            return false;

        Optional<MissionData> missionDataOptional = plugin.getMissions().getMissionData(mission);

        if (missionDataOptional.isPresent()) {
            int resetAmount = missionDataOptional.get().getResetAmount();
            return resetAmount <= 0 || getAmountMissionCompleted(mission) < resetAmount;
        }

        return false;
    }

    @Override
    public int getAmountMissionCompleted(Mission<?> mission) {
        Preconditions.checkNotNull(mission, "mission parameter cannot be null.");
        Counter finishCount = mission.getIslandMission() ? completedMissions.get(new MissionReference(mission)) : null;
        return finishCount == null ? 0 : finishCount.get();
    }

    @Override
    public void setAmountMissionCompleted(Mission<?> mission, int finishCount) {
        Preconditions.checkNotNull(mission, "mission parameter cannot be null.");
        Preconditions.checkArgument(mission.getIslandMission(), "mission parameter must be island-mission.");
        this.changeAmountMissionsCompletedInternal(mission, true, counter -> counter.set(finishCount));
    }

    private void changeAmountMissionsCompletedInternal(Mission<?> mission, boolean clearData, Function<Counter, Integer> action) {
        String missionName = mission.getName();

        MissionReference missionReference = new MissionReference(mission);

        Counter finishCount = completedMissions.computeIfAbsent(missionReference, r -> new Counter(0));
        int oldFinishCount = action.apply(finishCount);
        int newFinishCount = finishCount.get();

        Log.debug(Debug.SET_ISLAND_MISSION_COMPLETED, missionName, finishCount);

        if (clearData)
            mission.clearData(getOwner());

        if (newFinishCount > 0) {
            if (newFinishCount == oldFinishCount)
                return;

            IslandsDatabaseBridge.saveMission(this, mission, newFinishCount);
        } else {
            completedMissions.remove(missionReference);

            if (oldFinishCount <= 0)
                return;

            IslandsDatabaseBridge.removeMission(this, mission);
        }

        plugin.getMenus().refreshMissionsCategory(mission.getMissionCategory());
    }

    @Override
    public List<Mission<?>> getCompletedMissions() {
        return new SequentialListBuilder<MissionReference>()
                .filter(MissionReference::isValid)
                .map(completedMissions.keySet(), MissionReference::getMission);
    }

    @Override
    public Map<Mission<?>, Integer> getCompletedMissionsWithAmounts() {
        Map<Mission<?>, Integer> completedMissions = new LinkedHashMap<>();

        this.completedMissions.forEach((mission, finishCount) -> {
            if (mission.isValid())
                completedMissions.put(mission.getMission(), finishCount.get());
        });

        return completedMissions.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(completedMissions);
    }

    /*
     *  Object related methods
     */

    @Override
    public int hashCode() {
        return this.uuid.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Island && (this == obj || this.uuid.equals(((Island) obj).getUniqueId()));
    }

    @Override
    @SuppressWarnings("all")
    public int compareTo(Island other) {
        if (other == null)
            return -1;

        SortingType sortingType = SortingTypes.getIslandTopSorting();
        Comparator<Island> comparator = sortingType.getComparator();

        int result = comparator.compare(this, other);
        if (result != 0)
            return result;

        return getOwner().getName().compareTo(other.getOwner().getName());
    }

    /*
     *  Private methods
     */

    private IslandChest[] createDefaultIslandChests() {
        IslandChest[] islandChests = new IslandChest[plugin.getSettings().getIslandChests().getDefaultPages()];
        for (int i = 0; i < islandChests.length; i++) {
            if (islandChests[i] == null) {
                islandChests[i] = new SIslandChest(this, i);
                islandChests[i].setRows(plugin.getSettings().getIslandChests().getDefaultSize());
            }
        }
        return islandChests;
    }

    private void startBankInterest() {
        if (!BuiltinModules.BANK.getConfiguration().isBankInterestEnabled())
            return;

        int bankInterestInterval = BuiltinModules.BANK.getConfiguration().getBankInterestInterval();
        long currentTime = System.currentTimeMillis() / 1000;
        long ticksToNextInterest = (bankInterestInterval - (currentTime - this.lastInterest)) * 20;

        // If the interest should already be given, we give it in the next tick and not now. The island is still being
        // created and its changes are not saved to the database yet, so it would be given again after a restart.
        resetBankInterestTask(Math.max(1L, ticksToNextInterest));
    }

    private void checkMembersDuplication() {
        members.write(members -> {
            Iterator<SuperiorPlayer> iterator = members.iterator();
            while (iterator.hasNext()) {
                SuperiorPlayer superiorPlayer = iterator.next();
                if (superiorPlayer.equals(owner) || !this.equals(superiorPlayer.getIsland())) {
                    iterator.remove();
                    IslandsDatabaseBridge.removeMember(this, superiorPlayer);
                }
            }
        });
    }

    private void syncUpgrades(boolean overrideCustom) {
        clearUpgrades(overrideCustom);

        // We want to sync the default upgrade first, then the actual upgrades.
        syncUpgrade(DefaultUpgradeLevel.getInstance(), overrideCustom);

        // Syncing all real upgrades.
        plugin.getUpgrades().getUpgrades().forEach(upgrade -> syncUpgrade((SUpgradeLevel) getUpgradeLevel(upgrade), overrideCustom));
    }

    private void clearUpgrades(boolean overrideCustom) {
        if (overrideCustom || this.borderSize.get().isSynced()) {
            setIslandSizeInternal(IntValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE));
        }

        this.cropGrowth.set(cropGrowth -> {
            if (overrideCustom || cropGrowth.isSynced()) {
                notifyCropGrowthChange(IslandUpgradeConstants.SYNCED_VALUE);

                return DoubleValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE);
            }

            return cropGrowth;
        });

        this.experienceDrops.set(experienceDrops -> {
            if (overrideCustom || experienceDrops.isSynced()) {
                return DoubleValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE);
            }

            return experienceDrops;
        });

        this.mobDrops.set(mobDrops -> {
            if (overrideCustom || mobDrops.isSynced()) {
                return DoubleValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE);
            }

            return mobDrops;
        });

        this.spawnerRates.set(spawnerRates -> {
            if (overrideCustom || spawnerRates.isSynced()) {
                return DoubleValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE);
            }

            return spawnerRates;
        });

        this.bankLimit.set(bankLimit -> {
            if (overrideCustom || bankLimit.isSynced()) {
                return Value.syncedFixed(IslandUpgradeConstants.SYNCED_BANK_LIMIT_VALUE);
            }

            return bankLimit;
        });

        this.coopLimit.set(coopLimit -> {
            if (overrideCustom || coopLimit.isSynced()) {
                return IntValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE);
            }

            return coopLimit;
        });

        this.teamLimit.set(teamLimit -> {
            if (overrideCustom || teamLimit.isSynced()) {
                return IntValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE);
            }

            return teamLimit;
        });

        this.warpsLimit.set(warpsLimit -> {
            if (overrideCustom || warpsLimit.isSynced()) {
                return IntValue.syncedFixed(IslandUpgradeConstants.SYNCED_VALUE);
            }

            return warpsLimit;
        });

        this.blockLimits.forEach((key, blockLimit) -> {
            if (overrideCustom && !blockLimit.isSynced()) {
                IslandsDatabaseBridge.removeBlockLimit(this, key);
            }

            if (overrideCustom || blockLimit.isSynced()) {
                this.blockLimits.remove(key);
            }
        });

        if (overrideCustom) {
            this.blockCategoryLimits.forEach((id, blockCategoryLimit) -> {
                if (!blockCategoryLimit.isSynced()) {
                    IslandsDatabaseBridge.removeBlockCategoryLimit(this, id);
                }
            });
        }

        this.blockCategoryLimits.removeIf(blockCategoryLimit -> overrideCustom || blockCategoryLimit.isSynced());

        this.entityLimits.forEach((key, entityLimit) -> {
            if (overrideCustom && !entityLimit.isSynced()) {
                IslandsDatabaseBridge.removeEntityLimit(this, key);
            }

            if (overrideCustom || entityLimit.isSynced()) {
                this.entityLimits.remove(key);
            }
        });

        if (overrideCustom) {
            this.entityCategoryLimits.forEach((id, entityCategoryLimit) -> {
                if (!entityCategoryLimit.isSynced()) {
                    IslandsDatabaseBridge.removeEntityCategoryLimit(this, id);
                }
            });
        }

        this.entityCategoryLimits.removeIf(entityCategoryLimit -> overrideCustom || entityCategoryLimit.isSynced());

        this.roleLimits.write(roleLimits -> {
            Iterator<Int2ObjectMapView.Entry<IntValue>> iterator = roleLimits.entryIterator();

            while (iterator.hasNext()) {
                Int2ObjectMapView.Entry<IntValue> entry = iterator.next();

                if (overrideCustom && !entry.getValue().isSynced()) {
                    PlayerRole playerRole = plugin.getRoles().getPlayerRoleFromId(entry.getKey());

                    if (playerRole != null) {
                        IslandsDatabaseBridge.removeRoleLimit(this, playerRole);
                    }
                }

                if (overrideCustom || entry.getValue().isSynced()) {
                    iterator.remove();
                }
            }
        });

        this.generatorAmounts.write(generatorAmounts -> {
            for (Dimension dimension : Dimension.values()) {
                KeyMap<IntValue> dimensionGeneratorAmounts = generatorAmounts.get(dimension);

                if (dimensionGeneratorAmounts != null) {
                    Iterator<Map.Entry<Key, IntValue>> iterator = dimensionGeneratorAmounts.entrySet().iterator();

                    while (iterator.hasNext()) {
                        Map.Entry<Key, IntValue> entry = iterator.next();

                        if (overrideCustom && !entry.getValue().isSynced()) {
                            IslandsDatabaseBridge.removeGeneratorRate(this, dimension, entry.getKey());
                        }

                        if (overrideCustom || entry.getValue().isSynced()) {
                            iterator.remove();
                        }
                    }
                }
            }
        });

        this.effectLevels.forEach((potionEffectType, effectLevel) -> {
            if (overrideCustom && !effectLevel.isSynced()) {
                IslandsDatabaseBridge.removeIslandEffect(this, potionEffectType);
            }

            if (overrideCustom || effectLevel.isSynced()) {
                this.effectLevels.remove(potionEffectType);
            }
        });

        if (overrideCustom) {
            IslandsDatabaseBridge.clearIslandSettings(this);
        }
    }

    private void syncUpgrade(SUpgradeLevel upgradeLevel, boolean overrideCustom) {
        if (upgradeLevel.hasBorderSize()) {
            IntValue islandSize = this.borderSize.get();

            if (overrideCustom || islandSize.isSynced()) {
                setIslandSizeInternal(upgradeLevel.getBorderSizeUpgradeValue());
            }
        }

        if (upgradeLevel.hasCropGrowth()) {
            this.cropGrowth.set(cropGrowth -> {
                if (overrideCustom || cropGrowth.isSynced()) {
                    notifyCropGrowthChange(upgradeLevel.getCropGrowth());
                    return upgradeLevel.getCropGrowthUpgradeValue();
                }

                return cropGrowth;
            });
        }

        if (upgradeLevel.hasExperienceDrops()) {
            this.experienceDrops.set(experienceDrops -> {
                if (overrideCustom || experienceDrops.isSynced()) {
                    return upgradeLevel.getExperienceDropsUpgradeValue();
                }

                return experienceDrops;
            });
        }

        if (upgradeLevel.hasMobDrops()) {
            this.mobDrops.set(mobDrops -> {
                if (overrideCustom || mobDrops.isSynced()) {
                    return upgradeLevel.getMobDropsUpgradeValue();
                }

                return mobDrops;
            });
        }

        if (upgradeLevel.hasSpawnerRates()) {
            this.spawnerRates.set(spawnerRates -> {
                if (overrideCustom || spawnerRates.isSynced()) {
                    return upgradeLevel.getSpawnerRatesUpgradeValue();
                }

                return spawnerRates;
            });
        }

        if (upgradeLevel.hasBankLimit()) {
            this.bankLimit.set(bankLimit -> {
                if (overrideCustom || bankLimit.isSynced()) {
                    return upgradeLevel.getBankLimitUpgradeValue();
                }

                return bankLimit;
            });
        }

        if (upgradeLevel.hasCoopLimit()) {
            this.coopLimit.set(coopLimit -> {
                if (overrideCustom || coopLimit.isSynced()) {
                    return upgradeLevel.getCoopLimitUpgradeValue();
                }

                return coopLimit;
            });
        }

        if (upgradeLevel.hasTeamLimit()) {
            this.teamLimit.set(teamLimit -> {
                if (overrideCustom || teamLimit.isSynced()) {
                    return upgradeLevel.getTeamLimitUpgradeValue();
                }

                return teamLimit;
            });
        }

        if (upgradeLevel.hasWarpsLimit()) {
            this.warpsLimit.set(warpsLimit -> {
                if (overrideCustom || warpsLimit.isSynced()) {
                    return upgradeLevel.getWarpsLimitUpgradeValue();
                }

                return warpsLimit;
            });
        }

        for (Map.Entry<Key, IntValue> entry : upgradeLevel.getBlockLimitsUpgradeValue().entrySet()) {
            IntValue currentValue = this.blockLimits.getRaw(entry.getKey(), null);

            if (currentValue == null || overrideCustom || currentValue.isSynced()) {
                if (entry.getValue().get() < 0) {
                    this.blockLimits.remove(entry.getKey());
                } else {
                    this.blockLimits.put(entry.getKey(), entry.getValue());
                }
            }
        }

        for (Map.Entry<KeyCategoryId, IntValue> entry : upgradeLevel.getBlockCategoryLimitsUpgradeValue().entrySet()) {
            IntValue currentValue = this.blockCategoryLimits.get(entry.getKey());

            if (currentValue == null || overrideCustom || currentValue.isSynced()) {
                if (entry.getValue().get() < 0) {
                    this.blockCategoryLimits.remove(entry.getKey());
                } else {
                    this.blockCategoryLimits.put(entry.getKey(), entry.getValue());
                }
            }
        }

        for (Map.Entry<Key, IntValue> entry : upgradeLevel.getEntityLimitsUpgradeValue().entrySet()) {
            IntValue currentValue = this.entityLimits.getRaw(entry.getKey(), null);

            if (currentValue == null || overrideCustom || currentValue.isSynced()) {
                if (entry.getValue().get() < 0) {
                    this.entityLimits.remove(entry.getKey());
                } else {
                    this.entityLimits.put(entry.getKey(), entry.getValue());
                }
            }
        }

        for (Map.Entry<KeyCategoryId, IntValue> entry : upgradeLevel.getEntityCategoryLimitsUpgradeValue().entrySet()) {
            IntValue currentValue = this.entityCategoryLimits.get(entry.getKey());

            if (currentValue == null || overrideCustom || currentValue.isSynced()) {
                if (entry.getValue().get() < 0) {
                    this.entityCategoryLimits.remove(entry.getKey());
                } else {
                    this.entityCategoryLimits.put(entry.getKey(), entry.getValue());
                }
            }
        }

        this.roleLimits.write(roleLimits -> {
            for (Map.Entry<PlayerRole, IntValue> entry : upgradeLevel.getRoleLimitsUpgradeValue().entrySet()) {
                IntValue currentValue = roleLimits.get(entry.getKey().getId());

                if (currentValue == null || overrideCustom || currentValue.isSynced()) {
                    if (entry.getValue().get() < 0) {
                        roleLimits.remove(entry.getKey().getId());
                    } else {
                        roleLimits.put(entry.getKey().getId(), entry.getValue());
                    }
                }
            }
        });

        EnumerateMap<Dimension, Map<Key, IntValue>> upgradeGeneratorAmounts = upgradeLevel.getGeneratorUpgradeValue();
        if (!upgradeGeneratorAmounts.isEmpty()) {
            this.generatorAmounts.write(generatorAmounts -> {
                for (Dimension dimension : Dimension.values()) {
                    Map<Key, IntValue> upgradeDimensionGeneratorAmounts = upgradeGeneratorAmounts.get(dimension);

                    if (upgradeDimensionGeneratorAmounts == null) {
                        continue;
                    }

                    KeyMap<IntValue> dimensionGeneratorAmounts = generatorAmounts.get(dimension);

                    if (dimensionGeneratorAmounts != null && !upgradeDimensionGeneratorAmounts.isEmpty()) {
                        KeyMap<IntValue> dimensionGeneratorAmountsCopy = dimensionGeneratorAmounts;
                        dimensionGeneratorAmountsCopy.removeIf(key -> dimensionGeneratorAmountsCopy.get(key).isSynced());
                    }

                    for (Map.Entry<Key, IntValue> entry : upgradeDimensionGeneratorAmounts.entrySet()) {
                        IntValue currentValue = dimensionGeneratorAmounts == null ? null : dimensionGeneratorAmounts.getRaw(entry.getKey(), null);

                        if (currentValue == null || overrideCustom || currentValue.isSynced()) {
                            if (entry.getValue().get() < 0) {
                                if (dimensionGeneratorAmounts != null) {
                                    dimensionGeneratorAmounts.remove(entry.getKey());
                                }
                            } else {
                                if (dimensionGeneratorAmounts == null) {
                                    dimensionGeneratorAmounts = KeyMaps.createConcurrentHashMap(KeyIndicator.MATERIAL);
                                    generatorAmounts.put(dimension, dimensionGeneratorAmounts);
                                }

                                dimensionGeneratorAmounts.put(entry.getKey(), entry.getValue());
                            }
                        }
                    }
                }
            });
        }

        boolean editedIslandEffects = false;

        for (Map.Entry<PotionEffectType, IntValue> entry : upgradeLevel.getPotionEffectsUpgradeValue().entrySet()) {
            IntValue currentValue = this.effectLevels.get(entry.getKey());

            if (currentValue == null || overrideCustom || currentValue.isSynced()) {
                if (entry.getValue().get() < 0) {
                    this.effectLevels.remove(entry.getKey());
                } else {
                    this.effectLevels.put(entry.getKey(), entry.getValue());
                }

                editedIslandEffects = true;
            }
        }

        if (editedIslandEffects) {
            applyEffects();
        }
    }

    private void syncBlockLimit(SUpgradeLevel upgradeLevel, Key key) {
        IntValue blockLimit = upgradeLevel.getBlockLimitsUpgradeValue().get(key);

        if (blockLimit != null) {
            if (blockLimit.get() < 0) {
                this.blockLimits.remove(key);
            } else {
                this.blockLimits.put(key, blockLimit);
            }
        }
    }

    private void syncBlockCategoryLimit(SUpgradeLevel upgradeLevel, KeyCategoryId id) {
        int blockCategoryLimit = upgradeLevel.getBlockCategoryLimitUpgradeValue(id);

        if (blockCategoryLimit != IslandUpgradeConstants.SYNCED_VALUE) {
            if (blockCategoryLimit < 0) {
                this.blockCategoryLimits.remove(id);
            } else {
                this.blockCategoryLimits.put(id, IntValue.syncedFixed(blockCategoryLimit));
            }
        }
    }

    private void syncEntityLimit(SUpgradeLevel upgradeLevel, Key key) {
        IntValue entityLimit = upgradeLevel.getEntityLimitsUpgradeValue().get(key);

        if (entityLimit != null) {
            if (entityLimit.get() < 0) {
                this.entityLimits.remove(key);
            } else {
                this.entityLimits.put(key, entityLimit);
            }
        }
    }

    private void syncEntityCategoryLimit(SUpgradeLevel upgradeLevel, KeyCategoryId id) {
        int entityCategoryLimit = upgradeLevel.getEntityCategoryLimitUpgradeValue(id);

        if (entityCategoryLimit != IslandUpgradeConstants.SYNCED_VALUE) {
            if (entityCategoryLimit < 0) {
                this.entityCategoryLimits.remove(id);
            } else {
                this.entityCategoryLimits.put(id, IntValue.syncedFixed(entityCategoryLimit));
            }
        }
    }

    private void syncRoleLimit(SUpgradeLevel upgradeLevel, PlayerRole playerRole) {
        IntValue roleLimit = upgradeLevel.getRoleLimitsUpgradeValue().get(playerRole);

        if (roleLimit != null) {
            if (roleLimit.get() < 0) {
                this.roleLimits.write(roleLimits -> roleLimits.remove(playerRole.getId()));
            } else {
                this.roleLimits.write(roleLimits -> roleLimits.put(playerRole.getId(), roleLimit));
            }
        }
    }

    private void syncEffectLevel(SUpgradeLevel upgradeLevel, PotionEffectType potionEffectType) {
        IntValue effectLevel = upgradeLevel.getPotionEffectsUpgradeValue().get(potionEffectType);

        if (effectLevel != null) {
            if (effectLevel.get() < 0) {
                this.effectLevels.remove(potionEffectType);
            } else {
                this.effectLevels.put(potionEffectType, effectLevel);
            }
        }
    }

    private void syncGeneratorAmount(SUpgradeLevel upgradeLevel, Key key, Dimension dimension) {
        Map<Key, IntValue> upgradeDimensionGeneratorAmounts = upgradeLevel.getGeneratorUpgradeValue().get(dimension);

        if (upgradeDimensionGeneratorAmounts == null || upgradeDimensionGeneratorAmounts.isEmpty()) {
            return;
        }

        this.generatorAmounts.write(generatorAmounts -> {
            KeyMap<IntValue> dimensionGeneratorAmounts = generatorAmounts.get(dimension);

            if (dimensionGeneratorAmounts != null) {
                IntValue currentValue = dimensionGeneratorAmounts.getRaw(key, null);

                if (currentValue != null && currentValue.isSynced()) {
                    dimensionGeneratorAmounts.remove(key);
                }
            }

            IntValue generatorAmount = upgradeDimensionGeneratorAmounts.get(key);

            if (generatorAmount != null) {
                if (generatorAmount.get() < 0) {
                    if (dimensionGeneratorAmounts != null) {
                        dimensionGeneratorAmounts.remove(key);
                    }
                } else {
                    if (dimensionGeneratorAmounts == null) {
                        dimensionGeneratorAmounts = KeyMaps.createConcurrentHashMap(KeyIndicator.MATERIAL);
                        generatorAmounts.put(dimension, dimensionGeneratorAmounts);
                    }

                    dimensionGeneratorAmounts.put(key, generatorAmount);
                }
            }
        });
    }

    private void zeroGeneratorAmount(Key key, Dimension dimension) {
        if (getExactGeneratorAmount(key, dimension) <= 0) {
            return;
        }

        removeGeneratorAmount(key, dimension);

        // Removing a custom amount brings back the synced amount of the key, if it has one.
        // That amount is only known after the removal, so the key is then saved again with a custom amount of 0.
        if (getExactGeneratorAmount(key, dimension) > 0) {
            setGeneratorAmount(key, 0, dimension);
        }
    }

    private void finishCalcIsland(SuperiorPlayer asker, Runnable callback, BigDecimal islandLevel, BigDecimal islandWorth) {
        PluginEventsFactory.callIslandWorthCalculatedEvent(this, asker, islandLevel, islandWorth);

        if (asker != null)
            Message.ISLAND_WORTH_RESULT.send(asker, islandWorth, islandLevel);

        if (callback != null)
            callback.run();
    }

    private void forEachIslandMember(UUID[] ignoredMembersArray, boolean onlyOnline, Consumer<SuperiorPlayer> islandMemberConsumer) {
        Set<UUID> ignoredMembersSet;
        if (ignoredMembersArray.length == 0) {
            ignoredMembersSet = Collections.emptySet();
        } else {
            ignoredMembersSet = new HashSet<>();
            Collections.addAll(ignoredMembersSet, ignoredMembersArray);
        }

        forEachIslandMember(ignoredMembersSet, onlyOnline, islandMemberConsumer);
    }

    private void forEachIslandMember(Set<UUID> ignoredMembers, boolean onlyOnline, Consumer<SuperiorPlayer> islandMemberConsumer) {
        for (SuperiorPlayer islandMember : getIslandMembers(true)) {
            if (!ignoredMembers.contains(islandMember.getUniqueId()) && (!onlyOnline || islandMember.isOnline())) {
                islandMemberConsumer.accept(islandMember);
            }
        }
    }

    private void notifyCropGrowthChange(double newCropGrowth) {
        if (!BuiltinModules.UPGRADES.isUpgradeTypeEnabled(UpgradeTypeCropGrowth.class))
            return;

        // If the world is not loaded, we can skip this


        final int flags = IslandChunkFlags.ONLY_PROTECTED | IslandChunkFlags.NO_EMPTY_CHUNKS;

        double newCropGrowthMultiplier = newCropGrowth - 1;

        IslandWorlds.accessIslandWorldsAsync(this, false, result -> {
            result.ifLeft(world -> {
                WorldInfo worldInfo = WorldInfo.of(world);
                List<ChunkPosition> chunkPositions = IslandUtils.getChunkCoords(this, worldInfo, flags);
                if (!chunkPositions.isEmpty())
                    plugin.getNMSChunks().updateCropsTicker(chunkPositions, newCropGrowthMultiplier);
            });
        });
    }

    private Location worldPositionToLocation(Dimension dimension, WorldPosition worldPosition) {
        return IslandWorlds.setWorldToLocation(this, dimension, worldPosition);
    }

    private <R> R accessBlocksTracker(boolean rawBlocks, Function<IslandBlocksTrackerAlgorithm, R> function) {
        if (!rawBlocks)
            return function.apply(this.blocksTracker);

        try {
            this.blocksTracker.setLoadingDataMode(true);
            return function.apply(this.blocksTracker);
        } finally {
            this.blocksTracker.setLoadingDataMode(false);
        }
    }

    // Same as accessBlocksTracker, for a single block change. It is called for every block placed or broken,
    // so it avoids allocating a capturing lambda.
    private boolean trackOrUntrackBlock(boolean rawBlocks, boolean track, Key key, BigInteger amount) {
        if (rawBlocks)
            this.blocksTracker.setLoadingDataMode(true);

        try {
            return track ? this.blocksTracker.trackBlock(key, amount) : this.blocksTracker.untrackBlock(key, amount);
        } finally {
            if (rawBlocks)
                this.blocksTracker.setLoadingDataMode(false);
        }
    }

    private BukkitTask registerTask(@Nullable BukkitTask bukkitTask) {
        if (bukkitTask != null) {
            this.activeTasks.write(bukkitTask, Set::add);
        }
        return bukkitTask;
    }

    public static void registerListeners(PluginEventsDispatcher dispatcher) {
        dispatcher.registerCallback(PluginEventType.SETTINGS_UPDATE_EVENT, SIsland::onSettingsUpdate);
    }

    private static void onSettingsUpdate() {
        DEFAULT_FLAGS_CACHE = new UnparsedEnumerateSet<IslandFlag>(IslandFlag.values()) {
            @Override
            protected IslandFlag parseName(String name) {
                return IslandFlag.getByNameOrNull(name);
            }

            @Override
            protected String getName(IslandFlag islandFlag) {
                return islandFlag.getName();
            }
        };
        plugin.getSettings().getDefaultSettings().forEach(DEFAULT_FLAGS_CACHE::addName);
    }

    private static WorldPosition adjustPositionToCenterOfBlock(@Nullable WorldPosition worldPosition) {
        if (worldPosition == null)
            return null;

        boolean changed = false;

        BlockPosition blockPosition = worldPosition.toBlockPosition();

        double x = worldPosition.getX();
        double z = worldPosition.getZ();

        if (worldPosition.getX() - 0.5 != blockPosition.getX()) {
            x = blockPosition.getX() + 0.5;
            changed = true;
        }

        if (worldPosition.getZ() - 0.5 != blockPosition.getZ()) {
            z = blockPosition.getZ() + 0.5;
            changed = true;
        }

        return !changed ? worldPosition :
                SWorldPosition.of(x, worldPosition.getY(), z, worldPosition.getYaw(), worldPosition.getPitch());
    }

    private static class IslandBiome {

        private Biome biome;
        private CompletableFuture<Biome> task;

        public Biome getBiome() {
            return this.biome;
        }

        public void setBiome(Biome biome) {
            this.biome = biome;
        }

        public CompletableFuture<Biome> getTask() {
            return this.task;
        }

        public void setTask(CompletableFuture<Biome> task) {
            this.task = task;
        }

        public void clearTask() {
            this.task = null;
        }

    }

    public static class UniqueVisitor {

        private final Pair<SuperiorPlayer, Long> pair;

        private SuperiorPlayer superiorPlayer;
        private long lastVisitTime;

        public UniqueVisitor(SuperiorPlayer superiorPlayer, long lastVisitTime) {
            this.superiorPlayer = superiorPlayer;
            this.lastVisitTime = lastVisitTime;
            this.pair = new Pair<>(superiorPlayer, lastVisitTime);
        }

        public SuperiorPlayer getSuperiorPlayer() {
            return superiorPlayer;
        }

        public void setSuperiorPlayer(SuperiorPlayer superiorPlayer) {
            this.superiorPlayer = superiorPlayer;
            this.pair.setKey(superiorPlayer);
        }

        public long getLastVisitTime() {
            return this.lastVisitTime;
        }

        public void setLastVisitTime(long lastVisitTime) {
            this.lastVisitTime = lastVisitTime;
            this.pair.setValue(lastVisitTime);
        }

        public Pair<SuperiorPlayer, Long> toPair() {
            return this.pair;
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.superiorPlayer, this.lastVisitTime);
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj == null || getClass() != obj.getClass()) {
                return false;
            }
            UniqueVisitor that = (UniqueVisitor) obj;
            return this.lastVisitTime == that.lastVisitTime && this.superiorPlayer.equals(that.superiorPlayer);
        }

    }

}
