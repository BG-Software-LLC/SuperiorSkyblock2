package com.bgsoftware.superiorskyblock.island.bank;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.enums.BankAction;
import com.bgsoftware.superiorskyblock.api.hooks.EconomyProvider;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.bank.BankTransaction;
import com.bgsoftware.superiorskyblock.api.island.bank.IslandBank;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.Text;
import com.bgsoftware.superiorskyblock.core.database.bridge.IslandsDatabaseBridge;
import com.bgsoftware.superiorskyblock.core.events.args.PluginEventArgs;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEvent;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.logging.Debug;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.island.IslandUtils;
import com.bgsoftware.superiorskyblock.island.bank.logs.CacheBankLogs;
import com.bgsoftware.superiorskyblock.island.bank.logs.DatabaseBankLogs;
import com.bgsoftware.superiorskyblock.island.bank.logs.IBankLogs;
import com.bgsoftware.superiorskyblock.island.privilege.IslandPrivileges;
import com.bgsoftware.superiorskyblock.island.upgrade.IslandUpgradeConstants;
import com.bgsoftware.superiorskyblock.island.top.SortingTypes;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.module.bank.BankModule;
import com.bgsoftware.superiorskyblock.module.bank.BankTier;
import com.bgsoftware.superiorskyblock.module.upgrades.works.UpgradeWorks;
import com.bgsoftware.superiorskyblock.player.PlayerNames;
import com.google.common.base.Preconditions;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

public class SIslandBank implements IslandBank {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();
    // Economy plugins work with doubles, so what they really took may differ a little from the price.
    private static final BigDecimal PAYMENT_TOLERANCE = new BigDecimal("0.01");
    // A click that was sent before the player saw the new tier must not buy the tier after it.
    private static final long UPGRADE_COOLDOWN = 2000L;
    public static final String CLOSED_FOR_WORKS = "The bank is closed during the works";
    private static final UUID CONSOLE_UUID = UUID.fromString("00000000-0000-0000-0000-000000000000");

    private final AtomicReference<BigDecimal> balance = new AtomicReference<>(BigDecimal.ZERO);
    private final Island island;
    private final IBankLogs bankLogs;
    private volatile String tier = "";
    private long lastTierUpgrade = 0L;
    private String lastInterestFailure = "";

    public SIslandBank(Island island) {
        this.island = island;
        this.bankLogs = BuiltinModules.BANK.getConfiguration().isCacheAllLogs() ?
                new CacheBankLogs() : new DatabaseBankLogs(island);
    }

    @Override
    public BigDecimal getBalance() {
        return balance.get();
    }

    @Override
    public void setBalance(BigDecimal balance) {
        this.balance.set(balance.setScale(2, RoundingMode.HALF_DOWN));
    }

    @Override
    public synchronized BankTransaction depositMoney(SuperiorPlayer superiorPlayer, BigDecimal amount) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");
        Preconditions.checkNotNull(amount, "amount parameter cannot be null.");

        Log.debug(Debug.DEPOSIT_MONEY, island.getOwner().getName(), superiorPlayer.getName(), amount);

        String failureReason;

        if (isClosedForWorks()) {
            failureReason = CLOSED_FOR_WORKS;
        } else if (!island.hasPermission(superiorPlayer, IslandPrivileges.DEPOSIT_MONEY)) {
            failureReason = "No permission";
        } else if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            failureReason = "Invalid amount";
        } else try {
            BigDecimal playerBalance = plugin.getProviders().getBankEconomyProvider().getBalance(superiorPlayer);

            PluginEvent<PluginEventArgs.IslandBankDeposit> event = PluginEventsFactory.callIslandBankDepositEvent(island, superiorPlayer, amount);

            if (event.isCancelled()) {
                failureReason = getCancelReason(event.getArgs().failureReason);
            } else if (playerBalance.compareTo(amount) < 0) {
                failureReason = "Not enough money";
            } else if (!canDepositMoney(amount)) {
                failureReason = "Exceed bank limit";
            } else {
                EconomyProvider.EconomyResult result = plugin.getProviders()
                        .withdrawMoneyForBanks(superiorPlayer, amount);
                failureReason = result.getErrorMessage();
                if (!result.hasFailed())
                    amount = BigDecimal.valueOf(result.getTransactionMoney());
            }
        } catch (Throwable error) {
            failureReason = onEconomyError(error, superiorPlayer, amount);
        }

        if (Text.isBlank(failureReason)) {
            Log.debugResult(Debug.DEPOSIT_MONEY, "Return Success", amount);
            increaseBalance(amount);
            BankTransaction bankTransaction = logTransaction(superiorPlayer.getUniqueId(), BankAction.DEPOSIT_COMPLETED, "", amount);

            IslandUtils.sendMessage(island, Message.DEPOSIT_ANNOUNCEMENT, Collections.emptyList(), PlayerNames.display(superiorPlayer),
                    Formatters.NUMBER_FORMATTER.format(amount));

            notifyBankChange();

            return bankTransaction;
        } else {
            Log.debugResult(Debug.DEPOSIT_MONEY, "Return Failure", failureReason);
            return logTransaction(superiorPlayer.getUniqueId(), BankAction.DEPOSIT_FAILED, failureReason, amount);
        }
    }

    @Override
    public synchronized BankTransaction depositAdminMoney(CommandSender commandSender, BigDecimal amount) {
        Preconditions.checkNotNull(commandSender, "commandSender parameter cannot be null.");
        Preconditions.checkNotNull(amount, "amount parameter cannot be null.");

        Log.debug(Debug.DEPOSIT_MONEY, island.getOwner().getName(), commandSender.getName(), amount);

        PluginEvent<PluginEventArgs.IslandBankDeposit> event = PluginEventsFactory.callIslandBankDepositEvent(island, commandSender, amount);

        BankTransaction bankTransaction;
        if (event.isCancelled()) {
            Log.debugResult(Debug.DEPOSIT_MONEY, "Return Failure", "Event Cancelled");
            bankTransaction = logTransaction(getSenderUUID(commandSender), BankAction.DEPOSIT_FAILED,
                    getCancelReason(event.getArgs().failureReason), amount);
        } else {
            Log.debugResult(Debug.DEPOSIT_MONEY, "Return Success", amount);
            increaseBalance(amount);
            bankTransaction = logTransaction(getSenderUUID(commandSender), BankAction.DEPOSIT_COMPLETED, "", amount);
        }

        notifyBankChange();

        return bankTransaction;
    }

    @Override
    public boolean canDepositMoney(BigDecimal amount) {
        Preconditions.checkNotNull(amount, "amount parameter cannot be null.");

        BigDecimal bankLimit = this.island.getBankLimit();
        return bankLimit.compareTo(IslandUpgradeConstants.NO_BANK_LIMIT_VALUE) <= 0 ||
                this.balance.get().add(amount).compareTo(bankLimit) <= 0;
    }

    @Override
    public synchronized BankTransaction withdrawMoney(SuperiorPlayer superiorPlayer, BigDecimal amount, @Nullable List<String> commandsToExecute) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");
        Preconditions.checkNotNull(amount, "amount parameter cannot be null.");

        Log.debug(Debug.WITHDRAW_MONEY, island.getOwner().getName(), superiorPlayer.getName(), amount, commandsToExecute);

        BigDecimal withdrawAmount = balance.get().min(amount);

        String failureReason;

        if (isClosedForWorks()) {
            failureReason = CLOSED_FOR_WORKS;
        } else if (!island.hasPermission(superiorPlayer, IslandPrivileges.WITHDRAW_MONEY)) {
            failureReason = "No permission";
        } else if (this.balance.get().compareTo(BigDecimal.ZERO) <= 0) {
            failureReason = "Bank is empty";
        } else if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            failureReason = "Invalid amount";
        } else try {
            PluginEvent<PluginEventArgs.IslandBankWithdraw> event = PluginEventsFactory.callIslandBankWithdrawEvent(island, superiorPlayer, withdrawAmount);

            if (event.isCancelled()) {
                failureReason = getCancelReason(event.getArgs().failureReason);
            } else if (commandsToExecute == null || commandsToExecute.isEmpty()) {
                EconomyProvider.EconomyResult result = plugin.getProviders().depositMoneyForBanks(superiorPlayer, withdrawAmount);
                failureReason = result.getErrorMessage();
                if (!result.hasFailed())
                    withdrawAmount = BigDecimal.valueOf(result.getTransactionMoney());
            } else {
                String currentBalance = balance.get().toString();
                failureReason = "";
                commandsToExecute.forEach(command -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command
                        .replace("{0}", PlayerNames.display(superiorPlayer))
                        .replace("{1}", currentBalance)
                ));
            }
        } catch (Throwable error) {
            failureReason = onEconomyError(error, superiorPlayer, withdrawAmount);
        }

        if (Text.isBlank(failureReason)) {
            Log.debugResult(Debug.WITHDRAW_MONEY, "Return Success", amount);
            decreaseBalance(withdrawAmount);
            BankTransaction bankTransaction = logTransaction(superiorPlayer.getUniqueId(), BankAction.WITHDRAW_COMPLETED, "", withdrawAmount);

            IslandUtils.sendMessage(island, Message.WITHDRAW_ANNOUNCEMENT, Collections.emptyList(), PlayerNames.display(superiorPlayer),
                    Formatters.NUMBER_FORMATTER.format(withdrawAmount));

            notifyBankChange();

            return bankTransaction;
        } else {
            Log.debugResult(Debug.WITHDRAW_MONEY, "Return Failure", failureReason);
            return logTransaction(superiorPlayer.getUniqueId(), BankAction.WITHDRAW_FAILED, failureReason, amount);
        }
    }

    @Override
    public synchronized BankTransaction withdrawAdminMoney(CommandSender commandSender, BigDecimal amount) {
        Preconditions.checkNotNull(commandSender, "commandSender parameter cannot be null.");
        Preconditions.checkNotNull(amount, "amount parameter cannot be null.");

        Log.debug(Debug.WITHDRAW_MONEY, island.getOwner().getName(), commandSender.getName(), amount);

        PluginEvent<PluginEventArgs.IslandBankWithdraw> event = PluginEventsFactory.callIslandBankWithdrawEvent(
                island, commandSender, amount);

        BankTransaction bankTransaction;
        if (event.isCancelled()) {
            Log.debugResult(Debug.WITHDRAW_MONEY, "Return Failure", "Event Cancelled");
            bankTransaction = logTransaction(getSenderUUID(commandSender), BankAction.WITHDRAW_FAILED,
                    getCancelReason(event.getArgs().failureReason), amount);
        } else {
            Log.debugResult(Debug.WITHDRAW_MONEY, "Return Success", amount);
            decreaseBalance(amount);
            bankTransaction = logTransaction(getSenderUUID(commandSender), BankAction.WITHDRAW_COMPLETED, "", amount);
        }

        notifyBankChange();

        return bankTransaction;
    }

    private boolean isClosedForWorks() {
        return BuiltinModules.UPGRADES.isEnabled() && !BuiltinModules.UPGRADES.getConfiguration().isBankOpenDuringWorks() &&
                BuiltinModules.UPGRADES.getWorks().getWork(island, UpgradeWorks.BANK_ID) != null;
    }

    @Override
    public String getTier() {
        if (!this.tier.isEmpty())
            return this.tier;

        BankTier firstTier = BuiltinModules.BANK.getConfiguration().getTier(null);
        return firstTier == null ? "" : firstTier.getId();
    }

    @Override
    public void setTier(String tier) {
        Preconditions.checkNotNull(tier, "tier parameter cannot be null.");

        // Called when islands are loaded as well, when they may not have an owner.
        Log.debug(Debug.SET_BANK_TIER, island.getUniqueId(), tier);

        this.tier = tier;
        IslandsDatabaseBridge.saveBankTier(island);
    }

    /**
     * Follow the tier of the bank after its id was changed in the config.
     */
    public synchronized void updateTierId(String firstTier, Map<String, String> replacements) {
        String currentTier = this.tier.isEmpty() ? firstTier : this.tier;
        String newTier = replacements.getOrDefault(currentTier, currentTier);
        if (!newTier.equals(this.tier))
            setTier(newTier);
    }

    @Override
    public synchronized BankTransaction upgradeTier(SuperiorPlayer superiorPlayer) {
        Preconditions.checkNotNull(superiorPlayer, "superiorPlayer parameter cannot be null.");

        Log.debug(Debug.UPGRADE_BANK_TIER, island.getOwner().getName(), superiorPlayer.getName());

        // Null as well when the current tier is invalid in the config: buying the second tier could be a downgrade.
        BankTier nextTier = BuiltinModules.BANK.getConfiguration().getNextTier(getTier());
        BigDecimal cost = nextTier == null ? BigDecimal.ZERO : nextTier.getUpgradeCost();

        String failureReason;

        if (!island.isMember(superiorPlayer)) {
            failureReason = "No permission";
        } else if (nextTier == null) {
            failureReason = "Maximum tier";
        } else if (BuiltinModules.UPGRADES.getWorks().getWork(island, UpgradeWorks.BANK_ID) != null) {
            failureReason = "Upgrade in progress";
        } else if (System.currentTimeMillis() - this.lastTierUpgrade < UPGRADE_COOLDOWN) {
            failureReason = "The bank has just been upgraded";
        } else if (!nextTier.getRequiredPermissions().keySet().stream().allMatch(superiorPlayer::hasPermission)) {
            failureReason = "Missing permissions";
        } else {
            failureReason = chargeUpgrade(superiorPlayer, cost);
        }

        if (!Text.isBlank(failureReason)) {
            Log.debugResult(Debug.UPGRADE_BANK_TIER, "Return Failure", failureReason);
            return logTransaction(superiorPlayer.getUniqueId(), BankAction.UPGRADE_FAILED, failureReason, cost);
        }

        Log.debugResult(Debug.UPGRADE_BANK_TIER, "Return Success", nextTier.getId());

        return completeUpgrade(superiorPlayer.getUniqueId(), superiorPlayer.getName(), nextTier.getId(), cost);
    }

    /**
     * Gives a tier that was already paid.
     */
    public synchronized BankTransaction completeUpgrade(UUID payer, String payerName, String tier, BigDecimal cost) {
        this.lastTierUpgrade = System.currentTimeMillis();
        setTier(tier);
        BankTransaction bankTransaction = logTransaction(payer, BankAction.UPGRADE_COMPLETED, "", cost);

        IslandUtils.sendMessage(island, Message.BANK_UPGRADE_ANNOUNCEMENT, Collections.emptyList(),
                payerName, tier, Formatters.NUMBER_FORMATTER.format(cost));

        notifyBankChange();

        return bankTransaction;
    }

    /**
     * Takes the full price from the player, or nothing at all.
     *
     * @return The reason why the player couldn't pay, or null if the price was paid.
     */
    @Nullable
    public String chargeUpgrade(SuperiorPlayer superiorPlayer, BigDecimal cost) {
        if (cost.signum() <= 0)
            return null;

        try {
            if (plugin.getProviders().getBankEconomyProvider().getBalance(superiorPlayer).compareTo(cost) < 0)
                return "Not enough money";

            EconomyProvider.EconomyResult result = plugin.getProviders().withdrawMoneyForBanks(superiorPlayer, cost);
            if (result.hasFailed())
                return result.getErrorMessage();

            BigDecimal paidMoney = BigDecimal.valueOf(result.getTransactionMoney());
            if (paidMoney.add(PAYMENT_TOLERANCE).compareTo(cost) >= 0)
                return null;

            if (paidMoney.signum() > 0) {
                EconomyProvider.EconomyResult refund = plugin.getProviders().depositMoneyForBanks(superiorPlayer, paidMoney);
                if (refund.hasFailed()) {
                    Log.error("Couldn't refund ", paidMoney, " to ", superiorPlayer.getName(), ": ", refund.getErrorMessage());
                    return "Only " + paidMoney + " was paid, and it couldn't be refunded";
                }
            }

            return "Couldn't take the full price";
        } catch (Throwable error) {
            return onEconomyError(error, superiorPlayer, cost);
        }
    }

    @Override
    public synchronized BankTransaction payInterest(boolean checkActivity) {
        BankModule.Configuration configuration = BuiltinModules.BANK.getConfiguration();
        BankTier currentTier = configuration.getTier(this.tier);
        BigDecimal balance = this.balance.get();
        BigDecimal interest = currentTier == null ? BigDecimal.ZERO :
                currentTier.calculateInterest(balance, configuration.isPayInterestAboveCap());

        String failureReason = "";

        if (isClosedForWorks()) {
            failureReason = CLOSED_FOR_WORKS;
        } else if (interest.signum() <= 0) {
            boolean aboveCap = currentTier != null && currentTier.getInterestRate().signum() > 0 && currentTier.isAboveInterestCap(balance);
            failureReason = aboveCap ? "Balance is above the interest cap" : "No interest to give";
        } else if (checkActivity && !hasRecentActivity(configuration.getBankInterestRecentActive())) {
            failureReason = "No recent activity";
        } else {
            BigDecimal bankLimit = this.island.getBankLimit();
            if (bankLimit.compareTo(IslandUpgradeConstants.NO_BANK_LIMIT_VALUE) > 0)
                interest = interest.min(bankLimit.subtract(balance).setScale(2, RoundingMode.DOWN));

            if (interest.signum() <= 0) {
                failureReason = "Bank is full";
                interest = BigDecimal.ZERO;
            } else {
                PluginEvent<PluginEventArgs.IslandBankDeposit> event = PluginEventsFactory.callIslandBankDepositEvent(
                        island, Bukkit.getConsoleSender(), interest);
                if (event.isCancelled())
                    failureReason = getCancelReason(event.getArgs().failureReason);
            }
        }

        if (failureReason.isEmpty()) {
            Log.debugResult(Debug.GIVE_BANK_INTEREST, "Return Success", interest);
            this.lastInterestFailure = "";
            increaseBalance(interest);
            BankTransaction bankTransaction = logTransaction(null, BankAction.INTEREST_COMPLETED, "", interest);

            if (!configuration.getInterestMessage().isEmpty()) {
                IslandUtils.sendMessage(island, Message.CUSTOM, Collections.emptyList(), configuration.getInterestMessage()
                        .replace("{amount}", Formatters.NUMBER_FORMATTER.format(interest))
                        .replace("{balance}", Formatters.NUMBER_FORMATTER.format(this.balance.get()))
                        .replace("{tier}", getTier()), true);
            }

            notifyBankChange();
            return bankTransaction;
        }

        Log.debugResult(Debug.GIVE_BANK_INTEREST, "Return Failure", failureReason);

        // Abandoned islands fail on every interval, forever. We only save the first failure in a row.
        boolean shouldLog = !failureReason.equals("No interest to give") && !failureReason.equals(this.lastInterestFailure);
        this.lastInterestFailure = failureReason;

        return shouldLog ? logTransaction(null, BankAction.INTEREST_FAILED, failureReason, interest) :
                new SBankTransaction(null, BankAction.INTEREST_FAILED, 0, System.currentTimeMillis(), failureReason, interest);
    }

    private boolean hasRecentActivity(int recentActive) {
        if (recentActive <= 0)
            return true;

        long currentTime = System.currentTimeMillis() / 1000;

        return island.getIslandMembers(true).stream().anyMatch(islandMember ->
                (islandMember.isOnline() || currentTime - islandMember.getLastTimeStatus() <= recentActive) &&
                        (island.hasPermission(islandMember, IslandPrivileges.DEPOSIT_MONEY) ||
                                island.hasPermission(islandMember, IslandPrivileges.WITHDRAW_MONEY)));
    }

    @Override
    public List<BankTransaction> getAllTransactions() {
        return this.bankLogs.getTransactions();
    }

    @Override
    public List<BankTransaction> getTransactions(SuperiorPlayer superiorPlayer) {
        return this.bankLogs.getTransactions(superiorPlayer.getUniqueId());
    }

    @Override
    public List<BankTransaction> getConsoleTransactions() {
        return this.bankLogs.getTransactions(CONSOLE_UUID);
    }

    @Override
    public void loadTransaction(BankTransaction bankTransaction) {
        addTransaction(bankTransaction, false);
    }

    private void addTransaction(BankTransaction bankTransaction, boolean save) {
        if (!BuiltinModules.BANK.getConfiguration().isBankLogs())
            return;

        UUID senderUUID = bankTransaction.getPlayer();

        this.bankLogs.addTransaction(bankTransaction, senderUUID == null ? CONSOLE_UUID : senderUUID, !save);

        if (save) {
            IslandsDatabaseBridge.saveBankTransaction(island, bankTransaction);
        }
    }

    private BankTransaction logTransaction(@Nullable UUID player, BankAction bankAction, String failureReason, BigDecimal amount) {
        BankTransaction bankTransaction = new SBankTransaction(player, bankAction,
                this.bankLogs.getLastTransactionPosition() + 1, System.currentTimeMillis(), failureReason, amount);
        addTransaction(bankTransaction, true);
        return bankTransaction;
    }

    private void notifyBankChange() {
        plugin.getGrid().getIslandsContainer().notifyChange(SortingTypes.BY_BANK, island);

        plugin.getMenus().refreshBankLogs(island);
        plugin.getMenus().refreshIslandBank(island);
    }

    @Nullable
    private static UUID getSenderUUID(CommandSender commandSender) {
        return commandSender instanceof Player ? plugin.getPlayers().getSuperiorPlayer(commandSender).getUniqueId() : null;
    }

    // An empty reason means that the transaction succeeded, so a cancelled event must always have one.
    private static String getCancelReason(@Nullable String failureReason) {
        return Text.isBlank(failureReason) ? "Cancelled by another plugin" : failureReason;
    }

    private static String onEconomyError(Throwable error, SuperiorPlayer superiorPlayer, BigDecimal amount) {
        Log.error(error, "An unexpected error occurred in a bank transaction of ", superiorPlayer.getName(), " for ", amount, ":");
        return "Economy error";
    }

    private void decreaseBalance(BigDecimal amount) {
        increaseBalance(amount.negate());
    }

    private void increaseBalance(BigDecimal amount) {
        this.balance.updateAndGet(bigDecimal -> bigDecimal.add(amount).setScale(3, RoundingMode.HALF_DOWN));
        IslandsDatabaseBridge.saveBankBalance(island);
    }

}
