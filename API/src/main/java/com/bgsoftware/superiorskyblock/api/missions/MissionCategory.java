package com.bgsoftware.superiorskyblock.api.missions;

import java.util.List;

public interface MissionCategory {

    /**
     * Get the name of the category.
     * This name is an identifier of the category.
     */
    String getName();

    /**
     * Get the display name of the category.
     * This name is shown in chat, menus, etc.
     */
    String getDisplayName();

    /**
     * Get the slot of the category in the missions menu.
     */
    int getSlot();

    /**
     * Get all the missions in the category.
     */
    List<Mission<?>> getMissions();

}
