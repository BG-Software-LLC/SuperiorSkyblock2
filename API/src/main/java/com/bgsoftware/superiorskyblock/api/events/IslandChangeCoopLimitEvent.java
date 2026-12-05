package com.bgsoftware.superiorskyblock.api.events;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import org.bukkit.event.Cancellable;

/**
 * IslandChangeCoopLimitEvent is called when the coop-limit of the island is changed.
 */
public class IslandChangeCoopLimitEvent extends IslandEvent implements Cancellable {

    @Nullable
    private final SuperiorPlayer superiorPlayer;

    private int coopLimit;
    private boolean cancelled = false;

    /**
     * The constructor of the event.
     *
     * @param superiorPlayer The player that changed the coop limit of the island.
     *                       If set to null, it means the limit was changed via the console.
     * @param island         The island that the coop limit was changed for.
     * @param coopLimit      The new coop limit of the island
     */
    public IslandChangeCoopLimitEvent(@Nullable SuperiorPlayer superiorPlayer, Island island, int coopLimit) {
        super(island);
        this.superiorPlayer = superiorPlayer;
        this.coopLimit = coopLimit;
    }

    /**
     * Get the player that changed the coop limit.
     * If null, it means the limit was changed by console.
     */
    @Nullable
    public SuperiorPlayer getPlayer() {
        return superiorPlayer;
    }

    /**
     * Get the new coop limit of the island.
     */
    public int getCoopLimit() {
        return coopLimit;
    }

    /**
     * Set the new coop limit for the island.
     *
     * @param coopLimit The new coop limit to set.
     *                  Use -1 for no limit; any lower value is set as -1.
     */
    public void setCoopLimit(int coopLimit) {
        this.coopLimit = Math.max(-1, coopLimit);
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
