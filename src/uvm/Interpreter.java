package uvm;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Executes assembled programs and saves a selected region of memory. */
public final class Interpreter {
    private static final int HELP_ARGUMENT_COUNT = 1;
    private static final int ARGUMENT_COUNT = 4;
    private static final int INPUT_ARGUMENT = 0;
    private static final int OUTPUT_ARGUMENT = 1;
    private static final int START_ARGUMENT = 2;
    private static final int END_ARGUMENT = 3;
    private static final int SUCCESS = 0;
    private static final int FAILURE = 1;
    private static final String USAGE = "Использование: interpreter INPUT DUMP START END";

    /** Prevents construction of a command-line entry point. */
    private Interpreter() {
    }

    /** Runs the interpreter command and exits with its status. */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /** Reports command errors without printing a Java stack trace. */
    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == HELP_ARGUMENT_COUNT && args[INPUT_ARGUMENT].equals("--help")) {
            out.println(USAGE);
            return SUCCESS;
        }
        try {
            interpret(args);
            return SUCCESS;
        } catch (IllegalArgumentException | IOException error) {
            err.println("Ошибка: " + error.getMessage());
            return FAILURE;
        }
    }

    /** Validates the arguments, executes the program and writes the dump. */
    private static void interpret(String[] args) throws IOException {
        if (args.length != ARGUMENT_COUNT) {
            throw new IllegalArgumentException(USAGE);
        }
        Path input = Path.of(args[INPUT_ARGUMENT]).toAbsolutePath().normalize();
        Path dump = Path.of(args[OUTPUT_ARGUMENT]).toAbsolutePath().normalize();
        int start = parseAddress(args[START_ARGUMENT]);
        int end = parseAddress(args[END_ARGUMENT]);
        if (start > end) {
            throw new IllegalArgumentException("Начало диапазона больше конца");
        }
        checkSeparatePaths(input, dump);
        VirtualMachine machine = new VirtualMachine();
        try (InputStream program = new BufferedInputStream(Files.newInputStream(input))) {
            machine.execute(program);
        }
        CsvDump.write(dump, machine, start, end);
    }

    /** Parses a decimal address within the machine's data range. */
    private static int parseAddress(String text) {
        try {
            return VirtualMachine.address(Long.parseLong(text));
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Некорректный адрес: " + text, error);
        }
    }

    /** Protects the assembled program from being replaced by its dump. */
    private static void checkSeparatePaths(Path input, Path dump) throws IOException {
        if (input.equals(dump) || (Files.exists(dump) && Files.isSameFile(input, dump))) {
            throw new IllegalArgumentException(
                    "Входной файл и дамп должны различаться");
        }
    }
}
