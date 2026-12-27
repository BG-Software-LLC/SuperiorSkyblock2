package com.bgsoftware.superiorskyblock.commands;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.enums.BorderColor;
import com.bgsoftware.superiorskyblock.api.enums.Rating;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.island.IslandFlag;
import com.bgsoftware.superiorskyblock.api.island.IslandPrivilege;
import com.bgsoftware.superiorskyblock.api.island.PlayerRole;
import com.bgsoftware.superiorskyblock.api.missions.Mission;
import com.bgsoftware.superiorskyblock.api.missions.MissionCategory;
import com.bgsoftware.superiorskyblock.api.modules.PluginModule;
import com.bgsoftware.superiorskyblock.api.upgrades.Upgrade;
import com.bgsoftware.superiorskyblock.api.world.Dimension;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.Materials;
import com.bgsoftware.superiorskyblock.core.SequentialListBuilder;
import com.bgsoftware.superiorskyblock.core.menu.MenuIdentifiers;
import com.bgsoftware.superiorskyblock.nms.NMSAlgorithms;
import com.bgsoftware.superiorskyblock.player.PlayerNames;
import com.bgsoftware.superiorskyblock.player.SuperiorNPCPlayer;
import com.bgsoftware.superiorskyblock.world.BukkitEntities;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class CommandTabCompletes {

    private CommandTabCompletes() {

    }

    public static List<String> getPlayerIslandsExceptSender(SuperiorSkyblockPlugin plugin, CommandSender sender, String argument, boolean hideVanish) {
        return getPlayerIslandsExceptSender(plugin, sender, argument, hideVanish, (onlinePlayer, onlineIsland) -> true);
    }

    public static List<String> getPlayerIslandsExceptSender(SuperiorSkyblockPlugin plugin, CommandSender sender,
                                                            String argument, boolean hideVanish,
                                                            BiPredicate<SuperiorPlayer, Island> islandPredicate) {
        SuperiorPlayer superiorPlayer = sender instanceof Player ? plugin.getPlayers().getSuperiorPlayer(sender) : null;
        Island island = superiorPlayer == null ? null : superiorPlayer.getIsland();
        return getOnlinePlayersAndIslands(plugin, argument, hideVanish, (onlinePlayer, onlineIsland) ->
                onlineIsland != null && (superiorPlayer == null || island == null || !island.equals(onlineIsland)) &&
                        islandPredicate.test(onlinePlayer, onlineIsland));
    }

    public static List<String> getIslandMembersWithLowerRole(Island island, String argument, PlayerRole maxRole) {
        return getIslandMembers(island, argument, islandMember -> islandMember.getPlayerRole().isLessThan(maxRole));
    }

    public static List<String> getIslandMembers(Island island, String argument, Predicate<SuperiorPlayer> predicate) {
        return getPlayers(island.getIslandMembers(false), argument, predicate);
    }

    public static List<String> getIslandMembers(Island island, String argument) {
        return getPlayers(island.getIslandMembers(false), argument);
    }

    public static List<String> getOnlinePlayersWithIsland(SuperiorSkyblockPlugin plugin, String argument, boolean hideVanished,
                                                          Predicate<SuperiorPlayer> predicate) {
        return getOnlinePlayers(plugin, argument, hideVanished, (onlinePlayer) ->
                onlinePlayer != null && onlinePlayer.hasIsland() && predicate.test(onlinePlayer));
    }

    public static List<String> getOnlinePlayers(SuperiorSkyblockPlugin plugin, String argument, boolean hideVanish) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<SuperiorPlayer>()
                .filter(onlinePlayer -> (!hideVanish || onlinePlayer.isShownAsOnline()) &&
                        onlinePlayer.getName().toLowerCase(Locale.ENGLISH).contains(lowerArgument))
                .map(getOnlineSuperiorPlayers(plugin), SuperiorPlayer::getName);
    }

    public static List<String> getOnlinePlayers(SuperiorSkyblockPlugin plugin, String argument, boolean hideVanish, Predicate<SuperiorPlayer> predicate) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<SuperiorPlayer>()
                .filter(onlinePlayer -> (!hideVanish || onlinePlayer.isShownAsOnline()) &&
                        predicate.test(onlinePlayer) && onlinePlayer.getName().toLowerCase(Locale.ENGLISH).contains(lowerArgument))
                .map(getOnlineSuperiorPlayers(plugin), SuperiorPlayer::getName);
    }

    public static List<String> getOnlinePlayersAndIslands(SuperiorSkyblockPlugin plugin, String argument, boolean hideVanish,
                                                          @Nullable BiPredicate<SuperiorPlayer, Island> predicate) {
        List<String> tabArguments = new LinkedList<>();
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);

        for (Player player : Bukkit.getOnlinePlayers()) {
            SuperiorPlayer onlinePlayer = plugin.getPlayers().getSuperiorPlayer(player);
            if (!(onlinePlayer instanceof SuperiorNPCPlayer) && (!hideVanish || onlinePlayer.isShownAsOnline())) {
                Island onlineIsland = onlinePlayer.getIsland();
                if (onlineIsland != null && (predicate == null || predicate.test(onlinePlayer, onlineIsland))) {
                    if (onlinePlayer.getName().toLowerCase(Locale.ENGLISH).contains(lowerArgument))
                        tabArguments.add(onlinePlayer.getName());
                    if (onlineIsland.getStrippedName().toLowerCase(Locale.ENGLISH).contains(lowerArgument))
                        tabArguments.add(onlineIsland.getStrippedName());
                }
            }
        }

        return Collections.unmodifiableList(tabArguments);
    }

    public static List<String> getOnlinePlayersAndMultipleIslands(SuperiorSkyblockPlugin plugin, String argument, boolean hideVanish,
                                                          @Nullable BiPredicate<SuperiorPlayer, Island> predicate) {
        List<String> onlinePlayersAndIslands = getOnlinePlayersAndIslands(plugin, argument, hideVanish, predicate);

        if (!"*".contains(argument) || !hasMatchingIsland(plugin, predicate))
            return onlinePlayersAndIslands;

        // Same order as IAdminIslandCommand#tabComplete: "*" comes first.
        List<String> tabArguments = new LinkedList<>();
        tabArguments.add("*");
        tabArguments.addAll(onlinePlayersAndIslands);

        return Collections.unmodifiableList(tabArguments);
    }

    private static boolean hasMatchingIsland(SuperiorSkyblockPlugin plugin, @Nullable BiPredicate<SuperiorPlayer, Island> predicate) {
        if (predicate == null)
            return !plugin.getGrid().getIslands().isEmpty();

        for (Island island : plugin.getGrid().getIslands()) {
            if (predicate.test(island.getOwner(), island))
                return true;
        }

        return false;
    }

    public static List<String> getIslandWarps(Island island, String argument) {
        return filterByArgument(island.getIslandWarps().keySet(), argument.toLowerCase(Locale.ENGLISH));
    }

    public static List<String> getIslandVisitors(Island island, String argument, boolean hideVanish) {
        return getPlayers(island.getIslandVisitors(!hideVanish), argument);
    }

    public static List<String> getCustomComplete(String argument, String... tabVariables) {
        return getCustomComplete(argument, Arrays.asList(tabVariables));
    }

    public static List<String> getCustomComplete(String argument, Collection<String> tabVariables) {
        return filterByArgument(tabVariables, argument.toLowerCase(Locale.ENGLISH));
    }

    public static List<String> getCustomComplete(String argument, Predicate<String> predicate, String... tabVariables) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>()
                .filter(var -> var.contains(lowerArgument) && predicate.test(var))
                .build(Arrays.asList(tabVariables));
    }

    public static List<String> getCustomComplete(String argument, IntStream tabVariables) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>()
                .filter(var -> var.contains(lowerArgument))
                .build(tabVariables.mapToObj(i -> i + ""));
    }

    public static List<String> getSchematics(SuperiorSkyblockPlugin plugin, String argument) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>()
                .filter(schematic -> !plugin.getSchematics().isDimensionSchematic(schematic)
                        && schematic.toLowerCase(Locale.ENGLISH).contains(lowerArgument))
                .build(plugin.getSchematics().getSchematics());
    }

    public static List<String> getIslandBannedPlayers(Island island, String argument) {
        return getPlayers(island.getBannedPlayers(), argument);
    }

    public static List<String> getUpgrades(SuperiorSkyblockPlugin plugin, String argument) {
        return filterByArgument(plugin.getUpgrades().getUpgrades(), Upgrade::getName, argument.toLowerCase(Locale.ENGLISH));
    }

    public static List<String> getPlayerRoles(SuperiorSkyblockPlugin plugin, String argument, Predicate<PlayerRole> predicate) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<PlayerRole>()
                .filter(playerRole -> (predicate == null || predicate.test(playerRole)) &&
                        playerRole.toString().toLowerCase(Locale.ENGLISH).contains(lowerArgument))
                .map(plugin.getRoles().getRoles(), PlayerRole::getName);
    }

    public static List<String> getMaterials(String argument) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>().build(Materials.getBlocksNonLegacy().stream()
                .filter(material -> material.isBlock() && !Materials.isLegacy(material))
                .map(material -> material.name().toLowerCase(Locale.ENGLISH))
                .filter(materialName -> materialName.contains(lowerArgument)));
    }

    public static List<String> getPotionEffects(String argument) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<PotionEffectType>()
                .filter(potionEffectType -> {
                    try {
                        return potionEffectType != null && potionEffectType.getName().toLowerCase(Locale.ENGLISH).contains(lowerArgument);
                    } catch (Exception ex) {
                        return false;
                    }
                })
                .map(PotionEffectType.values(), potionEffectType -> {
                    String name = potionEffectType.getName();
                    if (name.startsWith("minecraft:")) {
                        name = name.substring("minecraft:".length()).toLowerCase(Locale.ENGLISH);
                    } else {
                        name = name.toLowerCase(Locale.ENGLISH);
                    }
                    return name;
                });
    }

    public static List<String> getEntityCategories(SuperiorSkyblockPlugin plugin, String argument) {
        return getCategories(plugin.getSettings().getEntityCategoriesMapping().getCategories(), argument);
    }

    public static List<String> getBlockCategories(SuperiorSkyblockPlugin plugin, String argument) {
        return getCategories(plugin.getSettings().getBlockCategoriesMapping().getCategories(), argument);
    }

    private static List<String> getCategories(List<KeyCategory> categories, String argument) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>().build(categories.stream()
                .map(category -> category.getName().toLowerCase(Locale.ENGLISH))
                .filter(categoryName -> categoryName.contains(lowerArgument)));
    }

    public static List<String> getEntitiesForLimit(String argument) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>().build(Stream.of(EntityType.values())
                .filter(BukkitEntities::canHaveLimit)
                .map(entityType -> entityType.name().toLowerCase(Locale.ENGLISH))
                .filter(entityTypeName -> entityTypeName.contains(lowerArgument)));
    }

    public static List<String> getMaterialsForGenerators(String argument) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>().build(Materials.getSolids().stream()
                .map(material -> material.name().toLowerCase(Locale.ENGLISH))
                .filter(materialName -> materialName.contains(lowerArgument)));
    }

    public static List<String> getMissions(SuperiorSkyblockPlugin plugin, String argument, Predicate<Mission<?>> predicate) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>().build(plugin.getMissions().getAllMissions().stream()
                .filter(mission -> predicate.test(mission) &&
                        mission.getName().toLowerCase(Locale.ENGLISH).contains(lowerArgument))
                .map(mission -> mission.getName().toLowerCase(Locale.ENGLISH)));
    }

    public static List<String> getMissionCategories(SuperiorSkyblockPlugin plugin, String argument, Predicate<MissionCategory> predicate) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>().build(plugin.getMissions().getMissionCategories().stream()
                .filter(category -> predicate.test(category) &&
                        category.getName().toLowerCase(Locale.ENGLISH).contains(lowerArgument))
                .map(category -> category.getName().toLowerCase(Locale.ENGLISH)));
    }

    public static List<String> getCustomMenus(SuperiorSkyblockPlugin plugin, String argument) {
        return filterByArgument(plugin.getMenus().getCustomMenus().values(), menu ->
                        menu.getIdentifier().substring(MenuIdentifiers.MENU_CUSTOM_PREFIX.length()),
                argument.toLowerCase(Locale.ENGLISH));
    }

    public static List<String> getBiomes(SuperiorSkyblockPlugin plugin, String argument) {
        NMSAlgorithms.EnumBridge<Biome> biomeEnumBridge = plugin.getNMSAlgorithms().getBiomeBridge();
        return filterByArgument(biomeEnumBridge.getValues(), biomeEnumBridge::getName, argument.toLowerCase(Locale.ENGLISH));
    }

    public static List<String> getWorlds(String argument) {
        return filterByArgument(Bukkit.getWorlds(), World::getName, argument.toLowerCase(Locale.ENGLISH));
    }

    public static List<String> getIslandPrivileges(String argument) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>()
                .filter(name -> name.contains(lowerArgument))
                .build(IslandPrivilege.values(), islandPrivilege -> islandPrivilege.getName().toLowerCase(Locale.ENGLISH));
    }

    public static List<String> getRatedPlayers(SuperiorSkyblockPlugin plugin, Island island, String argument) {
        return filterByArgument(island.getRatings().keySet(),
                playerUUID -> PlayerNames.argument(plugin.getPlayers().getSuperiorPlayer(playerUUID)),
                argument.toLowerCase(Locale.ENGLISH));
    }

    public static List<String> getRatings(String argument) {
        return getFromEnum(Arrays.asList(Rating.values()), argument.toLowerCase(Locale.ENGLISH));
    }

    public static List<String> getIslandFlags(String argument) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>()
                .filter(name -> name.contains(lowerArgument))
                .build(IslandFlag.values(), islandFlag -> islandFlag.getName().toLowerCase(Locale.ENGLISH));
    }

    public static List<String> getDimensions(SuperiorSkyblockPlugin plugin, String argument) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>().build(Dimension.values().stream()
                .filter(dimension -> plugin.getProviders().getWorldsProvider().isDimensionEnabled(dimension) &&
                        dimension.getName().toLowerCase(Locale.ENGLISH).contains(lowerArgument))
                .map(dimension -> dimension.getName().toLowerCase(Locale.ENGLISH)));
    }

    public static List<String> getBorderColors(String argument) {
        return getFromEnum(Arrays.asList(BorderColor.values()), argument.toLowerCase(Locale.ENGLISH));
    }

    public static List<String> getModules(SuperiorSkyblockPlugin plugin, String argument) {
        return filterByArgument(plugin.getModules().getModules(), PluginModule::getName, argument.toLowerCase(Locale.ENGLISH));
    }

    private static List<String> getPlayers(Collection<SuperiorPlayer> players, String argument) {
        return filterByArgument(players, PlayerNames::argument, argument.toLowerCase(Locale.ENGLISH));
    }

    private static List<String> getPlayers(Collection<SuperiorPlayer> players, String argument, Predicate<SuperiorPlayer> predicate) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<SuperiorPlayer>()
                .filter(player -> predicate.test(player) && PlayerNames.argument(player).toLowerCase(Locale.ENGLISH).contains(lowerArgument))
                .map(players, PlayerNames::argument);
    }

    private static List<SuperiorPlayer> getOnlineSuperiorPlayers(SuperiorSkyblockPlugin plugin) {
        return new SequentialListBuilder<SuperiorPlayer>()
                .mutable()
                .filter(superiorPlayer -> !(superiorPlayer instanceof SuperiorNPCPlayer))
                .build(Bukkit.getOnlinePlayers(), player -> plugin.getPlayers().getSuperiorPlayer(player));
    }

    private static List<String> filterByArgument(Collection<String> collection, String argument) {
        return new SequentialListBuilder<String>()
                .filter(name -> name.toLowerCase(Locale.ENGLISH).contains(argument))
                .build(collection);
    }

    private static <E> List<String> filterByArgument(Collection<E> collection, Function<E, String> mapper, String argument) {
        return new SequentialListBuilder<String>()
                .filter(name -> name.toLowerCase(Locale.ENGLISH).contains(argument))
                .build(collection, mapper);
    }

    private static <E> List<String> filterByArgument(E[] collection, Function<E, String> mapper, String argument) {
        return new SequentialListBuilder<String>()
                .filter(name -> name.toLowerCase(Locale.ENGLISH).contains(argument))
                .build(collection, mapper);
    }

    private static List<String> getFromEnum(Collection<Enum<?>> enums, String argument) {
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);
        return new SequentialListBuilder<String>()
                .filter(name -> name.contains(lowerArgument))
                .build(enums, enumElement -> enumElement.name().toLowerCase(Locale.ENGLISH));
    }

}
