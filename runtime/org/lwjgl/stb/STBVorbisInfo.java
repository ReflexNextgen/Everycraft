package org.lwjgl.stb;

import org.lwjgl.system.MemoryStack;

public class STBVorbisInfo {
    int rate, chans;

    public static STBVorbisInfo mallocStack(MemoryStack s) {
        return new STBVorbisInfo();
    }

    public int sample_rate() {
        return rate;
    }

    public int channels() {
        return chans;
    }
}
