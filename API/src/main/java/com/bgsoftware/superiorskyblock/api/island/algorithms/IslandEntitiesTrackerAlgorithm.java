package com.bgsoftware.superiorskyblock.api.island.algorithms;

import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;

import java.util.Map;

public interface IslandEntitiesTrackerAlgorithm {

    /**
     * Track a new entity with a specific amount.
     *
     * @param key    The entity's key that should be tracked.
     * @param amount The amount of the entity.
     * @return Whether the entity was successfully tracked.
     */
    boolean trackEntity(Key key, int amount);

    /**
     * Untrack a entity with a specific amount.
     *
     * @param key    The entity's key that should be untracked.
     * @param amount The amount of the entity.
     * @return Whether the entity was successfully untracked.
     */
    boolean untrackEntity(Key key, int amount);

    /**
     * Get the amount of entities that are on the island.
     *
     * @param key The entity's key to check.
     */
    int getEntityCount(Key key);

    /**
     * Get all the entities that are on the island.
     */
    Map<Key, Integer> getEntitiesCounts();

    /**
     * Get the amount of entities that are on the island and belong to an entity category.
     *
     * @param entityCategory The entity category to check.
     */
    int getEntityCategoryCount(KeyCategory entityCategory);

    /**
     * Get the amount of entities that are on the island for each entity category.
     */
    Map<KeyCategory, Integer> getEntityCategoryCounts();

    /**
     * Clear all the entity counts of the island.
     */
    void clearEntityCounts();

    /**
     * Recalculate entity counts on the island.
     */
    void recalculateEntityCounts();

    /**
     * Check if it possible to recalculate entity counts on the island.
     */
    boolean canRecalculateEntityCounts();

}
