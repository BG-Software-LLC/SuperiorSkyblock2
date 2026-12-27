package com.bgsoftware.superiorskyblock.module.upgrades.commands;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.commands.CommandTabCompletes;
import com.bgsoftware.superiorskyblock.commands.IAdminIslandCommand;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.module.upgrades.works.LevelRequirements;
import com.bgsoftware.superiorskyblock.module.upgrades.works.UpgradeWorks;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;

public class CmdAdminSpeedUpgrade implements IAdminIslandCommand {

    @Override
    public List<String> getAliases() {
        return Collections.singletonList("speedupgrade");
    }

    @Override
    public String getPermission() {
        return "superior.admin.speedupgrade";
    }

    @Override
    public String getUsage(java.util.Locale locale) {
        return "admin speedupgrade <" +
                Message.COMMAND_ARGUMENT_PLAYER_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ISLAND_NAME.getMessage(locale) + "> <" +
                Message.COMMAND_ARGUMENT_UPGRADE_NAME.getMessage(locale) + "> <30m/6h/2d/finish>";
    }

    @Override
    public String getDescription(java.util.Locale locale) {
        return Message.COMMAND_DESCRIPTION_ADMIN_SPEED_UPGRADE.getMessage(locale);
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
        return false;
    }

    @Override
    public void execute(SuperiorSkyblockPlugin plugin, CommandSender sender, @Nullable SuperiorPlayer targetPlayer, Island island, String[] args) {
        long time = args[4].equalsIgnoreCase("finish") ? Long.MAX_VALUE : LevelRequirements.parseDuration(args[4]);

        if (time <= 0) {
            Message.INVALID_DURATION.send(sender, args[4]);
            return;
        }

        UpgradeWorks works = BuiltinModules.UPGRADES.getWorks();

        if (works.speedUp(island, args[3], time)) {
            Message.UPGRADE_WORKS_CHANGED.send(sender, works.getDisplayName(args[3]));
        } else {
            Message.UPGRADE_WORKS_NONE.send(sender, args[3], CmdAdminCancelUpgrade.getActiveUpgrades(island));
        }
    }

    @Override
    public List<String> adminTabComplete(SuperiorSkyblockPlugin plugin, CommandSender sender, Island island, String[] args) {
        switch (args.length) {
            case 4:
                return CmdAdminCancelUpgrade.completeActiveUpgrades(island, args[3]);
            case 5:
                return CommandTabCompletes.getCustomComplete(args[4], "30m", "1h", "6h", "1d", "finish");
            default:
                return Collections.emptyList();
        }
    }

}
