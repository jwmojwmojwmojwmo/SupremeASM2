package ir.src.main;

import java.util.List;

import ir.src.main.compiler.pipeline.Parser;
import ir.src.main.compiler.types.Instruction;

public class IRCompiler {
    int compilerVersion;
    Parser parser;
    boolean verbose;
    boolean optimized;

    public IRCompiler(int version, boolean verbose, boolean optimized) {
        compilerVersion = version;
        this.verbose = verbose;
        this.optimized = optimized;
        parser = new Parser();
    }

    public boolean compile(String sourceCode, String fileName) {
        System.out.println("Compiling SupremeIR version " + compilerVersion + " source code:");
        List<Instruction> instructions = parser.parse(sourceCode);
        for (Instruction instruction : instructions) {
            System.out.println(instruction);
        }
        // Implement the parsing and compilation logic here
        // For now, we will just print a message indicating that the compilation is successful
        System.out.println("Successfully parsed program.");
        System.out.println("Compilation successful!");
        return true;
    }
}
