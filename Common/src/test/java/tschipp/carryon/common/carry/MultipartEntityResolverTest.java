package tschipp.carryon.common.carry;

import java.util.function.Function;

/** Run with javac and java; requires no Minecraft runtime. */
public final class MultipartEntityResolverTest {
    private static final class Node {
        Node parent = this;
    }

    private static void expectSame(Object expected, Object actual, String scenario) {
        if (actual != expected) {
            throw new AssertionError(scenario);
        }
    }

    public static void main(String[] args) {
        Function<Node, Node> parentOf = node -> node.parent;
        Node root = new Node();
        Node part = new Node();
        part.parent = root;
        Node nested = new Node();
        nested.parent = part;

        expectSame(part, MultipartEntityResolver.resolve(part, false, node -> {
            throw new AssertionError("disabled fix must not resolve parents");
        }), "disabled fix must keep the original target");
        expectSame(root, MultipartEntityResolver.resolve(root, true, parentOf), "ordinary entity must stay unchanged");
        expectSame(root, MultipartEntityResolver.resolve(part, true, parentOf), "part must resolve to its parent");
        expectSame(root, MultipartEntityResolver.resolve(nested, true, parentOf), "nested parts must resolve to the root");

        Node missing = new Node();
        missing.parent = null;
        expectSame(null, MultipartEntityResolver.resolve(missing, true, parentOf), "missing parent must reject pickup");
        Node cycleA = new Node();
        Node cycleB = new Node();
        cycleA.parent = cycleB;
        cycleB.parent = cycleA;
        expectSame(null, MultipartEntityResolver.resolve(cycleA, true, parentOf), "parent cycle must reject pickup");
        System.out.println("MultipartEntityResolverTest passed");
    }
}
