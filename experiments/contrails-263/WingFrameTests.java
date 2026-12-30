package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

public final class WingFrameTests {
    private static int checks;
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Wing check " + (checks + 1));
        checks++;
    }

    @org.junit.jupiter.api.Test
    void regression() {
        main(new String[0]);
    }

    public static void main(String[] args) {
        var frame = new WingFrame<Object>();
        Object w = new Object(), p = new Object(), r = new Object(), s = new Object();
        frame.offer(w, p, r, 0.5f, s);
        check(frame.take(w, p, r, 0.5f) == null);
        for (int i = 0; i < 10; i++) {
            frame.enter();
            frame.offer(w, p, r, 0.5f, s);
            switch (i) {
                case 0 -> check(frame.take(w, p, r, 0.5f) == s);
                case 1 -> check(frame.take(s, p, r, 0.5f) == null);
                case 2 -> check(frame.take(w, s, r, 0.5f) == null);
                case 3 -> check(frame.take(w, p, s, 0.5f) == null);
                case 4 -> check(frame.take(w, p, r, Math.nextUp(0.5f)) == null);
                case 5 -> frame.offer(w, p, r, 0.5f, s);
                case 6 -> {
                    frame.enter();
                    frame.offer(w, p, r, 0.5f, s);
                    check(frame.take(w, p, r, 0.5f) == null);
                    frame.leave();
                    frame.offer(w, p, r, 0.5f, s);
                }
                case 7 -> { frame.leave(); frame.enter(); }
                case 8 -> {
                    frame.leave(); frame.enter();
                    frame.offer(w, p, r, Float.POSITIVE_INFINITY, s);
                    check(frame.take(w, p, r, Float.POSITIVE_INFINITY) == null);
                }
                case 9 -> {
                    frame.leave(); frame.enter();
                    frame.offer(null, p, r, 0.5f, s);
                    check(frame.take(null, p, r, 0.5f) == null);
                }
            }
            check(frame.take(w, p, r, 0.5f) == null);
            frame.leave();
            check(frame.take(w, p, r, 0.5f) == null);
        }
        System.out.println("PASS " + checks + " wing frame checks");
    }
}
