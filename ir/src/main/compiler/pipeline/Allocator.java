package ir.src.main.compiler.pipeline;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ir.src.main.compiler.types.Instruction;

// Class to analyse SupremeIR source code and allocate memory for variables and instructions, deciding where internal variables will be at every instruction, etc.
// This point of this class is so that CodeGen can emit code using the result from Allocator and Parser without any thinking
public class Allocator {
    // regNum : isFree?
    private Map<Integer, Boolean> regs;
    // stackOffset : isFree?
    private Map<Integer, Boolean> stackSlots;
    // tempVarName : [isReg?, regNum | stackOffset]
    private Map<String, int[]> locations;

    public void allocate(List<Instruction> program) {
        regs = new HashMap<>();
        for (int i = 4; i <= 9; i++) {
            regs.put(i, true);
        }
        // before iterating, we need to generate a list of when each temp variable goes out of scope so we know if something is safe to free
        for (Instruction i : program) {
            // check our list and mark any regs/stack slots as free as needed
            switch (i) {
            case Instruction.ConstantAssignment c -> {
                // temp cst (int)
                // allocate a register for the temp variable
            }
            case Instruction.AddressOf a -> {
                // temp addr (identifier)
                // allocate a register for the temp variable
            }
            case Instruction.Move m -> {
                // temp mov temp
                // allocate a register for both temp variables
            }
            case Instruction.Load l -> {
                // temp ld{1|4} (memop)
                // allocate a register for the temp variable
                // maybe allocate a register for the memop if it's an internal variable
            }
            case Instruction.Store s -> {
                // (memop) st{1|4} temp
                // maybe allocate a register for the memop if it's an internal variable
                // allocate a register for the temp variable
            }
            case Instruction.Declaration _,Instruction.Halt _ -> {
            }

            default -> throw new IllegalStateException("Unexpected value: " + i);
            }
        }
    }

    private void allocate(String tempVar) {
        // find a free register and mark it as used
        // if no free reg is found, spill one existing reg to stack based on farthest next use (minimizing memory to register moves)
    }
}
