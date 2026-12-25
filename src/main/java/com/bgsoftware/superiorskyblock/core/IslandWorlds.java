package com.bgsoftware.superiorskyblock.core;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.hooks.LazyWorldsProvider;
import com.bgsoftware.superiorskyblock.api.hooks.WorldsProvider;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.world.Dimension;
import com.bgsoftware.superiorskyblock.api.world.WorldInfo;
import com.bgsoftware.superiorskyblock.api.wrappers.WorldPosition;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.function.Consumer;

public class IslandWorlds {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    public static void accessIslandWorldsAsync(Island island, boolean loadWorld, Consumer<Either<World, Throwable>> consumer) {
        for (Dimension dimension : Dimension.values()) {
            if (plugin.getProviders().getWorldsProvider().isDimensionEnabled(dimension) && island.wasSchematicGenerated(dimension)) {
                accessIslandWorldAsync(island, dimension, loadWorld, consumer);
            }
        }
    }

    public static void accessIslandWorldAsync(Island island, Location location, boolean loadWorld, Consumer<Either<World, Throwable>> consumer) {
        World world = location.getWorld();
        if (world != null) {
            consumer.accept(Either.left(world));
            return;
        }

        String worldName = LazyWorldLocation.getWorldName(location);

        if (!loadWorld) {
            consumer.accept(Either.right(new NullPointerException("World " + worldName + " is not loaded when requested")));
            return;
        }

        WorldInfo worldInfo = plugin.getGrid().getIslandsWorldInfo(island, worldName);
        if (worldInfo == null) {
            consumer.accept(Either.right(new NullPointerException("Cannot find world " + worldName)));
            return;
        }

        Dimension dimension = worldInfo.getDimension();

        WorldsProvider worldsProvider = plugin.getProviders().getWorldsProvider();
        if (worldsProvider instanceof LazyWorldsProvider) {
            ((LazyWorldsProvider) worldsProvider).prepareWorld(island, dimension, () ->
                    loadedWorldCallback(worldInfo, consumer));
        } else {
            loadedWorldCallback(worldInfo, consumer);
        }
    }

    public static void accessIslandWorldAsync(Island island, Dimension dimension, boolean loadWorld, Consumer<Either<World, Throwable>> consumer) {
        WorldInfo worldInfo = plugin.getGrid().getIslandsWorldInfo(island, dimension);
        if (worldInfo == null) {
            consumer.accept(Either.right(new NullPointerException("Cannot find world for dimension " + dimension.getName())));
            return;
        }

        World world = Bukkit.getWorld(worldInfo.getName());
        if (world != null) {
            consumer.accept(Either.left(world));
            return;
        }

        if (!loadWorld) {
            consumer.accept(Either.right(new NullPointerException("World is not loaded for dimension " + dimension.getName())));
            return;
        }

        WorldsProvider worldsProvider = plugin.getProviders().getWorldsProvider();
        if (worldsProvider instanceof LazyWorldsProvider) {
            ((LazyWorldsProvider) worldsProvider).prepareWorld(island, dimension, () ->
                    loadedWorldCallback(worldInfo, consumer));
        } else {
            loadedWorldCallback(worldInfo, consumer);
        }
    }

    public static Location setWorldToLocation(Island island, Dimension dimension, WorldPosition worldPosition) {
        WorldInfo worldInfo = plugin.getGrid().getIslandsWorldInfo(island, dimension);
        return setWorldToLocation(worldInfo, worldPosition);
    }

    public static Location setWorldToLocation(WorldInfo worldInfo, WorldPosition worldPosition) {
        return setWorldToLocation(worldInfo.getName(), worldPosition);
    }

    public static Location setWorldToLocation(String worldName, WorldPosition worldPosition) {
        World world = Bukkit.getWorld(worldName);
        Location location;
        if (world != null) {
            location = worldPosition.toLocation(world);
        } else {
            throw new IllegalStateException("You cannot call this method while the world is unloaded. Use Island#accessIslandWorld");
        }

        return location;
    }

    public static World ensureWorldLoaded(Island island, Dimension dimension) {
        WorldInfo worldInfo = plugin.getGrid().getIslandsWorldInfo(island, dimension);
        return ensureWorldLoaded(worldInfo);
    }

    public static World ensureWorldLoaded(WorldInfo worldInfo) {
        return ensureWorldLoaded(worldInfo.getName());
    }

    public static World ensureWorldLoaded(String worldName) {
        World world = Bukkit.getWorld(worldName);
        if (world == null)
            throw new IllegalStateException("You cannot call this method while the world is unloaded. Use Island#accessIslandWorld");
        return world;
    }

    private static void loadedWorldCallback(WorldInfo worldInfo, Consumer<Either<World, Throwable>> consumer) {
        World world = Bukkit.getWorld(worldInfo.getName());
        if (world != null) {
            consumer.accept(Either.left(world));
        } else {
            consumer.accept(Either.right(new NullPointerException("World does not exist")));
        }
    }

    private IslandWorlds() {

    }

}
