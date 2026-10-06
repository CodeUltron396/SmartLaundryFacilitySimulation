import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.SwingUtilities;

/**
 * Main Controller for the Smart Laundry Facility Simulation.
 * Orchestrates resource pools, manages thread pools, spawns 50 customers
 * on a staggered 0-3s arrival schedule, supports Congested Bonus Mode,
 * attaches Swing GUI on the Event Dispatch Thread (EDT), and prints final statistics.
 */
public class LaundrySimulation {
    public interface SimulationListener {
        void onMachineBusy(String type, int machineId, int customerId, long durationMillis);
        void onMachineIdle(String type, int machineId);
        void onMachineFailed(String type, int machineId, int customerId);
        void onCustomerStateChanged(Customer customer);
        void onOwnerSummoned(int queueLength);
        void onSimulationFinished();
    }

    private final SlotPool<Integer> washerPool;
    private final SlotPool<Integer> dryerPool;
    private final SlotPool<Integer> kioskPool;
    private final LaundryStats stats;
    private final List<SimulationListener> listeners = new CopyOnWriteArrayList<>();

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean paused = new AtomicBoolean(false);
    private final AtomicBoolean congestedScenario = new AtomicBoolean(false);
    private final AtomicBoolean ownerArrived = new AtomicBoolean(false);

    private ExecutorService customerExecutor;
    private Thread arrivalSchedulerThread;
    private LaundryGUI guiInstance;
    private long simulationStartTime = 0;

    public LaundrySimulation() {
        this.washerPool = new SlotPool<>("Washer", Config.NUM_WASHING_MACHINES);
        this.dryerPool = new SlotPool<>("Dryer", Config.NUM_DRYERS);
        this.kioskPool = new SlotPool<>("PaymentKiosk", Config.NUM_PAYMENT_KIOSKS);
        this.stats = new LaundryStats();
    }

    public void addListener(SimulationListener listener) {
        listeners.add(listener);
    }

    public void removeListener(SimulationListener listener) {
        listeners.remove(listener);
    }

    public SlotPool<Integer> getWasherPool() { return washerPool; }
    public SlotPool<Integer> getDryerPool() { return dryerPool; }
    public SlotPool<Integer> getKioskPool() { return kioskPool; }
    public LaundryStats getStats() { return stats; }

    public boolean isRunning() { return running.get(); }
    public boolean isPaused() { return paused.get(); }
    public void setPaused(boolean p) {
        this.paused.set(p);
        Logger.info("System", p ? "Simulation PAUSED by user." : "Simulation RESUMED.");
    }

    public boolean isCongestedScenarioActive() { return congestedScenario.get(); }
    public void setCongestedScenario(boolean active) {
        this.congestedScenario.set(active);
        this.stats.setCongestedMode(active);
        if (active) {
            Logger.warn("ALERT", "CONGESTED SCENARIO ACTIVATED: Both payment kiosks are experiencing systemic failure!");
        }
    }

    public boolean isOwnerArrived() { return ownerArrived.get(); }

    public void checkCongestionCondition(int queueCount) {
        if (congestedScenario.get() && !ownerArrived.get() && queueCount >= Config.CONGESTED_OWNER_TRIGGER_COUNT) {
            if (ownerArrived.compareAndSet(false, true)) {
                stats.recordOwnerArrival();
                Logger.error("CONGESTION CRISIS",
                        String.format("Payment queue reached %d customers! Owner has arrived in the laundromat to manually override and reboot payment terminals!", queueCount));
                for (SimulationListener listener : listeners) {
                    listener.onOwnerSummoned(queueCount);
                }
            }
        }
    }

    public void notifyMachineBusy(String type, int machineId, int customerId, long duration) {
        for (SimulationListener listener : listeners) {
            listener.onMachineBusy(type, machineId, customerId, duration);
        }
    }

    public void notifyMachineIdle(String type, int machineId) {
        for (SimulationListener listener : listeners) {
            listener.onMachineIdle(type, machineId);
        }
    }

    public void notifyMachineFailed(String type, int machineId, int customerId) {
        for (SimulationListener listener : listeners) {
            listener.onMachineFailed(type, machineId, customerId);
        }
    }

    public void notifyCustomerStateChanged(Customer customer) {
        for (SimulationListener listener : listeners) {
            listener.onCustomerStateChanged(customer);
        }
    }

    public synchronized void startSimulation() {
        if (running.get()) {
            Logger.warn("System", "Simulation is already active.");
            return;
        }

        running.set(true);
        simulationStartTime = System.currentTimeMillis();
        stats.reset();
        ownerArrived.set(false);

        customerExecutor = Executors.newCachedThreadPool(new ThreadFactory() {
            private int counter = 0;
            @Override
            public Thread newThread(Runnable r) {
                return new Thread(r, "CustomerThread-" + (++counter));
            }
        });

        Logger.info("System", "=================================================");
        Logger.info("System", "SMART LAUNDRY FACILITY SIMULATION INITIALIZED");
        Logger.info("System", String.format("Capacity: %d Washers, %d Dryers, %d Kiosks | Total Customers: %d",
                Config.NUM_WASHING_MACHINES, Config.NUM_DRYERS, Config.NUM_PAYMENT_KIOSKS, Config.TOTAL_CUSTOMERS));
        if (congestedScenario.get()) {
            Logger.warn("System", "MODE: BONUS CONGESTED SCENARIO ACTIVE (Kiosks malfunctioning, Owner trigger at 30 waiting)");
        } else {
            Logger.info("System", "MODE: STANDARD NORMAL OPERATION");
        }
        Logger.info("System", "=================================================");

        arrivalSchedulerThread = new Thread(() -> {
            try {
                for (int i = 1; i <= Config.TOTAL_CUSTOMERS; i++) {
                    if (!running.get()) break;

                    while (paused.get() && running.get()) {
                        Thread.sleep(100);
                    }

                    Customer customer = new Customer(i, washerPool, dryerPool, kioskPool, stats, this);
                    customerExecutor.submit(customer);

                    if (i < Config.TOTAL_CUSTOMERS) {
                        long gap = ThreadLocalRandom.current().nextLong(Config.ARRIVAL_MIN_MS, Config.ARRIVAL_MAX_MS + 1);
                        Thread.sleep(Config.scaleTime(gap));
                    }
                }

                customerExecutor.shutdown();
                boolean finished = customerExecutor.awaitTermination(Config.SIMULATION_TIMEOUT_MS, TimeUnit.MILLISECONDS);
                if (!finished) {
                    Logger.warn("System", "Simulation reached timeout before all threads finished.");
                }

                long totalSimulationElapsed = System.currentTimeMillis() - simulationStartTime;
                stats.setSimulationElapsedTime(totalSimulationElapsed);

                Logger.info("System", "All customers processed. Generating final simulation report...");
                stats.printReport();

                running.set(false);
                for (SimulationListener listener : listeners) {
                    listener.onSimulationFinished();
                }
            } catch (InterruptedException e) {
                Logger.warn("System", "Arrival scheduler thread interrupted.");
                Thread.currentThread().interrupt();
            }
        }, "ArrivalScheduler");

        arrivalSchedulerThread.start();
    }

    public synchronized void stopSimulation() {
        running.set(false);
        if (arrivalSchedulerThread != null) {
            arrivalSchedulerThread.interrupt();
        }
        if (customerExecutor != null) {
            customerExecutor.shutdownNow();
        }
        Logger.info("System", "Simulation stopped.");
    }

    public static void main(String[] args) {
        boolean headless = GraphicsEnvironment.isHeadless();
        boolean congestedArg = false;

        for (int i = 0; i < args.length; i++) {
            if ("--headless".equalsIgnoreCase(args[i])) {
                headless = true;
            } else if ("--congested".equalsIgnoreCase(args[i])) {
                congestedArg = true;
            } else if ("--speed".equalsIgnoreCase(args[i]) && i + 1 < args.length) {
                try {
                    Config.speedMultiplier = Double.parseDouble(args[i + 1]);
                } catch (NumberFormatException ignored) {}
            }
        }

        final LaundrySimulation sim = new LaundrySimulation();
        if (congestedArg) {
            sim.setCongestedScenario(true);
        }

        if (!headless) {
            try {
                SwingUtilities.invokeLater(() -> {
                    LaundryGUI gui = new LaundryGUI(sim);
                    sim.guiInstance = gui;
                    gui.setVisible(true);
                });
            } catch (Exception e) {
                System.err.println("Could not launch Swing GUI (" + e.getMessage() + "). Falling back to console mode.");
                headless = true;
            }
        }

        if (headless) {
            System.out.println("[INFO] Running LaundrySimulation in Headless / Console Mode...");
            sim.startSimulation();
            try {
                if (sim.arrivalSchedulerThread != null) {
                    sim.arrivalSchedulerThread.join();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}