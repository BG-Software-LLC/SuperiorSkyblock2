package com.bgsoftware.superiorskyblock.external.profiles;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.commands.CommandTabCompletes;
import com.bgsoftware.superiorskyblock.commands.ISuperiorCommand;
import com.bgsoftware.superiorskyblock.commands.arguments.CommandArguments;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.player.PlayerLocales;
import fr.novadev.novaprofil.api.Profile;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

public class CmdAdminProfile implements ISuperiorCommand {

    private static final String PURGE_PERMISSION = "superior.admin.profile.purge";

    private final ProfilesProvider_NovaProfil profilesProvider;
    private final IslandArchives archives;

    CmdAdminProfile(ProfilesProvider_NovaProfil profilesProvider, IslandArchives archives) {
        this.profilesProvider = profilesProvider;
        this.archives = archives;
    }

    @Override
    public List<String> getAliases() {
        return Collections.singletonList("profile");
    }

    @Override
    public String getPermission() {
        return "superior.admin.profile";
    }

    @Override
    public String getUsage(Locale locale) {
        return "admin profile <" + Message.COMMAND_ARGUMENT_PLAYER_NAME.getMessage(locale) + "/purge> [confirm]";
    }

    @Override
    public String getDescription(Locale locale) {
        return Message.COMMAND_DESCRIPTION_ADMIN_PROFILE.getMessage(locale);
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
    public void execute(SuperiorSkyblockPlugin plugin, CommandSender sender, String[] args) {
        if (args[2].equalsIgnoreCase("purge")) {
            if (!sender.hasPermission(PURGE_PERMISSION)) {
                Message.NO_COMMAND_PERMISSION.send(sender, PlayerLocales.getLocale(sender), PURGE_PERMISSION);
                return;
            }

            boolean confirmed = args.length == 4 && args[3].equalsIgnoreCase("confirm");
            int purgedFiles = this.archives.purge(confirmed);
            (confirmed ? Message.ADMIN_PROFILE_PURGED : Message.ADMIN_PROFILE_PURGE_CONFIRM).send(sender, purgedFiles);
            return;
        }

        SuperiorPlayer targetPlayer = CommandArguments.getPlayer(plugin, sender, args[2]);
        if (targetPlayer == null)
            return;

        Profile profile = this.profilesProvider.getProfile(targetPlayer.getUniqueId());
        Island island = targetPlayer.getIsland();

        Message.ADMIN_PROFILE_INFO.send(sender,
                targetPlayer.getName(),
                profile == null ? "-" : profile.getName(),
                targetPlayer.getUniqueId(),
                this.profilesProvider.getAccount(targetPlayer.getUniqueId()),
                profile == null ? "-" : profile.getState(),
                profile == null ? "-" : Formatters.DATE_FORMATTER.format(new Date(profile.getCreatedAt())),
                island == null ? "-" : island.getUniqueId());
    }

    @Override
    public List<String> tabComplete(SuperiorSkyblockPlugin plugin, CommandSender sender, String[] args) {
        if (args.length != 3)
            return Collections.emptyList();

        List<String> tabArguments = new LinkedList<>(CommandTabCompletes.getOnlinePlayers(plugin, args[2], false));
        if (sender.hasPermission(PURGE_PERMISSION))
            tabArguments.addAll(CommandTabCompletes.getCustomComplete(args[2], "purge"));
        return tabArguments;
    }

}
