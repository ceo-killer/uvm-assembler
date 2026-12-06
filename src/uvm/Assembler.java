package uvm;

import java.io.IOException;
import java.util.List;

/** Command-line entry point for the intermediate representation stage. */
public final class Assembler {
    private static final int SUCCESS = 0;
    private static final int FAILURE = 1;

    /** Prevents construction of this command-line class. */
    private Assembler() {
    }

    /** Executes the assembler and returns its status to the system. */
    public static void main(String[] arguments) {
        System.exit(run(arguments));
    }

    /** Translates the YAML source into fields and optionally prints them. */
    static int run(String[] arguments) {
        if (AssemblerArguments.wantsHelp(arguments)) {
            System.out.println(AssemblerArguments.usage());
            return SUCCESS;
        }
        try {
            AssemblerArguments options = AssemblerArguments.parse(arguments);
            List<Instruction> instructions = YamlSource.read(options.source());
            if (options.testMode()) {
                for (Instruction instruction : instructions) {
                    System.out.println(instruction.formatFields());
                }
            }
            return SUCCESS;
        } catch (IOException | IllegalArgumentException error) {
            System.err.println("Ошибка: " + error.getMessage());
            return FAILURE;
        }
    }
}
