import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Semaphore;

/**
 * Thread-safe generic slot pool combining a fair Semaphore for access coordination
 * with a ConcurrentLinkedQueue to assign and reclaim specific physical resource instances.
 * Guarantees mutual exclusion and prevents resource starvation or race conditions.
 *
 * @param <T> Machine identifier type (e.g., Integer 1..6)
 */
public class SlotPool<T> {
    private final String resourceName;
    private final int capacity;
    private final Semaphore semaphore;
    private final ConcurrentLinkedQueue<T> pool;

    public SlotPool(String resourceName, int capacity) {
        this.resourceName = resourceName;
        this.capacity = capacity;
        // Fair semaphore preserves FIFO customer order
        this.semaphore = new Semaphore(capacity, true);
        this.pool = new ConcurrentLinkedQueue<>();

        // Populate pool with 1-based index slots if Integer
        for (int i = 1; i <= capacity; i++) {
            @SuppressWarnings("unchecked")
            T item = (T) Integer.valueOf(i);
            pool.offer(item);
        }
    }

    public String getResourceName() { return resourceName; }
    public int getCapacity() { return capacity; }

    public T acquire() throws InterruptedException {
        semaphore.acquire();
        T item = pool.poll();
        if (item == null) {
            semaphore.release();
            throw new IllegalStateException("Internal error: acquired permit but pool was empty for " + resourceName);
        }
        return item;
    }

    public void release(T item) {
        if (item != null) {
            pool.offer(item);
            semaphore.release();
        }
    }

    public int getAvailableCount() { return semaphore.availablePermits(); }
    public int getWaitingThreads() { return semaphore.getQueueLength(); }
}