package com.bgsoftware.superiorskyblock.module.upgrades.commands;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.commands.IAdminPlayerCommand;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;

/**
 * Opens the upgrades for a player. Every NPC plugin that can run console commands can use it.
 */
public class CmdAdminOpenUpgrades implements IAdminPlayerCommand {

    @Override
    public List<String> getAliases() {
        return Collections.singletonList("openupgrades");
    }

    @Override
    public String getPermission() {
        return "superior.admin.openupgrades";
    }

    @Override
    public String getUsage(java.util.Locale locale) {
        return "admin openupgrades <" + Message.COMMAND_ARGUMENT_PLAYER_NAME.getMessage(locale) + ">";
    }

    @Override
    public String getDescription(java.util.Locale locale) {
        return Message.COMMAND_DESCRIPTION_ADMIN_OPEN_UPGRADES.getMessage(locale);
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
    public boolean supportMultiplePlayers() {
        return false;
    }

    @Override
    public void execute(SuperiorSkyblockPlugin plugin, CommandSender sender, SuperiorPlayer targetPlayer, String[] args) {
        if (!targetPlayer.isOnline()) {
            Message.PLAYER_NOT_ONLINE.send(sender);
            return;
        }

        Island island = targetPlayer.getIsland();

        // The player clicked on the NPC, so they are the one to tell.
        if (island == null) {
            Message.INVALID_ISLAND.send(targetPlayer);
            return;
        }

        plugin.getMenus().openUpgrades(targetPlayer, null, island);
    }

}
