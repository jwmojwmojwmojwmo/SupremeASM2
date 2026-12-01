package basic.src.test;

import basic.src.main.compiler.helpers.Optimizer;
import basic.src.main.compiler.types.Node;
import basic.src.main.exceptions.BadParseException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class OptimizerTest {

    private final Optimizer optimizer = new Optimizer();

    private Node optimize(Node expression) {
        Node.Program program = optimizer.optimize(new Node.Program(List.of(expression)));
        return program.statements().get(0);
    }

    @Test
    void foldsNestedArithmeticExpressions() {
        Node expression = new Node.BinaryExpression(
                "+",
                new Node.NumberLiteral(2, 1),
                new Node.BinaryExpression("*", new Node.NumberLiteral(3, 1),
                        new Node.NumberLiteral(4, 1), 1),
                1);
        Node assignment = new Node.AssignmentStatement(
                new Node.VariableAccess("x", 1), expression, 1);

        assertEquals(new Node.AssignmentStatement(
                new Node.VariableAccess("x", 1), new Node.NumberLiteral(14, 1), 1), optimize(assignment));
    }

    @Test
    void foldsUnaryArithmeticAndBitwiseExpressions() {
        Node negated = new Node.UnaryExpression("-", new Node.NumberLiteral(5, 2), 2);
        Node complemented = new Node.UnaryExpression("~", new Node.NumberLiteral(0, 3), 3);

        assertEquals(new Node.NumberLiteral(-5, 2), optimize(negated));
        assertEquals(new Node.NumberLiteral(-1, 3), optimize(complemented));
    }

    @Test
    void foldsArithmeticBitwiseAndShiftOperators() {
        assertFold("-", 10, 3, 7);
        assertFold("/", 20, 5, 4);
        assertFold("%", 10, 3, 1);
        assertFold("&", 3, 2, 2);
        assertFold("|", 1, 2, 3);
        assertFold("^", 1, 3, 2);
        assertFold("<<", 3, 2, 12);
        assertFold(">>", 8, 2, 2);
    }

    @Test
    void foldsConstantSubexpressionsButPreservesVariableOperations() {
        Node expression = new Node.BinaryExpression(
                "+",
                new Node.VariableAccess("x", 4),
                new Node.BinaryExpression("*", new Node.NumberLiteral(2, 4),
                        new Node.NumberLiteral(3, 4), 4),
                4);

        assertEquals(new Node.BinaryExpression("+", new Node.VariableAccess("x", 4),
                new Node.NumberLiteral(6, 4), 4), optimize(expression));
    }

    @Test
    void rejectsDivisionAndModuloByZero() {
        assertOptimizationFails("/", new Node.NumberLiteral(10, 5), new Node.NumberLiteral(0, 5),
                "division by zero");
        assertOptimizationFails("%", new Node.NumberLiteral(10, 6), new Node.NumberLiteral(0, 6),
                "division by zero");
    }

    @Test
    void rejectsConstantArithmeticOverflow() {
        BadParseException error = assertThrows(BadParseException.class,
                () -> optimize(new Node.BinaryExpression("+",
                        new Node.NumberLiteral(Long.MAX_VALUE, 7), new Node.NumberLiteral(1, 7), 7)));

        assertTrue(error.getMessage().contains("constant expression out of range"));
    }

    @Test
    void rejectsInvalidConstantShiftCountsAndOverflow() {
        assertOptimizationFails("<<", new Node.NumberLiteral(1, 8), new Node.NumberLiteral(32, 8),
                "shift count 32 outside 0..31");
        assertOptimizationFails("<<", new Node.NumberLiteral(1, 9), new Node.NumberLiteral(-1, 9),
                "shift count -1 outside 0..31");
        assertOptimizationFails("<<", new Node.NumberLiteral(Long.MAX_VALUE, 10),
                new Node.NumberLiteral(1, 10), "constant expression out of range");
    }

    private void assertOptimizationFails(String op, Node left, Node right, String message) {
        BadParseException error = assertThrows(BadParseException.class,
                () -> optimize(new Node.BinaryExpression(op, left, right, 1)));

        assertTrue(error.getMessage().contains(message));
    }

    private void assertFold(String op, long left, long right, long expected) {
        assertEquals(new Node.NumberLiteral(expected, 1), optimize(new Node.BinaryExpression(
                op, new Node.NumberLiteral(left, 1), new Node.NumberLiteral(right, 1), 1)));
    }
}
