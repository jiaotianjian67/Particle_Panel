// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.dev;

import com.particlepanel.net.ShowRemote;
import com.particlepanel.panel.*;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/** Explicit opt-in. Only used by dev/multiplayer.py against its isolated loopback world. */
public final class HostedTest {
    private static final String role=System.getProperty("particlepanel.loopbackTest","");
    private static int ticks, run, frame;
    private static boolean playing;
    public static void tick(Minecraft mc) {
        if(role.isEmpty() || mc.player==null || mc.getCurrentServer()==null
                || !"127.0.0.1:25791".equals(mc.getCurrentServer().ip) || !ShowRemote.supported()) return;
        boolean host=role.equals("PPHost");
        if(++ticks==1) {
            mc.player.setYRot(host ? 0 : 25);
            LoggerFactory.getLogger("ParticlePanel").info("[PAIR] ready {}",role);
        }
        if(ticks==30 || (host && ticks==180)) {
            Show show=create(mc,ticks==180);
            ShowRemote.control(mc,show);
        }
        if(ShowRunner.isHosted()) {
            if(!playing) { run++; frame=0; playing=true; }
            frame++;
            if(frame==45 || frame==190) {
                LoggerFactory.getLogger("ParticlePanel").info("[PAIR] run={} frame={} stars={} hash={}",run,frame,FireworkPhysicsEngine.activeStarCount(),FireworkPhysicsEngine.devStateHash());
                net.minecraft.client.Screenshot.grab(mc.gameDirectory,"pair-"+run+"-"+frame+".png",
                        mc.getMainRenderTarget(),1,message->{});
            }
            if(host && run==1 && frame==60) ShowRemote.control(mc,null);
            if(host && run==2 && frame==70) mc.stop();
            if(!host && run==2 && frame==205) mc.stop();
        } else if(playing) {
            playing=false;
            LoggerFactory.getLogger("ParticlePanel").info("[PAIR] stopped {}",run);
        }
        if(ticks>850) mc.stop();
    }

    private static Show create(Minecraft mc,boolean full) {
        Show s=new Show();
        s.originMode=OriginMode.PLAYER;
        s.manualX=mc.player.getX();
        s.manualY=mc.player.getY()+18;
        s.manualZ=mc.player.getZ()+28;
        for(int i=0;i<(full?120:1);i++) {
            Shot shot=new Shot(i%2==0?"peony_red":"ring_blue",(i/45)*100);
            shot.spreadX=6;
            shot.spreadY=2;
            s.shots.add(shot);
        }
        return s;
    }
}
