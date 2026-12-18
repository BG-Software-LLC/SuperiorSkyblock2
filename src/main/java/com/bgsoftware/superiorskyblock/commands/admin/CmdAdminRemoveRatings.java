package com.bgsoftware.superiorskyblock.commands.admin;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.enums.Rating;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.commands.BulkChange;
import com.bgsoftware.superiorskyblock.commands.ChangeResult;
import com.bgsoftware.superiorskyblock.commands.IAdminIslandCommand;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public class CmdAdminRemoveRatings implements IAdminIslandCommand {

    @Override
    public List<String> getAliases() {
        return Arrays.asList("removeratings", "rratings", "rr");
    }

    @Override
    public String getPermission() {
        return "superior.admin.removeratings";
    }

    @Override
    public String getUsage(java.util.Locale locale) {
        return "admin removeratings <" +
                Message.COMMAND_ARGUMENT_PLAYER_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ISLAND_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ALL_ISLANDS.getMessage(locale) + ">";
    }

    @Override
    public String getDescription(java.util.Locale locale) {
        return Message.COMMAND_DESCRIPTION_ADMIN_REMOVE_RATINGS.getMessage(locale);
    }

    @Override
    public int getMinArgs() {
        return 3;
    }

    @Override
    public int getMaxArgs() {
        return 3;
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
        boolean removingAllRatings = targetPlayer == null;
        // When removing the ratings of a player, only the islands that player rated are changed.
        Collection<Island> iterIslands = removingAllRatings ? islands : plugin.getGrid().getIslands().stream()
                .filter(island -> island.getRating(targetPlayer) != Rating.UNKNOWN)
                .collect(Collectors.toList());

        BulkChange<Island> change = BulkChange.ofIslands(iterIslands, island -> {
            if (removingAllRatings)
                return ChangeResult.ifAllowed(PluginEventsFactory.callIslandClearRatingsEvent(island, sender),
                        island, Island::removeRatings);

            return ChangeResult.ifAllowed(PluginEventsFactory.callIslandRemoveRatingEvent(island, sender, targetPlayer),
                    island, targetPlayer, Island::removeRating);
        });

        // The player is not the changed island, so the summary gets the name as a value of the change.
        change.sendSummary(sender, removingAllRatings ? args : new String[]{args[0], args[1], args[2], targetPlayer.getName()});
    }

}
