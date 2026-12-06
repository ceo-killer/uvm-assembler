package uvm;

import java.util.Locale;

/** Operation codes and field sizes of the teaching machine. */
public enum Operation {
    LOAD(5, 26, 5),
    READ(22, 5, 5),
    WRITE(216, 5, 5),
    NEG(203, 5, 29);

    private final int opcode;
    private final int bWidth;
    private final int cWidth;

    /** Stores the operation code and operand field widths in bits. */
    Operation(int opcode, int bWidth, int cWidth) {
        this.opcode = opcode;
        this.bWidth = bWidth;
        this.cWidth = cWidth;
    }

    /** Returns the unsigned value of field A. */
    public int opcode() {
        return opcode;
    }

    /** Returns the number of bits reserved for field B. */
    public int bWidth() {
        return bWidth;
    }

    /** Returns the number of bits reserved for field C. */
    public int cWidth() {
        return cWidth;
    }

    /** Finds the operation corresponding to a case-insensitive mnemonic. */
    public static Operation fromMnemonic(String mnemonic) {
        try {
            return valueOf(mnemonic.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException error) {
            throw new IllegalArgumentException("Неизвестная команда: " + mnemonic, error);
        }
    }

    /** Finds the operation corresponding to field A. */
    public static Operation fromOpcode(int opcode) {
        for (Operation operation : values()) {
            if (operation.opcode == opcode) {
                return operation;
            }
        }
        throw new IllegalArgumentException("Неизвестный код операции: " + opcode);
    }
}
