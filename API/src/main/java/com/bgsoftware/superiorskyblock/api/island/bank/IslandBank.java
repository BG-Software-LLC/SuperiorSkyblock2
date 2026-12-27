package com.bgsoftware.superiorskyblock.api.island.bank;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import org.bukkit.command.CommandSender;

import java.math.BigDecimal;
import java.util.List;

public interface IslandBank {

    /**
     * Get balance in bank.
     */
    BigDecimal getBalance();

    /**
     * Set the balance in the bank.
     * This will not create any records, and used to load the balance from the database.
     */
    void setBalance(BigDecimal balance);

    /**
     * Deposit money into the bank.
     *
     * @param superiorPlayer The player that deposited the money.
     * @param amount         The amount to deposit.
     * @return The transaction details.
     */
    BankTransaction depositMoney(SuperiorPlayer superiorPlayer, BigDecimal amount);

    /**
     * Deposit money into the bank, without taking money from any player.
     *
     * @param commandSender The player that deposited the money.
     * @param amount        The amount to deposit.
     * @return The transaction details.
     */
    BankTransaction depositAdminMoney(CommandSender commandSender, BigDecimal amount);

    /**
     * Whether it's possible to deposit money into the bank without exceeding the bank limit.
     *
     * @param amount The amount of money to deposit.
     */
    boolean canDepositMoney(BigDecimal amount);

    /**
     * Withdraw money from the bank.
     *
     * @param superiorPlayer    The player that withdrawn the money.
     * @param amount            The amount to withdraw.
     * @param commandsToExecute Commands to execute instead of using the default economy provider.
     *                          The commands can use {0} as player's name placeholder, and {1} for the amount.
     * @return The transaction details.
     */
    BankTransaction withdrawMoney(SuperiorPlayer superiorPlayer, BigDecimal amount, @Nullable List<String> commandsToExecute);

    /**
     * Withdraw money from the bank, without giving it to any player.
     *
     * @param commandSender The player that withdrawn the money.
     * @param amount        The amount to withdraw.
     * @return The transaction details.
     */
    BankTransaction withdrawAdminMoney(CommandSender commandSender, BigDecimal amount);

    /**
     * Get the id of the current tier of the bank.
     *
     * @return The id, or an empty string if there are no tiers configured.
     */
    String getTier();

    /**
     * Set the tier of the bank, without checking its cost and permissions.
     * This will not create any records, and the balance of the bank is not changed.
     *
     * @param tier The id of the tier.
     */
    void setTier(String tier);

    /**
     * Upgrade the bank into its next tier.
     * The cost is taken from the personal money of the player, and never from the bank.
     *
     * @param superiorPlayer The player that pays for the upgrade.
     * @return The transaction details.
     */
    BankTransaction upgradeTier(SuperiorPlayer superiorPlayer);

    /**
     * Give the interest of the current tier to the bank.
     * This does not change the time of the next interest. For that, use {@link com.bgsoftware.superiorskyblock.api.island.Island#giveInterest}
     *
     * @param checkActivity Check if a member that can use the bank was online recently.
     * @return The transaction details.
     */
    BankTransaction payInterest(boolean checkActivity);

    /**
     * Get all the transactions of the bank, sorted by the time they were created.
     */
    List<BankTransaction> getAllTransactions();

    /**
     * Get all the transactions made by a player.
     */
    List<BankTransaction> getTransactions(SuperiorPlayer superiorPlayer);

    /**
     * Get all the transactions made by CONSOLE.
     */
    List<BankTransaction> getConsoleTransactions();

    /**
     * Load a transaction log.
     * Used to load transactions from the database.
     *
     * @param bankTransaction The transaction object to load.
     */
    void loadTransaction(BankTransaction bankTransaction);

}
