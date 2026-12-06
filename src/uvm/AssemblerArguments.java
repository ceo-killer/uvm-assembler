package uvm;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Command-line options shared by the first two assembler stages. */
record AssemblerArguments(Path source, Path output, boolean testMode) {
    private static final int PATH_COUNT = 2;
    private static final int HELP_ARGUMENT_COUNT = 1;
    private static final int SOURCE_INDEX = 0;
    private static final int OUTPUT_INDEX = 1;
    private static final String TEST_FLAG = "--test";
    private static final String HELP_FLAG = "--help";
    private static final String USAGE = "Запуск: assembler SOURCE.yaml OUTPUT.bin [--test]";

    /** Recognizes the standalone request for command-line help. */
    static boolean wantsHelp(String[] arguments) {
        return arguments.length == HELP_ARGUMENT_COUNT && arguments[SOURCE_INDEX].equals(HELP_FLAG);
    }

    /** Returns the usage message printed by the CLI. */
    static String usage() {
        return USAGE;
    }

    /** Parses two paths and the optional test flag. */
    static AssemblerArguments parse(String[] arguments) {
        List<String> paths = new ArrayList<>();
        boolean testMode = false;
        for (String argument : arguments) {
            if (argument.equals(TEST_FLAG) && !testMode) {
                testMode = true;
            } else if (argument.startsWith("--")) {
                throw new IllegalArgumentException(
                        "Неизвестный или повторный аргумент: " + argument);
            } else {
                paths.add(argument);
            }
        }
        if (paths.size() != PATH_COUNT) {
            throw new IllegalArgumentException(USAGE);
        }
        return new AssemblerArguments(Path.of(paths.get(SOURCE_INDEX)),
                Path.of(paths.get(OUTPUT_INDEX)), testMode);
    }
}
