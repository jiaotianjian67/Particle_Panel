// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.net;

import static com.particlepanel.net.HostedPacket.*;
import com.particlepanel.panel.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

/** Client-only endpoint. The editor can close without cancelling the transfer. */
public final class ShowRemote {
    private static List<HostedPacket> parts;
    private static int next;
    private static Transfer incoming;
    private static Show ready;
    private static long session, start, timeout, end;
    private static long pausedAt=-1;
    private static float yaw;

    public static void togglePause() {
        if (end!=0 && supported()) ClientPlayNetworking.send(signal(pausedAt<0 ? PAUSE : RESUME,session));
    }
    private static long probe, bestRoundTrip, clockOffset;
    private static int samples;
    private static java.util.concurrent.CompletableFuture<Show> decoding;

    private static void sampleClock() {
        probe=System.nanoTime();
        ClientPlayNetworking.send(signal(PROBE,probe));
    }
    private static Object level;
    private static String notice;

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(TYPE,(packet,ctx)->receive(ctx.client(),packet));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->reset());
    }

    public static boolean supported() {
        return Minecraft.getInstance().getConnection()!=null && ClientPlayNetworking.canSend(TYPE);
    }

    public static String notice() {
        String text=notice;
        notice=null;
        return text;
    }

    public static String label() {
        return parts!=null ? "取消上传" : end!=0 ? "停止托管" : "服务器播放";
    }

    public static boolean busy() { return parts!=null || decoding!=null || incoming!=null || ready!=null || end!=0; }

    private static void reset() {
        if(ShowRunner.isHosted()) ShowRunner.stop();
        parts=null;
        incoming=null;
        decoding=null;
        probe=0;
        ready=null;
        level=null;
        end=0;
        pausedAt=-1;
        notice=null;
    }

    public static void control(Minecraft mc,Show source) {
        if(!supported()) { notice="服务器未启用兼容的 ParticlePanel"; return; }
        if(parts!=null) {
            ClientPlayNetworking.send(signal(CANCEL,parts.get(0).id()));
            parts=null;
            notice="已取消上传";
            return;
        }
        if(end!=0) {
            ClientPlayNetworking.send(signal(STOP,session));
            return;
        }
        if(busy()) return;
        try {
            Show show=source.copy();
            show.clampValues();
            if(show.loop) { notice="B2 托管暂不支持循环，请先关闭循环"; return; }
            if(show.shots.stream().noneMatch(s->s.enabled)) { notice="请先添加烟花"; return; }
            double[] base=ShowRunner.resolveOrigin(mc,show);
            show.manualX=base[0]; show.manualY=base[1]; show.manualZ=base[2];
            show.originMode=OriginMode.MANUAL;
            parts=pack(show,ThreadLocalRandom.current().nextLong());
            level=mc.level;
            next=0;
            timeout=System.nanoTime()+30_000_000_000L;
            notice="上传演出 0% · 等待服务器确认";
            ClientPlayNetworking.send(parts.get(0));
        } catch(IOException | RuntimeException e) { notice="上传失败，请检查工程大小和内容"; }
    }

    private static void receive(Minecraft mc,HostedPacket p) {
        try {
            switch(p.kind()) {
                case ACK -> {
                    if(parts==null || p.id()!=parts.get(0).id() || p.index()!=next) return;
                    next++;
                    notice="服务器已接收 "+next*100/parts.size()+"%";
                    if(next<parts.size()) ClientPlayNetworking.send(parts.get(next));
                }
                case ERROR -> {
                    if(parts!=null && parts.get(0).id()==p.id()) parts=null;
                    notice=new String(p.data(),StandardCharsets.UTF_8);
                    LoggerFactory.getLogger("ParticlePanel").info("[HOST] {}",notice);
                }
                case PART -> {
                    if(p.index()==0) {
                        incoming=new Transfer(p);
                        level=mc.level;
                        timeout=System.nanoTime()+30_000_000_000L;
                    }
                    if(incoming==null) return;
                    if(incoming.add(p)) {
                        Transfer received=incoming;
                        decoding=java.util.concurrent.CompletableFuture.supplyAsync(()->{
                            try { return received.decode(); }
                            catch(IOException e) { throw new java.util.concurrent.CompletionException(e); }
                        });
                        session=p.id();
                        incoming=null;
                        parts=null;
                        notice="校验并加载演出";
                    }
                }
                case PROGRESS -> {
                    if (session==p.id()) notice="观众就绪 "+p.index()+"/"+p.count()+" · 最多等待 10 秒";
                }
                case CLOCK -> {
                    if (ready==null || p.id()!=probe || probe==0) return;
                    long now=System.nanoTime();
                    long trip=now-probe;
                    if (trip<bestRoundTrip) {
                        bestRoundTrip=trip;
                        clockOffset=java.nio.ByteBuffer.wrap(p.data()).getLong()-probe-trip/2;
                    }
                    if (++samples<3) sampleClock();
                    else {
                        probe=0;
                        ClientPlayNetworking.send(signal(READY,session));
                    }
                }
                case START -> {
                    if(ready==null || session!=p.id()) return;
                    start=java.nio.ByteBuffer.wrap(p.data()).getLong()-clockOffset;
                    end=start+(ready.durationTicks()+200L)*50_000_000L;
                    yaw=Float.intBitsToFloat(p.index());
                }
                case PAUSE -> {
                    if (session!=p.id() || end==0) return;
                    pausedAt=java.nio.ByteBuffer.wrap(p.data()).getLong();
                    if (ShowRunner.isHosted()) ShowRunner.setPaused(true);
                    notice="服务器演出已暂停";
                }
                case RESUME -> {
                    if (session!=p.id() || end==0) return;
                    long previous=start;
                    start=java.nio.ByteBuffer.wrap(p.data()).getLong()-clockOffset;
                    end+=start-previous;
                    pausedAt=-1;
                    if (ShowRunner.isHosted()) ShowRunner.setPaused(false);
                    notice="服务器演出已继续";
                }
                case STOP -> {
                    if(session==p.id()) { reset(); notice="服务器已停止演出"; }
                }
            }
        } catch(IOException | RuntimeException ex) {
            reset();
            notice="无法载入服务器演出";
        }
        if(notice!=null && mc.player!=null) mc.gui.setOverlayMessage(Component.literal(notice),false);
    }

    public static void tick(Minecraft mc) {
        if(!busy()) return;
        long now=System.nanoTime();
        if(mc.level!=level || mc.player==null) { reset(); return; }
        if(end==0 && now>timeout) { reset(); notice="托管请求超时"; return; }
        if (decoding!=null && decoding.isDone()) {
            try { ready=decoding.join(); }
            catch (RuntimeException ex) { reset(); notice="演出校验失败"; return; }
            decoding=null;
            bestRoundTrip=Long.MAX_VALUE;
            samples=0;
            sampleClock();
        }
        if (pausedAt>=0) now=start+pausedAt;
        if(end!=0 && ready!=null && now>=start && now<end) {
            LoggerFactory.getLogger("ParticlePanel").info("[SYNC] lagMs={} rttMs={}",(now-start)/1e6,bestRoundTrip/1e6);
            ShowRunner.playHosted(ready,mc,session,yaw);
            LoggerFactory.getLogger("ParticlePanel").info("[HOST] started seed={} shots={} origin=({}, {}, {})",session,ready.shots.size(),ready.manualX,ready.manualY,ready.manualZ);
            ready=null;
            notice="服务器演出已开始";
        }
        if (end!=0 && now>=start && now<end && ShowRunner.isHosted()) {
            int target=(int)((now-start)/50_000_000L)+1;
            if (!ShowRunner.isPaused()) ShowRunner.advanceHosted(mc,target);
            if (pausedAt>=0 && ShowRunner.age()>=target) ShowRunner.setPaused(true);
        }
        if(end!=0 && now>=end) {
            if(ShowRunner.isHosted()) ShowRunner.stop();
            ready=null;
            // Keep the stop control available until the server lease also expires.
            if(now-end>=100_000_000L) reset();
        }
    }
}
