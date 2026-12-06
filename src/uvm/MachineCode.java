package uvm;

import java.util.HexFormat;
import java.util.List;

/** Packs and unpacks fixed-width little-endian machine instructions. */
public final class MachineCode {
    /** Size of one instruction in the machine program. */
    public static final int INSTRUCTION_BYTES = 6;

    private static final int BYTE_BITS = Byte.SIZE;
    private static final int FIRST_BYTE = 0;
    private static final long BYTE_MASK = 0xFFL;
    private static final long NO_RESERVED_BITS = 0L;
    private static final HexFormat HEX = HexFormat.ofDelimiter(", ").withPrefix("0x").withUpperCase();

    /** Prevents construction of this utility class. */
    private MachineCode() {
    }

    /** Encodes the instructions in source order. */
    public static byte[] encode(List<Instruction> instructions) {
        byte[] binary = new byte[Math.multiplyExact(instructions.size(), INSTRUCTION_BYTES)];
        int offset = FIRST_BYTE;
        for (Instruction instruction : instructions) {
            writeInstruction(binary, offset, instruction);
            offset += INSTRUCTION_BYTES;
        }
        return binary;
    }

    /** Writes the fields of one instruction to six consecutive bytes. */
    private static void writeInstruction(byte[] binary, int offset, Instruction instruction) {
        Operation operation = instruction.operation();
        int cShift = BYTE_BITS + operation.bWidth();
        long word = operation.opcode() | ((long) instruction.b() << BYTE_BITS) | (instruction.c() << cShift);
        for (int index = FIRST_BYTE; index < INSTRUCTION_BYTES; index++) {
            binary[offset + index] = (byte) (word >>> (index * BYTE_BITS));
        }
    }

    /** Reads one instruction and checks any unused high bits. */
    public static Instruction decode(byte[] binary, int offset) {
        long word = readInstruction(binary, offset);
        Operation operation = Operation.fromOpcode((int) (word & BYTE_MASK));
        int cShift = BYTE_BITS + operation.bWidth();
        if (word >>> (cShift + operation.cWidth()) != NO_RESERVED_BITS) {
            throw new IllegalArgumentException("Ненулевые биты вне полей команды");
        }
        int b = (int) field(word, BYTE_BITS, operation.bWidth());
        long c = field(word, cShift, operation.cWidth());
        return new Instruction(operation, b, c);
    }

    /** Reconstructs an unsigned 48-bit word from six little-endian bytes. */
    private static long readInstruction(byte[] binary, int offset) {
        if (offset < FIRST_BYTE || offset > binary.length - INSTRUCTION_BYTES) {
            throw new IllegalArgumentException("Неполная команда по смещению " + offset);
        }
        long word = 0L;
        for (int index = FIRST_BYTE; index < INSTRUCTION_BYTES; index++) {
            word |= (long) Byte.toUnsignedInt(binary[offset + index]) << (index * BYTE_BITS);
        }
        return word;
    }

    /** Extracts an unsigned field from the packed instruction. */
    private static long field(long word, int shift, int width) {
        return (word >>> shift) & ((1L << width) - 1L);
    }

    /** Formats one instruction as six comma-separated hexadecimal bytes. */
    public static String formatInstruction(byte[] binary, int offset) {
        return HEX.formatHex(binary, offset, offset + INSTRUCTION_BYTES);
    }
}
