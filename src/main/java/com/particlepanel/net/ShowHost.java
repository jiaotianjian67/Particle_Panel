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

/** B2 hosts one temporary performance per server. Only the pending upload needs its author. */
public final class ShowHost {
    private static final Map<MinecraftServer,ShowHost> HOSTS=new IdentityHashMap<>();
    private ServerPlayer uploader;
    private Transfer upload;
    private long session, deadline;
    private boolean active;
    private final Set<ServerPlayer> audience=new HashSet<>();
    private final Set<ServerPlayer> prepared=new HashSet<>();
    private List<HostedPacket> cached;
    private net.minecraft.server.level.ServerLevel world;
    private long start, duration, waitUntil;
    private int yaw;
    private long pausedAt=-1;

    private HostedPacket state(int kind,long timestamp) {
        return new HostedPacket(kind,session,yaw,0,
                java.nio.ByteBuffer.allocate(8).putLong(timestamp).array());
    }

    private void sendStart(ServerPlayer viewer) {
        ServerPlayNetworking.send(viewer,state(START,start));
        if (pausedAt>=0) ServerPlayNetworking.send(viewer,state(PAUSE,pausedAt));
    }

    private void update(MinecraftServer server) {
        long now=System.nanoTime();
        if ((pausedAt<0 && now>=deadline) || uploader!=null && uploader.isRemoved()) {
            HOSTS.remove(server);
            return;
        }
        if (!active) return;
        boolean changed=audience.removeIf(v->v.isRemoved() || v.level()!=world);
        prepared.retainAll(audience);
        for (ServerPlayer viewer:server.getPlayerList().getPlayers()) {
            if (viewer.level()!=world || audience.contains(viewer) || !ServerPlayNetworking.canSend(viewer,TYPE)) continue;
            audience.add(viewer);
            changed=true;
            for (var part:cached) ServerPlayNetworking.send(viewer,part);
        }
        if (audience.isEmpty()) {
            HOSTS.remove(server);
        } else if (start==0) {
            if (prepared.size()==audience.size() || now>=waitUntil) {
                start=now+500_000_000L;
                deadline=start+duration;
                for (var viewer:prepared) sendStart(viewer);
                LoggerFactory.getLogger("ParticlePanel").info("[HOST] ready={}/{} start={}",prepared.size(),audience.size(),start);
            } else if (changed) progress();
        }
    }

    private void progress() {
        var packet=new HostedPacket(PROGRESS,session,prepared.size(),audience.size(),new byte[0]);
        for (var viewer:audience) ServerPlayNetworking.send(viewer,packet);
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE,CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TYPE,CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE,(packet,ctx)->
            HOSTS.computeIfAbsent(ctx.server(),s->new ShowHost()).receive(ctx.server(),ctx.player(),packet));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            ShowHost host=HOSTS.get(server);
            if(host!=null) host.update(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(HOSTS::remove);
    }

    private void receive(MinecraftServer server, ServerPlayer player, HostedPacket p) {
        if(!ServerPlayNetworking.canSend(player,TYPE)) return;
        if (p.kind()==PROBE || p.kind()==READY) {
            if (!active || !audience.contains(player)) return;
            if (p.kind()==PROBE) {
                ServerPlayNetworking.send(player,new HostedPacket(CLOCK,p.id(),0,0,
                        java.nio.ByteBuffer.allocate(8).putLong(System.nanoTime()).array()));
            } else if (session==p.id() && prepared.add(player)) {
                if (start!=0) sendStart(player);
                else progress();
            }
            return;
        }
        if(!player.createCommandSourceStack().permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS))) {
            error(player,p,"需要管理员播放权限");
            return;
        }
        if (p.kind()==PAUSE || p.kind()==RESUME) {
            if (!active || session!=p.id() || start==0 || !prepared.contains(player)) return;
            long now=System.nanoTime();
            HostedPacket update;
            if (p.kind()==PAUSE && pausedAt<0) {
                pausedAt=Math.max(0,now-start);
                update=state(PAUSE,pausedAt);
            } else if (p.kind()==RESUME && pausedAt>=0) {
                start=now-pausedAt;
                deadline=start+duration;
                pausedAt=-1;
                update=state(RESUME,start);
            } else return;
            for (var viewer:prepared) ServerPlayNetworking.send(viewer,update);
            return;
        }
        if(p.kind()==STOP && active && session==p.id()) {
            for(ServerPlayer viewer:server.getPlayerList().getPlayers())
                if(audience.contains(viewer) && ServerPlayNetworking.canSend(viewer,TYPE))
                    ServerPlayNetworking.send(viewer,signal(STOP,session));
            HOSTS.remove(server);
            return;
        }
        if(p.kind()==CANCEL && uploader==player && upload.id==p.id()) {
            HOSTS.remove(server);
            return;
        }
        if(active) {
            if (pausedAt>=0) { error(player,p,"已有演出暂停中"); return; }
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
            cached=pack(show,session);
            world=player.level();
            yaw=Float.floatToIntBits(player.getYRot());
            duration=(show.durationTicks()+200L)*50_000_000L;
            waitUntil=System.nanoTime()+10_000_000_000L;
            deadline=waitUntil+duration+500_000_000L;
            active=true;
            update(server);
            upload=null;
            uploader=null;
            LoggerFactory.getLogger("ParticlePanel").info("[HOST] seed={} shots={} viewers={}",session,show.shots.size(),audience.size());
        } catch(IOException | RuntimeException ex) {
            HOSTS.remove(server);
            error(player,p,ex instanceof IOException ? ex.getMessage() : "演出数据无效");
        }
    }

    private static void error(ServerPlayer viewer, HostedPacket packet,String message) {
        ServerPlayNetworking.send(viewer,new HostedPacket(ERROR,packet.id(),0,0,message.getBytes(StandardCharsets.UTF_8)));
    }
}
