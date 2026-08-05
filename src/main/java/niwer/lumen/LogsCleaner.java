package niwer.lumen;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.ZonedDateTime;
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
    private Thread thread;
    private Path targetDirectory;
    private Instant retentionThreshold;

    protected LogsCleaner(Container container) {
        this.container = container;
        this.targetDirectory = Path.of(container.saveFolder().getAbsolutePath());
        this.retentionThreshold = ZonedDateTime.now().minusDays(7).toInstant(); // Default retention: 7 days
    }

    protected LogsCleaner targetDirectory(String directoryPath) {
        this.targetDirectory = Paths.get(directoryPath);
        return this;
    }

    /**
     * Starts the log cleaning process in a background thread. The cleaner will run indefinitely, checking for old log files every hour and deleting them based on the configured retention policy.
     * 
     * @param interval The interval at which the cleaner should run.
     * @param unit The time unit for the interval.
     * @return The current instance of LogsCleaner for method chaining.
     */
    public LogsCleaner runsInBackgroundEvery(long interval, TimeUnit unit) {
        this.thread = new Thread(() -> {
            while (true) {
                try {
                    clean();
                    Thread.sleep(unit.toMillis(interval)); // Sleep for the specified interval
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); // Restore interrupted status
                    break; // Exit the loop if interrupted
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
     * Sets the retention policy in hours.
     * 
     * @param hours The number of hours to keep logs.
     */
    public LogsCleaner keepHours(long hours) {
        this.retentionThreshold = ZonedDateTime.now().minusHours(hours).toInstant();
        return this;
    }

    /**
     * Sets the retention policy in days.
     * 
     * @param days The number of days to keep logs.
     */
    public LogsCleaner keepDays(long days) {
        this.retentionThreshold = ZonedDateTime.now().minusDays(days).toInstant();
        return this;
    }

    /**
     * Sets the retention policy in weeks.
     * 
     * @param weeks The number of weeks to keep logs.
     */
    public LogsCleaner keepWeeks(long weeks) {
        this.retentionThreshold = ZonedDateTime.now().minusWeeks(weeks).toInstant();
        return this;
    }

    /**
     * Sets the retention policy in months.
     * @Note ChronoUnit.MONTHS is not directly supported by Instant.minus(), so it calculates based on an approximate 30-day month.
     * 
     * @param months The number of months to keep logs.
     */
    public LogsCleaner keepMonths(long months) {
        this.retentionThreshold = ZonedDateTime.now().minusMonths(months).toInstant();
        return this;
    }

    /**
     * Executes the cleaning process. 
     * Scans the target directory and deletes files older than the retention threshold.
     */
    public void clean() {
        if (!Files.exists(targetDirectory) || !Files.isDirectory(targetDirectory)) return; // If the target directory doesn't exist or isn't a directory, exit early.
        Console.log("Starting log cleanup in %s. Deleting files older than %s", targetDirectory.toAbsolutePath(), retentionThreshold).container(CLEANER_CONTAINER).send();

        /* Processing files */
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(targetDirectory)) {
            int deletedCount = 0;

            for (Path entry : stream) {
                if (Files.isRegularFile(entry)) {
                    BasicFileAttributes attrs = Files.readAttributes(entry, BasicFileAttributes.class);
                    Instant lastModifiedTime = attrs.lastModifiedTime().toInstant();

                    if (lastModifiedTime.isBefore(retentionThreshold)) {
                        try {
                            Files.delete(entry);
                            deletedCount++;
                        } catch (IOException e) { throw new RuntimeException("Failed to delete log file: " + entry.getFileName(), e); }
                    }
                }
            }
            Console.log("Log cleanup completed. %d files deleted.", deletedCount).container(CLEANER_CONTAINER).send();
        } catch (IOException e) { throw new RuntimeException("Error accessing the log directory during cleanup.", e); }
    }

    public Path targetDirectory() { return targetDirectory; }

    public Instant retentionThreshold() { return retentionThreshold; }

    public boolean isBackgroundThreadRunning() { return thread != null && thread.isAlive(); }
}