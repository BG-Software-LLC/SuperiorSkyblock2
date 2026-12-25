package com.bgsoftware.superiorskyblock.api.island;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.common.annotations.Size;
import com.bgsoftware.superiorskyblock.api.data.DatabaseBridge;
import com.bgsoftware.superiorskyblock.api.enums.MemberRemoveReason;
import com.bgsoftware.superiorskyblock.api.enums.Rating;
import com.bgsoftware.superiorskyblock.api.island.algorithms.IslandBlocksTrackerAlgorithm;
import com.bgsoftware.superiorskyblock.api.island.algorithms.IslandCalculationAlgorithm;
import com.bgsoftware.superiorskyblock.api.island.algorithms.IslandEntitiesTrackerAlgorithm;
import com.bgsoftware.superiorskyblock.api.island.bank.IslandBank;
import com.bgsoftware.superiorskyblock.api.island.cache.IslandCache;
import com.bgsoftware.superiorskyblock.api.island.warps.IslandWarp;
import com.bgsoftware.superiorskyblock.api.island.warps.WarpCategory;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.missions.Mission;
import com.bgsoftware.superiorskyblock.api.objects.Pair;
import com.bgsoftware.superiorskyblock.api.persistence.PersistentDataContainer;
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
import org.bukkit.potion.PotionEffectType;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class DelegateIsland implements Island {

    protected final Island handle;

    protected DelegateIsland(Island handle) {
        this.handle = handle;
    }

    @Override
    public SuperiorPlayer getOwner() {
        return this.handle.getOwner();
    }

    @Override
    public UUID getUniqueId() {
        return this.handle.getUniqueId();
    }

    @Override
    public long getCreationTime() {
        return this.handle.getCreationTime();
    }

    @Override
    public String getCreationTimeDate() {
        return this.handle.getCreationTimeDate();
    }

    @Override
    public void updateDatesFormatter() {
        this.handle.updateDatesFormatter();
    }

    @Override
    public IslandCache getCache() {
        return this.handle.getCache();
    }

    @Override
    public List<SuperiorPlayer> getIslandMembers(boolean includeOwner) {
        return this.handle.getIslandMembers(includeOwner);
    }

    @Override
    public List<SuperiorPlayer> getIslandMembers(PlayerRole... playerRoles) {
        return this.handle.getIslandMembers(playerRoles);
    }

    @Override
    public List<SuperiorPlayer> getBannedPlayers() {
        return this.handle.getBannedPlayers();
    }

    @Override
    public List<SuperiorPlayer> getIslandVisitors() {
        return this.handle.getIslandVisitors();
    }

    @Override
    public List<SuperiorPlayer> getIslandVisitors(boolean vanishPlayers) {
        return this.handle.getIslandVisitors(vanishPlayers);
    }

    @Override
    public List<SuperiorPlayer> getAllPlayersInside() {
        return this.handle.getAllPlayersInside();
    }

    @Override
    public boolean anyPlayerInsideMatches(Predicate<SuperiorPlayer> predicate) {
        return this.handle.anyPlayerInsideMatches(predicate);
    }

    @Override
    public int countPlayersInside(Predicate<SuperiorPlayer> predicate) {
        return this.handle.countPlayersInside(predicate);
    }

    @Override
    public List<SuperiorPlayer> getUniqueVisitors() {
        return this.handle.getUniqueVisitors();
    }

    @Override
    public List<Pair<SuperiorPlayer, Long>> getUniqueVisitorsWithTimes() {
        return this.handle.getUniqueVisitorsWithTimes();
    }

    @Override
    public void inviteMember(SuperiorPlayer superiorPlayer) {
        this.handle.inviteMember(superiorPlayer);
    }

    @Override
    public void revokeInvite(SuperiorPlayer superiorPlayer) {
        this.handle.revokeInvite(superiorPlayer);
    }

    @Override
    public boolean isInvited(SuperiorPlayer superiorPlayer) {
        return this.handle.isInvited(superiorPlayer);
    }

    @Override
    public List<SuperiorPlayer> getInvitedPlayers() {
        return this.handle.getInvitedPlayers();
    }

    @Override
    public void addMember(SuperiorPlayer superiorPlayer, PlayerRole playerRole) {
        this.handle.addMember(superiorPlayer, playerRole);
    }

    @Override
    @Deprecated
    public void kickMember(SuperiorPlayer superiorPlayer) {
        this.handle.kickMember(superiorPlayer);
    }

    @Override
    public void removeMember(SuperiorPlayer superiorPlayer, MemberRemoveReason memberRemoveReason) {
        this.handle.removeMember(superiorPlayer, memberRemoveReason);
    }

    @Override
    public boolean isMember(SuperiorPlayer superiorPlayer) {
        return this.handle.isMember(superiorPlayer);
    }

    @Override
    public void banMember(SuperiorPlayer superiorPlayer) {
        this.handle.banMember(superiorPlayer);
    }

    @Override
    public void banMember(SuperiorPlayer superiorPlayer, @Nullable SuperiorPlayer whom) {
        this.handle.banMember(superiorPlayer, whom);
    }

    @Override
    public void unbanMember(SuperiorPlayer superiorPlayer) {
        this.handle.unbanMember(superiorPlayer);
    }

    @Override
    public boolean isBanned(SuperiorPlayer superiorPlayer) {
        return this.handle.isBanned(superiorPlayer);
    }

    @Override
    public void addCoop(SuperiorPlayer superiorPlayer) {
        this.handle.addCoop(superiorPlayer);
    }

    @Override
    public void removeCoop(SuperiorPlayer superiorPlayer) {
        this.handle.removeCoop(superiorPlayer);
    }

    @Override
    public boolean isCoop(SuperiorPlayer superiorPlayer) {
        return this.handle.isCoop(superiorPlayer);
    }

    @Override
    public List<SuperiorPlayer> getCoopPlayers() {
        return this.handle.getCoopPlayers();
    }

    @Override
    public int getCoopLimit() {
        return this.handle.getCoopLimit();
    }

    @Override
    public int getCoopLimitRaw() {
        return this.handle.getCoopLimitRaw();
    }

    @Override
    public void setCoopLimit(int coopLimit) {
        this.handle.setCoopLimit(coopLimit);
    }

    @Override
    public void setPlayerInside(SuperiorPlayer superiorPlayer, boolean inside) {
        this.handle.setPlayerInside(superiorPlayer, inside);
    }

    @Override
    public boolean isVisitor(SuperiorPlayer superiorPlayer, boolean checkCoopStatus) {
        return this.handle.isVisitor(superiorPlayer, checkCoopStatus);
    }

    @Override
    public Location getCenter(Dimension dimension) {
        return this.handle.getCenter(dimension);
    }

    @Override
    public BlockPosition getCenterPosition() {
        return this.handle.getCenterPosition();
    }

    @Override
    public CompletableFuture<World> accessIslandWorld(Dimension dimension) {
        return this.handle.accessIslandWorld(dimension);
    }

    @Override
    public Location getIslandHome(Dimension dimension) {
        return this.handle.getIslandHome(dimension);
    }

    @Override
    public WorldPosition getIslandHomePosition(Dimension dimension) {
        return this.handle.getIslandHomePosition(dimension);
    }

    @Override
    public Map<Dimension, Location> getIslandHomesAsDimensions() {
        return this.handle.getIslandHomesAsDimensions();
    }

    @Override
    public Map<Dimension, WorldPosition> getIslandHomes() {
        return this.handle.getIslandHomes();
    }

    @Override
    public void setIslandHome(Location homeLocation) {
        this.handle.setIslandHome(homeLocation);
    }

    @Override
    @Deprecated
    public void setIslandHome(Dimension dimension, Location homeLocation) {
        this.handle.setIslandHome(dimension, homeLocation);
    }

    @Override
    public void setIslandHome(Dimension dimension, WorldPosition homePosition) {
        this.handle.setIslandHome(dimension, homePosition);
    }

    @Override
    public Location getVisitorsLocation(Dimension dimension) {
        return this.handle.getVisitorsLocation(dimension);
    }

    @Override
    public WorldPosition getVisitorsPosition(Dimension dimension) {
        return this.handle.getVisitorsPosition(dimension);
    }

    @Override
    public void setVisitorsLocation(@Nullable Location visitorsLocation) {
        this.handle.setVisitorsLocation(visitorsLocation);
    }

    @Override
    public void setVisitorsLocation(Dimension dimension, WorldPosition visitorsPosition) {
        this.handle.setVisitorsLocation(dimension, visitorsPosition);
    }

    @Override
    public Location getMinimum() {
        return this.handle.getMinimum();
    }

    @Override
    public BlockPosition getMinimumPosition() {
        return this.handle.getMinimumPosition();
    }

    @Override
    public Location getMinimumProtected() {
        return this.handle.getMinimumProtected();
    }

    @Override
    public BlockPosition getMinimumProtectedPosition() {
        return this.handle.getMinimumProtectedPosition();
    }

    @Override
    public Location getMaximum() {
        return this.handle.getMaximum();
    }

    @Override
    public BlockPosition getMaximumPosition() {
        return this.handle.getMaximumPosition();
    }

    @Override
    public Location getMaximumProtected() {
        return this.handle.getMaximumProtected();
    }

    @Override
    public BlockPosition getMaximumProtectedPosition() {
        return this.handle.getMaximumProtectedPosition();
    }

    @Override
    public List<Chunk> getAllChunks() {
        return this.handle.getAllChunks();
    }

    @Override
    public List<Chunk> getAllChunks(@IslandChunkFlags int flags) {
        return this.handle.getAllChunks(flags);
    }

    @Override
    public List<Chunk> getAllChunks(Dimension dimension) {
        return this.handle.getAllChunks(dimension);
    }

    @Override
    public List<Chunk> getAllChunks(Dimension dimension, @IslandChunkFlags int flags) {
        return this.handle.getAllChunks(dimension, flags);
    }

    @Override
    public List<Chunk> getLoadedChunks() {
        return this.handle.getLoadedChunks();
    }

    @Override
    public List<Chunk> getLoadedChunks(@IslandChunkFlags int flags) {
        return this.handle.getLoadedChunks(flags);
    }

    @Override
    public List<Chunk> getLoadedChunks(Dimension dimension) {
        return this.handle.getLoadedChunks(dimension);
    }

    @Override
    public List<Chunk> getLoadedChunks(Dimension dimension, @IslandChunkFlags int flags) {
        return this.handle.getLoadedChunks(dimension, flags);
    }

    @Override
    public List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension) {
        return this.handle.getAllChunksAsync(dimension);
    }

    @Override
    public List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension, @IslandChunkFlags int flags) {
        return this.handle.getAllChunksAsync(dimension, flags);
    }

    @Override
    public List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension, Consumer<Chunk> onChunkLoad) {
        return this.handle.getAllChunksAsync(dimension, onChunkLoad);
    }

    @Override
    public List<CompletableFuture<Chunk>> getAllChunksAsync(Dimension dimension,
                                                            @IslandChunkFlags int flags,
                                                            Consumer<Chunk> onChunkLoad) {
        return this.handle.getAllChunksAsync(dimension, flags, onChunkLoad);
    }

    @Override
    public void resetChunks() {
        this.handle.resetChunks();
    }

    @Override
    public void resetChunks(@Nullable Runnable onFinish) {
        this.handle.resetChunks(onFinish);
    }

    @Override
    public void resetChunks(Dimension dimension) {
        this.handle.resetChunks(dimension);
    }

    @Override
    public void resetChunks(Dimension dimension, Runnable onFinish) {
        this.handle.resetChunks(dimension, onFinish);
    }

    @Override
    public void resetChunks(@IslandChunkFlags int flags) {
        this.handle.resetChunks(flags);
    }

    @Override
    public void resetChunks(@IslandChunkFlags int flags, @Nullable Runnable onFinish) {
        this.handle.resetChunks(flags, onFinish);
    }

    @Override
    public void resetChunks(Dimension dimension, @IslandChunkFlags int flags) {
        this.handle.resetChunks(dimension, flags);
    }

    @Override
    public void resetChunks(Dimension dimension, @IslandChunkFlags int flags, Runnable onFinish) {
        this.handle.resetChunks(dimension, flags, onFinish);
    }

    @Override
    public boolean isInside(Location location) {
        return this.handle.isInside(location);
    }

    @Override
    public boolean isInside(Location location, int extraRadius) {
        return this.handle.isInside(location, extraRadius);
    }

    @Override
    public boolean isInside(Location location, double extraRadius) {
        return this.handle.isInside(location, extraRadius);
    }

    @Override
    public boolean isInside(BlockPosition blockPosition) {
        return this.handle.isInside(blockPosition);
    }

    @Override
    public boolean isInside(BlockPosition blockPosition, int extraRadius) {
        return this.handle.isInside(blockPosition, extraRadius);
    }

    @Override
    public boolean isInside(BlockPosition blockPosition, double extraRadius) {
        return this.handle.isInside(blockPosition, extraRadius);
    }

    @Override
    public boolean isInside(WorldPosition worldPosition) {
        return this.handle.isInside(worldPosition);
    }

    @Override
    public boolean isInside(WorldPosition worldPosition, int extraRadius) {
        return this.handle.isInside(worldPosition, extraRadius);
    }

    @Override
    public boolean isInside(WorldPosition worldPosition, double extraRadius) {
        return this.handle.isInside(worldPosition, extraRadius);
    }

    @Override
    public boolean isInside(Chunk chunk) {
        return this.handle.isInside(chunk);
    }

    @Override
    public boolean isInside(World world, int chunkX, int chunkZ) {
        return this.handle.isInside(world, chunkX, chunkZ);
    }

    @Override
    public boolean isInside(World world, int chunkX, int chunkZ, int extraRadius) {
        return this.handle.isInside(world, chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInside(World world, int chunkX, int chunkZ, double extraRadius) {
        return this.handle.isInside(world, chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInside(WorldInfo worldInfo, int chunkX, int chunkZ) {
        return this.handle.isInside(worldInfo, chunkX, chunkZ);
    }

    @Override
    public boolean isInside(WorldInfo worldInfo, int chunkX, int chunkZ, int extraRadius) {
        return this.handle.isInside(worldInfo, chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInside(WorldInfo worldInfo, int chunkX, int chunkZ, double extraRadius) {
        return this.handle.isInside(worldInfo, chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInside(int chunkX, int chunkZ) {
        return this.handle.isInside(chunkX, chunkZ);
    }

    @Override
    public boolean isInside(int chunkX, int chunkZ, int extraRadius) {
        return this.handle.isInside(chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInside(int chunkX, int chunkZ, double extraRadius) {
        return this.handle.isInside(chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInsideRange(Location location) {
        return this.handle.isInsideRange(location);
    }

    @Override
    public boolean isInsideRange(Location location, int extraRadius) {
        return this.handle.isInsideRange(location, extraRadius);
    }

    @Override
    public boolean isInsideRange(Location location, double extraRadius) {
        return this.handle.isInsideRange(location, extraRadius);
    }

    @Override
    public boolean isInsideRange(BlockPosition blockPosition) {
        return this.handle.isInsideRange(blockPosition);
    }

    @Override
    public boolean isInsideRange(BlockPosition blockPosition, int extraRadius) {
        return this.handle.isInsideRange(blockPosition, extraRadius);
    }

    @Override
    public boolean isInsideRange(BlockPosition blockPosition, double extraRadius) {
        return this.handle.isInsideRange(blockPosition, extraRadius);
    }

    @Override
    public boolean isInsideRange(WorldPosition worldPosition) {
        return this.handle.isInsideRange(worldPosition);
    }

    @Override
    public boolean isInsideRange(WorldPosition worldPosition, int extraRadius) {
        return this.handle.isInsideRange(worldPosition, extraRadius);
    }

    @Override
    public boolean isInsideRange(WorldPosition worldPosition, double extraRadius) {
        return this.handle.isInsideRange(worldPosition, extraRadius);
    }

    @Override
    public boolean isInsideRange(Chunk chunk) {
        return this.handle.isInsideRange(chunk);
    }

    @Override
    public boolean isInsideRange(World world, int chunkX, int chunkZ) {
        return this.handle.isInsideRange(world, chunkX, chunkZ);
    }

    @Override
    public boolean isInsideRange(World world, int chunkX, int chunkZ, int extraRadius) {
        return this.handle.isInsideRange(world, chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInsideRange(World world, int chunkX, int chunkZ, double extraRadius) {
        return this.handle.isInsideRange(world, chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInsideRange(WorldInfo worldInfo, int chunkX, int chunkZ) {
        return this.handle.isInsideRange(worldInfo, chunkX, chunkZ);
    }

    @Override
    public boolean isInsideRange(WorldInfo worldInfo, int chunkX, int chunkZ, int extraRadius) {
        return this.handle.isInsideRange(worldInfo, chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInsideRange(WorldInfo worldInfo, int chunkX, int chunkZ, double extraRadius) {
        return this.handle.isInsideRange(worldInfo, chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInsideRange(int chunkX, int chunkZ) {
        return this.handle.isInsideRange(chunkX, chunkZ);
    }

    @Override
    public boolean isInsideRange(int chunkX, int chunkZ, int extraRadius) {
        return this.handle.isInsideRange(chunkX, chunkZ, extraRadius);
    }

    @Override
    public boolean isInsideRange(int chunkX, int chunkZ, double extraRadius) {
        return this.handle.isInsideRange(chunkX, chunkZ, extraRadius);
    }

    @Override
    @Deprecated
    public boolean isNormalEnabled() {
        return this.handle.isNormalEnabled();
    }

    @Override
    @Deprecated
    public void setNormalEnabled(boolean enabled) {
        this.handle.setNormalEnabled(enabled);
    }

    @Override
    @Deprecated
    public boolean isNetherEnabled() {
        return this.handle.isNetherEnabled();
    }

    @Override
    @Deprecated
    public void setNetherEnabled(boolean enabled) {
        this.handle.setNetherEnabled(enabled);
    }

    @Override
    @Deprecated
    public boolean isEndEnabled() {
        return this.handle.isEndEnabled();
    }

    @Override
    @Deprecated
    public void setEndEnabled(boolean enabled) {
        this.handle.setEndEnabled(enabled);
    }

    @Override
    public boolean isDimensionEnabled(Dimension dimension) {
        return this.handle.isDimensionEnabled(dimension);
    }

    @Override
    public void setDimensionEnabled(Dimension dimension, boolean enabled) {
        this.handle.setDimensionEnabled(dimension, enabled);
    }

    @Override
    public Collection<Dimension> getUnlockedWorlds() {
        return this.handle.getUnlockedWorlds();
    }

    @Override
    public boolean hasPermission(CommandSender sender, IslandPrivilege islandPrivilege) {
        return this.handle.hasPermission(sender, islandPrivilege);
    }

    @Override
    public boolean hasPermission(SuperiorPlayer superiorPlayer, IslandPrivilege islandPrivilege) {
        return this.handle.hasPermission(superiorPlayer, islandPrivilege);
    }

    @Override
    public boolean hasPermission(PlayerRole playerRole, IslandPrivilege islandPrivilege) {
        return this.handle.hasPermission(playerRole, islandPrivilege);
    }

    @Override
    @Deprecated
    public void setPermission(PlayerRole playerRole, IslandPrivilege islandPrivilege, boolean value) {
        this.handle.setPermission(playerRole, islandPrivilege, value);
    }

    @Override
    public void setPermission(PlayerRole playerRole, IslandPrivilege islandPrivilege) {
        this.handle.setPermission(playerRole, islandPrivilege);
    }

    @Override
    public void resetPermissions() {
        this.handle.resetPermissions();
    }

    @Override
    public void setPermission(SuperiorPlayer superiorPlayer, IslandPrivilege islandPrivilege, boolean value) {
        this.handle.setPermission(superiorPlayer, islandPrivilege, value);
    }

    @Override
    public void resetPermissions(SuperiorPlayer superiorPlayer) {
        this.handle.resetPermissions(superiorPlayer);
    }

    @Override
    public PermissionNode getPermissionNode(SuperiorPlayer superiorPlayer) {
        return this.handle.getPermissionNode(superiorPlayer);
    }

    @Override
    public PlayerRole getRequiredPlayerRole(IslandPrivilege islandPrivilege) {
        return this.handle.getRequiredPlayerRole(islandPrivilege);
    }

    @Override
    public Map<SuperiorPlayer, PermissionNode> getPlayerPermissions() {
        return this.handle.getPlayerPermissions();
    }

    @Override
    public Map<IslandPrivilege, PlayerRole> getRolePermissions() {
        return this.handle.getRolePermissions();
    }

    @Override
    public boolean isSpawn() {
        return this.handle.isSpawn();
    }

    @Override
    public String getName() {
        return this.handle.getName();
    }

    @Override
    public void setName(String islandName) {
        this.handle.setName(islandName);
    }

    @Override
    @Deprecated
    public String getRawName() {
        return this.handle.getRawName();
    }

    @Override
    public String getStrippedName() {
        return this.handle.getStrippedName();
    }

    @Override
    public String getFormattedName() {
        return this.handle.getFormattedName();
    }

    @Override
    public String getDescription() {
        return this.handle.getDescription();
    }

    @Override
    public void setDescription(String description) {
        this.handle.setDescription(description);
    }

    @Override
    public void disbandIsland() {
        this.handle.disbandIsland();
    }

    @Override
    public boolean transferIsland(SuperiorPlayer superiorPlayer) {
        return this.handle.transferIsland(superiorPlayer);
    }

    @Override
    public void replacePlayers(SuperiorPlayer originalPlayer, SuperiorPlayer newPlayer) {
        this.handle.replacePlayers(originalPlayer, newPlayer);
    }

    @Override
    public void calcIslandWorth(@Nullable SuperiorPlayer asker) {
        this.handle.calcIslandWorth(asker);
    }

    @Override
    public void calcIslandWorth(@Nullable SuperiorPlayer asker, @Nullable Runnable callback) {
        this.handle.calcIslandWorth(asker, callback);
    }

    @Override
    public IslandCalculationAlgorithm getCalculationAlgorithm() {
        return this.handle.getCalculationAlgorithm();
    }

    @Override
    public void updateBorder() {
        this.handle.updateBorder();
    }

    @Override
    public void updateIslandFly(SuperiorPlayer superiorPlayer) {
        this.handle.updateIslandFly(superiorPlayer);
    }

    @Override
    public int getIslandSize() {
        return this.handle.getIslandSize();
    }

    @Override
    public void setIslandSize(int islandSize) {
        this.handle.setIslandSize(islandSize);
    }

    @Override
    public int getIslandSizeRaw() {
        return this.handle.getIslandSizeRaw();
    }

    @Override
    public int getEffectiveIslandSize() {
        return this.handle.getEffectiveIslandSize();
    }

    @Override
    public String getDiscord() {
        return this.handle.getDiscord();
    }

    @Override
    public void setDiscord(String discord) {
        this.handle.setDiscord(discord);
    }

    @Override
    public String getPaypal() {
        return this.handle.getPaypal();
    }

    @Override
    public void setPaypal(String paypal) {
        this.handle.setPaypal(paypal);
    }

    @Override
    @Deprecated
    public Biome getBiome() {
        return this.handle.getBiome();
    }

    @Override
    public Biome getBiome(Dimension dimension) {
        return this.handle.getBiome(dimension);
    }

    @Override
    @Deprecated
    public void setBiome(Biome biome) {
        this.handle.setBiome(biome);
    }

    @Override
    @Deprecated
    public void setBiome(Biome biome, boolean updateBlocks) {
        this.handle.setBiome(biome, updateBlocks);
    }

    @Override
    public void setBiome(Dimension dimension, Biome biome) {
        this.handle.setBiome(dimension, biome);
    }

    @Override
    public void setBiome(Dimension dimension, Biome biome, @IslandBiomeFlags int flags) {
        this.handle.setBiome(dimension, biome, flags);
    }

    @Override
    public boolean isLocked() {
        return this.handle.isLocked();
    }

    @Override
    public void setLocked(boolean locked) {
        this.handle.setLocked(locked);
    }

    @Override
    public boolean isIgnored() {
        return this.handle.isIgnored();
    }

    @Override
    public void setIgnored(boolean ignored) {
        this.handle.setIgnored(ignored);
    }

    @Override
    public void sendMessage(String message) {
        this.handle.sendMessage(message);
    }

    @Override
    public void sendMessage(String message, UUID... ignoredMembers) {
        this.handle.sendMessage(message, ignoredMembers);
    }

    @Override
    public void sendMessage(IMessageComponent messageComponent) {
        this.handle.sendMessage(messageComponent);
    }

    @Override
    public void sendMessage(IMessageComponent messageComponent, Object... args) {
        this.handle.sendMessage(messageComponent, args);
    }

    @Override
    public void sendMessage(IMessageComponent messageComponent, List<UUID> ignoredMembers) {
        this.handle.sendMessage(messageComponent, ignoredMembers);
    }

    @Override
    public void sendMessage(IMessageComponent messageComponent, List<UUID> ignoredMembers, Object... args) {
        this.handle.sendMessage(messageComponent, ignoredMembers, args);
    }

    @Override
    public void sendTitle(@Nullable String title, @Nullable String subtitle, int fadeIn, int duration, int fadeOut) {
        this.handle.sendTitle(title, subtitle, fadeIn, duration, fadeOut);
    }

    @Override
    public void sendTitle(@Nullable String title, @Nullable String subtitle, int fadeIn, int duration, int fadeOut, UUID... ignoredMembers) {
        this.handle.sendTitle(title, subtitle, fadeIn, duration, fadeOut, ignoredMembers);
    }

    @Override
    public void executeCommand(String command, boolean onlyOnlineMembers) {
        this.handle.executeCommand(command, onlyOnlineMembers);
    }

    @Override
    public void executeCommand(String command, boolean onlyOnlineMembers, UUID... ignoredMembers) {
        this.handle.executeCommand(command, onlyOnlineMembers, ignoredMembers);
    }

    @Override
    public boolean isBeingRecalculated() {
        return this.handle.isBeingRecalculated();
    }

    @Override
    public void updateLastTime() {
        this.handle.updateLastTime();
    }

    @Override
    public void setCurrentlyActive() {
        this.handle.setCurrentlyActive();
    }

    @Override
    public void completeMission(Mission<?> mission) {
        this.handle.completeMission(mission);
    }

    @Override
    public void setCurrentlyActive(boolean active) {
        this.handle.setCurrentlyActive(active);
    }

    @Override
    public void resetMission(Mission<?> mission) {
        this.handle.resetMission(mission);
    }

    @Override
    public boolean isCurrentlyActive() {
        return this.handle.isCurrentlyActive();
    }

    @Override
    public boolean hasCompletedMission(Mission<?> mission) {
        return this.handle.hasCompletedMission(mission);
    }

    @Override
    public long getLastTimeUpdate() {
        return this.handle.getLastTimeUpdate();
    }

    @Override
    public boolean canCompleteMissionAgain(Mission<?> mission) {
        return this.handle.canCompleteMissionAgain(mission);
    }

    @Override
    public void setLastTimeUpdate(long lastTimeUpdate) {
        this.handle.setLastTimeUpdate(lastTimeUpdate);
    }

    @Override
    public int getAmountMissionCompleted(Mission<?> mission) {
        return this.handle.getAmountMissionCompleted(mission);
    }

    @Override
    public IslandBank getIslandBank() {
        return this.handle.getIslandBank();
    }

    @Override
    public void setAmountMissionCompleted(Mission<?> mission, int finishCount) {
        this.handle.setAmountMissionCompleted(mission, finishCount);
    }

    @Override
    public BigDecimal getBankLimit() {
        return this.handle.getBankLimit();
    }

    @Override
    public List<Mission<?>> getCompletedMissions() {
        return this.handle.getCompletedMissions();
    }

    @Override
    public void setBankLimit(BigDecimal bankLimit) {
        this.handle.setBankLimit(bankLimit);
    }

    @Override
    public Map<Mission<?>, Integer> getCompletedMissionsWithAmounts() {
        return this.handle.getCompletedMissionsWithAmounts();
    }

    @Override
    public BigDecimal getBankLimitRaw() {
        return this.handle.getBankLimitRaw();
    }

    @Override
    public DatabaseBridge getDatabaseBridge() {
        return this.handle.getDatabaseBridge();
    }

    @Override
    public boolean giveInterest(boolean checkOnlineOwner) {
        return this.handle.giveInterest(checkOnlineOwner);
    }

    @Override
    public PersistentDataContainer getPersistentDataContainer() {
        return this.handle.getPersistentDataContainer();
    }

    @Override
    public long getLastInterestTime() {
        return this.handle.getLastInterestTime();
    }

    @Override
    public boolean isPersistentDataContainerEmpty() {
        return this.handle.isPersistentDataContainerEmpty();
    }

    @Override
    public void setLastInterestTime(long lastInterest) {
        this.handle.setLastInterestTime(lastInterest);
    }

    @Override
    public void savePersistentDataContainer() {
        this.handle.savePersistentDataContainer();
    }

    @Override
    public long getNextInterest() {
        return this.handle.getNextInterest();
    }

    @Override
    public void handleBlockPlace(Block block) {
        this.handle.handleBlockPlace(block);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Block block) {
        return this.handle.handleBlockPlaceWithResult(block);
    }

    @Override
    public void handleBlockPlace(Key key) {
        this.handle.handleBlockPlace(key);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Key key) {
        return this.handle.handleBlockPlaceWithResult(key);
    }

    @Override
    public void handleBlockPlace(Block block, @Size int amount) {
        this.handle.handleBlockPlace(block, amount);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Block block, @Size int amount) {
        return this.handle.handleBlockPlaceWithResult(block, amount);
    }

    @Override
    public void handleBlockPlace(Key key, @Size int amount) {
        this.handle.handleBlockPlace(key, amount);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Key key, @Size int amount) {
        return this.handle.handleBlockPlaceWithResult(key, amount);
    }

    @Override
    public void handleBlockPlace(Block block, @Size int amount, @IslandBlockFlags int flags) {
        this.handle.handleBlockPlace(block, amount, flags);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Block block, @Size int amount, @IslandBlockFlags int flags) {
        return this.handle.handleBlockPlaceWithResult(block, amount, flags);
    }

    @Override
    public void handleBlockPlace(Key key, @Size int amount, @IslandBlockFlags int flags) {
        this.handle.handleBlockPlace(key, amount, flags);
    }

    @Override
    public BlockChangeResult handleBlockPlaceWithResult(Key key, @Size int amount, @IslandBlockFlags int flags) {
        return this.handle.handleBlockPlaceWithResult(key, amount, flags);
    }

    @Override
    @Deprecated
    public void handleBlockPlace(Block block, @Size int amount, boolean save) {
        this.handle.handleBlockPlace(block, amount, save);
    }

    @Override
    @Deprecated
    public void handleBlockPlace(Key key, @Size int amount, boolean save) {
        this.handle.handleBlockPlace(key, amount, save);
    }

    @Override
    @Deprecated
    public void handleBlockPlace(Key key, BigInteger amount, boolean save) {
        this.handle.handleBlockPlace(key, amount, save);
    }

    @Override
    @Deprecated
    public void handleBlockPlace(Key key, BigInteger amount, boolean save, boolean updateLastTimeStatus) {
        this.handle.handleBlockPlace(key, amount, save, updateLastTimeStatus);
    }

    @Override
    public void handleBlocksPlace(Map<Key, Integer> blocks) {
        this.handle.handleBlocksPlace(blocks);
    }

    @Override
    public Map<Key, BlockChangeResult> handleBlocksPlaceWithResult(Map<Key, Integer> blocks) {
        return this.handle.handleBlocksPlaceWithResult(blocks);
    }

    @Override
    public void handleBlocksPlace(Map<Key, Integer> blocks, @IslandBlockFlags int flags) {
        this.handle.handleBlocksPlace(blocks, flags);
    }

    @Override
    public Map<Key, BlockChangeResult> handleBlocksPlaceWithResult(Map<Key, Integer> blocks, @IslandBlockFlags int flags) {
        return this.handle.handleBlocksPlaceWithResult(blocks, flags);
    }

    @Override
    public void handleBlockBreak(Block block) {
        this.handle.handleBlockBreak(block);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Block block) {
        return this.handle.handleBlockBreakWithResult(block);
    }

    @Override
    public void handleBlockBreak(Key key) {
        this.handle.handleBlockBreak(key);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Key key) {
        return this.handle.handleBlockBreakWithResult(key);
    }

    @Override
    public void handleBlockBreak(Block block, @Size int amount) {
        this.handle.handleBlockBreak(block, amount);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Block block, @Size int amount) {
        return this.handle.handleBlockBreakWithResult(block, amount);
    }

    @Override
    public void handleBlockBreak(Key key, @Size int amount) {
        this.handle.handleBlockBreak(key, amount);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Key key, @Size int amount) {
        return this.handle.handleBlockBreakWithResult(key, amount);
    }

    @Override
    public void handleBlockBreak(Block block, @Size int amount, @IslandBlockFlags int flags) {
        this.handle.handleBlockBreak(block, amount, flags);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Block block, @Size int amount, @IslandBlockFlags int flags) {
        return this.handle.handleBlockBreakWithResult(block, amount, flags);
    }

    @Override
    public void handleBlockBreak(Key key, @Size int amount, @IslandBlockFlags int flags) {
        this.handle.handleBlockBreak(key, amount, flags);
    }

    @Override
    public BlockChangeResult handleBlockBreakWithResult(Key key, @Size int amount, @IslandBlockFlags int flags) {
        return this.handle.handleBlockBreakWithResult(key, amount, flags);
    }

    @Override
    @Deprecated
    public void handleBlockBreak(Block block, @Size int amount, boolean save) {
        this.handle.handleBlockBreak(block, amount, save);
    }

    @Override
    @Deprecated
    public void handleBlockBreak(Key key, @Size int amount, boolean save) {
        this.handle.handleBlockBreak(key, amount, save);
    }

    @Override
    @Deprecated
    public void handleBlockBreak(Key key, BigInteger amount, boolean save) {
        this.handle.handleBlockBreak(key, amount, save);
    }

    @Override
    public void handleBlocksBreak(Map<Key, Integer> blocks) {
        this.handle.handleBlocksBreak(blocks);
    }

    @Override
    public Map<Key, BlockChangeResult> handleBlocksBreakWithResult(Map<Key, Integer> blocks) {
        return this.handle.handleBlocksBreakWithResult(blocks);
    }

    @Override
    public void handleBlocksBreak(Map<Key, Integer> blocks, @IslandBlockFlags int flags) {
        this.handle.handleBlocksBreak(blocks, flags);
    }

    @Override
    public Map<Key, BlockChangeResult> handleBlocksBreakWithResult(Map<Key, Integer> blocks, @IslandBlockFlags int flags) {
        return this.handle.handleBlocksBreakWithResult(blocks, flags);
    }

    @Override
    public boolean isChunkDirty(World world, int chunkX, int chunkZ) {
        return this.handle.isChunkDirty(world, chunkX, chunkZ);
    }

    @Override
    public boolean isChunkDirty(String worldName, int chunkX, int chunkZ) {
        return this.handle.isChunkDirty(worldName, chunkX, chunkZ);
    }

    @Override
    public boolean isChunkDirty(WorldInfo worldInfo, int chunkX, int chunkZ) {
        return this.handle.isChunkDirty(worldInfo, chunkX, chunkZ);
    }

    @Override
    public void markChunkDirty(World world, int chunkX, int chunkZ, boolean save) {
        this.handle.markChunkDirty(world, chunkX, chunkZ, save);
    }

    @Override
    public void markChunkDirty(WorldInfo worldInfo, int chunkX, int chunkZ, boolean save) {
        this.handle.markChunkDirty(worldInfo, chunkX, chunkZ, save);
    }

    @Override
    public void markChunkEmpty(World world, int chunkX, int chunkZ, boolean save) {
        this.handle.markChunkEmpty(world, chunkX, chunkZ, save);
    }

    @Override
    public void markChunkEmpty(WorldInfo worldInfo, int chunkX, int chunkZ, boolean save) {
        this.handle.markChunkEmpty(worldInfo, chunkX, chunkZ, save);
    }

    @Override
    public BigInteger getBlockCountAsBigInteger(Key key) {
        return this.handle.getBlockCountAsBigInteger(key);
    }

    @Override
    public Map<Key, BigInteger> getBlockCountsAsBigInteger() {
        return this.handle.getBlockCountsAsBigInteger();
    }

    @Override
    public BigInteger getExactBlockCountAsBigInteger(Key key) {
        return this.handle.getExactBlockCountAsBigInteger(key);
    }

    @Override
    public void clearBlockCounts() {
        this.handle.clearBlockCounts();
    }

    @Override
    public IslandBlocksTrackerAlgorithm getBlocksTracker() {
        return this.handle.getBlocksTracker();
    }

    @Override
    public BigDecimal getWorth() {
        return this.handle.getWorth();
    }

    @Override
    public BigDecimal getRawWorth() {
        return this.handle.getRawWorth();
    }

    @Override
    public BigDecimal getBonusWorth() {
        return this.handle.getBonusWorth();
    }

    @Override
    public void setBonusWorth(BigDecimal bonusWorth) {
        this.handle.setBonusWorth(bonusWorth);
    }

    @Override
    public BigDecimal getBonusLevel() {
        return this.handle.getBonusLevel();
    }

    @Override
    public void setBonusLevel(BigDecimal bonusLevel) {
        this.handle.setBonusLevel(bonusLevel);
    }

    @Override
    public BigDecimal getIslandLevel() {
        return this.handle.getIslandLevel();
    }

    @Override
    public BigDecimal getRawLevel() {
        return this.handle.getRawLevel();
    }

    @Override
    public UpgradeLevel getUpgradeLevel(Upgrade upgrade) {
        return this.handle.getUpgradeLevel(upgrade);
    }

    @Override
    public void setUpgradeLevel(Upgrade upgrade, int level) {
        this.handle.setUpgradeLevel(upgrade, level);
    }

    @Override
    public Map<String, Integer> getUpgrades() {
        return this.handle.getUpgrades();
    }

    @Override
    public void syncUpgrades() {
        this.handle.syncUpgrades();
    }

    @Override
    public void updateUpgrades() {
        this.handle.updateUpgrades();
    }

    @Override
    public long getLastTimeUpgrade() {
        return this.handle.getLastTimeUpgrade();
    }

    @Override
    public boolean hasActiveUpgradeCooldown() {
        return this.handle.hasActiveUpgradeCooldown();
    }

    @Override
    public double getCropGrowthMultiplier() {
        return this.handle.getCropGrowthMultiplier();
    }

    @Override
    public void setCropGrowthMultiplier(double cropGrowth) {
        this.handle.setCropGrowthMultiplier(cropGrowth);
    }

    @Override
    public double getExperienceDropsMultiplier() {
        return this.handle.getExperienceDropsMultiplier();
    }

    @Override
    public double getExperienceDropsRaw() {
        return this.handle.getExperienceDropsRaw();
    }

    @Override
    public void setExperienceDropsMultiplier(double experienceDrops) {
        this.handle.setExperienceDropsMultiplier(experienceDrops);
    }

    @Override
    public double getCropGrowthRaw() {
        return this.handle.getCropGrowthRaw();
    }

    @Override
    public double getSpawnerRatesMultiplier() {
        return this.handle.getSpawnerRatesMultiplier();
    }

    @Override
    public void setSpawnerRatesMultiplier(double spawnerRates) {
        this.handle.setSpawnerRatesMultiplier(spawnerRates);
    }

    @Override
    public double getSpawnerRatesRaw() {
        return this.handle.getSpawnerRatesRaw();
    }

    @Override
    public double getMobDropsMultiplier() {
        return this.handle.getMobDropsMultiplier();
    }

    @Override
    public void setMobDropsMultiplier(double mobDrops) {
        this.handle.setMobDropsMultiplier(mobDrops);
    }

    @Override
    public double getMobDropsRaw() {
        return this.handle.getMobDropsRaw();
    }

    @Override
    public int getBlockLimit(Key key) {
        return this.handle.getBlockLimit(key);
    }

    @Override
    public int getBlockLimitRaw(Key key) {
        return this.handle.getBlockLimitRaw(key);
    }

    @Override
    public int getExactBlockLimit(Key key) {
        return this.handle.getExactBlockLimit(key);
    }

    @Override
    public int getExactBlockLimitRaw(Key key) {
        return this.handle.getExactBlockLimitRaw(key);
    }

    @Override
    public Key getBlockLimitKey(Key key) {
        return this.handle.getBlockLimitKey(key);
    }

    @Override
    public Map<Key, Integer> getBlocksLimits() {
        return this.handle.getBlocksLimits();
    }

    @Override
    public Map<Key, Integer> getCustomBlocksLimits() {
        return this.handle.getCustomBlocksLimits();
    }

    @Override
    public void clearBlockLimits() {
        this.handle.clearBlockLimits();
    }

    @Override
    public void setBlockLimit(Key key, int limit) {
        this.handle.setBlockLimit(key, limit);
    }

    @Override
    public void removeBlockLimit(Key key) {
        this.handle.removeBlockLimit(key);
    }

    @Override
    public boolean hasReachedBlockLimit(Key key) {
        return this.handle.hasReachedBlockLimit(key);
    }

    @Override
    public boolean hasReachedBlockLimit(Key key, @Size int amount) {
        return this.handle.hasReachedBlockLimit(key, amount);
    }

    @Override
    public int getBlockCategoryLimit(KeyCategory blockCategory) {
        return this.handle.getBlockCategoryLimit(blockCategory);
    }

    @Override
    public int getBlockCategoryLimitRaw(KeyCategory blockCategory) {
        return this.handle.getBlockCategoryLimitRaw(blockCategory);
    }

    @Override
    public Map<KeyCategory, Integer> getBlockCategoryLimits() {
        return this.handle.getBlockCategoryLimits();
    }

    @Override
    public Map<KeyCategory, Integer> getCustomBlockCategoryLimits() {
        return this.handle.getCustomBlockCategoryLimits();
    }

    @Override
    public void clearBlockCategoryLimits() {
        this.handle.clearBlockCategoryLimits();
    }

    @Override
    public void setBlockCategoryLimit(KeyCategory blockCategory, int limit) {
        this.handle.setBlockCategoryLimit(blockCategory, limit);
    }

    @Override
    public void removeBlockCategoryLimit(KeyCategory blockCategory) {
        this.handle.removeBlockCategoryLimit(blockCategory);
    }

    @Override
    public int getEntityCategoryLimit(KeyCategory entityCategory) {
        return this.handle.getEntityCategoryLimit(entityCategory);
    }

    @Override
    public int getEntityCategoryLimitRaw(KeyCategory entityCategory) {
        return this.handle.getEntityCategoryLimitRaw(entityCategory);
    }

    @Override
    public Map<KeyCategory, Integer> getEntityCategoryLimits() {
        return this.handle.getEntityCategoryLimits();
    }

    @Override
    public Map<KeyCategory, Integer> getCustomEntityCategoryLimits() {
        return this.handle.getCustomEntityCategoryLimits();
    }

    @Override
    public void clearEntityCategoryLimits() {
        this.handle.clearEntityCategoryLimits();
    }

    @Override
    public void setEntityCategoryLimit(KeyCategory entityCategory, int limit) {
        this.handle.setEntityCategoryLimit(entityCategory, limit);
    }

    @Override
    public void removeEntityCategoryLimit(KeyCategory entityCategory) {
        this.handle.removeEntityCategoryLimit(entityCategory);
    }

    @Override
    public int getEntityLimit(EntityType entityType) {
        return this.handle.getEntityLimit(entityType);
    }

    @Override
    public int getEntityLimit(Key key) {
        return this.handle.getEntityLimit(key);
    }

    @Override
    public int getEntityLimitRaw(Key key) {
        return this.handle.getEntityLimitRaw(key);
    }

    @Override
    public int getExactEntityLimitRaw(Key key) {
        return this.handle.getExactEntityLimitRaw(key);
    }

    @Override
    public Map<Key, Integer> getEntitiesLimitsAsKeys() {
        return this.handle.getEntitiesLimitsAsKeys();
    }

    @Override
    public Map<Key, Integer> getCustomEntitiesLimits() {
        return this.handle.getCustomEntitiesLimits();
    }

    @Override
    public void clearEntitiesLimits() {
        this.handle.clearEntitiesLimits();
    }

    @Override
    public void setEntityLimit(EntityType entityType, int limit) {
        this.handle.setEntityLimit(entityType, limit);
    }

    @Override
    public void setEntityLimit(Key key, int limit) {
        this.handle.setEntityLimit(key, limit);
    }

    @Override
    public void removeEntityLimit(Key key) {
        this.handle.removeEntityLimit(key);
    }

    @Override
    public CompletableFuture<Boolean> hasReachedEntityLimit(EntityType entityType) {
        return this.handle.hasReachedEntityLimit(entityType);
    }

    @Override
    public CompletableFuture<Boolean> hasReachedEntityLimit(Key key) {
        return this.handle.hasReachedEntityLimit(key);
    }

    @Override
    public CompletableFuture<Boolean> hasReachedEntityLimit(EntityType entityType, @Size int amount) {
        return this.handle.hasReachedEntityLimit(entityType, amount);
    }

    @Override
    public CompletableFuture<Boolean> hasReachedEntityLimit(Key key, @Size int amount) {
        return this.handle.hasReachedEntityLimit(key, amount);
    }

    @Override
    public IslandEntitiesTrackerAlgorithm getEntitiesTracker() {
        return this.handle.getEntitiesTracker();
    }

    @Override
    public int getTeamLimit() {
        return this.handle.getTeamLimit();
    }

    @Override
    public void setTeamLimit(int teamLimit) {
        this.handle.setTeamLimit(teamLimit);
    }

    @Override
    public int getTeamLimitRaw() {
        return this.handle.getTeamLimitRaw();
    }

    @Override
    public int getWarpsLimit() {
        return this.handle.getWarpsLimit();
    }

    @Override
    public void setWarpsLimit(int warpsLimit) {
        this.handle.setWarpsLimit(warpsLimit);
    }

    @Override
    public int getWarpsLimitRaw() {
        return this.handle.getWarpsLimitRaw();
    }

    @Override
    public void setPotionEffect(PotionEffectType type, int level) {
        this.handle.setPotionEffect(type, level);
    }

    @Override
    public void removePotionEffect(PotionEffectType type) {
        this.handle.removePotionEffect(type);
    }

    @Override
    public int getPotionEffectLevel(PotionEffectType type) {
        return this.handle.getPotionEffectLevel(type);
    }

    @Override
    public int getPotionEffectLevelRaw(PotionEffectType type) {
        return this.handle.getPotionEffectLevelRaw(type);
    }

    @Override
    public Map<PotionEffectType, Integer> getPotionEffects() {
        return this.handle.getPotionEffects();
    }

    @Override
    public Map<PotionEffectType, Integer> getCustomPotionEffects() {
        return this.handle.getCustomPotionEffects();
    }

    @Override
    public void applyEffects(SuperiorPlayer superiorPlayer) {
        this.handle.applyEffects(superiorPlayer);
    }

    @Override
    public void applyEffects() {
        this.handle.applyEffects();
    }

    @Override
    public void removeEffects(SuperiorPlayer superiorPlayer) {
        this.handle.removeEffects(superiorPlayer);
    }

    @Override
    public void removeEffects() {
        this.handle.removeEffects();
    }

    @Override
    public void clearEffects() {
        this.handle.clearEffects();
    }

    @Override
    public void setRoleLimit(PlayerRole playerRole, int limit) {
        this.handle.setRoleLimit(playerRole, limit);
    }

    @Override
    public void removeRoleLimit(PlayerRole playerRole) {
        this.handle.removeRoleLimit(playerRole);
    }

    @Override
    public void clearRoleLimits() {
        this.handle.clearRoleLimits();
    }

    @Override
    public int getRoleLimit(PlayerRole playerRole) {
        return this.handle.getRoleLimit(playerRole);
    }

    @Override
    public int getRoleLimitRaw(PlayerRole playerRole) {
        return this.handle.getRoleLimitRaw(playerRole);
    }

    @Override
    public Map<PlayerRole, Integer> getRoleLimits() {
        return this.handle.getRoleLimits();
    }

    @Override
    public Map<PlayerRole, Integer> getCustomRoleLimits() {
        return this.handle.getCustomRoleLimits();
    }

    @Override
    public WarpCategory createWarpCategory(String name) {
        return this.handle.createWarpCategory(name);
    }

    @Nullable
    @Override
    public WarpCategory getWarpCategory(String name) {
        return this.handle.getWarpCategory(name);
    }

    @Nullable
    @Override
    public WarpCategory getWarpCategory(int slot) {
        return this.handle.getWarpCategory(slot);
    }

    @Override
    public void renameCategory(WarpCategory warpCategory, String newName) {
        this.handle.renameCategory(warpCategory, newName);
    }

    @Override
    public void deleteCategory(WarpCategory warpCategory) {
        this.handle.deleteCategory(warpCategory);
    }

    @Override
    public Map<String, WarpCategory> getWarpCategories() {
        return this.handle.getWarpCategories();
    }

    @Override
    public IslandWarp createWarp(String name, Location location, @Nullable WarpCategory warpCategory) {
        return this.handle.createWarp(name, location, warpCategory);
    }

    @Override
    public IslandWarp createWarp(String name, WorldInfo worldInfo, WorldPosition position, @Nullable WarpCategory warpCategory) {
        return this.handle.createWarp(name, worldInfo, position, warpCategory);
    }

    @Override
    public void relocateWarp(IslandWarp islandWarp, Location location) {
        this.handle.relocateWarp(islandWarp, location);
    }

    @Override
    public void renameWarp(IslandWarp islandWarp, String name) {
        this.handle.renameWarp(islandWarp, name);
    }

    @Nullable
    @Override
    @Deprecated
    public IslandWarp getWarp(Location location) {
        return this.handle.getWarp(location);
    }

    @Override
    public List<IslandWarp> getWarps(Location location) {
        return this.handle.getWarps(location);
    }

    @Override
    public List<IslandWarp> getWarps(Dimension dimension, WorldPosition worldPosition) {
        return this.handle.getWarps(dimension, worldPosition);
    }

    @Override
    public List<IslandWarp> getWarps(Dimension dimension, BlockPosition blockPosition) {
        return this.handle.getWarps(dimension, blockPosition);
    }

    @Nullable
    @Override
    public IslandWarp getWarp(String name) {
        return this.handle.getWarp(name);
    }

    @Override
    public void warpPlayer(SuperiorPlayer superiorPlayer, String warpName) {
        this.handle.warpPlayer(superiorPlayer, warpName);
    }

    @Override
    public void warpPlayer(SuperiorPlayer superiorPlayer, String warpName, boolean force) {
        this.handle.warpPlayer(superiorPlayer, warpName, force);
    }

    @Override
    @Deprecated
    public void deleteWarp(@Nullable SuperiorPlayer superiorPlayer, Location location) {
        this.handle.deleteWarp(superiorPlayer, location);
    }

    @Override
    public void deleteWarps(@Nullable SuperiorPlayer superiorPlayer, Location location) {
        this.handle.deleteWarps(superiorPlayer, location);
    }

    @Override
    public void deleteWarps(@Nullable SuperiorPlayer superiorPlayer, Dimension dimension, WorldPosition worldPosition) {
        this.handle.deleteWarps(superiorPlayer, dimension, worldPosition);
    }

    @Override
    public void deleteWarps(@Nullable SuperiorPlayer superiorPlayer, Dimension dimension, BlockPosition blockPosition) {
        this.handle.deleteWarps(superiorPlayer, dimension, blockPosition);
    }

    @Override
    public void deleteWarp(String name) {
        this.handle.deleteWarp(name);
    }

    @Override
    public Map<String, IslandWarp> getIslandWarps() {
        return this.handle.getIslandWarps();
    }

    @Override
    public Rating getRating(SuperiorPlayer superiorPlayer) {
        return this.handle.getRating(superiorPlayer);
    }

    @Override
    public void setRating(SuperiorPlayer superiorPlayer, Rating rating) {
        this.handle.setRating(superiorPlayer, rating);
    }

    @Override
    public void removeRating(SuperiorPlayer superiorPlayer) {
        this.handle.removeRating(superiorPlayer);
    }

    @Override
    public double getTotalRating() {
        return this.handle.getTotalRating();
    }

    @Override
    public int getRatingAmount() {
        return this.handle.getRatingAmount();
    }

    @Override
    public Map<UUID, Rating> getRatings() {
        return this.handle.getRatings();
    }

    @Override
    public void removeRatings() {
        this.handle.removeRatings();
    }

    @Override
    public boolean hasSettingsEnabled(IslandFlag islandFlag) {
        return this.handle.hasSettingsEnabled(islandFlag);
    }

    @Override
    public Map<IslandFlag, Byte> getAllSettings() {
        return this.handle.getAllSettings();
    }

    @Override
    public void enableSettings(IslandFlag islandFlag) {
        this.handle.enableSettings(islandFlag);
    }

    @Override
    public void disableSettings(IslandFlag islandFlag) {
        this.handle.disableSettings(islandFlag);
    }

    @Override
    public void resetSettings() {
        this.handle.resetSettings();
    }

    @Override
    public void setGeneratorPercentage(Key key, int percentage, Dimension dimension) {
        this.handle.setGeneratorPercentage(key, percentage, dimension);
    }

    @Override
    public boolean setGeneratorPercentage(Key key, int percentage, Dimension dimension,
                                          @Nullable SuperiorPlayer caller, boolean callEvent) {
        return this.handle.setGeneratorPercentage(key, percentage, dimension, caller, callEvent);
    }

    @Override
    public int getGeneratorPercentage(Key key, Dimension dimension) {
        return this.handle.getGeneratorPercentage(key, dimension);
    }

    @Override
    public int getExactGeneratorPercentage(Key key, Dimension dimension) {
        return this.handle.getExactGeneratorPercentage(key, dimension);
    }

    @Override
    @Deprecated
    public Map<String, Integer> getGeneratorPercentages(Dimension dimension) {
        return this.handle.getGeneratorPercentages(dimension);
    }

    @Override
    public Map<Key, Integer> getGeneratorPercentagesAsKeys(Dimension dimension) {
        return this.handle.getGeneratorPercentagesAsKeys(dimension);
    }

    @Override
    public void setGeneratorAmount(Key key, int amount, Dimension dimension) {
        this.handle.setGeneratorAmount(key, amount, dimension);
    }

    @Override
    public void removeGeneratorAmount(Key key, Dimension dimension) {
        this.handle.removeGeneratorAmount(key, dimension);
    }

    @Override
    public int getGeneratorAmount(Key key, Dimension dimension) {
        return this.handle.getGeneratorAmount(key, dimension);
    }

    @Override
    public int getGeneratorAmountRaw(Key key, Dimension dimension) {
        return this.handle.getGeneratorAmountRaw(key, dimension);
    }

    @Override
    public int getExactGeneratorAmount(Key key, Dimension dimension) {
        return this.handle.getExactGeneratorAmount(key, dimension);
    }

    @Override
    public int getExactGeneratorAmountRaw(Key key, Dimension dimension) {
        return this.handle.getExactGeneratorAmountRaw(key, dimension);
    }

    @Override
    public int getGeneratorTotalAmount(Dimension dimension) {
        return this.handle.getGeneratorTotalAmount(dimension);
    }

    @Override
    @Deprecated
    public Map<String, Integer> getGeneratorAmounts(Dimension dimension) {
        return this.handle.getGeneratorAmounts(dimension);
    }

    @Override
    public Map<Key, Integer> getGeneratorAmountsAsKeys(Dimension dimension) {
        return this.handle.getGeneratorAmountsAsKeys(dimension);
    }

    @Override
    public Map<Key, Integer> getCustomGeneratorAmounts(Dimension dimension) {
        return this.handle.getCustomGeneratorAmounts(dimension);
    }

    @Override
    public void clearGeneratorAmounts(Dimension dimension) {
        this.handle.clearGeneratorAmounts(dimension);
    }

    @Nullable
    @Override
    public Key generateBlock(Location location, boolean optimizeDefaultBlock) {
        return this.handle.generateBlock(location, optimizeDefaultBlock);
    }

    @Override
    public Key generateBlock(Location location, Dimension dimension, boolean optimizeDefaultBlock) {
        return this.handle.generateBlock(location, dimension, optimizeDefaultBlock);
    }

    @Override
    public boolean wasSchematicGenerated(Dimension dimension) {
        return this.handle.wasSchematicGenerated(dimension);
    }

    @Override
    public void setSchematicGenerate(Dimension dimension) {
        this.handle.setSchematicGenerate(dimension);
    }

    @Override
    public void setSchematicGenerate(Dimension dimension, boolean generated) {
        this.handle.setSchematicGenerate(dimension, generated);
    }

    @Override
    public Collection<Dimension> getGeneratedSchematics() {
        return this.handle.getGeneratedSchematics();
    }

    @Override
    public String getSchematicName() {
        return this.handle.getSchematicName();
    }

    @Override
    public int getPosition(SortingType sortingType) {
        return this.handle.getPosition(sortingType);
    }

    @Override
    public IslandChest[] getChest() {
        return this.handle.getChest();
    }

    @Override
    public int getChestSize() {
        return this.handle.getChestSize();
    }

    @Override
    public void setChestRows(int index, int rows) {
        this.handle.setChestRows(index, rows);
    }

    @Override
    public void updateChests() {
        this.handle.updateChests();
    }

    @Override
    public int hashCode() {
        return this.handle.hashCode();
    }

    @Override
    public boolean equals(Object o) {
        return this.handle.equals(o);
    }

    @Override
    public int compareTo(Island o) {
        return this.handle.compareTo(o);
    }

}
