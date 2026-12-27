package org.lwjgl.stb;

import org.lwjgl.system.Callback;

public abstract class STBIWriteCallback extends Callback implements STBIWriteCallbackI {
    public static STBIWriteCallback create(STBIWriteCallbackI f) {
        return new STBIWriteCallback() {
            @Override
            public void invoke(long user, long data, int size) {
                f.invoke(user, data, size);
            }
        };
    }

    public static java.nio.ByteBuffer getData(long data, int size) {
        return org.lwjgl.system.MemoryUtil.memByteBuffer(data, size);
    }
}
