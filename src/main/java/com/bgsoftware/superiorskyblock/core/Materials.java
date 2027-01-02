package com.bgsoftware.superiorskyblock.core;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public enum Materials {

    CLOCK("WATCH"),
    PLAYER_HEAD("SKULL_ITEM", 3),
    GOLDEN_AXE("GOLD_AXE"),
    SPAWNER("MOB_SPAWNER"),
    SUNFLOWER("DOUBLE_PLANT"),
    BLACK_STAINED_GLASS_PANE("STAINED_GLASS_PANE", 15),
    BONE_MEAL("INK_SACK", 15),
    NETHER_PORTAL("PORTAL"),
    GRASS_BLOCK("GRASS"),
    END_PORTAL_FRAME("ENDER_PORTAL_FRAME"),
    ENDER_EYE("EYE_OF_ENDER");

    private static final EnumMap<Material, EnumSet<Tag>> MATERIAL_TAGS = setupMaterialTags();
    private static final Set<Material> BLOCK_NON_LEGACY_MATERIALS = filterToUnmodifiableSet(material ->
            material.isBlock() && !isLegacy(material));
    private static final Set<Material> SOLID_MATERIALS = filterToUnmodifiableSet(Material::isSolid);
    private static final Map<String, String> PATCHED_MATERIAL_NAMES = setupPatchedMaterialNames();

    private final Material material;
    private final short bukkitData;

    private final LazyReference<ItemStack> itemStack = new LazyReference<ItemStack>() {
        @Override
        protected ItemStack create() {
            return ServerVersion.isLegacy() ? new ItemStack(material, 1, bukkitData) :
                    new ItemStack(toBukkitType(), 1);
        }
    };

    Materials(String bukkitType) {
        this(bukkitType, 0);
    }

    Materials(String bukkitType, int bukkitData) {
        try {
            this.material = Material.valueOf(ServerVersion.isLegacy() ? bukkitType : name());
        } catch (Exception ex) {
            throw new IllegalArgumentException("Couldn't cast " + name() + " into a Bukkit enum. Contact Ome_R!");
        }
        this.bukkitData = (short) bukkitData;
    }

    public Material toBukkitType() {
        return this.material;
    }

    public ItemStack toBukkitItem() {
        return toBukkitItem(1);
    }

    public ItemStack toBukkitItem(int amount) {
        ItemStack itemStack = this.itemStack.get().clone();
        itemStack.setAmount(amount);
        return itemStack;
    }

    public static boolean hasTag(Material material, Tag tag) {
        EnumSet<Tag> materialsTag = MATERIAL_TAGS.get(material);
        return materialsTag != null && materialsTag.contains(tag);
    }

    public static boolean isWater(Material material) {
        return hasTag(material, Tag.WATER);
    }

    public static boolean isLegacy(Material material) {
        return hasTag(material, Tag.LEGACY);
    }

    public static boolean isRail(Material material) {
        return hasTag(material, Tag.RAIL);
    }

    public static boolean isMinecart(Material material) {
        return hasTag(material, Tag.MINECART);
    }

    public static boolean isChest(Material material) {
        return hasTag(material, Tag.CHEST);
    }

    public static boolean isBoat(Material material) {
        return hasTag(material, Tag.BOAT);
    }

    public static boolean isChestBoat(Material material) {
        return hasTag(material, Tag.CHEST_BOAT);
    }

    public static boolean isLava(Material material) {
        return hasTag(material, Tag.LAVA);
    }

    public static boolean isSign(Material material) {
        return hasTag(material, Tag.SIGN);
    }

    public static boolean isCauldron(Material material) {
        return hasTag(material, Tag.CAULDRON);
    }

    public static boolean isDye(Material material) {
        return hasTag(material, Tag.DYE);
    }

    public static boolean isSpawnEgg(Material material) {
        return hasTag(material, Tag.SPAWN_EGG);
    }

    public static boolean isCarpet(Material material) {
        return hasTag(material, Tag.CARPET);
    }

    public static boolean isHarness(Material material) {
        return hasTag(material, Tag.HARNESS);
    }

    public static boolean isBed(Material material) {
        return hasTag(material, Tag.BED);
    }

    public static boolean isHoe(Material material) {
        return hasTag(material, Tag.HOE);
    }

    public static boolean isShelf(Material material) {
        return hasTag(material, Tag.SHELF);
    }

    public static boolean isCopperGolemBlock(Material material) {
        return hasTag(material, Tag.COPPER_GOLEM);
    }

    public static boolean isCushion(Material material) {
        return hasTag(material, Tag.CUSHION);
    }

    public static boolean isDirt(Material material) {
        return hasTag(material, Tag.DIRT);
    }

    public static Set<Material> getBlocksNonLegacy() {
        return BLOCK_NON_LEGACY_MATERIALS;
    }

    public static Set<Material> getSolids() {
        return SOLID_MATERIALS;
    }

    public static String patchOldMaterialName(String type) {
        return PATCHED_MATERIAL_NAMES.getOrDefault(type, type);
    }

    private static Set<Material> filterToUnmodifiableSet(Predicate<Material> predicate) {
        EnumSet<Material> enumSet = EnumSet.noneOf(Material.class);
        Arrays.stream(Material.values()).filter(predicate).forEach(enumSet::add);
        return Collections.unmodifiableSet(enumSet);
    }

    private static EnumMap<Material, EnumSet<Tag>> setupMaterialTags() {
        EnumMap<Material, EnumSet<Tag>> enumMap = new EnumMap<>(Material.class);

        for (Material material : Material.values()) {
            EnumSet<Tag> materialTags = EnumSet.noneOf(Tag.class);

            String materialName = material.name();
            if (materialName.startsWith("LEGACY_"))
                materialTags.add(Tag.LEGACY);
            if (materialName.equals("WATER") || (ServerVersion.isLegacy() && materialName.equals("STATIONARY_WATER")))
                materialTags.add(Tag.WATER);
            if (materialName.contains("RAIL"))
                materialTags.add(Tag.RAIL);
            if (materialName.contains("MINECART"))
                materialTags.add(Tag.MINECART);
            if (material == Material.CHEST || materialName.endsWith("_CHEST") ||
                    materialName.contains("SHULKER_BOX") || materialName.equals("BARREL"))
                materialTags.add(Tag.CHEST);
            if (materialName.contains("BOAT") || materialName.contains("_RAFT"))
                materialTags.add(Tag.BOAT);
            if (materialName.contains("CHEST_BOAT") || materialName.contains("CHEST_RAFT"))
                materialTags.add(Tag.CHEST_BOAT);
            if (materialName.contains("LAVA"))
                materialTags.add(Tag.LAVA);
            if (materialName.contains("SIGN"))
                materialTags.add(Tag.SIGN);
            if (ServerVersion.isLegacy() ? material == Material.INK_SACK : materialName.contains("_DYE"))
                materialTags.add(Tag.DYE);
            if (ServerVersion.isLegacy() ? material == Material.MONSTER_EGG : materialName.contains("_SPAWN_EGG"))
                materialTags.add(Tag.SPAWN_EGG);
            if (materialName.contains("CARPET"))
                materialTags.add(Tag.CARPET);
            if (materialName.contains("HARNESS"))
                materialTags.add(Tag.HARNESS);
            if (materialName.contains("BED"))
                materialTags.add(Tag.BED);
            if (materialName.contains("_HOE"))
                materialTags.add(Tag.HOE);
            if (materialName.contains("_SHELF"))
                materialTags.add(Tag.SHELF);
            // The full copper blocks a copper golem can be built from (any oxidation/waxing state),
            // excluding cut/chiseled/grate/bulb/etc. copper variants that cannot form a golem.
            String copperBase = materialName.startsWith("WAXED_") ? materialName.substring(6) : materialName;
            if (copperBase.equals("COPPER_BLOCK") || copperBase.equals("EXPOSED_COPPER") ||
                    copperBase.equals("WEATHERED_COPPER") || copperBase.equals("OXIDIZED_COPPER"))
                materialTags.add(Tag.COPPER_GOLEM);
            if (materialName.contains("CUSHION"))
                materialTags.add(Tag.CUSHION);
            if (materialName.contains("DIRT"))
                materialTags.add(Tag.DIRT);
            if (material == Material.CAULDRON || (!materialName.startsWith("LEGACY_") && materialName.endsWith("_CAULDRON")))
                materialTags.add(Tag.CAULDRON);

            if (!materialTags.isEmpty())
                enumMap.put(material, materialTags);
        }

        return enumMap;
    }

    private static Map<String, String> setupPatchedMaterialNames() {
        Map<String, String> map = new HashMap<>();
        try {
            Material.valueOf("GRASS");
        } catch (IllegalArgumentException error) {
            map.put("GRASS", "GRASS_BLOCK");
        }
        return map.isEmpty() ? Collections.emptyMap() : map;
    }

    public enum Tag {

        WATER,
        LEGACY,
        RAIL,
        MINECART,
        CHEST,
        BOAT,
        CHEST_BOAT,
        LAVA,
        SIGN,
        DYE,
        SPAWN_EGG,
        CARPET,
        BED,
        HARNESS,
        HOE,
        SHELF,
        COPPER_GOLEM,
        CUSHION,
        DIRT,
        CAULDRON

    }

}