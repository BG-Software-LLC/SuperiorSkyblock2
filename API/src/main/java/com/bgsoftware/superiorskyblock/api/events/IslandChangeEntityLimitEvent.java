package com.bgsoftware.superiorskyblock.api.events;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import org.bukkit.event.Cancellable;

/**
 * IslandChangeEntityLimitEvent is called when an entity-limit of an island is changed.
 */
public class IslandChangeEntityLimitEvent extends IslandEvent implements Cancellable {

    @Nullable
    private final SuperiorPlayer superiorPlayer;
    private final Key entity;

    private int entityLimit;
    private boolean cancelled = false;

    /**
     * The constructor of the event.
     *
     * @param superiorPlayer The player that changed the entity limit of an island.
     *                       If set to null, it means the limit was changed via the console.
     * @param island         The island that the entity limit was changed for.
     * @param entity         The entity that the limit was changed for.
     * @param entityLimit    The new entity limit of the entity.
     */
    public IslandChangeEntityLimitEvent(@Nullable SuperiorPlayer superiorPlayer, Island island, Key entity, int entityLimit) {
        super(island);
        this.superiorPlayer = superiorPlayer;
        this.entity = entity;
        this.entityLimit = entityLimit;
    }

    /**
     * Get the player that changed the entity limit.
     * If null, it means the limit was changed by console.
     */
    @Nullable
    public SuperiorPlayer getPlayer() {
        return superiorPlayer;
    }

    /**
     * Get the entity that the limit was changed for.
     */
    public Key getEntity() {
        return entity;
    }

    /**
     * Get the new entity limit of the entity.
     */
    public int getEntityLimit() {
        return entityLimit;
    }

    /**
     * Set the new entity limit of the entity..
     *
     * @param entityLimit The new entity limit to set.
     *                    Use -1 for no limit; any lower value is set as -1.
     */
    public void setEntityLimit(int entityLimit) {
        this.entityLimit = Math.max(-1, entityLimit);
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
