package com.bgsoftware.superiorskyblock.api.island;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.common.annotations.Size;
import com.bgsoftware.superiorskyblock.api.SuperiorSkyblockAPI;
import com.bgsoftware.superiorskyblock.api.config.SettingsManager;
import com.bgsoftware.superiorskyblock.api.data.IDatabaseBridgeHolder;
import com.bgsoftware.superiorskyblock.api.enums.MemberRemoveReason;
import com.bgsoftware.superiorskyblock.api.enums.Rating;
import com.bgsoftware.superiorskyblock.api.enums.SyncStatus;
import com.bgsoftware.superiorskyblock.api.events.IslandChangeGeneratorRateEvent;
import com.bgsoftware.superiorskyblock.api.events.IslandRemoveGeneratorRateEvent;
import com.bgsoftware.superiorskyblock.api.island.algorithms.IslandBlocksTrackerAlgorithm;
import com.bgsoftware.superiorskyblock.api.island.algorithms.IslandCalculationAlgorithm;
import com.bgsoftware.superiorskyblock.api.island.algorithms.IslandEntitiesTrackerAlgorithm;
import com.bgsoftware.superiorskyblock.api.island.bank.BankTransaction;
import com.bgsoftware.superiorskyblock.api.island.bank.IslandBank;
import com.bgsoftware.superiorskyblock.api.island.cache.IslandCache;
import com.bgsoftware.superiorskyblock.api.island.warps.IslandWarp;
import com.bgsoftware.superiorskyblock.api.island.warps.WarpCategory;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.key.KeyMap;
import com.bgsoftware.superiorskyblock.api.missions.IMissionsHolder;
import com.bgsoftware.superiorskyblock.api.missions.Mission;
import com.bgsoftware.superiorskyblock.api.objects.Pair;
import com.bgsoftware.superiorskyblock.api.persistence.IPersistentDataHolder;
import com.bgsoftware.superiorskyblock.api.service.message.IMessageComponent;
import com.bgsoftware.superiorskyblock.api.upgrades.Upgrade;
import com.bgsoftware.superiorskyblock.api.upgrades.UpgradeLevel;
import com.bgsoftware.superiorskyblock.api.world.Dimension;
import com.bgsoftware.superiorskyblock.api.world.WorldInfo;
import com.bgsoftware.superiorskyblock.api.wrappers.BlockPosition;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.api.wrappers.WorldPosition;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Predicate;

public interface Island extends Comparable<Island>, IMissionsHolder, IPersistentDataHolder, IDatabaseBridgeHolder {

    /*
     *  General methods
     */

    /**
     * Get the owner of the island.
     */
    SuperiorPlayer getOwner();

    /**
     * Get the unique-id of the island.
     */
    UUID getUniqueId();

    /**
     * Get the creation time of the island.
     */
    long getCreationTime();

    /**
     * Get the creation time of the island, in a formatted string.
     */
    String getCreationTimeDate();

    /**
     * Re-sync the island with a new dates formatter.
     */
    void updateDatesFormatter();

    /**
     * Get the island cache.
     */
    IslandCache getCache();

    /*
     * Ban related methods
     */

    /**
     * Get the list of all banned players.
     */
    List<SuperiorPlayer> getBannedPlayers();

    /**
     * Check whether a player is banned from the island.
     *
     * @param superiorPlayer The player to check.
     */
    boolean isBanned(SuperiorPlayer superiorPlayer);

    /**
     * Ban a member from the island.
     *
     * @param superiorPlayer The player to ban.
     */
    void banMember(SuperiorPlayer superiorPlayer);

    /**
     * Ban a member from the island.
     *
     * @param superiorPlayer The player to ban.
     * @param whom           The player that executed the ban command.
     *                       If null, CONSOLE will be chosen as the banner.
     */
    void banMember(SuperiorPlayer superiorPlayer, @Nullable SuperiorPlayer whom);

    /**
     * Unban a player from the island.
     *
     * @param superiorPlayer The player to unban.
     */
    void unbanMember(SuperiorPlayer superiorPlayer);

    /*
     *  Coop related methods.
     */

    /**
     * Get the list of all co-op players.
     */
    List<SuperiorPlayer> getCoopPlayers();

    /**
     * Check whether a player is a co-op member of the island.
     *
     * @param superiorPlayer The player to check.
     */
    boolean isCoop(SuperiorPlayer superiorPlayer);

    /**
     * Add a player to the island as a co-op member.
     *
     * @param superiorPlayer The player to add.
     */
    void addCoop(SuperiorPlayer superiorPlayer);

    /**
     * Remove a player from being a co-op member.
     *
     * @param superiorPlayer The player to remove.
     */
    void removeCoop(SuperiorPlayer superiorPlayer);

    /**
     * Get the coop players limit of the island.
     *
     * @return The limit, or -1 if there is no limit.
     */
    int getCoopLimit();

    /**
     * Get the coop players limit of the island that was set using a command.
     *
     * @return The custom limit, or -2 if there is no custom limit and the limit comes from upgrades.
     * A custom limit of -1 means no limit.
     */
    int getCoopLimitRaw();

    /**
     * Set the coop players limit of the island.
     * The limit is saved as a custom limit, which is used instead of the limit from upgrades.
     *
     * @param coopLimit The coop players limit to set. Use -1 for no limit; any lower value is set as -1.
     */
    void setCoopLimit(int coopLimit);

    /*
     *  Team related methods
     */

    /**
     * Get all the invited players of the island.
     */
    List<SuperiorPlayer> getInvitedPlayers();

    /**
     * Checks whether the player has been invited to the island.
     */
    boolean isInvited(SuperiorPlayer superiorPlayer);

    /**
     * Invite a player to the island.
     *
     * @param superiorPlayer The player to invite.
     */
    void inviteMember(SuperiorPlayer superiorPlayer);

    /**
     * Revoke an invitation of a player.
     *
     * @param superiorPlayer The player to revoke his invite.
     */
    void revokeInvite(SuperiorPlayer superiorPlayer);

    /**
     * Get the list of members of the island.
     *
     * @param includeOwner Whether the owner should be returned.
     */
    List<SuperiorPlayer> getIslandMembers(boolean includeOwner);

    /**
     * Get the list of members of the island with specific roles.
     *
     * @param playerRoles The roles to filter with.
     */
    List<SuperiorPlayer> getIslandMembers(PlayerRole... playerRoles);

    /**
     * Check whether a player is a member of the island.
     *
     * @param superiorPlayer The player to check.
     */
    boolean isMember(SuperiorPlayer superiorPlayer);

    /**
     * Add a player to the island.
     *
     * @param superiorPlayer The player to add.
     * @param playerRole     The role to give to the player.
     */
    void addMember(SuperiorPlayer superiorPlayer, PlayerRole playerRole);

    /**
     * Kick a member from the island.
     *
     * @param superiorPlayer The player to kick.
     * @deprecated See {@link #removeMember(SuperiorPlayer, MemberRemoveReason)}
     */
    @Deprecated
    void kickMember(SuperiorPlayer superiorPlayer);

    /**
     * Remove a member from the island.
     *
     * @param superiorPlayer     The player to remove.
     * @param memberRemoveReason The reason for removal.
     */
    void removeMember(SuperiorPlayer superiorPlayer, MemberRemoveReason memberRemoveReason);

    /**
     * Get the team limit of the island.
     *
     * @return The limit, or -1 if there is no limit.
     */
    int getTeamLimit();

    /**
     * Get the team limit of the island that was set with a command.
     *
     * @return The custom limit, or -2 if there is no custom limit and the limit comes from upgrades.
     * A custom limit of -1 means no limit.
     */
    int getTeamLimitRaw();

    /**
     * Set the team limit of the island.
     * The limit is saved as a custom limit, which is used instead of the limit from upgrades.
     *
     * @param teamLimit The team limit to set. Use -1 for no limit; any lower value is set as -1.
     */
    void setTeamLimit(int teamLimit);

    /**
     * Get all the role limits for the island.
     * A limit of -1 means no limit.
     */
    Map<PlayerRole, Integer> getRoleLimits();

    /**
     * Get all the custom role limits for the island.
     * A limit of -1 means no limit.
     */
    Map<PlayerRole, Integer> getCustomRoleLimits();

    /**
     * Get the limit of players that can have the same role at a time.
     *
     * @param playerRole The role to check.
     * @return The limit, or -1 if there is no limit.
     */
    int getRoleLimit(PlayerRole playerRole);

    /**
     * Get the limit of players that can have the same role at a time that was set using a command.
     *
     * @param playerRole The role to check.
     * @return The custom limit, or -2 if there is no custom limit and the limit comes from upgrades.
     * A custom limit of -1 means no limit.
     */
    int getRoleLimitRaw(PlayerRole playerRole);

    /**
     * Set the limit of the amount of players that can have the role in the island.
     * The limit is saved as a custom limit, which is used instead of the limit from upgrades.
     *
     * @param playerRole The role to set the limit to.
     * @param limit      The limit to set. Use -1 for no limit; any lower value is set as -1.
     */
    void setRoleLimit(PlayerRole playerRole, int limit);

    /**
     * Remove the custom limit of the amount of players that can have the role in the island.
     *
     * @param playerRole The role to remove the limit.
     */
    void removeRoleLimit(PlayerRole playerRole);

    /**
     * Clear all the custom role limits of the island.
     */
    void clearRoleLimits();

    /*
     * Visitor related methods
     */

    /**
     * Get the list of all visitors that are on the island, including vanished ones.
     */
    List<SuperiorPlayer> getIslandVisitors();

    /**
     * Get the list of all visitors that are on the island.
     *
     * @param vanishPlayers Should vanish players be included?
     */
    List<SuperiorPlayer> getIslandVisitors(boolean vanishPlayers);

    /**
     * Get all the visitors that visited the island until now.
     */
    List<SuperiorPlayer> getUniqueVisitors();

    /**
     * Get all the visitors that visited the island until now, with the time they last visited.
     */
    List<Pair<SuperiorPlayer, Long>> getUniqueVisitorsWithTimes();

    /**
     * Check whether a player is a visitor of the island or not.
     *
     * @param superiorPlayer  The player to check.
     * @param checkCoopStatus Whether to check for coop status or not.
     *                        If enabled, coops will not be considered as visitors.
     */
    boolean isVisitor(SuperiorPlayer superiorPlayer, boolean checkCoopStatus);

    /**
     * Get the list of all the players that are on the island.
     */
    List<SuperiorPlayer> getAllPlayersInside();

    /**
     * Update status of a player if he's inside the island or not.
     *
     * @param superiorPlayer The player to add.
     */
    void setPlayerInside(SuperiorPlayer superiorPlayer, boolean inside);

    /**
     * Check whether any of the players that are on the island match the given predicate.
     * <p>
     * Unlike {@link #getAllPlayersInside()}, no list is created, which makes this suitable
     * for hot event paths.
     *
     * @param predicate The predicate to test the players with.
     */
    boolean anyPlayerInsideMatches(Predicate<SuperiorPlayer> predicate);

    /**
     * Count the players that are on the island that match the given predicate.
     * <p>
     * Unlike {@link #getAllPlayersInside()}, no list is created, which makes this suitable
     * for hot event paths.
     *
     * @param predicate The predicate to test the players with.
     */
    int countPlayersInside(Predicate<SuperiorPlayer> predicate);

    /*
     *  Location related methods
     */

    /**
     * Get the center location of the island, depends on the world dimension.
     *
     * @param dimension The dimension.
     */
    Location getCenter(Dimension dimension);

    /**
     * Get the center position of the island.
     */
    BlockPosition getCenterPosition();

    /**
     * Access the island's world.
     * This method will load the world safely if it is not loaded.
     *
     * @param dimension The dimension of the island world.
     */
    CompletableFuture<World> accessIslandWorld(Dimension dimension);

    /**
     * Get the members' home location of the island, depends on the world dimension.
     *
     * @param dimension The dimension.
     */
    @Nullable
    Location getIslandHome(Dimension dimension);

    /**
     * Get the members' home location of the island, depends on the world dimension.
     *
     * @param dimension The dimension.
     */
    @Nullable
    WorldPosition getIslandHomePosition(Dimension dimension);

    /**
     * Get all the home locations of the island.
     * If the world is not loaded, the location's getWorld will return null.
     */
    Map<Dimension, Location> getIslandHomesAsDimensions();

    /**
     * Get all the home positions of the island.
     */
    Map<Dimension, WorldPosition> getIslandHomes();

    /**
     * Set the home location of the island.
     * The location will be set for the world provided in {@param homeLocation}
     *
     * @param homeLocation The new home location.
     */
    void setIslandHome(Location homeLocation);

    /**
     * Set the home position of the island.
     * The world of {@param homeLocation} is ignored.
     *
     * @param dimension    The dimension to change home position for.
     * @param homeLocation The new home location.
     * @deprecated See {@link #setIslandHome(Dimension, WorldPosition)}
     */
    @Deprecated
    void setIslandHome(Dimension dimension, @Nullable Location homeLocation);

    /**
     * Set the home position of the island.
     *
     * @param dimension    The dimension to change home position for.
     * @param homePosition The new home position.
     */
    void setIslandHome(Dimension dimension, @Nullable WorldPosition homePosition);

    /**
     * Get the visitors' teleport location of the island.
     * If the world is unloaded, the location's getWorld method will return null.
     *
     * @param dimension The dimension to get the visitors-location from.
     *                  Currently unused, it has no effect.
     */
    @Nullable
    Location getVisitorsLocation(Dimension dimension);

    /**
     * Get the visitors' teleport position of the island.
     *
     * @param dimension The dimension to get the visitors-position from.
     *                  Currently unused, it has no effect.
     */
    @Nullable
    WorldPosition getVisitorsPosition(Dimension dimension);

    /**
     * Set the visitors' teleport location of the island.
     *
     * @param visitorsLocation The new visitors location.
     */
    void setVisitorsLocation(@Nullable Location visitorsLocation);

    /**
     * Set the visitors' teleport position of the island.
     *
     * @param dimension        The dimension to change the visitors-position.
     *                         Currently unused, it has no effect.
     * @param visitorsPosition The new visitors position.
     */
    void setVisitorsLocation(Dimension dimension, @Nullable WorldPosition visitorsPosition);

    /**
     * Get the minimum location of the island.
     * If the world is unloaded, the location's getWorld will return null.
     */
    Location getMinimum();

    /**
     * Get the minimum location of the island.
     */
    BlockPosition getMinimumPosition();

    /**
     * Get the minimum protected location of the island.
     * If the world is unloaded, the location's getWorld will return null.
     */
    Location getMinimumProtected();

    /**
     * Get the minimum location of the island.
     */
    BlockPosition getMinimumProtectedPosition();

    /**
     * Get the maximum location of the island.
     * If the world is unloaded, the location's getWorld will return null.
     */
    Location getMaximum();

    /**
     * Get the maximum location of the island.
     */
    BlockPosition getMaximumPosition();

    /**
     * Get the minimum protected location of the island.
     * If the world is unloaded, the location's getWorld will return null.
     */
    Location getMaximumProtected();

    /**
     * Get the minimum protected location of the island.
     */
    BlockPosition getMaximumProtectedPosition();

    /**
     * Get all the chunks of the island from all the environments.
     * Similar to {@link #getAllChunks(int)} with 0 as flags parameter.
     */
    List<Chunk> getAllChunks();

    /**
     * Get all the chunks of the island from all the environments.
     *
     * @param flags See {@link IslandChunkFlags}
     */
    List<Chunk> getAllChunks(@IslandChunkFlags int flags);

    /**
     * Get all the chunks of the island.
     * Similar to {@link #getAllChunks(Dimension, int)} with 0 as flags parameter.
     *
     * @param dimension The environment to get the chunks from.
     */
    List<Chunk> getAllChunks(Dimension dimension);

    /**
     * Get all the chunks of the island.
     *
     * @param dimension The dimension to get the chunks from.
     * @param flags     See {@link IslandChunkFlags}
     */
    List<Chunk> getAllChunks(Dimension dimension, @IslandChunkFlags int flags);

    /**
     * Get all the loaded chunks of the island.
     * Similar to {@link #getLoadedChunks(int)} with 0 as flags parameter.
     */
    List<Chunk> getLoadedChunks();

    /**
     * Get all the loaded chunks of the island.
     *
     * @param flags See {@link IslandChunkFlags}
     */
    List<Chunk> getLoadedChunks(@IslandChunkFlags int flags);

    /**
     * Get all the loaded chunks of the island.
     * Similar to {@link #getLoadedChunks(Dimension, int)} with 0 as flags parameter.
     *
     * @param dimension The environment to get the chunks from.
     */
    List<Chunk> getLoadedChunks(Dimension dimension);

    /**
     * Get all the loaded chunks of the island.
     *
     * @param dimension The dimension to get the chunks from.
     * @param flags     See {@link IslandChunkFlags}
     */
    List<Chunk> getLoadedChunks(Dimension dimension, @IslandChunkFlags int flags);

    /**
     * Get all the chunks of the island asynchronized, including empty chunks.
     * Similar to {@link #getAllChunksAsync(Dimension, int, Consumer)}, with 0 as flags parameter.
     *
     * @param dimension The dimension to get the chunks from.
     */
    List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension);

    /**
     * Get all the chunks of the island asynchronized, including empty chunks.
     *
     * @param dimension The dimension to get the chunks from.
     * @param flags     See {@link IslandChunkFlags}
     */
    List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension, @IslandChunkFlags int flags);

    /**
     * Get all the chunks of the island asynchronized, including empty chunks.
     * Similar to {@link #getAllChunksAsync(Dimension, int, Consumer)}, with 0 as flags parameter.
     *
     * @param dimension   The dimension to get the chunks from.
     * @param onChunkLoad A consumer that will be ran when the chunk is loaded. Can be null.
     */
    List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension, @Nullable Consumer<Chunk> onChunkLoad);

    /**
     * Get all the chunks of the island asynchronized, including empty chunks.
     *
     * @param dimension   The dimension to get the chunks from.
     * @param flags       See {@link IslandChunkFlags}
     * @param onChunkLoad A consumer that will be ran when the chunk is loaded. Can be null.
     */
    List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension, @IslandChunkFlags int flags,
                                                     @Nullable Consumer<Chunk> onChunkLoad);

    /**
     * Reset all the chunks of the island from all the worlds (will make all chunks empty).
     * Similar to {@link #resetChunks(int)}, with 0 as flags parameter.
     */
    void resetChunks();

    /**
     * Reset all the chunks of the island from all the worlds (will make all chunks empty).
     * Similar to {@link #resetChunks(int, Runnable)}, with 0 as flags parameter.
     *
     * @param onFinish Callback runnable.
     */
    void resetChunks(@Nullable Runnable onFinish);

    /**
     * Reset all the chunks of the island (will make all chunks empty).
     * Similar to {@link #resetChunks(Dimension, int)}, with 0 as flags parameter.
     *
     * @param dimension The dimension to reset chunks in.
     */
    void resetChunks(Dimension dimension);

    /**
     * Reset all the chunks of the island (will make all chunks empty).
     *
     * @param dimension The dimension to reset chunks in.
     * @param onFinish  Callback runnable.
     */
    void resetChunks(Dimension dimension, @Nullable Runnable onFinish);

    /**
     * Reset all the chunks of the island from all the worlds (will make all chunks empty).
     *
     * @param flags See {@link IslandChunkFlags}
     */
    void resetChunks(@IslandChunkFlags int flags);

    /**
     * Reset all the chunks of the island from all the worlds (will make all chunks empty).
     *
     * @param flags    See {@link IslandChunkFlags}
     * @param onFinish Callback runnable.
     */
    void resetChunks(@IslandChunkFlags int flags, @Nullable Runnable onFinish);

    /**
     * Reset all the chunks of the island (will make all chunks empty).
     *
     * @param dimension The dimension to reset chunks in.
     * @param flags     See {@link IslandChunkFlags}
     */
    void resetChunks(Dimension dimension, @IslandChunkFlags int flags);

    /**
     * Reset all the chunks of the island (will make all chunks empty).
     *
     * @param dimension The dimension to reset chunks in.
     * @param flags     See {@link IslandChunkFlags}
     * @param onFinish  Callback runnable.
     */
    void resetChunks(Dimension dimension, @IslandChunkFlags int flags, @Nullable Runnable onFinish);

    /**
     * Check if the location is inside the island's area.
     * Similar to {@link #isInside(Location, int)} or {@link #isInside(Location, double)} with extraRadius set to 0.
     *
     * @param location The location to check.
     */
    boolean isInside(Location location);

    /**
     * Check if the location is inside the island's area.
     *
     * @param location    The location to check.
     * @param extraRadius Add extra radius to the range.
     */
    boolean isInside(Location location, int extraRadius);

    /**
     * Check if the location is inside the island's area.
     *
     * @param location    The location to check.
     * @param extraRadius Add extra radius to the range.
     */
    boolean isInside(Location location, double extraRadius);

    /**
     * Check if the location is inside the island's area.
     * The world is ignored in this case.
     * Similar to {@link #isInside(BlockPosition, int)} or {@link #isInside(BlockPosition, double)} with extraRadius set to 0.
     *
     * @param blockPosition The position to check.
     */
    boolean isInside(BlockPosition blockPosition);

    /**
     * Check if the position is inside the island's area.
     * The world is ignored in this case.
     *
     * @param blockPosition The position to check.
     * @param extraRadius   Add extra radius to the range.
     */
    boolean isInside(BlockPosition blockPosition, int extraRadius);

    /**
     * Check if the position is inside the island's area.
     *
     * @param blockPosition The position to check.
     * @param extraRadius   Add extra radius to the range.
     */
    boolean isInside(BlockPosition blockPosition, double extraRadius);

    /**
     * Check if the location is inside the island's area.
     * The world is ignored in this case.
     * Similar to {@link #isInside(WorldPosition, int)} or {@link #isInside(WorldPosition, double)} with extraRadius set to 0.
     *
     * @param worldPosition The position to check.
     */
    boolean isInside(WorldPosition worldPosition);

    /**
     * Check if the position is inside the island's area.
     * The world is ignored in this case.
     *
     * @param worldPosition The position to check.
     * @param extraRadius   Add extra radius to the range.
     */
    boolean isInside(WorldPosition worldPosition, int extraRadius);

    /**
     * Check if the position is inside the island's area.
     *
     * @param worldPosition The position to check.
     * @param extraRadius   Add extra radius to the range.
     */
    boolean isInside(WorldPosition worldPosition, double extraRadius);

    /**
     * Check if a chunk is inside the island's area.
     * Similar to {@link #isInside(World, int, int)}
     *
     * @param chunk The chunk to check.
     */
    boolean isInside(Chunk chunk);

    /**
     * Check if a chunk location is inside the island's area.
     * Similar to {@link #isInside(World, int, int, int)} or {@link #isInside(World, int, int, double)} with extraRadius set to 0.
     *
     * @param world  The world of the chunk.
     * @param chunkX The x-coords of the chunk.
     * @param chunkZ The z-coords of the chunk.
     */
    boolean isInside(World world, int chunkX, int chunkZ);

    /**
     * Check if a chunk location is inside the island's area.
     *
     * @param world       The world of the chunk.
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the range.
     */
    boolean isInside(World world, int chunkX, int chunkZ, int extraRadius);

    /**
     * Check if a chunk location is inside the island's area.
     *
     * @param world       The world of the chunk.
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the range.
     */
    boolean isInside(World world, int chunkX, int chunkZ, double extraRadius);

    /**
     * Check if a chunk location is inside the island's area.
     * Similar to {@link #isInside(WorldInfo, int, int, int)} or {@link #isInside(WorldInfo, int, int, double)} with extraRadius set to 0.
     *
     * @param worldInfo The world of the chunk.
     * @param chunkX    The x-coords of the chunk.
     * @param chunkZ    The z-coords of the chunk.
     */
    boolean isInside(WorldInfo worldInfo, int chunkX, int chunkZ);

    /**
     * Check if a chunk location is inside the island's area.
     *
     * @param worldInfo   The world of the chunk.
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the range.
     */
    boolean isInside(WorldInfo worldInfo, int chunkX, int chunkZ, int extraRadius);

    /**
     * Check if a chunk location is inside the island's area.
     *
     * @param worldInfo   The world of the chunk.
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the range.
     */
    boolean isInside(WorldInfo worldInfo, int chunkX, int chunkZ, double extraRadius);

    /**
     * Check if a chunk position is inside the island's area.
     * The world in this case is ignored.
     * Similar to {@link #isInside(int, int, int)} or {@link #isInside(int, int, double)} with extraRadius set to 0.
     *
     * @param chunkX The x-coords of the chunk.
     * @param chunkZ The z-coords of the chunk.
     */
    boolean isInside(int chunkX, int chunkZ);

    /**
     * Check if a chunk position is inside the island's area.
     * The world in this case is ignored.
     *
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the range.
     */
    boolean isInside(int chunkX, int chunkZ, int extraRadius);

    /**
     * Check if a chunk position is inside the island's area.
     * The world in this case is ignored.
     *
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the range.
     */
    boolean isInside(int chunkX, int chunkZ, double extraRadius);

    /**
     * Check if the location is inside the island's protected area.
     *
     * @param location The location to check.
     */
    boolean isInsideRange(Location location);

    /**
     * Check if the location is inside the island's protected area.
     *
     * @param location    The location to check.
     * @param extraRadius Add extra radius to the protected range.
     */
    boolean isInsideRange(Location location, int extraRadius);

    /**
     * Check if the location is inside the island's protected area.
     *
     * @param location    The location to check.
     * @param extraRadius Add extra radius to the protected range.
     */
    boolean isInsideRange(Location location, double extraRadius);

    /**
     * Check if the position is inside the island's protected area.
     * The world in this case is ignored.
     *
     * @param blockPosition The position to check.
     */
    boolean isInsideRange(BlockPosition blockPosition);

    /**
     * Check if the position is inside the island's protected area.
     * The world in this case is ignored.
     *
     * @param blockPosition The position to check.
     * @param extraRadius   Add extra radius to the protected range.
     */
    boolean isInsideRange(BlockPosition blockPosition, int extraRadius);

    /**
     * Check if the position is inside the island's protected area.
     * The world in this case is ignored.
     *
     * @param blockPosition The position to check.
     * @param extraRadius   Add extra radius to the protected range.
     */
    boolean isInsideRange(BlockPosition blockPosition, double extraRadius);

    /**
     * Check if the position is inside the island's protected area.
     * The world in this case is ignored.
     *
     * @param worldPosition The position to check.
     */
    boolean isInsideRange(WorldPosition worldPosition);

    /**
     * Check if the position is inside the island's protected area.
     * The world in this case is ignored.
     *
     * @param worldPosition The position to check.
     * @param extraRadius   Add extra radius to the protected range.
     */
    boolean isInsideRange(WorldPosition worldPosition, int extraRadius);

    /**
     * Check if the position is inside the island's protected area.
     * The world in this case is ignored.
     *
     * @param worldPosition The position to check.
     * @param extraRadius   Add extra radius to the protected range.
     */
    boolean isInsideRange(WorldPosition worldPosition, double extraRadius);

    /**
     * Check if the chunk is inside the island's protected area.
     *
     * @param chunk The chunk to check.
     */
    boolean isInsideRange(Chunk chunk);

    /**
     * Check if a chunk location is inside the island's protected area.
     * Similar to {@link #isInside(World, int, int, int)} or {@link #isInside(World, int, int, double)} with extraRadius set to 0.
     *
     * @param world  The world of the chunk.
     * @param chunkX The x-coords of the chunk.
     * @param chunkZ The z-coords of the chunk.
     */
    boolean isInsideRange(World world, int chunkX, int chunkZ);

    /**
     * Check if a chunk location is inside the island's protected area.
     *
     * @param world       The world of the chunk.
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the protected range.
     */
    boolean isInsideRange(World world, int chunkX, int chunkZ, int extraRadius);

    /**
     * Check if a chunk location is inside the island's protected area.
     *
     * @param world       The world of the chunk.
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the protected range.
     */
    boolean isInsideRange(World world, int chunkX, int chunkZ, double extraRadius);

    /**
     * Check if a chunk location is inside the island's protected area.
     * Similar to {@link #isInside(WorldInfo, int, int, int)} or {@link #isInside(WorldInfo, int, int, double)} with extraRadius set to 0.
     *
     * @param worldInfo The world of the chunk.
     * @param chunkX    The x-coords of the chunk.
     * @param chunkZ    The z-coords of the chunk.
     */
    boolean isInsideRange(WorldInfo worldInfo, int chunkX, int chunkZ);

    /**
     * Check if a chunk location is inside the island's protected area.
     *
     * @param worldInfo   The world of the chunk.
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the protected range.
     */
    boolean isInsideRange(WorldInfo worldInfo, int chunkX, int chunkZ, int extraRadius);

    /**
     * Check if a chunk location is inside the island's protected area.
     *
     * @param worldInfo   The world of the chunk.
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the protected range.
     */
    boolean isInsideRange(WorldInfo worldInfo, int chunkX, int chunkZ, double extraRadius);

    /**
     * Check if a chunk position is inside the island's protected area.
     * The world in this case is ignored.
     * Similar to {@link #isInside(int, int, int)} or {@link #isInside(int, int, double)} with extraRadius set to 0.
     *
     * @param chunkX The x-coords of the chunk.
     * @param chunkZ The z-coords of the chunk.
     */
    boolean isInsideRange(int chunkX, int chunkZ);

    /**
     * Check if a chunk position is inside the island's protected area.
     * The world in this case is ignored.
     *
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the protected range.
     */
    boolean isInsideRange(int chunkX, int chunkZ, int extraRadius);

    /**
     * Check if a chunk position is inside the island's protected area.
     * The world in this case is ignored.
     *
     * @param chunkX      The x-coords of the chunk.
     * @param chunkZ      The z-coords of the chunk.
     * @param extraRadius Add extra radius to the protected range.
     */
    boolean isInsideRange(int chunkX, int chunkZ, double extraRadius);

    /**
     * Is the normal world enabled for the island?
     *
     * @deprecated See {@link #isDimensionEnabled(Dimension)}
     */
    @Deprecated
    boolean isNormalEnabled();

    /**
     * Enable/disable the normal world for the island.
     *
     * @deprecated See {@link #setDimensionEnabled(Dimension, boolean)}
     */
    @Deprecated
    void setNormalEnabled(boolean enabled);

    /**
     * Is the nether world enabled for the island?
     *
     * @deprecated See {@link #isDimensionEnabled(Dimension)}
     */
    @Deprecated
    boolean isNetherEnabled();

    /**
     * Enable/disable the nether world for the island.
     *
     * @deprecated See {@link #setDimensionEnabled(Dimension, boolean)}
     */
    @Deprecated
    void setNetherEnabled(boolean enabled);

    /**
     * Is the end world enabled for the island?
     *
     * @deprecated See {@link #isDimensionEnabled(Dimension)}
     */
    @Deprecated
    boolean isEndEnabled();

    /**
     * Enable/disable the end world for the island.
     *
     * @deprecated See {@link #setDimensionEnabled(Dimension, boolean)}
     */
    @Deprecated
    void setEndEnabled(boolean enabled);

    /**
     * Checks if a specific dimension is enabled for the island
     *
     * @param dimension The dimension to check.
     */
    boolean isDimensionEnabled(Dimension dimension);

    /**
     * Enable/disable a world for the island.
     *
     * @param dimension The dimension to enable/disable.
     * @param enabled   Status.
     */
    void setDimensionEnabled(Dimension dimension, boolean enabled);

    /**
     * Get the unlocked worlds.
     */
    Collection<Dimension> getUnlockedWorlds();

    /*
     *  Permissions related methods
     */

    /**
     * Check if a CommandSender has a permission.
     *
     * @param sender          The command-sender to check.
     * @param islandPrivilege The permission to check.
     */
    boolean hasPermission(CommandSender sender, IslandPrivilege islandPrivilege);

    /**
     * Check if a player has a permission.
     *
     * @param superiorPlayer  The player to check.
     * @param islandPrivilege The permission to check.
     */
    boolean hasPermission(SuperiorPlayer superiorPlayer, IslandPrivilege islandPrivilege);

    /**
     * Check if a role has a permission.
     *
     * @param playerRole      The role to check.
     * @param islandPrivilege The permission to check.
     */
    boolean hasPermission(PlayerRole playerRole, IslandPrivilege islandPrivilege);

    /**
     * Set a permission to a specific role.
     *
     * @param playerRole      The role to set the permission to.
     * @param islandPrivilege The permission to set.
     * @param value           The value to give the permission (Unused)
     * @deprecated See {@link #setPermission(PlayerRole, IslandPrivilege)}
     */
    @Deprecated
    void setPermission(PlayerRole playerRole, IslandPrivilege islandPrivilege, boolean value);

    /**
     * Set a permission to a specific role.
     *
     * @param playerRole      The role to set the permission to.
     * @param islandPrivilege The permission to set.
     */
    void setPermission(PlayerRole playerRole, IslandPrivilege islandPrivilege);

    /**
     * Reset the roles permissions to default values.
     */
    void resetPermissions();

    /**
     * Set a permission to a specific player.
     *
     * @param superiorPlayer  The player to set the permission to.
     * @param islandPrivilege The permission to set.
     * @param value           The value to give the permission.
     */
    void setPermission(SuperiorPlayer superiorPlayer, IslandPrivilege islandPrivilege, boolean value);

    /**
     * Reset player permissions to default values.
     */
    void resetPermissions(SuperiorPlayer superiorPlayer);

    /**
     * Get the permission-node of a player.
     *
     * @param superiorPlayer The player to check.
     */
    PermissionNode getPermissionNode(SuperiorPlayer superiorPlayer);

    /**
     * Get the required role for a specific permission.
     *
     * @param islandPrivilege The permission to check.
     */
    PlayerRole getRequiredPlayerRole(IslandPrivilege islandPrivilege);

    /**
     * Get all the custom player permissions of the island.
     */
    Map<SuperiorPlayer, PermissionNode> getPlayerPermissions();

    /**
     * Get the permissions and their required roles.
     */
    Map<IslandPrivilege, PlayerRole> getRolePermissions();

    /*
     *  General methods
     */

    /**
     * Check whether the island is the spawn island.
     */
    boolean isSpawn();

    /**
     * Get the name of the island in respect to color-support.
     * This method will call {@link #getFormattedName()} or {@link #getStrippedName()}, depends on color-support.
     */
    String getName();

    /**
     * Get the name of the island in its stripped form.
     *
     * @deprecated See {@link #getStrippedName()}
     */
    @Deprecated
    String getRawName();

    /**
     * Get the name of the island in its stripped form.
     * Unlike {@link #getName()}, this method will always return the stripped form of the name.
     */
    String getStrippedName();

    /**
     * Get the name of the island in its color-formatted form.
     * Unlike {@link #getName()}, this method will always return the color-formatted form of the name.
     */
    String getFormattedName();

    /**
     * Set the name of the island.
     *
     * @param islandName The name to set.
     */
    void setName(String islandName);

    /**
     * Get the description of the island.
     */
    String getDescription();

    /**
     * Set the description of the island.
     *
     * @param description The description to set.
     */
    void setDescription(String description);

    /**
     * Disband the island.
     */
    void disbandIsland();

    /**
     * Transfer the island's leadership to another player.
     *
     * @param superiorPlayer The player to transfer the leadership to.
     * @return True if the transfer was succeed, otherwise false.
     */
    boolean transferIsland(SuperiorPlayer superiorPlayer);

    /**
     * Replace a player with a new player.
     *
     * @param originalPlayer The old player to be replaced.
     * @param newPlayer      The new player.
     *                       If null, the original player should just be removed.
     *                       If this is the owner of the island, the island will be disbanded.
     */
    void replacePlayers(SuperiorPlayer originalPlayer, @Nullable SuperiorPlayer newPlayer);

    /**
     * Update the border of all the players inside the island.
     */
    void updateBorder();

    /**
     * Update the fly status for a player on this island.
     *
     * @param superiorPlayer The player to update.
     */
    void updateIslandFly(SuperiorPlayer superiorPlayer);

    /**
     * Get the island radius of the island in respect to the {@link SettingsManager#isBuildOutsideIsland()}.
     */
    int getIslandSize();

    /**
     * Get the island radius of the island without respecting the {@link SettingsManager#isBuildOutsideIsland()}.
     */
    int getEffectiveIslandSize();

    /**
     * Get the island radius of the island that was set with a command.
     *
     * @return The custom radius, or -2 if there is no custom radius and the radius comes from upgrades.
     */
    int getIslandSizeRaw();

    /**
     * Set the radius of the island.
     *
     * @param islandSize The radius for the island.
     */
    void setIslandSize(int islandSize);

    /**
     * Get the discord that is associated with the island.
     */
    String getDiscord();

    /**
     * Set the discord that will be associated with the island.
     *
     * @param discord The discord to set.
     */
    void setDiscord(String discord);

    /**
     * Get the paypal that is associated with the island.
     */
    String getPaypal();

    /**
     * Get the paypal that will be associated with the island.
     *
     * @param paypal The paypal to set.
     */
    void setPaypal(String paypal);

    /**
     * Get the biome of the island.
     *
     * @deprecated See {@link #getBiome(Dimension)}
     */
    @Deprecated
    Biome getBiome();

    /**
     * Get tge biome of the island in the dimension.
     */
    Biome getBiome(Dimension dimension);

    /**
     * Change the biome of the island.
     *
     * @deprecated See {@link #setBiome(Dimension, Biome)}
     */
    @Deprecated
    void setBiome(Biome biome);

    /**
     * Change the biome of the island.
     *
     * @param updateBlocks Whether the blocks get updated or not.
     * @deprecated See {@link #setBiome(Dimension, Biome, int)}
     */
    @Deprecated
    void setBiome(Biome biome, boolean updateBlocks);

    /**
     * Change the biome of the island in the dimension.
     *
     * @param dimension The dimension to change the biome in.
     * @param biome     The biome to set.
     */
    void setBiome(Dimension dimension, Biome biome);

    /**
     * Change the biome of the island in the dimension.
     *
     * @param dimension The dimension to change the biome in.
     * @param biome     The biome to set.
     * @param flags     See {@link IslandBiomeFlags}
     */
    void setBiome(Dimension dimension, Biome biome, @IslandBiomeFlags int flags);

    /**
     * Check whether the island is locked to visitors.
     */
    boolean isLocked();

    /**
     * Lock or unlock the island to visitors.
     *
     * @param locked Whether the island should be locked to visitors.
     */
    void setLocked(boolean locked);

    /**
     * Check whether the island is ignored in the top islands.
     */
    boolean isIgnored();

    /**
     * Ignore or unignore the island in the top islands.
     *
     * @param ignored Whether the island should be ignored in the top islands.
     */
    void setIgnored(boolean ignored);

    /**
     * Send a message to all the members of the island.
     *
     * @param message The message to send.
     */
    void sendMessage(String message);

    /**
     * Send a message to all the members of the island.
     *
     * @param message        The message to send.
     * @param ignoredMembers An array of ignored members.
     */
    void sendMessage(String message, UUID... ignoredMembers);

    /**
     * Send a message component to all the members of the island.
     *
     * @param messageComponent The message component to send.
     */
    void sendMessage(IMessageComponent messageComponent);

    /**
     * Send a message component to all the members of the island.
     *
     * @param messageComponent The message component to send.
     * @param args             Arguments for the message component.
     */
    void sendMessage(IMessageComponent messageComponent, Object... args);

    /**
     * Send a message component to all the members of the island.
     *
     * @param messageComponent The message component to send.
     * @param ignoredMembers   An array of ignored members.
     */
    void sendMessage(IMessageComponent messageComponent, List<UUID> ignoredMembers);

    /**
     * Send a message component to all the members of the island.
     *
     * @param messageComponent The message component to send.
     * @param ignoredMembers   An array of ignored members.
     * @param args             Arguments for the message component.
     */
    void sendMessage(IMessageComponent messageComponent, List<UUID> ignoredMembers, Object... args);

    /**
     * Send a title to all the members of the island.
     *
     * @param title    The title text to send.
     * @param subtitle The subtitle text to send.
     * @param fadeIn   The duration of the fade-in phase, in ticks.
     * @param stay     The duration of the stay phase, in ticks.
     * @param fadeOut  The duration of the fade-out phase, in ticks.
     */
    void sendTitle(@Nullable String title, @Nullable String subtitle, int fadeIn, int stay, int fadeOut);

    /**
     * Send a title to all the members of the island.
     *
     * @param title          The title text to send.
     * @param subtitle       The subtitle text to send.
     * @param fadeIn         The duration of the fade-in phase, in ticks.
     * @param stay           The duration of the stay phase, in ticks.
     * @param fadeOut        The duration of the fade-out phase, in ticks.
     * @param ignoredMembers An array of ignored members.
     */
    void sendTitle(@Nullable String title, @Nullable String subtitle, int fadeIn, int stay, int fadeOut, UUID... ignoredMembers);

    /**
     * Execute a command on all the members of the island.
     * You can use {player-name} as a placeholder for the member's name.
     *
     * @param command           The command to execute.
     * @param onlyOnlineMembers Whether the command should be executed only for online members.
     */
    void executeCommand(String command, boolean onlyOnlineMembers);

    /**
     * Execute a command on all the members of the island.
     * You can use {player-name} as a placeholder for the member's name.
     *
     * @param command           The command to execute.
     * @param onlyOnlineMembers Whether the command should be executed only for online members.
     * @param ignoredMembers    An array of ignored members.
     */
    void executeCommand(String command, boolean onlyOnlineMembers, UUID... ignoredMembers);

    /**
     * Update the last time the island was used.
     */
    void updateLastTime();

    /**
     * Check whether the island is currently active.
     * Active islands are islands that have at least one island member online.
     */
    boolean isCurrentlyActive();

    /**
     * Flag the island as a currently active island.
     */
    void setCurrentlyActive();

    /**
     * Set whether the island is currently active.
     * Active islands are islands that have at least one island member online.
     *
     * @param active Whether the island is active.
     */
    void setCurrentlyActive(boolean active);

    /**
     * Get the last time the island was updated.
     * In case the island is active, -1 will be returned.
     */
    long getLastTimeUpdate();

    /**
     * Set the last time the island was updated.
     *
     * @param lastTimeUpdate The last time the island was updated.
     */
    void setLastTimeUpdate(long lastTimeUpdate);

    /*
     *  Bank related methods
     */

    /**
     * Get the bank of the island.
     */
    IslandBank getIslandBank();

    /**
     * Give the bank interest to this island.
     *
     * @param checkOnlineOwner Check if the island-owner was online recently.
     * @return Whether the money was given.
     */
    boolean giveInterest(boolean checkOnlineOwner);

    /**
     * Get the last time that the bank interest was given.
     */
    long getLastInterestTime();

    /**
     * Set the last time that the bank interest was given.
     *
     * @param lastInterest The time it was given.
     */
    void setLastInterestTime(long lastInterest);

    /**
     * Get the duration until the bank interest will be given again, in seconds
     */
    long getNextInterest();

    /**
     * Get the limit of the bank.
     *
     * @return The limit, or -1 if there is no limit.
     */
    BigDecimal getBankLimit();

    /**
     * Get the limit of the bank that was set using a command.
     *
     * @return The custom limit, or -2 if there is no custom limit and the limit comes from upgrades.
     * A custom limit of -1 means no limit.
     */
    BigDecimal getBankLimitRaw();

    /**
     * Set a new limit for the bank.
     * The limit is saved as a custom limit, which is used instead of the limit from upgrades.
     *
     * @param bankLimit The limit to set. Use -1 to remove the limit; any lower value is set as -1.
     */
    void setBankLimit(BigDecimal bankLimit);

    /*
     *  Level & Worth related methods
     */

    /**
     * Get the level of the island.
     */
    BigDecimal getIslandLevel();

    /**
     * Get the level value of the island, excluding the bonus level.
     */
    BigDecimal getRawLevel();

    /**
     * Get the bonus level of the island.
     */
    BigDecimal getBonusLevel();

    /**
     * Set a bonus level for the island.
     *
     * @param bonusLevel The bonus to give.
     */
    void setBonusLevel(BigDecimal bonusLevel);

    /**
     * Get the worth value of the island, including the money in the bank.
     */
    BigDecimal getWorth();

    /**
     * Get the worth value of the island, excluding bonus worth and the money in the bank.
     */
    BigDecimal getRawWorth();

    /**
     * Get the bonus worth of the island.
     */
    BigDecimal getBonusWorth();

    /**
     * Set a bonus worth for the island.
     *
     * @param bonusWorth The bonus to give.
     */
    void setBonusWorth(BigDecimal bonusWorth);

    /**
     * Check whether the island is being recalculated currently.
     */
    boolean isBeingRecalculated();

    /**
     * Recalculate the island's worth value.
     *
     * @param asker The player who makes the operation.
     */
    void calcIslandWorth(@Nullable SuperiorPlayer asker);

    /**
     * Recalculate the island's worth value.
     *
     * @param asker    The player who makes the operation.
     * @param callback Runnable which will be ran when process is finished.
     */
    void calcIslandWorth(@Nullable SuperiorPlayer asker, @Nullable Runnable callback);

    /**
     * Get the calculation algorithm used by this island.
     */
    IslandCalculationAlgorithm getCalculationAlgorithm();

    /*
     *  Blocks related methods
     */

    /**
     * Handle a placement of a block.
     * This will save the block counts and update the last time status of the island.
     *
     * @param block The block that was placed.
     */
    void handleBlockPlace(Block block);

    /**
     * Handle a placement of a block.
     * This will save the block counts and update the last time status of the island.
     *
     * @param block The block that was placed.
     * @return The result of the block place.
     */
    BlockChangeResult handleBlockPlaceWithResult(Block block);

    /**
     * Handle a placement of a block's key.
     * This will save the block counts and update the last time status of the island.
     *
     * @param key The block's key that was placed.
     */
    void handleBlockPlace(Key key);

    /**
     * Handle a placement of a block's key.
     * This will save the block counts and update the last time status of the island.
     *
     * @param key The block's key that was placed.
     * @return The result of the block place.
     */
    BlockChangeResult handleBlockPlaceWithResult(Key key);

    /**
     * Handle a placement of a block with a specific amount.
     * This will save the block counts and update the last time status of the island.
     *
     * @param block  The block that was placed.
     * @param amount The amount of the block.
     */
    void handleBlockPlace(Block block, @Size int amount);

    /**
     * Handle a placement of a block with a specific amount.
     * This will save the block counts and update the last time status of the island.
     *
     * @param block  The block that was placed.
     * @param amount The amount of the block.
     * @return The result of the block place.
     */
    BlockChangeResult handleBlockPlaceWithResult(Block block, @Size int amount);

    /**
     * Handle a placement of a block's key with a specific amount.
     * This will save the block counts and update the last time status of the island.
     *
     * @param key    The block's key that was placed.
     * @param amount The amount of the block.
     */
    void handleBlockPlace(Key key, @Size int amount);

    /**
     * Handle a placement of a block's key with a specific amount.
     * This will save the block counts and update the last time status of the island.
     *
     * @param key    The block's key that was placed.
     * @param amount The amount of the block.
     * @return The result of the block place.
     */
    BlockChangeResult handleBlockPlaceWithResult(Key key, @Size int amount);

    /**
     * Handle a placement of a block with a specific amount.
     *
     * @param block  The block that was placed.
     * @param amount The amount of the block.
     * @param flags  See {@link IslandBlockFlags}
     */
    void handleBlockPlace(Block block, @Size int amount, @IslandBlockFlags int flags);

    /**
     * Handle a placement of a block with a specific amount.
     *
     * @param block  The block that was placed.
     * @param amount The amount of the block.
     * @param flags  See {@link IslandBlockFlags}
     * @return The result of the block place.
     */
    BlockChangeResult handleBlockPlaceWithResult(Block block, @Size int amount, @IslandBlockFlags int flags);

    /**
     * Handle a placement of a block's key with a specific amount.
     *
     * @param key    The block's key that was placed.
     * @param amount The amount of the block.
     * @param flags  See {@link IslandBlockFlags}
     */
    void handleBlockPlace(Key key, @Size int amount, @IslandBlockFlags int flags);

    /**
     * Handle a placement of a block's key with a specific amount.
     *
     * @param key    The block's key that was placed.
     * @param amount The amount of the block.
     * @param flags  See {@link IslandBlockFlags}
     * @return The result of the block place.
     */
    BlockChangeResult handleBlockPlaceWithResult(Key key, @Size int amount, @IslandBlockFlags int flags);

    /**
     * Handle a placement of a block with a specific amount.
     * This will update the last time status of the island.
     *
     * @param block  The block that was placed.
     * @param amount The amount of the block.
     * @param save   Whether the block counts should be saved into database.
     * @deprecated See {@link #handleBlockPlace(Block, int, int)}
     */
    @Deprecated
    void handleBlockPlace(Block block, @Size int amount, boolean save);

    /**
     * Handle a placement of a block's key with a specific amount.
     * This will update the last time status of the island.
     *
     * @param key    The block's key that was placed.
     * @param amount The amount of the block.
     * @param save   Whether the block counts should be saved into database.
     * @deprecated See {@link #handleBlockPlace(Key, int, int)}
     */
    @Deprecated
    void handleBlockPlace(Key key, @Size int amount, boolean save);

    /**
     * Handle a placement of a block's key with a specific amount.
     * This will update the last time status of the island.
     *
     * @param key    The block's key that was placed.
     * @param amount The amount of the block.
     * @param save   Whether the block counts should be saved into database.
     * @deprecated See {@link #handleBlockPlace(Key, int, int)}
     */
    @Deprecated
    void handleBlockPlace(Key key, @Size BigInteger amount, boolean save);

    /**
     * Handle a placement of a block's key with a specific amount.
     *
     * @param key                  The block's key that was placed.
     * @param amount               The amount of the block.
     * @param save                 Whether the block counts should be saved into database.
     * @param updateLastTimeStatus Whether to update last time island was updated or not.
     * @deprecated See {@link #handleBlockPlace(Key, int, int)}
     */
    @Deprecated
    void handleBlockPlace(Key key, @Size BigInteger amount, boolean save, boolean updateLastTimeStatus);

    /**
     * Handle placements of many blocks in one time.
     * This will save the block counts and update the last time status of the island.
     *
     * @param blocks All the blocks to place.
     */
    void handleBlocksPlace(Map<Key, Integer> blocks);

    /**
     * Handle placements of many blocks in one time.
     * This will save the block counts and update the last time status of the island.
     *
     * @param blocks All the blocks to place.
     * @return Results per block key. Only non-successful results will be returned.
     */
    Map<Key, BlockChangeResult> handleBlocksPlaceWithResult(Map<Key, Integer> blocks);

    /**
     * Handle placements of many blocks in one time.
     *
     * @param blocks All the blocks to place.
     * @param flags  See {@link IslandBlockFlags}
     */
    void handleBlocksPlace(Map<Key, Integer> blocks, @IslandBlockFlags int flags);

    /**
     * Handle placements of many blocks in one time.
     *
     * @param blocks All the blocks to place.
     * @param flags  See {@link IslandBlockFlags}
     * @return Results per block key. Only non-successful results will be returned.
     */
    Map<Key, BlockChangeResult> handleBlocksPlaceWithResult(Map<Key, Integer> blocks, @IslandBlockFlags int flags);

    /**
     * Handle a break of a block.
     * This will save the block counts and update the last time status of the island.
     *
     * @param block The block that was broken.
     */
    void handleBlockBreak(Block block);

    /**
     * Handle a break of a block.
     * This will save the block counts and update the last time status of the island.
     *
     * @param block The block that was broken.
     * @return The result of the block place.
     */
    BlockChangeResult handleBlockBreakWithResult(Block block);

    /**
     * Handle a break of a block's key.
     * This will save the block counts and update the last time status of the island.
     *
     * @param key The block's key that was broken.
     */
    void handleBlockBreak(Key key);

    /**
     * Handle a break of a block's key.
     * This will save the block counts and update the last time status of the island.
     *
     * @param key The block's key that was broken.
     * @return The result of the block place.
     */
    BlockChangeResult handleBlockBreakWithResult(Key key);

    /**
     * Handle a break of a block with a specific amount.
     * This will save the block counts and update the last time status of the island.
     *
     * @param block  The block that was broken.
     * @param amount The amount of the block.
     */
    void handleBlockBreak(Block block, @Size int amount);

    /**
     * Handle a break of a block with a specific amount.
     * This will save the block counts and update the last time status of the island.
     *
     * @param block  The block that was broken.
     * @param amount The amount of the block.
     * @return The result of the block place.
     */
    BlockChangeResult handleBlockBreakWithResult(Block block, @Size int amount);

    /**
     * Handle a break of a block's key with a specific amount.
     * This will save the block counts and update the last time status of the island.
     *
     * @param key    The block's key that was broken.
     * @param amount The amount of the block.
     */
    void handleBlockBreak(Key key, @Size int amount);

    /**
     * Handle a break of a block's key with a specific amount.
     * This will save the block counts and update the last time status of the island.
     *
     * @param key    The block's key that was broken.
     * @param amount The amount of the block.
     * @return The result of the block place.
     */
    BlockChangeResult handleBlockBreakWithResult(Key key, @Size int amount);

    /**
     * Handle a break of a block with a specific amount.
     *
     * @param block  The block that was broken.
     * @param amount The amount of the block.
     * @param flags  See {@link IslandBlockFlags}
     */
    void handleBlockBreak(Block block, @Size int amount, @IslandBlockFlags int flags);

    /**
     * Handle a break of a block with a specific amount.
     *
     * @param block  The block that was broken.
     * @param amount The amount of the block.
     * @param flags  See {@link IslandBlockFlags}
     */
    BlockChangeResult handleBlockBreakWithResult(Block block, @Size int amount, @IslandBlockFlags int flags);

    /**
     * Handle a break of a block's key with a specific amount.
     *
     * @param key    The block's key that was broken.
     * @param amount The amount of the block.
     * @param flags  See {@link IslandBlockFlags}
     */
    void handleBlockBreak(Key key, @Size int amount, @IslandBlockFlags int flags);

    /**
     * Handle a break of a block's key with a specific amount.
     *
     * @param key    The block's key that was broken.
     * @param amount The amount of the block.
     * @param flags  See {@link IslandBlockFlags}
     */
    BlockChangeResult handleBlockBreakWithResult(Key key, @Size int amount, @IslandBlockFlags int flags);

    /**
     * Handle a break of a block with a specific amount.
     * This will update the last time status of the island.
     *
     * @param block  The block that was broken.
     * @param amount The amount of the block.
     * @param save   Whether the block counts should be saved into the database.
     * @deprecated See {@link #handleBlockBreak(Block, int, int)}
     */
    @Deprecated
    void handleBlockBreak(Block block, @Size int amount, boolean save);

    /**
     * Handle a break of a block with a specific amount.
     * This will update the last time status of the island.
     *
     * @param key    The block's key that was broken.
     * @param amount The amount of the block.
     * @param save   Whether the block counts should be saved into the database.
     * @deprecated See {@link #handleBlockBreak(Key, int, int)}
     */
    @Deprecated
    void handleBlockBreak(Key key, @Size int amount, boolean save);

    /**
     * Handle a break of a block with a specific amount.
     * This will update the last time status of the island.
     *
     * @param key    The block's key that was broken.
     * @param amount The amount of the block.
     * @param save   Whether the block counts should be saved into the database.
     * @deprecated See {@link #handleBlockBreak(Key, int, int)}
     */
    @Deprecated
    void handleBlockBreak(Key key, @Size BigInteger amount, boolean save);

    /**
     * Handle break of many blocks in one time.
     * This will save the block counts and update the last time status of the island.
     *
     * @param blocks All the blocks to break.
     */
    void handleBlocksBreak(Map<Key, Integer> blocks);

    /**
     * Handle break of many blocks in one time.
     * This will save the block counts and update the last time status of the island.
     *
     * @param blocks All the blocks to break.
     * @return Results per block key. Only non-successful results will be returned.
     */
    Map<Key, BlockChangeResult> handleBlocksBreakWithResult(Map<Key, Integer> blocks);

    /**
     * Handle break of many blocks in one time.
     *
     * @param blocks All the blocks to break.
     * @param flags  See {@link IslandBlockFlags}
     */
    void handleBlocksBreak(Map<Key, Integer> blocks, @IslandBlockFlags int flags);

    /**
     * Handle break of many blocks in one time.
     *
     * @param blocks All the blocks to break.
     * @param flags  See {@link IslandBlockFlags}
     * @return Results per block key. Only non-successful results will be returned.
     */
    Map<Key, BlockChangeResult> handleBlocksBreakWithResult(Map<Key, Integer> blocks, @IslandBlockFlags int flags);

    /**
     * Check whether a chunk has blocks inside it.
     *
     * @param world  The world of the chunk.
     * @param chunkX The x-coords of the chunk.
     * @param chunkZ The z-coords of the chunk.
     */
    boolean isChunkDirty(World world, int chunkX, int chunkZ);

    /**
     * Check whether a chunk has blocks inside it.
     *
     * @param worldName The name of the world of the chunk.
     * @param chunkX    The x-coords of the chunk.
     * @param chunkZ    The z-coords of the chunk.
     */
    boolean isChunkDirty(String worldName, int chunkX, int chunkZ);

    /**
     * Check whether a chunk has blocks inside it.
     *
     * @param worldInfo The world of the chunk.
     * @param chunkX    The x-coords of the chunk.
     * @param chunkZ    The z-coords of the chunk.
     */
    boolean isChunkDirty(WorldInfo worldInfo, int chunkX, int chunkZ);

    /**
     * Mark a chunk as it has blocks inside it.
     *
     * @param world  The world of the chunk.
     * @param chunkX The x-coords of the chunk.
     * @param chunkZ The z-coords of the chunk.
     * @param save   Whether to save the changes to database.
     */
    void markChunkDirty(World world, int chunkX, int chunkZ, boolean save);

    /**
     * Mark a chunk as it has blocks inside it.
     *
     * @param worldInfo The world of the chunk.
     * @param chunkX    The x-coords of the chunk.
     * @param chunkZ    The z-coords of the chunk.
     * @param save      Whether to save the changes to database.
     */
    void markChunkDirty(WorldInfo worldInfo, int chunkX, int chunkZ, boolean save);

    /**
     * Mark a chunk as it has no blocks inside it.
     *
     * @param world  The world of the chunk.
     * @param chunkX The x-coords of the chunk.
     * @param chunkZ The z-coords of the chunk.
     * @param save   Whether to save the changes to database.
     */
    void markChunkEmpty(World world, int chunkX, int chunkZ, boolean save);

    /**
     * Mark a chunk as it has no blocks inside it.
     *
     * @param worldInfo The world of the chunk.
     * @param chunkX    The x-coords of the chunk.
     * @param chunkZ    The z-coords of the chunk.
     * @param save      Whether to save the changes to database.
     */
    void markChunkEmpty(WorldInfo worldInfo, int chunkX, int chunkZ, boolean save);

    /**
     * Get the amount of blocks that are on the island.
     *
     * @param key The block's key to check.
     */
    BigInteger getBlockCountAsBigInteger(Key key);

    /**
     * Get the amount of blocks that are on the island.
     * Unlike getBlockCount(Key), this method returns the count for
     * the exactly block that is given as a parameter.
     *
     * @param key The block's key to check.
     */
    BigInteger getExactBlockCountAsBigInteger(Key key);

    /**
     * Get all the blocks that are on the island.
     */
    Map<Key, BigInteger> getBlockCountsAsBigInteger();

    /**
     * Clear all the block counts of the island.
     */
    void clearBlockCounts();

    /**
     * Get the blocks-tracker used by this island.
     */
    IslandBlocksTrackerAlgorithm getBlocksTracker();

    /**
     * Get all the blocks limits for the island.
     * A limit of -1 means no limit.
     */
    Map<Key, Integer> getBlocksLimits();

    /**
     * Get all the custom blocks limits for the island.
     * A limit of -1 means no limit.
     */
    Map<Key, Integer> getCustomBlocksLimits();

    /**
     * Get the block limit of a block.
     *
     * @param key The block's key to check.
     * @return The limit, or -1 if there is no limit.
     */
    int getBlockLimit(Key key);

    /**
     * Get the block limit of a block that was set using a command.
     * Like {@link #getBlockLimit(Key)}, a key with data that has no limit uses its global key.
     * See {@link #getExactBlockLimitRaw(Key)}.
     *
     * @param key The block's key to check.
     * @return The custom limit, or -2 if there is no custom limit and the limit comes from upgrades.
     * A custom limit of -1 means no limit.
     */
    int getBlockLimitRaw(Key key);

    /**
     * Get the block limit of a block.
     * Unlike getBlockLimit(Key), this method returns the count for
     * the exactly block that is given as a parameter.
     *
     * @param key The block's key to check.
     */
    int getExactBlockLimit(Key key);

    /**
     * Get the block limit of a block that was set using a command.
     * Unlike {@link #getBlockLimitRaw(Key)}, this method checks only the exact block
     * that is given as a parameter, like {@link #getExactBlockLimit(Key)}.
     *
     * @param key The block's key to check.
     * @return The custom limit, or -2 if the block has no custom limit.
     * A custom limit of -1 means no limit.
     */
    int getExactBlockLimitRaw(Key key);

    /**
     * Get the block key used as a limit for another block key.
     *
     * @param key The block's key to check.
     */
    Key getBlockLimitKey(Key key);

    /**
     * Set the block limit of a block.
     * The limit is saved as a custom limit, which is used instead of the limit from upgrades.
     *
     * @param key   The block's key to set the limit to.
     * @param limit The limit to set. Use -1 for no limit; any lower value is set as -1.
     */
    void setBlockLimit(Key key, int limit);

    /**
     * Remove the custom limit of a block.
     *
     * @param key The block's key to remove it's limit.
     */
    void removeBlockLimit(Key key);

    /**
     * Clear all the custom block limits of the island.
     */
    void clearBlockLimits();

    /**
     * A method to check if a specific block has reached the limit.
     *
     * @param key The block's key to check.
     */
    boolean hasReachedBlockLimit(Key key);

    /**
     * A method to check if a specific block has reached the limit.
     *
     * @param key    The block's key to check.
     * @param amount Amount of the block to be placed.
     */
    boolean hasReachedBlockLimit(Key key, int amount);

    /**
     * Get the block category limit of a block category.
     *
     * @param blockCategory The block category to check.
     * @return The limit, or -1 if there is no limit.
     */
    int getBlockCategoryLimit(KeyCategory blockCategory);

    /**
     * Get the block category limit of a block category that was set using a command.
     *
     * @param blockCategory The block category to check.
     * @return The custom limit, or -2 if there is no custom limit and the limit comes from upgrades.
     * A custom limit of -1 means no limit.
     */
    int getBlockCategoryLimitRaw(KeyCategory blockCategory);

    /**
     * Get all the block category limits for the island.
     * A limit of -1 means no limit.
     */
    Map<KeyCategory, Integer> getBlockCategoryLimits();

    /**
     * Get all the custom block category limits for the island.
     * A limit of -1 means no limit.
     */
    Map<KeyCategory, Integer> getCustomBlockCategoryLimits();

    /**
     * Clear all the custom block category limits of the island.
     */
    void clearBlockCategoryLimits();

    /**
     * Set the block category limit of a block category.
     * The limit is saved as a custom limit, which is used instead of the limit from upgrades.
     *
     * @param blockCategory The block category to set the limit to.
     * @param limit         The limit to set. Use -1 for no limit; any lower value is set as -1.
     */
    void setBlockCategoryLimit(KeyCategory blockCategory, int limit);

    /**
     * Remove the custom limit of a block category.
     *
     * @param blockCategory The block category to remove it's limit.
     */
    void removeBlockCategoryLimit(KeyCategory blockCategory);

    /*
     *  Entities related methods
     */

    /**
     * Get the entities tracker used by the island.
     */
    IslandEntitiesTrackerAlgorithm getEntitiesTracker();

    /**
     * Get all the entities limits for the island.
     * A limit of -1 means no limit.
     */
    Map<Key, Integer> getEntitiesLimitsAsKeys();

    /**
     * Get all the custom entities limits for the island.
     * A limit of -1 means no limit.
     */
    Map<Key, Integer> getCustomEntitiesLimits();

    /**
     * Get the entity limit of an entity.
     *
     * @param entityType The entity's type to check.
     * @return The limit, or -1 if there is no limit.
     */
    int getEntityLimit(EntityType entityType);

    /**
     * Get the entity limit of an entity.
     *
     * @param key The key of the entity to check.
     * @return The limit, or -1 if there is no limit.
     */
    int getEntityLimit(Key key);

    /**
     * Get the entity limit of an entity that was set using a command.
     * Like {@link #getEntityLimit(Key)}, a key with data that has no limit uses its global key.
     * See {@link #getExactEntityLimitRaw(Key)}.
     *
     * @param key The key of the entity to check.
     * @return The custom limit, or -2 if there is no custom limit and the limit comes from upgrades.
     * A custom limit of -1 means no limit.
     */
    int getEntityLimitRaw(Key key);

    /**
     * Get the entity limit of an entity that was set using a command.
     * Unlike {@link #getEntityLimitRaw(Key)}, this method checks only the exact entity
     * that is given as a parameter.
     *
     * @param key The key of the entity to check.
     * @return The custom limit, or -2 if the entity has no custom limit.
     * A custom limit of -1 means no limit.
     */
    int getExactEntityLimitRaw(Key key);

    /**
     * Set the entity limit of an entity.
     * The limit is saved as a custom limit, which is used instead of the limit from upgrades.
     *
     * @param entityType The entity's type to set the limit to.
     * @param limit      The limit to set. Use -1 for no limit; any lower value is set as -1.
     */
    void setEntityLimit(EntityType entityType, int limit);

    /**
     * Set the entity limit of an entity.
     * The limit is saved as a custom limit, which is used instead of the limit from upgrades.
     *
     * @param key   The key of the entity to set the limit to.
     * @param limit The limit to set. Use -1 for no limit; any lower value is set as -1.
     */
    void setEntityLimit(Key key, int limit);

    /**
     * Remove the custom limit of an entity.
     *
     * @param key The entity's key to remove it's limit.
     */
    void removeEntityLimit(Key key);

    /**
     * Clear all the custom entities limits from the island.
     */
    void clearEntitiesLimits();

    /**
     * A method to check if a specific entity has reached the limit.
     *
     * @param entityType The entity's type to check.
     */
    CompletableFuture<Boolean> hasReachedEntityLimit(EntityType entityType);

    /**
     * A method to check if a specific entity has reached the limit.
     *
     * @param key The key of the entity to check.
     */
    CompletableFuture<Boolean> hasReachedEntityLimit(Key key);

    /**
     * A method to check if a specific entity has reached the limit.
     *
     * @param amount     The amount of entities that were added.
     * @param entityType The entity's type to check.
     */
    CompletableFuture<Boolean> hasReachedEntityLimit(EntityType entityType, int amount);

    /**
     * A method to check if a specific entity has reached the limit.
     *
     * @param amount The amount of entities that were added.
     * @param key    The key of the entity to check.
     */
    CompletableFuture<Boolean> hasReachedEntityLimit(Key key, int amount);

    /**
     * Get the entity category limit of an entity category.
     *
     * @param entityCategory The entity category to check.
     * @return The limit, or -1 if there is no limit.
     */
    int getEntityCategoryLimit(KeyCategory entityCategory);

    /**
     * Get the entity category limit of an entity category that was set using a command.
     *
     * @param entityCategory The entity category to check.
     * @return The custom limit, or -2 if there is no custom limit and the limit comes from upgrades.
     * A custom limit of -1 means no limit.
     */
    int getEntityCategoryLimitRaw(KeyCategory entityCategory);

    /**
     * Get all the entity category limits for the island.
     * A limit of -1 means no limit.
     */
    Map<KeyCategory, Integer> getEntityCategoryLimits();

    /**
     * Get all the custom entity category limits for the island.
     * A limit of -1 means no limit.
     */
    Map<KeyCategory, Integer> getCustomEntityCategoryLimits();

    /**
     * Clear all the custom entity category limits of the island.
     */
    void clearEntityCategoryLimits();

    /**
     * Set the entity category limit of an entity category.
     * The limit is saved as a custom limit, which is used instead of the limit from upgrades.
     *
     * @param entityCategory The entity category to set the limit to.
     * @param limit          The limit to set. Use -1 for no limit; any lower value is set as -1.
     */
    void setEntityCategoryLimit(KeyCategory entityCategory, int limit);

    /**
     * Remove the custom limit of an entity category.
     *
     * @param entityCategory The entity category to remove it's limit.
     */
    void removeEntityCategoryLimit(KeyCategory entityCategory);

    /*
     *  Upgrades related methods
     */

    /**
     * Get the level of an upgrade for the island.
     *
     * @param upgrade The upgrade to check.
     */
    UpgradeLevel getUpgradeLevel(Upgrade upgrade);

    /**
     * Set the level of an upgrade for the island.
     *
     * @param upgrade The upgrade to set the level.
     * @param level   The level to set.
     */
    void setUpgradeLevel(Upgrade upgrade, int level);

    /**
     * Get all the upgrades with their levels.
     */
    Map<String, Integer> getUpgrades();

    /**
     * Sync all the upgrade values again.
     * This will remove custom values that were set using the set commands.
     */
    void syncUpgrades();

    /**
     * Update the upgrade values from default values of config & upgrades file.
     */
    void updateUpgrades();

    /**
     * Get the last time the island was upgraded.
     */
    long getLastTimeUpgrade();

    /**
     * Check if the island has an active upgrade cooldown.
     */
    boolean hasActiveUpgradeCooldown();

    /*
     *  Multipliers related methods
     */

    /**
     * Get the crop-growth multiplier for the island.
     */
    double getCropGrowthMultiplier();

    /**
     * Get the crop-growth multiplier for the island that was set using a command.
     *
     * @return The custom multiplier, or -2 if there is no custom multiplier and the multiplier comes from upgrades.
     */
    double getCropGrowthRaw();

    /**
     * Set the crop-growth multiplier for the island.
     *
     * @param cropGrowth The multiplier to set.
     */
    void setCropGrowthMultiplier(double cropGrowth);

    /**
     * Get the experience-drops multiplier for the island.
     */
    double getExperienceDropsMultiplier();

    /**
     * Get the experience-drops multiplier for the island that was set using a command.
     *
     * @return The custom multiplier, or -2 if there is no custom multiplier and the multiplier comes from upgrades.
     */
    double getExperienceDropsRaw();

    /**
     * Set the experience-drops multiplier for the island.
     *
     * @param experienceDrops The multiplier to set.
     */
    void setExperienceDropsMultiplier(double experienceDrops);

    /**
     * Get the mob-drops multiplier for the island.
     */
    double getMobDropsMultiplier();

    /**
     * Get the mob-drops multiplier for the island that was set using a command.
     *
     * @return The custom multiplier, or -2 if there is no custom multiplier and the multiplier comes from upgrades.
     */
    double getMobDropsRaw();

    /**
     * Set the mob-drops multiplier for the island.
     *
     * @param mobDrops The multiplier to set.
     */
    void setMobDropsMultiplier(double mobDrops);

    /**
     * Get the spawner-rates multiplier for the island.
     */
    double getSpawnerRatesMultiplier();

    /**
     * Get the spawner-rates multiplier for the island that was set using a command.
     *
     * @return The custom multiplier, or -2 if there is no custom multiplier and the multiplier comes from upgrades.
     */
    double getSpawnerRatesRaw();

    /**
     * Set the spawner-rates multiplier for the island.
     *
     * @param spawnerRates The multiplier to set.
     */
    void setSpawnerRatesMultiplier(double spawnerRates);

    /*
     *  Effects related methods
     */

    /**
     * Get a list of all active island effects with their levels.
     * An effect with a level of 0 is not active on the island.
     */
    Map<PotionEffectType, Integer> getPotionEffects();

    /**
     * Get a list of all custom active island effects with their levels.
     * An effect with a level of 0 is not active on the island.
     */
    Map<PotionEffectType, Integer> getCustomPotionEffects();

    /**
     * Get the level of an island effect.
     *
     * @param type The potion to check.
     * @return The level of the potion. If 0, it means that this is not an active effect on the island.
     */
    int getPotionEffectLevel(PotionEffectType type);

    /**
     * Get the level of an island effect that was set using a command.
     *
     * @param type The potion to check.
     * @return The custom level, or -2 if there is no custom level and the level comes from upgrades.
     * A custom level of 0 means the effect is turned off.
     */
    int getPotionEffectLevelRaw(PotionEffectType type);

    /**
     * Set the level of an island effect.
     * The level is saved as a custom level, which is used instead of the level from upgrades.
     *
     * @param type  The potion effect to set.
     * @param level The level of the potion effect. Levels below 0 are set as 0.
     */
    void setPotionEffect(PotionEffectType type, int level);

    /**
     * Remove a custom potion effect from the island.
     *
     * @param type The potion effect to remove.
     */
    void removePotionEffect(PotionEffectType type);

    /**
     * Remove all the custom effects from the island.
     */
    void clearEffects();

    /**
     * Give all the island effects to a player.
     * If the player is offline, nothing will happen.
     *
     * @param superiorPlayer The player to give the effect to.
     */
    void applyEffects(SuperiorPlayer superiorPlayer);

    /**
     * Give all the island effects to the players inside the island.
     */
    void applyEffects();

    /**
     * Remove all the island effects from a player.
     * If the player is offline, nothing will happen.
     *
     * @param superiorPlayer The player to remove the effects to.
     */
    void removeEffects(SuperiorPlayer superiorPlayer);

    /**
     * Remove all the island effects from the players inside the island.
     */
    void removeEffects();

    /*
     *  Warps related methods
     */

    /**
     * Get all the warp categories of the island.
     */
    Map<String, WarpCategory> getWarpCategories();

    /**
     * Get a warp category.
     *
     * @param name The name of the category.
     */
    @Nullable
    WarpCategory getWarpCategory(String name);

    /**
     * Get a warp category by the slot inside the manage menu.
     *
     * @param slot The slot to check.
     */
    @Nullable
    WarpCategory getWarpCategory(int slot);

    /**
     * Create a new warp category.
     * If a category already exists, it will be returned instead of a new created one.
     *
     * @param name The name of the category.
     */
    WarpCategory createWarpCategory(String name);

    /**
     * Rename a category.
     *
     * @param warpCategory The category to rename.
     * @param newName      A new name to set.
     */
    void renameCategory(WarpCategory warpCategory, String newName);

    /**
     * Delete a warp category.
     * All the warps inside it will be deleted as well.
     *
     * @param warpCategory The category to delete.
     */
    void deleteCategory(WarpCategory warpCategory);

    /**
     * Get all the warps of the island.
     */
    Map<String, IslandWarp> getIslandWarps();

    /**
     * Get an island warp in a specific location.
     *
     * @param location The location to check.
     * @deprecated See {@link #getWarps(Location)}
     */
    @Nullable
    @Deprecated
    IslandWarp getWarp(Location location);

    /**
     * Get all the island warps in a specific location.
     * Two warps are considered to be in the same location if they are in the same block.
     *
     * @param location The location to check.
     */
    List<IslandWarp> getWarps(Location location);

    /**
     * Get all the island warps in a specific position.
     * Two warps are considered to be in the same location if they are in the same block.
     *
     * @param dimension     The dimension to check.
     * @param worldPosition The position to check.
     * @return The warps in the position, or an empty list if there are none or the dimension is not enabled.
     */
    List<IslandWarp> getWarps(Dimension dimension, WorldPosition worldPosition);

    /**
     * Get all the island warps in a specific position.
     * Two warps are considered to be in the same location if they are in the same block.
     *
     * @param dimension     The dimension to check.
     * @param blockPosition The position to check.
     * @return The warps in the position, or an empty list if there are none or the dimension is not enabled.
     */
    List<IslandWarp> getWarps(Dimension dimension, BlockPosition blockPosition);

    /**
     * Get an island warp by it's name..
     *
     * @param name The name to check.
     */
    @Nullable
    IslandWarp getWarp(String name);

    /**
     * Create a warp for the island.
     *
     * @param name         The name of the warp.
     * @param location     The location of the warp.
     * @param warpCategory The category to add the island.
     * @return The new island warp object.
     */
    IslandWarp createWarp(String name, Location location, @Nullable WarpCategory warpCategory);

    /**
     * Create a warp for the island.
     *
     * @param name         The name of the warp.
     * @param worldInfo    The world of the warp.
     * @param position     The position of the warp.
     * @param warpCategory The category to add the island.
     * @return The new island warp object.
     */
    IslandWarp createWarp(String name, WorldInfo worldInfo, WorldPosition position, @Nullable WarpCategory warpCategory);

    /**
     * Relocate a warp.
     *
     * @param islandWarp The warp to relocate.
     * @param location   The location to set.
     */
    void relocateWarp(IslandWarp islandWarp, Location location);

    /**
     * Rename a warp.
     *
     * @param islandWarp The warp to rename.
     * @param name       The name to set.
     */
    void renameWarp(IslandWarp islandWarp, String name);

    /**
     * Delete a warp from the island.
     * If there are multiple warps in the location, only the last one that was added to it is deleted.
     *
     * @param superiorPlayer The player who requested the operation.
     * @param location       The location of the warp.
     * @deprecated See {@link #deleteWarps(SuperiorPlayer, Location)}
     */
    @Deprecated
    void deleteWarp(@Nullable SuperiorPlayer superiorPlayer, Location location);

    /**
     * Delete all the warps in a specific location from the island.
     *
     * @param superiorPlayer The player who requested the operation.
     * @param location       The location of the warps to delete.
     */
    void deleteWarps(@Nullable SuperiorPlayer superiorPlayer, Location location);

    /**
     * Delete all the warps in a specific position from the island.
     *
     * @param superiorPlayer The player who requested the operation.
     * @param dimension      The dimension of the warps to delete.
     * @param worldPosition  The position of the warps to delete.
     */
    void deleteWarps(@Nullable SuperiorPlayer superiorPlayer, Dimension dimension, WorldPosition worldPosition);

    /**
     * Delete all the warps in a specific position from the island.
     *
     * @param superiorPlayer The player who requested the operation.
     * @param dimension      The dimension of the warps to delete.
     * @param blockPosition  The position of the warps to delete.
     */
    void deleteWarps(@Nullable SuperiorPlayer superiorPlayer, Dimension dimension, BlockPosition blockPosition);

    /**
     * Delete a warp from the island.
     *
     * @param name The warp's name to delete.
     */
    void deleteWarp(String name);

    /**
     * Teleport a player to a warp.
     *
     * @param superiorPlayer The player to teleport.
     * @param warpName       The warp's name to teleport the player to.
     */
    void warpPlayer(SuperiorPlayer superiorPlayer, String warpName);

    /**
     * Teleport a player to a warp.
     *
     * @param superiorPlayer The player to teleport.
     * @param warpName       The warp's name to teleport the player to.
     * @param force          Force teleportation of the player
     */
    void warpPlayer(SuperiorPlayer superiorPlayer, String warpName, boolean force);

    /**
     * Get the warps limit of the island.
     *
     * @return The limit, or -1 if there is no limit.
     */
    int getWarpsLimit();

    /**
     * Get the warps limit of the island that was set using a command.
     *
     * @return The custom limit, or -2 if there is no custom limit and the limit comes from upgrades.
     * A custom limit of -1 means no limit.
     */
    int getWarpsLimitRaw();

    /**
     * Set the warps limit for the island.
     * The limit is saved as a custom limit, which is used instead of the limit from upgrades.
     *
     * @param warpsLimit The limit to set. Use -1 for no limit; any lower value is set as -1.
     */
    void setWarpsLimit(int warpsLimit);

    /*
     *  Ratings related methods
     */

    /**
     * Get the rating that a player has given the island.
     *
     * @param superiorPlayer The player to check.
     */
    Rating getRating(SuperiorPlayer superiorPlayer);

    /**
     * Set a rating of a player.
     *
     * @param superiorPlayer The player that sets the rating.
     * @param rating         The rating to set.
     */
    void setRating(SuperiorPlayer superiorPlayer, Rating rating);

    /**
     * Remove a rating of a player.
     *
     * @param superiorPlayer The player to remove the rating of.
     */
    void removeRating(SuperiorPlayer superiorPlayer);

    /**
     * Get the total rating of the island.
     */
    double getTotalRating();

    /**
     * Get the amount of ratings that have have been given to the island.
     */
    int getRatingAmount();

    /**
     * Get all the ratings of the island.
     */
    Map<UUID, Rating> getRatings();

    /**
     * Remove all the ratings of the island.
     */
    void removeRatings();

    /*
     *  Settings related methods
     */

    /**
     * Check whether a settings is enabled or not.
     *
     * @param islandFlag The settings to check.
     */
    boolean hasSettingsEnabled(IslandFlag islandFlag);

    /**
     * Get all the settings of the island.
     * If the byte value is 1, the setting is enabled. Otherwise, it's disabled.
     */
    Map<IslandFlag, Byte> getAllSettings();

    /**
     * Enable an island settings.
     *
     * @param islandFlag The settings to enable.
     */
    void enableSettings(IslandFlag islandFlag);

    /**
     * Disable an island settings.
     *
     * @param islandFlag The settings to disable.
     */
    void disableSettings(IslandFlag islandFlag);

    /**
     * Reset the island settings to default values.
     */
    void resetSettings();

    /*
     *  Generator related methods
     */

    /**
     * Get the amounts of the materials for the cobblestone generator in the island.
     * Blocks with an amount of 0 may be included; they are never generated.
     *
     * @deprecated See {@link #getGeneratorAmountsAsKeys(Dimension)}
     */
    @Deprecated
    Map<String, Integer> getGeneratorAmounts(Dimension dimension);

    /**
     * Get the amounts of the materials for the cobblestone generator in the island.
     * Blocks with an amount of 0 may be included; they are never generated.
     */
    Map<Key, Integer> getGeneratorAmountsAsKeys(Dimension dimension);

    /**
     * Get the custom amounts of the materials for the cobblestone generator in the island.
     * Blocks with an amount of 0 may be included; they are never generated.
     */
    Map<Key, Integer> getCustomGeneratorAmounts(Dimension dimension);

    /**
     * Get the total amount of all the generator keys together.
     */
    int getGeneratorTotalAmount(Dimension dimension);

    /**
     * Get the amount of a specific key in a specific world.
     * If the key has data (for example STONE:1) and is not in the generator, the amount of its
     * global key (STONE) is returned. See {@link #getExactGeneratorAmount(Key, Dimension)}.
     *
     * @return The amount, or 0 if neither the key nor its global key is in the generator.
     */
    int getGeneratorAmount(Key key, Dimension dimension);

    /**
     * Get the amount of a specific key in a specific world that was set using a command.
     * Like {@link #getGeneratorAmount(Key, Dimension)}, a key with data that is not in the generator
     * uses its global key. See {@link #getExactGeneratorAmountRaw(Key, Dimension)}.
     *
     * @return The custom amount, or -2 if there is no custom amount.
     * The key may still have an amount from upgrades.
     */
    int getGeneratorAmountRaw(Key key, Dimension dimension);

    /**
     * Get the amount of a specific key in a specific world.
     * Unlike {@link #getGeneratorAmount(Key, Dimension)}, this method returns the amount of the exact key
     * that is given as a parameter: a key with data (for example STONE:1) doesn't use the amount of its
     * global key (STONE).
     *
     * @return The amount, or 0 if the key is not in the generator.
     */
    int getExactGeneratorAmount(Key key, Dimension dimension);

    /**
     * Get the amount of a specific key in a specific world that was set using a command.
     * Unlike {@link #getGeneratorAmountRaw(Key, Dimension)}, this method checks only the exact key
     * that is given as a parameter, like {@link #getExactGeneratorAmount(Key, Dimension)}.
     *
     * @return The custom amount, or -2 if the key has no custom amount.
     * The key may still have an amount from upgrades.
     */
    int getExactGeneratorAmountRaw(Key key, Dimension dimension);

    /**
     * Set an amount for a specific key in a specific world.
     */
    void setGeneratorAmount(Key key, @Size int amount, Dimension dimension);

    /**
     * Remove a custom rate for a specific key in a specific world.
     */
    void removeGeneratorAmount(Key key, Dimension dimension);

    /**
     * Clear all the custom generator amounts for this island.
     */
    void clearGeneratorAmounts(Dimension dimension);

    /**
     * Get the percentages of the materials for the cobblestone generator in the island for a specific world.
     * Blocks with an amount of 0 may be included; they are never generated.
     *
     * @deprecated See {@link #getGeneratorPercentagesAsKeys(Dimension)}
     */
    @Deprecated
    Map<String, Integer> getGeneratorPercentages(Dimension dimension);

    /**
     * Get the percentages of the materials for the cobblestone generator in the island for a specific world.
     * Blocks with an amount of 0 may be included; they are never generated.
     */
    Map<Key, Integer> getGeneratorPercentagesAsKeys(Dimension dimension);

    /**
     * Get the percentage for a specific key in a specific world.
     * The formula is (amount * 100) / total_amount, where amount is {@link #getGeneratorAmount(Key, Dimension)}.
     *
     * @param key       The material key
     * @param dimension The world dimension.
     */
    int getGeneratorPercentage(Key key, Dimension dimension);

    /**
     * Get the percentage for a specific key in a specific world.
     * The formula is (amount * 100) / total_amount, where amount is
     * {@link #getExactGeneratorAmount(Key, Dimension)}: unlike {@link #getGeneratorPercentage(Key, Dimension)},
     * a key with data (for example STONE:1) doesn't use the amount of its global key (STONE).
     *
     * @param key       The material key
     * @param dimension The world dimension.
     */
    int getExactGeneratorPercentage(Key key, Dimension dimension);

    /**
     * Set a percentage for a specific key in a specific world.
     * Percentage can be between 0 and 100.
     * Calling this method will not make events get fired.
     * <p>
     * If the percentage is 0, the custom amount of the key is removed. If the key also has an amount
     * from upgrades, it is kept with a custom amount of 0 instead. The other blocks are not changed.
     * If the key has no amount (it is not in the generator, or its amount is already 0), nothing is changed.
     * <p>
     * Otherwise, the amount of the key is set to (percentage * total_amount_of_other_blocks), and the amounts
     * of the other blocks are multiplied by (100 - percentage). If these amounts would still have a total above
     * 100 after they are divided by their greatest common divisor, the key gets an amount of (percentage) instead,
     * and the other blocks share (100 - percentage) by their amounts, rounded to whole numbers.
     * All the amounts are then divided by their greatest common divisor, so their total is as small as possible
     * and never above 100, and the key is exactly at the percentage.
     * The amounts of the other blocks that changed are saved as custom amounts. A block that ends with an amount
     * of 0 (all of them if the percentage is 100, or blocks with a small share that were rounded down) is set to 0
     * the same way as the key for a percentage of 0.
     * <p>
     * If there are no other blocks in the generator, the rest of the percentage is given to the default
     * block of the generator: basalt in the nether on 1.16 and above, and cobblestone otherwise.
     * If the key is itself the default block, its amount is set to 1, so it ends at 100%.
     *
     * @param key        The block to change the generator rate of.
     * @param percentage The percentage to set the new rate.
     * @param dimension  The world to change the rates in.
     */
    void setGeneratorPercentage(Key key, int percentage, Dimension dimension);

    /**
     * Set a percentage for a specific key in a specific world.
     * Percentage can be between 0 and 100.
     * <p>
     * If the percentage is 0, the custom amount of the key is removed. If the key also has an amount
     * from upgrades, it is kept with a custom amount of 0 instead. The other blocks are not changed.
     * If the key has no amount (it is not in the generator, or its amount is already 0), nothing is changed.
     * <p>
     * Otherwise, the amount of the key is set to (percentage * total_amount_of_other_blocks), and the amounts
     * of the other blocks are multiplied by (100 - percentage). If these amounts would still have a total above
     * 100 after they are divided by their greatest common divisor, the key gets an amount of (percentage) instead,
     * and the other blocks share (100 - percentage) by their amounts, rounded to whole numbers.
     * All the amounts are then divided by their greatest common divisor, so their total is as small as possible
     * and never above 100, and the key is exactly at the percentage.
     * The amounts of the other blocks that changed are saved as custom amounts. A block that ends with an amount
     * of 0 (all of them if the percentage is 100, or blocks with a small share that were rounded down) is set to 0
     * the same way as the key for a percentage of 0.
     * <p>
     * If there are no other blocks in the generator, the rest of the percentage is given to the default
     * block of the generator: basalt in the nether on 1.16 and above, and cobblestone otherwise.
     * If the key is itself the default block, its amount is set to 1, so it ends at 100%.
     * <p>
     * If callEvent is true, {@link IslandRemoveGeneratorRateEvent} is called when the percentage is 0
     * (but not when nothing is changed, see above), and {@link IslandChangeGeneratorRateEvent} when the
     * percentage is above 0, whose generator-rate (which listeners may change)
     * is used as the new amount of the key. Nothing is changed before the event is called, or if it is
     * cancelled. For a percentage above 0, the other blocks still have their old amounts during
     * the event: the generator-rate is relative to their new amounts, which are only set after the event.
     * Changes made to the other blocks during the event may be overwritten.
     *
     * @param key        The block to change the generator rate of.
     * @param percentage The percentage to set the new rate.
     * @param dimension  The world to change the rates in.
     * @param caller     The player that changes the percentages (used for the event).
     *                   If null, it means the console did the operation.
     * @param callEvent  Whether to call the {@link IslandChangeGeneratorRateEvent},
     *                   or the {@link IslandRemoveGeneratorRateEvent} if the percentage is 0.
     * @return Whether the operation succeed.
     * The operation may fail if callEvent is true and the event was cancelled.
     */
    boolean setGeneratorPercentage(Key key, int percentage, Dimension dimension,
                                   @Nullable SuperiorPlayer caller, boolean callEvent);

    /**
     * Generate a block at a specified location.
     * The method calculates a block to generate from {@link #getGeneratorAmountsAsKeys(Dimension)}.
     * It doesn't look for any conditions for generating it - lava, water, etc are not required.
     * The method will fail if there are no valid generator rates for the environment.
     *
     * @param location             The location to generate block at.
     * @param optimizeDefaultBlock When set to true and the default block needs to be generated, the plugin will
     *                             not play any effect, count the block towards the block counts or set the block.
     *                             This is useful when calling the method from BlockFromToEvent, and instead of letting
     *                             the plugin do the logic of vanilla, the plugin lets the game do it.
     * @return The block type that was generated, null if failed.
     */
    @Nullable
    Key generateBlock(Location location, boolean optimizeDefaultBlock);

    /**
     * Generate a block at a specified location.
     * The method calculates a block to generate from {@link #getGeneratorAmountsAsKeys(Dimension)}.
     * It doesn't look for any conditions for generating it - lava, water, etc are not required.
     * The method will fail if there are no valid generator rates for the environment.
     *
     * @param location             The location to generate block at.
     * @param dimension            The world to get generator rates from.
     * @param optimizeDefaultBlock When set to true and the default block needs to be generated, the plugin will
     *                             not play any effect, count the block towards the block counts or set the block.
     *                             This is useful when calling the method from BlockFromToEvent, and instead of letting
     *                             the plugin do the logic of vanilla, the plugin lets the game do it.
     * @return The block type that was generated, null if failed.
     */
    @Nullable
    Key generateBlock(Location location, Dimension dimension, boolean optimizeDefaultBlock);

    /*
     *  Schematics related methods
     */

    /**
     * Checks if a schematic was generated already.
     *
     * @param dimension The dimension to check.
     */
    boolean wasSchematicGenerated(Dimension dimension);

    /**
     * Set schematic generated flag to true.
     *
     * @param dimension The dimension to set.
     */
    void setSchematicGenerate(Dimension dimension);

    /**
     * Set schematic generated flag.
     *
     * @param dimension The dimension to set.
     * @param generated The flag to set.
     */
    void setSchematicGenerate(Dimension dimension, boolean generated);

    /**
     * Get the generated schematics.
     */
    Collection<Dimension> getGeneratedSchematics();

    /**
     * Get the schematic that was used to create the island.
     */
    String getSchematicName();

    /*
     *  Island top methods
     */

    int getPosition(SortingType sortingType);

    /*
     *  Vault related methods
     */

    /**
     * Get the island chest.
     */
    IslandChest[] getChest();

    /**
     * Get the amount of pages the island chest has.
     */
    int getChestSize();

    /**
     * Set the amount of rows for the chest in a specific index.
     *
     * @param index The index of the page (0 or above)
     * @param rows  The amount of rows for that page.
     */
    void setChestRows(int index, int rows);

    /**
     * Update the chests from default values of config.
     */
    void updateChests();

    /**
     * Create a new builder for a {@link Island} object.
     */
    static Builder newBuilder() {
        return SuperiorSkyblockAPI.getFactory().createIslandBuilder();
    }

    /**
     * The {@link Builder} interface is used to create {@link Island} objects with predefined values.
     * All of its methods are setters for all the values possible to create an island with.
     * Use {@link Builder#build()} to create the new {@link Island} object. You must set
     * {@link Builder#setOwner(SuperiorPlayer)}, {@link Builder#setUniqueId(UUID)} and
     * {@link Builder#setCenter(Location)} before creating a new {@link Island}
     */
    interface Builder {

        Builder setOwner(@Nullable SuperiorPlayer owner);

        @Nullable
        SuperiorPlayer getOwner();

        Builder setUniqueId(UUID uuid);

        UUID getUniqueId();

        Builder setCenter(Location center);

        Location getCenter();

        Builder setName(String islandName);

        String getName();

        Builder setSchematicName(String schematicName);

        String getScehmaticName();

        Builder setCreationTime(long creationTime);

        long getCreationTime();

        Builder setDiscord(String discord);

        String getDiscord();

        Builder setPaypal(String paypal);

        String getPaypal();

        Builder setBonusWorth(BigDecimal bonusWorth);

        BigDecimal getBonusWorth();

        Builder setBonusLevel(BigDecimal bonusLevel);

        BigDecimal getBonusLevel();

        Builder setLocked(boolean isLocked);

        boolean isLocked();

        Builder setIgnored(boolean isIgnored);

        boolean isIgnored();

        Builder setDescription(String description);

        String getDescription();

        Builder setGeneratedSchematic(Dimension dimension);

        Set<Dimension> getGeneratedSchematics();

        Builder setUnlockedWorld(Dimension dimension);

        Set<Dimension> getUnlockedWorlds();

        Builder setLastTimeUpdated(long lastTimeUpdated);

        long getLastTimeUpdated();

        Builder setDirtyChunk(String worldName, int chunkX, int chunkZ);

        boolean isDirtyChunk(String worldName, int chunkX, int chunkZ);

        Builder setBlockCount(Key block, BigInteger count);

        KeyMap<BigInteger> getBlockCounts();

        Builder setEntityCount(Key entity, BigInteger count);

        KeyMap<BigInteger> getEntityCounts();

        Builder setIslandHome(Location location, Dimension dimension);

        Builder setIslandHome(Dimension dimension, WorldPosition worldPosition);

        Map<Dimension, Location> getIslandHomesAsDimensions();

        Builder addIslandMember(SuperiorPlayer superiorPlayer);

        List<SuperiorPlayer> getIslandMembers();

        Builder addBannedPlayer(SuperiorPlayer superiorPlayer);

        List<SuperiorPlayer> getBannedPlayers();

        Builder setPlayerPermission(SuperiorPlayer superiorPlayer, IslandPrivilege islandPrivilege, boolean value);

        Map<SuperiorPlayer, PermissionNode> getPlayerPermissions();

        Builder setRolePermission(IslandPrivilege islandPrivilege, PlayerRole requiredRole);

        Map<IslandPrivilege, PlayerRole> getRolePermissions();

        Builder setUpgrade(Upgrade upgrade, int level);

        Map<Upgrade, Integer> getUpgrades();

        Builder setBlockLimit(Key block, int limit);

        KeyMap<Integer> getBlockLimits();

        Builder setRating(SuperiorPlayer superiorPlayer, Rating rating);

        Map<SuperiorPlayer, Rating> getRatings();

        Builder setCompletedMission(Mission<?> mission, int finishCount);

        Map<Mission<?>, Integer> getCompletedMissions();

        Builder setIslandFlag(IslandFlag islandFlag, boolean value);

        Map<IslandFlag, SyncStatus> getIslandFlags();

        Builder setGeneratorRate(Key block, int rate, Dimension dimension);

        Map<Dimension, KeyMap<Integer>> getGeneratorRatesAsDimensions();

        Builder addUniqueVisitor(SuperiorPlayer superiorPlayer, long visitTime);

        Map<SuperiorPlayer, Long> getUniqueVisitors();

        /**
         * Set the limit of a block category for the island.
         *
         * @param blockCategory The block category to set the limit for.
         * @param limit         The limit to set.
         * @return This builder.
         */
        Builder setBlockCategoryLimit(KeyCategory blockCategory, int limit);

        /**
         * Get all the block category limits that were set for the island.
         *
         * @return The limits of the block categories.
         */
        Map<KeyCategory, Integer> getBlockCategoryLimits();

        /**
         * Set the limit of an entity category for the island.
         *
         * @param entityCategory The entity category to set the limit for.
         * @param limit          The limit to set.
         * @return This builder.
         */
        Builder setEntityCategoryLimit(KeyCategory entityCategory, int limit);

        /**
         * Get all the entity category limits that were set for the island.
         *
         * @return The limits of the entity categories.
         */
        Map<KeyCategory, Integer> getEntityCategoryLimits();

        Builder setEntityLimit(Key entity, int limit);

        KeyMap<Integer> getEntityLimits();

        Builder setIslandEffect(PotionEffectType potionEffectType, int level);

        Map<PotionEffectType, Integer> getIslandEffects();

        Builder setIslandChest(int index, ItemStack[] contents);

        List<ItemStack[]> getIslandChests();

        Builder setRoleLimit(PlayerRole playerRole, int limit);

        Map<PlayerRole, Integer> getRoleLimits();

        Builder setVisitorHome(Location location, Dimension dimension);

        Builder setVisitorHome(Dimension dimension, WorldPosition worldPosition);

        Map<Dimension, Location> getVisitorHomesAsDimensions();

        Builder setIslandSize(int islandSize);

        int getIslandSize();

        Builder setCoopLimit(int coopLimit);

        int getCoopLimit();

        Builder setTeamLimit(int teamLimit);

        int getTeamLimit();

        Builder setWarpsLimit(int warpsLimit);

        int getWarpsLimit();

        Builder setCropGrowth(double cropGrowth);

        double getCropGrowth();

        Builder setExperienceDrops(double experienceDrops);

        double getExperienceDrops();

        Builder setMobDrops(double mobDrops);

        double getMobDrops();

        Builder setSpawnerRates(double spawnerRates);

        double getSpawnerRates();

        Builder setBankLimit(BigDecimal bankLimit);

        BigDecimal getBankLimit();

        Builder setBalance(BigDecimal balance);

        BigDecimal getBalance();

        Builder setLastInterestTime(long lastInterestTime);

        long getLastInterestTime();

        Builder addWarp(String name, String category, Location location, boolean isPrivate, @Nullable ItemStack icon);

        Builder addWarp(String name, String category, WorldInfo worldInfo, WorldPosition worldPosition, boolean isPrivate, @Nullable ItemStack icon);

        boolean hasWarp(String name);

        boolean hasWarp(Location location);

        boolean hasWarp(WorldInfo worldInfo, WorldPosition worldPosition);

        Builder addWarpCategory(String name, int slot, @Nullable ItemStack icon);

        boolean hasWarpCategory(String name);

        Builder addBankTransaction(BankTransaction bankTransaction);

        List<BankTransaction> getBankTransactions();

        Builder setPersistentData(byte[] persistentData);

        byte[] getPersistentData();

        Island build();


    }

}