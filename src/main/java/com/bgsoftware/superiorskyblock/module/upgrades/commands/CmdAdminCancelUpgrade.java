package com.bgsoftware.superiorskyblock.module.upgrades.commands;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.commands.CommandTabCompletes;
import com.bgsoftware.superiorskyblock.commands.IAdminIslandCommand;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.module.upgrades.works.UpgradeWork;
import com.bgsoftware.superiorskyblock.module.upgrades.works.UpgradeWorks;
import com.bgsoftware.superiorskyblock.player.PlayerLocales;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class CmdAdminCancelUpgrade implements IAdminIslandCommand {

    @Override
    public List<String> getAliases() {
        return Collections.singletonList("cancelupgrade");
    }

    @Override
    public String getPermission() {
        return "superior.admin.cancelupgrade";
    }

    @Override
    public String getUsage(java.util.Locale locale) {
        return "admin cancelupgrade <" +
                Message.COMMAND_ARGUMENT_PLAYER_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ISLAND_NAME.getMessage(locale) + "> <" +
                Message.COMMAND_ARGUMENT_UPGRADE_NAME.getMessage(locale) + "> <refund/norefund>";
    }

    @Override
    public String getDescription(java.util.Locale locale) {
        return Message.COMMAND_DESCRIPTION_ADMIN_CANCEL_UPGRADE.getMessage(locale);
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
        boolean refund = args[4].equalsIgnoreCase("refund");

        // The admin always decides, so a typo must not cancel anything.
        if (!refund && !args[4].equalsIgnoreCase("norefund")) {
            Message.COMMAND_USAGE.send(sender, plugin.getCommands().getLabel() + " " + getUsage(PlayerLocales.getLocale(sender)));
            return;
        }

        UpgradeWorks works = BuiltinModules.UPGRADES.getWorks();

        if (works.cancel(island, args[3], refund)) {
            Message.UPGRADE_WORKS_CHANGED.send(sender, works.getDisplayName(args[3]));
        } else {
            Message.UPGRADE_WORKS_NONE.send(sender, args[3], getActiveUpgrades(island));
        }
    }

    static String getActiveUpgrades(Island island) {
        List<UpgradeWork> islandWorks = BuiltinModules.UPGRADES.getWorks().getWorks(island);
        return islandWorks.isEmpty() ? "-" : islandWorks.stream().map(UpgradeWork::getUpgrade).collect(Collectors.joining(", "));
    }

    static List<String> completeActiveUpgrades(Island island, String argument) {
        return CommandTabCompletes.getCustomComplete(argument, BuiltinModules.UPGRADES.getWorks().getWorks(island).stream()
                .map(UpgradeWork::getUpgrade).collect(Collectors.toList()));
    }

    @Override
    public List<String> adminTabComplete(SuperiorSkyblockPlugin plugin, CommandSender sender, Island island, String[] args) {
        switch (args.length) {
            case 4:
                return completeActiveUpgrades(island, args[3]);
            case 5:
                return CommandTabCompletes.getCustomComplete(args[4], "refund", "norefund");
            default:
                return Collections.emptyList();
        }
    }

}
