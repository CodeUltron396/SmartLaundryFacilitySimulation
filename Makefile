all:
	javac Config.java Customer.java LaundrySimulation.java LaundryStats.java LaundryGUI.java Logger.java SlotPool.java ResourceIcon.java PersonIcon.java QueueStrip.java MachineIcon.java KioskIcon.java

run:
	java LaundrySimulation

run-headless:
	java -Djava.awt.headless=true LaundrySimulation --headless

run-congested:
	java -Djava.awt.headless=true LaundrySimulation --headless --congested
