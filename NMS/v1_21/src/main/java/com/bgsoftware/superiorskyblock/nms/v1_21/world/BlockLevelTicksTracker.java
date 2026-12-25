package com.bgsoftware.superiorskyblock.nms.v1_21.world;

import com.bgsoftware.common.reflection.ReflectMethod;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.platform.event.GameEvent;
import com.bgsoftware.superiorskyblock.platform.event.GameEventFlags;
import com.bgsoftware.superiorskyblock.platform.event.GameEventPriority;
import com.bgsoftware.superiorskyblock.platform.event.GameEventType;
import com.bgsoftware.superiorskyblock.platform.event.args.GameEventArgs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.ticks.LevelTicks;
import org.bukkit.World;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.block.CraftBlockState;
import org.bukkit.craftbukkit.block.CraftBlockStates;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;

public class BlockLevelTicksTracker extends LevelTicks<Block> {

    private static final BiFunction<ServerLevel, Long, Boolean> IS_POSITION_TICKING_WITH_ENTITIES_LOADED_FUNCTION =
            initializePositionTickingWithEntitiesLoaded();

    private static final ReflectMethod<CraftBlockState> BLOCK_STATE_CREATE = new ReflectMethod<>(
            CraftBlockStates.class, "getBlockState", World.class, BlockPos.class, BlockState.class, BlockEntity.class);
    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    private final ServerLevel serverLevel;

    public BlockLevelTicksTracker(ServerLevel serverLevel) {
        super(chunkPos -> IS_POSITION_TICKING_WITH_ENTITIES_LOADED_FUNCTION.apply(serverLevel, chunkPos),
                serverLevel.getProfilerSupplier());
        this.serverLevel = serverLevel;
    }

    @Override
    public void tick(long gameTime, int maxAllowedTicks, BiConsumer<BlockPos, Block> ticker) {
        super.tick(gameTime, maxAllowedTicks, (blockPos, block) -> {
            BlockState oldState = this.serverLevel.getBlockState(blockPos);
            // The block entity must be captured before the tick, as it might be removed by it.
            BlockEntity oldBlockEntity = oldState.hasBlockEntity() ? this.serverLevel.getBlockEntity(blockPos) : null;
            try {
                // Only capture blocks related events
                plugin.getGameEventsDispatcher().startCaptureEvents(GameEventFlags.BLOCK_EVENT | GameEventFlags.MAYBE_BLOCK_EVENT);
                ticker.accept(blockPos, block);
            } finally {
                List<GameEvent<?>> capturedEvents = plugin.getGameEventsDispatcher().stopCaptureEvents();
                // Remove events that do not record a block change, so they never suppress the BlockUpdateShapeEvent
                capturedEvents.removeIf(GameEvent::doesNotRecordBlockChange);
                // We don't want to fire the BlockUpdateShapeEvent if another event was fired in the tick method.
                // This is to prevent blocks from being considered updated twice.
                if (!capturedEvents.isEmpty())
                    return;
            }
            BlockState newState = this.serverLevel.getBlockState(blockPos);
            if (oldState.getBlock() != newState.getBlock()) {
                // We cannot create a snapshot of the old state without its block entity.
                if (oldState.hasBlockEntity() && oldBlockEntity == null)
                    return;

                // Block was changed, let's call an update
                GameEventArgs.BlockUpdateShapeEvent blockUpdateShapeEvent = new GameEventArgs.BlockUpdateShapeEvent();
                blockUpdateShapeEvent.block = CraftBlock.at(this.serverLevel, blockPos);
                blockUpdateShapeEvent.oldState = BLOCK_STATE_CREATE.invoke(null, blockUpdateShapeEvent.block.getWorld(), blockPos, oldState, oldBlockEntity);
                if (blockUpdateShapeEvent.oldState == null)
                    return;

                GameEvent<GameEventArgs.BlockUpdateShapeEvent> gameEvent = GameEventType.BLOCK_UPDATE_SHAPE_EVENT.createEvent(blockUpdateShapeEvent);
                plugin.getGameEventsDispatcher().onGameEvent(gameEvent, GameEventPriority.MONITOR);
            }
        });
    }

    private static boolean isPositionTickingWithEntitiesLoadedSpigot(ServerLevel serverLevel, long chunkPos) {
        return serverLevel.areEntitiesLoaded(chunkPos) && serverLevel.getChunkSource().isPositionTicking(chunkPos);
    }

    private static boolean isPositionTickingWithEntitiesLoadedPaper(ServerLevel serverLevel, long chunkPos) {
        ca.spottedleaf.moonrise.patches.chunk_system.scheduling.NewChunkHolder chunkHolder =
                serverLevel.moonrise$getChunkTaskScheduler().chunkHolderManager.getChunkHolder(chunkPos);
        return chunkHolder != null && chunkHolder.isTickingReady();
    }

    private static BiFunction<ServerLevel, Long, Boolean> initializePositionTickingWithEntitiesLoaded() {
        try {
            Class.forName("ca.spottedleaf.moonrise.patches.chunk_system.scheduling.NewChunkHolder");
            return BlockLevelTicksTracker::isPositionTickingWithEntitiesLoadedPaper;
        } catch (Throwable error) {
            return BlockLevelTicksTracker::isPositionTickingWithEntitiesLoadedSpigot;
        }
    }

}
