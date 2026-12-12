// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.dev;

import com.mojang.blaze3d.systems.TimerQuery;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Locale;

/** Render-thread CPU and asynchronous GPU measurements for the editor stress replay. */
public final class DenseFrameProfiler {
    private static final ThreadMXBean CPU = ManagementFactory.getThreadMXBean();
    private static final long[] CPU_SAMPLES = new long[16384];
    private static final long[] GPU_SAMPLES = new long[16384];
    private static final ArrayDeque<TimerQuery.FrameProfile> PENDING = new ArrayDeque<>();
    private static boolean dense;
    private static boolean recording;
    private static long lastCpu = -1;
    private static int cpuSamples;
    private static int gpuSamples;

    private DenseFrameProfiler() {}

    static void nextFrame(boolean nowDense) {
        long now = CPU.getCurrentThreadCpuTime();
        if (dense && nowDense && now >= 0 && lastCpu >= 0 && cpuSamples < CPU_SAMPLES.length) {
            CPU_SAMPLES[cpuSamples++] = now - lastCpu;
        }
        lastCpu = now;
        dense = nowDense;
        poll();
    }

    public static void beginGpu() {
        if (!dense || PENDING.size() >= 16) return;
        TimerQuery timer = TimerQuery.getInstance();
        if (!timer.isRecording()) {
            timer.beginProfile();
            recording = true;
        }
    }

    public static void endGpu() {
        if (recording) {
            PENDING.add(TimerQuery.getInstance().endProfile());
            recording = false;
        }
    }

    private static void poll() {
        while (!PENDING.isEmpty() && PENDING.peek().isDone()) {
            long elapsed = PENDING.remove().get();
            if (elapsed > 0 && gpuSamples < GPU_SAMPLES.length) {
                GPU_SAMPLES[gpuSamples++] = elapsed;
            }
        }
    }

    static String finish() {
        poll();
        for (var query : PENDING) query.cancel();
        PENDING.clear();
        dense = false;
        return "stress attribution " + report("cpu", CPU_SAMPLES, cpuSamples)
                + " " + report("gpu", GPU_SAMPLES, gpuSamples);
    }

    private static String report(String name, long[] values, int size) {
        if (size == 0) return name + "=unavailable";
        long total = 0;
        for (int i = 0; i < size; i++) total += values[i];
        Arrays.sort(values, 0, size);
        return String.format(Locale.ROOT, "%s n=%d meanMs=%.2f medianMs=%.2f p95Ms=%.2f", name, size,
                total / (size * 1_000_000.0),
                values[(size - 1) / 2] / 1_000_000.0,
                values[(int) Math.ceil(size * 0.95) - 1] / 1_000_000.0);
    }
}
