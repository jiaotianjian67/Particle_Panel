// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/** Writes the stock particle vertex layout in the stock submission order. */
public final class ParticleVertexBatch {
    public static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("particlepanel.batchParticles", "true"));
    public static final int STRIDE = 28;
    private static BufferBuilder active;
    private static long submitted;

    private ParticleVertexBatch() {}

    public interface Buffer {
        long particlepanel$reserveQuadVertices(int count);
    }

    public static void begin(BufferBuilder buffer) { active = buffer; }
    public static void end() { active = null; }
    public static BufferBuilder active() { return active; }
    public static long submitted() { return submitted; }

    public static boolean writeLayer(Buffer buffer, float[] values, int[] attributes, int count,
            Quaternionf rotation, Vector3f a, Vector3f b) {
        if (count == 0) return true;
        long address = buffer.particlepanel$reserveQuadVertices(count * 4);
        if (address == 0) return false;

        // Keep the native range bounded once for the entire layer. LWJGL shims
        // can otherwise create a separate memory view for every scalar store.
        MemorySegment vertices = MemorySegment.ofAddress(address).reinterpret((long) count * 4 * STRIDE);
        long offset = 0;
        int f = 0;
        int i = 0;
        int previousX = 0, previousY = 0, previousZ = 0, previousW = 0;
        for (int particle = 0; particle < count; particle++) {
            float x = values[f++], y = values[f++], z = values[f++];
            float qx = values[f++], qy = values[f++], qz = values[f++], qw = values[f++];
            int bitsX = Float.floatToRawIntBits(qx), bitsY = Float.floatToRawIntBits(qy);
            int bitsZ = Float.floatToRawIntBits(qz), bitsW = Float.floatToRawIntBits(qw);
            if (particle == 0 || bitsX != previousX || bitsY != previousY
                    || bitsZ != previousZ || bitsW != previousW) {
                rotation.set(qx, qy, qz, qw);
                rotation.transform(a.set(1, -1, 0));
                rotation.transform(b.set(1, 1, 0));
                previousX = bitsX;
                previousY = bitsY;
                previousZ = bitsZ;
                previousW = bitsW;
            }
            float size = values[f++];
            float u0 = values[f++], u1 = values[f++], v0 = values[f++], v1 = values[f++];
            int argb = attributes[i++];
            int light = attributes[i++];
            int rgba = (argb & 0xFF00FF00) | ((argb >>> 16) & 255) | ((argb & 255) << 16);

            float ax = a.x * size, ay = a.y * size, az = a.z * size;
            float bx = b.x * size, by = b.y * size, bz = b.z * size;
            put(vertices, offset, x + ax, y + ay, z + az, u1, v1, rgba, light);
            put(vertices, offset + STRIDE, x + bx, y + by, z + bz, u1, v0, rgba, light);
            put(vertices, offset + 2 * STRIDE, x - ax, y - ay, z - az, u0, v0, rgba, light);
            put(vertices, offset + 3 * STRIDE, x - bx, y - by, z - bz, u0, v1, rgba, light);
            offset += 4 * STRIDE;
        }
        submitted += count;
        return true;
    }

    private static void put(MemorySegment vertices, long offset,
            float x, float y, float z, float u, float v, int rgba, int light) {
        // The stock layout is little-endian and 28 bytes wide. Pack adjacent
        // fields without changing their binary representation or padding.
        vertices.set(ValueLayout.JAVA_LONG_UNALIGNED, offset, pair(x, Float.floatToRawIntBits(y)));
        vertices.set(ValueLayout.JAVA_LONG_UNALIGNED, offset + 8, pair(z, Float.floatToRawIntBits(u)));
        vertices.set(ValueLayout.JAVA_LONG_UNALIGNED, offset + 16, pair(v, rgba));
        vertices.set(ValueLayout.JAVA_INT, offset + 24, light);
    }

    private static long pair(float low, int high) {
        return Integer.toUnsignedLong(Float.floatToRawIntBits(low)) | ((long) high << 32);
    }
}
