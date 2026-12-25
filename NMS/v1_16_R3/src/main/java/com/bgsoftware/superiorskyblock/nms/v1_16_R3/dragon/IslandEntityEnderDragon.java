package com.bgsoftware.superiorskyblock.nms.v1_16_R3.dragon;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.config.SettingsManager;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.world.Dimension;
import com.bgsoftware.superiorskyblock.core.ObjectsPools;
import com.bgsoftware.superiorskyblock.nms.v1_16_R3.NMSChunksImpl;
import net.minecraft.server.v1_16_R3.BlockPosition;
import net.minecraft.server.v1_16_R3.DifficultyDamageScaler;
import net.minecraft.server.v1_16_R3.EntityEnderDragon;
import net.minecraft.server.v1_16_R3.EntityTypes;
import net.minecraft.server.v1_16_R3.EnumMobSpawn;
import net.minecraft.server.v1_16_R3.GroupDataEntity;
import net.minecraft.server.v1_16_R3.IDragonController;
import net.minecraft.server.v1_16_R3.MathHelper;
import net.minecraft.server.v1_16_R3.NBTTagCompound;
import net.minecraft.server.v1_16_R3.Vec3D;
import net.minecraft.server.v1_16_R3.World;
import net.minecraft.server.v1_16_R3.WorldAccess;
import net.minecraft.server.v1_16_R3.WorldServer;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_16_R3.entity.CraftEnderDragon;

public class IslandEntityEnderDragon extends EntityEnderDragon {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    public static EntityEnderDragon fromEntityTypes(EntityTypes<? extends EntityEnderDragon> entityTypes, World world) {
        return plugin.getGrid().isIslandsWorld(world.getWorld()) ? new IslandEntityEnderDragon(world) :
                new EntityEnderDragon(entityTypes, world);
    }

    private final Dimension dimension;
    private BlockPosition islandBlockPosition;
    // Whether the vertical velocity vanilla adds in this tick was not fixed yet.
    private boolean fixingVerticalFlightVelocity = false;

    public IslandEntityEnderDragon(WorldServer worldServer, BlockPosition islandBlockPosition) {
        this(worldServer);
        this.islandBlockPosition = islandBlockPosition;
    }

    private IslandEntityEnderDragon(World world) {
        super(EntityTypes.ENDER_DRAGON, world);
        this.dimension = plugin.getProviders().getWorldsProvider().getIslandsWorldDimension(world.getWorld());
    }

    @Nullable
    @Override
    public GroupDataEntity prepare(WorldAccess worldaccess,
                                   DifficultyDamageScaler difficultydamagescaler,
                                   EnumMobSpawn enummobspawn,
                                   @Nullable GroupDataEntity groupdataentity,
                                   @Nullable NBTTagCompound nbttagcompound) {
        if (this.islandBlockPosition == null)
            finalizeIslandEnderDragon();

        return super.prepare(worldaccess, difficultydamagescaler, enummobspawn, groupdataentity, nbttagcompound);
    }

    @Override
    public void loadData(NBTTagCompound nbtTagCompound) {
        super.loadData(nbtTagCompound);
        finalizeIslandEnderDragon();
    }

    @Override
    public void movementTick() {
        // Vanilla adds only a tenth of the vertical velocity the dragon needs to reach its flight target, which
        // makes it fly erratically, for example when diving to the exit portal (MC-272431). We apply the fix of
        // 26.4 to the dragons of islands.
        this.fixingVerticalFlightVelocity = true;
        try {
            DragonUtils.runWithPodiumPosition(this.islandBlockPosition, super::movementTick);
        } finally {
            this.fixingVerticalFlightVelocity = false;
        }
    }

    @Override
    public void setMot(Vec3D mot) {
        if (this.fixingVerticalFlightVelocity) {
            Vec3D fixedMot = getFixedFlightMot(mot);
            if (fixedMot != null) {
                // Vanilla adds the vertical velocity once a tick.
                this.fixingVerticalFlightVelocity = false;
                mot = fixedMot;
            }
        }

        super.setMot(mot);
    }

    @Override
    public CraftEnderDragon getBukkitEntity() {
        return (CraftEnderDragon) super.getBukkitEntity();
    }

    @Nullable
    private Vec3D getFixedFlightMot(Vec3D mot) {
        IDragonController currentPhase = getDragonControllerManager().a();
        Vec3D targetLocation = currentPhase.g();
        if (targetLocation == null)
            return null;

        // Same calculation as vanilla for the vertical velocity towards the flight target.
        double deltaX = targetLocation.x - locX();
        double deltaY = targetLocation.y - locY();
        double deltaZ = targetLocation.z - locZ();
        double horizontalDistance = MathHelper.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        if (horizontalDistance > 0.0) {
            float flySpeed = currentPhase.f();
            deltaY = MathHelper.a(deltaY / horizontalDistance, (double) -flySpeed, (double) flySpeed);
        }

        // Only the vertical velocity vanilla adds towards the flight target is fixed. Other changes to the velocity of
        // the dragon in this tick do not match it.
        Vec3D currentMot = getMot();
        if (!mot.equals(currentMot.add(0.0, deltaY * 0.01, 0.0)))
            return null;

        return currentMot.add(0.0, deltaY * 0.1, 0.0);
    }

    private void finalizeIslandEnderDragon() {
        // Dragons created from unloaded chunks for counting entities are never added to the world.
        if (NMSChunksImpl.isCreatingFakeEntities())
            return;

        if (!(world instanceof WorldServer) || !(((WorldServer) world).getDragonBattle() instanceof EndWorldEnderDragonBattleHandler))
            return;

        EndWorldEnderDragonBattleHandler dragonBattleHandler = (EndWorldEnderDragonBattleHandler) ((WorldServer) world).getDragonBattle();

        Island island;
        try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
            island = plugin.getGrid().getIslandAt(getBukkitEntity().getLocation(wrapper.getHandle()));
        }

        if (island == null)
            return;

        Location middleBlock = island.getCenter(dimension);

        SettingsManager.Worlds.DimensionConfig dimensionConfig = plugin.getSettings().getWorlds().getDimensionConfig(dimension);
        if (dimensionConfig instanceof SettingsManager.Worlds.End) {
            middleBlock = ((SettingsManager.Worlds.End) dimensionConfig).getPortalOffset().applyToLocation(middleBlock);
        }

        this.islandBlockPosition = new BlockPosition(middleBlock.getX(), middleBlock.getY(), middleBlock.getZ());

        IslandEnderDragonBattle dragonBattle = new IslandEnderDragonBattle(island, (WorldServer) world, this.islandBlockPosition, this);
        dragonBattleHandler.addDragonBattle(island.getCache(), dragonBattle);
    }

}
