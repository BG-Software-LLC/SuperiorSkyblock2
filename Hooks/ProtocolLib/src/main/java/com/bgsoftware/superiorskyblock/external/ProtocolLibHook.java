package com.bgsoftware.superiorskyblock.external;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.player.PlayerLocales;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;

import java.util.Locale;
import java.util.UUID;

public class ProtocolLibHook {

    private static SuperiorSkyblockPlugin plugin;

    public static void register(SuperiorSkyblockPlugin plugin) {
        ProtocolLibHook.plugin = plugin;
        ProtocolManager protocolManager = ProtocolLibrary.getProtocolManager();
        protocolManager.addPacketListener(new ChangePlayerLanguageListener(plugin));
    }

    private static class ChangePlayerLanguageListener extends PacketAdapter {

        private ChangePlayerLanguageListener(SuperiorSkyblockPlugin plugin) {
            super(plugin, PacketType.Play.Client.SETTINGS);
        }

        @Override
        public void onPacketReceiving(PacketEvent event) {
            if (!ProtocolLibHook.plugin.getSettings().isAutoLanguageDetection() || event.getPlayer() == null ||
                    event.isPlayerTemporary())
                return;

            PacketContainer packetContainer = event.getPacket();
            Locale newPlayerLocale;

            try {
                newPlayerLocale = PlayerLocales.getLocale(packetContainer.getStrings().read(0));
            } catch (Throwable error) {
                return;
            }

            SuperiorPlayer superiorPlayer = getActivePlayer(event.getPlayer().getUniqueId());
            if (superiorPlayer != null && PlayerLocales.isValidLocale(newPlayerLocale) &&
                    !superiorPlayer.getUserLocale().equals(newPlayerLocale)) {
                if (PluginEventsFactory.callPlayerChangeLanguageEvent(superiorPlayer, newPlayerLocale))
                    superiorPlayer.setUserLocale(newPlayerLocale);
            }
        }

        private static SuperiorPlayer getActivePlayer(UUID accountUUID) {
            UUID playerUUID = ProtocolLibHook.plugin.getProviders().getProfilesProvider().getActiveProfile(accountUUID);
            return playerUUID == null ? null : ProtocolLibHook.plugin.getPlayers().getPlayersContainer().getSuperiorPlayer(playerUUID);
        }

    }

}
