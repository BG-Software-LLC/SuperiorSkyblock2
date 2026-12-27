package com.bgsoftware.superiorskyblock.player;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;

/**
 * When profiles are enabled, all the profiles of an account have the same name.
 */
public class PlayerNames {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    private PlayerNames() {

    }

    /**
     * The name to show to players.
     */
    public static String display(SuperiorPlayer superiorPlayer) {
        String profileName = getProfileName(superiorPlayer);
        return profileName == null ? superiorPlayer.getName() : plugin.getSettings().getProfiles().getDisplayFormat()
                .replace("{player}", superiorPlayer.getName()).replace("{profile}", profileName);
    }

    /**
     * The name to use as an argument of our commands. See PlayersManagerImpl#getSuperiorPlayer(String).
     */
    public static String argument(SuperiorPlayer superiorPlayer) {
        String profileName = getProfileName(superiorPlayer);
        if (profileName == null)
            return superiorPlayer.getName();

        // Arguments of commands can't have spaces.
        return profileName.indexOf(' ') >= 0 ? superiorPlayer.getUniqueId().toString() : superiorPlayer.getName() + ":" + profileName;
    }

    public static String placeholder(SuperiorPlayer superiorPlayer) {
        return plugin.getSettings().getProfiles().isDisplayInPlaceholders() ? display(superiorPlayer) : superiorPlayer.getName();
    }

    private static String getProfileName(SuperiorPlayer superiorPlayer) {
        return plugin.getProviders().getProfilesProvider().getProfileName(superiorPlayer.getUniqueId());
    }

}
