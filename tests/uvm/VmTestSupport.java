package uvm;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import uvm.TestSupport.CommandResult;
import uvm.TestSupport.TestDirectory;

/** Shared helpers for testing the staged interpreter through its CLI. */
final class VmTestSupport {
    static final int SUCCESS = 0;
    private static final String HEADER = "address,value";

    /** Keeps this helper class static. */
    private VmTestSupport() {
    }

    /** Assembles a real example and checks the interpreter dump against an independent oracle. */
    static void example(TestDirectory files, String name, int firstAddress, long... values) throws Exception {
        Path input = files.file("program.bin");
        CommandResult assembly = TestSupport.invoke(Assembler.class, Path.of("examples", name).toString(),
            input.toString());
        TestSupport.equal(SUCCESS, assembly.status(), name + " assembly: " + assembly.output());
        checkDump(files, input, firstAddress, values);
    }

    /** Runs the interpreter on an encoded program and verifies each CSV row. */
    static void program(TestDirectory files, List<Instruction> instructions, int firstAddress, long... values)
        throws Exception {
        Path input = Files.write(files.file("program.bin"), MachineCode.encode(instructions));
        checkDump(files, input, firstAddress, values);
    }

    /** Checks the inclusive bounds and contents of a successful dump. */
    private static void checkDump(TestDirectory files, Path input, int firstAddress, long[] values) throws Exception {
        List<String> expected = new ArrayList<>();
        expected.add(HEADER);
        for (int index = 0; index < values.length; index++) {
            expected.add((firstAddress + index) + "," + values[index]);
        }
        Path dump = files.file("memory.csv");
        int lastAddress = firstAddress + values.length - 1;
        CommandResult execution = run(input, dump, firstAddress, lastAddress);
        TestSupport.equal(SUCCESS, execution.status(), "interpreter: " + execution.output());
        TestSupport.equal(expected, Files.readAllLines(dump), "memory dump");
    }

    /** Runs the interpreter with inclusive decimal dump bounds. */
    static CommandResult run(Path input, Path dump, int firstAddress, int lastAddress) throws Exception {
        return TestSupport.invoke(Interpreter.class, input.toString(), dump.toString(),
            Integer.toString(firstAddress), Integer.toString(lastAddress));
    }
}
