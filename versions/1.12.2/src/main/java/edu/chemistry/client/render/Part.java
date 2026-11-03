package edu.chemistry.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

/** A model part that remembers its starting pose, so animations can start from it each frame. */
public class Part extends ModelRenderer {
    private float x0, y0, z0, rx0, ry0, rz0;

    public Part(ModelBase model) {
        super(model);
    }

    public Part box(int u, int v, float x, float y, float z, int w, int h, int d) {
        return this.box(u, v, x, y, z, w, h, d, 0.0F);
    }

    public Part box(int u, int v, float x, float y, float z, int w, int h, int d, float grow) {
        this.setTextureOffset(u, v);
        this.addBox(x, y, z, w, h, d, grow);
        return this;
    }

    /** where it pivots (and how it's turned), as its resting pose */
    public Part pose(float x, float y, float z, float rx, float ry, float rz) {
        this.x0 = x;
        this.y0 = y;
        this.z0 = z;
        this.rx0 = rx;
        this.ry0 = ry;
        this.rz0 = rz;
        this.reset();
        return this;
    }

    public Part pose(float x, float y, float z) {
        return this.pose(x, y, z, 0.0F, 0.0F, 0.0F);
    }

    public Part child(Part child) {
        this.addChild(child);
        return this;
    }

    public void reset() {
        this.rotationPointX = this.x0;
        this.rotationPointY = this.y0;
        this.rotationPointZ = this.z0;
        this.rotateAngleX = this.rx0;
        this.rotateAngleY = this.ry0;
        this.rotateAngleZ = this.rz0;
    }

    /** a model to hang parts on, with its texture size */
    public static ModelBase model(int texW, int texH) {
        ModelBase m = new ModelBase() {
        };
        m.textureWidth = texW;
        m.textureHeight = texH;
        return m;
    }
}
