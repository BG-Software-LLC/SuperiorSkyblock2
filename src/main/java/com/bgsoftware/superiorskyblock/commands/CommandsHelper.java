package com.bgsoftware.superiorskyblock.commands;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.commands.SuperiorCommand;
import com.bgsoftware.superiorskyblock.core.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class CommandsHelper {

    private CommandsHelper() {

    }

    public static boolean shouldDisplayCommandForPlayer(SuperiorCommand superiorCommand, CommandSender executor) {
        return superiorCommand.displayCommand() && hasCommandAccess(superiorCommand, executor);
    }

    public static boolean hasCommandAccess(SuperiorCommand superiorCommand, CommandSender executor) {
        String permission = superiorCommand.getPermission();
        return Text.isBlank(permission) || executor.hasPermission(permission);
    }

    public static void unregisterCommand(CommandMap commandMap, @Nullable Map<String, Command> knownCommands,
                                         Command command) {
        if (knownCommands != null) {
            // The labels are collected first, as not all implementations of the map support removing
            // entries while iterating them (Paper backs it with the brigadier dispatcher).
            List<String> commandLabels = new LinkedList<>();
            for (Map.Entry<String, Command> entry : knownCommands.entrySet()) {
                if (entry.getValue() == command)
                    commandLabels.add(entry.getKey());
            }

            commandLabels.forEach(knownCommands::remove);
        }

        command.unregister(commandMap);
    }

}
