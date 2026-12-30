package net.minecraft.client.renderer.entity.state;

public class EntityRenderState {
    public Object entity;

    // Model the method injected by ETF without loading its mixins.
    public Object etf$getState() {
        return entity;
    }
}
