package com.bgsoftware.superiorskyblock.module.bank.commands;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.commands.CommandTabCompletes;
import com.bgsoftware.superiorskyblock.commands.IAdminIslandCommand;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.player.PlayerNames;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class CmdAdminSetBankTier implements IAdminIslandCommand {

    @Override
    public List<String> getAliases() {
        return Collections.singletonList("setbanktier");
    }

    @Override
    public String getPermission() {
        return "superior.admin.setbanktier";
    }

    @Override
    public String getUsage(java.util.Locale locale) {
        return "admin setbanktier <" +
                Message.COMMAND_ARGUMENT_PLAYER_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ISLAND_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ALL_ISLANDS.getMessage(locale) + "> <" +
                Message.COMMAND_ARGUMENT_TIER.getMessage(locale) + ">";
    }

    @Override
    public String getDescription(java.util.Locale locale) {
        return Message.COMMAND_DESCRIPTION_ADMIN_SET_BANK_TIER.getMessage(locale);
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
        Set<String> tierIds = BuiltinModules.BANK.getConfiguration().getTierIds();

        if (!tierIds.contains(args[3])) {
            Message.INVALID_BANK_TIER.send(sender, args[3], String.join(", ", tierIds));
            return;
        }

        for (Island island : islands) {
            island.getIslandBank().setTier(args[3]);
            plugin.getMenus().refreshIslandBank(island);
        }

        if (islands.size() > 1) {
            Message.CHANGED_BANK_TIER_ALL.send(sender, args[3]);
        } else if (targetPlayer == null) {
            Message.CHANGED_BANK_TIER_NAME.send(sender, islands.get(0).getName(), args[3]);
        } else {
            Message.CHANGED_BANK_TIER.send(sender, PlayerNames.display(targetPlayer), args[3]);
        }
    }

    @Override
    public List<String> adminTabComplete(SuperiorSkyblockPlugin plugin, CommandSender sender, Island island, String[] args) {
        return args.length != 4 ? Collections.emptyList() :
                CommandTabCompletes.getCustomComplete(args[3], BuiltinModules.BANK.getConfiguration().getTierIds());
    }

}
