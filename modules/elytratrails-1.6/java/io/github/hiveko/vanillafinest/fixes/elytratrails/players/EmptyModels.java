package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/** Only trust a negative while the complete named tree still matches. No clock or player ids. */
public final class EmptyModels<N> {
    private record Edge<N>(String name, N part) {}
    private record Node<N>(N part, ArrayList<Edge<N>> children) {}
    private final IdentityHashMap<N, ArrayList<Node<N>>> roots = new IdentityHashMap<>();
    private final Function<N, Map<String, N>> children;
    private final Predicate<String> spawner;
    private Locale locale = Locale.getDefault();

    public EmptyModels(Function<N, Map<String, N>> children, Predicate<String> spawner) {
        this.children = children;
        this.spawner = spawner;
    }

    public void clear() { roots.clear(); }

    public boolean empty(N root) {
        if (root == null) return false;
        // 1.6.11 matches names using the current default locale.
        if (locale != Locale.getDefault()) {
            clear();
            locale = Locale.getDefault();
        }
        var snapshot = roots.get(root);
        if (snapshot != null) {
            // An empty snapshot marks a model previously found to be dynamic or populated.
            // Always defer to Contrails for that root, even if its emitters later disappear.
            if (snapshot.isEmpty()) return false;
            if (matches(snapshot)) return true;
            roots.remove(root);
            // Give the original sampler the first search after a structural change.
            return false;
        }
        var nodes = new ArrayList<Node<N>>();
        boolean empty = capture(root, nodes, 0);
        if (roots.size() >= 64) clear();
        roots.put(root, empty ? nodes : new ArrayList<>());
        return empty;
    }

    private boolean capture(N part, ArrayList<Node<N>> nodes, int depth) {
        if (part == null || depth >= 64 || nodes.size() >= 512) return false;
        Map<String, N> map = children.apply(part);
        var edges = new ArrayList<Edge<N>>(map.size());
        nodes.add(new Node<>(part, edges));
        for (var entry : map.entrySet()) {
            if (spawner.test(entry.getKey()) || !capture(entry.getValue(), nodes, depth + 1)) return false;
            edges.add(new Edge<>(entry.getKey(), entry.getValue()));
        }
        return true;
    }

    private boolean matches(ArrayList<Node<N>> nodes) {
        // The cached tree is checked every sample. Avoid an iterator per node.
        for (int i = 0; i < nodes.size(); i++) {
            var node = nodes.get(i);
            var map = children.apply(node.part);
            if (map.size() != node.children.size()) return false;
            for (int j = 0; j < node.children.size(); j++) {
                var edge = node.children.get(j);
                if (map.get(edge.name) != edge.part) return false;
            }
        }
        return true;
    }
}
