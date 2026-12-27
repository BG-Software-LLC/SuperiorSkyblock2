package com.bgsoftware.superiorskyblock.module.bank.commands;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.bank.BankTransaction;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.commands.IAdminIslandCommand;
import com.bgsoftware.superiorskyblock.commands.arguments.CommandArguments;
import com.bgsoftware.superiorskyblock.commands.arguments.NumberArgument;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.player.PlayerNames;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;

public class CmdAdminBankLogs implements IAdminIslandCommand {

    private static final int LOGS_PER_PAGE = 10;

    @Override
    public List<String> getAliases() {
        return Collections.singletonList("banklogs");
    }

    @Override
    public String getPermission() {
        return "superior.admin.banklogs";
    }

    @Override
    public String getUsage(java.util.Locale locale) {
        return "admin banklogs <" +
                Message.COMMAND_ARGUMENT_PLAYER_NAME.getMessage(locale) + "/" +
                Message.COMMAND_ARGUMENT_ISLAND_NAME.getMessage(locale) + "> [" +
                Message.COMMAND_ARGUMENT_PAGE.getMessage(locale) + "]";
    }

    @Override
    public String getDescription(java.util.Locale locale) {
        return Message.COMMAND_DESCRIPTION_ADMIN_BANK_LOGS.getMessage(locale);
    }

    @Override
    public int getMinArgs() {
        return 3;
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
        return false;
    }

    @Override
    public void execute(SuperiorSkyblockPlugin plugin, CommandSender sender, @Nullable SuperiorPlayer targetPlayer, Island island, String[] args) {
        int page = 1;

        if (args.length == 4) {
            NumberArgument<Integer> pageArgument = CommandArguments.getPage(sender, args[3]);

            if (!pageArgument.isSucceed())
                return;

            page = pageArgument.getNumber();
        }

        // Sorted from the oldest to the newest.
        List<BankTransaction> transactions = island.getIslandBank().getAllTransactions();
        String ownerName = PlayerNames.display(island.getOwner());

        if (transactions.isEmpty()) {
            Message.BANK_LOGS_EMPTY.send(sender, ownerName);
            return;
        }

        int lastPage = (transactions.size() + LOGS_PER_PAGE - 1) / LOGS_PER_PAGE;

        if (page <= 0 || page > lastPage) {
            Message.INVALID_PAGE.send(sender, page);
            return;
        }

        Message.BANK_LOGS_HEADER.send(sender, ownerName, island.getUniqueId(), page, lastPage);

        int newestIndex = transactions.size() - 1 - (page - 1) * LOGS_PER_PAGE;
        for (int i = newestIndex; i >= 0 && i > newestIndex - LOGS_PER_PAGE; --i) {
            BankTransaction transaction = transactions.get(i);
            Message.BANK_LOGS_LINE.send(sender,
                    transaction.getPosition(),
                    transaction.getDate(),
                    transaction.getPlayer() == null ? "Console" : plugin.getPlayers().getSuperiorPlayer(transaction.getPlayer()).getName(),
                    Formatters.CAPITALIZED_FORMATTER.format(transaction.getAction().name()),
                    Formatters.NUMBER_FORMATTER.format(transaction.getAmount()),
                    transaction.getFailureReason());
        }
    }

}
