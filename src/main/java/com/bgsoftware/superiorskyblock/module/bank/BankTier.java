package com.bgsoftware.superiorskyblock.module.bank;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.module.upgrades.works.LevelRequirements;
import org.bukkit.configuration.ConfigurationSection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class BankTier {

    private final String id;
    private final BigDecimal capacity;
    private final BigDecimal interestRate;
    private final BigDecimal interestCap;
    private final BigDecimal upgradeCost;
    private final LevelRequirements requirements;

    public BankTier(String id, BigDecimal capacity, BigDecimal interestRate, BigDecimal interestCap,
                    BigDecimal upgradeCost, LevelRequirements requirements) {
        this.id = id;
        this.capacity = capacity;
        this.interestRate = interestRate;
        this.interestCap = interestCap;
        this.upgradeCost = upgradeCost;
        this.requirements = requirements;
    }

    /**
     * Returns null if one of the values is invalid: a tier must never be free or unlimited because of a typo.
     */
    @Nullable
    static BankTier fromConfig(String id, ConfigurationSection section) {
        BigDecimal capacity = parseNumber(section, "capacity");
        BigDecimal interestRate = parseNumber(section, "interest-rate");
        BigDecimal interestCap = parseNumber(section, "interest-cap");
        BigDecimal upgradeCost = parseNumber(section, "upgrade-cost");

        if (capacity == null || interestRate == null || interestCap == null || upgradeCost == null)
            return null;

        if (interestRate.signum() < 0 || upgradeCost.signum() < 0) {
            Log.warnFromFile("modules/bank/config.yml", "The interest-rate and upgrade-cost of the bank tier '",
                    id, "' cannot be negative.");
            return null;
        }

        LevelRequirements requirements = LevelRequirements.fromConfig("modules/bank/config.yml", section);
        if (requirements == null)
            return null;

        return new BankTier(id, capacity, interestRate, interestCap, upgradeCost, requirements);
    }

    @Nullable
    private static BigDecimal parseNumber(ConfigurationSection section, String key) {
        String value = section.getString(key);
        try {
            return new BigDecimal(value);
        } catch (NullPointerException | NumberFormatException error) {
            Log.warnFromFile("modules/bank/config.yml", "Invalid number for ", section.getCurrentPath(), ".", key, ": ", value);
            return null;
        }
    }

    public String getId() {
        return id;
    }

    /**
     * Negative for no limit.
     */
    public BigDecimal getCapacity() {
        return capacity;
    }

    public BigDecimal getInterestRate() {
        return interestRate;
    }

    /**
     * Negative for no limit.
     */
    public BigDecimal getInterestCap() {
        return interestCap;
    }

    public BigDecimal getUpgradeCost() {
        return upgradeCost;
    }

    /**
     * The permissions with the texts that players see instead of them.
     */
    public Map<String, String> getRequiredPermissions() {
        return requirements.getPermissions();
    }

    /**
     * What the works for this tier need, in addition to its price.
     */
    public LevelRequirements getRequirements() {
        return requirements;
    }

    public boolean isAboveInterestCap(BigDecimal balance) {
        return interestCap.signum() >= 0 && balance.compareTo(interestCap) > 0;
    }

    /**
     * @param payAboveCap Whether balances above the interest cap still earn the interest of the cap, or nothing at all.
     */
    public BigDecimal calculateInterest(BigDecimal balance, boolean payAboveCap) {
        BigDecimal base = !isAboveInterestCap(balance) ? balance : payAboveCap ? interestCap : BigDecimal.ZERO;
        return base.max(BigDecimal.ZERO).multiply(interestRate).movePointLeft(2).setScale(2, RoundingMode.DOWN);
    }

    /**
     * The values of the tier without its id, used by {@link BankTiersTracker} to recognize renamed tiers.
     */
    @Override
    public String toString() {
        return Stream.of(capacity, interestRate, interestCap, upgradeCost)
                .map(number -> number.stripTrailingZeros().toPlainString())
                .collect(Collectors.joining(" | "));
    }

}
