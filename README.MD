# Lumen a pure Java lightweight logger.
Lumen is a pure Java lightweight logger. It is designed to be simple to use and to be easily extensible. Lumen is not a logging framework, it is a logging system. It provides a way to log messages with the most basics configurations. You can use Lumen to log messages to the console, to a file, or to any other system you want by creating your own processors (Discord, Stoat, etc).

## Features
- Container - A container is a logger. (For example you can have a container for messages printed by your server application which will send everything on discord and save to .log files)
- Console - The main system to print log messages to the console.
- File saving - Lumen has a way to save logged message to a file.
- Processor - A system to process log messages in order to send them to other systems (For example you can use a processor to send logs to Discord).
- Teeing - Lumen can mirror the JVM's System.out and System.err to a container while still printing to the real console.
- Types - A customizable category system to categorize your messages.
- Colors - Lumen has a lot of colors

# How to install
![GitHub release (latest by date)](https://img.shields.io/github/v/release/Niwer1525/Lumen?label=latest%20version&color=orange)
Or [📥Download the jar](https://github.com/Niwer1525/Lumen/releases/latest/download/lumen-logger.jar)

View on JitPack : https://jitpack.io/#Niwer1525/Lumen

Gradle:
```groovy
repositories {
    mavenCentral();
    maven { url 'https://jitpack.io' }
}

dependencies {
    implementation 'com.github.Niwer1525:Lumen:1.0.0'
}
```
Maven:
```xml
<repositories>
    <repository>
        <id>maven-central</id>
        <url>https://repo.maven.apache.org/maven2/</url>
    </repository>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>
<dependencies>
    <dependency>
        <groupId>com.github.Niwer1525</groupId>
        <artifactId>Lumen</artifactId>
        <version>1.0.0</version>
    </dependency>
</dependencies>
```

# How to use
First of all, if you want a full Java break down, go in the `src/test/java/GlobalTest` Class.

## Basics

This prevent the default container to print messages to the console by throwing an exception. It's `not recommended` to use it, but you can if you want to.
```java
LumenEngine.disablePrintingFromDefaultContainer();
```

## Logging

Basic logging is really simple, you just need to do:
```java
Console.log("Hello World!").send();
```
You can do more since Console is a builder (You can chain functions with send being the last):
```java
Console
    .log("Hello World!")
    .error() // Will mark the message as an error. (Adds [ERROR] to the message)
    .type(DefaultLogTypes.INFO) // Types are a way to categorize your messages. (Adds [INFO] to the message)
    .sendToProcessor() // Allows to send to other systems using processors, see below for more details
    .file(new File("file")) // Allows to attach file to message. You have to create processors to handle this. (No default handling)
    .container(LumenEngine.DEFAULT_CONTAINER) // Or your custom container, see below for more details
    .send();
```
The `log` function is declined in multiple functions to allow you to use formatting:
```java
Console.log("Hello %s - %d", "world", 25).send(); // Will be formatted as 'Hello World - 25'

Console.log(25).send(); // You can send any object.

Console.log(new Exception("Test exception")).send(); // This will be automatically marked as an error and will print the stacktrace

Console.log("This is a prefix for the error.", new Exception("Test exception")).send(); // This will be automatically marked as an error and will print the stacktrace
```

## Containers

You are not forced to create a container. Lumen has, of course, a default container that you can register file saver or processors to. But if you want to create your own container, you can do it like this:
```java
final var MY_CONTAINER = LumenEngine.registerContainer("MyContainer");
```

The default container is called `DEFAULT_CONTAINER` and you can get it like this:
```java
LumenEngine.DEFAULT_CONTAINER
```

## Save to file

To save your printed message for your container you can do :
```java
final var MY_CONTAINER = LumenEngine.registerContainer("MyContainer");
final File FOLDER = new File("./logs/");
MY_CONTAINER.setSaveFolder(FOLDER, "the_base_name_of_the_file_for_my_container");
```
If you want to use the default container, you can do:
```java
final File FOLDER = new File("./logs/");
LumenEngine.DEFAULT_CONTAINER.setSaveFolder(FOLDER, "the_base_name_of_the_file");
```
The containers have some properties you can set. For example, you can choose to show the container name in the logs or not.
```java
final var MY_CONTAINER = LumenEngine.registerContainer("MyContainer");
MY_CONTAINER.showNameInLogs(); // This will add [MyContainer] to the messages.
```

## Teeing System.out and System.err
You can mirror the JVM's System.out and System.err to a container while still printing to the real console while allowing you to save JVM's logs to your container's files. You can do it like this:
```java
final var MY_CONTAINER = LumenEngine.registerContainer("MyContainer");
MY_CONTAINER.teeStandardStreams(); // This will mirror the JVM's System.out and System.err

MY_CONTAINER.teeSystemOut(); // This will mirror the JVM's System.out
MY_CONTAINER.teeSystemErr(); // This will mirror the JVM's System.err
```

## Automatic Logs Cleanup
Lumen has a way to automatically clean up old logs.
You can setup a cleanup task, the task will run in a background thread which you can configure like this:
```java
final var MY_CONTAINER = LumenEngine.registerContainer("MyContainer");
LumenEngine.registerLogsCleanerFor(MY_CONTAINER, TimeUnit.HOURS, 5).keepHours(24); // This will keep logs for 24 hours and delete older logs, and will run every 5 hours.
```
Otherwise, you can use the default configuration which will run every hour:
```java
final var MY_CONTAINER = LumenEngine.registerContainer("MyContainer");
LumenEngine.registerLogsCleanerFor(MY_CONTAINER).keepHours(24); // This will keep logs for 24 hours and delete older logs.
```
Of course log cleaner comes with some options to keep logs for days, weeks or months.
```java
keepHours(long hours) - Keep logs for the specified number of hours.
keepDays(long days) - Keep logs for the specified number of days.
keepWeeks(long weeks) - Keep logs for the specified number of weeks.
keepMonths(long months) - Keep logs for the specified number of months.
```
Finally the log cleaner allows you to stop the background thread that is responsible for cleaning up old log files. If the thread is currently running, it will be interrupted and stopped. You can do it like this:
```java
final var MY_CONTAINER = LumenEngine.registerContainer("MyContainer");
var CLEANER = LumenEngine.registerLogsCleanerFor(MY_CONTAINER).keepHours(24);

CLEANER.stopBackgroundThread(); // This will stop the background thread that is responsible for cleaning up old log files.
```

## Processors

Processors are a way to process logged messages to send them to other systems. For example, you can use a processor to send logs to Discord. You can register a processor for a container like this:
```java
final var MY_CONTAINER = LumenEngine.registerContainer("MyContainer");
LumenEngine.registerExternalProcessor(MY_CONTAINER, (data, time, formattedMessage) -> {
    // Do your custom processing logic here for MY_CONTAINER
});
```
Alternatively, you can also chain the `addProcessor` function directly on the container.
```java
final var MY_CONTAINER = LumenEngine.registerContainer("MyContainer").addProcessor((data, time, formattedMessage) -> {
    // Do your custom processing logic here for MY_CONTAINER
});
```

## Types

Types are a way to categorize your messages. You can use the `BasicLogType` class which is a simple implementation of the `ILogType` interface. You can also create your own types by implementing the `ILogType` interface. To set the type of a message, you can do:
```java
final ILogType SQL = new BasicLogType("SQL", EnumLogColor.BLACK);
Console.log("This is a message with the SQL type").type(SQL).send();

final ILogType NETWORK = new BasicLogType("NETWORK", EnumLogColor.YELLOW);
Console.log("This is a message with the NETWORK type").type(NETWORK).send();
```
There are few default types in `DefaultLogTypes` class. The default selected type for all logs is `DefaultLogTypes.NONE`, which won't show any type.
```java
Console.log("This is a message with the NETWORK type").type(DefaultLogTypes.INFO).send();
```

## Timers

Lumen provides a way to measure the time taken to execute a piece of code. You can use the `DebugTimer` class for this. To use it, you can do:
```java
final DebugTimeStamp TIMER = DebugTimer.start("MyTimer"); // ThreadName:MyTimer
// Some code
TIMER.stop("Message to log").send(); // This return a Console object (See previous sections for more details about Console)
```
Alternatively, you can simply do:
```java
final DebugTimeStamp TIMER = DebugTimer.start(); // This will use threadName:default
// Some code
TIMER.stopAndSend("Message to log"); // This will stop and send the message to the default container, with no settings applied. Perfect for fast debuging.
```

You can also restart a atimer
```java
final DebugTimeStamp TIMER = DebugTimer.start("MyTimer");
// Some code
TIMER.restart(); // ThreadName:MyTimerRestarted, this will reset the timer and start it again from THIS LINE.
```
