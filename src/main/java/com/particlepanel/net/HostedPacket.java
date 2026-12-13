// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.net;

import com.particlepanel.panel.Show;
import com.particlepanel.panel.ShowCodec;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Versioned channel. A transfer contains one bounded gzip stream, never particle state. */
public record HostedPacket(int kind, long id, int index, int count, byte[] data) implements CustomPacketPayload {
    public static final int PART=1, ACK=2, START=3, STOP=4, ERROR=5, CANCEL=6, PROBE=7, CLOCK=8, READY=9, PROGRESS=10, PAUSE=11, RESUME=12;
    public static final int CHUNK=24000, LIMIT=2_000_000, MAX=32;
    public static final Type<HostedPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("particlepanel","host_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf,HostedPacket> CODEC = StreamCodec.of(
        (buf,p)-> { buf.writeByte(p.kind); buf.writeLong(p.id); buf.writeInt(p.index); buf.writeInt(p.count); buf.writeByteArray(p.data); },
        buf->new HostedPacket(buf.readByte(),buf.readLong(),buf.readInt(),buf.readInt(),buf.readByteArray(CHUNK)));
    public Type<HostedPacket> type() { return TYPE; }

    public static HostedPacket signal(int kind,long id) {
        return new HostedPacket(kind,id,0,0,new byte[0]);
    }

    public static List<HostedPacket> pack(Show show,long id) throws IOException {
        byte[] json=ShowCodec.compact(show).getBytes(StandardCharsets.UTF_8);
        if(json.length>LIMIT) throw new IOException("工程超过 2 MB");
        ByteArrayOutputStream output=new ByteArrayOutputStream();
        output.write(hash(json));
        try(var zip=new GZIPOutputStream(output)) { zip.write(json); }
        byte[] bytes=output.toByteArray();
        int n=(bytes.length+CHUNK-1)/CHUNK;
        if(n>MAX) throw new IOException("压缩包过大");
        List<HostedPacket> parts=new ArrayList<>();
        for(int i=0;i<n;i++) parts.add(new HostedPacket(PART,id,i,n,
                Arrays.copyOfRange(bytes,i*CHUNK,Math.min(bytes.length,(i+1)*CHUNK))));
        return parts;
    }

    private static byte[] hash(byte[] data) {
        try { return MessageDigest.getInstance("SHA-256").digest(data); }
        catch(java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    public static final class Transfer {
        public final long id;
        private final int count;
        private int next;
        private final ByteArrayOutputStream out=new ByteArrayOutputStream();

        public Transfer(HostedPacket first) {
            id=first.id;
            count=first.count;
        }

        public boolean add(HostedPacket p) throws IOException {
            if(id!=p.id || count<1 || count>MAX || count!=p.count || next!=p.index || next>=count
                    || p.data.length==0 || p.data.length>CHUNK) throw new IOException("分片顺序错误");
            out.write(p.data);
            return ++next==count;
        }

        public Show decode() throws IOException {
            ByteArrayInputStream input=new ByteArrayInputStream(out.toByteArray());
            byte[] expected=input.readNBytes(32);
            try(var zip=new GZIPInputStream(input)) {
                byte[] json=zip.readNBytes(LIMIT+1);
                if(json.length>LIMIT || !Arrays.equals(expected,hash(json))) throw new IOException("数据校验失败");
                Show show=ShowCodec.fromJson(new String(json,StandardCharsets.UTF_8));
                if(show==null || show.loop || show.shots.size()>1500 || show.shots.stream().noneMatch(s->s.enabled)
                        || !valid(show.manualX) || !valid(show.manualY) || !valid(show.manualZ))
                    throw new IOException("仅支持非循环演出，最多 1500 发");
                int[] load=new int[36001];
                for(var shot:show.shots) {
                    if(shot.colorFrames.size()>128 || (shot.enabled && ++load[shot.time]>64))
                        throw new IOException("同刻超过 64 发或色帧超限");
                }
                ShowCodec.compact(show); // also rejects non-finite floating point fields
                return show;
            }
        }
        private static boolean valid(double n) { return Double.isFinite(n) && Math.abs(n)<=30_000_000; }
    }
}
