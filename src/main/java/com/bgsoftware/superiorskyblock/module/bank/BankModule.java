package com.bgsoftware.superiorskyblock.module.bank;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.common.config.CommentedConfiguration;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.commands.SuperiorCommand;
import com.bgsoftware.superiorskyblock.core.io.Resources;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.island.SIsland;
import com.bgsoftware.superiorskyblock.module.BuiltinModule;
import com.bgsoftware.superiorskyblock.module.IModuleConfiguration;
import com.bgsoftware.superiorskyblock.module.bank.commands.CmdAdminAddBankLimit;
import com.bgsoftware.superiorskyblock.module.bank.commands.CmdAdminBankLogs;
import com.bgsoftware.superiorskyblock.module.bank.commands.CmdAdminDeposit;
import com.bgsoftware.superiorskyblock.module.bank.commands.CmdAdminSetBankLimit;
import com.bgsoftware.superiorskyblock.module.bank.commands.CmdAdminSetBankTier;
import com.bgsoftware.superiorskyblock.module.bank.commands.CmdAdminWithdraw;
import com.bgsoftware.superiorskyblock.module.bank.commands.CmdBalance;
import com.bgsoftware.superiorskyblock.module.bank.commands.CmdBank;
import com.bgsoftware.superiorskyblock.module.bank.commands.CmdDeposit;
import com.bgsoftware.superiorskyblock.module.bank.commands.CmdWithdraw;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.Listener;

import java.io.File;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class BankModule extends BuiltinModule<BankModule.Configuration> {

    private static final String[] IGNORED_SECTIONS = new String[]{"tiers"};

    public BankModule() {
        super("bank");
    }

    @Override
    public void onEnable(SuperiorSkyblockPlugin plugin) {
        // Do nothing.
    }

    @Override
    public void onDisable(SuperiorSkyblockPlugin plugin) {
        // Do nothing.
    }

    @Override
    public void loadData(SuperiorSkyblockPlugin plugin) {
        updateIslandTiers(plugin);
    }

    @Override
    protected void onReload(SuperiorSkyblockPlugin plugin) {
        super.onReload(plugin);

        updateIslandTiers(plugin);

        // The interest interval may have changed.
        plugin.getGrid().getIslands().forEach(island -> {
            if (island instanceof SIsland)
                ((SIsland) island).startBankInterest();
        });
    }

    private void updateIslandTiers(SuperiorSkyblockPlugin plugin) {
        BankTiersTracker.updateIslands(plugin, new File(getModuleFolder(), "tiers-tracker.yml"), getConfiguration());
    }

    @Override
    public Listener[] getModuleListeners(SuperiorSkyblockPlugin plugin) {
        return null;
    }

    @Override
    public SuperiorCommand[] getSuperiorCommands(SuperiorSkyblockPlugin plugin) {
        return new SuperiorCommand[]{new CmdBalance(), new CmdBank(), new CmdDeposit(), new CmdWithdraw()};
    }

    @Override
    public SuperiorCommand[] getSuperiorAdminCommands(SuperiorSkyblockPlugin plugin) {
        return new SuperiorCommand[]{new CmdAdminAddBankLimit(), new CmdAdminBankLogs(),
                new CmdAdminDeposit(), new CmdAdminSetBankLimit(), new CmdAdminSetBankTier(), new CmdAdminWithdraw()};
    }

    @Override
    protected String[] getIgnoredSections() {
        return IGNORED_SECTIONS;
    }

    @Override
    protected boolean onConfigCreate(SuperiorSkyblockPlugin plugin, CommentedConfiguration config, boolean firstTime) {
        // If the file cannot be parsed, saving it would erase everything the admin wrote.
        if (config.hasFailed() || config.isConfigurationSection("tiers"))
            return false;

        // The section is ignored when syncing the config, so servers that update the plugin don't have it.
        CommentedConfiguration defaults = CommentedConfiguration.loadConfiguration(
                Resources.getResource("modules/" + getName() + "/config.yml"));
        copyDefaultTiers(defaults, config);

        return true;
    }

    /**
     * Follow a change of a tier in the config that was already saved.
     *
     * @return Whether the tier is valid. If not, nothing changes.
     */
    public boolean updateTier(String id, ConfigurationSection tierSection) {
        BankTier tier = BankTier.fromConfig(id, tierSection);
        if (tier == null)
            return false;

        getConfiguration().setTier(tier);
        return true;
    }

    static void copyDefaultTiers(CommentedConfiguration defaults, CommentedConfiguration config) {
        config.setComment("tiers", defaults.getComment("tiers"));
        for (String key : defaults.getConfigurationSection("tiers").getKeys(true)) {
            String path = "tiers." + key;
            if (!defaults.isConfigurationSection(path))
                config.set(path, defaults.get(path));
        }
    }

    @Override
    protected Configuration createConfigFile(CommentedConfiguration config) {
        return new Configuration(config);
    }

    public static class Configuration implements IModuleConfiguration {

        private final boolean enabled;
        private final double bankWorthRate;
        private final boolean hasDisbandRefund;
        private final BigDecimal disbandRefund;
        private final boolean bankLogs;
        private final boolean cacheAllLogs;
        private final boolean bankInterestEnabled;
        private final int bankInterestInterval;
        private final int bankInterestRecentActive;
        private final boolean payInterestAboveCap;
        private final String interestMessage;
        private final int logsRetentionDays;
        private final String economyProvider;
        // Never modified, as the menus read it from other threads.
        private volatile Map<String, BankTier> tiers = Collections.emptyMap();
        private boolean allTiersValid = true;

        Configuration(CommentedConfiguration config) {
            this.enabled = config.getBoolean("enabled");
            double bankWorthRate = config.getDouble("bank-worth-rate", 1000D);
            this.bankWorthRate = bankWorthRate == 0 ? 0D : 1D / bankWorthRate;
            double disbandRefund = Math.max(0, Math.min(100, config.getDouble("disband-refund"))) / 100D;
            this.hasDisbandRefund = disbandRefund > 0;
            this.disbandRefund = BigDecimal.valueOf(disbandRefund);
            this.bankLogs = config.getBoolean("bank-logs", true);
            this.cacheAllLogs = config.getBoolean("cache-logs", true);
            this.bankInterestEnabled = this.enabled && config.getBoolean("bank-interest.enabled", true);
            this.bankInterestInterval = Math.max(1, config.getInt("bank-interest.interval", 86400));
            this.bankInterestRecentActive = config.getInt("bank-interest.recent-active", 86400);
            String capMode = config.getString("bank-interest.cap-mode", "CAPPED");
            this.payInterestAboveCap = !capMode.equalsIgnoreCase("NO_INTEREST");
            if (this.payInterestAboveCap && !capMode.equalsIgnoreCase("CAPPED"))
                Log.warnFromFile("modules/bank/config.yml", "Invalid cap-mode '", capMode, "', using CAPPED.");
            this.interestMessage = !config.getBoolean("bank-interest.message.enabled", true) ? "" :
                    (config.getBoolean("bank-interest.message.use-prefix", true) ? config.getString("bank-interest.message.prefix", "") : "") +
                            config.getString("bank-interest.message.text", "");
            this.logsRetentionDays = config.getInt("logs-retention", 0);
            this.economyProvider = config.getString("economy-provider", "AUTO");
            loadTiers(config.getConfigurationSection("tiers"));
        }

        private void loadTiers(@Nullable ConfigurationSection tiersSection) {
            Map<String, BankTier> tiers = new LinkedHashMap<>();

            if (tiersSection != null) {
                for (String id : tiersSection.getKeys(false)) {
                    ConfigurationSection tierSection = tiersSection.getConfigurationSection(id);
                    BankTier tier = tierSection == null ? null : BankTier.fromConfig(id, tierSection);
                    if (tier == null) {
                        Log.warnFromFile("modules/bank/config.yml", "The bank tier '", id, "' is invalid, skipping...");
                        this.allTiersValid = false;
                    } else {
                        tiers.put(id, tier);
                    }
                }
            }

            this.tiers = tiers;

            if (tiers.isEmpty())
                Log.warnFromFile("modules/bank/config.yml", "There are no valid bank tiers: no interest will be given.");
        }

        private void setTier(BankTier tier) {
            Map<String, BankTier> tiers = new LinkedHashMap<>(this.tiers);
            tiers.put(tier.getId(), tier);
            this.tiers = tiers;
        }

        @Override
        public boolean isEnabled() {
            return this.enabled;
        }

        public double getBankWorthRate() {
            return bankWorthRate;
        }

        public boolean hasDisbandRefund() {
            return hasDisbandRefund;
        }

        public BigDecimal getDisbandRefund() {
            return disbandRefund;
        }

        public boolean isBankLogs() {
            return bankLogs;
        }

        public boolean isCacheAllLogs() {
            return cacheAllLogs;
        }

        public boolean isBankInterestEnabled() {
            return bankInterestEnabled;
        }

        public int getBankInterestInterval() {
            return bankInterestInterval;
        }

        public int getBankInterestRecentActive() {
            return bankInterestRecentActive;
        }

        public boolean isPayInterestAboveCap() {
            return payInterestAboveCap;
        }

        /**
         * The message for the island members when they receive an interest, with its prefix. Empty if it is disabled.
         */
        public String getInterestMessage() {
            return interestMessage;
        }

        public int getLogsRetentionDays() {
            return logsRetentionDays;
        }

        public String getEconomyProvider() {
            return economyProvider;
        }

        boolean areAllTiersValid() {
            return allTiersValid && !tiers.isEmpty();
        }

        Map<String, String> getTierValues() {
            Map<String, String> tierValues = new LinkedHashMap<>();
            tiers.forEach((id, tier) -> tierValues.put(id, tier.toString()));
            return tierValues;
        }

        /**
         * Get the ids of all tiers, from the lowest to the highest.
         */
        public Set<String> getTierIds() {
            return Collections.unmodifiableSet(tiers.keySet());
        }

        /**
         * Get a tier, or the lowest one if there is no tier with this id.
         *
         * @return The tier, or null only when no tiers are configured.
         */
        @Nullable
        public BankTier getTier(@Nullable String id) {
            BankTier tier = tiers.get(id);
            return tier != null || tiers.isEmpty() ? tier : tiers.values().iterator().next();
        }

        /**
         * Get the id of the tier that was bought for a price, or "?" if it is unknown.
         * shortcut: the logs only have the price, save the tier in the database if admins often change their prices
         */
        public String getTierByCost(BigDecimal cost) {
            List<String> ids = tiers.values().stream().skip(1)
                    .filter(tier -> tier.getUpgradeCost().compareTo(cost) == 0)
                    .map(BankTier::getId).collect(Collectors.toList());
            return ids.size() == 1 ? ids.get(0) : "?";
        }

        /**
         * Get the tier that comes after another one.
         *
         * @return The next tier, or null if this is the last tier or if there is no tier with this id.
         */
        @Nullable
        public BankTier getNextTier(String id) {
            Iterator<BankTier> iterator = tiers.values().iterator();
            while (iterator.hasNext()) {
                if (iterator.next().getId().equals(id))
                    return iterator.hasNext() ? iterator.next() : null;
            }
            return null;
        }
    }

}
