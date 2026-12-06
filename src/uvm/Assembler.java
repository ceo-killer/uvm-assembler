package uvm;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/** Command-line entry point for translating YAML into machine code. */
public final class Assembler {
    private static final int SUCCESS = 0;
    private static final int FAILURE = 1;
    private static final int FIRST_BYTE = 0;

    /** Prevents construction of this command-line class. */
    private Assembler() {
    }

    /** Executes the assembler and returns its status to the system. */
    public static void main(String[] arguments) {
        System.exit(run(arguments));
    }

    /** Assembles a source program, saves machine code and displays requested details. */
    static int run(String[] arguments) {
        if (AssemblerArguments.wantsHelp(arguments)) {
            System.out.println(AssemblerArguments.usage());
            return SUCCESS;
        }
        try {
            assemble(AssemblerArguments.parse(arguments));
            return SUCCESS;
        } catch (IOException | IllegalArgumentException | ArithmeticException error) {
            System.err.println("Ошибка: " + error.getMessage());
            return FAILURE;
        }
    }

    /** Validates and writes the binary before reporting successful assembly. */
    private static void assemble(AssemblerArguments options) throws IOException {
        Path output = options.output().toAbsolutePath().normalize();
        if (Files.exists(output) && Files.isSameFile(options.source(), output)) {
            throw new IllegalArgumentException(
                    "Входной и выходной файлы должны различаться");
        }
        List<Instruction> instructions = YamlSource.read(options.source());
        byte[] binary = MachineCode.encode(instructions);
        writeBinary(output, binary);
        System.out.println("Ассемблировано команд: " + instructions.size());
        if (options.testMode()) {
            for (int offset = FIRST_BYTE; offset < binary.length; offset += MachineCode.INSTRUCTION_BYTES) {
                System.out.println(MachineCode.formatInstruction(binary, offset));
            }
        }
    }

    /** Writes a temporary sibling file and replaces the destination only after writing it. */
    private static void writeBinary(Path output, byte[] binary) throws IOException {
        Path parent = output.getParent();
        if (parent == null || Files.isDirectory(output)) {
            throw new IllegalArgumentException(
                    "Ожидается путь к выходному файлу: " + output);
        }
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, ".assembly-", ".tmp");
        try {
            Files.write(temporary, binary);
            replaceBinary(temporary, output);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** Uses an atomic rename when supported by the destination file system. */
    private static void replaceBinary(Path temporary, Path output) throws IOException {
        try {
            Files.move(temporary, output, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException error) {
            Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
