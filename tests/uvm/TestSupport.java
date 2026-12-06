package uvm;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/** Shared assertions and process helpers for the standalone tests. */
final class TestSupport {
    private static final long TIMEOUT_SECONDS = 15;

    /** Keeps this helper class static. */
    private TestSupport() {
    }

    /** Fails with a contextual message when values differ. */
    static void equal(Object expected, Object actual, String label) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(label + ": expected " + expected + ", got " + actual);
        }
    }

    /** Fails with a contextual message when a condition is false. */
    static void require(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError(label);
        }
    }

    /** Expects the specified operation to reject malformed input. */
    static void rejects(CheckedAction action, String label) throws Exception {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError(label + ": input was accepted");
    }

    /** Uses the same Java installation and class path as the current test process. */
    static CommandResult invoke(Class<?> entry, String... arguments) throws Exception {
        Path bin = Path.of(System.getProperty("java.home"), "bin");
        Path java = Files.exists(bin.resolve("java.exe")) ? bin.resolve("java.exe") : bin.resolve("java");
        List<String> command = new ArrayList<>(
            List.of(java.toString(), "-Dfile.encoding=UTF-8", "-cp",
                System.getProperty("java.class.path"), entry.getName())
        );
        command.addAll(Arrays.asList(arguments));
        Path log = Files.createTempFile("uvm-command-", ".log");
        try {
            return runCommand(command, log);
        } finally {
            Files.deleteIfExists(log);
        }
    }

    /** Captures merged output and terminates tests that exceed the time limit. */
    private static CommandResult runCommand(List<String> command, Path log) throws Exception {
        Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            process.waitFor();
            throw new AssertionError("Command timed out: " + command);
        }
        return new CommandResult(process.exitValue(), Files.readString(log, StandardCharsets.UTF_8));
    }

    /** Holds a checked operation, for example a file reader. */
    @FunctionalInterface
    interface CheckedAction {
        /** Runs this action. */
        void run() throws Exception;
    }

    /** Holds the exit status and combined output from a child process. */
    record CommandResult(int status, String output) {
    }

    /** Temporary files with cleanup after each test. */
    static final class TestDirectory implements AutoCloseable {
        private final Path directory;

        /** Creates an isolated directory. */
        TestDirectory() throws IOException {
            directory = Files.createTempDirectory("uvm-test-");
        }

        /** Gets a path to a named file inside this directory. */
        Path file(String name) {
            return directory.resolve(name);
        }

        /** Writes UTF-8 test input and returns its path. */
        Path write(String name, String content) throws IOException {
            return Files.writeString(file(name), content, StandardCharsets.UTF_8);
        }

        /** Removes the directory and its files. */
        @Override
        public void close() throws IOException {
            List<Path> paths;
            try (Stream<Path> entries = Files.walk(directory)) {
                paths = entries.sorted(Comparator.reverseOrder()).toList();
            }
            for (Path path : paths) {
                Files.delete(path);
            }
        }
    }
}
