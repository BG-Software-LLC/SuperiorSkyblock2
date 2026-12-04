package com.bgsoftware.superiorskyblock.island.algorithm;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.algorithms.IslandBlocksTrackerAlgorithm;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.key.KeyMap;
import com.bgsoftware.superiorskyblock.core.ServerVersion;
import com.bgsoftware.superiorskyblock.core.key.BaseKey;
import com.bgsoftware.superiorskyblock.core.key.KeyIndicator;
import com.bgsoftware.superiorskyblock.core.key.category.KeyCategoryCounts;
import com.bgsoftware.superiorskyblock.core.key.map.KeyMaps;
import com.bgsoftware.superiorskyblock.core.key.MaterialKeySource;
import com.bgsoftware.superiorskyblock.core.key.types.MaterialKey;
import com.bgsoftware.superiorskyblock.core.key.types.SpawnerKey;
import com.bgsoftware.superiorskyblock.core.logging.Debug;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.values.BlockValue;
import com.bgsoftware.superiorskyblock.island.upgrade.IslandUpgradeConstants;
import com.google.common.base.Preconditions;

import java.math.BigInteger;
import java.util.Collections;
import java.util.Map;

public class DefaultIslandBlocksTrackerAlgorithm implements IslandBlocksTrackerAlgorithm {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    private final KeyMap<BigInteger> blockCounts = KeyMaps.createConcurrentHashMap(KeyIndicator.MATERIAL);
    private final KeyMap<BigInteger> individualCounts = KeyMaps.createConcurrentHashMap(KeyIndicator.MATERIAL);
    private final KeyCategoryCounts<BigInteger> categoryCounts = new KeyCategoryCounts<>(this.individualCounts,
            () -> plugin.getSettings().getBlockCategoriesMapping(), BigInteger.ZERO, BigInteger::add, BigInteger::signum,
            key -> true);

    private final Island island;
    private boolean loadingDataMode = false;

    public DefaultIslandBlocksTrackerAlgorithm(Island island) {
        this.island = island;
    }

    @Override
    public boolean trackBlock(Key key, BigInteger amount) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(amount, "amount parameter cannot be null.");

        if (amount.compareTo(BigInteger.ZERO) == 0)
            return false;

        Key individualKey = getIndividualKey(key);

        if (!ServerVersion.isLegacy() && key instanceof MaterialKey &&
                ((MaterialKey) key).getMaterialKeySource() == MaterialKeySource.ITEM)
            key = ((MaterialKey) key).toGlobalKey();

        BlockValue blockValue = plugin.getBlockValues().getBlockValue(key);
        boolean increaseAmount = blockValue != BlockValue.ZERO;

        boolean hasBlockLimit = island.getBlockLimit(key) != IslandUpgradeConstants.NO_LIMIT_VALUE;
        boolean valuesMenu = plugin.getBlockValues().isValuesMenu(key);
        boolean blockCategoryLimits = !island.getBlockCategoryLimits().isEmpty();

        if (increaseAmount || hasBlockLimit || valuesMenu || (blockCategoryLimits && hasBlockCategoryLimit(key))) {
            Log.debug(Debug.BLOCK_PLACE, island.getOwner().getName(), key, amount);

            addIndividualCounts(individualKey, amount, blockCategoryLimits);
            addCounts(key, amount);

            return true;
        }

        return false;
    }

    @Override
    public boolean untrackBlock(Key key, BigInteger amount) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        Preconditions.checkNotNull(amount, "amount parameter cannot be null.");

        if (amount.compareTo(BigInteger.ZERO) == 0)
            return false;

        Key individualKey = getIndividualKey(key);

        if (!ServerVersion.isLegacy() && key instanceof MaterialKey &&
                ((MaterialKey) key).getMaterialKeySource() == MaterialKeySource.ITEM)
            key = ((MaterialKey) key).toGlobalKey();

        BlockValue blockValue = plugin.getBlockValues().getBlockValue(key);

        boolean decreaseAmount = blockValue != BlockValue.ZERO;

        boolean hasBlockLimit = island.getBlockLimit(key) != IslandUpgradeConstants.NO_LIMIT_VALUE;
        boolean valuesMenu = plugin.getBlockValues().isValuesMenu(key);
        boolean blockCategoryLimits = !island.getBlockCategoryLimits().isEmpty();

        if (decreaseAmount || hasBlockLimit || valuesMenu || (blockCategoryLimits && hasBlockCategoryLimit(key))) {
            Log.debug(Debug.BLOCK_BREAK, island.getOwner().getName(), key, amount);

            removeIndividualCounts(individualKey, amount, blockCategoryLimits);

            Key valueKey = plugin.getBlockValues().getBlockKey(key);
            removeCounts(valueKey, amount);

            if (loadingDataMode)
                return true;

            Key limitKey = island.getBlockLimitKey(valueKey);
            Key globalKey = ((BaseKey<?>) valueKey).toGlobalKey();
            boolean limitCount = false;

            if (!limitKey.equals(valueKey)) {
                removeCounts(limitKey, amount);
                limitCount = true;
            }

            if (!globalKey.equals(valueKey) && (!limitCount || !globalKey.equals(limitKey))) {
                blockValue = plugin.getBlockValues().getBlockValue(globalKey);
                if (blockValue != BlockValue.ZERO)
                    removeCounts(globalKey, amount);
            }

            return true;
        }

        return false;
    }

    @Override
    public BigInteger getBlockCount(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        return blockCounts.getOrDefault(key, BigInteger.ZERO);
    }

    @Override
    public BigInteger getExactBlockCount(Key key) {
        Preconditions.checkNotNull(key, "key parameter cannot be null.");
        return blockCounts.getRaw(key, BigInteger.ZERO);
    }

    @Override
    public Map<Key, BigInteger> getBlockCounts() {
        return Collections.unmodifiableMap(this.blockCounts);
    }

    @Override
    public Map<Key, BigInteger> getIndividualBlockCounts() {
        return Collections.unmodifiableMap(this.individualCounts);
    }

    @Override
    public BigInteger getBlockCategoryCount(KeyCategory blockCategory) {
        Preconditions.checkNotNull(blockCategory, "blockCategory parameter cannot be null.");
        return this.categoryCounts.get(blockCategory);
    }

    @Override
    public Map<KeyCategory, BigInteger> getBlockCategoryCounts() {
        return this.categoryCounts.toCategoriesMap();
    }

    @Override
    public void clearBlockCounts() {
        this.blockCounts.clear();
        this.categoryCounts.reset(this.individualCounts::clear);
    }

    @Override
    public void setLoadingDataMode(boolean loadingDataMode) {
        this.loadingDataMode = loadingDataMode;
    }

    private void addCounts(Key key, BigInteger amount) {
        Key valueKey = plugin.getBlockValues().getBlockKey(key);

        Log.debug(Debug.BLOCK_COUNT_INCREASE, island.getOwner().getName(), key, amount);

        BigInteger currentAmount = blockCounts.getRaw(valueKey, BigInteger.ZERO);
        blockCounts.put(valueKey, currentAmount.add(amount));

        if (loadingDataMode)
            return;

        Key limitKey = island.getBlockLimitKey(valueKey);
        Key globalKey = ((BaseKey<?>) valueKey).toGlobalKey();
        boolean limitCount = false;

        if (!limitKey.equals(valueKey)) {
            Log.debugResult(Debug.BLOCK_COUNT_INCREASE, "Limit Key", limitKey);
            currentAmount = blockCounts.getRaw(limitKey, BigInteger.ZERO);
            blockCounts.put(limitKey, currentAmount.add(amount));
            limitCount = true;
        }

        if (!globalKey.equals(valueKey) && (!limitCount || !globalKey.equals(limitKey))) {
            BlockValue blockValue = plugin.getBlockValues().getBlockValue(globalKey);
            if (blockValue != BlockValue.ZERO) {
                Log.debugResult(Debug.BLOCK_COUNT_INCREASE, "Global Key", globalKey);
                currentAmount = blockCounts.getRaw(globalKey, BigInteger.ZERO);
                blockCounts.put(globalKey, currentAmount.add(amount));
            }
        }
    }

    private void removeCounts(Key key, BigInteger amount) {
        Log.debug(Debug.BLOCK_COUNT_DECREASE, island.getOwner().getName(), key, amount);
        BigInteger currentAmount = blockCounts.getRaw(key, BigInteger.ZERO);
        if (currentAmount.compareTo(amount) <= 0)
            blockCounts.remove(key);
        else
            blockCounts.put(key, currentAmount.subtract(amount));
    }

    private boolean hasBlockCategoryLimit(Key key) {
        for (KeyCategory category : plugin.getSettings().getBlockCategoriesMapping().getCategories(key)) {
            if (island.getBlockCategoryLimit(category) != IslandUpgradeConstants.NO_LIMIT_VALUE)
                return true;
        }

        return false;
    }

    // Individual counts keep the data of every key: a global key is counted as data 0 (STONE -> STONE:0).
    private static Key getIndividualKey(Key key) {
        if (!(key instanceof MaterialKey) || key instanceof SpawnerKey)
            return key;

        MaterialKey materialKey = (MaterialKey) key;
        return materialKey.toGlobalKey() == materialKey ?
                MaterialKey.of(materialKey.getMaterial(), (short) 0, MaterialKeySource.BLOCK) : materialKey;
    }

    private void addIndividualCounts(Key key, BigInteger amount, boolean blockCategoryLimits) {
        if (!blockCategoryLimits) {
            increaseIndividualCount(key, amount);
            this.categoryCounts.invalidate();
            return;
        }

        this.categoryCounts.update(key, () -> increaseIndividualCount(key, amount));
    }

    private void removeIndividualCounts(Key key, BigInteger amount, boolean blockCategoryLimits) {
        if (!blockCategoryLimits) {
            decreaseIndividualCount(key, amount);
            this.categoryCounts.invalidate();
            return;
        }

        this.categoryCounts.update(key, () -> decreaseIndividualCount(key, amount));
    }

    private BigInteger increaseIndividualCount(Key key, BigInteger amount) {
        this.individualCounts.put(key, this.individualCounts.getRaw(key, BigInteger.ZERO).add(amount));
        return amount;
    }

    private BigInteger decreaseIndividualCount(Key key, BigInteger amount) {
        BigInteger current = this.individualCounts.getRaw(key, BigInteger.ZERO);
        if (current.signum() <= 0)
            return BigInteger.ZERO;

        BigInteger removed = current.min(amount);

        if (current.compareTo(amount) <= 0)
            this.individualCounts.remove(key);
        else
            this.individualCounts.put(key, current.subtract(amount));

        return removed.negate();
    }

}
