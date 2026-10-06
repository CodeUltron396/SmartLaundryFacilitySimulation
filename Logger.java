import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Thread-safe synchronized logging utility for the Smart Laundry Facility Simulation.
 * Formats timestamps, thread names, context (Customer ID or Machine), and messages.
 * Forwards log lines to attached GUI listeners and System.out without interleaving.
 */
public final class Logger {
    public interface LogListener {
        void onLog(String formattedLine);
    }

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("HH:mm:ss.SSS");
    private static final List<LogListener> listeners = new CopyOnWriteArrayList<>();

    private Logger() {} // Utility class

    public static void addListener(LogListener listener) {
        listeners.add(listener);
    }

    public static void removeListener(LogListener listener) {
        listeners.remove(listener);
    }

    public static void info(String context, String message) {
        log("INFO", context, message);
    }

    public static void warn(String context, String message) {
        log("WARN", context, message);
    }

    public static void error(String context, String message) {
        log("FAIL", context, message);
    }

    private static synchronized void log(String level, String context, String message) {
        String timestamp = DATE_FORMAT.format(new Date());
        String threadName = Thread.currentThread().getName();
        String formatted = String.format("[%s][%s][%s][%s] %s", timestamp, threadName, level, context, message);

        System.out.println(formatted);

        for (LogListener listener : listeners) {
            try {
                listener.onLog(formatted);
            } catch (Exception ignored) {
            }
        }
    }
}