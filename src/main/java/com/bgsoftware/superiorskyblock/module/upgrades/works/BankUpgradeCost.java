package com.bgsoftware.superiorskyblock.module.upgrades.works;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.upgrades.cost.UpgradeCost;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.island.upgrade.cost.UpgradeCostAbstract;

import java.math.BigDecimal;

/**
 * The price of a bank tier, paid with the economy of the banks.
 */
public class BankUpgradeCost extends UpgradeCostAbstract {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    public BankUpgradeCost(BigDecimal value) {
        super(value, "bank-money");
    }

    @Override
    public boolean hasEnoughBalance(SuperiorPlayer superiorPlayer) {
        return plugin.getProviders().getBankEconomyProvider().getBalance(superiorPlayer).compareTo(cost) >= 0;
    }

    @Override
    public void withdrawCost(SuperiorPlayer superiorPlayer) {
        plugin.getProviders().withdrawMoneyForBanks(superiorPlayer, cost);
    }

    @Override
    public UpgradeCost clone(BigDecimal cost) {
        return new BankUpgradeCost(cost);
    }

}
