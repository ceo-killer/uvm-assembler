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
            System.out.println("Команда: assemble SOURCE OUTPUT [--test]");
            return;
        }
        if ("assemble".equals(args[0])) {
            Assembler.main(Arrays.copyOfRange(args, 1, args.length));
            return;
        }
        System.err.println("Ошибка: неизвестная команда " + args[0]);
        System.exit(1);
    }
}
