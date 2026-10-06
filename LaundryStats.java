import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe statistics manager for the Smart Laundry Facility Simulation.
 * Utilizes atomic variables and compare-and-swap (CAS) loops to safely aggregate
 * real-time concurrent metrics across 50 simultaneous customer threads.
 */
public class LaundryStats {
    private final AtomicInteger totalArrived = new AtomicInteger(0);
    private final AtomicInteger totalServed = new AtomicInteger(0);
    private final AtomicLong totalCompletionTimeMs = new AtomicLong(0);

    private final AtomicInteger currentWashers = new AtomicInteger(0);
    private final AtomicInteger maxConcurrentWashers = new AtomicInteger(0);

    private final AtomicInteger currentDryers = new AtomicInteger(0);
    private final AtomicInteger maxConcurrentDryers = new AtomicInteger(0);

    private final AtomicInteger currentKiosks = new AtomicInteger(0);
    private final AtomicInteger maxConcurrentKiosks = new AtomicInteger(0);

    private final AtomicInteger waitingWashers = new AtomicInteger(0);
    private final AtomicInteger waitingDryers = new AtomicInteger(0);
    private final AtomicInteger waitingKiosks = new AtomicInteger(0);

    private final AtomicInteger washerFailures = new AtomicInteger(0);
    private final AtomicInteger paymentFailures = new AtomicInteger(0);

    private final AtomicBoolean congestedMode = new AtomicBoolean(false);
    private final AtomicBoolean ownerArrived = new AtomicBoolean(false);
    private volatile long simulationElapsedMs = 0;

    public void reset() {
        totalArrived.set(0);
        totalServed.set(0);
        totalCompletionTimeMs.set(0);
        currentWashers.set(0);
        maxConcurrentWashers.set(0);
        currentDryers.set(0);
        maxConcurrentDryers.set(0);
        currentKiosks.set(0);
        maxConcurrentKiosks.set(0);
        waitingWashers.set(0);
        waitingDryers.set(0);
        waitingKiosks.set(0);
        washerFailures.set(0);
        paymentFailures.set(0);
        ownerArrived.set(false);
        simulationElapsedMs = 0;
    }

    public void recordArrival() { totalArrived.incrementAndGet(); }
    public void recordCompletion(long durationMs) {
        totalServed.incrementAndGet();
        totalCompletionTimeMs.addAndGet(durationMs);
    }

    public void customerWaitingWasher() { waitingWashers.incrementAndGet(); }
    public void customerAcquiredWasher() {
        waitingWashers.decrementAndGet();
        int inUse = currentWashers.incrementAndGet();
        updateRunningMax(maxConcurrentWashers, inUse);
    }
    public void washerReleased() { currentWashers.decrementAndGet(); }

    public void customerWaitingDryer() { waitingDryers.incrementAndGet(); }
    public void customerAcquiredDryer() {
        waitingDryers.decrementAndGet();
        int inUse = currentDryers.incrementAndGet();
        updateRunningMax(maxConcurrentDryers, inUse);
    }
    public void dryerReleased() { currentDryers.decrementAndGet(); }

    public void customerWaitingKiosk() { waitingKiosks.incrementAndGet(); }
    public void customerAcquiredKiosk() {
        waitingKiosks.decrementAndGet();
        int inUse = currentKiosks.incrementAndGet();
        updateRunningMax(maxConcurrentKiosks, inUse);
    }
    public void kioskReleased() { currentKiosks.decrementAndGet(); }

    public void recordWasherFailure() { washerFailures.incrementAndGet(); }
    public void recordPaymentFailure() { paymentFailures.incrementAndGet(); }
    public void setCongestedMode(boolean active) { congestedMode.set(active); }
    public void recordOwnerArrival() { ownerArrived.set(true); }
    public void setSimulationElapsedTime(long ms) { this.simulationElapsedMs = ms; }

    private void updateRunningMax(AtomicInteger maxHolder, int currentVal) {
        int prev;
        do {
            prev = maxHolder.get();
            if (currentVal <= prev) return;
        } while (!maxHolder.compareAndSet(prev, currentVal));
    }

    public int getTotalArrived() { return totalArrived.get(); }
    public int getTotalServed() { return totalServed.get(); }
    public int getCurrentWashers() { return Math.max(0, currentWashers.get()); }
    public int getMaxConcurrentWashers() { return maxConcurrentWashers.get(); }
    public int getCurrentDryers() { return Math.max(0, currentDryers.get()); }
    public int getMaxConcurrentDryers() { return maxConcurrentDryers.get(); }
    public int getCurrentKiosks() { return Math.max(0, currentKiosks.get()); }
    public int getMaxConcurrentKiosks() { return maxConcurrentKiosks.get(); }
    public int getWaitingWashers() { return Math.max(0, waitingWashers.get()); }
    public int getWaitingDryers() { return Math.max(0, waitingDryers.get()); }
    public int getWaitingKiosks() { return Math.max(0, waitingKiosks.get()); }
    public int getWasherFailures() { return washerFailures.get(); }
    public int getPaymentFailures() { return paymentFailures.get(); }
    public boolean isCongestedMode() { return congestedMode.get(); }
    public boolean isOwnerArrived() { return ownerArrived.get(); }
    public long getSimulationElapsedMs() { return simulationElapsedMs; }

    public double getAverageTimeSeconds() {
        int served = totalServed.get();
        if (served == 0) return 0.0;
        return (totalCompletionTimeMs.get() / (double) served) / 1000.0;
    }

    public void printReport() {
        double avgSec = getAverageTimeSeconds();
        System.out.println();
        System.out.println("==========================================================================");
        System.out.println("              SMART LAUNDRY FACILITY - FINAL SIMULATION REPORT            ");
        System.out.println("==========================================================================");
        System.out.printf(" Total Customers Arrived        : %d / %d%n", totalArrived.get(), Config.TOTAL_CUSTOMERS);
        System.out.printf(" Total Customers Served         : %d%n", totalServed.get());
        System.out.printf(" Average Total Time per Customer: %.2f seconds%n", avgSec);
        System.out.printf(" Max Concurrent Washers In Use  : %d / %d%n", maxConcurrentWashers.get(), Config.NUM_WASHING_MACHINES);
        System.out.printf(" Max Concurrent Dryers In Use   : %d / %d%n", maxConcurrentDryers.get(), Config.NUM_DRYERS);
        System.out.printf(" Max Concurrent Kiosks In Use   : %d / %d%n", maxConcurrentKiosks.get(), Config.NUM_PAYMENT_KIOSKS);
        System.out.printf(" Washing Machine Failures (5%%)  : %d%n", washerFailures.get());
        System.out.printf(" Payment Kiosk Failures         : %d%n", paymentFailures.get());
        if (congestedMode.get()) {
            System.out.printf(" Congested Mode Triggered       : YES (Owner Called: %s)%n", ownerArrived.get() ? "YES" : "NO");
        }
        System.out.printf(" Total Wall-Clock Simulation    : %.2f seconds%n", simulationElapsedMs / 1000.0);
        System.out.println("==========================================================================");
        System.out.println();
    }
}