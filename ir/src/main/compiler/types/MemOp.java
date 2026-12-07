package ir.src.main.compiler.types;

public sealed interface MemOp {
    // (name){+|- (int)} — name is a symbol (frame-relative) or internal (indirect)
    // e.g. x, x+4, buf-2, __internal_t0, __internal_t0+8
    record Direct(String name, int offset) implements MemOp {
    }

    // (internal)+(internal) — base address + index, ASM's register-indexed mode
    // e.g. __internal_t0+__internal_t1
    record Indexed(String base, String index) implements MemOp {
    }
}