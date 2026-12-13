// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.net;

import static com.particlepanel.net.HostedPacket.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.*;
import org.slf4j.LoggerFactory;

/** B1 hosts one temporary performance per server. Only the pending upload needs its author. */
public final class ShowHost {
    private static final Map<MinecraftServer,ShowHost> HOSTS=new IdentityHashMap<>();
    private ServerPlayer uploader;
    private Transfer upload;
    private long session, deadline;
    private boolean active;
    private final Set<UUID> audience=new HashSet<>();

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE,CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TYPE,CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE,(packet,ctx)->
            HOSTS.computeIfAbsent(ctx.server(),s->new ShowHost()).receive(ctx.server(),ctx.player(),packet));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            ShowHost host=HOSTS.get(server);
            if(host!=null && (System.nanoTime()>host.deadline
                    || host.uploader!=null && host.uploader.isRemoved()
                    || host.active && server.getPlayerList().getPlayers().stream()
                        .noneMatch(player -> host.audience.contains(player.getUUID()))))
                HOSTS.remove(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(HOSTS::remove);
    }

    private void receive(MinecraftServer server, ServerPlayer player, HostedPacket p) {
        if(!ServerPlayNetworking.canSend(player,TYPE)) return;
        if(!player.createCommandSourceStack().permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS))) {
            error(player,p,"需要管理员播放权限");
            return;
        }
        if(p.kind()==STOP && active && session==p.id()) {
            for(ServerPlayer viewer:server.getPlayerList().getPlayers())
                if(audience.contains(viewer.getUUID()) && ServerPlayNetworking.canSend(viewer,TYPE))
                    ServerPlayNetworking.send(viewer,signal(STOP,session));
            HOSTS.remove(server);
            return;
        }
        if(p.kind()==CANCEL && uploader==player && upload.id==p.id()) {
            HOSTS.remove(server);
            return;
        }
        if(active) {
            long seconds=Math.max(1,(deadline-System.nanoTime()+999_999_999L)/1_000_000_000L);
            error(player,p,"服务器已有演出，预计 "+seconds+" 秒后可重试");
            return;
        }
        if(uploader!=null && uploader!=player || p.kind()!=PART) {
            error(player,p,"另一名玩家正在上传，或当前请求已结束");
            return;
        }
        try {
            if(upload==null) {
                uploader=player;
                upload=new Transfer(p);
                deadline=System.nanoTime()+30_000_000_000L;
            }
            boolean complete=upload.add(p);
            ServerPlayNetworking.send(player,new HostedPacket(ACK,p.id(),p.index(),p.count(),new byte[0]));
            if(!complete) return;
            var show=upload.decode();
            session=ThreadLocalRandom.current().nextLong();
            var parts=pack(show,session);
            List<ServerPlayer> viewers=server.getPlayerList().getPlayers().stream()
                .filter(v->v.level()==player.level() && ServerPlayNetworking.canSend(v,TYPE)).toList();
            for(var viewer:viewers) {
                audience.add(viewer.getUUID());
                for(var part:parts) ServerPlayNetworking.send(viewer,part);
            }
            long start=System.currentTimeMillis()+1500;
            var launch=new HostedPacket(START,session,Float.floatToIntBits(player.getYRot()),0,
                    java.nio.ByteBuffer.allocate(8).putLong(start).array());
            for(var viewer:viewers) ServerPlayNetworking.send(viewer,launch);
            active=true;
            deadline=System.nanoTime()+(show.durationTicks()+230L)*50_000_000L;
            upload=null;
            uploader=null;
            LoggerFactory.getLogger("ParticlePanel").info("[HOST] seed={} shots={} viewers={}",session,show.shots.size(),viewers.size());
        } catch(IOException | RuntimeException ex) {
            HOSTS.remove(server);
            error(player,p,ex instanceof IOException ? ex.getMessage() : "演出数据无效");
        }
    }

    private static void error(ServerPlayer viewer, HostedPacket packet,String message) {
        ServerPlayNetworking.send(viewer,new HostedPacket(ERROR,packet.id(),0,0,message.getBytes(StandardCharsets.UTF_8)));
    }
}
