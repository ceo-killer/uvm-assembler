package uvm;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Executes instructions with isolated registers and data memory. */
final class VirtualMachine {
    private static final int FIRST_ADDRESS = 0;
    private static final int ADDRESS_BITS = 29;
    private static final int MEMORY_SIZE = 1 << ADDRESS_BITS;
    private static final int REGISTER_BITS = 5;
    private static final int REGISTER_COUNT = 1 << REGISTER_BITS;
    private static final int FIRST_BYTE = 0;
    private static final int END_OF_PROGRAM = 0;
    private static final long INITIAL_VALUE = 0L;

    private final long[] registers = new long[REGISTER_COUNT];
    private final Map<Integer, Long> memory = new HashMap<>();

    /** Reads one complete machine instruction at a time through the end of the stream. */
    void execute(InputStream program) throws IOException {
        byte[] bytes = new byte[MachineCode.INSTRUCTION_BYTES];
        long position = 1L;
        while (true) {
            int length = program.readNBytes(bytes, FIRST_BYTE, bytes.length);
            if (length == END_OF_PROGRAM) {
                return;
            }
            if (length != bytes.length) {
                throw new IllegalArgumentException("Команда " + position + ": неполные данные");
            }
            step(bytes, position);
            position++;
        }
    }

    /** Decodes and executes an instruction, adding its position to any diagnostic. */
    private void step(byte[] bytes, long position) {
        try {
            perform(MachineCode.decode(bytes, FIRST_BYTE));
        } catch (IllegalArgumentException error) {
            throw new IllegalArgumentException("Команда " + position + ": " + error.getMessage(), error);
        }
    }

    /** Applies a decoded instruction to the register file and data memory. */
    private void perform(Instruction instruction) {
        int b = instruction.b();
        long c = instruction.c();
        switch (instruction.operation()) {
            case LOAD -> registers[(int) c] = b;
            case READ -> registers[b] = read(registers[(int) c]);
            case WRITE -> write(registers[b], registers[(int) c]);
            case NEG -> throw new IllegalArgumentException(
                    "Унарный минус доступен с четвёртого этапа");
        }
    }

    /** Validates an address before accessing data memory. */
    static int address(long value) {
        if (value < FIRST_ADDRESS || value >= MEMORY_SIZE) {
            throw new IllegalArgumentException("Адрес вне диапазона памяти: " + value);
        }
        return (int) value;
    }

    /** Reads the addressed cell, returning zero for cells without a stored value. */
    long read(long value) {
        return memory.getOrDefault(address(value), INITIAL_VALUE);
    }

    /** Writes a value to the addressed cell without storing default values. */
    private void write(long value, long data) {
        int index = address(value);
        if (data == INITIAL_VALUE) {
            memory.remove(index);
        } else {
            memory.put(index, data);
        }
    }
}
