package com.bgsoftware.superiorskyblock.api.events;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.google.common.base.Preconditions;
import org.bukkit.event.Cancellable;

import java.math.BigDecimal;

/**
 * IslandChangeBankLimitEvent is called when the bank-limit of the island is changed.
 */
public class IslandChangeBankLimitEvent extends IslandEvent implements Cancellable {

    private static final BigDecimal NO_BANK_LIMIT = BigDecimal.valueOf(-1);

    @Nullable
    private final SuperiorPlayer superiorPlayer;

    private BigDecimal bankLimit;
    private boolean cancelled = false;

    /**
     * The constructor of the event.
     *
     * @param superiorPlayer The player that changed the bank limit of the island.
     *                       If set to null, it means the limit was changed by console.
     * @param island         The island that the bank limit was changed for.
     * @param bankLimit      The new bank limit of the island
     */
    public IslandChangeBankLimitEvent(@Nullable SuperiorPlayer superiorPlayer, Island island, BigDecimal bankLimit) {
        super(island);
        this.superiorPlayer = superiorPlayer;
        this.bankLimit = bankLimit;
    }

    /**
     * Get the player that changed the bank limit of the island.
     * If null, it means the limit was changed by console.
     */
    @Nullable
    public SuperiorPlayer getPlayer() {
        return superiorPlayer;
    }

    /**
     * Get the new bank limit of the island.
     */
    public BigDecimal getBankLimit() {
        return bankLimit;
    }

    /**
     * Set the new bank limit for the island.
     *
     * @param bankLimit The new bank limit to set.
     *                  Use -1 to remove the limit; any lower value is set as -1.
     */
    public void setBankLimit(BigDecimal bankLimit) {
        Preconditions.checkNotNull(bankLimit, "Cannot set the bank limit to null.");
        this.bankLimit = bankLimit.max(NO_BANK_LIMIT);
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

}
