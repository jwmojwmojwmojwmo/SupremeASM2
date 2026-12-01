package basic.src.main.compiler.helpers;


import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import basic.src.main.compiler.pipeline.Sema;
import basic.src.main.compiler.types.Node;

public class Desugarer {

    private final Map<String, Sema.Variable> vars;

    public Desugarer(Map<String, Sema.Variable> vars) {
        this.vars = vars;
    }

    public Node.Program desugar(Node.Program program) {
        List<Node> out = new ArrayList<>();
        for (Node n : program.statements()) {
            out.add(desugarNode(n));
        }
        return new Node.Program(out);
    }

    private Node desugarNode(Node node) {
        // Desugar FieldAccess for LENGTH
        if (node instanceof Node.FieldAccess fa) {
            Node base = desugarNode(fa.base());
            if (base instanceof Node.VariableAccess va) {
                Sema.Variable v = vars.get(va.name());
                if (v != null && v.isArray() && fa.fieldName().equalsIgnoreCase("LENGTH")) {
                    return new Node.NumberLiteral(v.arrayLength(), fa.line());
                }
            }
            return new Node.FieldAccess(base, fa.fieldName(), fa.line());
        }

        // Recursively walk the rest of the tree
        if (node instanceof Node.AssignmentStatement as) {
            return new Node.AssignmentStatement(
                desugarNode(as.target()), desugarNode(as.value()), as.line());
        }
        if (node instanceof Node.PrintStatement ps) {
            return new Node.PrintStatement(desugarNode(ps.value()), ps.line());
        }
        if (node instanceof Node.ArrayAccess aa) {
            return new Node.ArrayAccess(desugarNode(aa.base()), desugarNode(aa.index()), aa.line());
        }
        if (node instanceof Node.BinaryExpression be) {
            return new Node.BinaryExpression(be.op(), desugarNode(be.left()), desugarNode(be.right()), be.line());
        }
        if (node instanceof Node.UnaryExpression ue) {
            return new Node.UnaryExpression(ue.op(), desugarNode(ue.operand()), ue.line());
        }

        return node; // Base cases pass through
    }
}
