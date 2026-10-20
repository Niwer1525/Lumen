package niwer.lumen.container;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import niwer.lumen.LumenEngine;

/**
 * This is a container for a console that hold the Handler and Logger of it.
 * 
 * @author Niwer
 */
public class Container {

    private final Set<Processor> PROCESSORS = new HashSet<>();
    private final String NAME;
    private final ConsoleHandler HANDLER;
    private final Logger LOGGER;

    private boolean isPrintingEnabled = true;
    private boolean showNameInLogs = false;

    private File folder = null;

    public Container(String name) {
        this.NAME = name;
        this.HANDLER = new ConsoleHandler();
        this.LOGGER = Logger.getLogger(name);

        /* Setup Logger and Handler */
		try {
			this.HANDLER.setEncoding("UTF-8");
            this.HANDLER.setLevel(Level.ALL);
            this.HANDLER.setFormatter(new Formatter(false));

			this.LOGGER.addHandler(HANDLER);
            this.LOGGER.setUseParentHandlers(false);
		} catch (IOException e) {
			throw new RuntimeException("Failed to set console handler encoding to UTF-8", e);
		}
    }

    /**
     * Sets the folder where the logs will be saved for this container.
     * 
     * @param folder The folder where the logs will be saved.
     * @param baseFileName The base name of the file where the logs will be saved.
     * @return This container for chaining.
     */
    public Container setSaveFolder(File folder, String baseFileName) {
        this.folder = folder;
        ConsoleFileManager.registerFileFor(this.folder, this, baseFileName);
        return this;
    }

    /**
     * Disable printing to the console for this container.
     * This means that Console.log().send() will thrown an exception.
     * @return This container for chaining
     */
    public Container disablePrinting() {
        this.isPrintingEnabled = false;
        return this;
    }

    /**
     * Enable printing to the console for this container.
     * @return This container for chaining
     */
    public Container enablePrinting() {
        this.isPrintingEnabled = true;
        return this;
    }

    /**
     * Add a processor to the container, which will be called when a log is sent to this container.
     * This can be used to modify the log message or perform additional actions (e.g. send the log message to a Discord channel).
     * 
     * @see LumenEngine#registerExternalProcessor
     * @return This container for chaining
     */
    public Container addProcessor(Processor processor) {
        this.PROCESSORS.add(processor);
        return this;
    }

    /**
     * Add a FileHandler to the container's logger.
     * @param fileHandler The FileHandler to add
     * 
     * @see ConsoleFileManager#registerFileFor(java.io.File, Container, String)
     * @return This container for chaining
     */
    public Container addFileHandler(FileHandler fileHandler) {
        this.LOGGER.addHandler(fileHandler);
        return this;
    }

    /**
     * Show the container name in the log messages for this container.
     * This will add a prefix with the container name to the log messages ([CONTAINER_NAME]).
     * 
     * @return This container for chaining
     */
    public Container showNameInLogs() {
        this.showNameInLogs = true;
        return this;
    }

    /**
     * Captures JVM's global System.out and System.err, mirroring them to 
     * this container while still printing to the real console.
     * 
     * @return This container for chaining.
     */
    public Container teeStandardStreams() {
        return this.teeSystemOut().teeSystemErr();
    }

    /**
     * Captures JVM's global System.out, mirroring it to this container 
     * while still printing to the real console.
     * 
     * @return This container for chaining.
     */
    public Container teeSystemOut() {
        System.setOut(createTeePrintStream(System.out, Level.INFO));
        return this;
    }

    /**
     * Captures JVM's global System.err, mirroring it to this container 
     * while still printing to the real console.
     * 
     * @return This container for chaining.
     */
    public Container teeSystemErr() {
        System.setErr(createTeePrintStream(System.err, Level.SEVERE));
        return this;
    }

    private PrintStream createTeePrintStream(PrintStream originalStream, Level level) {
        OutputStream teeStream = new OutputStream() {
            private final java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();

            @Override
            public synchronized void write(int b) throws IOException {
                originalStream.write(b); // Print to the actual real console once
                if (b == '\n') flush();
                else if (b != '\r') buffer.write(b);
            }

            @Override
            public synchronized void flush() throws IOException {
                originalStream.flush();
                if (buffer.size() == 0) return;
                String message = buffer.toString(StandardCharsets.UTF_8);
                buffer.reset();

                // Publish directly to all FileHandlers (so it saves to files) without invoking the ConsoleHandler that causes the duplication loop.
                for (var handler : LOGGER.getHandlers()) {
                    if(handler instanceof ConsoleHandler) continue; // Skip the ConsoleHandler to avoid duplication
                    handler.publish(new LogRecord(level, message));
                }
            }

            @Override
            public synchronized void close() throws IOException {
                flush();
                originalStream.close();
            }
        };
        return new PrintStream(teeStream, true, StandardCharsets.UTF_8);
    }

    public ConsoleHandler handler() { return HANDLER; }

    public Logger logger() { return this.LOGGER; }

    public String name() { return this.NAME; }

    public Set<Processor> processors() { return new HashSet<>(this.PROCESSORS); } // Create a new HashSet to prevent external modification of the original set

    public boolean isPrintingEnabled() { return this.isPrintingEnabled; }

    public boolean shouldShowNameInLogs() { return this.showNameInLogs; }

    public File saveFolder() { return this.folder; }
}