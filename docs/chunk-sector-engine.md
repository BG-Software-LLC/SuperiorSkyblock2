# Chunk sector engine — Paper 26.3

Status: design baseline; no runtime changes yet.

## Ownership
A portable chunk has a UUID independent of world coordinates. An island has one authoritative sector at a time. MariaDB stores ownership, revision and monotonically increasing fencing epoch. Redis is optional messaging, not the authority. All durable writes must validate epoch and expected revision. On lease loss, stop accepting mutations; do not activate a second writer before fencing the first.

## Lifecycle
UNLOADED -> QUEUED -> LOADING -> ACTIVE -> IDLE -> SAVING -> UNLOADING -> UNLOADED. FAILED is recoverable. Serialize transitions per island/chunk. Coalesce concurrent requests; reject stale callbacks using operation IDs. A returning player cancels IDLE eviction; during saving/unloading queue a new acquisition. Use bounded queues and backpressure. Acquire plugin tickets on the server thread after async loading; reference count them and release exactly once. Never force-load from an unload callback. Paper owns native eviction; ticket release is not proof of unload.

## Persistence and migration
Freeze gameplay mutations before export. Capture immutable data on the correct server thread; compress and write off-thread. Preserve block states, biomes, block entities, inventories, entities and scheduled ticks; validate coordinate remapping, lighting and heightmaps. Persist checksummed immutable blobs before committing the manifest with revision/epoch CAS. Do not delete the previous committed snapshot until recovery is verified. Migration drains players and operations, commits the manifest, fences old ownership, then activates destination. Use idempotent operation IDs for placement and purchases. Never use unload(save=false) as a reset primitive.

## Regression cases
- SuperiorSkyblock2 #3060: no reload during unload.
- SuperiorSkyblock2 #2947: scheduled block/fluid ticks survive round trips.
- SuperiorSkyblock2 #2922: unloaded chunks retain correct block limits.
- Paper #14188 and #13875: entity duplication on unload without save.
- Paper #8448: entity removal timing during unload.
- Paper #11103: lifecycle does not rely solely on Bukkit events.
- C2ME #394: avoid repeated load/unload at boundaries.
- Concurrent acquire/release, stale callbacks, failed save, disconnect, shutdown, lease expiry, crash between blob and manifest, duplicate purchase, cross-sector transfer.

## Integration sequence
1. Audit existing chunk provider and NMS:v26_3; compile unchanged baseline.
2. Implement bounded lifecycle coordinator and Paper ticket adapter with tests.
3. Implement lossless storage and round-trip tests.
4. Add sector ownership, fencing and migration.
5. Add roller, library and placement editor.

Initial tuning hypotheses: 8 concurrent loads, 2 generations, 30s idle grace; benchmark before production. Preserve existing public API and GPL notices.
