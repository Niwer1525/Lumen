package niwer.lumen;

import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.time.Instant;
import java.time.Period;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAmount;
import java.util.concurrent.TimeUnit;

import niwer.lumen.container.Container;

/**
 * A utility class designed to automatically clean up old log files based on configurable time-based retention policies.
 * 
 * @author Niwer
 */
public class LogsCleaner {
    private static final Container CLEANER_CONTAINER = new Container("Lumen-Logs-Cleaner");

    private final Container container;
    private final Path targetDirectory;
    
    private Thread thread;
    private volatile TemporalAmount retention = Period.ofDays(7); // Default retention: 7 days
    private long interval = 1;
    private TimeUnit unit = TimeUnit.HOURS;

    protected LogsCleaner(Container container) {
        if (container == null) throw new IllegalArgumentException("Container cannot be null.");

        this.container = container;
        this.targetDirectory = Path.of(container.saveFolder().getAbsolutePath());
    }

    /**
     * Sets how often the cleaner runs, without starting it.
     * 
     * @param interval The interval at which the cleaner should run.
     * @param unit The time unit for the interval.
     * @return The current instance of LogsCleaner for method chaining.
     */
    LogsCleaner every(long interval, TimeUnit unit) {
        if (interval <= 0 || unit == null) throw new IllegalArgumentException("Interval must be positive and unit cannot be null.");

        this.interval = interval;
        this.unit = unit;
        return this;
    }

    /**
     * Starts the log cleaning process in a background thread. The cleaner will run indefinitely, checking for old log files at the given interval and deleting them based on the configured retention policy.
     * If a background thread is already running, it is replaced.
     * 
     * @param interval The interval at which the cleaner should run.
     * @param unit The time unit for the interval.
     * @return The current instance of LogsCleaner for method chaining.
     */
    public synchronized LogsCleaner runsInBackgroundEvery(long interval, TimeUnit unit) {
        every(interval, unit);
        stopBackgroundThread();
        this.thread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    clean();
                    Thread.sleep(unit.toMillis(interval)); // Sleep for the specified interval
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); // Restore interrupted status
                }
            }
        }, "Lumen-Logs-Cleaner-Thread-" + container.name());
        this.thread.setDaemon(true);
        this.thread.start();
        return this;
    }

    /**
     * Stops the background thread that is responsible for cleaning up old log files. If the thread is currently running, it will be interrupted and stopped.
     * 
     * @return The current instance of LogsCleaner for method chaining.
     */
    public LogsCleaner stopBackgroundThread() {
        if (this.thread != null && this.thread.isAlive()) this.thread.interrupt();
        return this;
    }

    /**
     * Sets the retention policy and starts the background thread on the first call.
     * 
     * @param retention How long logs are kept.
     */
    public synchronized LogsCleaner keep(TemporalAmount retention) {
        if (retention == null) throw new IllegalArgumentException("Retention cannot be null.");

        this.retention = retention;
        if (this.thread == null) runsInBackgroundEvery(this.interval, this.unit);
        return this;
    }

    /**
     * Sets the retention policy in hours.
     * 
     * @param hours The number of hours to keep logs.
     */
    public LogsCleaner keepHours(long hours) {
        return keep(Duration.ofHours(hours));
    }

    /**
     * Sets the retention policy in days.
     * 
     * @param days The number of days to keep logs.
     */
    public LogsCleaner keepDays(long days) {
        return keep(Period.ofDays(Math.toIntExact(days)));
    }

    /**
     * Sets the retention policy in weeks.
     * 
     * @param weeks The number of weeks to keep logs.
     */
    public LogsCleaner keepWeeks(long weeks) {
        return keep(Period.ofWeeks(Math.toIntExact(weeks)));
    }

    /**
     * Sets the retention policy in calendar months.
     * 
     * @param months The number of months to keep logs.
     */
    public LogsCleaner keepMonths(long months) {
        return keep(Period.ofMonths(Math.toIntExact(months)));
    }

    /**
     * Executes the cleaning process. 
     * Scans the target directory and deletes files older than the retention threshold.
     */
    public void clean() {
        if (!Files.exists(targetDirectory) || !Files.isDirectory(targetDirectory)) return; // If the target directory doesn't exist or isn't a directory, exit early.

        final Instant threshold = retentionThreshold(); // Computed on every run
        Console.log("Starting log cleanup in %s. Deleting files older than %s", targetDirectory.toAbsolutePath(), threshold).container(CLEANER_CONTAINER).send();

        /* Processing files */
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(targetDirectory)) {
            int deletedCount = 0;

            for (Path entry : stream) {
                try {
                    if (!Files.isRegularFile(entry)) continue;

                    BasicFileAttributes attrs = Files.readAttributes(entry, BasicFileAttributes.class);
                    if (attrs.lastModifiedTime().toInstant().isBefore(threshold)) {
                        Files.delete(entry);
                        deletedCount++;
                    }
                } catch (IOException | SecurityException e) { // Report and continue with the other files
                    Console.log("Failed to delete log file %s: %s", entry.getFileName(), e).container(CLEANER_CONTAINER).send();
                }
            }
            Console.log("Log cleanup completed. %d files deleted.", deletedCount).container(CLEANER_CONTAINER).send();
        } catch (IOException | DirectoryIteratorException | SecurityException e) {
            Console.log("Error accessing the log directory during cleanup: %s", e).container(CLEANER_CONTAINER).send();
        }
    }

    public Path targetDirectory() { return targetDirectory; }

    public Instant retentionThreshold() { return ZonedDateTime.now().minus(retention).toInstant(); }

    public boolean isBackgroundThreadRunning() { return thread != null && thread.isAlive(); }
}