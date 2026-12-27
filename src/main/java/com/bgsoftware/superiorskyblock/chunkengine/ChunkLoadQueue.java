package com.bgsoftware.superiorskyblock.chunkengine;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Bounded, single-flight asynchronous load coordinator.
 * Does not own Bukkit tickets or guarantee native chunk residency.
 * Loader must arrange execution on the appropriate server thread.
 */
public final class ChunkLoadQueue<K, V> {
    private final int concurrency;
    private final int capacity;
    private final Map<K, Job<K, V>> jobs = new HashMap<>();
    private final Queue<Job<K, V>> pending = new ArrayDeque<>();
    private int running;
    private boolean draining;
    private boolean closed;

    public ChunkLoadQueue(int concurrency, int capacity) {
        if (concurrency < 1 || capacity < concurrency)
            throw new IllegalArgumentException("Invalid queue limits");
        this.concurrency = concurrency;
        this.capacity = capacity;
    }

    public CompletableFuture<V> acquire(K key, Supplier<CompletableFuture<V>> loader) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(loader);
        Job<K, V> job;
        synchronized (this) {
            if (closed) return failed(new IllegalStateException("Queue closed"));
            job = jobs.get(key);
            if (job != null) return job.result.thenApply(value -> value);
            if (jobs.size() >= capacity)
                return failed(new IllegalStateException("Chunk queue full"));
            job = new Job<>(key, loader);
            jobs.put(key, job);
            pending.add(job);
        }
        drain();
        return job.result.thenApply(value -> value);
    }

    private void drain() {
        synchronized (this) {
            if (draining) return;
            draining = true;
        }
        while (true) {
            Job<K, V> job;
            synchronized (this) {
                if (closed || running >= concurrency || pending.isEmpty()) {
                    draining = false;
                    return;
                }
                job = pending.remove();
                running++;
            }
            try {
                Objects.requireNonNull(job.loader.get()).whenComplete(
                    (value, error) -> finish(job, value, error));
            } catch (RuntimeException error) {
                finish(job, null, error);
            }
        }
    }

    private void finish(Job<K, V> job, V value, Throwable error) {
        synchronized (this) {
            jobs.remove(job.key, job);
            running--;
        }
        if (error == null) job.result.complete(value);
        else job.result.completeExceptionally(error);
        drain();
    }

    /** Reject new work and cancel queued work; running loads are allowed to finish. */
    public void close() {
        Queue<Job<K, V>> rejected = new ArrayDeque<>();
        synchronized (this) {
            closed = true;
            while (!pending.isEmpty()) {
                Job<K, V> job = pending.remove();
                jobs.remove(job.key, job);
                rejected.add(job);
            }
        }
        for (Job<K, V> job : rejected)
            job.result.completeExceptionally(new IllegalStateException("Queue closed"));
    }

    private static <T> CompletableFuture<T> failed(Throwable error) {
        CompletableFuture<T> result = new CompletableFuture<>();
        result.completeExceptionally(error);
        return result;
    }

    private static final class Job<K, V> {
        final K key;
        final Supplier<CompletableFuture<V>> loader;
        final CompletableFuture<V> result = new CompletableFuture<>();
        Job(K key, Supplier<CompletableFuture<V>> loader) {
            this.key = key;
            this.loader = loader;
        }
    }
}
