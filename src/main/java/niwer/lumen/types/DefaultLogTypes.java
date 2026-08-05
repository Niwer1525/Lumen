package niwer.lumen.types;

import niwer.lumen.EnumLogColor;

/**
 * This class contains the default log types that can be used in the application.
 */
public class DefaultLogTypes {
    public static final ILogType NONE = new BasicLogType("NONE", EnumLogColor.RESET);
    public static final ILogType DEBUG = new BasicLogType("DEBUG", EnumLogColor.YELLOW);
    public static final ILogType INFO = new BasicLogType("INFO", EnumLogColor.BLUE);

    private DefaultLogTypes() {}
}
