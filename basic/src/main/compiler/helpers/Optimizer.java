package basic.src.main.compiler.helpers;

import basic.src.main.compiler.types.Node;
import basic.src.main.exceptions.BadParseException;
import java.util.ArrayList;
import java.util.List;

public class Optimizer {

    public Node.Program optimize(Node.Program program) {
        List<Node> optimized = new ArrayList<>();
        for (Node stmt : program.statements()) {
            optimized.add(optimizeNode(stmt));
        }
        return new Node.Program(optimized);
    }

    private Node optimizeNode(Node node) {

        if (node instanceof Node.BinaryExpression be) {
            Node left = optimizeNode(be.left());
            Node right = optimizeNode(be.right());
            
            // Constant fold if both are numbers
            if (left instanceof Node.NumberLiteral l && right instanceof Node.NumberLiteral r) {
                return foldMath(be.op(), l, r, be.line());
            }
            
            // TODO: Add algebraic simplification (e.g., x + 0 -> x)
            
            return new Node.BinaryExpression(be.op(), left, right, be.line());
        }

        if (node instanceof Node.UnaryExpression ue) {
            Node operand = optimizeNode(ue.operand());
            if (operand instanceof Node.NumberLiteral n) {
                return foldUnary(ue.op(), n, ue.line());
            }
            return new Node.UnaryExpression(ue.op(), operand, ue.line());
        }

        if (node instanceof Node.AssignmentStatement as) {
            return new Node.AssignmentStatement(
                optimizeNode(as.target()), 
                optimizeNode(as.value()), 
                as.line()
            );
        }
        if (node instanceof Node.PrintStatement ps) 
            return new Node.PrintStatement(optimizeNode(ps.value()), ps.line());
        
        if (node instanceof Node.ArrayAccess aa) 
            return new Node.ArrayAccess(optimizeNode(aa.base()), optimizeNode(aa.index()), aa.line());
        
        if (node instanceof Node.FieldAccess fa) 
            return new Node.FieldAccess(optimizeNode(fa.base()), fa.fieldName(), fa.line());
        

        return node;
    }

    private Node foldMath(String op, Node.NumberLiteral l, Node.NumberLiteral r, int line) {
        long result;
        try {
            result = switch (op) {
                case "+" -> Math.addExact(l.value(), r.value());
                case "-" -> Math.subtractExact(l.value(), r.value());
                case "*" -> Math.multiplyExact(l.value(), r.value());
                case "/" -> {
                    if (r.value() == 0) throw new BadParseException("division by zero in constant expression", line);
                    yield l.value() / r.value();
                }
                case "%" -> {
                    if (r.value() == 0) throw new BadParseException("division by zero in constant expression", line);
                    yield l.value() % r.value();
                }
                case "&" -> l.value() & r.value();
                case "|" -> l.value() | r.value();
                case "^" -> l.value() ^ r.value();
                case "<<" -> {
                    if (r.value() < 0 || r.value() > 31) throw new BadParseException("shift count " + r.value() + " outside 0..31", line);
                    long res = l.value() << r.value();
                    if ((res >> r.value()) != l.value()) throw new BadParseException("constant expression out of range", line);
                    yield res;
                }
                case ">>" -> {
                    if (r.value() < 0 || r.value() > 31) throw new BadParseException("shift count " + r.value() + " outside 0..31", line);
                    yield l.value() >> r.value();
                }
                default -> throw new IllegalStateException("unknown operator " + op);
            };
        } catch (ArithmeticException e) {
            throw new BadParseException("constant expression out of range", line);
        }
        return new Node.NumberLiteral(result, line);
    }

    private Node foldUnary(String op, Node.NumberLiteral n, int line) {
        long result;
        try {
            result = switch (op) {
                case "~" -> ~n.value();
                case "-" -> Math.negateExact(n.value());
                default -> throw new IllegalStateException("unknown unary operator " + op);
            };
        } catch (ArithmeticException e) {
            throw new BadParseException("constant expression out of range", line);
        }
        return new Node.NumberLiteral(result, line);
    }
}

