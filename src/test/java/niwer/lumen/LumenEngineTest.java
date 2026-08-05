package niwer.lumen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;

import org.junit.jupiter.api.Test;

import niwer.lumen.container.Container;
import niwer.lumen.container.Processor;

class LumenEngineTest {

    @Test void registerContainer() {
        final Container CONTAINER = LumenEngine.registerContainer("TestContainer");
        assertEquals("TestContainer", CONTAINER.name());
    }

    @Test void registerExternalProcessor() {
        final Container CONTAINER = LumenEngine.registerContainer("TestContainer");
        Processor processor = (data, time, formattedMessage) -> {
            // Do nothing
        };
        LumenEngine.registerExternalProcessor(CONTAINER, processor);
        assertEquals(1, CONTAINER.processors().size());
    }

    @Test void registerExternalProcessorForDefaultContainer() {
        Processor processor = (data, time, formattedMessage) -> {
            // Do nothing
        };
        LumenEngine.registerExternalProcessorForDefaultContainer(processor);
        assertEquals(1, LumenEngine.DEFAULT_CONTAINER.processors().size());
    }

    @Test void disablePrintingFromDefaultContainer() {
        LumenEngine.disablePrintingFromDefaultContainer();
        assertEquals(false, LumenEngine.DEFAULT_CONTAINER.isPrintingEnabled());

        LumenEngine.DEFAULT_CONTAINER.enablePrinting(); // Re-enable printing for other tests
    }

    @Test void registerLogsCleanerForDefaultContainer() {
        assertThrows(IllegalArgumentException.class, () -> LumenEngine.registerLogsCleanerFor(null));
        assertThrows(IllegalArgumentException.class, () -> LumenEngine.registerLogsCleanerFor(LumenEngine.DEFAULT_CONTAINER));
        
        LumenEngine.DEFAULT_CONTAINER.setSaveFolder(new File("logs/"), "example"); // Set a save folder for the default container to avoid IllegalArgumentException

        LogsCleaner logsCleaner = LumenEngine.registerLogsCleanerFor(LumenEngine.DEFAULT_CONTAINER);
        assertEquals(LumenEngine.DEFAULT_CONTAINER.saveFolder().getAbsolutePath(), logsCleaner.targetDirectory().toString());
    }
}
