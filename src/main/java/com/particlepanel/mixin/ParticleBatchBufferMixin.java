// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.particlepanel.render.ParticleVertexBatch;
import java.nio.ByteOrder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(BufferBuilder.class)
abstract class ParticleBatchBufferMixin implements ParticleVertexBatch.Buffer {
    @Shadow @Final private ByteBufferBuilder buffer;
    @Shadow @Final private VertexFormat format;
    @Shadow @Final private VertexFormat.Mode mode;
    @Shadow private boolean building;
    @Shadow private int elementsToFill;
    @Shadow private int vertices;

    @Override
    public long particlepanel$reserveQuadVertices(int count) {
        // Extended layouts keep their original writer, including Iris extensions.
        if (ByteOrder.nativeOrder() != ByteOrder.LITTLE_ENDIAN || !this.building
                || this.mode != VertexFormat.Mode.QUADS || this.format != DefaultVertexFormat.PARTICLE
                || this.elementsToFill != 0 || count <= 0 || count > 16777215 - this.vertices
                || this.format.getVertexSize() != ParticleVertexBatch.STRIDE
                || this.format.getElements().size() != 4
                || this.format.getOffset(VertexFormatElement.POSITION) != 0
                || this.format.getOffset(VertexFormatElement.UV0) != 12
                || this.format.getOffset(VertexFormatElement.COLOR) != 20
                || this.format.getOffset(VertexFormatElement.UV2) != 24) {
            return 0;
        }
        long address = this.buffer.reserve(count * ParticleVertexBatch.STRIDE);
        this.vertices += count;
        return address;
    }
}
