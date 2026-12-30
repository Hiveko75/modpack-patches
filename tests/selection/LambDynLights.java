package dev.lambdaurora.lambdynlights;

/** Only the public API used by ShaderHandLight.resolve(). */
public final class LambDynLights {
    public final Config config = new Config();

    public static LambDynLights get() {
        throw new AssertionError("Expected a scoped LambDynamicLights fixture");
    }

    public static final class Config {
        private final Option light = new Option();

        public Option getSelfLightSource() {
            return light;
        }
    }

    public static final class Option {
        private boolean on = true;
        private int writes;

        public boolean get() { return on; }
        public int writes() { return writes; }

        public void set(Object value) {
            on = (Boolean) value;
            writes++;
        }
    }
}
