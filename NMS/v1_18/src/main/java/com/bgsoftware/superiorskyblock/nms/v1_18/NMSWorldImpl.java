package com.bgsoftware.superiorskyblock.nms.v1_18;

import com.bgsoftware.common.reflection.ReflectField;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.nms.v1_18.vibration.IslandSculkSensorBlockEntity;
import com.bgsoftware.superiorskyblock.nms.v1_18.world.BlockLevelTicksTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.ticks.LevelTicks;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_18_R2.CraftWorld;
import org.bukkit.craftbukkit.v1_18_R2.generator.CustomChunkGenerator;

import java.lang.reflect.Modifier;

public class NMSWorldImpl extends com.bgsoftware.superiorskyblock.nms.v1_18.AbstractNMSWorld {

    private static final ReflectField<LevelTicks<Block>> BLOCK_TICKS = new ReflectField<LevelTicks<Block>>(
            ServerLevel.class, LevelTicks.class, Modifier.PRIVATE | Modifier.FINAL, 1).removeFinal();
    // The field is private on Spigot and public on Paper, therefore it is looked up by its name.
    private static final ReflectField<ChunkGenerator> CUSTOM_CHUNK_GENERATOR_DELEGATE = new ReflectField<>(
            CustomChunkGenerator.class, ChunkGenerator.class, "delegate");

    private static boolean alreadyWarned = false;

    public NMSWorldImpl(SuperiorSkyblockPlugin plugin) {
        super(plugin);
    }

    @Override
    protected void lerpSizeBetween(WorldBorder worldBorder, double oldSize, double newSize) {
        worldBorder.lerpSizeBetween(oldSize, newSize, Long.MAX_VALUE);
    }

    @Override
    protected Component[] getSignBlockEntityText(SignBlockEntity signBlockEntity) {
        return signBlockEntity.messages;
    }

    @Override
    protected void playPlaceSound(ServerLevel serverLevel, BlockPos blockPos) {
        SoundType soundType = serverLevel.getBlockState(blockPos).getSoundType();

        serverLevel.playSound(null, blockPos, soundType.getPlaceSound(), SoundSource.BLOCKS,
                (soundType.getVolume() + 1.0F) / 2.0F, soundType.getPitch() * 0.8F);
    }

    @Override
    protected ChunkGenerator getChunkGeneratorDelegate(CustomChunkGenerator chunkGenerator) {
        return CUSTOM_CHUNK_GENERATOR_DELEGATE.get(chunkGenerator);
    }

    @Override
    protected FlatLevelSource createFlatLevelSource(FlatLevelSource original, int seaLevel) {
        return new FlatLevelSource(original.structureSets, original.settings()) {
            @Override
            public int getSeaLevel() {
                return seaLevel;
            }
        };
    }

    @Override
    protected NoiseGeneratorSettings getNoiseGeneratorSettings(NoiseBasedChunkGenerator noiseBasedChunkGenerator) {
        return noiseBasedChunkGenerator.settings.value();
    }

    @Override
    public void replaceSculkSensorListener(Island island, Location location) {
        SculkSensorBlockEntity sculkSensorBlockEntity = NMSUtils.getBlockEntityAt(location, SculkSensorBlockEntity.class);
        if (sculkSensorBlockEntity == null || sculkSensorBlockEntity instanceof IslandSculkSensorBlockEntity)
            return;

        ServerLevel serverLevel = ((CraftWorld) location.getWorld()).getHandle();
        serverLevel.removeBlockEntity(sculkSensorBlockEntity.getBlockPos());

        serverLevel.setBlockEntity(new IslandSculkSensorBlockEntity(island, sculkSensorBlockEntity));
    }

    @Override
    public void listenBlockStateChanges(World world) {
        ServerLevel serverLevel = ((CraftWorld) world).getHandle();
        BLOCK_TICKS.set(serverLevel, new BlockLevelTicksTracker(serverLevel));
        // Chunks that are already loaded (such as spawn chunks) registered their block tick containers
        // in the replaced LevelTicks, therefore we register them again in the new one.
        for (Chunk chunk : world.getLoadedChunks()) {
            LevelChunk levelChunk = serverLevel.getChunkSource().getChunk(chunk.getX(), chunk.getZ(), false);
            if (levelChunk != null)
                levelChunk.registerTickContainerInLevel(serverLevel);
        }
        if (!alreadyWarned) {
            Log.warn("This version is old and you may experience issues with block changes detection");
            alreadyWarned = true;
        }
    }


}
