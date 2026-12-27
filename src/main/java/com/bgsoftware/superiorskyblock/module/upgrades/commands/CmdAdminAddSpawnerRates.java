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

public class CmdAdminAddSpawnerRates implements IAdminIslandCommand {

    @Override
    public List<String> getAliases() {
        return Collections.singletonList("addspawnerrates");
    }

    @Override
    public String getPermission() {
        return "superior.admin.addspawnerrates";
    }

    @Override
    public String getUsage(java.util.Locale locale) {
        return "admin addspawnerrates <" +
                Message.COMMAND_ARGUMENT_PLAYER_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ISLAND_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ALL_ISLANDS.getMessage(locale) + "> <" +
                Message.COMMAND_ARGUMENT_MULTIPLIER.getMessage(locale) + ">";
    }

    @Override
    public String getDescription(java.util.Locale locale) {
        return Message.COMMAND_DESCRIPTION_ADMIN_ADD_SPAWNER_RATES.getMessage(locale);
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
            double currentMultiplier = island.getSpawnerRatesMultiplier();
            if (currentMultiplier + multiplier < 1) {
                isInvalid = true;
                continue;
            }

            PluginEvent<PluginEventArgs.IslandChangeSpawnerRates> event = PluginEventsFactory.callIslandChangeSpawnerRatesEvent(
                    island, sender, currentMultiplier + multiplier);
            if (!event.isCancelled()) {
                island.setSpawnerRatesMultiplier(event.getArgs().spawnerRates);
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
            Message.CHANGED_SPAWNER_RATES_ALL.send(sender);
        } else if (targetPlayer == null) {
            Message.CHANGED_SPAWNER_RATES_NAME.send(sender, changedIsland.getName());
        } else {
            Message.CHANGED_SPAWNER_RATES.send(sender, PlayerNames.display(targetPlayer));
        }
    }

}
