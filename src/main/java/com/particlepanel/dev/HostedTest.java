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
    private static int frozenAge, frozenCount;
    private static long frozenHash;
    private static void samplePause(boolean verify) {
        int age=ShowRunner.age();
        long hash=FireworkPhysicsEngine.devStateHash();
        int count=Runner.trackedCount();
        if (!verify) {
            frozenAge=age;
            frozenCount=count;
            frozenHash=hash;
        } else {
            boolean frozen=ShowRunner.isPaused() && age==frozenAge && hash==frozenHash
                    && count==frozenCount && count>0 && FireworkPhysicsEngine.activeStarCount()>0;
            LoggerFactory.getLogger("ParticlePanel").info("[FREEZE] hosted={} frozen={} age={} count={}",
                    ShowRunner.isHosted(),frozen,age,count);
        }
    }
    public static void tick(Minecraft mc) {
        if(role.isEmpty() || mc.player==null || mc.getCurrentServer()==null
                || !"127.0.0.1:25792".equals(mc.getCurrentServer().ip) || !ShowRemote.supported()) return;
        boolean host=role.equals("PPHost");
        if(++ticks==1) {
            mc.player.setYRot(host ? 0 : 25);
            LoggerFactory.getLogger("ParticlePanel").info("[PAIR] ready {}",role);
        }
        if(!role.equals("PPLate") && ticks==30 || (host && ticks==180)) {
            Show show=create(mc,ticks==180);
            ShowRemote.control(mc,show);
        }
        if (role.equals("PPGuest") && run==0 && !ShowRemote.busy()) {
            if (ticks==45) ShowRunner.play(create(mc,false),mc);
            if (ticks==80) ShowRunner.setPaused(true);
            if (ticks==83) samplePause(false);
            if (ticks==98) {
                samplePause(true);
                ShowRunner.setPaused(false);
            }
            if (ticks==105) {
                LoggerFactory.getLogger("ParticlePanel").info("[FREEZE] continued={}",ShowRunner.age()>frozenAge);
                ShowRunner.stop();
            }
        }
        if(ShowRunner.isHosted()) {
            if(!playing) { run++; frame=0; playing=true; }
            frame++;
            if(frame==45 || frame==190) {

                net.minecraft.client.Screenshot.grab(mc.gameDirectory,"pair-"+run+"-"+frame+".png",
                        mc.getMainRenderTarget(),1,message->{});
            }
            if (run==1 && !role.equals("PPLate")) {
                if (host && frame==35) ShowRemote.togglePause();
                if (frame==42) samplePause(false);
                if (frame==55) samplePause(true);
                if (host && frame==60) ShowRemote.togglePause();
                if (host && frame==90) ShowRemote.control(mc,null);
            }
            if(host && run==2 && frame==70) mc.stop();
            if(!host && ShowRunner.age()>=420) mc.stop();
        } else if(playing) {
            playing=false;
            LoggerFactory.getLogger("ParticlePanel").info("[PAIR] stopped {}",run);
        }
        if(ticks>1700) mc.stop();
    }

    private static Show create(Minecraft mc,boolean full) {
        Show s=new Show();
        s.originMode=OriginMode.PLAYER;
        s.manualX=mc.player.getX();
        s.manualY=mc.player.getY()+18;
        s.manualZ=mc.player.getZ()+28;
        for(int i=0;i<(full?120:1);i++) {
            Shot shot=new Shot(i%2==0?"peony_red":"ring_blue",i>=100 ? 300+(i-100)*4 : (i/45)*100);
            shot.spreadX=6;
            shot.spreadY=2;
            s.shots.add(shot);
        }
        return s;
    }
}
