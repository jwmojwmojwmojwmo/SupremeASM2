package ir.src.main.compiler.pipeline;

import java.util.ArrayList;
import java.util.List;

import ir.src.main.compiler.types.Instruction;
import ir.src.main.compiler.types.MemOp;
import ir.src.main.exceptions.BadParseException;

// Class to parse SupremeIR source code into a list of Instruction objects
public class Parser {

    public List<Instruction> parse(String sourceCode) {
        List<Instruction> out = new ArrayList<>();
        String[] lines = sourceCode.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            int ln = i + 1;
            String line = stripComment(lines[i]).trim();
            if (line.isEmpty()) continue;
            if (!line.endsWith(";"))
                throw new BadParseException("expected ';'", ln);
            String[] parts = line.substring(0, line.length() - 1).trim().split("\\s+");
            out.add(parseStatement(parts, ln));
        }
        return out;
    }

    private String stripComment(String line) {
        int idx = line.indexOf("//");
        return idx < 0 ? line : line.substring(0, idx);
    }

    private Instruction parseStatement(String[] parts, int ln) {
        if (parts[0].equalsIgnoreCase("declare")) return parseDeclare(parts, ln);
        if (parts[0].equalsIgnoreCase("halt")) {
            requireLength(parts, 1, ln);
            return new Instruction.Halt();
        }
        if (parts.length < 2)
            throw new BadParseException("invalid instruction: " + parts[0], ln);
        return switch (parts[1].toLowerCase()) {
            case "cst"        -> parseCst(parts, ln);
            case "mov"        -> parseMov(parts, ln);
            case "addr"       -> parseAddr(parts, ln);
            case "ld1", "ld4" -> parseLoad(parts, ln, parts[1].charAt(2) - '0');
            case "st1", "st4" -> parseStore(parts, ln, parts[1].charAt(2) - '0');
            default -> throw new BadParseException("unknown mnemonic: " + parts[1], ln);
        };
    }

    private Instruction parseDeclare(String[] parts, int ln) {
        requireLength(parts, 4, ln);
        if (!parts[2].equalsIgnoreCase("size"))
            throw new BadParseException("expected 'size'", ln);
        requireSymbol(parts[1], ln);
        long size = parseNumber(parts[3], ln);
        if (size < 1) throw new BadParseException("size must be at least 1", ln);
        return new Instruction.Declaration(parts[1], (int) size);
    }

    private Instruction parseCst(String[] parts, int ln) {
        requireLength(parts, 3, ln);
        requireInternal(parts[0], ln);
        long v = parseNumber(parts[2], ln);
        if (v < -2147483648L || v > 4294967295L)
            throw new BadParseException("constant does not fit 32-bit: " + parts[2], ln);
        return new Instruction.ConstantAssignment(parts[0], (int) v);
    }

    private Instruction parseMov(String[] parts, int ln) {
        requireLength(parts, 3, ln);
        requireInternal(parts[0], ln);
        requireInternal(parts[2], ln);
        return new Instruction.Move(parts[0], parts[2]);
    }

    private Instruction parseAddr(String[] parts, int ln) {
        requireLength(parts, 3, ln);
        requireInternal(parts[0], ln);
        if (!(parseMemOp(parts[2], ln) instanceof MemOp.Direct d) || isInternal(d.name()))
            throw new BadParseException("addr requires a symbol", ln);
        return new Instruction.AddressOf(parts[0], d.name(), d.offset());
    }

    private Instruction parseLoad(String[] parts, int ln, int size) {
        requireLength(parts, 3, ln);
        requireInternal(parts[0], ln);
        return new Instruction.Load(parts[0], parseMemOp(parts[2], ln), size);
    }

    private Instruction parseStore(String[] parts, int ln, int size) {
        requireLength(parts, 3, ln);
        requireInternal(parts[2], ln);
        return new Instruction.Store(parseMemOp(parts[0], ln), parts[2], size);
    }

    private MemOp parseMemOp(String tok, int ln) {
        int plus = tok.indexOf('+');
        int minus = tok.indexOf('-');
        if (plus >= 0) {
            String left = tok.substring(0, plus), right = tok.substring(plus + 1);
            if (isIdentifier(right)) {
                requireInternal(left, ln);   // also rejects symbol+internal, per spec
                requireInternal(right, ln);
                return new MemOp.Indexed(left, right);
            }
            return new MemOp.Direct(left, (int) parseNumber(right, ln));
        }
        if (minus >= 0)
            return new MemOp.Direct(tok.substring(0, minus),
                    (int) -parseNumber(tok.substring(minus + 1), ln));
        return new MemOp.Direct(tok, 0);
    }

    private long parseNumber(String tok, int ln) {
        try { return Long.decode(tok); }          // decimal + 0x
        catch (NumberFormatException e) { throw new BadParseException("invalid number: " + tok, ln); }
    }

    private static boolean isInternal(String s) { return s.startsWith("__internal"); }

    private static boolean isIdentifier(String s) {
        return !s.isEmpty() && (Character.isLetter(s.charAt(0)) || s.charAt(0) == '_');
    }
    private void requireInternal(String s, int ln) {
        if (!isInternal(s)) throw new BadParseException("expected internal: " + s, ln);
    }
    private void requireSymbol(String s, int ln) {
        if (isInternal(s)) throw new BadParseException("reserved prefix '__internal': " + s, ln);
    }
    private void requireLength(String[] parts, int n, int ln) {
        if (parts.length != n) throw new BadParseException("wrong operand count", ln);
    }
}