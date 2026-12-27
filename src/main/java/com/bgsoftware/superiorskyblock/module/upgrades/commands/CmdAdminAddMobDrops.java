package com.bgsoftware.superiorskyblock.module.upgrades.commands;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.commands.IAdminIslandCommand;
import com.bgsoftware.superiorskyblock.commands.arguments.CommandArguments;
import com.bgsoftware.superiorskyblock.commands.arguments.NumberArgument;
import com.bgsoftware.superiorskyblock.core.events.args.PluginEventArgs;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEvent;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.player.PlayerNames;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;

public class CmdAdminAddMobDrops implements IAdminIslandCommand {

    @Override
    public List<String> getAliases() {
        return Collections.singletonList("addmobdrops");
    }

    @Override
    public String getPermission() {
        return "superior.admin.addmobdrops";
    }

    @Override
    public String getUsage(java.util.Locale locale) {
        return "admin addmobdrops <" +
                Message.COMMAND_ARGUMENT_PLAYER_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ISLAND_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ALL_ISLANDS.getMessage(locale) + "> <" +
                Message.COMMAND_ARGUMENT_MULTIPLIER.getMessage(locale) + ">";
    }

    @Override
    public String getDescription(java.util.Locale locale) {
        return Message.COMMAND_DESCRIPTION_ADMIN_ADD_MOB_DROPS.getMessage(locale);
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
        NumberArgument<Double> arguments = CommandArguments.getAdditionalMultiplier(sender, args[3]);

        if (!arguments.isSucceed()) {
            return;
        }

        double multiplier = arguments.getNumber();

        boolean isInvalid = false;
        Island changedIsland = null;
        int islandsChangedCount = 0;

        for (Island island : islands) {
            double currentMultiplier = island.getMobDropsMultiplier();
            if (currentMultiplier + multiplier < 1) {
                isInvalid = true;
                continue;
            }

            PluginEvent<PluginEventArgs.IslandChangeMobDrops> event = PluginEventsFactory.callIslandChangeMobDropsEvent(
                    island, sender, currentMultiplier + multiplier);
            if (!event.isCancelled()) {
                island.setMobDropsMultiplier(event.getArgs().mobDrops);
                changedIsland = island;
                ++islandsChangedCount;
            }
        }

        if (islandsChangedCount <= 0) {
            if (isInvalid) {
                Message.INVALID_MULTIPLIER.send(sender, multiplier);
            }
            return;
        }

        if (islandsChangedCount > 1) {
            Message.CHANGED_MOB_DROPS_ALL.send(sender);
        } else if (targetPlayer == null) {
            Message.CHANGED_MOB_DROPS_NAME.send(sender, changedIsland.getName());
        } else {
            Message.CHANGED_MOB_DROPS.send(sender, PlayerNames.display(targetPlayer));
        }
    }

}
