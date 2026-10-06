# Smart Laundry Facility Simulation (Java 8 / Java 17)

## Included Files:
1. Config.java - System-wide configuration, timing bounds, failure rates, and congested thresholds
2. Customer.java - Concurrent Runnable state machine for each customer with retry loops & try/finally release
3. LaundrySimulation.java - Central simulation orchestrator, thread pool manager, arrival scheduler & main entry point
4. LaundryStats.java - Thread-safe atomic counters, CAS loops for running peak concurrency & final report generator
5. LaundryGUI.java - Java Swing GUI window observing the simulation, managing machine tiles, queues & EDT updates
6. Logger.java - Thread-safe synchronized logger outputting timestamps, thread IDs, customer context to console & listeners
7. SlotPool.java - Thread-safe generic slot pool combining a fair Semaphore with a ConcurrentLinkedQueue
8. ResourceIcon.java - Base Swing visual component for physical machines with states (IDLE, BUSY, FAILED) & progress timer
9. PersonIcon.java - Swing avatar badge representing a customer with customer ID and stage color coding
10. QueueStrip.java - Visual strip displaying waiting customer avatars and owner alert banner for congested scenario
11. MachineIcon.java - Specialized visual icon for Washing Machines and Dryers with rotating drum animations and water/heat effects
12. KioskIcon.java - Specialized visual icon for Payment Kiosks with digital LCD display, card slot and blinking error state

## How to Compile and Run:
```bash
chmod +x build_and_run.sh
./build_and_run.sh
```
