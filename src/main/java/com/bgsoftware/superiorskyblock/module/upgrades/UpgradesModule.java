package com.bgsoftware.superiorskyblock.module.upgrades;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.common.config.CommentedConfiguration;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.commands.SuperiorCommand;
import com.bgsoftware.superiorskyblock.api.config.SettingsManager;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.key.KeyMap;
import com.bgsoftware.superiorskyblock.api.key.KeySet;
import com.bgsoftware.superiorskyblock.api.upgrades.cost.UpgradeCost;
import com.bgsoftware.superiorskyblock.api.upgrades.cost.UpgradeCostLoadException;
import com.bgsoftware.superiorskyblock.api.upgrades.cost.UpgradeCostLoader;
import com.bgsoftware.superiorskyblock.api.world.Dimension;
import com.bgsoftware.superiorskyblock.api.world.GameSound;
import com.bgsoftware.superiorskyblock.core.collections.ArrayMap;
import com.bgsoftware.superiorskyblock.core.collections.CollectionsFactory;
import com.bgsoftware.superiorskyblock.core.collections.EnumerateMap;
import com.bgsoftware.superiorskyblock.core.collections.view.Int2IntMapView;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.key.KeyIndicator;
import com.bgsoftware.superiorskyblock.core.key.Keys;
import com.bgsoftware.superiorskyblock.core.key.category.KeyCategoryId;
import com.bgsoftware.superiorskyblock.core.key.map.KeyMaps;
import com.bgsoftware.superiorskyblock.core.key.set.KeySets;
import com.bgsoftware.superiorskyblock.core.value.Value;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserUtils;
import com.bgsoftware.superiorskyblock.island.upgrade.IslandUpgradeConstants;
import com.bgsoftware.superiorskyblock.island.upgrade.SUpgrade;
import com.bgsoftware.superiorskyblock.island.upgrade.SUpgradeLevel;
import com.bgsoftware.superiorskyblock.island.upgrade.UpgradeRequirement;
import com.bgsoftware.superiorskyblock.island.upgrade.container.IslandUpgrades;
import com.bgsoftware.superiorskyblock.island.upgrade.cost.EmptyUpgradeCost;
import com.bgsoftware.superiorskyblock.module.BuiltinModule;
import com.bgsoftware.superiorskyblock.module.IModuleConfiguration;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminCancelUpgrade;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminOpenUpgrades;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminRankup;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminSetUpgrade;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminSpeedUpgrade;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminSyncUpgrades;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminUpgradesEditor;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdRankup;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdUpgrade;
import com.bgsoftware.superiorskyblock.module.upgrades.type.IUpgradeType;
import com.bgsoftware.superiorskyblock.module.upgrades.type.UpgradeTypeBlockLimits;
import com.bgsoftware.superiorskyblock.module.upgrades.type.UpgradeTypeCropGrowth;
import com.bgsoftware.superiorskyblock.module.upgrades.type.UpgradeTypeEntityLimits;
import com.bgsoftware.superiorskyblock.module.upgrades.type.UpgradeTypeIslandEffects;
import com.bgsoftware.superiorskyblock.module.upgrades.type.UpgradeTypeMobDrops;
import com.bgsoftware.superiorskyblock.module.upgrades.type.UpgradeTypeSpawnerRates;
import com.bgsoftware.superiorskyblock.module.upgrades.works.LevelRequirements;
import com.bgsoftware.superiorskyblock.module.upgrades.works.UpgradeWorks;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.Listener;
import org.bukkit.potion.PotionEffectType;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

public class UpgradesModule extends BuiltinModule<UpgradesModule.Configuration> {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    private static final String[] IGNORED_SECTIONS = new String[]{"upgrades"};
    private static final int MAX_UPGRADES_NAME_LENGTH = 255;
    private static final String CONFIG_FILE = "modules/upgrades/config.yml";

    private final Map<Class<?>, IUpgradeType> classToUpgrade = new IdentityHashMap<>();
    private final UpgradeWorks works = new UpgradeWorks();

    public UpgradesModule() {
        super("upgrades");
    }

    @Override
    protected boolean onConfigCreate(SuperiorSkyblockPlugin plugin, CommentedConfiguration config, boolean firstTime) {
        boolean updatedConfig = false;

        File oldUpgradesFile = new File(plugin.getDataFolder(), "upgrades.yml");

        if (oldUpgradesFile.exists()) {
            CommentedConfiguration oldConfig = CommentedConfiguration.loadConfiguration(oldUpgradesFile);

            if (oldConfig.isConfigurationSection("upgrades")) {
                config.set("upgrades", oldConfig.getConfigurationSection("upgrades"));
            }

            oldUpgradesFile.delete();
        }

        if (!config.isBoolean("enabled")) {
            boolean status = false;

            if (config.getBoolean("crop-growth.enabled", true)) {
                status = true;
            } else if (config.getBoolean("mob-drops.enabled", true)) {
                status = true;
            } else if (config.getBoolean("spawner-rates", true)) {
                status = true;
            } else if (config.getBoolean("block-limits", true)) {
                status = true;
            } else if (config.getBoolean("entity-limits", true)) {
                status = true;
            } else if (config.getBoolean("island-effects", true)) {
                status = true;
            }

            config.set("enabled", status);
            updatedConfig = true;
        }

        return updatedConfig;
    }

    @Override
    public void onEnable(SuperiorSkyblockPlugin plugin) {
        // Do nothing.
    }

    @Override
    public void onDisable(SuperiorSkyblockPlugin plugin) {
        this.works.stop();
    }

    @Override
    public void loadData(SuperiorSkyblockPlugin plugin) {
        // The islands are loaded at this point.
        if (isEnabled()) {
            this.works.start();
        } else {
            this.works.stop();
        }
    }

    public UpgradeWorks getWorks() {
        return this.works;
    }

    /**
     * Follow a change of a level in the config that was already saved.
     *
     * @return Whether the level is valid. If not, nothing changes.
     */
    public boolean updateLevel(String upgradeName, int level, ConfigurationSection levelSection) {
        SUpgrade upgrade = (SUpgrade) plugin.getUpgrades().getUpgrade(upgradeName);
        SUpgradeLevel upgradeLevel = upgrade == null ? null : (SUpgradeLevel) upgrade.getUpgradeLevel(level);
        LevelRequirements requirements = LevelRequirements.fromConfig(CONFIG_FILE, levelSection);
        List<UpgradeCost> upgradeCosts = upgradeLevel == null ? Collections.emptyList() : loadUpgradeCosts(upgrade, level, levelSection);

        if (requirements == null || upgradeCosts.isEmpty())
            return false;

        upgradeLevel.setWorks(upgradeCosts, requirements, levelSection);
        return true;
    }

    @Override
    public Listener[] getModuleListeners(SuperiorSkyblockPlugin plugin) {
        List<Listener> listenersList = new ArrayList<>();

        for (IUpgradeType upgradeType : this.configuration.enabledUpgrades) {
            listenersList.addAll(upgradeType.getListeners());
        }

        return listenersList.toArray(new Listener[0]);
    }

    @Override
    public SuperiorCommand[] getSuperiorCommands(SuperiorSkyblockPlugin plugin) {
        return new SuperiorCommand[]{new CmdRankup(), new CmdUpgrade()};
    }

    @Override
    public SuperiorCommand[] getSuperiorAdminCommands(SuperiorSkyblockPlugin plugin) {
        List<SuperiorCommand> adminCommands = this.configuration.enabledUpgrades.stream()
                .map(IUpgradeType::getCommands)
                .flatMap(List::stream)
                .collect(Collectors.toList());

        adminCommands.add(new CmdAdminCancelUpgrade());
        adminCommands.add(new CmdAdminOpenUpgrades());
        adminCommands.add(new CmdAdminRankup());
        adminCommands.add(new CmdAdminSetUpgrade());
        adminCommands.add(new CmdAdminSpeedUpgrade());
        adminCommands.add(new CmdAdminSyncUpgrades());
        adminCommands.add(new CmdAdminUpgradesEditor());

        return adminCommands.toArray(new SuperiorCommand[0]);
    }

    @Override
    protected String[] getIgnoredSections() {
        return IGNORED_SECTIONS;
    }

    @Override
    protected Configuration createConfigFile(CommentedConfiguration config) {
        this.classToUpgrade.clear();
        Configuration configuration = new Configuration(config);
        for (IUpgradeType enabledUpgrade : configuration.enabledUpgrades) {
            this.classToUpgrade.put(enabledUpgrade.getClass(), enabledUpgrade);
        }
        return configuration;
    }

    @Nullable
    public <T extends IUpgradeType> T getEnabledUpgradeType(Class<T> clazz) {
        IUpgradeType enabledUpgrade = this.classToUpgrade.get(clazz);
        return enabledUpgrade == null ? null : (T) enabledUpgrade;
    }

    public boolean isUpgradeTypeEnabled(Class<? extends IUpgradeType> clazz) {
        return getEnabledUpgradeType(clazz) != null;
    }

    public class Configuration implements IModuleConfiguration {

        private final boolean enabled;
        private final List<IUpgradeType> enabledUpgrades = new LinkedList<>();
        private final int cropGrowthInterval;
        private final KeySet cropGrowthWhitelistedCrops;
        private final List<String> cropGrowthWhitelistedCropsNames;
        private final boolean mobDropsOnlyPlayerKills;
        private final KeySet mobDropsWhitelistedItems;
        private final KeySet mobDropsBlacklistedItems;
        private final KeySet mobDropsWhitelistedEntities;
        private final KeySet mobDropsBlacklistedEntities;
        private final boolean playerCommands;
        private final int maxWorks;
        private final boolean confirmClick;
        private final boolean bankOpenDuringWorks;
        private final boolean refundOnDisband;
        private final boolean cancelWhenPayerLeaves;
        @Nullable
        private final GameSound completionSound;

        Configuration(CommentedConfiguration config) {
            this.enabled = config.getBoolean("enabled", true);

            this.cropGrowthInterval = config.getInt("crop-growth.interval", 5);
            // The names are kept as they were written, for SettingsManager#getCropsToGrow.
            this.cropGrowthWhitelistedCropsNames = Collections.unmodifiableList(
                    new ArrayList<>(config.getStringList("crop-growth.whitelisted-crops")));
            this.cropGrowthWhitelistedCrops = KeySets.unmodifiableKeySet(
                    KeySets.createHashSet(KeyIndicator.MATERIAL, this.cropGrowthWhitelistedCropsNames));

            this.mobDropsOnlyPlayerKills = config.getBoolean("mob-drops.only-player-kills", false);
            this.mobDropsWhitelistedItems = KeySets.unmodifiableKeySet(
                    KeySets.createHashSet(KeyIndicator.MATERIAL, config.getStringList("mob-drops.whitelisted-items")));
            this.mobDropsBlacklistedItems = KeySets.unmodifiableKeySet(
                    KeySets.createHashSet(KeyIndicator.MATERIAL, config.getStringList("mob-drops.blacklisted-items")));
            this.mobDropsWhitelistedEntities = KeySets.unmodifiableKeySet(
                    KeySets.createHashSet(KeyIndicator.ENTITY_TYPE, config.getStringList("mob-drops.whitelisted-entities")));
            this.mobDropsBlacklistedEntities = KeySets.unmodifiableKeySet(
                    KeySets.createHashSet(KeyIndicator.ENTITY_TYPE, config.getStringList("mob-drops.blacklisted-entities")));

            this.playerCommands = config.getBoolean("works.player-commands", false);
            this.maxWorks = Math.max(0, config.getInt("works.max-works", 1));
            this.confirmClick = config.getBoolean("works.confirm-click", true);
            this.bankOpenDuringWorks = config.getBoolean("works.bank-open", true);
            this.refundOnDisband = config.getBoolean("works.refund-on-disband", false);
            this.cancelWhenPayerLeaves = config.getBoolean("works.cancel-when-payer-leaves", false);
            this.completionSound = MenuParserUtils.getSound(config.getConfigurationSection("works.completion-sound"));

            loadUpgrades(config);
        }

        @Override
        public boolean isEnabled() {
            return this.enabled;
        }

        public int getCropGrowthInterval() {
            return this.cropGrowthInterval;
        }

        public KeySet getCropGrowthWhitelistedCrops() {
            return this.cropGrowthWhitelistedCrops;
        }

        public List<String> getCropGrowthWhitelistedCropsNames() {
            return this.cropGrowthWhitelistedCropsNames;
        }

        public boolean isMobDropsOnlyPlayerKills() {
            return this.mobDropsOnlyPlayerKills;
        }

        public KeySet getMobDropsWhitelistedItems() {
            return this.mobDropsWhitelistedItems;
        }

        public KeySet getMobDropsBlacklistedItems() {
            return this.mobDropsBlacklistedItems;
        }

        public KeySet getMobDropsWhitelistedEntities() {
            return this.mobDropsWhitelistedEntities;
        }

        public KeySet getMobDropsBlacklistedEntities() {
            return this.mobDropsBlacklistedEntities;
        }

        /**
         * Whether players can open the upgrades with commands, and not only with an admin command such as the one of an NPC.
         */
        public boolean isPlayerCommands() {
            return this.playerCommands;
        }

        public int getMaxWorks() {
            return this.maxWorks;
        }

        public boolean isConfirmClick() {
            return this.confirmClick;
        }

        public boolean isBankOpenDuringWorks() {
            return this.bankOpenDuringWorks;
        }

        public boolean isRefundOnDisband() {
            return this.refundOnDisband;
        }

        public boolean isCancelWhenPayerLeaves() {
            return this.cancelWhenPayerLeaves;
        }

        @Nullable
        public GameSound getCompletionSound() {
            return this.completionSound;
        }

        private void loadUpgrades(CommentedConfiguration config) {
            plugin.getUpgrades().clearUpgrades();

            if (!enabled) return;

            if (config.getBoolean("crop-growth.enabled", true))
                enabledUpgrades.add(new UpgradeTypeCropGrowth(plugin));
            if (config.getBoolean("mob-drops.enabled", true))
                enabledUpgrades.add(new UpgradeTypeMobDrops(plugin));
            if (config.getBoolean("spawner-rates", true))
                enabledUpgrades.add(new UpgradeTypeSpawnerRates(plugin));
            if (config.getBoolean("block-limits", true))
                enabledUpgrades.add(new UpgradeTypeBlockLimits(plugin));
            if (config.getBoolean("entity-limits", true))
                enabledUpgrades.add(new UpgradeTypeEntityLimits(plugin));
            if (config.getBoolean("island-effects", true))
                enabledUpgrades.add(new UpgradeTypeIslandEffects(plugin));

            ConfigurationSection upgrades = config.getConfigurationSection("upgrades");
            if (upgrades != null) {
                for (String upgradeName : upgrades.getKeys(false)) {
                    if (upgradeName.length() > MAX_UPGRADES_NAME_LENGTH)
                        upgradeName = upgradeName.substring(0, MAX_UPGRADES_NAME_LENGTH);

                    SUpgrade upgrade = new SUpgrade(upgradeName);
                    for (String _level : upgrades.getConfigurationSection(upgradeName).getKeys(false)) {
                        loadUpgradeLevelFromSection(upgrade, _level, upgrades.getConfigurationSection(upgradeName + "." + _level));
                    }

                    plugin.getUpgrades().addUpgrade(upgrade);
                }
            }

            IslandUpgrades.onUpgradesUpdate();
        }

    }

    private void loadUpgradeLevelFromSection(SUpgrade upgrade, String sectionName, ConfigurationSection levelSection) {
        int level = Integer.parseInt(sectionName);

        List<UpgradeCost> upgradeCosts = loadUpgradeCosts(upgrade, level, levelSection);
        if (upgradeCosts.isEmpty()) {
            this.logger().w("Upgrade by name " + upgrade.getName() + " (level " + level + ") has no price. Skipping...");
            return;
        }

        LevelRequirements worksRequirements = LevelRequirements.fromConfig(CONFIG_FILE, levelSection);
        if (worksRequirements == null) {
            this.logger().w("Upgrade by name " + upgrade.getName() + " (level " + level + ") is invalid. Skipping...");
            return;
        }

        List<String> commands = levelSection.getStringList("commands");
        String permission = levelSection.getString("permission", "");

        Set<UpgradeRequirement> requirements = new HashSet<>();
        for (String line : levelSection.getStringList("required-checks")) {
            String[] sections = line.split(";");
            requirements.add(new UpgradeRequirement(sections[0], Formatters.COLOR_FORMATTER.format(sections[1])));
        }

        Value<OptionalDouble> cropGrowth = Value.syncedFixed(readDouble(levelSection, "crop-growth"));
        Value<OptionalDouble> spawnerRates = Value.syncedFixed(readDouble(levelSection, "spawner-rates"));
        Value<OptionalDouble> mobDrops = Value.syncedFixed(readDouble(levelSection, "mob-drops"));
        Value<OptionalInt> teamLimit = Value.syncedFixed(readInt(levelSection, "team-limit"));
        Value<OptionalInt> warpsLimit = Value.syncedFixed(readInt(levelSection, "warps-limit"));
        Value<OptionalInt> coopLimit = Value.syncedFixed(readInt(levelSection, "coop-limit"));
        Value<OptionalInt> borderSize = Value.syncedFixed(readInt(levelSection, "border-size"));

        if (borderSize.get().orElse(IslandUpgradeConstants.NO_LIMIT_VALUE) > plugin.getSettings().getMaxIslandSize()) {
            this.logger().w("Upgrade by name " + upgrade.getName() + " (level " + level + ") has illegal border-size, skipping...");
            return;
        }

        Value<Optional<BigDecimal>> bankLimit = Value.syncedFixed(readString(levelSection, "bank-limit").map(BigDecimal::new));
        KeyMap<Integer> blockLimits = KeyMaps.createArrayMap(KeyIndicator.MATERIAL);
        if (levelSection.isConfigurationSection("block-limits")) {
            for (String block : levelSection.getConfigurationSection("block-limits").getKeys(false)) {
                Key blockKey = Keys.ofMaterialAndData(block);
                blockLimits.put(blockKey, levelSection.getInt("block-limits." + block));
                plugin.getBlockValues().addCustomBlockKey(blockKey);
            }
        }
        EnumerateMap<KeyCategoryId, Integer> blockCategoryLimits = readCategoryLimits(upgrade, level, levelSection,
                "block-category-limits", plugin.getSettings().getBlockCategoriesMapping());
        EnumerateMap<KeyCategoryId, Integer> entityCategoryLimits = readCategoryLimits(upgrade, level, levelSection,
                "entity-category-limits", plugin.getSettings().getEntityCategoriesMapping());
        KeyMap<Integer> entityLimits = KeyMaps.createArrayMap(KeyIndicator.ENTITY_TYPE);
        if (levelSection.isConfigurationSection("entity-limits")) {
            for (String entity : levelSection.getConfigurationSection("entity-limits").getKeys(false))
                entityLimits.put(Keys.ofEntityType(entity), levelSection.getInt("entity-limits." + entity));
        }
        EnumerateMap<Dimension, Map<Key, Integer>> generatorRates = new EnumerateMap<>(Dimension.values());
        if (levelSection.isConfigurationSection("generator-rates")) {
            for (String blockOrEnv : levelSection.getConfigurationSection("generator-rates").getKeys(false)) {
                try {
                    Dimension dimension = Dimension.getByName(blockOrEnv.toUpperCase(Locale.ENGLISH));
                    for (String block : levelSection.getConfigurationSection("generator-rates." + blockOrEnv).getKeys(false)) {
                        generatorRates.computeIfAbsent(dimension, e -> KeyMaps.createArrayMap(KeyIndicator.MATERIAL)).put(
                                Keys.ofMaterialAndData(block), levelSection.getInt("generator-rates." + blockOrEnv + "." + block));
                    }
                } catch (Exception ex) {
                    generatorRates.computeIfAbsent(plugin.getSettings().getWorlds().getDefaultWorldDimension(), e -> KeyMaps.createArrayMap(KeyIndicator.MATERIAL))
                            .put(Keys.ofMaterialAndData(blockOrEnv), levelSection.getInt("generator-rates." + blockOrEnv));
                }
            }
        }
        Map<PotionEffectType, Integer> islandEffects = new ArrayMap<>();
        if (levelSection.isConfigurationSection("island-effects")) {
            for (String effect : levelSection.getConfigurationSection("island-effects").getKeys(false)) {
                PotionEffectType potionEffectType = PotionEffectType.getByName(effect);
                if (potionEffectType != null)
                    islandEffects.put(potionEffectType, levelSection.getInt("island-effects." + effect) - 1);
            }
        }
        Int2IntMapView rolesLimits = CollectionsFactory.createInt2IntArrayMap();
        if (levelSection.isConfigurationSection("role-limits")) {
            for (String roleId : levelSection.getConfigurationSection("role-limits").getKeys(false)) {
                try {
                    rolesLimits.put(Integer.parseInt(roleId), levelSection.getInt("role-limits." + roleId));
                } catch (NumberFormatException ignored) {
                }
            }
        }

        SUpgradeLevel upgradeLevel = new SUpgradeLevel(level, upgradeCosts, commands, permission, requirements,
                cropGrowth, spawnerRates, mobDrops, teamLimit, warpsLimit, coopLimit, borderSize,
                Value.syncedFixed(blockLimits), Value.syncedFixed(blockCategoryLimits),
                Value.syncedFixed(entityLimits), Value.syncedFixed(entityCategoryLimits),
                Value.syncedFixed(generatorRates), Value.syncedFixed(islandEffects), bankLimit,
                Value.syncedFixed(rolesLimits));

        upgradeLevel.setWorks(upgradeCosts, worksRequirements, levelSection);
        upgrade.addUpgradeLevel(level, upgradeLevel);
    }

    private List<UpgradeCost> loadUpgradeCosts(SUpgrade upgrade, int level, ConfigurationSection levelSection) {
        if (levelSection.isConfigurationSection("prices")) {
            List<UpgradeCost> upgradeCosts = new LinkedList<>();

            for (String name : levelSection.getConfigurationSection("prices").getKeys(false)) {
                ConfigurationSection priceSection = levelSection.getConfigurationSection("prices." + name);

                UpgradeCost upgradeCost = loadUpgradeCost(upgrade, level, priceSection);

                if (!(upgradeCost instanceof EmptyUpgradeCost)) {
                    upgradeCosts.add(upgradeCost);
                }
            }

            return upgradeCosts;
        } else {
            UpgradeCost upgradeCost = loadUpgradeCost(upgrade, level, levelSection);

            return upgradeCost instanceof EmptyUpgradeCost ? Collections.emptyList()
                    : Collections.singletonList(upgradeCost);
        }
    }

    private UpgradeCost loadUpgradeCost(SUpgrade upgrade, int level, ConfigurationSection priceSection) {
        String priceType = priceSection.getString("price-type", "money");
        UpgradeCostLoader costLoader = plugin.getUpgrades().getUpgradeCostLoader(priceType);

        if (costLoader == null) {
            this.logger().w("Upgrade by name " + upgrade.getName() + " (level " + level + ") has invalid price-type. Skipping...");
            return EmptyUpgradeCost.getInstance();
        }

        UpgradeCost upgradeCost;

        try {
            upgradeCost = costLoader.loadCost(priceSection);
        } catch (UpgradeCostLoadException error) {
            this.logger().e("Upgrade by name " + upgrade.getName() + " (level " + level + ") failed to initialize:", error);
            return EmptyUpgradeCost.getInstance();
        }

        return upgradeCost;
    }

    private static OptionalDouble readDouble(ConfigurationSection section, String key) {
        if (section.contains(key))
            return OptionalDouble.of(section.getDouble(key));

        return OptionalDouble.empty();
    }

    private static OptionalInt readInt(ConfigurationSection section, String key) {
        if (section.contains(key))
            return OptionalInt.of(section.getInt(key));

        return OptionalInt.empty();
    }

    private EnumerateMap<KeyCategoryId, Integer> readCategoryLimits(SUpgrade upgrade, int level, ConfigurationSection levelSection,
                                                                    String sectionName, SettingsManager.CategoriesMapper categoriesMapper) {
        EnumerateMap<KeyCategoryId, Integer> limits = new EnumerateMap<>(KeyCategoryId.values());
        ConfigurationSection section = levelSection.getConfigurationSection(sectionName);
        if (section != null) {
            for (String categoryName : section.getKeys(false)) {
                KeyCategory category = categoriesMapper.getCategoryByName(categoryName);
                KeyCategoryId id = category == null ? null : KeyCategoryId.of(category);
                if (id == null) {
                    this.logger().w("Upgrade by name " + upgrade.getName() + " (level " + level + ") has invalid category " +
                            categoryName + " in " + sectionName + ", skipping...");
                    continue;
                }
                limits.put(id, section.getInt(categoryName));
            }
        }
        return limits;
    }

    private static Optional<String> readString(ConfigurationSection section, String key) {
        if (section.contains(key))
            return Optional.of(section.getString(key));

        return Optional.empty();
    }

}
