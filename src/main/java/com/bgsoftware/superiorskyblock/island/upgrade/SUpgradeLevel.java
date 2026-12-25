package com.bgsoftware.superiorskyblock.island.upgrade;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.config.SettingsManager;
import com.bgsoftware.superiorskyblock.api.island.PlayerRole;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.key.KeyMap;
import com.bgsoftware.superiorskyblock.api.service.placeholders.PlaceholdersService;
import com.bgsoftware.superiorskyblock.api.upgrades.UpgradeLevel;
import com.bgsoftware.superiorskyblock.api.upgrades.cost.UpgradeCost;
import com.bgsoftware.superiorskyblock.api.world.Dimension;
import com.bgsoftware.superiorskyblock.api.world.GameSound;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.LazyReference;
import com.bgsoftware.superiorskyblock.core.collections.EnumerateMap;
import com.bgsoftware.superiorskyblock.core.collections.view.Int2IntMapView;
import com.bgsoftware.superiorskyblock.core.key.Keys;
import com.bgsoftware.superiorskyblock.core.key.category.KeyCategoryId;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.menu.TemplateItem;
import com.bgsoftware.superiorskyblock.core.value.DoubleValue;
import com.bgsoftware.superiorskyblock.core.value.IntValue;
import com.bgsoftware.superiorskyblock.core.value.Value;
import com.bgsoftware.superiorskyblock.island.role.SPlayerRole;
import com.google.common.base.Preconditions;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.EntityType;
import org.bukkit.potion.PotionEffectType;

import javax.script.ScriptException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

public class SUpgradeLevel implements UpgradeLevel {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();
    private static final LazyReference<PlaceholdersService> placeholdersService = new LazyReference<PlaceholdersService>() {
        @Override
        protected PlaceholdersService create() {
            return plugin.getServices().getService(PlaceholdersService.class);
        }
    };

    private final int level;
    private final List<UpgradeCost> costs;
    private final List<String> commands;
    private final String permission;
    private final Set<UpgradeRequirement> requirements;
    private final Value<OptionalDouble> cropGrowth;
    private final Value<OptionalDouble> spawnerRates;
    private final Value<OptionalDouble> experienceDrops;
    private final Value<OptionalDouble> mobDrops;
    private final Value<OptionalInt> teamLimit;
    private final Value<OptionalInt> warpsLimit;
    private final Value<OptionalInt> coopLimit;
    private final Value<OptionalInt> borderSize;
    private final Value<KeyMap<Integer>> blockLimits;
    private final Value<EnumerateMap<KeyCategoryId, Integer>> blockCategoryLimits;
    private final Value<EnumerateMap<KeyCategoryId, Integer>> entityCategoryLimits;
    private final Value<KeyMap<Integer>> entityLimits;
    private final Value<EnumerateMap<Dimension, Map<Key, Integer>>> generatorRates;
    private final Value<Map<PotionEffectType, Integer>> islandEffects;
    private final Value<Optional<BigDecimal>> bankLimit;
    private final Value<Int2IntMapView> roleLimits;

    @Nullable
    private volatile CategoryLimitsCache blockCategoryLimitsCache;
    @Nullable
    private volatile CategoryLimitsCache entityCategoryLimitsCache;

    @Nullable
    private ItemData itemData;

    public SUpgradeLevel(int level, List<UpgradeCost> costs, List<String> commands, String permission, Set<UpgradeRequirement> requirements,
                         Value<OptionalDouble> cropGrowth, Value<OptionalDouble> spawnerRates, Value<OptionalDouble> mobDrops,
                         Value<OptionalDouble> experienceDrops, Value<OptionalInt> teamLimit, Value<OptionalInt> warpsLimit,
                         Value<OptionalInt> coopLimit, Value<OptionalInt> borderSize, Value<KeyMap<Integer>> blockLimits,
                         Value<EnumerateMap<KeyCategoryId, Integer>> blockCategoryLimits, Value<KeyMap<Integer>> entityLimits,
                         Value<EnumerateMap<KeyCategoryId, Integer>> entityCategoryLimits,
                         Value<EnumerateMap<Dimension, Map<Key, Integer>>> generatorRates,
                         Value<Map<PotionEffectType, Integer>> islandEffects, Value<Optional<BigDecimal>> bankLimit,
                         Value<Int2IntMapView> roleLimits) {
        this.level = level;
        this.costs = Collections.unmodifiableList(costs);
        this.commands = commands;
        this.permission = permission;
        this.requirements = requirements;
        this.cropGrowth = cropGrowth;
        this.spawnerRates = spawnerRates;
        this.mobDrops = mobDrops;
        this.experienceDrops = experienceDrops;
        this.teamLimit = teamLimit;
        this.warpsLimit = warpsLimit;
        this.coopLimit = coopLimit;
        this.borderSize = borderSize;
        this.blockLimits = blockLimits;
        this.blockCategoryLimits = blockCategoryLimits;
        this.entityCategoryLimits = entityCategoryLimits;
        this.entityLimits = entityLimits;
        this.generatorRates = generatorRates;
        this.islandEffects = islandEffects;
        this.bankLimit = bankLimit;
        this.roleLimits = roleLimits;
    }

    @Override
    public int getLevel() {
        return level;
    }

    @Override
    @Deprecated
    public UpgradeCost getCost() {
        return costs == null || costs.isEmpty() ? null : costs.get(0);
    }

    @Override
    public List<UpgradeCost> getCosts() {
        return costs;
    }

    @Override
    public List<String> getCommands() {
        return Collections.unmodifiableList(commands);
    }

    @Override
    public String getPermission() {
        return permission;
    }

    @Override
    public String checkRequirements(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        OfflinePlayer offlinePlayer = superiorPlayer.asOfflinePlayer();

        if (offlinePlayer != null) {
            for (UpgradeRequirement requirement : requirements) {
                String check = placeholdersService.get().parsePlaceholders(offlinePlayer, requirement.getPlaceholder());
                try {
                    if (!Boolean.parseBoolean(plugin.getScriptEngine().eval(check) + ""))
                        return requirement.getErrorMessage();
                } catch (ScriptException error) {
                    Log.entering("ENTER", level, superiorPlayer.getName(), requirement.getPlaceholder());
                    Log.error(error, "An unexpected error occurred while checking for upgrade requirement:");
                }
            }
        }

        return "";
    }

    @Override
    public boolean hasCropGrowth() {
        return cropGrowth.get().isPresent();
    }

    @Override
    public double getCropGrowth() {
        return cropGrowth.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public boolean hasSpawnerRates() {
        return spawnerRates.get().isPresent();
    }

    @Override
    public double getSpawnerRates() {
        return spawnerRates.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public boolean hasMobDrops() {
        return mobDrops.get().isPresent();
    }

    @Override
    public double getMobDrops() {
        return mobDrops.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public boolean hasExperienceDrops() {
        return experienceDrops.get().isPresent();
    }

    @Override
    public double getExperienceDrops() {
        return experienceDrops.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public int getBlockLimit(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        return blockLimits.get().getOrDefault(key, IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public int getExactBlockLimit(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        return blockLimits.get().getRaw(key, IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public Map<Key, Integer> getBlockLimits() {
        return Collections.unmodifiableMap(blockLimits.get());
    }

    @Override
    public int getBlockCategoryLimit(KeyCategory blockCategory) {
        Preconditions.checkNotNull(blockCategory, "blockCategory parameter cannot be null.");
        return getCategoryLimit(this.blockCategoryLimits.get(), blockCategory);
    }

    @Override
    public Map<KeyCategory, Integer> getBlockCategoryLimits() {
        EnumerateMap<KeyCategoryId, Integer> limits = this.blockCategoryLimits.get();
        SettingsManager.CategoriesMapper mapper = plugin.getSettings().getBlockCategoriesMapping();

        CategoryLimitsCache cache = this.blockCategoryLimitsCache;
        if (cache == null || !cache.isValid(limits, mapper))
            this.blockCategoryLimitsCache = cache = new CategoryLimitsCache(limits, mapper);

        return cache.categoryLimits;
    }

    @Override
    public int getEntityCategoryLimit(KeyCategory entityCategory) {
        Preconditions.checkNotNull(entityCategory, "entityCategory parameter cannot be null.");
        return getCategoryLimit(this.entityCategoryLimits.get(), entityCategory);
    }

    @Override
    public Map<KeyCategory, Integer> getEntityCategoryLimits() {
        EnumerateMap<KeyCategoryId, Integer> limits = this.entityCategoryLimits.get();
        SettingsManager.CategoriesMapper mapper = plugin.getSettings().getEntityCategoriesMapping();

        CategoryLimitsCache cache = this.entityCategoryLimitsCache;
        if (cache == null || !cache.isValid(limits, mapper))
            this.entityCategoryLimitsCache = cache = new CategoryLimitsCache(limits, mapper);

        return cache.categoryLimits;
    }

    private static int getCategoryLimit(EnumerateMap<KeyCategoryId, Integer> limits, KeyCategory category) {
        KeyCategoryId id = KeyCategoryId.of(category);
        return id == null ? IslandUpgradeConstants.NO_LIMIT_VALUE :
                limits.getOrDefault(id, IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public int getEntityLimit(EntityType entityType) {
        Preconditions.checkNotNull(entityType, "entityType parameter cannot be null.");
        return getEntityLimit(Keys.of(entityType));
    }

    @Override
    public int getEntityLimit(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        return entityLimits.get().getOrDefault(key, IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public Map<Key, Integer> getEntityLimitsAsKeys() {
        return Collections.unmodifiableMap(entityLimits.get());
    }

    @Override
    public boolean hasTeamLimit() {
        return teamLimit.get().isPresent();
    }

    @Override
    public int getTeamLimit() {
        return teamLimit.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public boolean hasWarpsLimit() {
        return warpsLimit.get().isPresent();
    }

    @Override
    public int getWarpsLimit() {
        return warpsLimit.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public boolean hasCoopLimit() {
        return coopLimit.get().isPresent();
    }

    @Override
    public int getCoopLimit() {
        return coopLimit.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public boolean hasBorderSize() {
        return borderSize.get().isPresent();
    }

    @Override
    public int getBorderSize() {
        return borderSize.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public int getGeneratorAmount(Key key, Dimension dimension) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");
        Map<Key, Integer> generatorRates = this.generatorRates.get().get(dimension);
        return (generatorRates == null ? 0 : generatorRates.getOrDefault(key, 0));
    }

    @Override
    public Map<String, Integer> getGeneratorAmounts(Dimension dimension) {
        Preconditions.checkNotNull(dimension, "dimension parameter cannot be null.");
        Map<Key, Integer> generatorRates = this.generatorRates.get().get(dimension);
        return generatorRates == null ? Collections.emptyMap() : generatorRates.entrySet().stream().collect(Collectors.toMap(
                entry -> entry.getKey().toString(),
                Map.Entry::getValue));
    }

    @Override
    public int getPotionEffect(PotionEffectType potionEffectType) {
        Preconditions.checkNotNull(potionEffectType, "potionEffectType parameter cannot be null.");
        return islandEffects.get().getOrDefault(potionEffectType, 0);
    }

    @Override
    public Map<PotionEffectType, Integer> getPotionEffects() {
        return Collections.unmodifiableMap(islandEffects.get());
    }

    @Override
    public boolean hasBankLimit() {
        return bankLimit.get().isPresent();
    }

    @Override
    public BigDecimal getBankLimit() {
        return bankLimit.get().orElse(IslandUpgradeConstants.NO_BANK_LIMIT_VALUE);
    }

    @Override
    public int getRoleLimit(PlayerRole playerRole) {
        Preconditions.checkNotNull(playerRole, "playerRole parameter cannot be null.");
        return roleLimits.get().getOrDefault(playerRole.getId(), IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    @Override
    public Map<PlayerRole, Integer> getRoleLimits() {
        Int2IntMapView roleLimits = this.roleLimits.get();

        if (roleLimits.isEmpty())
            return Collections.emptyMap();

        Map<PlayerRole, Integer> roleLimitsConverted = new LinkedHashMap<>();

        Iterator<Int2IntMapView.Entry> iterator = roleLimits.entryIterator();
        while (iterator.hasNext()) {
            Int2IntMapView.Entry entry = iterator.next();
            PlayerRole playerRole = SPlayerRole.fromId(entry.getKey());
            if (playerRole != null)
                roleLimitsConverted.put(playerRole, entry.getValue());
        }

        return roleLimitsConverted.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(roleLimitsConverted);
    }

    public DoubleValue getCropGrowthUpgradeValue() {
        return DoubleValue.syncedSupplied(() -> cropGrowth.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE));
    }

    public DoubleValue getSpawnerRatesUpgradeValue() {
        return DoubleValue.syncedSupplied(() -> spawnerRates.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE));
    }

    public DoubleValue getMobDropsUpgradeValue() {
        return DoubleValue.syncedSupplied(() -> mobDrops.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE));
    }

    public DoubleValue getExperienceDropsUpgradeValue() {
        return DoubleValue.syncedSupplied(() -> experienceDrops.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE));
    }

    public Map<Key, IntValue> getBlockLimitsUpgradeValue() {
        return blockLimits.get().entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> IntValue.syncedFixed(entry.getValue()))
        );
    }

    public Map<KeyCategoryId, IntValue> getBlockCategoryLimitsUpgradeValue() {
        return convertCategoryLimitsToUpgradeValues(this.blockCategoryLimits.get());
    }

    public Map<KeyCategoryId, IntValue> getEntityCategoryLimitsUpgradeValue() {
        return convertCategoryLimitsToUpgradeValues(this.entityCategoryLimits.get());
    }

    public int getBlockCategoryLimitUpgradeValue(KeyCategoryId id) {
        return getCategoryLimitUpgradeValue(this.blockCategoryLimits.get(), id);
    }

    public int getEntityCategoryLimitUpgradeValue(KeyCategoryId id) {
        return getCategoryLimitUpgradeValue(this.entityCategoryLimits.get(), id);
    }

    private static int getCategoryLimitUpgradeValue(EnumerateMap<KeyCategoryId, Integer> limits, KeyCategoryId id) {
        Integer limit = limits.get(id);
        // Every negative limit means no limit; clamp them so none is read as SYNCED_VALUE.
        return limit == null ? IslandUpgradeConstants.SYNCED_VALUE : Math.max(limit, IslandUpgradeConstants.NO_LIMIT_VALUE);
    }

    private static Map<KeyCategoryId, IntValue> convertCategoryLimitsToUpgradeValues(EnumerateMap<KeyCategoryId, Integer> limits) {
        return limits.isEmpty() ? Collections.emptyMap() : limits.collect(KeyCategoryId.values(), IntValue::syncedFixed);
    }

    public Map<Key, IntValue> getEntityLimitsUpgradeValue() {
        return entityLimits.get().entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> IntValue.syncedFixed(entry.getValue()))
        );
    }

    public IntValue getTeamLimitUpgradeValue() {
        return IntValue.syncedSupplied(() -> teamLimit.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE));
    }

    public IntValue getWarpsLimitUpgradeValue() {
        return IntValue.syncedSupplied(() -> warpsLimit.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE));
    }

    public IntValue getCoopLimitUpgradeValue() {
        return IntValue.syncedSupplied(() -> coopLimit.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE));
    }

    public IntValue getBorderSizeUpgradeValue() {
        return IntValue.syncedSupplied(() -> borderSize.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE));
    }

    public EnumerateMap<Dimension, Map<Key, IntValue>> getGeneratorUpgradeValue() {
        EnumerateMap<Dimension, Map<Key, Integer>> generatorRates = this.generatorRates.get();

        EnumerateMap<Dimension, Map<Key, IntValue>> generatorRatesConverted = new EnumerateMap<>(Dimension.values());

        for (Dimension dimension : Dimension.values()) {
            Map<Key, Integer> worldGeneratorRates = generatorRates.get(dimension);
            if (worldGeneratorRates != null) {
                Map<Key, IntValue> result = worldGeneratorRates.entrySet().stream().collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> IntValue.syncedFixed(entry.getValue())));
                generatorRatesConverted.put(dimension, result);
            }
        }

        return generatorRatesConverted;
    }

    public Map<PotionEffectType, IntValue> getPotionEffectsUpgradeValue() {
        return islandEffects.get().entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> IntValue.syncedFixed(entry.getValue()))
        );
    }

    public Value<BigDecimal> getBankLimitUpgradeValue() {
        return Value.syncedSupplied(() -> bankLimit.get().orElse(IslandUpgradeConstants.NO_BANK_LIMIT_VALUE));
    }

    public Map<PlayerRole, IntValue> getRoleLimitsUpgradeValue() {
        Int2IntMapView roleLimits = this.roleLimits.get();

        if (roleLimits.isEmpty())
            return Collections.emptyMap();

        Map<PlayerRole, IntValue> roleLimitsConverted = new LinkedHashMap<>();

        Iterator<Int2IntMapView.Entry> iterator = roleLimits.entryIterator();
        while (iterator.hasNext()) {
            Int2IntMapView.Entry entry = iterator.next();
            PlayerRole playerRole = SPlayerRole.fromId(entry.getKey());
            if (playerRole != null)
                roleLimitsConverted.put(playerRole, IntValue.syncedFixed(entry.getValue()));
        }

        return roleLimitsConverted.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(roleLimitsConverted);
    }

    public void setItemData(TemplateItem hasNextLevel, TemplateItem noNextLevel,
                            GameSound hasNextLevelSound, GameSound noNextLevelSound,
                            List<String> hasNextLevelCommands, List<String> noNextLevelCommands) {
        this.itemData = new ItemData(hasNextLevel, noNextLevel, hasNextLevelSound, noNextLevelSound, hasNextLevelCommands, noNextLevelCommands);
    }

    @Nullable
    public ItemData getItemData() {
        return itemData;
    }

    public static class ItemData {

        public TemplateItem hasNextLevel;
        public TemplateItem noNextLevel;
        public GameSound hasNextLevelSound;
        public GameSound noNextLevelSound;
        public List<String> hasNextLevelCommands;
        public List<String> noNextLevelCommands;

        public ItemData(TemplateItem hasNextLevel, TemplateItem noNextLevel,
                        GameSound hasNextLevelSound, GameSound noNextLevelSound,
                        List<String> hasNextLevelCommands, List<String> noNextLevelCommands) {
            this.hasNextLevel = hasNextLevel;
            this.noNextLevel = noNextLevel;
            this.hasNextLevelSound = hasNextLevelSound;
            this.noNextLevelSound = noNextLevelSound;
            this.hasNextLevelCommands = hasNextLevelCommands;
            this.noNextLevelCommands = noNextLevelCommands;
        }

    }

    private static class CategoryLimitsCache {

        private final EnumerateMap<KeyCategoryId, Integer> limits;
        private final SettingsManager.CategoriesMapper mapper;
        private final Map<KeyCategory, Integer> categoryLimits;

        CategoryLimitsCache(EnumerateMap<KeyCategoryId, Integer> limits, SettingsManager.CategoriesMapper mapper) {
            this.limits = limits;
            this.mapper = mapper;
            this.categoryLimits = convertCategoryLimits(limits, mapper);
        }

        boolean isValid(EnumerateMap<KeyCategoryId, Integer> limits, SettingsManager.CategoriesMapper mapper) {
            // The mapper is recreated when the settings are reloaded, and its categories with it.
            return this.limits == limits && this.mapper == mapper;
        }

        private static Map<KeyCategory, Integer> convertCategoryLimits(EnumerateMap<KeyCategoryId, Integer> limits,
                                                                       SettingsManager.CategoriesMapper mapper) {
            if (limits.isEmpty())
                return Collections.emptyMap();

            Map<KeyCategory, Integer> converted = new LinkedHashMap<>();
            for (KeyCategory category : mapper.getCategories()) {
                KeyCategoryId id = KeyCategoryId.of(category);
                Integer limit = id == null ? null : limits.get(id);
                if (limit != null)
                    converted.put(category, limit);
            }

            return converted.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(converted);
        }

    }

}
