#!/usr/bin/env bash
set -e
echo "Compiling all 12 Java files..."
javac Config.java Customer.java LaundrySimulation.java LaundryStats.java LaundryGUI.java Logger.java SlotPool.java ResourceIcon.java PersonIcon.java QueueStrip.java MachineIcon.java KioskIcon.java
echo "Running simulation..."
java LaundrySimulation "$@"
