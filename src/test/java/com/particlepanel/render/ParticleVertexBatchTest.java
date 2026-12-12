// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.Random;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Verifies the batched binary layout against vanilla for a fixed set of particles. */
public class ParticleVertexBatchTest {
    private static final int PARTICLE_COUNT = 20_000;

    public static void main(String[] args) {
        float[] values = new float[PARTICLE_COUNT * 12];
        int[] attrs = new int[PARTICLE_COUNT * 2];
        Random rand = new Random(713);
        try (var expected = new ByteBufferBuilder(PARTICLE_COUNT * 4 * ParticleVertexBatch.STRIDE); var actual = new ByteBufferBuilder(PARTICLE_COUNT * 4 * ParticleVertexBatch.STRIDE)) {
            var builder = new BufferBuilder(expected, VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
            var q = new Quaternionf();
            int[] cornerX = {1, 1, -1, -1}, cornerY = {-1, 1, 1, -1};
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                int j = i * 12;
                float x = values[j] = rand.nextFloat() * 130 - 65;
                float y = values[j + 1] = rand.nextFloat() * 100 - 50;
                float z = values[j + 2] = rand.nextFloat() * 100 - 50;
                if (i < PARTICLE_COUNT / 2 || i % 64 == 0) {
                    q.rotationXYZ(rand.nextFloat() * 6, rand.nextFloat() * 6, rand.nextFloat() * 6);
                }
                values[j + 3] = q.x; values[j + 4] = q.y; values[j + 5] = q.z; values[j + 6] = q.w;
                float size = values[j + 7] = 0.03f + rand.nextFloat() * 3;
                float u0 = values[j + 8] = rand.nextFloat(), u1 = values[j + 9] = rand.nextFloat();
                float v0 = values[j + 10] = rand.nextFloat(), v1 = values[j + 11] = rand.nextFloat();
                int color = attrs[i * 2] = rand.nextInt(), light = attrs[i * 2+1] = rand.nextInt();
                for (int k = 0; k < 4; k++) {
                    Vector3f v = new Vector3f(cornerX[k], cornerY[k], 0).rotate(q).mul(size).add(x, y, z);
                    builder.addVertex(v.x, v.y, v.z)
                            .setUv(k < 2 ? u1 : u0, k == 0 || k == 3 ? v1 : v0)
                            .setColor(color).setLight(light);
                }
            }
            if (!ParticleVertexBatch.writeLayer(n -> actual.reserve(n * ParticleVertexBatch.STRIDE), values, attrs, PARTICLE_COUNT,
                    new Quaternionf(), new Vector3f(), new Vector3f())) throw new AssertionError();
            try (MeshData reference = builder.buildOrThrow(); var batched = actual.build()) {
                ByteBuffer a = reference.vertexBuffer(), b = batched.byteBuffer();
                if (!a.equals(b)) throw new AssertionError("first mismatched byte " + a.mismatch(b));
            }
            System.out.println("BatchParity PASSED: " + PARTICLE_COUNT + " quads, byte-for-byte");
        }
    }
}
