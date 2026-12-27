package org.lwjgl.stb;

public interface STBIReadCallbackI {
    int invoke(long user, long data, int size);
}
