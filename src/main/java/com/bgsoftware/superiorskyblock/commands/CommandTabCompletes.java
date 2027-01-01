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
import com.bgsoftware.superiorskyblock.core.menu.MenuIdentifiers;
import com.bgsoftware.superiorskyblock.world.BukkitEntities;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

public class CommandTabCompletes {

    private CommandTabCompletes() {

    }

    /*
     * Island tab completes.
     */

    public static List<String> getIslandBannedPlayers(Island island, String argument) {
        return getTabCompletes(island.getBannedPlayers(), SuperiorPlayer::getName, argument);
    }

    public static List<String> getIslandCoopPlayers(Island island, String argument) {
        return getTabCompletes(island.getCoopPlayers(), SuperiorPlayer::getName, argument);
    }

    public static List<String> getIslandMembers(Island island, String argument) {
        return getIslandMembers(island, argument, null);
    }

    public static List<String> getIslandMembers(Island island, String argument, @Nullable Predicate<SuperiorPlayer> predicate) {
        return getTabCompletes(island.getIslandMembers(false), predicate, SuperiorPlayer::getName, argument);
    }

    public static List<String> getIslandRatedPlayers(SuperiorSkyblockPlugin plugin, Island island, String argument) {
        return getTabCompletes(island.getRatings().keySet(), uuid ->
                plugin.getPlayers().getSuperiorPlayer(uuid).getName(), argument);
    }

    public static List<String> getIslandVisitors(Island island, String argument, boolean hideVanish) {
        return getTabCompletes(island.getIslandVisitors(!hideVanish), SuperiorPlayer::getName, argument);
    }

    public static List<String> getIslandWarps(Island island, String argument) {
        return getTabCompletes(island.getIslandWarps().keySet(), argument);
    }

    public static List<String> getOnlinePlayersAndIslandsExceptSender(SuperiorSkyblockPlugin plugin, CommandSender sender,
                                                                      String argument, boolean hideVanished) {
        return getOnlinePlayersAndIslandsExceptSender(plugin, sender, argument, hideVanished, null);
    }

    public static List<String> getOnlinePlayersAndIslandsExceptSender(SuperiorSkyblockPlugin plugin, CommandSender sender,
                                                                      String argument, boolean hideVanished,
                                                                      @Nullable BiPredicate<SuperiorPlayer, Island> predicate) {
        SuperiorPlayer senderPlayer = sender instanceof Player ? plugin.getPlayers().getSuperiorPlayer(sender) : null;
        Island senderIsland = senderPlayer == null ? null : senderPlayer.getIsland();

        if (senderIsland == null) {
            return getOnlinePlayersAndIslands(plugin, argument, hideVanished, predicate);
        }

        return getOnlinePlayersAndIslands(plugin, argument, hideVanished, (superiorPlayer, island) ->
                !senderIsland.equals(island) && (predicate == null || predicate.test(superiorPlayer, island)));
    }

    public static List<String> getOnlinePlayersAndIslands(SuperiorSkyblockPlugin plugin, String argument, boolean hideVanished,
                                                          @Nullable BiPredicate<SuperiorPlayer, Island> predicate) {
        List<String> tabCompletes = new LinkedList<>();
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);

        for (Player player : Bukkit.getOnlinePlayers()) {
            SuperiorPlayer superiorPlayer = plugin.getPlayers().getSuperiorPlayer(player);

            if (!hideVanished || superiorPlayer.isShownAsOnline()) {
                Island island = superiorPlayer.getIsland();

                if (island != null && (predicate == null || predicate.test(superiorPlayer, island))) {
                    if (superiorPlayer.getName().toLowerCase(Locale.ENGLISH).contains(lowerArgument)) {
                        tabCompletes.add(superiorPlayer.getName());
                    }
                    if (island.getStrippedName().toLowerCase(Locale.ENGLISH).contains(lowerArgument)) {
                        tabCompletes.add(island.getStrippedName());
                    }
                }
            }
        }

        return tabCompletes.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(tabCompletes);
    }

    public static List<String> getOnlinePlayersAndMultipleIslands(SuperiorSkyblockPlugin plugin, String argument, boolean hideVanish,
                                                                  @Nullable BiPredicate<SuperiorPlayer, Island> predicate) {
        List<String> tabCompletes = getOnlinePlayersAndIslands(plugin, argument, hideVanish, predicate);

        if (!"*".contains(argument) || !hasMatchingIsland(plugin, predicate)) {
            return tabCompletes;
        }

        List<String> finalTabCompletes = new ArrayList<>(tabCompletes.size() + 1);
        finalTabCompletes.add("*");
        finalTabCompletes.addAll(tabCompletes);

        return Collections.unmodifiableList(finalTabCompletes);
    }

    private static boolean hasMatchingIsland(SuperiorSkyblockPlugin plugin, @Nullable BiPredicate<SuperiorPlayer, Island> predicate) {
        if (predicate == null) {
            return !plugin.getGrid().getIslands().isEmpty();
        }

        for (Island island : plugin.getGrid().getIslands()) {
            if (predicate.test(island.getOwner(), island)) {
                return true;
            }
        }

        return false;
    }

    /*
     * Player tab completes.
     */

    public static List<String> getOnlinePlayersWithoutIsland(SuperiorSkyblockPlugin plugin, String argument, boolean hideVanished) {
        return getOnlinePlayers(plugin, argument, hideVanished, superiorPlayer -> !superiorPlayer.hasIsland());
    }

    public static List<String> getOnlinePlayersWithIsland(SuperiorSkyblockPlugin plugin, String argument, boolean hideVanished,
                                                          @Nullable Predicate<SuperiorPlayer> predicate) {
        return getOnlinePlayers(plugin, argument, hideVanished, (superiorPlayer) ->
                superiorPlayer.hasIsland() && (predicate == null || predicate.test(superiorPlayer)));
    }

    public static List<String> getOnlinePlayers(SuperiorSkyblockPlugin plugin, String argument, boolean hideVanished) {
        return getOnlinePlayers(plugin, argument, hideVanished, null);
    }

    public static List<String> getOnlinePlayers(SuperiorSkyblockPlugin plugin, String argument, boolean hideVanished,
                                                @Nullable Predicate<SuperiorPlayer> predicate) {
        List<String> tabCompletes = new LinkedList<>();
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);

        for (Player player : Bukkit.getOnlinePlayers()) {
            SuperiorPlayer superiorPlayer = plugin.getPlayers().getSuperiorPlayer(player);

            if (!hideVanished || superiorPlayer.isShownAsOnline()) {
                if (predicate == null || predicate.test(superiorPlayer)) {
                    if (superiorPlayer.getName().toLowerCase(Locale.ENGLISH).contains(lowerArgument)) {
                        tabCompletes.add(superiorPlayer.getName());
                    }
                }
            }
        }

        return tabCompletes.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(tabCompletes);
    }

    /*
     * Object tab completes.
     */

    public static List<String> getBlockCategories(SuperiorSkyblockPlugin plugin, String argument) {
        return getLoweredTabCompletes(plugin.getSettings().getBlockCategoriesMapping().getCategories(),
                KeyCategory::getName, argument);
    }

    public static List<String> getBlockMaterials(String argument) {
        return getLoweredTabCompletes(Materials.getBlocksNonLegacy(), Material::name, argument);
    }

    public static List<String> getBiomes(String argument) {
        // In 1.21.4+, Biome is no longer an enum, so we cannot use Biome::name directly.
        // noinspection Convert2MethodRef
        return getLoweredTabCompletes(Biome.values(), biome -> biome.name(), argument);
    }

    public static List<String> getBorderColors(String argument) {
        return getLoweredTabCompletes(BorderColor.values(), BorderColor::name, argument);
    }

    public static List<String> getCustomMenus(SuperiorSkyblockPlugin plugin, String argument) {
        return getTabCompletes(plugin.getMenus().getCustomMenus().values(), menu ->
                menu.getIdentifier().substring(MenuIdentifiers.MENU_CUSTOM_PREFIX.length()), argument);
    }

    public static List<String> getDimensions(SuperiorSkyblockPlugin plugin, String argument) {
        return getLoweredTabCompletes(Dimension.values(), dimension ->
                plugin.getProviders().getWorldsProvider().isDimensionEnabled(dimension), Dimension::getName, argument);
    }

    public static List<String> getEntityCategories(SuperiorSkyblockPlugin plugin, String argument) {
        return getLoweredTabCompletes(plugin.getSettings().getEntityCategoriesMapping().getCategories(),
                KeyCategory::getName, argument);
    }

    public static List<String> getIslandFlags(String argument) {
        return getLoweredTabCompletes(IslandFlag.values(), IslandFlag::getName, argument);
    }

    public static List<String> getIslandPrivileges(String argument) {
        return getLoweredTabCompletes(IslandPrivilege.values(), IslandPrivilege::getName, argument);
    }

    public static List<String> getLimitableEntityTypes(String argument) {
        return getLoweredTabCompletes(BukkitEntities.getLimitableEntityTypes(), EntityType::name, argument);
    }

    public static List<String> getMissionCategories(SuperiorSkyblockPlugin plugin, String argument, Predicate<MissionCategory> predicate) {
        return getLoweredTabCompletes(plugin.getMissions().getMissionCategories(), predicate, MissionCategory::getName, argument);
    }

    public static List<String> getMissions(SuperiorSkyblockPlugin plugin, String argument, Predicate<Mission<?>> predicate) {
        return getLoweredTabCompletes(plugin.getMissions().getAllMissions(), predicate, Mission::getName, argument);
    }

    public static List<String> getModules(SuperiorSkyblockPlugin plugin, String argument) {
        return getTabCompletes(plugin.getModules().getModules(), PluginModule::getName, argument);
    }

    public static List<String> getPlayerRoles(SuperiorSkyblockPlugin plugin, String argument, Predicate<PlayerRole> predicate) {
        return getTabCompletes(plugin.getRoles().getRoles(), predicate, PlayerRole::getName, argument);
    }

    public static List<String> getPotionEffectTypes(String argument) {
        List<String> tabCompletes = new LinkedList<>();
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);

        for (PotionEffectType potionEffectType : PotionEffectType.values()) {
            if (potionEffectType == null) {
                continue;
            }

            String name = potionEffectType.getName().toLowerCase(Locale.ENGLISH);

            if (name.startsWith("minecraft:")) {
                name = name.substring("minecraft:".length());
            }

            if (name.contains(lowerArgument)) {
                tabCompletes.add(name);
            }
        }

        return tabCompletes.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(tabCompletes);
    }

    public static List<String> getRatings(String argument) {
        return getLoweredTabCompletes(Rating.values(), Rating::name, argument);
    }

    public static List<String> getSchematics(SuperiorSkyblockPlugin plugin, String argument) {
        return getTabCompletes(plugin.getSchematics().getSchematics(), schematic ->
                !plugin.getSchematics().isDimensionSchematic(schematic), Function.identity(), argument);
    }

    public static List<String> getSolidMaterials(String argument) {
        return getLoweredTabCompletes(Materials.getSolids(), Material::name, argument);
    }

    public static List<String> getUpgrades(SuperiorSkyblockPlugin plugin, String argument) {
        return getTabCompletes(plugin.getUpgrades().getUpgrades(), Upgrade::getName, argument);
    }

    public static List<String> getWorlds(String argument) {
        return getTabCompletes(Bukkit.getWorlds(), World::getName, argument);
    }

    /*
     * Custom tab completes.
     */

    public static List<String> getCustomComplete(String argument, String... variables) {
        return getCustomComplete(argument, Arrays.asList(variables));
    }

    public static List<String> getCustomComplete(String argument, Collection<String> variables) {
        return getTabCompletes(variables, argument);
    }

    public static List<String> getCustomComplete(String argument, Predicate<String> predicate, String... variables) {
        return getTabCompletes(Arrays.asList(variables), predicate, Function.identity(), argument);
    }

    public static List<String> getIntegersInRange(String argument, int min, int max) {
        List<String> tabCompletes = new LinkedList<>();
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);

        for (int i = min; i <= max; i++) {
            String value = String.valueOf(i);

            if (value.contains(lowerArgument)) {
                tabCompletes.add(value);
            }
        }

        return tabCompletes.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(tabCompletes);
    }

    /*
     * Helpers.
     */

    private static List<String> getTabCompletes(Collection<String> collection, String argument) {
        return getTabCompletes(collection, null, Function.identity(), argument);
    }

    private static <E> List<String> getTabCompletes(Collection<E> collection, Function<E, String> mapper, String argument) {
        return getTabCompletes(collection, null, mapper, argument);
    }

    private static <E> List<String> getTabCompletes(Collection<E> collection, @Nullable Predicate<E> predicate,
                                                    Function<E, String> mapper, String argument) {
        List<String> tabCompletes = new LinkedList<>();
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);

        for (E element : collection) {
            if (predicate == null || predicate.test(element)) {
                String name = mapper.apply(element);

                if (name.toLowerCase(Locale.ENGLISH).contains(lowerArgument)) {
                    tabCompletes.add(name);
                }
            }
        }

        return tabCompletes.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(tabCompletes);
    }

    private static <E> List<String> getLoweredTabCompletes(E[] collection, Function<E, String> mapper, String argument) {
        return getLoweredTabCompletes(Arrays.asList(collection), null, mapper, argument);
    }

    private static <E> List<String> getLoweredTabCompletes(Collection<E> collection, Function<E, String> mapper, String argument) {
        return getLoweredTabCompletes(collection, null, mapper, argument);
    }

    private static <E> List<String> getLoweredTabCompletes(Collection<E> collection, @Nullable Predicate<E> predicate,
                                                           Function<E, String> mapper, String argument) {
        List<String> tabCompletes = new LinkedList<>();
        String lowerArgument = argument.toLowerCase(Locale.ENGLISH);

        for (E element : collection) {
            if (predicate == null || predicate.test(element)) {
                String name = mapper.apply(element).toLowerCase(Locale.ENGLISH);

                if (name.contains(lowerArgument)) {
                    tabCompletes.add(name);
                }
            }
        }

        return tabCompletes.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(tabCompletes);
    }

}
