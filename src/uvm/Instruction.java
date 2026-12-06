package uvm;

import java.util.Objects;

/** One instruction in the assembler's intermediate representation. */
public record Instruction(Operation operation, int b, long c) {
    private static final long MIN_UNSIGNED = 0L;

    /** Creates an instruction whose operands fit its machine fields. */
    public Instruction {
        Objects.requireNonNull(operation, "operation");
        checkField("B", b, operation.bWidth());
        checkField("C", c, operation.cWidth());
    }

    /** Rejects values outside the range of an unsigned field. */
    private static void checkField(String name, long value, int width) {
        long maximum = (1L << width) - 1L;
        if (value < MIN_UNSIGNED || value > maximum) {
            throw new IllegalArgumentException(name + ": требуется число от 0 до " + maximum);
        }
    }

    /** Formats the fields as in the specification's examples. */
    public String formatFields() {
        return "A=" + operation.opcode() + ", B=" + b + ", C=" + c;
    }
}
