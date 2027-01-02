package com.bgsoftware.superiorskyblock.module.upgrades.commands;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.commands.BulkChange;
import com.bgsoftware.superiorskyblock.commands.ChangeResult;
import com.bgsoftware.superiorskyblock.commands.CommandTabCompletes;
import com.bgsoftware.superiorskyblock.commands.IAdminIslandCommand;
import com.bgsoftware.superiorskyblock.commands.arguments.CommandArguments;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.island.upgrade.IslandUpgradeConstants;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class CmdAdminRemoveBlockCategoryLimit implements IAdminIslandCommand {

    @Override
    public List<String> getAliases() {
        return Arrays.asList("removeblockcategorylimit", "remblockcategorylimit");
    }

    @Override
    public String getPermission() {
        return "superior.admin.removeblockcategorylimit";
    }

    @Override
    public String getUsage(java.util.Locale locale) {
        return "admin removeblockcategorylimit <" +
                Message.COMMAND_ARGUMENT_PLAYER_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ISLAND_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ALL_ISLANDS.getMessage(locale) + "> <" +
                Message.COMMAND_ARGUMENT_BLOCK_CATEGORY.getMessage(locale) + ">";
    }

    @Override
    public String getDescription(java.util.Locale locale) {
        return Message.COMMAND_DESCRIPTION_ADMIN_REMOVE_BLOCK_CATEGORY_LIMIT.getMessage(locale);
    }

    @Override
    public int getMinArgs() {
        return 4;
    }

    @Override
    public int getMaxArgs() {
        return 4;
    }

    @Override
    public boolean canBeExecutedByConsole() {
        return true;
    }

    @Override
    public boolean supportMultipleIslands() {
        return true;
    }

    @Override
    public void execute(SuperiorSkyblockPlugin plugin, CommandSender sender, @Nullable SuperiorPlayer targetPlayer, List<Island> islands, String[] args) {
        KeyCategory blockCategory = CommandArguments.getBlockCategory(plugin, sender, args[3]);
        if (blockCategory == null) {
            return;
        }

        BulkChange<Island> change = BulkChange.ofIslands(islands, island -> {
            if (island.getBlockCategoryLimitRaw(blockCategory) == IslandUpgradeConstants.SYNCED_VALUE) {
                return ChangeResult.APPLIED;
            }

            return ChangeResult.ifAllowed(PluginEventsFactory.callIslandRemoveBlockCategoryLimitEvent(island, sender, blockCategory),
                    island, blockCategory, Island::removeBlockCategoryLimit);
        });

        change.sendSummary(sender, args);
    }

    @Override
    public List<String> adminTabComplete(SuperiorSkyblockPlugin plugin, CommandSender sender, @Nullable Island island, String[] args) {
        return args.length == 4 ? CommandTabCompletes.getBlockCategories(plugin, args[3]) : Collections.emptyList();
    }

}
