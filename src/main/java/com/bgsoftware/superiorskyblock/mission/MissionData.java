package com.bgsoftware.superiorskyblock.mission;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.missions.Mission;
import com.bgsoftware.superiorskyblock.core.itemstack.ItemBuilder;
import com.bgsoftware.superiorskyblock.core.menu.TemplateItem;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

public class MissionData {

    private static int currentIndex = 0;

    private final int index;
    private final String missionName;
    private final List<ItemStack> itemRewards = new LinkedList<>();
    private final List<String> commandRewards = new LinkedList<>();
    private final boolean hasRepeatRewards;
    private final List<ItemStack> repeatItemRewards = new LinkedList<>();
    private final List<String> repeatCommandRewards = new LinkedList<>();
    private final boolean autoReward;
    private final boolean islandMission;
    private final boolean disbandReset;
    private final boolean leaveReset;
    private final boolean resetAfterFinish;
    private final int resetAmount;
    @Nullable
    private final TemplateItem notCompleted;
    @Nullable
    private final TemplateItem canComplete;
    @Nullable
    private final TemplateItem locked;
    @Nullable
    private final TemplateItem completed;

    MissionData(Mission<?> mission, String missionCategoryName, ConfigurationSection section) {
        this.index = currentIndex++;
        this.missionName = mission.getName();
        this.islandMission = section.getBoolean("island", false);
        this.autoReward = section.getBoolean("auto-reward", true);
        this.disbandReset = section.getBoolean("disband-reset", false);
        this.leaveReset = section.getBoolean("leave-reset", false);
        this.resetAmount = section.getInt("reset-amount", 1);
        this.resetAfterFinish = section.getBoolean("reset-after-finish", true);
        loadItemRewards(section, "rewards.items", this.itemRewards);
        this.commandRewards.addAll(section.getStringList("rewards.commands"));
        this.hasRepeatRewards = section.isConfigurationSection("repeat-rewards");
        if (this.hasRepeatRewards) {
            loadItemRewards(section, "repeat-rewards.items", this.repeatItemRewards);
            this.repeatCommandRewards.addAll(section.getStringList("repeat-rewards.commands"));
        }

        String missionFilePath = "modules/missions/categories/" + missionCategoryName + "/" + this.missionName + ".yml";

        this.notCompleted = MenuParserUtils.getItemStack(missionFilePath, section.getConfigurationSection("icons.not-completed"));
        this.canComplete = MenuParserUtils.getItemStack(missionFilePath, section.getConfigurationSection("icons.can-complete"));
        this.locked = MenuParserUtils.getItemStack(missionFilePath, section.getConfigurationSection("icons.locked"));
        this.completed = MenuParserUtils.getItemStack(missionFilePath, section.getConfigurationSection("icons.completed"));
    }

    private void loadItemRewards(ConfigurationSection section, String path, List<ItemStack> list) {
        if (!section.isConfigurationSection(path)) {
            return;
        }

        for (String key : section.getConfigurationSection(path).getKeys(false)) {
            TemplateItem templateItem = MenuParserUtils.getItemStack("config.yml",
                    section.getConfigurationSection(path + "." + key));

            if (templateItem != null) {
                list.add(templateItem.build());
            }
        }
    }

    public boolean isAutoReward() {
        return autoReward;
    }

    public boolean isIslandMission() {
        return islandMission;
    }

    public List<ItemStack> getItemRewards() {
        return Collections.unmodifiableList(itemRewards);
    }

    public List<String> getCommandRewards() {
        return Collections.unmodifiableList(commandRewards);
    }

    public List<ItemStack> getRepeatItemRewards() {
        return this.hasRepeatRewards ? Collections.unmodifiableList(this.repeatItemRewards) : getItemRewards();
    }

    public List<String> getRepeatCommandRewards() {
        return this.hasRepeatRewards ? Collections.unmodifiableList(this.repeatCommandRewards) : getCommandRewards();
    }

    public int getIndex() {
        return index;
    }

    public String getMissionName() {
        return this.missionName;
    }

    public boolean isDisbandReset() {
        return disbandReset;
    }

    public boolean isLeaveReset() {
        return leaveReset;
    }

    public int getResetAmount() {
        return resetAmount;
    }

    public boolean isResetAfterFinish() {
        return resetAfterFinish;
    }

    public boolean hasLocked() {
        return locked != null;
    }

    public ItemBuilder getCompleted() {
        return (completed == null ? TemplateItem.AIR : completed).getBuilder();
    }

    public ItemBuilder getLocked() {
        return (locked == null ? TemplateItem.AIR : locked).getBuilder();
    }

    public ItemBuilder getCanComplete() {
        return (canComplete == null ? TemplateItem.AIR : canComplete).getBuilder();
    }

    public ItemBuilder getNotCompleted() {
        return (notCompleted == null ? TemplateItem.AIR : notCompleted).getBuilder();
    }

    @Override
    public String toString() {
        return "MissionData{name=" + this.missionName + "}";
    }

}
