package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import java.util.*;

public class PlayerTests {
    private static int checks;
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Failure at " + (checks + 1));
        checks++;
    }

    private record Person(int id, boolean flying) {}

    private static void flight() {
        for (int mask = 0; mask < 16; ++mask) {
            boolean local = (mask & 1) != 0, server = (mask & 2) != 0;
            boolean replay = (mask & 4) != 0, flying = (mask & 8) != 0;
            boolean expected = !flying && !(!server && !local && !replay);
            check(PlayerRules.grounded(local, server, replay, flying) == expected);
        }
        // Verify the exact stop and sample order including skipped remote players.
        var players = List.of(new Person(1, false), new Person(2, true), new Person(3, false),
                new Person(4, true), new Person(5, false));
        for (boolean server : new boolean[]{true, false}) {
            for (boolean replay : new boolean[]{true, false}) {
                List<Integer> original = new ArrayList<>(), actual = new ArrayList<>();
                for (Person p : players) {
                    if (!server && p.id != 1 && !replay) continue;
                    original.add(p.flying ? p.id : -p.id);
                }
                Iterator<Person> iter = PlayerRules.filter(players.iterator(), p -> {
                    if (!PlayerRules.grounded(p.id == 1, server, replay, p.flying)) return true;
                    actual.add(-p.id);
                    return false;
                });
                check(actual.isEmpty());
                while (iter.hasNext()) {
                    check(iter.hasNext());
                    var p = iter.next();
                    if (server || p.id == 1 || replay) actual.add(p.id);
                }
                check(actual.equals(original));
                try { iter.next(); throw new AssertionError(); }
                catch (NoSuchElementException expected) { checks++; }
            }
        }
    }

    private static void settings() {
        var settings = new PlayerRules.Settings<String, Object>();
        String a = new String("local"), b = new String("local");
        Object result = new Object();
        settings.put(a, result);
        check(settings.get(a) == result && settings.get(b) == null);
        settings.put(b, b);
        check(settings.get(a) == result && settings.get(b) == b);
        for (int i = 0; i < 127; i++) settings.put("remote" + i, i);
        check(settings.get(a) == null);
    }

    private static void extraction() {
        var slot = new PlayerRules.Extraction<Object>();
        Object sampler = new Object(), renderer = new Object(), player = new Object(), state = new Object();
        for (int mask = 0; mask < 16; mask++) {
            slot.remember(sampler, player, renderer, .5f, state);
            var reuse = slot.take((mask & 1) == 0 ? sampler : new Object(),
                    (mask & 2) == 0 ? player : new Object(),
                    (mask & 4) == 0 ? renderer : new Object(),
                    (mask & 8) == 0 ? .5f : .6f);
            check(reuse == (mask == 0 ? state : null));
            check(slot.take(sampler, player, renderer, .5f) == null);
        }
        slot.remember(sampler, player, renderer, .5f, state);
        slot.clear();
        check(slot.take(sampler, player, renderer, .5f) == null);
    }

    private static final class Part {
        final Map<String, Part> children = new HashMap<>();
    }

    private static boolean emitter(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.contains("wingtip") || lower.contains("trailspawner");
    }

    private static boolean occupied(Part p) {
        for (var entry : p.children.entrySet())
            if (emitter(entry.getKey()) || occupied(entry.getValue())) return true;
        return false;
    }

    private static void models() {
        var lookup = new EmptyModels<Part>(p -> p.children, PlayerTests::emitter);
        Part root = new Part(), arm = new Part(), hand = new Part();
        root.children.put("arm", arm);
        arm.children.put("hand", hand);
        check(lookup.empty(root) && lookup.empty(root));
        arm.children.clear();
        arm.children.put("TrailSpawner_left", hand);
        check(!lookup.empty(root) && !lookup.empty(root));
        arm.children.clear();
        arm.children.put("hand", hand);
        check(!lookup.empty(root)); // populated roots fall back until reload
        lookup.clear();
        check(lookup.empty(root));
        Part variant = new Part();
        variant.children.put("WINGTIP_1", new Part());
        root.children.put("arm", variant);
        check(!lookup.empty(root));
        lookup.clear();
        root.children.clear();
        root.children.put("loop", root);
        check(!lookup.empty(root));
        var rng = new Random(263);
        for (int i = 0; i < 64; i++) {
            lookup.clear();
            Part model = new Part(), layer = new Part();
            model.children.put("layer", layer);
            check(lookup.empty(model));
            for (int n = 0; n < 128; n++) {
                String name = (rng.nextInt(8) == 0 ? "wingtip" : "hand") + rng.nextInt(4);
                if (rng.nextBoolean()) layer.children.put(name, new Part());
                else layer.children.remove(name);
                if (n % 11 == 0) lookup.clear();
                boolean skipped = lookup.empty(model);
                check(!(skipped && occupied(model)));
            }
        }
    }

    private static void frames() {
        int points = 0;
        for (int i = 0; i < 300; i++) {
            boolean recording = i % 15 == 0;
            if (PlayerRules.needsPointData(recording)) points++;
            check(points == i / 15 + 1);
        }
        check(points == 20);
    }

    @org.junit.jupiter.api.Test
    void regression() {
        main(new String[0]);
    }

    public static void main(String[] args) {
        flight();
        settings();
        extraction();
        models();
        frames();
        System.out.println(checks + " standalone checks passed");
    }
}
