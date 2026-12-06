package uvm;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import uvm.TestSupport.CommandResult;
import uvm.TestSupport.TestDirectory;

/** Checks exact instruction bytes and malformed machine code. */
public final class MachineCodeTest {
    private static final int SUCCESS = 0;
    private static final HexFormat HEX = HexFormat.of();
    private static final String SPECIFICATION_BYTES = "051303003c00162601000000d8f201000000cb3d00000000";

    /** Keeps this executable test class static. */
    private MachineCodeTest() {
    }

    /** Checks the assignment vectors, field boundaries, and assembler output. */
    public static void main(String[] args) throws Exception {
        checkSpecifiedBytes();
        checkMaximumValues();
        checkInvalidBytes();
        try (TestDirectory files = new TestDirectory()) {
            checkAssembler(files);
        }
        System.out.println("MachineCodeTest: OK");
    }

    /** Checks the exact bytes for each YAML instruction from the assignment. */
    private static void checkSpecifiedBytes() throws Exception {
        List<Instruction> instructions = YamlSource.read(Path.of("examples", "specification.yaml"));
        byte[] binary = MachineCode.encode(instructions);
        TestSupport.equal(SPECIFICATION_BYTES, HEX.formatHex(binary), "machine-code bytes");
        for (int index = 0; index < instructions.size(); index++) {
            TestSupport.equal(instructions.get(index),
                MachineCode.decode(binary, index * MachineCode.INSTRUCTION_BYTES), "decoded instruction");
        }
    }

    /** Checks values whose bit fields reach every upper boundary. */
    private static void checkMaximumValues() {
        List<Instruction> instructions = List.of(
            new Instruction(Operation.LOAD, 67108863, 31),
            new Instruction(Operation.READ, 31, 31),
            new Instruction(Operation.WRITE, 31, 31),
            new Instruction(Operation.NEG, 31, 536870911)
        );
        byte[] binary = MachineCode.encode(instructions);
        TestSupport.equal("05ffffff7f0016ff03000000d8ff03000000cbffffffff03",
            HEX.formatHex(binary), "maximum field encodings");
        for (int index = 0; index < instructions.size(); index++) {
            TestSupport.equal(instructions.get(index),
                MachineCode.decode(binary, index * MachineCode.INSTRUCTION_BYTES), "decoded boundary");
        }
    }

    /** Rejects unknown opcodes, nonzero padding and incomplete commands. */
    private static void checkInvalidBytes() throws Exception {
        for (String invalid : List.of("ff0000000000", "050000000080", "0500")) {
            TestSupport.rejects(() -> MachineCode.decode(HEX.parseHex(invalid), 0), "invalid machine code " + invalid);
        }
    }

    /** Checks the assembler file, instruction count and byte display in test mode. */
    private static void checkAssembler(TestDirectory files) throws Exception {
        Path output = files.file("program.bin");
        CommandResult result = TestSupport.invoke(Assembler.class, Path.of("examples", "specification.yaml").toString(),
            output.toString(), "--test");
        TestSupport.equal(SUCCESS, result.status(), "assembler: " + result.output());
        TestSupport.equal(SPECIFICATION_BYTES, HEX.formatHex(Files.readAllBytes(output)), "assembler binary file");
        TestSupport.require(result.output().lines().anyMatch(line -> line.strip().endsWith(": 4")),
            "assembler did not print the instruction count");
        for (String row : List.of("0x05, 0x13, 0x03, 0x00, 0x3C, 0x00", "0x16, 0x26, 0x01, 0x00, 0x00, 0x00",
            "0xD8, 0xF2, 0x01, 0x00, 0x00, 0x00", "0xCB, 0x3D, 0x00, 0x00, 0x00, 0x00")) {
            TestSupport.require(result.output().contains(row), "assembler did not print: " + row);
        }
    }
}
