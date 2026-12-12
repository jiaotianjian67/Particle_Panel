// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.noone.particleex.util.IParticle;
import com.particlepanel.panel.FireworkGlowTracker;
import com.particlepanel.panel.FireworkParticleAccess;
import com.particlepanel.panel.FireworkShaderState;
import com.particlepanel.panel.FireworkQuadAccess;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.util.Mth;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forces tracked firework stars, flashes, and glowing trails to render fullbright ({@code 0x00F000F0}),
 * and executes zero-codegen primitive 20-TPS ballistics &amp; persistent-head updates without block
 * voxel collisions or ParticleEx dynamic expression compilation.
 */
@Mixin(Particle.class)
public abstract class ParticleLightMixin implements FireworkParticleAccess {
    private static final int FULL_BRIGHT = 0x00F000F0;
    // Packed sky=9, block=11. Keep color visible at night without feeding the
    // shader pack the saturated fullbright lightmap coordinates.
    private static final int SHADER_FIREWORK_LIGHT = 0x009000B0;

    @Shadow
    protected double xo;
    @Shadow
    protected double yo;
    @Shadow
    protected double zo;
    @Shadow
    protected double x;
    @Shadow
    protected double y;
    @Shadow
    protected double z;
    @Shadow
    protected double xd;
    @Shadow
    protected double yd;
    @Shadow
    protected double zd;
    @Shadow
    protected boolean hasPhysics;
    @Shadow
    protected int age;
    @Shadow
    protected int lifetime;

    @Shadow
    public abstract void remove();

    @Shadow
    public abstract void setPos(double x, double y, double z);

    @Unique
    private boolean particlepanel$fullbright;
    @Unique
    private boolean particlepanel$checkAir;
    @Unique
    private boolean particlepanel$ballistic;
    @Unique
    private boolean particlepanel$headControlled;
    @Unique
    private float particlepanel$drag = 0.86f;
    @Unique
    private float particlepanel$grav = 0.005f;
    @Unique
    private float particlepanel$windX;
    @Unique
    private float particlepanel$windZ;

    @Override
    public void particlepanel$setFullbright(boolean fullbright) {
        if (this.particlepanel$fullbright != fullbright) {
            FireworkGlowTracker.onStateChanged(this.particlepanel$fullbright, fullbright);
            this.particlepanel$fullbright = fullbright;
        }
    }

    @Override
    public boolean particlepanel$isFullbright() {
        return this.particlepanel$fullbright;
    }

    @Override
    public void particlepanel$enableAirCollisionFastPath() {
        this.particlepanel$checkAir = true;
    }

    @Redirect(method = "move", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;collideBoundingBox(Lnet/minecraft/world/entity/Entity;"
                    + "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;"
                    + "Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;"), require = 0)
    private Vec3 particlepanel$skipCollisionInAir(Entity entity, Vec3 motion, AABB box,
            Level level, List<VoxelShape> extraShapes) {
        if (this.particlepanel$checkAir && entity == null && extraShapes.isEmpty()
                && level instanceof ClientLevel client && particlepanel$isPathInAir(client, box, motion)) {
            return motion;
        }
        return Entity.collideBoundingBox(entity, motion, box, level, extraShapes);
    }

    @Unique
    private static boolean particlepanel$isPathInAir(ClientLevel level, AABB box, Vec3 motion) {
        // BlockCollisions considers blocks just outside the swept AABB. Include both
        // adjacent blocks and the boundary tolerance, including shapes such as fences.
        int x0 = Mth.floor(box.minX + Math.min(0, motion.x) - 2) >> 4;
        int x1 = Mth.floor(box.maxX + Math.max(0, motion.x) + 2) >> 4;
        int z0 = Mth.floor(box.minZ + Math.min(0, motion.z) - 2) >> 4;
        int z1 = Mth.floor(box.maxZ + Math.max(0, motion.z) + 2) >> 4;
        int y0 = Mth.floor(box.minY + Math.min(0, motion.y) - 2) >> 4;
        int y1 = Mth.floor(box.maxY + Math.max(0, motion.y) + 2) >> 4;
        int bottom = level.getMinSectionY();
        int top = level.getMaxSectionY();
        if (y0 < bottom || y1 > top) return false;
        var chunks = level.getChunkSource();
        var emptySections = chunks.getLoadedEmptySections();
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                LevelChunk chunk = null;
                for (int y = y0; y <= y1; y++) {
                    if (emptySections.contains(SectionPos.asLong(x, y, z))) continue;
                    // A missing entry says nothing about the chunk. Keep the original
                    // checks for modded chunk sources and near the render-distance edge.
                    if (chunk == null) {
                        chunk = chunks.getChunk(x, z, ChunkStatus.FULL, false);
                        if (chunk == null) return false;
                    }
                    var sections = chunk.getSections();
                    int idx = y - bottom;
                    if (idx >= sections.length || !sections[idx].hasOnlyAir()) return false;
                }
            }
        }
        return true;
    }

    @Override
    public void particlepanel$configureBallisticMotion(float drag, float gravity, float windX, float windZ) {
        this.particlepanel$ballistic = true;
        this.particlepanel$headControlled = false;
        this.particlepanel$drag = drag;
        this.particlepanel$grav = gravity;
        this.particlepanel$windX = windX;
        this.particlepanel$windZ = windZ;
        this.hasPhysics = false;
        if ((Object) this instanceof IParticle ip) {
            ip.setStop(false);
            ip.setCustomMove(false);
        }
    }

    @Override
    public void particlepanel$configureHeadMotion() {
        this.particlepanel$headControlled = true;
        this.particlepanel$ballistic = false;
        this.hasPhysics = false;
        int warmup = Math.max(1, this.lifetime / 24);
        this.age = warmup;
        this.lifetime += warmup + 2;
        if ((Object) this instanceof IParticle ip) {
            ip.setStop(false);
            ip.setCustomMove(false);
        }
    }

    @Override
    public void particlepanel$updateHeadPos(double nx, double ny, double nz) {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.setPos(nx, ny, nz);
        this.xd = nx - this.xo;
        this.yd = ny - this.yo;
        this.zd = nz - this.zo;
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void particlepanel$fastTick(CallbackInfo ci) {
        if (this.particlepanel$headControlled) {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            if (this.age++ >= this.lifetime) {
                this.remove();
            }
            ci.cancel();
            return;
        }
        if (this.particlepanel$ballistic) {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            if (this.age++ >= this.lifetime) {
                this.remove();
                ci.cancel();
                return;
            }
            this.xd = this.xd * this.particlepanel$drag + this.particlepanel$windX;
            this.yd = this.yd * this.particlepanel$drag - this.particlepanel$grav;
            this.zd = this.zd * this.particlepanel$drag + this.particlepanel$windZ;
            this.setPos(this.x + this.xd, this.y + this.yd, this.z + this.zd);
            if ((Object) this instanceof FireworkQuadAccess quad) {
                quad.particlepanel$tickVisuals(this.age, this.lifetime);
            }
            ci.cancel();
        }
    }

    @Inject(method = "getLightCoords", at = @At("HEAD"), cancellable = true)
    private void particlepanel$fullbrightLightCoords(float partialTick, CallbackInfoReturnable<Integer> cir) {
        if (this.particlepanel$fullbright) {
            cir.setReturnValue(FireworkShaderState.active() ? SHADER_FIREWORK_LIGHT : FULL_BRIGHT);
        }
    }

    @Inject(method = "remove", at = @At("TAIL"))
    private void particlepanel$unmarkRemoved(CallbackInfo ci) {
        if (this.particlepanel$fullbright) {
            FireworkGlowTracker.onStateChanged(true, false);
            this.particlepanel$fullbright = false;
        }
        this.particlepanel$ballistic = false;
        this.particlepanel$headControlled = false;
    }
}
