package niwer.lumen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class LogsCleanerTest {

    @TempDir
    Path tempLogsDir;

    @Test
    public void targetDirectoryTest() {
        LogsCleaner cleaner = new LogsCleaner(LumenEngine.DEFAULT_CONTAINER);
        cleaner.targetDirectory("logs");

        assertEquals("logs", cleaner.targetDirectory().toString());
    }

    @Test
    public void keepHoursTest() {
        LogsCleaner cleaner = new LogsCleaner(LumenEngine.DEFAULT_CONTAINER);
        cleaner.keepHours(5);

        assertEquals(5, cleaner.retentionThreshold().until(Instant.now(), ChronoUnit.HOURS));
    }

    @Test
    public void keepDaysTest() {
        LogsCleaner cleaner = new LogsCleaner(LumenEngine.DEFAULT_CONTAINER);
        cleaner.keepDays(10);

        assertEquals(10, cleaner.retentionThreshold().until(Instant.now(), ChronoUnit.DAYS));
    }

    @Test
    public void keepWeeksTest() {
        LogsCleaner cleaner = new LogsCleaner(LumenEngine.DEFAULT_CONTAINER);
        cleaner.keepWeeks(2);

        assertEquals(14, cleaner.retentionThreshold().until(Instant.now(), ChronoUnit.DAYS));
    }

    @Test
    public void keepMonthsTest() {
        LogsCleaner cleaner = new LogsCleaner(LumenEngine.DEFAULT_CONTAINER);
        cleaner.keepMonths(1);
    }

    @Test
    public void testCleanMethod() throws IOException {
        /* Arrange: Set up files in the temporary directory */
        Path oldLog = tempLogsDir.resolve("old.log");
        Path newLog = tempLogsDir.resolve("new.log");
        
        Files.createFile(oldLog);
        Files.createFile(newLog);

        /* Artificially "age" the old file to be 5 days old */
        Instant fiveDaysAgo = Instant.now().minus(5, ChronoUnit.DAYS);
        Files.setLastModifiedTime(oldLog, FileTime.from(fiveDaysAgo));

        /* Set up the cleaner using the temp directory and a 2-day retention policy */
        LogsCleaner cleaner = new LogsCleaner(LumenEngine.DEFAULT_CONTAINER).targetDirectory(tempLogsDir.toAbsolutePath().toString()).keepDays(2);

        cleaner.clean();
        assertFalse(Files.exists(oldLog), "The old log file should have been deleted.");
        assertTrue(Files.exists(newLog), "The new log file should have been kept.");
    }

    @Test
    public void testRunsInBackgroundEvery() throws InterruptedException {
        LogsCleaner cleaner = new LogsCleaner(LumenEngine.DEFAULT_CONTAINER).targetDirectory(tempLogsDir.toAbsolutePath().toString()).keepDays(2);
        cleaner.runsInBackgroundEvery(1, java.util.concurrent.TimeUnit.SECONDS);

        // Allow some time for the background thread to start and run
        Thread.sleep(3000);

        // Stop the background thread after testing
        cleaner.stopBackgroundThread();
    }

    @Test
    public void testStopBackgroundThread() throws InterruptedException {
        LogsCleaner cleaner = new LogsCleaner(LumenEngine.DEFAULT_CONTAINER).targetDirectory(tempLogsDir.toAbsolutePath().toString()).keepDays(2);
        cleaner.runsInBackgroundEvery(1, java.util.concurrent.TimeUnit.SECONDS);
        Thread.sleep(1000); // Allow some time for the background thread to start

        cleaner.stopBackgroundThread(); // Stop the background thread
        Thread.sleep(1000); // Allow some time to ensure the thread has stopped

        assertFalse(cleaner.isBackgroundThreadRunning(), "The background thread should have been stopped.");
    }
}
