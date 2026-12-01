package basic.src.test;

import basic.src.main.compiler.helpers.Desugarer;
import basic.src.main.compiler.pipeline.Sema;
import basic.src.main.compiler.types.Node;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class DesugarerTest {

    private static final Sema.Type INT = new Sema.Type("int", 4);
    private static final Sema.Variable ARRAY = new Sema.Variable("items", INT, 0, 1, 7);

    private final Desugarer desugarer = new Desugarer(Map.of("items", ARRAY));

    @Test
    void replacesArrayLengthAccessWithItsDeclaredLength() {
        Node.FieldAccess length = new Node.FieldAccess(
                new Node.VariableAccess("items", 2), "LENGTH", 2);

        assertEquals(new Node.NumberLiteral(7, 2), desugar(length));
    }

    @Test
    void replacesArrayLengthRecursivelyInsideExpressionsAndStatements() {
        Node.FieldAccess length = new Node.FieldAccess(
                new Node.VariableAccess("items", 3), "LENGTH", 3);
        Node.Program program = desugarer.desugar(new Node.Program(List.of(
                new Node.AssignmentStatement(new Node.VariableAccess("total", 3), new Node.BinaryExpression(
                        "+", length, new Node.NumberLiteral(1, 3), 3), 3))));

        assertEquals(new Node.Program(List.of(
                new Node.AssignmentStatement(new Node.VariableAccess("total", 3), new Node.BinaryExpression(
                        "+", new Node.NumberLiteral(7, 3), new Node.NumberLiteral(1, 3), 3), 3))),
                program);
    }

    @Test
    void preservesNonArrayFieldAccesses() {
        Node.FieldAccess field = new Node.FieldAccess(
                new Node.VariableAccess("point", 4), "LENGTH", 4);

        assertEquals(field, desugar(field));
    }

    @Test
    void matchesArrayLengthFieldCaseInsensitively() {
        Node.FieldAccess length = new Node.FieldAccess(
                new Node.VariableAccess("items", 5), "length", 5);

        assertEquals(new Node.NumberLiteral(7, 5), desugar(length));
    }

    private Node desugar(Node expression) {
        return desugarer.desugar(new Node.Program(List.of(expression))).statements().get(0);
    }
}
