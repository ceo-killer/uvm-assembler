package uvm;

import java.util.Arrays;

/** Диспетчер команд проекта. */
public final class Main {
    private static final int EMPTY_ARGUMENTS = 0;

    /** Запрещает создание объекта диспетчера. */
    private Main() {
    }

    /** Выбирает команду по первому аргументу. */
    public static void main(String[] args) {
        if (args.length == EMPTY_ARGUMENTS || args[0].equals("--help")) {
            System.out.println("Команды: assemble SOURCE OUTPUT [--test]");
            System.out.println("         interpret INPUT DUMP START END");
            return;
        }
        String[] options = Arrays.copyOfRange(args, 1, args.length);
        switch (args[0]) {
            case "assemble" -> Assembler.main(options);
            case "interpret" -> Interpreter.main(options);
            default -> {
                System.err.println("Ошибка: неизвестная команда " + args[0]);
                System.exit(1);
            }
        }
    }
}
