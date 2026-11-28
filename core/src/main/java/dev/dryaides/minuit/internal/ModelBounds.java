package dev.dryaides.minuit.internal;

import java.util.Arrays;

public final class ModelBounds {

    private static final float MIN_HEIGHT = 0.05F, MAX_HEIGHT = 64F;

    private float[] xz = new float[256];
    private int count;
    private float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, minZ = Float.POSITIVE_INFINITY;
    private float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY;
    private float radius = -1F;

    public void add(float x, float y, float z) {
        if (this.count * 2 == this.xz.length) {
            this.xz = Arrays.copyOf(this.xz, this.xz.length * 2);
        }
        this.xz[this.count * 2] = x;
        this.xz[this.count * 2 + 1] = z;
        this.count++;
        this.minX = Math.min(this.minX, x);
        this.minY = Math.min(this.minY, y);
        this.minZ = Math.min(this.minZ, z);
        this.maxX = Math.max(this.maxX, x);
        this.maxY = Math.max(this.maxY, y);
        this.maxZ = Math.max(this.maxZ, z);
        this.radius = -1F;
    }

    public boolean isEmpty() {
        return this.count == 0;
    }

    public boolean usable() {
        float height = this.maxY - this.minY;
        return this.count > 0 && Float.isFinite(radius()) && height >= MIN_HEIGHT && height <= MAX_HEIGHT;
    }

    public float centreX() {
        return (this.minX + this.maxX) / 2F;
    }

    public float centreY() {
        return (this.minY + this.maxY) / 2F;
    }

    public float centreZ() {
        return (this.minZ + this.maxZ) / 2F;
    }

    public float halfHeight() {
        return (this.maxY - this.minY) / 2F;
    }

    public float radius() {
        if (this.radius < 0F) {
            float cx = centreX(), cz = centreZ();
            float most = 0F;
            for (int i = 0; i < this.count; i++) {
                float dx = this.xz[i * 2] - cx, dz = this.xz[i * 2 + 1] - cz;
                most = Math.max(most, dx * dx + dz * dz);
            }
            this.radius = (float) Math.sqrt(most);
        }
        return this.radius;
    }

    public float[] halfExtentsAt(float yaw) {
        float cos = (float) Math.cos(yaw), sin = (float) Math.sin(yaw);
        float cx = centreX(), cz = centreZ();
        float across = 0F, deep = 0F;
        for (int i = 0; i < this.count; i++) {
            float dx = this.xz[i * 2] - cx, dz = this.xz[i * 2 + 1] - cz;
            across = Math.max(across, Math.abs(dx * cos + dz * sin));
            deep = Math.max(deep, Math.abs(dz * cos - dx * sin));
        }
        return new float[] {across, deep};
    }
}
