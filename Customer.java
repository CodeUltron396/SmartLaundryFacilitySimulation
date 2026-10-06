import java.util.concurrent.ThreadLocalRandom;

/**
 * Customer thread representing an individual patron visiting the Smart Laundry Facility.
 * Follows a strict workflow: Arrive -> Wash -> Dry -> Pay -> Exit.
 * Handles concurrency, bounded resource acquisition, retry loops on 5% failure,
 * and Congested Scenario backup logic.
 */
public class Customer implements Runnable {
    public enum State {
        ARRIVED,
        WAITING_WASHER,
        WASHING,
        WAITING_DRYER,
        DRYING,
        WAITING_PAYMENT,
        PAYING,
        COMPLETED,
        RETRYING
    }

    private final int id;
    private final SlotPool<Integer> washerPool;
    private final SlotPool<Integer> dryerPool;
    private final SlotPool<Integer> kioskPool;
    private final LaundryStats stats;
    private final LaundrySimulation simulation;

    private volatile State currentState = State.ARRIVED;
    private volatile int currentMachineId = -1;
    private volatile long cycleStartTime = 0;
    private volatile long cycleDuration = 0;
    private long arrivalTime = 0;

    public Customer(int id,
                    SlotPool<Integer> washerPool,
                    SlotPool<Integer> dryerPool,
                    SlotPool<Integer> kioskPool,
                    LaundryStats stats,
                    LaundrySimulation simulation) {
        this.id = id;
        this.washerPool = washerPool;
        this.dryerPool = dryerPool;
        this.kioskPool = kioskPool;
        this.stats = stats;
        this.simulation = simulation;
    }

    public int getId() {
        return id;
    }

    public State getCurrentState() {
        return currentState;
    }

    public int getCurrentMachineId() {
        return currentMachineId;
    }

    public long getCycleStartTime() {
        return cycleStartTime;
    }

    public long getCycleDuration() {
        return cycleDuration;
    }

    @Override
    public void run() {
        this.arrivalTime = System.currentTimeMillis();
        this.currentState = State.ARRIVED;
        stats.recordArrival();
        Logger.info("Customer #" + id, "Entered the smart laundry facility with laundry basket.");

        try {
            // Stage 1: Washing Stage
            doWashing();

            // Stage 2: Drying Stage
            doDrying();

            // Stage 3: Payment Stage
            doPayment();

            // Stage 4: Completion & Statistics
            long totalElapsed = System.currentTimeMillis() - arrivalTime;
            this.currentState = State.COMPLETED;
            this.currentMachineId = -1;
            stats.recordCompletion(totalElapsed);
            Logger.info("Customer #" + id, String.format("Laundry completed successfully! Total time in shop: %.2f seconds.", totalElapsed / 1000.0));
            if (simulation != null) {
                simulation.notifyCustomerStateChanged(this);
            }
        } catch (InterruptedException e) {
            Logger.warn("Customer #" + id, "Interrupted during laundry cycle. Restoring interrupt flag and exiting.");
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Executes the Washing Stage with 5% mid-cycle failure probability and retry.
     */
    private void doWashing() throws InterruptedException {
        boolean washSuccess = false;
        while (!washSuccess) {
            this.currentState = State.WAITING_WASHER;
            this.currentMachineId = -1;
            stats.customerWaitingWasher();
            Logger.info("Customer #" + id, "Waiting in queue for an available washing machine...");
            if (simulation != null) simulation.notifyCustomerStateChanged(this);

            int washerId = washerPool.acquire();
            stats.customerAcquiredWasher();
            this.currentMachineId = washerId;
            this.currentState = State.WASHING;

            try {
                // Wash time: 4 to 6 seconds
                long rawDuration = ThreadLocalRandom.current().nextLong(Config.WASH_MIN_MS, Config.WASH_MAX_MS + 1);
                this.cycleDuration = Config.scaleTime(rawDuration);
                this.cycleStartTime = System.currentTimeMillis();

                Logger.info("Customer #" + id, String.format("Acquired Washer #%d. Starting wash cycle (duration: %.1fs).",
                        washerId, this.cycleDuration / 1000.0));
                if (simulation != null) simulation.notifyMachineBusy("WASHER", washerId, id, this.cycleDuration);

                // 5% chance washer fails mid-cycle
                boolean willFail = ThreadLocalRandom.current().nextDouble() < Config.WASHER_FAILURE_RATE;
                if (willFail) {
                    long failTime = Math.max(10, cycleDuration / 2);
                    Thread.sleep(failTime);

                    stats.recordWasherFailure();
                    Logger.error("Customer #" + id, String.format("Washer #%d experienced mid-cycle mechanical failure! Door locked.", washerId));
                    if (simulation != null) simulation.notifyMachineFailed("WASHER", washerId, id);

                    this.currentState = State.RETRYING;
                    this.currentMachineId = -1;
                    if (simulation != null) simulation.notifyCustomerStateChanged(this);

                    // Must wait retry delay before retrying
                    Thread.sleep(Config.scaleTime(Config.RETRY_DELAY_MS));
                    Logger.warn("Customer #" + id, "Retrying to find a functional washing machine...");
                } else {
                    Thread.sleep(cycleDuration);
                    washSuccess = true;
                    Logger.info("Customer #" + id, String.format("Wash cycle completed on Washer #%d. Clothes are clean.", washerId));
                }
            } finally {
                // Ensure washer permit and slot are ALWAYS safely released
                washerPool.release(washerId);
                stats.washerReleased();
                if (simulation != null) simulation.notifyMachineIdle("WASHER", washerId);
            }
        }
    }

    /**
     * Executes the Drying Stage (no failure required per specification).
     */
    private void doDrying() throws InterruptedException {
        this.currentState = State.WAITING_DRYER;
        this.currentMachineId = -1;
        stats.customerWaitingDryer();
        Logger.info("Customer #" + id, "Transferred wet clothes. Waiting for an available dryer...");
        if (simulation != null) simulation.notifyCustomerStateChanged(this);

        int dryerId = dryerPool.acquire();
        stats.customerAcquiredDryer();
        this.currentMachineId = dryerId;
        this.currentState = State.DRYING;

        try {
            // Drying time: 3 to 5 seconds
            long rawDuration = ThreadLocalRandom.current().nextLong(Config.DRY_MIN_MS, Config.DRY_MAX_MS + 1);
            this.cycleDuration = Config.scaleTime(rawDuration);
            this.cycleStartTime = System.currentTimeMillis();

            Logger.info("Customer #" + id, String.format("Acquired Dryer #%d. Starting drying cycle (duration: %.1fs).",
                    dryerId, this.cycleDuration / 1000.0));
            if (simulation != null) simulation.notifyMachineBusy("DRYER", dryerId, id, this.cycleDuration);

            Thread.sleep(cycleDuration);
            Logger.info("Customer #" + id, String.format("Drying completed on Dryer #%d. Clothes are warm and dry.", dryerId));
        } finally {
            dryerPool.release(dryerId);
            stats.dryerReleased();
            if (simulation != null) simulation.notifyMachineIdle("DRYER", dryerId);
        }
    }

    /**
     * Executes Payment Stage at one of 2 payment kiosks with 5% failure or congested scenario handling.
     */
    private void doPayment() throws InterruptedException {
        boolean paymentSuccess = false;
        while (!paymentSuccess) {
            this.currentState = State.WAITING_PAYMENT;
            this.currentMachineId = -1;
            stats.customerWaitingKiosk();
            Logger.info("Customer #" + id, "Proceeded to payment area. Waiting for a payment kiosk...");
            if (simulation != null) simulation.notifyCustomerStateChanged(this);

            if (simulation != null && simulation.isCongestedScenarioActive()) {
                simulation.checkCongestionCondition(stats.getWaitingKiosks());
            }

            int kioskId = kioskPool.acquire();
            stats.customerAcquiredKiosk();
            this.currentMachineId = kioskId;
            this.currentState = State.PAYING;

            try {
                // Payment time: 1 to 2 seconds
                long rawDuration = ThreadLocalRandom.current().nextLong(Config.PAYMENT_MIN_MS, Config.PAYMENT_MAX_MS + 1);
                this.cycleDuration = Config.scaleTime(rawDuration);
                this.cycleStartTime = System.currentTimeMillis();

                Logger.info("Customer #" + id, String.format("Using Payment Kiosk #%d. Processing contactless/card...", kioskId));
                if (simulation != null) simulation.notifyMachineBusy("KIOSK", kioskId, id, this.cycleDuration);

                boolean congestedFailure = simulation != null
                        && simulation.isCongestedScenarioActive()
                        && !simulation.isOwnerArrived();

                boolean standardFailure = ThreadLocalRandom.current().nextDouble() < Config.PAYMENT_FAILURE_RATE;

                if (congestedFailure || standardFailure) {
                    Thread.sleep(Math.max(10, cycleDuration / 2));
                    stats.recordPaymentFailure();

                    if (congestedFailure) {
                        Logger.error("Customer #" + id, String.format("Kiosk #%d SYSTEM OUT OF ORDER! Payment rejected (Congested day).", kioskId));
                    } else {
                        Logger.error("Customer #" + id, String.format("Kiosk #%d network timeout / card read failure! Retrying in 2s.", kioskId));
                    }
                    if (simulation != null) simulation.notifyMachineFailed("KIOSK", kioskId, id);

                    this.currentState = State.RETRYING;
                    this.currentMachineId = -1;
                    if (simulation != null) simulation.notifyCustomerStateChanged(this);

                    Thread.sleep(Config.scaleTime(Config.RETRY_DELAY_MS));
                } else {
                    Thread.sleep(cycleDuration);
                    paymentSuccess = true;
                    Logger.info("Customer #" + id, String.format("Payment approved at Kiosk #%d! Receipt printed.", kioskId));
                }
            } finally {
                kioskPool.release(kioskId);
                stats.kioskReleased();
                if (simulation != null) simulation.notifyMachineIdle("KIOSK", kioskId);
            }
        }
    }
}