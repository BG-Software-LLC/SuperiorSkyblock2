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
import com.bgsoftware.superiorskyblock.commands.arguments.NumberArgument;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.island.upgrade.IslandUpgradeConstants;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;

public class CmdAdminAddEntityCategoryLimit implements IAdminIslandCommand {

    @Override
    public List<String> getAliases() {
        return Collections.singletonList("addentitycategorylimit");
    }

    @Override
    public String getPermission() {
        return "superior.admin.addentitycategorylimit";
    }

    @Override
    public String getUsage(java.util.Locale locale) {
        return "admin addentitycategorylimit <" +
                Message.COMMAND_ARGUMENT_PLAYER_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ISLAND_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ALL_ISLANDS.getMessage(locale) + "> <" +
                Message.COMMAND_ARGUMENT_ENTITY_CATEGORY.getMessage(locale) + "> <" +
                Message.COMMAND_ARGUMENT_LIMIT.getMessage(locale) + ">";
    }

    @Override
    public String getDescription(java.util.Locale locale) {
        return Message.COMMAND_DESCRIPTION_ADMIN_ADD_ENTITY_CATEGORY_LIMIT.getMessage(locale);
    }

    @Override
    public int getMinArgs() {
        return 5;
    }

    @Override
    public int getMaxArgs() {
        return 5;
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
        KeyCategory entityCategory = CommandArguments.getEntityCategory(plugin, sender, args[3]);
        if (entityCategory == null) {
            return;
        }

        NumberArgument<Integer> arguments = CommandArguments.getAdditionalLimit(sender, args[4]);
        if (!arguments.isSucceed()) {
            return;
        }

        int limit = arguments.getNumber();

        BulkChange<Island> change = BulkChange.ofIslands(islands, island -> {
            int currentLimit = island.getEntityCategoryLimit(entityCategory);
            if (currentLimit <= IslandUpgradeConstants.NO_LIMIT_VALUE) {
                return ChangeResult.UNLIMITED;
            }

            int newLimit = currentLimit + limit;

            if (newLimit < 0) {
                return ChangeResult.BELOW_MINIMUM;
            }

            return ChangeResult.ifAllowed(PluginEventsFactory.callIslandChangeEntityCategoryLimitEvent(island, sender, entityCategory, newLimit),
                    eventArgs -> eventArgs.island.setEntityCategoryLimit(eventArgs.entityCategory, eventArgs.entityCategoryLimit));
        });

        change.sendSummary(sender, args);
    }

    @Override
    public List<String> adminTabComplete(SuperiorSkyblockPlugin plugin, CommandSender sender, @Nullable Island island, String[] args) {
        return args.length == 4 ? CommandTabCompletes.getEntityCategories(plugin, args[3]) : Collections.emptyList();
    }

}
