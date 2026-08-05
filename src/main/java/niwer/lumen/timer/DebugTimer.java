package niwer.lumen.timer;

/**
 * This class allows you to create timers that can be used to measure the time taken by a specific block of code or a specific operation.
 * You can start a timer with a specific name, and then stop it later to log the elapsed time since the creation of the timer.
 * This can be useful for debugging and performance monitoring purposes.
 * 
 * @author Niwer
 */
public class DebugTimer {

    private DebugTimer() {}

    /**
     * Starts a timer with the threadName:default as key.
     * 
     * @return The created timer, that can be stopped later to log the elapsed time since the creation of the timer.
     */
    public static DebugTimeStamp startTimer() { return startTimer("default"); }

    /**
     * Starts a timer with the threadName:timerName as key.
     * 
     * @param timerName The name of the timer. Will make the timer identfiable as : <code>threadName:timerName</code>.
     * @return The created timer, that can be stopped later to log the elapsed time since the creation of the timer.
     */
    public static DebugTimeStamp startTimer(String timerName) {
        final String TIMER_KEY = Thread.currentThread().getName() + ":" + timerName;
        if(DebugTimeStamp.TIME_STAMPS.containsKey(TIMER_KEY)) return DebugTimeStamp.TIME_STAMPS.get(TIMER_KEY).restart(); // If timer already exists, restart it and return it
        return new DebugTimeStamp(TIMER_KEY);
    }
}