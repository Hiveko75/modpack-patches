package net.irisshaders.iris.api.v0;

/** Test-only reflective surface. No game or shader initialization. */
public interface IrisApi {
    static IrisApi getInstance() {
        return () -> false;
    }

    boolean isShaderPackInUse();
}
