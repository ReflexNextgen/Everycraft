package org.lwjgl.stb;

public interface STBIWriteCallbackI {
    void invoke(long user, long data, int size);
}
