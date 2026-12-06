package uvm;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import uvm.TestSupport.CommandResult;
import uvm.TestSupport.TestDirectory;

/** Checks memory copy, register aliasing and failed runs. */
public final class MemoryCopyTest {
    private static final String EXISTING_DATA = "previous result\n";
    private static final int MAX_ADDRESS = 536870911;

    /** Keeps this executable test class static. */
    private MemoryCopyTest() {
    }

    /** Runs the stage-three demonstration and memory edge cases. */
    public static void main(String[] args) throws Exception {
        try (TestDirectory files = new TestDirectory()) {
            VmTestSupport.example(files, "copy-array.yaml", 16, 12, 0, 4096, 23, 12, 0, 4096, 23);
            checkReadAlias(files);
            checkLastAddress(files);
            checkFailedExecution(files);
            checkInvalidRanges(files);
        }
        System.out.println("MemoryCopyTest: OK");
    }

    /** A READ into its own address register uses that register's old value. */
    private static void checkReadAlias(TestDirectory files) throws Exception {
        List<Instruction> program = List.of(
            new Instruction(Operation.LOAD, 30, 0),
            new Instruction(Operation.LOAD, 77, 1),
            new Instruction(Operation.WRITE, 0, 1),
            new Instruction(Operation.READ, 0, 0),
            new Instruction(Operation.LOAD, 32, 2),
            new Instruction(Operation.WRITE, 2, 0)
        );
        VmTestSupport.program(files, program, 30, 77, 0, 77);
    }

    /** An uninitialized cell at the maximum valid address reads as zero. */
    private static void checkLastAddress(TestDirectory files) throws Exception {
        VmTestSupport.program(files, List.of(new Instruction(Operation.LOAD, 0, 0)), MAX_ADDRESS, 0);
    }

    /** A bad opcode or truncated command must leave any existing dump intact. */
    private static void checkFailedExecution(TestDirectory files) throws Exception {
        Path dump = files.write("memory.csv", EXISTING_DATA);
        for (String invalid : List.of("ff0000000000", "05000000000016")) {
            Path input = Files.write(files.file("broken.bin"), HexFormat.of().parseHex(invalid));
            CommandResult result = VmTestSupport.run(input, dump, 0, 4);
            TestSupport.require(result.status() != VmTestSupport.SUCCESS, "bad binary was accepted: " + invalid);
            TestSupport.equal(EXISTING_DATA, Files.readString(dump), "failed execution modified dump");
        }
    }

    /** Rejects a reversed range and an address above the valid limit. */
    private static void checkInvalidRanges(TestDirectory files) throws Exception {
        Path input = Files.write(files.file("program.bin"),
            MachineCode.encode(List.of(new Instruction(Operation.LOAD, 0, 0))));
        Path dump = files.write("memory.csv", EXISTING_DATA);
        CommandResult reversed = VmTestSupport.run(input, dump, 4, 0);
        CommandResult tooHigh = VmTestSupport.run(input, dump, MAX_ADDRESS, MAX_ADDRESS + 1);
        TestSupport.require(reversed.status() != VmTestSupport.SUCCESS, "reversed range was accepted");
        TestSupport.require(tooHigh.status() != VmTestSupport.SUCCESS, "range above maximum was accepted");
        TestSupport.equal(EXISTING_DATA, Files.readString(dump), "invalid range modified dump");
    }
}
