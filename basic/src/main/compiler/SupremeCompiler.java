package basic.src.main.compiler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import basic.src.main.compiler.helpers.Desugarer;
import basic.src.main.compiler.helpers.Optimizer;
import basic.src.main.compiler.pipeline.CodeGen;
import basic.src.main.compiler.pipeline.Lexer;
import basic.src.main.compiler.pipeline.Parser;
import basic.src.main.compiler.pipeline.Sema;
import basic.src.main.compiler.types.Node;
import basic.src.main.compiler.types.Token;
import basic.src.main.exceptions.BadParseException;

// Represents the compiler that turns SupremeBASIC into SupremeASM
public class SupremeCompiler {
    int compilerVersion;
    Lexer lexer;
    Parser parser;
    Sema sema;
    CodeGen codeGen;
    boolean verbose;
    boolean optimized;

    public SupremeCompiler(int version, boolean verbose, boolean optimized) {
        compilerVersion = version;
        this.verbose = verbose;
        this.optimized = optimized;
        lexer = new Lexer();
        parser = new Parser();
        sema = new Sema();
        codeGen = new CodeGen();
    }

    public boolean compile(String sourceCode, String fileName) {
        System.out.println("Compiling SupremeBASIC version " + compilerVersion + " source code:");
        List<Token> tokens = lexer.tokenize(sourceCode);
        if (verbose) {
            System.out.println("Successfully tokenized " + tokens.size() + " tokens:");
            for (Token token : tokens) {
                System.out.println(token);
            }
            System.out.println("Parsing tokens into AST...");
        }
        parser.setTokens(tokens);
        Node.Program program;
        try {
            program = parser.parseProgram();
        } catch (BadParseException e) {
            System.err.println("Error parsing program: " + e.getMessage());
            return false;
        }
        if (verbose) {
            System.out.println("Successfully parsed program:");
            print(program, "");
            System.out.println("Performing semantic analysis...");
        }
        Sema.Result semaResult;
        try {
            Sema.SymbolTable symbolTable = sema.buildSymbolTable(program);
            Desugarer desugarer = new Desugarer(symbolTable.vars());
            program = desugarer.desugar(program);
            // Fold constants for semantic validation even when code generation is unoptimized.
            Node.Program optimizedProgram = new Optimizer().optimize(program);
            semaResult = sema.analyze(optimizedProgram, symbolTable);
            if (!optimized) {
                semaResult = new Sema.Result(semaResult.vars(), semaResult.frameSize(), program);
            }
        } catch (Exception e) {
            System.err.println("Error in semantic analysis: " + e.getMessage());
            return false;
        }
        if (verbose) {
            System.out.println("Semantic analysis complete.");
        }
        System.out.println("Generating SupremeASM...");
        String asm = codeGen.generate(semaResult.program(), semaResult);
        try {
            Files.writeString(Path.of(fileName + ".sasm"), asm);
            System.out.println("Generated SupremeASM in " + fileName + ".sasm");
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
        return true;
    }

    private void print(Node n, String prefix) {
        switch (n) {
            case Node.Program p -> {
                System.out.println(prefix + "PROGRAM");
                for (int i = 0; i < p.statements().size(); i++)
                    printLabeledChild("statement " + (i+1) + ":", p.statements().get(i), prefix, i == p.statements().size() - 1);
            }
            case Node.TypeDeclaration t ->
                System.out.println(prefix + "DECLARE TYPE " + t.name() + " SIZE " + t.size());
            case Node.StructDeclaration s -> {
                System.out.println(prefix + "DECLARE STRUCT " + s.name());
                for (int i = 0; i < s.fields().size(); i++)
                    printLabeledChild("field " + i + ":", s.fields().get(i), prefix, i == s.fields().size() - 1);
            }
            case Node.StructFieldDeclaration f ->
                System.out.println(prefix + "FIELD " + f.name() + " AS " + f.typeName());
            case Node.VariableDeclaration d -> System.out
                    .println(prefix + "DECLARE VARIABLE " + d.name() + " AS " + d.typeName());
            case Node.ArrayDeclaration d -> System.out
                    .println(prefix + "DECLARE ARRAY " + d.name() + " AS " + d.typeName() + " LENGTH " + d.length());
            case Node.AssignmentStatement a -> {
                System.out.println(prefix + "ASSIGN");
                printLabeledChild("target:", a.target(), prefix, false);
                printLabeledChild("value:", a.value(), prefix, true);
            }
            case Node.NumberLiteral num -> System.out.println(prefix + "NUMBER " + num.value());
            case Node.VariableAccess v -> System.out.println(prefix + "VARIABLE " + v.name());
            case Node.FieldAccess fa -> {
                System.out.println(prefix + "FIELD ACCESS of field " + fa.fieldName());
                printLabeledChild("base:", fa.base(), prefix, true);
            }
            case Node.ArrayAccess aa -> {
                System.out.println(prefix + "ARRAY ACCESS []");
                printLabeledChild("base:", aa.base(), prefix, false);
                printLabeledChild("index:", aa.index(), prefix, true);
            }
            case Node.BinaryExpression be -> {
                System.out.println(prefix + "BINARY of operand " + be.op());
                printLabeledChild("left:", be.left(), prefix, false);
                printLabeledChild("right:", be.right(), prefix, true);
            }
            case Node.UnaryExpression ue -> {
                System.out.println(prefix + "UNARY of operand " + ue.op());
                printLabeledChild("operand:", ue.operand(), prefix, true);
            }
            case Node.PrintStatement ps -> {
                System.out.println(prefix + "PRINT");
                printLabeledChild("value:", ps.value(), prefix, true);
            }
            case Node.StringLiteral s -> System.out.println(prefix + "STRING \"" + escapeEscapes(s.value()) + "\"");
        }
    }

    private String escapeEscapes(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\\' -> sb.append("\\\\");
                case '"' -> sb.append("\\\"");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    private void printLabeledChild(String label, Node child, String prefix, boolean isLast) {
        String branch = isLast ? "└── " : "├── ";
        // Print the branch and label, then recurse for the child with proper
        // indentation
        System.out.println(prefix + branch + label);
        String nextPrefix = prefix + (isLast ? "    " : "│   ");
        print(child, nextPrefix + "    ");
    }
}