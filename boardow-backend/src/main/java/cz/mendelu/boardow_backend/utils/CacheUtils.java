package cz.mendelu.boardow_backend.utils;

import jakarta.annotation.Nonnull;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.Assert;

/**
 * Utility class for managing cache operations with transaction synchronization.
 * <p>
 * This class ensures that cache evictions and updates only occur after database transactions
 * are successfully committed, preventing cache inconsistencies with the database state.
 * </p>
 */
public final class CacheUtils {

    private CacheUtils() {}

    /**
     * Evicts a specific cache entry by key after the current transaction is committed.
     * <p>
     * This method is typically used when updating or deleting a single entity to ensure
     * the cached entry is invalidated only after the database change is persisted.
     * </p>
     * <p>
     * Usage example (in an update method):
     * <pre>
     *     InventoryRecord updated = repository.save(entity);
     *     CacheUtils.evictAfterCommit(cacheManager, "inventoryRecords", id);
     * </pre>
     * </p>
     *
     * @param cacheManager Spring's CacheManager instance (must not be null)
     * @param cacheName the name of the cache to evict from (e.g., "inventoryRecords")
     * @param key the cache key to evict (typically the entity ID)
     * @throws java.lang.IllegalArgumentException if cacheManager is null
     * @see #evictAllAfterCommit(CacheManager, String)
     */
     public static void evictAfterCommit(@Nonnull CacheManager cacheManager, String cacheName, Object key) {
        Assert.notNull(cacheManager, "cacheManager must not be null");
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    Cache cache = cacheManager.getCache(cacheName);
                    if (cache != null) {
                        cache.evict(key);
                    }
                }
            });
        } else {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.evict(key);
            }
        }
    }

    /**
     * Evicts all entries from a cache after the current transaction is committed.
     * <p>
     * This method is used when creating, updating, or deleting entities that affect a cached list.
     * It clears the entire cache for that entity type to ensure the list is recalculated from the database
     * on the next request, guaranteeing consistency with the current database state.
     * </p>
     * <p>
     * Typical usage pattern:
     * <pre>
     *     repository.save(newEntity);
     *     CacheUtils.evictAllAfterCommit(cacheManager, "boardgames");  // Clear list cache
     *     CacheUtils.putAfterCommit(cacheManager, "boardgames", id, dto); // Pre-populate with new item
     * </pre>
     * </p>
     *
     * @param cacheManager Spring's CacheManager instance (must not be null)
     * @param cacheName the name of the cache to clear (e.g., "boardgames", "inventoryRecords")
     * @throws java.lang.IllegalArgumentException if cacheManager is null
     * @see #evictAfterCommit(CacheManager, String, Object)
     * @see #putAfterCommit(CacheManager, String, Object, Object)
     */
     public static void evictAllAfterCommit(@Nonnull CacheManager cacheManager, String cacheName) {
        Assert.notNull(cacheManager, "cacheManager must not be null");
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    Cache cache = cacheManager.getCache(cacheName);
                    if (cache != null) {
                        cache.clear();
                    }
                }
            });
        } else {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
            }
        }
    }

    /**
     * Populates a cache entry after the current transaction is successfully committed.
     * <p>
     * This method optimizes performance by pre-caching newly created or updated entities after
     * they are persisted to the database. This prevents cache misses on subsequent read operations.
     * </p>
     * <p>
     * Why use this instead of Spring's native {@code @CachePut}?
     * <ul>
     *   <li>{@code @CachePut} caches immediately and could cache uncommitted data</li>
     *   <li>This method guarantees the cache entry only exists if the database transaction succeeds</li>
     *   <li>Maintains consistency between cache and database state</li>
     * </ul>
     * </p>
     * <p>
     * Typical usage in create/update methods:
     * <pre>
     *     InventoryRecord saved = repository.save(entity);
     *     InventoryRecordDTO dto = InventoryRecordDTO.fromEntity(saved);
     *     CacheUtils.evictAllAfterCommit(cacheManager, "inventoryRecords");  // Clear list
     *     CacheUtils.putAfterCommit(cacheManager, "inventoryRecords", saved.getId(), dto); // Cache new item
     * </pre>
     * </p>
     *
     * @param cacheManager Spring's CacheManager instance (must not be null)
     * @param cacheName the name of the cache to populate (e.g., "boardgames", "users")
     * @param key the cache key for this entry (typically the entity ID)
     * @param value the value to cache (typically a DTO representation of the entity)
     * @throws java.lang.IllegalArgumentException if cacheManager is null
     * @see #evictAllAfterCommit(CacheManager, String)
     * @see org.springframework.cache.annotation.CachePut
     */
     public static void putAfterCommit(@Nonnull CacheManager cacheManager, String cacheName, Object key, Object value) {
        Assert.notNull(cacheManager, "cacheManager must not be null");
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    Cache cache = cacheManager.getCache(cacheName);
                    if (cache != null) {
                        cache.put(key, value);
                    }
                }
            });
        } else {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.put(key, value);
            }
        }
    }
}

