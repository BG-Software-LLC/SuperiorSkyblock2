package com.bgsoftware.superiorskyblock.nms.v1_16_R3;

import com.bgsoftware.common.reflection.ClassInfo;
import com.bgsoftware.common.reflection.ReflectField;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.commands.CommandsHelper;
import com.bgsoftware.superiorskyblock.core.ObjectsPools;
import com.bgsoftware.superiorskyblock.core.Text;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.formatting.impl.ChatFormatter;
import com.bgsoftware.superiorskyblock.core.io.ClassProcessor;
import com.bgsoftware.superiorskyblock.nms.NMSAlgorithms;
import com.bgsoftware.superiorskyblock.nms.algorithms.PaperGlowEnchantment;
import com.bgsoftware.superiorskyblock.nms.algorithms.SpigotGlowEnchantment;
import com.bgsoftware.superiorskyblock.nms.v1_16_R3.menu.MenuTileEntityBrewing;
import com.bgsoftware.superiorskyblock.nms.v1_16_R3.menu.MenuTileEntityDispenser;
import com.bgsoftware.superiorskyblock.nms.v1_16_R3.menu.MenuTileEntityFurnace;
import com.bgsoftware.superiorskyblock.nms.v1_16_R3.menu.MenuTileEntityHopper;
import com.bgsoftware.superiorskyblock.nms.v1_16_R3.world.BlockEntityCache;
import com.bgsoftware.superiorskyblock.nms.v1_16_R3.world.KeyBlocksCache;
import io.papermc.paper.chat.ChatComposer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.minecraft.server.v1_16_R3.Block;
import net.minecraft.server.v1_16_R3.BlockLectern;
import net.minecraft.server.v1_16_R3.BlockPosition;
import net.minecraft.server.v1_16_R3.EntityFallingBlock;
import net.minecraft.server.v1_16_R3.EntityMinecartAbstract;
import net.minecraft.server.v1_16_R3.IBlockData;
import net.minecraft.server.v1_16_R3.IChatBaseComponent;
import net.minecraft.server.v1_16_R3.IInventory;
import net.minecraft.server.v1_16_R3.IRegistry;
import net.minecraft.server.v1_16_R3.MinecraftServer;
import net.minecraft.server.v1_16_R3.TagsItem;
import net.minecraft.server.v1_16_R3.World;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.defaults.BukkitCommand;
import org.bukkit.craftbukkit.v1_16_R3.CraftServer;
import org.bukkit.craftbukkit.v1_16_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_16_R3.block.CraftBlock;
import org.bukkit.craftbukkit.v1_16_R3.command.CraftCommandMap;
import org.bukkit.craftbukkit.v1_16_R3.entity.CraftFallingBlock;
import org.bukkit.craftbukkit.v1_16_R3.entity.CraftMinecart;
import org.bukkit.craftbukkit.v1_16_R3.inventory.CraftInventoryCustom;
import org.bukkit.craftbukkit.v1_16_R3.inventory.CraftItemStack;
import org.bukkit.craftbukkit.v1_16_R3.util.CraftChatMessage;
import org.bukkit.craftbukkit.v1_16_R3.util.CraftMagicNumbers;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Field;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiFunction;

public class NMSAlgorithmsImpl implements NMSAlgorithms {

    private static final ReflectField<Object> MINECRAFT_SERVER_TPS1 = new ReflectField<>(
            MinecraftServer.class, Object.class, "tps1");

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    private static final ReflectField<Object> ADVENTURE_TITLE_FIELD = new ReflectField<>(
            new ClassInfo("inventory.CraftInventoryCustom$MinecraftInventory",
                    ClassInfo.PackageType.CRAFTBUKKIT), Object.class, "adventure$title").removeFinal();

    private static final ReflectField<String> TITLE_FIELD = new ReflectField<String>(
            new ClassInfo("inventory.CraftInventoryCustom$MinecraftInventory",
                    ClassInfo.PackageType.CRAFTBUKKIT), String.class, "title").removeFinal();

    private static final Enchantment GLOW_ENCHANT = initializeGlowEnchantment();

    private static final EnumMap<InventoryType, MenuCreator> MENUS_HOLDER_CREATORS = new EnumMap<>(InventoryType.class);

    static {
        MENUS_HOLDER_CREATORS.put(InventoryType.DISPENSER, MenuTileEntityDispenser::new);
        MENUS_HOLDER_CREATORS.put(InventoryType.DROPPER, MenuTileEntityDispenser::new);
        MENUS_HOLDER_CREATORS.put(InventoryType.FURNACE, MenuTileEntityFurnace::new);
        MENUS_HOLDER_CREATORS.put(InventoryType.BREWING, MenuTileEntityBrewing::new);
        MENUS_HOLDER_CREATORS.put(InventoryType.HOPPER, MenuTileEntityHopper::new);
        MENUS_HOLDER_CREATORS.put(InventoryType.BLAST_FURNACE, MenuTileEntityFurnace::new);
        MENUS_HOLDER_CREATORS.put(InventoryType.SMOKER, MenuTileEntityFurnace::new);
    }

    private final ClassProcessor CLASS_PROCESSOR = new ClassProcessor() {
        @Override
        public byte[] processClass(byte[] classBytes, String path) {
            return Bukkit.getUnsafe().processClass(plugin.getDescription(), path, classBytes);
        }
    };

    @Override
    public void setTitle(Inventory inventory, String title) {
        if (!(inventory instanceof CraftInventoryCustom)) {
            return;
        }

        CraftInventoryCustom craftInventoryCustom = (CraftInventoryCustom) inventory;
        IInventory iInventory = craftInventoryCustom.getInventory();

        if (ADVENTURE_TITLE_FIELD.isValid()) {
            net.kyori.adventure.text.Component component = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize(title);
            ADVENTURE_TITLE_FIELD.set(iInventory, component);
        }

        if (TITLE_FIELD.isValid()) {
            TITLE_FIELD.set(iInventory, title);
        }
    }

    @Override
    public void registerCommand(BukkitCommand command) {
        ((CraftServer) plugin.getServer()).getCommandMap().register("superiorskyblock2", command);
    }

    @Override
    public void unregisterCommand(BukkitCommand command) {
        CraftCommandMap commandMap = (CraftCommandMap) ((CraftServer) plugin.getServer()).getCommandMap();
        CommandsHelper.unregisterCommand(commandMap, commandMap.getKnownCommands(), command);
    }

    @Override
    public String parseSignLine(String original) {
        return IChatBaseComponent.ChatSerializer.a(CraftChatMessage.fromString(original)[0]);
    }

    @Override
    public int getCombinedId(Location location) {
        World world = ((CraftWorld) location.getWorld()).getHandle();
        IBlockData blockData;
        try (ObjectsPools.Wrapper<BlockPosition.MutableBlockPosition> wrapper = NMSUtils.BLOCK_POS_POOL.obtain()) {
            wrapper.getHandle().d(location.getBlockX(), location.getBlockY(), location.getBlockZ());
            blockData = world.getType(wrapper.getHandle());
        }
        return Block.getCombinedId(blockData);
    }

    @Override
    public int getCombinedId(Material material, byte data) {
        IBlockData blockData;

        if (data == 0) {
            Block block = CraftMagicNumbers.getBlock(material);
            if (block == null)
                return -1;
            blockData = block.getBlockData();
        } else {
            blockData = CraftMagicNumbers.getBlock(material, data);
        }

        return blockData == null ? -1 : Block.getCombinedId(blockData);
    }

    @Override
    public Optional<String> getTileEntityIdFromCombinedId(int combinedId) {
        IBlockData blockData = Block.getByCombinedId(combinedId);

        if (!blockData.getBlock().isTileEntity())
            return Optional.empty();

        String id = BlockEntityCache.getTileEntityId(blockData);

        return Text.isBlank(id) ? Optional.empty() : Optional.of(id);
    }

    @Override
    public int compareMaterials(Material o1, Material o2) {
        int firstMaterial = o1.isBlock() ? Block.getCombinedId(CraftMagicNumbers.getBlock(o1).getBlockData()) : o1.ordinal();
        int secondMaterial = o2.isBlock() ? Block.getCombinedId(CraftMagicNumbers.getBlock(o2).getBlockData()) : o2.ordinal();
        return Integer.compare(firstMaterial, secondMaterial);
    }

    @Override
    public short getBlockDataValue(BlockState blockState) {
        BlockData blockData = blockState.getBlockData();
        return (short) (blockData instanceof Ageable ? ((Ageable) blockData).getAge() : 0);
    }

    @Override
    public short getBlockDataValue(org.bukkit.block.Block block) {
        BlockData blockData = block.getBlockData();
        return (short) (blockData instanceof Ageable ? ((Ageable) blockData).getAge() : 0);
    }

    @Override
    public short getMaxBlockDataValue(Material material) {
        if (!material.isBlock())
            return 0;

        BlockData blockData = Bukkit.createBlockData(material);
        return (short) (blockData instanceof Ageable ? ((Ageable) blockData).getMaximumAge() : 0);
    }

    @Override
    public Key getBlockKey(int combinedId) {
        Block block = Block.getByCombinedId(combinedId).getBlock();
        return KeyBlocksCache.getBlockKey(block);
    }

    @Override
    public Key getMinecartBlock(org.bukkit.entity.Minecart bukkitMinecart) {
        EntityMinecartAbstract minecart = ((CraftMinecart) bukkitMinecart).getHandle();
        Block block = minecart.getDisplayBlock().getBlock();
        return KeyBlocksCache.getBlockKey(block);
    }

    @Override
    public Key getFallingBlockType(FallingBlock bukkitFallingBlock) {
        EntityFallingBlock fallingBlock = ((CraftFallingBlock) bukkitFallingBlock).getHandle();
        Block block = fallingBlock.getBlock().getBlock();
        return KeyBlocksCache.getBlockKey(block);
    }

    @Override
    public boolean canPlaceBookIntoLectern(org.bukkit.block.Block lectern, ItemStack book) {
        // Check book is actually a book a lectern can take
        if (!CraftItemStack.asNMSCopy(book).getItem().a(TagsItem.LECTERN_BOOKS))
            return false;

        // Check lectern has no book inside it already
        IBlockData blockData = ((CraftBlock) lectern).getNMS();
        return !blockData.get(BlockLectern.c);
    }

    @Override
    public void setCustomModel(ItemMeta itemMeta, int customModel) {
        itemMeta.setCustomModelData(customModel);
    }

    @Override
    public void setItemModel(ItemMeta itemMeta, String itemModel) {
        // Doesn't exist
    }

    @Override
    public void setRarity(ItemMeta itemMeta, String rarity) {
        // Doesn't exist
    }

    @Override
    public void setTrim(ItemMeta itemMeta, String trimMaterial, String trimPattern) {
        // Doesn't exist
    }

    @Override
    public void setHideTooltip(ItemMeta itemMeta) {
        // Doesn't exist
    }

    @Override
    public void addPotion(PotionMeta potionMeta, PotionEffect potionEffect) {
        if (!potionMeta.hasCustomEffects())
            potionMeta.setColor(potionEffect.getType().getColor());
        potionMeta.addCustomEffect(potionEffect, true);
    }

    @Override
    public String getMinecraftKey(ItemStack itemStack) {
        return IRegistry.ITEM.getKey(CraftItemStack.asNMSCopy(itemStack).getItem()).toString();
    }

    @Override
    public void makeItemGlow(ItemMeta itemMeta) {
        itemMeta.addEnchant(GLOW_ENCHANT, 1, true);
    }

    @Override
    public int getMaxWorldSize() {
        return Bukkit.getMaxWorldSize();
    }

    @Override
    public double getCurrentTps() {
        if (MINECRAFT_SERVER_TPS1.isValid())
            return MinecraftServer.getServer().tps1.getAverage();

        //noinspection removal
        return MinecraftServer.getServer().recentTps[0];
    }

    @Override
    public int getDataVersion() {
        return CraftMagicNumbers.INSTANCE.getDataVersion();
    }

    @Override
    public ClassProcessor getClassProcessor() {
        return CLASS_PROCESSOR;
    }

    @Override
    public void handlePaperChatRenderer(Object event) {
        if (!(event instanceof AsyncChatEvent))
            return;

        ChatComposer originalComposer = ((AsyncChatEvent) event).composer();
        ((AsyncChatEvent) event).composer(new ChatComposerWrapper(originalComposer).composer);
    }

    @Override
    public Object createMenuInventoryHolder(InventoryType inventoryType, InventoryHolder defaultHolder, String title) {
        MenuCreator menuCreator = MENUS_HOLDER_CREATORS.get(inventoryType);
        return menuCreator == null ? null : menuCreator.apply(defaultHolder, title);
    }

    @Override
    public Biome getBiome(String biomeName) {
        try {
            return Biome.valueOf(biomeName.toUpperCase(Locale.ENGLISH));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Enchantment initializeGlowEnchantment() {
        Enchantment glowEnchant;

        try {
            glowEnchant = new PaperGlowEnchantment("superiorskyblock_glowing_enchant");
        } catch (Throwable error) {
            glowEnchant = new SpigotGlowEnchantment("superiorskyblock_glowing_enchant");
        }

        try {
            Field field = Enchantment.class.getDeclaredField("acceptingNew");
            field.setAccessible(true);
            field.set(null, true);
            field.setAccessible(false);
        } catch (Exception ignored) {
        }

        try {
            Enchantment.registerEnchantment(glowEnchant);
        } catch (Exception ignored) {
        }

        return glowEnchant;
    }

    private interface MenuCreator extends BiFunction<InventoryHolder, String, IInventory> {

    }

    private static class ChatComposerWrapper {

        private final ChatComposer composer = new ChatComposer() {

            @Override
            public @NotNull Component composeChat(@NotNull Player source,
                                                  @NotNull Component sourceDisplayName,
                                                  @NotNull Component message) {
                String originalFormat = LegacyComponentSerializer.legacyAmpersand().serialize(
                        originalComposer.composeChat(source, sourceDisplayName, message));

                SuperiorPlayer superiorPlayer = plugin.getPlayers().getSuperiorPlayer(source);
                Island island = superiorPlayer.getIsland();

                return LegacyComponentSerializer.legacyAmpersand().deserialize(
                        Formatters.CHAT_FORMATTER.format(new ChatFormatter.ChatFormatArgs(originalFormat, superiorPlayer, island)));
            }

        };

        private final ChatComposer originalComposer;

        public ChatComposerWrapper(ChatComposer originalComposer) {
            this.originalComposer = originalComposer;
        }

    }

}
