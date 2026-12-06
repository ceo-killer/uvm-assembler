package uvm;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import uvm.TestSupport.CommandResult;
import uvm.TestSupport.TestDirectory;

/** Checks signed unary arithmetic and its direct and indirect addresses. */
public final class ArithmeticTest {
    private static final int MAX_ADDRESS = 536870911;

    /** Keeps this executable test class static. */
    private ArithmeticTest() {
    }

    /** Runs the arithmetic example and tests the largest direct address. */
    public static void main(String[] args) throws Exception {
        try (TestDirectory files = new TestDirectory()) {
            VmTestSupport.example(files, "unary-minus.yaml", 40, 91, -64, 0, -91, 64, 0);
            checkDirectAddress(files);
            checkNegativeAddress(files);
        }
        System.out.println("ArithmeticTest: OK");
    }

    /** A high direct source address may be read without indexing a register or allocating all memory. */
    private static void checkDirectAddress(TestDirectory files) throws Exception {
        List<Instruction> program = List.of(
            new Instruction(Operation.LOAD, 1000, 1),
            new Instruction(Operation.LOAD, 7, 2),
            new Instruction(Operation.WRITE, 1, 2),
            new Instruction(Operation.NEG, 1, MAX_ADDRESS)
        );
        VmTestSupport.program(files, program, 1000, 0);
    }

    /** Signed data may stay in memory, but it cannot be used as a negative address. */
    private static void checkNegativeAddress(TestDirectory files) throws Exception {
        List<Instruction> program = List.of(
            new Instruction(Operation.LOAD, 10, 0),
            new Instruction(Operation.LOAD, 7, 1),
            new Instruction(Operation.WRITE, 0, 1),
            new Instruction(Operation.NEG, 0, 10),
            new Instruction(Operation.READ, 2, 0),
            new Instruction(Operation.WRITE, 2, 1)
        );
        Path input = Files.write(files.file("program.bin"), MachineCode.encode(program));
        Path dump = files.file("negative.csv");
        CommandResult result = VmTestSupport.run(input, dump, 10, 10);
        TestSupport.require(result.status() != VmTestSupport.SUCCESS, "negative address was accepted");
        TestSupport.require(Files.notExists(dump), "interpreter wrote a dump after a failing command");
    }
}
