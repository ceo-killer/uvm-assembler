package uvm;

import java.nio.file.Path;
import java.util.List;
import uvm.TestSupport.TestDirectory;

/** Checks YAML parsing and translations to the four intermediate instructions. */
public final class AssemblyTextTest {
    /** Keeps this executable test class static. */
    private AssemblyTextTest() {
    }

    /** Exercises valid YAML with reordered fields and rejects invalid instructions. */
    public static void main(String[] args) throws Exception {
        checkSpecification();
        try (TestDirectory files = new TestDirectory()) {
            checkYamlSyntax(files);
            checkMalformedInput(files);
            checkOperandRanges(files);
        }
        System.out.println("AssemblyTextTest: OK");
    }

    /** Checks all independent intermediate field values from the assignment. */
    private static void checkSpecification() throws Exception {
        Path fixture = Path.of("examples", "specification.yaml");
        List<Instruction> expected = List.of(
            new Instruction(Operation.LOAD, 787, 15),
            new Instruction(Operation.READ, 6, 9),
            new Instruction(Operation.WRITE, 18, 15),
            new Instruction(Operation.NEG, 29, 1)
        );
        TestSupport.equal(expected, YamlSource.read(fixture), "specification fields");
    }

    /** Checks field order and YAML scalar styles used by the documented language. */
    private static void checkYamlSyntax(TestDirectory files) throws Exception {
        Path fixture = files.write("valid.yaml", """
            ---
            # Decimal operands may be quoted.
            - c: "31"
              op: 'load'
              b: 67108863 # maximum immediate
            ...
            """);
        TestSupport.equal(List.of(new Instruction(Operation.LOAD, 67108863, 31)),
            YamlSource.read(fixture), "reordered YAML fields");
    }

    /** Rejects incomplete, repeated, unknown, and nonnumeric fields. */
    private static void checkMalformedInput(TestDirectory files) throws Exception {
        List<String> invalid = List.of(
            "- op: load\n  b: 5\n",
            "- op: load\n  b: 5\n  b: 6\n  c: 1\n",
            "- op: halt\n  b: 0\n  c: 0\n",
            "- op: load\n  b: abc\n  c: 1\n",
            "- op: read\n  b: 0\n  c: 0\n  other: 1\n"
        );
        for (String yaml : invalid) {
            Path fixture = files.write("invalid.yaml", yaml);
            TestSupport.rejects(() -> YamlSource.read(fixture), "malformed YAML: " + yaml);
        }
    }

    /** Rejects invalid values for immediate, register and memory fields. */
    private static void checkOperandRanges(TestDirectory files) throws Exception {
        List<String> invalid = List.of(
            "- op: load\n  b: 67108864\n  c: 0\n",
            "- op: load\n  b: 1\n  c: 32\n",
            "- op: read\n  b: 32\n  c: 0\n",
            "- op: write\n  b: 0\n  c: 32\n",
            "- op: neg\n  b: 0\n  c: 536870912\n",
            "- op: neg\n  b: -1\n  c: 0\n"
        );
        for (String yaml : invalid) {
            Path fixture = files.write("range.yaml", yaml);
            TestSupport.rejects(() -> YamlSource.read(fixture), "out-of-range fields: " + yaml);
        }
    }
}
