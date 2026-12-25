package com.bgsoftware.superiorskyblock.api.events;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.google.common.base.Preconditions;
import org.bukkit.event.Cancellable;

/**
 * IslandChangeExperienceDropsEvent is called when the experience-drops multiplier of the island is changed.
 */
public class IslandChangeExperienceDropsEvent extends IslandEvent implements Cancellable {

    @Nullable
    private final SuperiorPlayer superiorPlayer;

    private double experienceDrops;
    private boolean cancelled = false;

    /**
     * The constructor of the event.
     *
     * @param superiorPlayer  The player that changed the experience-drops multiplier of the island.
     *                        If set to null, it means the experience-drops multiplier was changed via the console.
     * @param island          The island that the experience-drops multiplier was changed for.
     * @param experienceDrops The new experience-drops multiplier of the island
     */
    public IslandChangeExperienceDropsEvent(@Nullable SuperiorPlayer superiorPlayer, Island island, double experienceDrops) {
        super(island);
        this.superiorPlayer = superiorPlayer;
        this.experienceDrops = experienceDrops;
    }

    /**
     * Get the player that changed the experience-drops multiplier.
     * If null, it means the experience-drops multiplier was changed by console.
     */
    @Nullable
    public SuperiorPlayer getPlayer() {
        return this.superiorPlayer;
    }

    /**
     * Get the new experience-drops multiplier of the island.
     */
    public double getExperienceDrops() {
        return this.experienceDrops;
    }

    /**
     * Set the new experience-drops multiplier for the island.
     *
     * @param experienceDrops The experience-drops multiplier to set.
     */
    public void setExperienceDrops(double experienceDrops) {
        Preconditions.checkArgument(experienceDrops >= 0, "Cannot set the experience drops to a negative multiplier.");
        this.experienceDrops = experienceDrops;
    }

    @Override
    public boolean isCancelled() {
        return this.cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

}
