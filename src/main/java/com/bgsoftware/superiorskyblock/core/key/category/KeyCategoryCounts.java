package com.bgsoftware.superiorskyblock.core.key.category;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.config.SettingsManager;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.core.collections.EnumerateMap;
import com.bgsoftware.superiorskyblock.core.threads.Synchronized;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BinaryOperator;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

public class KeyCategoryCounts<N> {

    private final Synchronized<EnumerateMap<KeyCategoryId, N>> counts =
            Synchronized.of(new EnumerateMap<>(KeyCategoryId.values()));
    private final Map<Key, N> keyCounts;
    private final Supplier<SettingsManager.CategoriesMapper> mapperSupplier;
    private final N zero;
    private final BinaryOperator<N> adder;
    private final ToIntFunction<N> signum;
    private final Predicate<Key> keyFilter;
    @Nullable
    private volatile SettingsManager.CategoriesMapper countedMapper = null;

    public KeyCategoryCounts(Map<Key, N> keyCounts, Supplier<SettingsManager.CategoriesMapper> mapperSupplier,
                             N zero, BinaryOperator<N> adder, ToIntFunction<N> signum, Predicate<Key> keyFilter) {
        this.keyCounts = keyCounts;
        this.mapperSupplier = mapperSupplier;
        this.zero = zero;
        this.adder = adder;
        this.signum = signum;
        this.keyFilter = keyFilter;
    }

    public void update(Key key, Supplier<N> keyCountsUpdate) {
        this.counts.write(counts -> {
            N delta = keyCountsUpdate.get();
            if (this.signum.applyAsInt(delta) == 0)
                return;

            SettingsManager.CategoriesMapper mapper = this.mapperSupplier.get();
            if (mapper == this.countedMapper)
                addToCategories(counts, mapper, key, delta);
        });
    }

    public void invalidate() {
        this.countedMapper = null;
    }

    public void reset(Runnable keyCountsUpdate) {
        this.counts.write(counts -> {
            keyCountsUpdate.run();
            counts.clear();
            this.countedMapper = null;
        });
    }

    public N get(KeyCategory category) {
        KeyCategoryId id = KeyCategoryId.of(category);
        if (id == null)
            return this.zero;

        N result = this.counts.readAndGet(counts ->
                this.mapperSupplier.get() == this.countedMapper ? counts.getOrDefault(id, this.zero) : null);
        if (result != null)
            return result;

        return this.counts.writeAndGet(counts -> {
            ensureCounts(counts);
            return counts.getOrDefault(id, this.zero);
        });
    }

    public Map<KeyCategory, N> toCategoriesMap() {
        return this.counts.writeAndGet(counts -> {
            ensureCounts(counts);

            if (counts.isEmpty())
                return Collections.emptyMap();

            Map<KeyCategory, N> result = new LinkedHashMap<>();
            for (KeyCategory category : this.mapperSupplier.get().getCategories()) {
                KeyCategoryId id = KeyCategoryId.of(category);
                if (id == null)
                    continue;
                N count = counts.getOrDefault(id, this.zero);
                if (this.signum.applyAsInt(count) > 0)
                    result.put(category, count);
            }

            return Collections.unmodifiableMap(result);
        });
    }

    private void addToCategories(EnumerateMap<KeyCategoryId, N> counts, SettingsManager.CategoriesMapper mapper,
                                 Key key, N delta) {
        if (!this.keyFilter.test(key))
            return;

        for (KeyCategory category : mapper.getCategories(key)) {
            KeyCategoryId id = KeyCategoryId.of(category);
            if (id == null)
                continue;

            N value = this.adder.apply(counts.getOrDefault(id, this.zero), delta);
            if (this.signum.applyAsInt(value) <= 0) {
                counts.remove(id);
            } else {
                counts.put(id, value);
            }
        }
    }

    private void ensureCounts(EnumerateMap<KeyCategoryId, N> counts) {
        SettingsManager.CategoriesMapper mapper = this.mapperSupplier.get();
        if (mapper == this.countedMapper)
            return;

        counts.clear();
        this.countedMapper = mapper;
        this.keyCounts.forEach((key, count) -> addToCategories(counts, mapper, key, count));
    }

}
