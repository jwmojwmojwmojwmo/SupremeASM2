package ir.src.main.compiler.types;

public sealed interface Instruction {
    // declare (variable_name) size (int)
    // e.g. declare x size 4;
    record Declaration(String variableName, int size) implements Instruction {
    }

    // (target_internal) cst (value)
    // e.g. __internal_t0 cst 50;
    record ConstantAssignment(String targetVariableName, int value) implements Instruction {
    }

    // (target_internal) mov (source_internal)
    // e.g. __internal_t1 mov __internal_t0;
    record Move(String targetVariableName, String sourceVariableName) implements Instruction {
    }

    // (target_internal) addr (symbol){+|- (int)} — symbols only, never internals
    // e.g. __internal_t0 addr buf+8;
    record AddressOf(String targetVariableName, String symbolName, int offset) implements Instruction {
    }

    // (target_internal) ld{1|4} (memop)
    // e.g. __internal_t0 ld4 x+4;
    // e.g. __internal_t2 ld1 __internal_t0+__internal_t1;
    record Load(String targetVariableName, MemOp source, int size) implements Instruction {
    }

    // (memop) st{1|4} (value_internal)
    // e.g. x st4 __internal_t0;
    // e.g. __internal_t0+__internal_t1 st1 __internal_t2;
    record Store(MemOp target, String valueVariableName, int size) implements Instruction {
    }

    // halt
    record Halt() implements Instruction {
    }
}