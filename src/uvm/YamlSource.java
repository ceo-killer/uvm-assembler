package uvm;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Reads the block sequence of instructions used by the assembly language. */
public final class YamlSource {
    private static final int FIRST = 0;
    private static final int ONE = 1;
    private static final int TWO = 2;
    private static final int UNSET = -1;
    private static final char NO_QUOTE = '\0';
    private static final char BOM = '\uFEFF';
    private static final Set<String> FIELDS = Set.of("op", "b", "c");
    private static final Pattern DECIMAL = Pattern.compile("[0-9]+");

    /** Prevents construction of this utility class. */
    private YamlSource() {
    }

    /** Reads and validates instructions in source order. */
    public static List<Instruction> read(Path source) throws IOException {
        return new Parser().parse(Files.readAllLines(source));
    }

    /** Represents a source line after removing any YAML comment. */
    private record SourceLine(String body, int indent, int number) {
    }

    /** Parses the narrowing block syntax and keeps source line numbers. */
    private static final class Parser {
        private final List<Instruction> instructions = new ArrayList<>();
        private final Map<String, String> fields = new HashMap<>();
        private int sequenceIndent = UNSET;
        private int fieldIndent = UNSET;
        private int firstLine = UNSET;
        private boolean header;
        private boolean empty;
        private boolean ended;

        /** Parses a single document and finalizes its last instruction. */
        List<Instruction> parse(List<String> lines) {
            for (int index = FIRST; index < lines.size(); index++) {
                String raw = stripBom(lines.get(index), index);
                readLine(sourceLine(raw, index + ONE));
            }
            finishInstruction();
            if (instructions.isEmpty() && !empty) {
                throw new IllegalArgumentException(
                        "Ожидается список команд YAML (пустой список: [])");
            }
            return List.copyOf(instructions);
        }

        /** Routes a source line to a document marker, a list item or a field. */
        private void readLine(SourceLine line) {
            String body = line.body();
            if (body.isEmpty()) {
                return;
            }
            if (ended) {
                throw syntax(line.number(),
                        "после конца документа обнаружены данные");
            }
            switch (body) {
                case "---" -> startDocument(line);
                case "..." -> ended = true;
                case "[]" -> startEmptyList(line);
                default -> readItemOrField(line);
            }
        }

        /** Recognizes one optional document start before any root value. */
        private void startDocument(SourceLine line) {
            if (header || firstLine != UNSET || empty) {
                throw syntax(line.number(), "поддерживается один документ YAML");
            }
            header = true;
        }

        /** Recognizes the YAML spelling of an empty instruction sequence. */
        private void startEmptyList(SourceLine line) {
            if (firstLine != UNSET || empty) {
                throw syntax(line.number(),
                        "[] допускается только как весь список команд");
            }
            empty = true;
        }

        /** Reads the start of an instruction or one of its continuation fields. */
        private void readItemOrField(SourceLine line) {
            if (empty) {
                throw syntax(line.number(), "после пустого списка обнаружены данные");
            }
            String body = line.body();
            if (body.equals("-") || body.startsWith("- ") || body.startsWith("-\t")) {
                startInstruction(line);
            } else {
                if (firstLine == UNSET || line.indent() <= sequenceIndent) {
                    throw syntax(line.number(), "ожидается элемент списка команд с '-'");
                }
                readField(line);
            }
        }

        /** Starts a YAML sequence item, optionally with its first field. */
        private void startInstruction(SourceLine line) {
            if (sequenceIndent != UNSET && line.indent() != sequenceIndent) {
                throw syntax(line.number(), "отступ элемента списка отличается");
            }
            finishInstruction();
            firstLine = line.number();
            sequenceIndent = line.indent();
            fieldIndent = UNSET;
            String afterDash = line.body().substring(ONE);
            String mapping = afterDash.stripLeading();
            if (!mapping.isEmpty()) {
                int indent = line.indent() + ONE + afterDash.length() - mapping.length();
                readField(new SourceLine(mapping, indent, line.number()));
            }
        }

        /** Reads one field of a sequence item and checks indentation and duplicates. */
        private void readField(SourceLine line) {
            if (fieldIndent == UNSET) {
                fieldIndent = line.indent();
            }
            if (line.indent() != fieldIndent) {
                throw syntax(line.number(),
                        "поля одной команды должны иметь одинаковый отступ");
            }
            String body = line.body();
            int colon = body.indexOf(':');
            if (colon == UNSET || !hasValueSeparator(body, colon)) {
                throw syntax(line.number(), "ожидается поле в формате ключ: значение");
            }
            String key = unquote(body.substring(FIRST, colon).strip());
            String value = unquote(body.substring(colon + ONE).strip());
            if (!FIELDS.contains(key)) {
                throw syntax(line.number(), "неизвестное поле " + key);
            }
            if (fields.putIfAbsent(key, value) != null) {
                throw syntax(line.number(), "повторное поле " + key);
            }
        }

        /** Validates and stores the instruction currently being assembled. */
        private void finishInstruction() {
            if (firstLine == UNSET) {
                return;
            }
            if (!fields.keySet().equals(FIELDS)) {
                throw syntax(firstLine, "для команды требуются поля op, b и c");
            }
            try {
                Operation operation = Operation.fromMnemonic(fields.get("op"));
                int b = Math.toIntExact(decimal("B", fields.get("b")));
                long c = decimal("C", fields.get("c"));
                instructions.add(new Instruction(operation, b, c));
                fields.clear();
            } catch (IllegalArgumentException | ArithmeticException error) {
                throw syntax(firstLine, error.getMessage());
            }
        }
    }

    /** Strips an optional UTF-8 byte order mark from the first line. */
    private static String stripBom(String raw, int index) {
        if (index == FIRST && !raw.isEmpty() && raw.charAt(FIRST) == BOM) {
            return raw.substring(ONE);
        }
        return raw;
    }

    /** Separates a line's indentation and content, rejecting indentation tabs. */
    private static SourceLine sourceLine(String raw, int number) {
        String uncommented = removeComment(raw);
        String body = uncommented.stripLeading();
        int indent = uncommented.length() - body.length();
        if (!body.isEmpty() && uncommented.substring(FIRST, indent).contains("\t")) {
            throw syntax(number, "табуляция в отступе недопустима");
        }
        return new SourceLine(body.stripTrailing(), indent, number);
    }

    /** Removes a comment outside quoted scalars. */
    private static String removeComment(String raw) {
        char quote = NO_QUOTE;
        for (int index = FIRST; index < raw.length(); index++) {
            char current = raw.charAt(index);
            if (current == quote) {
                quote = NO_QUOTE;
            } else if (quote == NO_QUOTE && isQuote(current)) {
                quote = current;
            } else if (quote == NO_QUOTE && current == '#' && beginsComment(raw, index)) {
                return raw.substring(FIRST, index);
            }
        }
        return raw;
    }

    /** Recognizes the simple single- or double-quoted scalars of this syntax. */
    private static boolean isQuote(char character) {
        return character == '\'' || character == '"';
    }

    /** Checks whether a hash mark is separated from a plain scalar. */
    private static boolean beginsComment(String raw, int index) {
        return index == FIRST || Character.isWhitespace(raw.charAt(index - ONE));
    }

    /** Removes paired quotes from a simple scalar. */
    private static String unquote(String text) {
        if (text.length() >= TWO && isQuote(text.charAt(FIRST))
                && text.charAt(FIRST) == text.charAt(text.length() - ONE)) {
            return text.substring(ONE, text.length() - ONE);
        }
        return text;
    }

    /** Requires YAML separation after the colon preceding the field value. */
    private static boolean hasValueSeparator(String body, int colon) {
        int next = colon + ONE;
        return next == body.length() || Character.isWhitespace(body.charAt(next));
    }

    /** Parses one decimal field or raises an error with the field name. */
    private static long decimal(String field, String text) {
        if (!DECIMAL.matcher(text).matches()) {
            throw new IllegalArgumentException(
                    field + ": требуется неотрицательное десятичное число");
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(field + ": слишком большое число", error);
        }
    }

    /** Adds the source line number to a syntax diagnostic. */
    private static IllegalArgumentException syntax(int line, String message) {
        return new IllegalArgumentException("Строка " + line + ": " + message);
    }
}
