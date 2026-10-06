/**
 * Configuration and operational constants for the Smart Laundry Facility Simulation.
 * Encapsulates timing ranges, capacity limits, failure probabilities, and bonus congested rules.
 */
public final class Config {
    private Config() {} // Prevent instantiation

    // Facility Machine Capacities
    public static final int NUM_WASHING_MACHINES = 6;
    public static final int NUM_DRYERS = 4;
    public static final int NUM_PAYMENT_KIOSKS = 2;

    // Simulation Parameters
    public static final int TOTAL_CUSTOMERS = 50;

    // Durations in Milliseconds (Simulation Real-Time)
    // Customer Arrival gap: 0 to 3 seconds
    public static final long ARRIVAL_MIN_MS = 0;
    public static final long ARRIVAL_MAX_MS = 3000;

    // Washing cycle time: 4 to 6 seconds
    public static final long WASH_MIN_MS = 4000;
    public static final long WASH_MAX_MS = 6000;

    // Drying cycle time: 3 to 5 seconds
    public static final long DRY_MIN_MS = 3000;
    public static final long DRY_MAX_MS = 5000;

    // Payment processing time: 1 to 2 seconds
    public static final long PAYMENT_MIN_MS = 1000;
    public static final long PAYMENT_MAX_MS = 2000;

    // Failure probabilities
    public static final double WASHER_FAILURE_RATE = 0.05; // 5% chance washer fails mid-cycle
    public static final double PAYMENT_FAILURE_RATE = 0.05; // 5% chance kiosk fails
    public static final long RETRY_DELAY_MS = 2000; // Retry after 2 seconds

    // Bonus Requirement: Congested Scenario
    // When active, both payment kiosks fail for the day.
    // When the payment queue reaches 30 customers, the owner is summoned to clear the chaos.
    public static final int CONGESTED_OWNER_TRIGGER_COUNT = 30;

    // Simulation target duration ~ 60 seconds
    public static final long TARGET_SIMULATION_DURATION_MS = 60000;
    public static final long SIMULATION_TIMEOUT_MS = 180000;

    // Global speed factor (1.0 = real-time, 2.0 = 2x speed, etc.)
    public static volatile double speedMultiplier = 1.0;

    /**
     * Scale a duration based on current speed multiplier.
     */
    public static long scaleTime(long millis) {
        if (speedMultiplier <= 0) return millis;
        return Math.max(10, (long) (millis / speedMultiplier));
    }
}