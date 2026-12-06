package uvm;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Streams a selected region of data memory to a CSV file. */
final class CsvDump {
    /** Prevents construction of a file-writing utility. */
    private CsvDump() {
    }

    /** Writes a temporary dump beside the destination before replacing it. */
    static void write(Path destination, VirtualMachine machine, int start, int end) throws IOException {
        Path directory = destination.getParent();
        if (directory == null || Files.isDirectory(destination)) {
            throw new IOException("Ожидался путь к файлу дампа: " + destination);
        }
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "dump-", ".tmp");
        try {
            writeRows(temporary, machine, start, end);
            publish(temporary, destination);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** Includes the two endpoints and writes each address in increasing order. */
    private static void writeRows(Path path, VirtualMachine machine, int start, int end) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            writer.write("address,value\n");
            for (int address = start; address <= end; address++) {
                writer.write(Integer.toString(address));
                writer.write(',');
                writer.write(Long.toString(machine.read(address)));
                writer.write('\n');
            }
        }
    }

    /** Publishes a completed dump with an atomic rename where available. */
    private static void publish(Path temporary, Path destination) throws IOException {
        try {
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException error) {
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
